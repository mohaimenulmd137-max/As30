package com.example.domain.engine

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import com.example.domain.model.SfxPreset
import com.example.domain.model.StudioProject
import com.example.domain.model.SynthWaveform
import com.example.domain.model.TimelineClip
import com.example.domain.model.TrackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object AudioSynthEngine {

    private const val SAMPLE_RATE = 44100

    private val sfxLock = Any()

    @Volatile
    private var activeSfxJob: Job? = null

    @Volatile
    private var activeSfxTrack: AudioTrack? = null

    @Volatile
    private var activeRecordedPlayer: MediaPlayer? = null

    fun stopAllPreviews() {
        synchronized(sfxLock) {
            activeSfxJob?.cancel()
            activeSfxJob = null
            runCatching { activeSfxTrack?.stop() }
            runCatching { activeSfxTrack?.release() }
            activeSfxTrack = null
            runCatching { activeRecordedPlayer?.stop() }
            runCatching { activeRecordedPlayer?.release() }
            activeRecordedPlayer = null
        }
    }

    /**
     * Synthesizes real PCM audio for any of the 52 SFX presets and plays it asynchronously.
     */
    fun previewSfx(preset: SfxPreset, volume: Float = 0.85f, interruptPrevious: Boolean = true) {
        if (interruptPrevious) {
            stopAllPreviews()
        }
        val job = CoroutineScope(Dispatchers.Default).launch {
            val samples = generateSfxPcm(preset, volume.coerceIn(0f, 1.5f))
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (interruptPrevious) {
                synchronized(sfxLock) {
                    activeSfxTrack = track
                }
            }

            try {
                track.write(samples, 0, samples.size)
                track.play()
                kotlinx.coroutines.delay(preset.durationMs.toLong() + 120L)
            } catch (_: Throwable) {
            } finally {
                synchronized(sfxLock) {
                    if (activeSfxTrack === track) activeSfxTrack = null
                }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
        if (interruptPrevious) {
            synchronized(sfxLock) {
                activeSfxJob = job
            }
        }
    }

    fun generateSfxPcm(preset: SfxPreset, volume: Float): ShortArray {
        val count = (SAMPLE_RATE * (preset.durationMs / 1000f)).toInt().coerceAtLeast(1024)
        val raw = DoubleArray(count)
        val rand = Random(preset.id.hashCode())

        // Pink noise filter state (Paul Kellet 3-pole approximation)
        var p0 = 0.0
        var p1 = 0.0
        var p2 = 0.0
        var brown = 0.0

        // Dual bandpass + lowpass states for realistic multi-formant shaping
        var bpX1 = 0.0; var bpX2 = 0.0; var bpY1 = 0.0; var bpY2 = 0.0
        var bp2X1 = 0.0; var bp2X2 = 0.0; var bp2Y1 = 0.0; var bp2Y2 = 0.0
        var lpY1 = 0.0
        var lpWarm = 0.0
        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0
        var phase4 = 0.0

        val fadeInSamples = (SAMPLE_RATE * 0.004).toInt().coerceAtMost(count / 6).coerceAtLeast(1)
        val fadeOutSamples = (SAMPLE_RATE * 0.018).toInt().coerceAtMost(count / 4).coerceAtLeast(1)
        val pitchJitter = ((preset.id.hashCode() and 0x1F) - 16) * 0.003

        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val sec = i.toDouble() / SAMPLE_RATE

            val white = rand.nextDouble() * 2.0 - 1.0
            p0 = 0.99765 * p0 + white * 0.0990460
            p1 = 0.96300 * p1 + white * 0.2965164
            p2 = 0.57000 * p2 + white * 1.0526913
            val pink = ((p0 + p1 + p2 + white * 0.1848) * 0.22).coerceIn(-1.0, 1.0)
            brown = (brown * 0.985 + white * 0.08).coerceIn(-1.0, 1.0)

            val sample = when (preset.category) {
                com.example.domain.model.SfxCategory.WHOOSH -> {
                    // Realistic physical air rush: asymmetric jet attack + dual formant pink/brown turbulence + breath flutter
                    val rise = (1.0 - exp(-9.5 * t))
                    val fall = sin(PI * t)
                    val arch = rise * fall * fall.coerceAtLeast(0.0)
                    val centerHz = ((preset.freqStartHz + (preset.freqEndHz - preset.freqStartHz) * (t * 0.85)) * (1.0 + pitchJitter))
                        .coerceIn(130.0, 5200.0)

                    val w1 = 2.0 * PI * centerHz / SAMPLE_RATE
                    val a1 = sin(w1) / (2.0 * 1.9)
                    val cos1 = cos(w1)
                    val a1Norm = 1.0 + a1
                    val bp1 = ((a1 / a1Norm) * pink - (a1 / a1Norm) * bpX2 - ((-2.0 * cos1) / a1Norm) * bpY1 - ((1.0 - a1) / a1Norm) * bpY2)
                        .coerceIn(-2.0, 2.0)
                    bpX2 = bpX1; bpX1 = pink; bpY2 = bpY1; bpY1 = bp1

                    val form2Hz = (centerHz * 1.52).coerceIn(220.0, 6800.0)
                    val w2 = 2.0 * PI * form2Hz / SAMPLE_RATE
                    val a2 = sin(w2) / (2.0 * 2.4)
                    val cos2 = cos(w2)
                    val a2Norm = 1.0 + a2
                    val bp2 = ((a2 / a2Norm) * pink - (a2 / a2Norm) * bp2X2 - ((-2.0 * cos2) / a2Norm) * bp2Y1 - ((1.0 - a2) / a2Norm) * bp2Y2)
                        .coerceIn(-2.0, 2.0)
                    bp2X2 = bp2X1; bp2X1 = pink; bp2Y2 = bp2Y1; bp2Y1 = bp2

                    val airFlutter = 0.84 + 0.16 * sin(2.0 * PI * 14.5 * sec)
                    lpY1 += 0.11 * (brown - lpY1)
                    val chestAir = lpY1 * 0.72 * arch
                    (bp1 * 1.25 + bp2 * 0.65 + pink * 0.22 + chestAir) * arch * airFlutter
                }

                com.example.domain.model.SfxCategory.IMPACT -> {
                    // Acoustic cinema drum / physical thud: leather beater transient + wood shell mode + deep room sub
                    val subFreq = (preset.freqEndHz + (preset.freqStartHz - preset.freqEndHz) * exp(-18.0 * t))
                        .coerceIn(28.0, 220.0)
                    phase1 += 2.0 * PI * subFreq / SAMPLE_RATE
                    phase2 += 2.0 * PI * (subFreq * 1.59) / SAMPLE_RATE // drum membrane mode
                    phase3 += 2.0 * PI * (subFreq * 2.13) / SAMPLE_RATE // wood shell mode
                    val subEnv = exp(-4.0 * t)
                    val membraneEnv = exp(-14.0 * t)
                    val skinSnapEnv = exp(-55.0 * t)

                    lpY1 += (0.045 + 0.26 * exp(-22.0 * t)).coerceIn(0.02, 0.45) * ((pink * 0.8 + brown * 0.5) - lpY1)
                    val subBody = (sin(phase1) * 0.82 + sin(phase2) * 0.24 * membraneEnv + sin(phase3) * 0.14 * membraneEnv) * subEnv
                    val beaterTrans = (pink * 0.65 + white * 0.22) * skinSnapEnv
                    val roomRumble = lpY1 * exp(-2.4 * t) * 0.85
                    subBody * 0.78 + beaterTrans + roomRumble
                }

                com.example.domain.model.SfxCategory.TYPING -> {
                    // Real mechanical switch / typewriter hammer: keycap snap (0..4ms) + ABS cavity body + spring return
                    val snapEnv = exp(-95.0 * t)
                    val bodyEnv = exp(-26.0 * t)
                    val returnEnv = if (sec > 0.022) exp(-42.0 * (sec - 0.022) * 10.0) * 0.25 else 0.0
                    val cavityHz = (preset.freqStartHz * (1.0 + pitchJitter)).coerceIn(380.0, 2200.0)
                    phase1 += 2.0 * PI * cavityHz / SAMPLE_RATE
                    phase2 += 2.0 * PI * (cavityHz * 1.87) / SAMPLE_RATE
                    phase3 += 2.0 * PI * (cavityHz * 0.54) / SAMPLE_RATE

                    lpY1 += 0.34 * (pink - lpY1)
                    val capClick = (lpY1 * 0.85 + white * 0.18) * (snapEnv + returnEnv)
                    val switchWood = (sin(phase1) * 0.42 + sin(phase2) * 0.20 + sin(phase3) * 0.32) * bodyEnv
                    (capClick * 0.88 + switchWood * 0.62)
                }

                com.example.domain.model.SfxCategory.POP -> {
                    // Organic felt-mallet marimba chime vs water-drop acoustic bubble pop
                    val isChime = preset.durationMs >= 170
                    if (isChime) {
                        val attack = 1.0 - exp(-120.0 * sec)
                        val env = attack * exp(-5.4 * t)
                        val f0 = (preset.freqStartHz * (1.0 + pitchJitter)).coerceIn(260.0, 2200.0)
                        phase1 += 2.0 * PI * f0 / SAMPLE_RATE
                        phase2 += 2.0 * PI * (f0 * 2.001) / SAMPLE_RATE
                        phase3 += 2.0 * PI * (f0 * 3.98) / SAMPLE_RATE
                        val feltThud = lpY1.also { lpY1 += 0.22 * (pink - lpY1) } * exp(-85.0 * t) * 0.38
                        val body = sin(phase1) * 0.72 +
                            sin(phase2) * 0.26 * exp(-8.5 * t) +
                            sin(phase3) * 0.09 * exp(-16.0 * t)
                        body * env + feltThud
                    } else {
                        val fSweep = preset.freqStartHz + (preset.freqEndHz - preset.freqStartHz) * (1.0 - exp(-22.0 * t))
                        phase1 += 2.0 * PI * fSweep / SAMPLE_RATE
                        phase2 += 2.0 * PI * (fSweep * 1.98) / SAMPLE_RATE
                        val env = sin(PI * t) * exp(-4.8 * t)
                        val puff = pink * exp(-70.0 * t) * 0.24
                        (sin(phase1) * 0.82 + sin(phase2) * 0.15) * env + puff
                    }
                }

                com.example.domain.model.SfxCategory.CINEMA -> {
                    // Warm orchestral strings & low brass swell (multi-detuned chorus + subtle hall breath, zero static organ drone)
                    val arch = (sin(PI * t)).coerceAtLeast(0.0)
                    val swell = arch * arch * 0.86 + 0.14 * exp(-2.0 * t)
                    val fRoot = (preset.freqStartHz + (preset.freqEndHz - preset.freqStartHz) * t * 0.38)
                        .coerceIn(72.0, 680.0)
                    phase1 += 2.0 * PI * fRoot / SAMPLE_RATE
                    phase2 += 2.0 * PI * (fRoot * 0.9965) / SAMPLE_RATE // -6 cents chorus warmth
                    phase3 += 2.0 * PI * (fRoot * 1.498) / SAMPLE_RATE  // natural 5th
                    phase4 += 2.0 * PI * (fRoot * 2.003) / SAMPLE_RATE  // +3 cents octave shimmer
                    lpY1 += 0.08 * (pink - lpY1)
                    val ensemble = sin(phase1) * 0.36 +
                        sin(phase2) * 0.32 +
                        sin(phase3) * 0.22 +
                        sin(phase4) * 0.14 * arch
                    (ensemble + lpY1 * 0.22) * swell
                }

                com.example.domain.model.SfxCategory.GLITCH -> {
                    // Analog tape flutter + modulated bandpass static bursts (non-metallic)
                    val stepSlot = (t * 11.0).toInt()
                    val stepFrac = (t * 11.0) - stepSlot
                    val grainGate = sin(PI * stepFrac)
                    val grainFreq = (preset.freqStartHz * (0.62 + 0.68 * ((stepSlot * 37 % 11) / 10.0)))
                        .coerceIn(170.0, 2900.0)
                    val w = 2.0 * PI * grainFreq / SAMPLE_RATE
                    val alpha = sin(w) / (2.0 * 3.2)
                    val cosW = cos(w)
                    val a0 = 1.0 + alpha
                    val bp = ((alpha / a0) * pink - (alpha / a0) * bpX2 - ((-2.0 * cosW) / a0) * bpY1 - ((1.0 - alpha) / a0) * bpY2)
                        .coerceIn(-2.0, 2.0)
                    bpX2 = bpX1; bpX1 = pink; bpY2 = bpY1; bpY1 = bp

                    phase1 += 2.0 * PI * (grainFreq * 0.5) / SAMPLE_RATE
                    val tapeFlutter = sin(phase1) * 0.38
                    (bp * 0.95 + tapeFlutter * grainGate + pink * 0.18) * exp(-2.2 * t)
                }
            }

            // Warm 1-pole high-frequency rolloff (>10kHz) to eliminate digital harshness
            lpWarm += 0.62 * (sample - lpWarm)
            val antiClick = when {
                i < fadeInSamples -> i.toDouble() / fadeInSamples
                i >= count - fadeOutSamples -> (count - i).toDouble() / fadeOutSamples
                else -> 1.0
            }.coerceIn(0.0, 1.0)
            val warm = kotlin.math.tanh(lpWarm * 1.32 * volume.toDouble().coerceIn(0.0, 1.6))
            raw[i] = warm * antiClick
        }

        // Acoustic studio early reflections + tail damping
        applyAcousticRoomTail(raw, wetMix = if (preset.durationMs < 140) 0.14 else 0.24)

        // Remove any residual DC offset cleanly and reapply tail anti-click fade
        val mean = raw.average()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val tailFade = if (i >= count - fadeOutSamples) ((count - i).toDouble() / fadeOutSamples).coerceIn(0.0, 1.0) else 1.0
            val centered = ((raw[i] - mean) * tailFade).coerceIn(-0.98, 0.98)
            out[i] = (centered * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun applyAcousticRoomTail(samples: DoubleArray, wetMix: Double) {
        if (samples.size < 64) return
        val d1 = 485
        val d2 = 1013
        val d3 = 1627
        val d4 = 2381
        val dry = samples.copyOf()
        var dampLp = 0.0
        for (i in samples.indices) {
            val r1 = if (i >= d1) dry[i - d1] * 0.42 else 0.0
            val r2 = if (i >= d2) dry[i - d2] * 0.28 else 0.0
            val r3 = if (i >= d3) dry[i - d3] * 0.18 else 0.0
            val r4 = if (i >= d4) dry[i - d4] * 0.11 else 0.0
            val reflection = r1 + r2 + r3 + r4
            dampLp += 0.38 * (reflection - dampLp)
            samples[i] = (dry[i] * (1.0 - wetMix * 0.25) + dampLp * wetMix).coerceIn(-0.98, 0.98)
        }
    }

    /**
     * Warm felt-piano + cinematic string pad synthesizer (Dm9 -> Bbmaj7 -> Fmaj7 -> C6 chord cycle).
     * Shared across live preview, streaming AAC export, and AudioExportMixer fallback so music
     * sounds organic and musical rather than a static sine drone.
     */
    class AmbientMusicSynth(
        private val sampleRate: Int = SAMPLE_RATE,
        private val seed: Int = 7
    ) {
        private val chordRoots = doubleArrayOf(146.83, 116.54, 174.61, 130.81) // D3, Bb2, F3, C3
        private val chordRatios = arrayOf(
            doubleArrayOf(1.0, 1.189, 1.498, 2.245), // Dm9
            doubleArrayOf(1.0, 1.260, 1.498, 1.888), // Bbmaj7
            doubleArrayOf(1.0, 1.260, 1.498, 1.888), // Fmaj7
            doubleArrayOf(1.0, 1.260, 1.498, 1.682)  // C6
        )
        private val transposeFactor = 1.0 + ((seed % 5) - 2) * 0.025
        private val chordDurSec = 3.6
        private var lpState = 0.0

        fun nextSample(sampleIndex: Long): Float {
            val sec = sampleIndex.toDouble() / sampleRate
            val totalCycle = chordDurSec * chordRoots.size
            val cycleSec = sec % totalCycle
            val chordIdx = ((cycleSec / chordDurSec).toInt()).coerceIn(0, chordRoots.lastIndex)
            val localSec = cycleSec - (chordIdx * chordDurSec)
            val root = chordRoots[chordIdx] * transposeFactor
            val ratios = chordRatios[chordIdx]

            // Smooth crossfade envelope per chord bar so changes never click
            val barFadeIn = (localSec / 0.18).coerceIn(0.0, 1.0)
            val barFadeOut = ((chordDurSec - localSec) / 0.24).coerceIn(0.0, 1.0)
            val padEnv = barFadeIn * barFadeOut * (0.68 + 0.32 * sin(2.0 * PI * 0.18 * sec))

            // Warm bowed-pad voices with gentle detune
            val f1 = root * 0.5 * ratios[0]
            val f2 = root * ratios[1]
            val f3 = root * ratios[2]
            val f4 = root * ratios[3]
            val pad = (
                0.38 * sin(2.0 * PI * f1 * sec) +
                    0.22 * sin(2.0 * PI * (f1 * 1.003) * sec) +
                    0.18 * sin(2.0 * PI * f2 * sec) +
                    0.18 * sin(2.0 * PI * f3 * sec) +
                    0.12 * sin(2.0 * PI * f4 * sec)
                ) * padEnv

            // Gentle felt-piano arpeggio plucks every 0.9s (4 soft notes per chord)
            val stepSec = 0.9
            val noteIdx = ((localSec / stepSec).toInt()).coerceIn(0, 3)
            val noteLocal = localSec - (noteIdx * stepSec)
            val noteFreq = root * 2.0 * ratios[noteIdx]
            val feltEnv = (1.0 - exp(-65.0 * noteLocal)) * exp(-2.9 * noteLocal)
            val feltNote = (
                0.70 * sin(2.0 * PI * noteFreq * noteLocal) +
                    0.20 * sin(2.0 * PI * (noteFreq * 2.0) * noteLocal) * exp(-5.0 * noteLocal)
                ) * feltEnv * 0.34

            val rawMix = pad + feltNote
            lpState += 0.22 * (rawMix - lpState)
            return (kotlin.math.tanh(lpState * 1.25) * 0.28).toFloat()
        }

        fun fillShortArray(out: ShortArray, startSample: Long = 0L) {
            for (i in out.indices) {
                val v = nextSample(startSample + i).toDouble().coerceIn(-0.95, 0.95)
                out[i] = (v * Short.MAX_VALUE).toInt().toShort()
            }
        }
    }

    /**
     * Real-time voice clarity DSP: 85Hz rumble high-pass + smooth downward noise expander
     * for cleaner spoken voiceovers without metallic noise-gate pumping.
     */
    class VoiceCleanseFilter(sampleRate: Int = SAMPLE_RATE) {
        private val hpAlpha = (1.0 / (1.0 + (2.0 * PI * 85.0 / sampleRate))).toFloat()
        private var hpPrevIn = 0f
        private var hpPrevOut = 0f
        private var env = 0f
        private val attackCoef = exp(-1.0 / (0.004 * sampleRate)).toFloat()
        private val releaseCoef = exp(-1.0 / (0.065 * sampleRate)).toFloat()
        private val noiseThreshold = 0.0085f // ~ -41 dBFS

        fun processSample(input: Float): Float {
            val hp = hpAlpha * (hpPrevOut + input - hpPrevIn)
            hpPrevIn = input
            hpPrevOut = hp

            val mag = abs(hp)
            env = if (mag > env) {
                attackCoef * env + (1f - attackCoef) * mag
            } else {
                releaseCoef * env + (1f - releaseCoef) * mag
            }
            val expanderGain = if (env >= noiseThreshold) {
                1f
            } else {
                val ratio = (env / noiseThreshold).coerceIn(0f, 1f)
                0.22f + 0.78f * (ratio * ratio)
            }
            return (hp * expanderGain).coerceIn(-1.2f, 1.2f)
        }
    }

    /**
     * Computes real-time effective Music gain considering Auto-Ducking when any Voiceover is active,
     * plus Fade-In and Fade-Out envelopes.
     */
    fun computeEffectiveAudioGain(
        clip: TimelineClip,
        project: StudioProject,
        playheadMs: Long
    ): Float {
        if (clip.isHidden || clip.audioConfig.isMuted) return 0f
        if (playheadMs < clip.startMs || playheadMs > clip.endMs ||
            (playheadMs == clip.endMs && clip.endMs < project.totalDurationMs)
        ) return 0f

        val anySoloActive = project.clips.any {
            !it.isHidden && !it.audioConfig.isMuted && it.audioConfig.isSolo &&
                (it.trackType == TrackType.VIDEO || it.trackType == TrackType.VOICEOVER || it.trackType == TrackType.MUSIC)
        }
        if (anySoloActive && !clip.audioConfig.isSolo) return 0f

        val localMs = playheadMs - clip.startMs
        val remMs = clip.endMs - playheadMs

        var gain = clip.audioConfig.volume * project.masterVolume

        // Fade In
        if (clip.audioConfig.fadeInMs > 0 && localMs < clip.audioConfig.fadeInMs) {
            gain *= (localMs.toFloat() / clip.audioConfig.fadeInMs.toFloat()).coerceIn(0f, 1f)
        }
        // Fade Out
        if (clip.audioConfig.fadeOutMs > 0 && remMs < clip.audioConfig.fadeOutMs) {
            gain *= (remMs.toFloat() / clip.audioConfig.fadeOutMs.toFloat()).coerceIn(0f, 1f)
        }

        // Smooth Attack/Release Auto-Ducking: Music smoothly lowers during Voiceover and swells back up
        if (clip.trackType == TrackType.MUSIC && clip.audioConfig.autoDuckingEnabled) {
            val floor = clip.audioConfig.duckingFloor.coerceIn(0.05f, 0.9f)
            val attackMs = 250L
            val releaseMs = 350L
            var minDuckFactor = 1f
            project.clips.filter { it.trackType == TrackType.VOICEOVER && !it.isHidden && !it.audioConfig.isMuted }.forEach { vo ->
                val factor = when {
                    playheadMs in vo.startMs..vo.endMs -> floor
                    playheadMs in (vo.startMs - attackMs) until vo.startMs -> {
                        val t = (playheadMs - (vo.startMs - attackMs)).toFloat() / attackMs
                        1f - (1f - floor) * t
                    }
                    playheadMs in (vo.endMs + 1L)..(vo.endMs + releaseMs) -> {
                        val t = (playheadMs - vo.endMs).toFloat() / releaseMs
                        floor + (1f - floor) * t
                    }
                    else -> 1f
                }
                if (factor < minDuckFactor) minDuckFactor = factor
            }
            gain *= minDuckFactor
        }

        // Noise reduction clarity boost for Voiceover
        if (clip.trackType == TrackType.VOICEOVER && clip.audioConfig.noiseReductionEnabled) {
            gain *= 1.08f
        }

        return gain.coerceIn(0f, 2.2f)
    }

    fun playRecordedFile(path: String) {
        stopAllPreviews()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()
                setOnCompletionListener { mp ->
                    synchronized(sfxLock) {
                        if (activeRecordedPlayer === mp) activeRecordedPlayer = null
                    }
                    mp.release()
                }
            }
            synchronized(sfxLock) {
                activeRecordedPlayer = player
            }
            player
        }
    }
}

class VoiceoverRecorder(private val context: Context) {

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var isRecordingFlag = false

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _liveAmplitude = MutableStateFlow(0f)
    val liveAmplitude: StateFlow<Float> = _liveAmplitude.asStateFlow()

    private var outputFile: File? = null

    @SuppressLint("MissingPermission")
    fun startRecording(onComplete: (filePath: String, durationMs: Long) -> Unit) {
        if (isRecordingFlag) return
        val dir = File(context.filesDir, "voiceovers").apply { mkdirs() }
        val file = File(dir, "vo_${System.currentTimeMillis()}.wav")
        outputFile = file

        val sampleRate = 44100
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        audioRecord = recorder
        isRecordingFlag = true
        _isRecording.value = true
        val startedAt = System.currentTimeMillis()

        recordJob = CoroutineScope(Dispatchers.IO).launch {
            val pcmBuffer = ShortArray(bufferSize / 2)
            FileOutputStream(file).use { fos ->
                // Write placeholder 44-byte WAV header
                fos.write(ByteArray(44))
                var totalAudioBytes = 0L
                recorder.startRecording()

                while (isActive && isRecordingFlag) {
                    val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                    if (read > 0) {
                        var peak = 0
                        val byteBuf = ByteArray(read * 2)
                        for (i in 0 until read) {
                            val s = pcmBuffer[i]
                            val a = abs(s.toInt())
                            if (a > peak) peak = a
                            byteBuf[i * 2] = (s.toInt() and 0xFF).toByte()
                            byteBuf[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                        }
                        _liveAmplitude.value = (peak / 32767f).coerceIn(0f, 1f)
                        fos.write(byteBuf)
                        totalAudioBytes += byteBuf.size
                    }
                }
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                writeWavHeader(file, totalAudioBytes, sampleRate)
            }

            val durMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1000L)
            _liveAmplitude.value = 0f
            _isRecording.value = false
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onComplete(file.absolutePath, durMs)
            }
        }
    }

    fun stopRecording() {
        isRecordingFlag = false
    }

    private fun writeWavHeader(file: File, totalAudioLen: Long, sampleRate: Int) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * 2L
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.writeBytes("RIFF")
            raf.writeInt(Integer.reverseBytes(totalDataLen.toInt()))
            raf.writeBytes("WAVEfmt ")
            raf.writeInt(Integer.reverseBytes(16))
            raf.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt())
            raf.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt())
            raf.writeInt(Integer.reverseBytes(sampleRate))
            raf.writeInt(Integer.reverseBytes(byteRate.toInt()))
            raf.writeShort(java.lang.Short.reverseBytes(2.toShort()).toInt())
            raf.writeShort(java.lang.Short.reverseBytes(16.toShort()).toInt())
            raf.writeBytes("data")
            raf.writeInt(Integer.reverseBytes(totalAudioLen.toInt()))
        }
    }
}

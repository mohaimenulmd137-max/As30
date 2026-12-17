package com.example.domain.engine

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.roundToInt

sealed class AudioExtractionResult {
    data class Success(
        val outputFilePath: String,
        val durationMs: Long,
        val displayLabel: String,
        val wasExtractedFromVideo: Boolean
    ) : AudioExtractionResult()

    data object NoAudioTrack : AudioExtractionResult()
    data class Error(val reason: String) : AudioExtractionResult()
}

data class UriMediaTrackSummary(
    val hasVideo: Boolean,
    val hasAudio: Boolean,
    val audioMime: String?,
    val durationMs: Long,
    val displayName: String?
)

/**
 * Extracts audio tracks from video files (or video-containing documents) into app-private `.m4a`
 * (lossless remux for AAC/MP4) or 16-bit PCM `.wav` (universal MediaCodec decode fallback for Opus,
 * Vorbis, MP3, AMR, FLAC, etc.) so extracted audio works identically in live preview and MP4 export.
 */
object VideoAudioExtractor {

    private const val EXTRACTED_AUDIO_DIR = "extracted_audio"
    private const val CODEC_TIMEOUT_US = 12_000L

    fun inspectUriTracks(context: Context, sourceUriOrPath: String): UriMediaTrackSummary {
        val uri = runCatching { Uri.parse(sourceUriOrPath) }.getOrNull()
        val mimeHint = if (uri != null && (sourceUriOrPath.startsWith("content://") || sourceUriOrPath.startsWith("file://"))) {
            runCatching { context.contentResolver.getType(uri) }.getOrNull()
        } else null
        val displayName = uri?.let { resolveDisplayName(context, it) }

        var hasVideo = mimeHint?.startsWith("video/") == true
        var hasAudio = false
        var audioMime: String? = null
        var maxDurUs = 0L

        val extractor = MediaExtractor()
        try {
            if (MediaProbeHelper.setExtractorDataSource(context, extractor, sourceUriOrPath)) {
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        hasVideo = true
                    } else if (mime.startsWith("audio/") && !hasAudio) {
                        hasAudio = true
                        audioMime = mime
                    }
                    if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        maxDurUs = maxOf(maxDurUs, fmt.getLong(MediaFormat.KEY_DURATION))
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { extractor.release() }
        }

        val durationMs = if (maxDurUs > 0L) {
            (maxDurUs / 1000L).coerceIn(500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
        } else if (uri != null) {
            MediaProbeHelper.probeDurationMs(context, uri, fallbackMs = 6_000L)
        } else 6_000L

        return UriMediaTrackSummary(
            hasVideo = hasVideo,
            hasAudio = hasAudio,
            audioMime = audioMime,
            durationMs = durationMs,
            displayName = displayName
        )
    }

    fun extractAudioFromSource(
        context: Context,
        sourceUriOrPath: String,
        customLabel: String? = null
    ): AudioExtractionResult {
        val summary = inspectUriTracks(context, sourceUriOrPath)
        if (!summary.hasAudio) {
            return AudioExtractionResult.NoAudioTrack
        }

        val outDir = File(context.filesDir, EXTRACTED_AUDIO_DIR).apply { mkdirs() }
        val baseTitle = customLabel?.takeIf { it.isNotBlank() }
            ?: summary.displayName?.let { "${it.substringBeforeLast('.')} (অডিও)" }
            ?: "ভিডিও অডিও"

        val idToken = UUID.randomUUID().toString().take(10)
        val audioMime = summary.audioMime ?: ""
        val canRemuxM4a = audioMime.equals("audio/mp4a-latm", ignoreCase = true) ||
            audioMime.equals("audio/mp4", ignoreCase = true)

        if (canRemuxM4a) {
            val m4aOut = File(outDir, "ex_${idToken}.m4a")
            val remuxDur = remuxAudioTrackToM4a(context, sourceUriOrPath, m4aOut)
            if (remuxDur != null && m4aOut.exists() && m4aOut.length() > 128L) {
                val probedDur = runCatching {
                    MediaProbeHelper.probeDurationMs(context, Uri.fromFile(m4aOut), remuxDur)
                }.getOrDefault(remuxDur).coerceIn(500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS)
                return AudioExtractionResult.Success(
                    outputFilePath = m4aOut.absolutePath,
                    durationMs = probedDur,
                    displayLabel = baseTitle,
                    wasExtractedFromVideo = summary.hasVideo
                )
            }
            runCatching { m4aOut.delete() }
        }

        val wavOut = File(outDir, "ex_${idToken}.wav")
        val wavDur = decodeAudioTrackToWav(context, sourceUriOrPath, wavOut)
        if (wavDur != null && wavOut.exists() && wavOut.length() > 44L) {
            return AudioExtractionResult.Success(
                outputFilePath = wavOut.absolutePath,
                durationMs = wavDur.coerceIn(500L, MediaProbeHelper.MAX_TIMELINE_DURATION_MS),
                displayLabel = baseTitle,
                wasExtractedFromVideo = summary.hasVideo
            )
        }
        runCatching { wavOut.delete() }
        return AudioExtractionResult.Error("অডিও ফরম্যাট এক্সট্রাক্ট করা যায়নি")
    }

    private fun remuxAudioTrackToM4a(
        context: Context,
        sourceUriOrPath: String,
        outFile: File
    ): Long? {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            if (!MediaProbeHelper.setExtractorDataSource(context, extractor, sourceUriOrPath)) {
                return null
            }
            var audioIdx = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioIdx = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioIdx < 0 || audioFormat == null) return null

            extractor.selectTrack(audioIdx)
            val maxInput = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
            } else {
                256 * 1024
            }
            var sampleBuf = ByteBuffer.allocate(maxInput)
            val bufferInfo = MediaCodec.BufferInfo()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outTrackIdx = muxer.addTrack(audioFormat)
            muxer.start()
            muxerStarted = true

            var firstPtsUs = -1L
            var lastWrittenPtsUs = -1L
            var sampleCount = 0

            while (true) {
                sampleBuf.clear()
                var readSize = extractor.readSampleData(sampleBuf, 0)
                if (readSize < 0) break

                // Grow buffer cleanly if a container packet exceeds initial estimate
                if (readSize > sampleBuf.capacity()) {
                    sampleBuf = ByteBuffer.allocate(readSize * 2)
                    readSize = extractor.readSampleData(sampleBuf, 0)
                    if (readSize < 0) break
                }

                val rawPtsUs = extractor.sampleTime.coerceAtLeast(0L)
                if (firstPtsUs < 0L) firstPtsUs = rawPtsUs
                val relPtsUs = (rawPtsUs - firstPtsUs).coerceAtLeast(0L)
                val monotonicPtsUs = if (relPtsUs <= lastWrittenPtsUs) lastWrittenPtsUs + 1L else relPtsUs

                bufferInfo.offset = 0
                bufferInfo.size = readSize
                bufferInfo.presentationTimeUs = monotonicPtsUs
                @Suppress("DEPRECATION")
                bufferInfo.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_SYNC_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(outTrackIdx, sampleBuf, bufferInfo)
                lastWrittenPtsUs = monotonicPtsUs
                sampleCount++
                extractor.advance()
            }

            if (sampleCount == 0) return null
            val fmtDurMs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION) / 1000L
            } else 0L
            val writtenDurMs = (lastWrittenPtsUs / 1000L).coerceAtLeast(fmtDurMs)
            return writtenDurMs.coerceAtLeast(500L)
        } catch (_: Throwable) {
            return null
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun decodeAudioTrackToWav(
        context: Context,
        sourceUriOrPath: String,
        outFile: File
    ): Long? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var fos: FileOutputStream? = null
        try {
            if (!MediaProbeHelper.setExtractorDataSource(context, extractor, sourceUriOrPath)) {
                return null
            }
            var audioIdx = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioIdx = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioIdx < 0 || audioFormat == null) return null
            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return null
            extractor.selectTrack(audioIdx)

            var sampleRate = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
            } else 44100
            var channelCount = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            } else 2
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            fos = FileOutputStream(outFile)
            fos.write(buildWavHeader(sampleRate = sampleRate, channels = channelCount, dataBytes = 0L))

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var totalDataBytes = 0L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val pcm16 = convertDecodedPcmToStereoOrMono16Bit(
                                buffer = outBuf,
                                byteCount = bufferInfo.size,
                                sourceChannels = channelCount,
                                pcmEncoding = pcmEncoding
                            )
                            if (pcm16.isNotEmpty()) {
                                fos.write(pcm16)
                                totalDataBytes += pcm16.size
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            fos.flush()
            fos.close()
            fos = null

            if (totalDataBytes <= 0L) return null
            val outChannels = channelCount.coerceIn(1, 2)
            patchWavFileHeader(outFile, sampleRate, outChannels, totalDataBytes)

            val bytesPerSec = sampleRate.toLong() * outChannels.toLong() * 2L
            val durMs = if (bytesPerSec > 0L) (totalDataBytes * 1000L) / bytesPerSec else 5_000L
            return durMs.coerceAtLeast(500L)
        } catch (_: Throwable) {
            return null
        } finally {
            runCatching { fos?.close() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    internal fun convertDecodedPcmToStereoOrMono16Bit(
        buffer: ByteBuffer,
        byteCount: Int,
        sourceChannels: Int,
        pcmEncoding: Int
    ): ByteArray {
        val dup = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
        val outChannels = sourceChannels.coerceIn(1, 2)
        val isFloat = pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT

        if (!isFloat && pcmEncoding == AudioFormat.ENCODING_PCM_16BIT && sourceChannels in 1..2) {
            val out = ByteArray(byteCount)
            dup.get(out)
            return out
        }

        if (isFloat) {
            val totalFloats = byteCount / 4
            val frames = totalFloats / sourceChannels.coerceAtLeast(1)
            val out = ByteArray(frames * outChannels * 2)
            val outBuf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
            for (f in 0 until frames) {
                if (outChannels == 1) {
                    val sample = (dup.float.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
                    outBuf.putShort(sample)
                    for (c in 1 until sourceChannels) dup.float
                } else {
                    val l = (dup.float.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
                    val r = (dup.float.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
                    outBuf.putShort(l)
                    outBuf.putShort(r)
                    for (c in 2 until sourceChannels) dup.float
                }
            }
            return out
        }

        if (pcmEncoding == AudioFormat.ENCODING_PCM_8BIT) {
            val frames = byteCount / sourceChannels.coerceAtLeast(1)
            val out = ByteArray(frames * outChannels * 2)
            val outBuf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
            for (f in 0 until frames) {
                for (c in 0 until sourceChannels) {
                    val unsignedByte = dup.get().toInt() and 0xFF
                    if (c < outChannels) {
                        val s16 = ((unsignedByte - 128) shl 8).coerceIn(-32768, 32767).toShort()
                        outBuf.putShort(s16)
                    }
                }
            }
            return out
        }

        // Multi-channel (>2) 16-bit downmix to stereo
        val totalShorts = byteCount / 2
        val frames = totalShorts / sourceChannels.coerceAtLeast(1)
        val out = ByteArray(frames * outChannels * 2)
        val outBuf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (f in 0 until frames) {
            for (c in 0 until sourceChannels) {
                val s = dup.short
                if (c < outChannels) outBuf.putShort(s)
            }
        }
        return out
    }

    internal fun buildWavHeader(sampleRate: Int, channels: Int, dataBytes: Long): ByteArray {
        val safeChannels = channels.coerceIn(1, 2)
        val byteRate = sampleRate.toLong() * safeChannels * 2L
        val riffSize = (36L + dataBytes).coerceAtMost(UInt.MAX_VALUE.toLong()).toInt()
        val dataChunkSize = dataBytes.coerceAtMost(UInt.MAX_VALUE.toLong()).toInt()

        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(riffSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // Subchunk1Size for PCM
            putShort(1) // PCM format
            putShort(safeChannels.toShort())
            putInt(sampleRate)
            putInt(byteRate.toInt())
            putShort((safeChannels * 2).toShort()) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataChunkSize)
        }.array()
    }

    internal fun patchWavFileHeader(wavFile: File, sampleRate: Int, channels: Int, dataBytes: Long) {
        val header = buildWavHeader(sampleRate = sampleRate, channels = channels, dataBytes = dataBytes)
        RandomAccessFile(wavFile, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }

    internal fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }
}

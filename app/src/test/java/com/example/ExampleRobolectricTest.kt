package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ProjectSerializer
import com.example.domain.engine.AudioExportMixer
import com.example.domain.model.AnimationDirection
import com.example.domain.model.AnimationEasingType
import com.example.domain.model.AnimationSlotConfig
import com.example.domain.model.AudioConfig
import com.example.domain.model.BorderConfig
import com.example.domain.model.BorderShapeStyle
import com.example.domain.model.ClipAnimationProfile
import com.example.domain.model.PresetCatalog
import com.example.domain.model.StudioProject
import com.example.domain.model.StudioTextAlign
import com.example.domain.model.TextLayerConfig
import com.example.domain.model.TimelineClip
import com.example.domain.model.TrackType
import com.example.domain.model.UserAnimationPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ChitraFlow Studio", appName)
    }

    @Test
    fun `project serializer roundtrips VFX, 60-bar charts, comparison grids, and investigative doc tools`() {
        val doc = PresetCatalog.buildAutoInvestigativeDocumentary("Roundtrip Test", "Investigation Details")
        val entity = ProjectSerializer.toEntity(doc)
        val restored = ProjectSerializer.fromEntity(entity)

        assertEquals(doc.name, restored.name)
        assertEquals(doc.clips.size, restored.clips.size)
        assertEquals(doc.trackLayers.size, restored.trackLayers.size)
        assertEquals(doc.showSafeZoneGuides, restored.showSafeZoneGuides)
        assertEquals(doc.masterVolume, restored.masterVolume, 0.001f)
    }

    @Test
    fun `project serializer preserves formatted text gradient, stroke, alignment, and custom font`() {
        val styledClip = TimelineClip(
            trackType = TrackType.TEXT,
            title = "স্টাইলড টেক্সট",
            startMs = 0L,
            durationMs = 4000L,
            textConfig = TextLayerConfig(
                text = "বাংলা ফর্মেটেড শিরোনাম",
                stylePresetId = "style_cyber_electric",
                useGradient = true,
                gradientStartHex = 0xFF00E5FF,
                gradientEndHex = 0xFFA77BFF,
                strokeColorHex = 0xFF090D16,
                strokeWidthPx = 4.5f,
                shadowRadius = 18f,
                shadowColorHex = 0xCC7C3AED,
                letterSpacingSp = 2.0f,
                lineHeightMult = 1.4f,
                textAlign = StudioTextAlign.LEFT,
                backgroundPill = true,
                pillColorHex = 0xDC112233,
                pillCornerDp = 16f,
                customFontPath = "/data/user/0/app/files/custom_fonts/test.ttf",
                customFontName = "SolaimanLipi"
            )
        )
        val proj = StudioProject(name = "Text Format Test", clips = listOf(styledClip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))
        val restoredText = restored.clips.first().textConfig!!

        assertEquals("style_cyber_electric", restoredText.stylePresetId)
        assertTrue(restoredText.useGradient)
        assertEquals(0xFF00E5FF, restoredText.gradientStartHex)
        assertEquals(0xFFA77BFF, restoredText.gradientEndHex)
        assertEquals(4.5f, restoredText.strokeWidthPx, 0.01f)
        assertEquals(18f, restoredText.shadowRadius, 0.01f)
        assertEquals(2.0f, restoredText.letterSpacingSp, 0.01f)
        assertEquals(1.4f, restoredText.lineHeightMult, 0.01f)
        assertEquals(StudioTextAlign.LEFT, restoredText.textAlign)
        assertEquals(16f, restoredText.pillCornerDp, 0.01f)
        assertEquals("/data/user/0/app/files/custom_fonts/test.ttf", restoredText.customFontPath)
        assertEquals("SolaimanLipi", restoredText.customFontName)
    }

    @Test
    fun `audio export mixer mixes music ambient pad and locked sfx into non-silent pcm`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val musicClip = TimelineClip(
            trackType = TrackType.MUSIC,
            title = "BGM",
            startMs = 0L,
            durationMs = 2000L,
            lockedSfxId = "sfx_whoosh_0",
            audioConfig = AudioConfig(volume = 1.0f, fadeInMs = 100L, fadeOutMs = 100L)
        )
        val proj = StudioProject(name = "Audio Mix Test", totalDurationMs = 2000L, clips = listOf(musicClip))
        val pcm = AudioExportMixer.mixProjectAudioPcm(context, proj)
        assertTrue(pcm.size >= AudioExportMixer.SAMPLE_RATE * 2)
        assertTrue(pcm.any { it.toInt() != 0 })
    }

    @Test
    fun `green screen chroma key removes green background and keeps subject opaque`() {
        val bmp = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
        // Left half bright green screen, right half crimson subject
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                val c = if (x < 2) android.graphics.Color.rgb(10, 235, 20) else android.graphics.Color.rgb(210, 40, 55)
                bmp.setPixel(x, y, c)
            }
        }
        val keyed = com.example.domain.engine.TransitionAndChromaEngine.applyGreenScreenChromaKey(bmp, 0.55f)
        assertEquals(0, android.graphics.Color.alpha(keyed.getPixel(0, 0)))
        assertEquals(255, android.graphics.Color.alpha(keyed.getPixel(3, 2)))
        bmp.recycle()
        keyed.recycle()
    }

    @Test
    fun `project serializer roundtrips laneIndex, borderConfig, animationProfile, audio Mute Solo, and user animation presets`() {
        val profile = ClipAnimationProfile(
            inSlot = AnimationSlotConfig("text_word_pop", enabled = true, durationMs = 1200L, direction = AnimationDirection.TOP, easing = AnimationEasingType.CUBIC_BEZIER, bezierX1 = 0.2f, bezierY1 = 0.9f),
            loopSlot = AnimationSlotConfig("loop_glow", enabled = true, durationMs = 2200L, repeatCount = 3),
            outSlot = AnimationSlotConfig("out_blur_out", enabled = true, durationMs = 800L),
            blurRadius = 6f,
            shadowStrength = 1.1f,
            skewX = -0.2f,
            skewY = 0.1f,
            perspective = 25f,
            anchorX = 0.3f,
            anchorY = 0.7f
        )
        val clip = TimelineClip(
            trackType = TrackType.TEXT,
            laneIndex = 2,
            title = "SubLayer Text",
            startMs = 500L,
            durationMs = 5000L,
            animationProfile = profile,
            borderConfig = BorderConfig(
                style = BorderShapeStyle.DOUBLE_FRAME,
                thicknessDp = 6f,
                colorHex = 0xFFFFB300,
                secondaryColorHex = 0xFF00E5FF,
                glowRadius = 14f,
                cornerRadiusDp = 18f,
                insetPercent = 0.05f
            ),
            audioConfig = AudioConfig(volume = 1.6f, isMuted = true, isSolo = true)
        )
        val proj = StudioProject(name = "Phase12 Roundtrip", clips = listOf(clip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj)).clips.first()

        assertEquals(2, restored.laneIndex)
        assertEquals(BorderShapeStyle.DOUBLE_FRAME, restored.borderConfig.style)
        assertEquals(14f, restored.borderConfig.glowRadius, 0.01f)
        assertEquals("text_word_pop", restored.animationProfile.inSlot.animationId)
        assertEquals(AnimationDirection.TOP, restored.animationProfile.inSlot.direction)
        assertTrue(restored.animationProfile.loopSlot.enabled)
        assertEquals(25f, restored.animationProfile.perspective, 0.01f)
        assertTrue(restored.audioConfig.isMuted)
        assertTrue(restored.audioConfig.isSolo)

        val presets = listOf(UserAnimationPreset(name = "My Gold Reveal", profile = profile))
        val restoredPresets = ProjectSerializer.userPresetsFromJsonString(ProjectSerializer.userPresetsToJsonString(presets))
        assertEquals(1, restoredPresets.size)
        assertEquals("My Gold Reveal", restoredPresets.first().name)
        assertEquals("loop_glow", restoredPresets.first().profile.loopSlot.animationId)
    }

    @Test
    fun `audio export mixer silences muted music track when no unmuted sources exist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mutedMusic = TimelineClip(
            trackType = TrackType.MUSIC,
            title = "Muted BGM",
            startMs = 0L,
            durationMs = 1000L,
            audioConfig = AudioConfig(volume = 1.0f, isMuted = true)
        )
        val proj = StudioProject(name = "Muted Audio Test", totalDurationMs = 1000L, clips = listOf(mutedMusic))
        val pcm = AudioExportMixer.mixProjectAudioPcm(context, proj)
        assertTrue(pcm.all { it.toInt() == 0 })
    }

    @Test
    fun `project serializer roundtrips dual transitions, ChartPaletteTheme, MapRadarStyle, coordinates, and God Rays VFX`() {
        val chartClip = TimelineClip(
            trackType = TrackType.GRAPHICS,
            title = "Chart Pro",
            startMs = 0L,
            durationMs = 5000L,
            transitionIn = com.example.domain.model.TransitionType.SLIDE_WARP,
            transitionOut = com.example.domain.model.TransitionType.SPIN_FLASH,
            transitionInDurationMs = 900L,
            transitionOutDurationMs = 1100L,
            chartConfig = com.example.domain.model.ComparisonChartConfig(
                title = "GDP তুলনা",
                unitSuffix = "$",
                barCount = 15,
                paletteTheme = com.example.domain.model.ChartPaletteTheme.DOC_GOLD,
                bars = PresetCatalog.generateDefaultBars(15)
            )
        )
        val mapClip = TimelineClip(
            trackType = TrackType.GRAPHICS,
            laneIndex = 1,
            title = "Radar Route",
            startMs = 0L,
            durationMs = 6000L,
            investigativeConfig = com.example.domain.model.InvestigativeDocConfig(
                toolType = com.example.domain.model.InvestigativeToolType.MAP_RADAR_ROUTE,
                headline = "নৌপথ রুট",
                pointALabel = "খুলনা",
                pointBLabel = "চট্টগ্রাম",
                pointAX = 0.18f,
                pointAY = 0.72f,
                pointBX = 0.84f,
                pointBY = 0.32f,
                pointCLabel = "বরিশাল",
                pointCX = 0.48f,
                pointCY = 0.60f,
                useWaypointC = true,
                distanceLabel = "৩১০ কি.মি.",
                mapStyle = com.example.domain.model.MapRadarStyle.MARITIME_NAVAL
            )
        )
        val vfxClip = TimelineClip(
            trackType = TrackType.VFX,
            title = "God Rays",
            startMs = 0L,
            durationMs = 6000L,
            vfxConfig = com.example.domain.model.VfxConfig(
                effectType = com.example.domain.model.VfxEffectType.VOLUMETRIC_GOD_RAYS,
                intensity = 0.8f,
                speed = 1.4f
            )
        )

        val proj = StudioProject(name = "Phase 3 & 4", clips = listOf(chartClip, mapClip, vfxClip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))

        val rChart = restored.clips[0]
        assertEquals(com.example.domain.model.TransitionType.SLIDE_WARP, rChart.transitionIn)
        assertEquals(com.example.domain.model.TransitionType.SPIN_FLASH, rChart.transitionOut)
        assertEquals(900L, rChart.transitionInDurationMs)
        assertEquals(1100L, rChart.transitionOutDurationMs)
        assertEquals(com.example.domain.model.ChartPaletteTheme.DOC_GOLD, rChart.chartConfig?.paletteTheme)
        assertEquals("$", rChart.chartConfig?.unitSuffix)

        val rMap = restored.clips[1].investigativeConfig!!
        assertEquals(0.18f, rMap.pointAX, 0.001f)
        assertEquals(0.72f, rMap.pointAY, 0.001f)
        assertEquals("বরিশাল", rMap.pointCLabel)
        assertTrue(rMap.useWaypointC)
        assertEquals("৩১০ কি.মি.", rMap.distanceLabel)
        assertEquals(com.example.domain.model.MapRadarStyle.MARITIME_NAVAL, rMap.mapStyle)

        val rVfx = restored.clips[2].vfxConfig!!
        assertEquals(com.example.domain.model.VfxEffectType.VOLUMETRIC_GOD_RAYS, rVfx.effectType)
    }

    @Test
    fun `project serializer roundtrips zero-item custom chart and all 7 ChartVisualStyle options`() {
        val emptyChartClip = TimelineClip(
            trackType = TrackType.GRAPHICS,
            title = "Zero Start Chart",
            startMs = 0L,
            durationMs = 4000L,
            chartConfig = com.example.domain.model.ComparisonChartConfig(
                title = "Empty Custom Chart",
                barCount = 0,
                chartStyle = com.example.domain.model.ChartVisualStyle.AREA_WAVE,
                bars = emptyList()
            )
        )
        val styleClips = com.example.domain.model.ChartVisualStyle.entries.mapIndexed { idx, style ->
            TimelineClip(
                trackType = TrackType.GRAPHICS,
                title = style.name,
                startMs = idx * 1000L,
                durationMs = 3000L,
                chartConfig = com.example.domain.model.ComparisonChartConfig(
                    title = style.labelBn,
                    barCount = 3,
                    chartStyle = style,
                    isHorizontal = style == com.example.domain.model.ChartVisualStyle.HORIZONTAL_BAR,
                    bars = listOf(
                        com.example.domain.model.ChartBarItem(label = "A", value = 30f, colorHex = 0xFF00E5FF),
                        com.example.domain.model.ChartBarItem(label = "B", value = 55f, colorHex = 0xFFFFB300),
                        com.example.domain.model.ChartBarItem(label = "C", value = 85f, colorHex = 0xFF2CE59B)
                    )
                )
            )
        }
        val proj = StudioProject(name = "Chart Styles Roundtrip", clips = listOf(emptyChartClip) + styleClips)
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))

        val restoredEmpty = restored.clips[0].chartConfig!!
        assertEquals(0, restoredEmpty.barCount)
        assertTrue(restoredEmpty.bars.isEmpty())
        assertEquals(com.example.domain.model.ChartVisualStyle.AREA_WAVE, restoredEmpty.chartStyle)

        com.example.domain.model.ChartVisualStyle.entries.forEachIndexed { idx, expectedStyle ->
            val restoredChart = restored.clips[idx + 1].chartConfig!!
            assertEquals(expectedStyle, restoredChart.chartStyle)
            assertEquals(3, restoredChart.barCount)
        }
    }

    @Test
    fun `audio export mixer renders 10 second multi-track mix with ambient BGM, voiceover, and SFX cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val music = TimelineClip(
            trackType = TrackType.MUSIC,
            title = "BGM 10s",
            startMs = 0L,
            durationMs = 10_000L,
            audioConfig = AudioConfig(volume = 0.9f, autoDuckingEnabled = true)
        )
        val voice = TimelineClip(
            trackType = TrackType.VOICEOVER,
            title = "VO",
            startMs = 2_000L,
            durationMs = 3_000L,
            lockedSfxId = "sfx_whoosh_1",
            audioConfig = AudioConfig(volume = 1.2f)
        )
        val proj = StudioProject(name = "10s Mix", totalDurationMs = 10_000L, clips = listOf(music, voice))
        val pcm = AudioExportMixer.mixProjectAudioPcm(context, proj)
        assertEquals(AudioExportMixer.SAMPLE_RATE * 10, pcm.size)
        assertTrue(pcm.any { it.toInt() != 0 })
    }

    @Test
    fun `project serializer roundtrips sourceDurationMs, trimStartMs, and playbackSpeed accurately`() {
        val videoClip = TimelineClip(
            trackType = TrackType.VIDEO,
            title = "5m Source",
            startMs = 1_500L,
            durationMs = 120_000L,
            sourceDurationMs = 300_000L,
            trimStartMs = 45_000L,
            playbackSpeed = 1.5f
        )
        val proj = StudioProject(name = "Long Media Sync", totalDurationMs = 121_500L, clips = listOf(videoClip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))
        val restoredClip = restored.clips.first()

        assertEquals(300_000L, restoredClip.sourceDurationMs)
        assertEquals(45_000L, restoredClip.trimStartMs)
        assertEquals(1.5f, restoredClip.playbackSpeed, 0.001f)
        assertEquals(120_000L, restoredClip.durationMs)
    }

    @Test
    fun `audio export fingerprint reflects trimStartMs and playbackSpeed changes`() {
        val videoAudio = TimelineClip(
            trackType = TrackType.VIDEO,
            title = "Audio Video",
            startMs = 0L,
            durationMs = 30_000L,
            sourceDurationMs = 60_000L,
            trimStartMs = 0L,
            playbackSpeed = 1.0f,
            mediaSource = com.example.domain.model.MediaSource(uriString = "file:///tmp/demo.mp4", isVideo = true)
        )
        val projA = StudioProject(name = "A", totalDurationMs = 30_000L, clips = listOf(videoAudio))
        val projTrimmed = StudioProject(name = "B", totalDurationMs = 30_000L, clips = listOf(videoAudio.copy(trimStartMs = 10_000L)))
        val projSped = StudioProject(name = "C", totalDurationMs = 15_000L, clips = listOf(videoAudio.copy(durationMs = 15_000L, playbackSpeed = 2.0f)))

        val fpA = AudioExportMixer.buildAudioFingerprint(projA)
        val fpTrim = AudioExportMixer.buildAudioFingerprint(projTrimmed)
        val fpSped = AudioExportMixer.buildAudioFingerprint(projSped)

        assertTrue(fpA != fpTrim)
        assertTrue(fpA != fpSped)
    }

    @Test
    fun `media probe helper formats seconds, minutes, and hours cleanly`() {
        assertEquals("00:30", com.example.domain.engine.MediaProbeHelper.formatDurationReadable(30_000L))
        assertEquals("05:00", com.example.domain.engine.MediaProbeHelper.formatDurationReadable(300_000L))
        assertEquals("1:05:00", com.example.domain.engine.MediaProbeHelper.formatDurationReadable(3_900_000L))
    }

    @Test
    fun `live audio playback engine handles sync, pause, and clearCache safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = com.example.domain.engine.LiveAudioPlaybackEngine()
        val musicClip = TimelineClip(
            trackType = TrackType.MUSIC,
            title = "Ambient Track",
            startMs = 0L,
            durationMs = 60_000L,
            audioConfig = AudioConfig(volume = 0.8f)
        )
        val proj = StudioProject(name = "Live Sync", totalDurationMs = 60_000L, clips = listOf(musicClip))

        engine.syncToPlayhead(context, proj, playheadMs = 5_000L, isPlaying = false, forceSeek = true)
        engine.pause()
        engine.stop()
        engine.clearCache()
    }

    @Test
    fun `project serializer roundtrips full UniversalMapConfig across regions routes markers and text`() {
        val preset = com.example.domain.map.MapPresetCatalog.presets.first {
            it.category == com.example.domain.map.MapPresetCategory.WEATHER
        }
        val customConfig = preset.config.copy(
            projectionMode = com.example.domain.map.MapProjectionMode.GLOBE_3D,
            durationMs = 600_000L,
            speedMultiplier = 1.4f,
            focusSpotlightDim = true,
            showHistoricalYearHud = true,
            startYear = 1947,
            endYear = 1971,
            yearPrefix = "সাল ",
            showLegendBox = true,
            regions = listOf(
                com.example.domain.map.MapRegionLayer(
                    regionId = "div_dhaka",
                    customLabel = "ঢাকা",
                    revealStyle = com.example.domain.map.MapRegionRevealStyle.TERRITORY_EXPAND,
                    startFrac = 0.2f,
                    endFrac = 0.9f
                )
            ),
            textLabels = listOf(
                com.example.domain.map.MapTextLayer(
                    text = "গতিপথ সতর্কতা",
                    lat = 18.5f,
                    lon = 89.2f,
                    showArrowPointer = true
                )
            ),
            educationalCards = listOf(
                com.example.domain.map.MapEducationalCard(
                    title = "তথ্য কার্ড",
                    bodyStats = "ঐতিহাসিক তথ্য",
                    attachToGeo = true,
                    startFrac = 0.1f,
                    endFrac = 0.8f
                )
            )
        )
        val mapClip = TimelineClip(
            trackType = TrackType.GRAPHICS,
            laneIndex = 1,
            title = "🗺️ ${preset.titleBn}",
            startMs = 2_000L,
            durationMs = customConfig.durationMs,
            mapConfig = customConfig
        )
        val proj = StudioProject(name = "Universal Map Test", clips = listOf(mapClip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))
        val restoredMap = restored.clips.first().mapConfig!!

        assertEquals(com.example.domain.map.MapProjectionMode.GLOBE_3D, restoredMap.projectionMode)
        assertEquals(600_000L, restoredMap.durationMs)
        assertEquals(customConfig.themeStyle, restoredMap.themeStyle)
        assertEquals(1.4f, restoredMap.speedMultiplier, 0.001f)
        assertTrue(restoredMap.focusSpotlightDim)
        assertTrue(restoredMap.showHistoricalYearHud)
        assertEquals(1947, restoredMap.startYear)
        assertEquals(1971, restoredMap.endYear)
        assertEquals("সাল ", restoredMap.yearPrefix)
        assertTrue(restoredMap.showLegendBox)
        assertEquals(com.example.domain.map.MapRegionRevealStyle.TERRITORY_EXPAND, restoredMap.regions.first().revealStyle)
        assertEquals("তথ্য কার্ড", restoredMap.educationalCards.first().title)
        assertTrue(restoredMap.educationalCards.first().attachToGeo)
        assertEquals("গতিপথ সতর্কতা", restoredMap.textLabels.first().text)
    }

    @Test
    fun `universal map renderer draws geography routes markers and HUD cleanly for 2D World Map and 3D Globe presets`() {
        com.example.domain.map.MapPresetCatalog.presets.forEach { preset ->
            val bmp = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            com.example.domain.map.UniversalMapRenderer.renderFrame(
                canvas = canvas,
                width = 640f,
                height = 360f,
                config = preset.config,
                playheadMs = preset.config.durationMs / 2L,
                isClipFrame = false
            )
            val shadow = org.robolectric.Shadows.shadowOf(canvas)
            assertTrue("Expected non-empty draw history for ${preset.id}", shadow.description.isNotBlank())
            bmp.recycle()
        }

        // Also verify centered Timeline clip frame rendering (isClipFrame = true)
        val clipBmp = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888)
        val clipCanvas = android.graphics.Canvas(clipBmp)
        clipCanvas.translate(320f, 180f)
        val globePreset = com.example.domain.map.MapPresetCatalog.presets.first {
            it.config.projectionMode == com.example.domain.map.MapProjectionMode.GLOBE_3D
        }
        com.example.domain.map.UniversalMapRenderer.renderFrame(
            canvas = clipCanvas,
            width = 640f,
            height = 360f,
            config = globePreset.config,
            playheadMs = globePreset.config.durationMs / 2L,
            isClipFrame = true
        )
        assertTrue(org.robolectric.Shadows.shadowOf(clipCanvas).description.isNotBlank())
        clipBmp.recycle()
    }

    @Test
    fun `adaptive memory manager drops to CRITICAL cache and thermal yield on memory pressure`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = com.example.domain.engine.export.AdaptiveMemoryManager(
            context = context,
            targetWidth = 1920,
            targetHeight = 1080,
            resolution = com.example.domain.model.PreviewResolution.P1080
        )
        val normalProfile = mgr.evaluateProfile(com.example.domain.engine.export.ExportThermalLevel.NORMAL)
        assertTrue(normalProfile.maxBitmapCacheBytes <= 56L * 1024L * 1024L)
        assertTrue(normalProfile.maxOpenVideoRetrievers in 1..4)

        mgr.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
        val criticalProfile = mgr.evaluateProfile(com.example.domain.engine.export.ExportThermalLevel.SEVERE)
        assertEquals(com.example.domain.engine.export.MemoryTier.CRITICAL, criticalProfile.tier)
        assertEquals(8L * 1024L * 1024L, criticalProfile.maxBitmapCacheBytes)
        assertEquals(1, criticalProfile.maxOpenVideoRetrievers)
        assertEquals(18L, criticalProfile.thermalYieldMs)
    }

    @Test
    fun `export recovery store persists frame progress error category and cleans abandoned temp files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempFile = java.io.File(context.cacheDir, "chitraflow_export_abandoned_test.mp4").apply {
            writeText("partial")
        }
        assertTrue(tempFile.exists())

        val rec = com.example.domain.engine.export.ExportRecoveryRecord(
            exportId = "exp_123",
            projectId = "proj_1",
            projectName = "Recovery Doc",
            resolutionName = "P1080",
            fps = 30,
            codecName = "H264",
            qualityName = "HIGH",
            modeName = "SMART_AUTO",
            targetUriString = null,
            tempFilePath = tempFile.absolutePath,
            lastCompletedFrame = 0,
            totalFrames = 900,
            timestampMs = 1_000L,
            errorCategoryName = null,
            failureReason = null
        )
        com.example.domain.engine.export.ExportRecoveryStore.saveRecord(context, rec)
        com.example.domain.engine.export.ExportRecoveryStore.updateProgressFrame(context, "exp_123", 450)
        com.example.domain.engine.export.ExportRecoveryStore.markFailed(
            context,
            "exp_123",
            com.example.domain.engine.export.ExportErrorCategory.THERMAL_RESTRICTED,
            "Overheat"
        )

        val loaded = com.example.domain.engine.export.ExportRecoveryStore.loadRecord(context)!!
        assertEquals(450, loaded.lastCompletedFrame)
        assertEquals("THERMAL_RESTRICTED", loaded.errorCategoryName)
        assertEquals("Overheat", loaded.failureReason)

        com.example.domain.engine.export.ExportRecoveryStore.cleanupAbandonedArtifactsAndClear(context)
        assertTrue(!tempFile.exists())
        assertEquals(null, com.example.domain.engine.export.ExportRecoveryStore.loadRecord(context))
    }

    @Test
    fun `video export engine pre-flight storage check and error categorization never crash or OOM`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val capability = com.example.domain.engine.export.DeviceCapabilityAnalyzer.inspectDevice(context)
        assertTrue(capability.supportedResolutions.isNotEmpty())
        assertTrue(com.example.domain.engine.export.DeviceCapabilityAnalyzer.resolveEncoderChain(capability, com.example.domain.engine.export.ExportCodec.H264).isNotEmpty())

        // Verify checkStorageForExport returns hasEnoughSpace=false when estimated size exceeds available bytes
        val avail = com.example.domain.engine.export.ExportStorageManager.getAvailableBytes(context)
        val excessiveDurationMs = ((avail / (48_000_000L / 8L)) + 3600L) * 1000L
        val overBudgetCheck = com.example.domain.engine.export.ExportStorageManager.checkStorageForExport(
            context = context,
            durationMs = excessiveDurationMs.coerceAtLeast(36_000_000L),
            videoBitrateBps = 48_000_000
        )
        assertTrue(!overBudgetCheck.hasEnoughSpace)
        assertTrue(overBudgetCheck.requiredWithMarginBytes > overBudgetCheck.availableBytes)

        // Run VideoExportEngine on 2h 4K Ultra project: expects clean categorized rejection (STORAGE_FULL or ENCODER_INIT_FAILED in JVM) with zero crash
        val twoHourProject = StudioProject(
            name = "2h Ultra Stress",
            totalDurationMs = 7_200_000L,
            previewResolution = com.example.domain.model.PreviewResolution.UHD4K
        )
        val result = com.example.domain.engine.VideoExportEngine.exportProjectStreaming(
            context = context,
            project = twoHourProject,
            requestedConfig = com.example.domain.engine.export.ExportConfiguration(
                resolution = com.example.domain.model.PreviewResolution.UHD4K,
                fps = com.example.domain.model.ExportFps.FPS60,
                codec = com.example.domain.engine.export.ExportCodec.H264,
                quality = com.example.domain.engine.export.ExportQuality.ULTRA,
                mode = com.example.domain.engine.export.ExportMode.HIGH_QUALITY
            ),
            onSnapshot = {}
        )
        assertTrue(!result.success)
        assertTrue(
            result.errorCategory == com.example.domain.engine.export.ExportErrorCategory.STORAGE_FULL ||
                result.errorCategory == com.example.domain.engine.export.ExportErrorCategory.ENCODER_INIT_FAILED
        )
    }

    @Test
    fun `streaming audio export session mixes music and sfx in fixed 4096-sample chunks cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val music = TimelineClip(
            trackType = TrackType.MUSIC,
            title = "Stream BGM",
            startMs = 0L,
            durationMs = 5_000L,
            audioConfig = AudioConfig(volume = 0.85f)
        )
        val sfx = TimelineClip(
            trackType = TrackType.VOICEOVER,
            title = "SFX",
            startMs = 0L,
            durationMs = 2_000L,
            lockedSfxId = "sfx_whoosh_0",
            audioConfig = AudioConfig(volume = 1.0f)
        )
        val proj = StudioProject(name = "Streaming Chunk Test", totalDurationMs = 5_000L, clips = listOf(music, sfx))
        val session = com.example.domain.engine.export.StreamingAudioExportSession(context, proj, chunkSamples = 4096)
        try {
            val chunk0 = session.mixChunkForTest(0L, 4096)
            val chunk1 = session.mixChunkForTest(4096L, 4096)
            assertEquals(4096, chunk0.size)
            assertEquals(4096, chunk1.size)
            assertTrue(chunk0.any { it.toInt() != 0 })
            assertTrue(chunk1.any { it.toInt() != 0 })
        } finally {
            session.release()
        }
    }

    @Test
    fun `video export passthrough eligibility detects clean single video clip vs edited timeline`() {
        val cleanVideo = TimelineClip(
            trackType = TrackType.VIDEO,
            title = "Long Movie",
            startMs = 0L,
            durationMs = 3_600_000L,
            sourceDurationMs = 3_600_000L,
            mediaSource = com.example.domain.model.MediaSource(uriString = "content://media/external/video/123", isVideo = true, label = "Movie")
        )
        val cleanProject = StudioProject(name = "Clean", totalDurationMs = 3_600_000L, clips = listOf(cleanVideo))
        val fastCfg = com.example.domain.engine.export.ExportConfiguration(
            resolution = com.example.domain.model.PreviewResolution.P1080,
            fps = com.example.domain.model.ExportFps.FPS30,
            codec = com.example.domain.engine.export.ExportCodec.H264,
            quality = com.example.domain.engine.export.ExportQuality.MEDIUM,
            mode = com.example.domain.engine.export.ExportMode.FAST_EXPORT
        )
        assertTrue(com.example.domain.engine.VideoExportEngine.isPassthroughEligible(cleanProject, fastCfg))

        val withTextOverlay = cleanProject.copy(
            clips = listOf(
                cleanVideo,
                TimelineClip(
                    trackType = TrackType.TEXT,
                    title = "Title",
                    startMs = 0L,
                    durationMs = 5_000L,
                    textConfig = com.example.domain.model.TextLayerConfig(text = "Hello")
                )
            )
        )
        assertTrue(!com.example.domain.engine.VideoExportEngine.isPassthroughEligible(withTextOverlay, fastCfg))

        val spedProject = cleanProject.copy(clips = listOf(cleanVideo.copy(playbackSpeed = 1.5f)))
        assertTrue(!com.example.domain.engine.VideoExportEngine.isPassthroughEligible(spedProject, fastCfg))
    }

    @Test
    fun `investigative doc renderer draws cleanly for all 28 styles in preview and export modes and roundtrips via serializer`() {
        val clips = com.example.domain.model.InvestigativeDocStyle.entries.mapIndexed { idx, style ->
            TimelineClip(
                trackType = TrackType.GRAPHICS,
                title = style.labelBn.take(20),
                startMs = idx * 1000L,
                durationMs = 4000L,
                investigativeConfig = com.example.domain.model.InvestigativeDocConfig(
                    toolType = style.mappedToolType,
                    stylePreset = style,
                    badgeTag = style.defaultBadge,
                    sourceCitation = style.defaultCitationBn,
                    headline = style.defaultHeadlineBn,
                    bodyText = style.defaultBodyBn,
                    accentHex = style.defaultAccentHex
                )
            )
        }

        // Verify serialization round-trip preserves stylePreset, badgeTag, sourceCitation across all 28 styles
        val project = StudioProject(name = "28 Investigative Styles", clips = clips)
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(project))
        assertEquals(28, restored.clips.size)
        com.example.domain.model.InvestigativeDocStyle.entries.forEachIndexed { idx, expectedStyle ->
            val cfg = restored.clips[idx].investigativeConfig!!
            assertEquals(expectedStyle, cfg.stylePreset)
            assertEquals(expectedStyle.defaultBadge, cfg.badgeTag)
            assertEquals(expectedStyle.defaultCitationBn, cfg.sourceCitation)

            // Preview mode (centerOrigin = false)
            val previewBmp = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888)
            val previewCanvas = android.graphics.Canvas(previewBmp)
            com.example.domain.engine.InvestigativeDocRenderer.drawOverlay(
                canvas = previewCanvas,
                boxW = 640f,
                boxH = 360f,
                config = cfg,
                progress = 0.65f,
                typeface = android.graphics.Typeface.DEFAULT,
                centerOrigin = false
            )
            assertTrue(
                "Expected non-empty preview draw for $expectedStyle",
                org.robolectric.Shadows.shadowOf(previewCanvas).description.isNotBlank()
            )
            previewBmp.recycle()

            // Export mode (centerOrigin = true, centered at 320,180)
            val exportBmp = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888)
            val exportCanvas = android.graphics.Canvas(exportBmp)
            exportCanvas.translate(320f, 180f)
            com.example.domain.engine.InvestigativeDocRenderer.drawOverlay(
                canvas = exportCanvas,
                boxW = 640f,
                boxH = 360f,
                config = cfg,
                progress = 0.65f,
                typeface = android.graphics.Typeface.DEFAULT,
                centerOrigin = true
            )
            assertTrue(
                "Expected non-empty export draw for $expectedStyle",
                org.robolectric.Shadows.shadowOf(exportCanvas).description.isNotBlank()
            )
            exportBmp.recycle()
        }
    }

    @Test
    fun `preview browsing styles and VFX never adds clips until explicitly committed`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = com.example.data.local.ProjectRepository(
            com.example.data.local.StudioDatabase.getInstance(app).projectDao()
        )
        val baseVideo = TimelineClip(
            trackType = TrackType.VIDEO,
            title = "Main Video",
            startMs = 0L,
            durationMs = 10_000L
        )
        val proj = StudioProject(name = "Preview Browse Test", totalDurationMs = 10_000L, clips = listOf(baseVideo))
        kotlinx.coroutines.runBlocking { repo.saveProject(proj) }

        val vm = com.example.ui.editor.EditorViewModel(app)
        vm.loadProject(proj.id)
        val startDeadline = System.currentTimeMillis() + 3000L
        while (vm.project.value == null && System.currentTimeMillis() < startDeadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(15)
        }
        assertEquals(1, vm.project.value?.clips?.size)

        // Browse multiple investigative styles & tools while Video clip is selected -> 0 clips added!
        vm.previewInvestigativeStyle(com.example.domain.model.InvestigativeDocStyle.BREAKING_NEWS_TICKER)
        vm.previewInvestigativeStyle(com.example.domain.model.InvestigativeDocStyle.TERMINAL_CYBER_BREACH)
        vm.previewInvestigativeStyle(
            com.example.domain.model.InvestigativeDocStyle.VOX_GLASS_STAT_CARD,
            overrideToolType = com.example.domain.model.InvestigativeToolType.STAT_YEAR_COUNTER
        )
        assertEquals(1, vm.project.value?.clips?.size)
        assertEquals(
            com.example.domain.model.InvestigativeDocStyle.VOX_GLASS_STAT_CARD,
            vm.previewDraftClip.value?.investigativeConfig?.stylePreset
        )

        // Discard preview -> timeline remains untouched
        vm.discardPreviewDraft()
        assertEquals(null, vm.previewDraftClip.value)
        assertEquals(1, vm.project.value?.clips?.size)

        // Browse multiple VFX effects -> 0 clips added until committed
        vm.previewVfxEffect(com.example.domain.model.VfxEffectType.VOLUMETRIC_GOD_RAYS)
        vm.previewVfxEffect(com.example.domain.model.VfxEffectType.CINEMA_RAIN)
        vm.previewVfxEffect(com.example.domain.model.VfxEffectType.CHROMATIC_ABERRATION)
        assertEquals(1, vm.project.value?.clips?.size)
        assertEquals(
            com.example.domain.model.VfxEffectType.CHROMATIC_ABERRATION,
            vm.previewDraftClip.value?.vfxConfig?.effectType
        )

        // Commit once -> adds ONLY the single selected effect clip
        vm.commitPreviewDraftToTimeline()
        assertEquals(null, vm.previewDraftClip.value)
        assertEquals(2, vm.project.value?.clips?.size)
        assertEquals(
            com.example.domain.model.VfxEffectType.CHROMATIC_ABERRATION,
            vm.project.value?.clips?.last()?.vfxConfig?.effectType
        )

        // Switching tool type while investigative clip is selected updates in place instead of adding new clip
        vm.addInvestigativeClip(com.example.domain.model.InvestigativeToolType.NEWSPAPER_LOUPE)
        assertEquals(3, vm.project.value?.clips?.size)
        vm.previewInvestigativeStyle(
            com.example.domain.model.InvestigativeDocStyle.BLACK_BAR_REDACTION,
            overrideToolType = com.example.domain.model.InvestigativeToolType.REDACTION_CENSOR
        )
        assertEquals(3, vm.project.value?.clips?.size)
        assertEquals(
            com.example.domain.model.InvestigativeToolType.REDACTION_CENSOR,
            vm.project.value?.clips?.last()?.investigativeConfig?.toolType
        )
    }

    @Test
    fun `project serializer roundtrips cropConfig and media source dimensions, and crop rects respect Fit vs Fill modes`() {
        val croppedClip = TimelineClip(
            trackType = TrackType.VIDEO,
            title = "Cropped Clip",
            startMs = 0L,
            durationMs = 8_000L,
            sourceDurationMs = 8_000L,
            mediaSource = com.example.domain.model.MediaSource(
                uriString = "content://media/external/video/999",
                isVideo = true,
                label = "999",
                sourceWidth = 1920,
                sourceHeight = 1080
            ),
            cropConfig = com.example.domain.model.CropConfig(
                left = 0.25f,
                top = 0.10f,
                right = 0.75f,
                bottom = 0.90f,
                aspectPreset = com.example.domain.model.CropAspectPreset.RATIO_4_5,
                fillFrame = false
            ),
            borderConfig = BorderConfig(
                style = BorderShapeStyle.RECT_SOLID,
                thicknessDp = 5f,
                insetPercent = 0.03f
            )
        )
        val proj = StudioProject(name = "Crop Roundtrip", totalDurationMs = 8_000L, clips = listOf(croppedClip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))
        val rc = restored.clips.first()

        assertEquals(1920, rc.mediaSource?.sourceWidth)
        assertEquals(1080, rc.mediaSource?.sourceHeight)
        assertEquals(0.25f, rc.cropConfig.left, 0.001f)
        assertEquals(0.10f, rc.cropConfig.top, 0.001f)
        assertEquals(0.75f, rc.cropConfig.right, 0.001f)
        assertEquals(0.90f, rc.cropConfig.bottom, 0.001f)
        assertEquals(com.example.domain.model.CropAspectPreset.RATIO_4_5, rc.cropConfig.aspectPreset)
        assertEquals(false, rc.cropConfig.fillFrame)

        // Fit mode keeps full crop srcRect (960x864) and letterboxes proportionally inside 1000x1000
        val srcRectFit = android.graphics.Rect()
        val dstRectFit = android.graphics.RectF()
        com.example.ui.editor.computeMediaCropRects(
            srcW = 1920,
            srcH = 1080,
            dstW = 1000f,
            dstH = 1000f,
            crop = rc.cropConfig,
            outSrc = srcRectFit,
            outDst = dstRectFit
        )
        assertEquals(480, srcRectFit.left)
        assertEquals(1440, srcRectFit.right)
        assertEquals(108, srcRectFit.top)
        assertEquals(972, srcRectFit.bottom)
        assertEquals(1000f, dstRectFit.width(), 0.5f)
        assertEquals(900f, dstRectFit.height(), 1.0f)

        // Fill mode fills full 1000x1000 destination and center-crops width to match 1:1
        val srcRectFill = android.graphics.Rect()
        val dstRectFill = android.graphics.RectF()
        com.example.ui.editor.computeMediaCropRects(
            srcW = 1920,
            srcH = 1080,
            dstW = 1000f,
            dstH = 1000f,
            crop = rc.cropConfig.copy(fillFrame = true),
            outSrc = srcRectFill,
            outDst = dstRectFill
        )
        assertEquals(0f, dstRectFill.left, 0.1f)
        assertEquals(1000f, dstRectFill.width(), 0.1f)
        assertEquals(1000f, dstRectFill.height(), 0.1f)
        assertEquals(srcRectFill.width(), srcRectFill.height())

        // Cropped clip must not bypass software/filtered render via zero-copy passthrough
        val fastCfg = com.example.domain.engine.export.ExportConfiguration(
            resolution = com.example.domain.model.PreviewResolution.P1080,
            fps = com.example.domain.model.ExportFps.FPS30,
            codec = com.example.domain.engine.export.ExportCodec.H264,
            quality = com.example.domain.engine.export.ExportQuality.MEDIUM,
            mode = com.example.domain.engine.export.ExportMode.FAST_EXPORT
        )
        assertTrue(!com.example.domain.engine.VideoExportEngine.isPassthroughEligible(proj, fastCfg))
    }

    @Test
    fun `video audio extractor handles missing audio track safely and patches wav header on disk`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = com.example.domain.engine.VideoAudioExtractor.extractAudioFromSource(
            context = context,
            sourceUriOrPath = "/nonexistent/silent_demo.mp4"
        )
        assertEquals(com.example.domain.engine.AudioExtractionResult.NoAudioTrack, res)

        val wavTemp = java.io.File(context.cacheDir, "test_patch_hdr.wav")
        try {
            wavTemp.writeBytes(com.example.domain.engine.VideoAudioExtractor.buildWavHeader(44100, 2, 0L) + ByteArray(2048))
            com.example.domain.engine.VideoAudioExtractor.patchWavFileHeader(wavTemp, 44100, 2, 2048L)
            val bytes = wavTemp.readBytes()
            val bb = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            assertEquals(2048 + 36, bb.getInt(4))
            assertEquals(2048, bb.getInt(40))
        } finally {
            wavTemp.delete()
        }
    }

    @Test
    fun `project serializer roundtrips TextLiveEffect and curve-modified clips skip fast passthrough`() {
        val textClip = TimelineClip(
            trackType = TrackType.TEXT,
            title = "Live Headline",
            startMs = 0L,
            durationMs = 5000L,
            textConfig = com.example.domain.model.TextLayerConfig(
                text = "বড় শিমার হেডলাইন\nদ্বিতীয় লাইন",
                subtitle = "ডকুমেন্টারি ২০২৬",
                useGradient = true,
                gradientStartHex = 0xFFFFF8E1,
                gradientEndHex = 0xFFFF8F00,
                karaokeHighlight = true,
                liveEffect = com.example.domain.model.TextLiveEffect.SHIMMER_SWEEP
            )
        )
        val curveClip = TimelineClip(
            trackType = TrackType.VIDEO,
            title = "Curved Video",
            startMs = 0L,
            durationMs = 5000L,
            colorGrade = com.example.domain.model.LumetriColorGrade(
                redCurve = listOf(0f, 0.35f, 0.65f, 0.85f, 1f),
                vignette = 0.65f,
                glow = 0.55f
            ),
            mediaSource = com.example.domain.model.MediaSource(uriString = "content://media/video/1", isVideo = true)
        )

        val proj = StudioProject(name = "Live Text & Curves", clips = listOf(curveClip, textClip))
        val restored = ProjectSerializer.fromEntity(ProjectSerializer.toEntity(proj))
        val rText = restored.clips[1].textConfig!!
        assertEquals(com.example.domain.model.TextLiveEffect.SHIMMER_SWEEP, rText.liveEffect)
        assertTrue(rText.useGradient)
        assertTrue(rText.karaokeHighlight)

        val curveOnlyProj = StudioProject(name = "Curve Only", clips = listOf(curveClip))
        val fastCfg = com.example.domain.engine.export.ExportConfiguration(
            resolution = com.example.domain.model.PreviewResolution.P1080,
            fps = com.example.domain.model.ExportFps.FPS30,
            codec = com.example.domain.engine.export.ExportCodec.H264,
            quality = com.example.domain.engine.export.ExportQuality.MEDIUM,
            mode = com.example.domain.engine.export.ExportMode.FAST_EXPORT
        )
        assertTrue(!com.example.domain.engine.VideoExportEngine.isPassthroughEligible(curveOnlyProj, fastCfg))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val renderProj = StudioProject(
            name = "Render Live Effects",
            clips = listOf(
                textClip,
                textClip.copy(
                    id = "glitch_clip",
                    textConfig = textClip.textConfig!!.copy(
                        karaokeHighlight = false,
                        liveEffect = com.example.domain.model.TextLiveEffect.GLITCH_RGB
                    )
                )
            )
        )
        val bmp = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val renderer = com.example.domain.engine.export.ExportFrameRenderer()
        val memProfile = com.example.domain.engine.export.AdaptiveMemoryManager(
            context = context,
            targetWidth = 640,
            targetHeight = 360,
            resolution = com.example.domain.model.PreviewResolution.P720
        ).evaluateProfile()
        val mediaProvider = com.example.domain.engine.export.MemorySafeMediaFrameProvider(
            context = context,
            project = renderProj,
            targetW = 640,
            targetH = 360,
            fastMode = false,
            memoryProfile = memProfile,
            drawableResolver = { 0 }
        )
        val vignetteOnlyProj = StudioProject(
            name = "Vignette Only",
            clips = listOf(curveClip.copy(colorGrade = com.example.domain.model.LumetriColorGrade(vignette = 0.75f)))
        )
        assertTrue(!com.example.domain.engine.VideoExportEngine.isPassthroughEligible(vignetteOnlyProj, fastCfg))

        try {
            com.example.domain.model.TextLiveEffect.entries.forEach { effect ->
                val effectProj = renderProj.copy(
                    clips = listOf(
                        textClip.copy(textConfig = textClip.textConfig!!.copy(liveEffect = effect)),
                        curveClip.copy(mediaSource = null)
                    )
                )
                renderer.renderProjectFrame(
                    canvas = canvas,
                    width = 640,
                    height = 360,
                    project = effectProj,
                    playheadMs = 1500L,
                    mediaProvider = mediaProvider,
                    fontCache = emptyMap()
                )
            }
            val shadowDesc = org.robolectric.Shadows.shadowOf(canvas).description
            assertTrue("Expected ExportFrameRenderer to record draw ops", shadowDesc.isNotBlank())
        } finally {
            mediaProvider.release()
            bmp.recycle()
        }
    }
}






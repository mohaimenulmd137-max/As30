package com.example.domain.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.model.InvestigativeDocConfig
import com.example.domain.model.InvestigativeDocStyle
import com.example.domain.model.InvestigativeToolType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Unified broadcast-grade renderer for all 28 Investigative Documentary styles.
 * Used identically by both live Compose PreviewCanvas and MP4 VideoExportEngine so
 * preview and final export always match 1:1 across 9:16, 16:9, and 1:1 aspect ratios.
 */
object InvestigativeDocRenderer {

    fun drawOverlay(
        canvas: Canvas,
        boxW: Float,
        boxH: Float,
        config: InvestigativeDocConfig,
        progress: Float,
        typeface: Typeface,
        centerOrigin: Boolean
    ) {
        if (boxW <= 8f || boxH <= 8f) return
        val p = progress.coerceIn(0f, 1f)
        val style = resolveEffectiveStyle(config)
        val accent = config.accentHex.toInt() or (0xFF shl 24)

        canvas.save()
        if (centerOrigin) {
            canvas.translate(-boxW * 0.5f, -boxH * 0.5f)
        }

        if (config.toolType == InvestigativeToolType.MAP_RADAR_ROUTE ||
            style == InvestigativeDocStyle.SATELLITE_MAP_RADAR_PRO
        ) {
            drawMapRadarPro(canvas, boxW, boxH, config, p, typeface)
            canvas.restore()
            return
        }

        when (style) {
            // Vintage Newsprint / Archive / Court / Memo light-paper styles
            InvestigativeDocStyle.NEWSPAPER_CLIPPING_VINTAGE,
            InvestigativeDocStyle.COURT_VERDICT_EXHIBIT,
            InvestigativeDocStyle.DECLASSIFIED_MEMO -> {
                drawArchivalPaperCard(canvas, boxW, boxH, config, style, p, accent, typeface)
            }

            // Redaction / Censorship / Identity Mask styles
            InvestigativeDocStyle.BLACK_BAR_REDACTION,
            InvestigativeDocStyle.GLITCH_IDENTITY_SCRAMBLE,
            InvestigativeDocStyle.PIXEL_MOSAIC_BLUR,
            InvestigativeDocStyle.WHISTLEBLOWER_ENCRYPTED -> {
                drawRedactionStyleCard(canvas, boxW, boxH, config, style, p, accent, typeface)
            }

            // Counter / Financial / Telemetry / Survey / Chronicle styles
            InvestigativeDocStyle.VOX_GLASS_STAT_CARD,
            InvestigativeDocStyle.MONEY_TRAIL_LEDGER,
            InvestigativeDocStyle.HISTORICAL_CHRONICLE_SCROLL,
            InvestigativeDocStyle.FLIGHT_BLACKBOX_TELEMETRY,
            InvestigativeDocStyle.POLL_SURVEY_THERMOMETER -> {
                drawStatTelemetryCard(canvas, boxW, boxH, config, style, p, accent, typeface)
            }

            // Specialized Crime / Forensic / Cyber / Recon / Chat / CCTV / Audio / Chapter / Bio cards
            InvestigativeDocStyle.CCTV_SURVEILLANCE_HUD,
            InvestigativeDocStyle.BIOMETRIC_TARGET_RETICLE,
            InvestigativeDocStyle.SATELLITE_RECON_SLATE -> {
                drawReconHudCard(canvas, boxW, boxH, config, style, p, accent, typeface)
            }

            InvestigativeDocStyle.LEAKED_CHAT_MESSAGE,
            InvestigativeDocStyle.SOCIAL_POST_EVIDENCE,
            InvestigativeDocStyle.TERMINAL_CYBER_BREACH,
            InvestigativeDocStyle.PHONE_CALL_CDR_LOG -> {
                drawDigitalLeakCard(canvas, boxW, boxH, config, style, p, accent, typeface)
            }

            InvestigativeDocStyle.INTERROGATION_AUDIO_CARD -> {
                drawInterrogationAudioCard(canvas, boxW, boxH, config, p, accent, typeface)
            }

            InvestigativeDocStyle.CHAPTER_DOSSIER_TITLE -> {
                drawChapterDossierCard(canvas, boxW, boxH, config, p, accent, typeface)
            }

            InvestigativeDocStyle.CRIME_EVIDENCE_TAG,
            InvestigativeDocStyle.AUTOPSY_FORENSIC_SLATE,
            InvestigativeDocStyle.BREAKING_NEWS_TICKER,
            InvestigativeDocStyle.PASSPORT_BORDER_ENTRY,
            InvestigativeDocStyle.BIO_PROFILE_SUSPECT_CARD,
            InvestigativeDocStyle.CLASSIFIED_DOSSIER,
            InvestigativeDocStyle.SATELLITE_MAP_RADAR_PRO -> {
                drawModernDossierCard(canvas, boxW, boxH, config, style, p, accent, typeface)
            }
        }

        canvas.restore()
    }

    fun resolveEffectiveStyle(config: InvestigativeDocConfig): InvestigativeDocStyle {
        val preset = config.stylePreset
        return when (config.toolType) {
            InvestigativeToolType.MAP_RADAR_ROUTE -> InvestigativeDocStyle.SATELLITE_MAP_RADAR_PRO
            InvestigativeToolType.NONE -> preset
            else -> preset
        }
    }

    private fun drawModernDossierCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        style: InvestigativeDocStyle,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.045f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.055f

        val (bgTop, bgBot) = when (style) {
            InvestigativeDocStyle.BREAKING_NEWS_TICKER -> 0xEE1B090C.toInt() to 0xF50B0D14.toInt()
            InvestigativeDocStyle.AUTOPSY_FORENSIC_SLATE -> 0xEE06171A.toInt() to 0xF4070D14.toInt()
            InvestigativeDocStyle.PASSPORT_BORDER_ENTRY -> 0xEE09152B.toInt() to 0xF4070E1D.toInt()
            InvestigativeDocStyle.BIO_PROFILE_SUSPECT_CARD -> 0xEE180D1F.toInt() to 0xF4090B13.toInt()
            else -> 0xEC0C111D.toInt() to 0xF5070A12.toInt()
        }

        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, bgTop, bgBot, Shader.TileMode.CLAMP)
            }
        )

        // Subtle diagnostic grid lines
        val gridP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accent, 22)
            strokeWidth = 1f
        }
        for (i in 1..5) {
            val gx = rect.left + rect.width() * (i / 6f)
            canvas.drawLine(gx, rect.top, gx, rect.bottom, gridP)
        }
        for (j in 1..3) {
            val gy = rect.top + rect.height() * (j / 4f)
            canvas.drawLine(rect.left, gy, rect.right, gy, gridP)
        }

        // Top hazard / breaking / forensic accent strip
        if (style == InvestigativeDocStyle.CRIME_EVIDENCE_TAG) {
            val tapeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accent, 220) }
            val stripH = (rect.height() * 0.085f).coerceIn(8f, 22f)
            canvas.drawRect(rect.left, rect.top + radius * 0.5f, rect.right, rect.top + radius * 0.5f + stripH, tapeP)
            val slashP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0C12.toInt(); strokeWidth = stripH * 0.55f }
            var sx = rect.left
            while (sx < rect.right) {
                canvas.drawLine(sx, rect.top + radius * 0.5f, sx + stripH * 0.8f, rect.top + radius * 0.5f + stripH, slashP)
                sx += stripH * 1.9f
            }
        } else {
            val barH = (rect.height() * 0.025f).coerceIn(3f, 8f)
            canvas.drawRoundRect(
                RectF(rect.left, rect.top, rect.right, rect.top + barH),
                4f, 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
        }

        // Border & Corner HUD brackets
        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2f
                color = withAlpha(accent, 140)
            }
        )
        drawCornerBrackets(canvas, rect, accent, minOf(w, h) * 0.07f)

        val innerL = rect.left + rect.width() * 0.06f
        val innerR = rect.right - rect.width() * 0.06f
        val contentW = (innerR - innerL).coerceAtLeast(40f)
        val badgeText = config.badgeTag.ifBlank { style.defaultBadge }

        // Badge pill + optional Portrait/Seal icon
        val badgeY = rect.top + rect.height() * (if (style == InvestigativeDocStyle.CRIME_EVIDENCE_TAG) 0.17f else 0.10f)
        drawBadgePill(canvas, innerL, badgeY, badgeText, accent, minOf(w, h) * 0.038f, tf)

        if (style == InvestigativeDocStyle.BIO_PROFILE_SUSPECT_CARD || style == InvestigativeDocStyle.PASSPORT_BORDER_ENTRY) {
            val emblemR = minOf(rect.width(), rect.height()) * 0.085f
            val ex = innerR - emblemR * 1.1f
            val ey = badgeY + emblemR * 0.9f
            canvas.drawCircle(ex, ey, emblemR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accent, 34) })
            canvas.drawCircle(ex, ey, emblemR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE; strokeWidth = 2.2f; color = accent
            })
            if (style == InvestigativeDocStyle.BIO_PROFILE_SUSPECT_CARD) {
                canvas.drawCircle(ex, ey - emblemR * 0.22f, emblemR * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
                canvas.drawArc(
                    RectF(ex - emblemR * 0.55f, ey + emblemR * 0.1f, ex + emblemR * 0.55f, ey + emblemR * 0.9f),
                    195f, 150f, true, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                )
            } else {
                canvas.drawCircle(ex, ey, emblemR * 0.62f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE; strokeWidth = 1.4f; color = withAlpha(accent, 190)
                })
            }
        }

        // Headline
        val headY = badgeY + minOf(w, h) * 0.095f
        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.072f).coerceIn(13f, 54f)
            color = Color.WHITE
            isFakeBoldText = true
        }
        val textMaxW = if (style == InvestigativeDocStyle.BIO_PROFILE_SUSPECT_CARD || style == InvestigativeDocStyle.PASSPORT_BORDER_ENTRY) {
            contentW * 0.78f
        } else contentW
        val headEndY = drawWrappedText(canvas, config.headline, innerL, headY, textMaxW, headPaint, maxLines = 2)

        // Animated highlighter sweep behind body text
        val bodyY = headEndY + minOf(w, h) * 0.03f
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.048f).coerceIn(10f, 36f)
            color = 0xFFE2E8F0.toInt()
        }
        val sweepFrac = (progress * 1.45f).coerceIn(0.06f, 1f)
        val hlH = bodyPaint.textSize * 1.38f
        canvas.drawRoundRect(
            RectF(innerL, bodyY, innerL + contentW * sweepFrac, bodyY + hlH),
            6f, 6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    innerL, bodyY, innerL + contentW, bodyY,
                    withAlpha(accent, 115), withAlpha(accent, 38), Shader.TileMode.CLAMP
                )
            }
        )
        drawWrappedText(canvas, config.bodyText, innerL + 4f, bodyY + 2f, contentW - 8f, bodyPaint, maxLines = 3)

        // Bottom forensic DNA bar / waveform / source citation
        val footY = rect.bottom - minOf(w, h) * 0.085f
        if (style == InvestigativeDocStyle.AUTOPSY_FORENSIC_SLATE) {
            val bars = 18
            val bw = contentW * 0.45f / bars
            for (b in 0 until bars) {
                val amp = (0.3f + 0.7f * abs(sin(progress * 8f + b * 0.7f))).coerceIn(0.2f, 1f)
                val bx = innerR - bw * (bars - b)
                val bh = minOf(w, h) * 0.055f * amp
                canvas.drawRect(bx, footY + 6f - bh, bx + bw * 0.68f, footY + 6f, Paint().apply { color = withAlpha(accent, 190) })
            }
        }
        val citePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.036f).coerceIn(9f, 26f)
            color = withAlpha(accent, 220)
        }
        val citTxt = config.sourceCitation.ifBlank { style.defaultCitationBn }
        canvas.drawText(citTxt, innerL, footY, citePaint)
    }

    private fun drawArchivalPaperCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        style: InvestigativeDocStyle,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.048f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.04f

        val paperBg = when (style) {
            InvestigativeDocStyle.DECLASSIFIED_MEMO -> 0xF5E7E3D5.toInt()
            InvestigativeDocStyle.COURT_VERDICT_EXHIBIT -> 0xF7FAF6EB.toInt()
            else -> 0xF7F3ECE0.toInt()
        }
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paperBg })
        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 3f
                color = accent
            }
        )

        // Vintage newspaper ruled lines / paper texture lines
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x221E293B; strokeWidth = 1.2f }
        for (i in 1..6) {
            val ly = rect.top + rect.height() * (0.18f + i * 0.12f)
            canvas.drawLine(rect.left + rect.width() * 0.05f, ly, rect.right - rect.width() * 0.05f, ly, rulePaint)
        }

        val innerL = rect.left + rect.width() * 0.06f
        val contentW = rect.width() * 0.88f

        // Stamp on top-right
        val stamp = config.badgeTag.ifBlank { style.defaultBadge }
        canvas.save()
        canvas.rotate(-9f, rect.right - rect.width() * 0.18f, rect.top + rect.height() * 0.16f)
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0xCCDC2626.toInt()
        }
        val stampBox = RectF(rect.right - rect.width() * 0.34f, rect.top + rect.height() * 0.07f, rect.right - rect.width() * 0.04f, rect.top + rect.height() * 0.21f)
        canvas.drawRoundRect(stampBox, 6f, 6f, stampPaint)
        val stampTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.036f).coerceIn(9f, 26f)
            color = 0xDDDC2626.toInt()
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(stamp, stampBox.centerX(), stampBox.centerY() + stampTp.textSize * 0.34f, stampTp)
        canvas.restore()

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.070f).coerceIn(13f, 50f)
            color = 0xFF111827.toInt()
            isFakeBoldText = true
        }
        val headEndY = drawWrappedText(canvas, config.headline, innerL, rect.top + rect.height() * 0.14f, contentW * 0.70f, headPaint, maxLines = 2)

        // Yellow/Amber animated highlighter sweep behind body text
        val bodyY = headEndY + minOf(w, h) * 0.03f
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.048f).coerceIn(10f, 34f)
            color = 0xFF1E293B.toInt()
        }
        val sweep = (progress * 1.45f).coerceIn(0.06f, 1f)
        canvas.drawRoundRect(
            RectF(innerL, bodyY, innerL + contentW * sweep, bodyY + bodyPaint.textSize * 1.42f),
            6f, 6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(accent, 145) }
        )
        drawWrappedText(canvas, config.bodyText, innerL + 4f, bodyY + 2f, contentW - 8f, bodyPaint, maxLines = 3)

        val citePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.035f).coerceIn(9f, 24f)
            color = 0xFF475569.toInt()
        }
        canvas.drawText(config.sourceCitation.ifBlank { style.defaultCitationBn }, innerL, rect.bottom - minOf(w, h) * 0.06f, citePaint)

        // Animated Glass Magnifying Loupe if newspaper loupe or memo
        if (config.toolType == InvestigativeToolType.NEWSPAPER_LOUPE ||
            style == InvestigativeDocStyle.NEWSPAPER_CLIPPING_VINTAGE ||
            style == InvestigativeDocStyle.DECLASSIFIED_MEMO
        ) {
            val lx = rect.left + rect.width() * (0.24f + 0.52f * progress)
            val ly = rect.top + rect.height() * 0.62f
            val r = minOf(rect.width(), rect.height()) * 0.17f
            canvas.drawCircle(lx, ly, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2600E5FF })
            canvas.drawCircle(lx, ly, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE; strokeWidth = r * 0.14f; color = 0xFF1E293B.toInt()
            })
            canvas.drawCircle(lx, ly, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE; strokeWidth = r * 0.05f; color = 0xFF00E5FF.toInt()
            })
            // Loupe handle
            canvas.drawLine(lx + r * 0.72f, ly + r * 0.72f, lx + r * 1.35f, ly + r * 1.35f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = r * 0.2f; strokeCap = Paint.Cap.ROUND; color = 0xFF1E293B.toInt()
            })
        }
    }

    private fun drawRedactionStyleCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        style: InvestigativeDocStyle,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.05f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.05f

        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF00B0F18.toInt() }
        )
        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = accent
            }
        )
        drawCornerBrackets(canvas, rect, accent, minOf(w, h) * 0.065f)

        val innerL = rect.left + rect.width() * 0.07f
        val contentW = rect.width() * 0.86f
        val badgeTxt = config.badgeTag.ifBlank { style.defaultBadge }
        drawBadgePill(canvas, innerL, rect.top + rect.height() * 0.11f, badgeTxt, accent, minOf(w, h) * 0.036f, tf)

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.066f).coerceIn(12f, 46f)
            color = Color.WHITE
            isFakeBoldText = true
        }
        val headEndY = drawWrappedText(canvas, config.headline, innerL, rect.top + rect.height() * 0.26f, contentW, headPaint, maxLines = 2)

        // Censor bar / Pixel mosaic / Glitch bar
        val barTop = headEndY + minOf(w, h) * 0.035f
        val barH = (minOf(w, h) * 0.17f).coerceIn(22f, 84f)
        val barRect = RectF(innerL, barTop, innerL + contentW, barTop + barH)
        val animW = contentW * (progress * 1.4f).coerceIn(0.12f, 1f)

        when (style) {
            InvestigativeDocStyle.PIXEL_MOSAIC_BLUR -> {
                val cols = 16
                val rows = 3
                val cw = contentW / cols
                val ch = barH / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val shade = 25 + ((r * 19 + c * 31 + (progress * 12).toInt()) % 55)
                        val pCell = Paint().apply { color = Color.rgb(shade, shade + 6, shade + 16) }
                        canvas.drawRect(innerL + c * cw, barTop + r * ch, innerL + (c + 1) * cw - 1f, barTop + (r + 1) * ch - 1f, pCell)
                    }
                }
            }
            InvestigativeDocStyle.GLITCH_IDENTITY_SCRAMBLE -> {
                canvas.drawRoundRect(barRect, 6f, 6f, Paint().apply { color = 0xFF05080F.toInt() })
                val shift = sin(progress * 24f) * 8f
                canvas.drawRect(innerL + shift, barTop + 3f, innerL + animW + shift, barTop + barH * 0.45f, Paint().apply { color = 0xAA00E5FF.toInt() })
                canvas.drawRect(innerL - shift, barTop + barH * 0.55f, innerL + animW - shift, barTop + barH - 3f, Paint().apply { color = 0xAAFF4D6D.toInt() })
            }
            InvestigativeDocStyle.WHISTLEBLOWER_ENCRYPTED -> {
                canvas.drawRoundRect(barRect, 6f, 6f, Paint().apply { color = 0xFF041410.toInt() })
                canvas.drawRoundRect(RectF(innerL, barTop, innerL + animW, barTop + barH), 6f, 6f, Paint().apply { color = withAlpha(accent, 90) })
                val encTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.MONOSPACE
                    textSize = barH * 0.36f
                    color = accent
                }
                canvas.drawText("0x9F4A••[ENCRYPTED]••7C1E", innerL + 10f, barRect.centerY() + encTp.textSize * 0.34f, encTp)
            }
            else -> {
                canvas.drawRoundRect(RectF(innerL, barTop, innerL + animW, barTop + barH), 5f, 5f, Paint().apply { color = Color.BLACK })
                canvas.drawRoundRect(barRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE; strokeWidth = 1.8f; color = withAlpha(accent, 175)
                })
                val redTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.MONOSPACE
                    textSize = barH * 0.35f
                    color = accent
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                canvas.drawText("██████ · ${badgeTxt.take(12)} · ██████", barRect.centerX(), barRect.centerY() + redTp.textSize * 0.35f, redTp)
            }
        }

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.042f).coerceIn(10f, 30f)
            color = 0xFF94A3B8.toInt()
        }
        drawWrappedText(canvas, config.bodyText, innerL, barRect.bottom + minOf(w, h) * 0.03f, contentW, bodyPaint, maxLines = 2)
    }

    private fun drawStatTelemetryCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        style: InvestigativeDocStyle,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.048f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.06f

        val bgStart = when (style) {
            InvestigativeDocStyle.MONEY_TRAIL_LEDGER -> 0xEE071A14.toInt()
            InvestigativeDocStyle.HISTORICAL_CHRONICLE_SCROLL -> 0xEE1F150B.toInt()
            InvestigativeDocStyle.FLIGHT_BLACKBOX_TELEMETRY -> 0xEE1A1008.toInt()
            else -> 0xEA0B1120.toInt()
        }
        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, bgStart, 0xF406080E.toInt(), Shader.TileMode.CLAMP)
            }
        )
        // Left vibrant Vox accent stripe
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + radius * 0.5f, rect.left + (rect.width() * 0.022f).coerceAtLeast(6f), rect.bottom - radius * 0.5f),
            4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )
        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE; strokeWidth = 2f; color = withAlpha(accent, 150)
            }
        )

        val innerL = rect.left + rect.width() * 0.07f
        val contentW = rect.width() * 0.86f
        val eased = 1f - (1f - progress) * (1f - progress)
        val currentNum = (config.counterStart + (config.counterEnd - config.counterStart) * eased).roundToInt()

        drawBadgePill(canvas, innerL, rect.top + rect.height() * 0.11f, config.badgeTag.ifBlank { style.defaultBadge }, accent, minOf(w, h) * 0.036f, tf)

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.056f).coerceIn(12f, 40f)
            color = 0xFFE2E8F0.toInt()
            isFakeBoldText = true
        }
        val headEnd = drawWrappedText(canvas, config.headline, innerL, rect.top + rect.height() * 0.24f, contentW, headPaint, maxLines = 1)

        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.20f).coerceIn(24f, 130f)
            color = accent
            isFakeBoldText = true
        }
        val numText = "${config.counterPrefix}$currentNum${config.counterSuffix}"
        val numY = headEnd + numPaint.textSize * 0.96f
        canvas.drawText(numText, innerL, numY, numPaint)

        // Animated progress / timeline / survey gauge
        val barY = numY + minOf(w, h) * 0.04f
        val barH = (minOf(w, h) * 0.042f).coerceIn(6f, 18f)
        canvas.drawRoundRect(RectF(innerL, barY, innerL + contentW, barY + barH), barH * 0.5f, barH * 0.5f, Paint().apply { color = 0xFF1A2234.toInt() })
        canvas.drawRoundRect(
            RectF(innerL, barY, innerL + (contentW * eased).coerceAtLeast(barH), barY + barH),
            barH * 0.5f, barH * 0.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.042f).coerceIn(10f, 30f)
            color = 0xFFCBD5E1.toInt()
        }
        drawWrappedText(canvas, config.bodyText, innerL, barY + barH + minOf(w, h) * 0.03f, contentW, bodyPaint, maxLines = 2)
    }

    private fun drawReconHudCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        style: InvestigativeDocStyle,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.04f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.045f

        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCE050A12.toInt() })

        // CRT / Surveillance horizontal scanlines
        val scanP = Paint().apply { color = 0x1AFFFFFF; strokeWidth = 1f }
        var sy = rect.top + 6f
        val step = (rect.height() / 22f).coerceAtLeast(5f)
        while (sy < rect.bottom - 6f) {
            canvas.drawLine(rect.left, sy, rect.right, sy, scanP)
            sy += step
        }

        // Animated laser scan line sweeping vertically
        val laserY = rect.top + rect.height() * (0.12f + 0.76f * progress)
        canvas.drawLine(rect.left + 8f, laserY, rect.right - 8f, laserY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 3.5f; color = withAlpha(accent, 185)
        })

        // Reticle rings on right side
        val retR = minOf(rect.width(), rect.height()) * 0.19f
        val rx = rect.right - rect.width() * 0.21f
        val ry = rect.centerY()
        val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 2.2f; color = withAlpha(accent, 175)
        }
        canvas.drawCircle(rx, ry, retR, ringP)
        canvas.drawArc(RectF(rx - retR * 0.72f, ry - retR * 0.72f, rx + retR * 0.72f, ry + retR * 0.72f), progress * 360f, 110f, false, ringP)
        canvas.drawLine(rx - retR * 1.15f, ry, rx + retR * 1.15f, ry, ringP)
        canvas.drawLine(rx, ry - retR * 1.15f, rx, ry + retR * 1.15f, ringP)

        drawCornerBrackets(canvas, rect, accent, minOf(w, h) * 0.08f)

        val innerL = rect.left + rect.width() * 0.06f
        val leftMaxW = rect.width() * 0.56f
        drawBadgePill(canvas, innerL, rect.top + rect.height() * 0.11f, config.badgeTag.ifBlank { style.defaultBadge }, accent, minOf(w, h) * 0.036f, tf)

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.064f).coerceIn(12f, 44f)
            color = Color.WHITE
            isFakeBoldText = true
        }
        val hEnd = drawWrappedText(canvas, config.headline, innerL, rect.top + rect.height() * 0.28f, leftMaxW, headPaint, maxLines = 2)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.044f).coerceIn(10f, 30f)
            color = 0xFFCBD5E1.toInt()
        }
        drawWrappedText(canvas, config.bodyText, innerL, hEnd + minOf(w, h) * 0.03f, leftMaxW, bodyPaint, maxLines = 3)

        val tcPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = (minOf(w, h) * 0.036f).coerceIn(9f, 24f)
            color = accent
        }
        val tcText = "%s · %02d:%02d.%02d".format(
            config.sourceCitation.ifBlank { style.defaultCitationBn },
            ((progress * 59).toInt()) / 60,
            (progress * 59).toInt() % 60,
            ((progress * 99) % 100).toInt()
        )
        canvas.drawText(tcText, innerL, rect.bottom - minOf(w, h) * 0.07f, tcPaint)
    }

    private fun drawDigitalLeakCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        style: InvestigativeDocStyle,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.048f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.06f

        val bg = if (style == InvestigativeDocStyle.TERMINAL_CYBER_BREACH) 0xF5040B0E.toInt() else 0xF20F172A.toInt()
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 2f; color = withAlpha(accent, 170)
        })

        // Window dots header
        val topBarH = rect.height() * 0.18f
        canvas.drawRoundRect(RectF(rect.left, rect.top, rect.right, rect.top + topBarH), radius, radius, Paint().apply { color = 0xFF162033.toInt() })
        val dotR = (topBarH * 0.18f).coerceIn(3f, 8f)
        val dotY = rect.top + topBarH * 0.5f
        listOf(0xFFFF5F56.toInt(), 0xFFFFBD2E.toInt(), 0xFF27C93F.toInt()).forEachIndexed { idx, col ->
            canvas.drawCircle(rect.left + rect.width() * 0.06f + idx * dotR * 3.1f, dotY, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        }

        val innerL = rect.left + rect.width() * 0.06f
        val contentW = rect.width() * 0.88f
        val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.036f).coerceIn(9f, 24f); color = accent; textAlign = Paint.Align.RIGHT; isFakeBoldText = true
        }
        canvas.drawText(config.badgeTag.ifBlank { style.defaultBadge }, rect.right - rect.width() * 0.06f, dotY + badgeTp.textSize * 0.34f, badgeTp)

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (style == InvestigativeDocStyle.TERMINAL_CYBER_BREACH) Typeface.MONOSPACE else tf
            textSize = (minOf(w, h) * 0.056f).coerceIn(11f, 38f)
            color = if (style == InvestigativeDocStyle.TERMINAL_CYBER_BREACH) accent else Color.WHITE
            isFakeBoldText = true
        }
        val hEnd = drawWrappedText(canvas, config.headline, innerL, rect.top + topBarH + minOf(w, h) * 0.04f, contentW, headPaint, maxLines = 1)

        // Chat / Post / Terminal bubble box
        val bubbleTop = hEnd + minOf(w, h) * 0.03f
        val bubbleRect = RectF(innerL, bubbleTop, innerL + contentW, rect.bottom - minOf(w, h) * 0.12f)
        canvas.drawRoundRect(bubbleRect, minOf(w, h) * 0.04f, minOf(w, h) * 0.04f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (style == InvestigativeDocStyle.LEAKED_CHAT_MESSAGE) 0xFF0E2920.toInt() else 0xFF0A101D.toInt()
        })
        canvas.drawRoundRect(bubbleRect, minOf(w, h) * 0.04f, minOf(w, h) * 0.04f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 1.5f; color = withAlpha(accent, 95)
        })

        val revealedLen = (config.bodyText.length * (progress * 1.4f).coerceIn(0.15f, 1f)).roundToInt().coerceIn(0, config.bodyText.length)
        val shownBody = if (style == InvestigativeDocStyle.TERMINAL_CYBER_BREACH) "> ${config.bodyText.take(revealedLen)}_" else config.bodyText
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = (minOf(w, h) * 0.047f).coerceIn(10f, 32f)
            color = Color.WHITE
        }
        drawWrappedText(canvas, shownBody, bubbleRect.left + 14f, bubbleRect.top + 12f, (bubbleRect.width() - 28f).coerceAtLeast(24f), bodyPaint, maxLines = 3)

        val citeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.034f).coerceIn(8f, 22f); color = 0xFF94A3B8.toInt()
        }
        canvas.drawText(config.sourceCitation.ifBlank { style.defaultCitationBn }, innerL, rect.bottom - minOf(w, h) * 0.04f, citeTp)
    }

    private fun drawInterrogationAudioCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.048f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.055f

        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEE120A12.toInt() })
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 2f; color = accent
        })

        val innerL = rect.left + rect.width() * 0.06f
        val contentW = rect.width() * 0.88f
        drawBadgePill(canvas, innerL, rect.top + rect.height() * 0.10f, config.badgeTag.ifBlank { "TAPE #07" }, accent, minOf(w, h) * 0.036f, tf)

        // Animated audio spectrum waveform strip
        val waveTop = rect.top + rect.height() * 0.25f
        val waveH = rect.height() * 0.20f
        val barCount = 32
        val stepW = contentW / barCount
        for (i in 0 until barCount) {
            val phase = i * 0.45f + progress * 14f
            val amp = (0.18f + 0.82f * abs(sin(phase) * cos(i * 0.23f + progress * 6f))).coerceIn(0.15f, 1f)
            val bh = waveH * amp
            val bx = innerL + i * stepW
            val active = (i.toFloat() / barCount) <= progress
            val col = if (active) accent else withAlpha(accent, 75)
            canvas.drawRoundRect(RectF(bx, waveTop + (waveH - bh) * 0.5f, bx + stepW * 0.65f, waveTop + (waveH + bh) * 0.5f), 3f, 3f, Paint().apply { color = col })
        }

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.056f).coerceIn(11f, 38f); color = Color.WHITE; isFakeBoldText = true
        }
        val hEnd = drawWrappedText(canvas, config.headline, innerL, waveTop + waveH + minOf(w, h) * 0.03f, contentW, headPaint, maxLines = 1)
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.044f).coerceIn(10f, 30f); color = 0xFFE2E8F0.toInt()
        }
        drawWrappedText(canvas, config.bodyText, innerL, hEnd + minOf(w, h) * 0.02f, contentW, bodyPaint, maxLines = 2)
    }

    private fun drawChapterDossierCard(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: InvestigativeDocConfig,
        progress: Float,
        accent: Int,
        tf: Typeface
    ) {
        val pad = minOf(w, h) * 0.05f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val radius = minOf(w, h) * 0.05f

        canvas.drawRoundRect(
            rect, radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(rect.centerX(), rect.centerY(), maxOf(rect.width(), rect.height()) * 0.65f, 0xF0151A28.toInt(), 0xF707090F.toInt(), Shader.TileMode.CLAMP)
            }
        )
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 1.8f; color = withAlpha(accent, 145)
        })

        // Watermark badge centered high
        val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.045f).coerceIn(11f, 32f); color = accent; textAlign = Paint.Align.CENTER; isFakeBoldText = true
        }
        canvas.drawText(config.badgeTag.ifBlank { "CHAPTER 01" }, rect.centerX(), rect.top + rect.height() * 0.24f, badgeTp)

        // Expanding center gold rule
        val lineHalf = (rect.width() * 0.34f) * (progress * 1.6f).coerceIn(0.15f, 1f)
        val lineY = rect.top + rect.height() * 0.31f
        canvas.drawLine(rect.centerX() - lineHalf, lineY, rect.centerX() + lineHalf, lineY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 3f; color = accent
        })

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.080f).coerceIn(14f, 58f); color = Color.WHITE; isFakeBoldText = true
        }
        val hEnd = drawWrappedText(canvas, config.headline, rect.left + rect.width() * 0.08f, lineY + minOf(w, h) * 0.05f, rect.width() * 0.84f, headPaint, maxLines = 2, align = Layout.Alignment.ALIGN_CENTER)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.044f).coerceIn(10f, 30f); color = 0xFFCBD5E1.toInt()
        }
        drawWrappedText(canvas, config.bodyText, rect.left + rect.width() * 0.1f, hEnd + minOf(w, h) * 0.03f, rect.width() * 0.8f, bodyPaint, maxLines = 2, align = Layout.Alignment.ALIGN_CENTER)
    }

    private fun drawMapRadarPro(
        canvas: Canvas,
        w: Float,
        h: Float,
        inv: InvestigativeDocConfig,
        progress: Float,
        tf: Typeface
    ) {
        val radarStyle = inv.mapStyle
        val gridCol = radarStyle.gridHex.toInt()
        val routeCol = radarStyle.routeHex.toInt()
        val markerCol = radarStyle.markerHex.toInt()
        val pad = minOf(w, h) * 0.04f
        val box = RectF(pad, pad, w - pad, h - pad)
        val rad = minOf(w, h) * 0.05f

        canvas.drawRoundRect(box, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = radarStyle.bgHex.toInt() })
        canvas.drawRoundRect(box, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 2.5f; color = withAlpha(gridCol, 150)
        })

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.2f; color = withAlpha(gridCol, 36) }
        for (c in 1 until 9) {
            val gx = box.left + box.width() * c / 9f
            canvas.drawLine(gx, box.top, gx, box.bottom, gridPaint)
        }
        for (r in 1 until 6) {
            val gy = box.top + box.height() * r / 6f
            canvas.drawLine(box.left, gy, box.right, gy, gridPaint)
        }

        // Radar range circles centered in frame
        val radarRingP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 1.2f; color = withAlpha(gridCol, 38)
        }
        canvas.drawCircle(box.centerX(), box.centerY(), minOf(box.width(), box.height()) * 0.24f, radarRingP)
        canvas.drawCircle(box.centerX(), box.centerY(), minOf(box.width(), box.height()) * 0.42f, radarRingP)

        val ax = box.left + box.width() * inv.pointAX.coerceIn(0.06f, 0.94f)
        val ay = box.top + box.height() * inv.pointAY.coerceIn(0.14f, 0.88f)
        val bx = box.left + box.width() * inv.pointBX.coerceIn(0.06f, 0.94f)
        val by = box.top + box.height() * inv.pointBY.coerceIn(0.14f, 0.88f)
        val ctrlX = if (inv.useWaypointC) box.left + box.width() * inv.pointCX.coerceIn(0.06f, 0.94f) else (ax + bx) * 0.5f
        val ctrlY = if (inv.useWaypointC) box.top + box.height() * inv.pointCY.coerceIn(0.14f, 0.88f) else maxOf(box.top + box.height() * 0.12f, minOf(ay, by) - box.height() * 0.18f)

        val fullPath = Path().apply { moveTo(ax, ay); quadTo(ctrlX, ctrlY, bx, by) }
        canvas.drawPath(fullPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = minOf(w, h) * 0.008f
            color = withAlpha(routeCol, 72)
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        })

        val animT = minOf(1f, progress * 1.15f).coerceAtLeast(0.02f)
        val activePath = Path()
        var curX = ax; var curY = ay
        for (s in 0..28) {
            val st = (s / 28f) * animT
            val omt = 1f - st
            val px = omt * omt * ax + 2f * omt * st * ctrlX + st * st * bx
            val py = omt * omt * ay + 2f * omt * st * ctrlY + st * st * by
            if (s == 0) activePath.moveTo(px, py) else activePath.lineTo(px, py)
            if (s == 28) { curX = px; curY = py }
        }
        canvas.drawPath(activePath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = minOf(w, h) * 0.024f; strokeCap = Paint.Cap.ROUND; color = withAlpha(routeCol, 72)
        })
        canvas.drawPath(activePath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = minOf(w, h) * 0.010f; strokeCap = Paint.Cap.ROUND; color = routeCol
        })

        val pulseR = minOf(w, h) * (0.025f + 0.032f * ((progress * 5f) % 1f))
        val dotR = minOf(w, h) * 0.018f
        canvas.drawCircle(ax, ay, pulseR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(markerCol, 70) })
        canvas.drawCircle(ax, ay, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = markerCol })
        canvas.drawCircle(bx, by, pulseR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(routeCol, 70) })
        canvas.drawCircle(bx, by, dotR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = routeCol })
        if (inv.useWaypointC) {
            canvas.drawCircle(ctrlX, ctrlY, dotR * 0.85f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }
        canvas.drawCircle(curX, curY, dotR * 1.1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        val lblP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = (minOf(w, h) * 0.040f).coerceIn(10f, 28f); color = Color.WHITE; isFakeBoldText = true
        }
        canvas.drawText(inv.pointALabel, ax - dotR, ay + lblP.textSize * 1.3f, lblP)
        canvas.drawText(inv.pointBLabel, bx - dotR * 1.5f, by - dotR * 1.2f, lblP)
        val routeTitle = if (inv.useWaypointC && inv.pointCLabel.isNotBlank()) {
            "${inv.headline} · ${inv.pointALabel} ➔ ${inv.pointCLabel} ➔ ${inv.pointBLabel}"
        } else {
            "${inv.headline} · ${inv.pointALabel} ➔ ${inv.pointBLabel}"
        }
        canvas.drawText(routeTitle, box.left + box.width() * 0.04f, box.top + lblP.textSize * 1.55f, lblP)
        if (inv.distanceLabel.isNotBlank()) {
            val distP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf; textSize = lblP.textSize; color = routeCol; textAlign = Paint.Align.RIGHT; isFakeBoldText = true
            }
            canvas.drawText(inv.distanceLabel, box.right - box.width() * 0.04f, box.bottom - box.height() * 0.05f, distP)
        }
    }

    private fun drawCornerBrackets(canvas: Canvas, rect: RectF, color: Int, len: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 3f; strokeCap = Paint.Cap.ROUND; this.color = color
        }
        // Top-left
        canvas.drawLine(rect.left, rect.top + len, rect.left, rect.top, p)
        canvas.drawLine(rect.left, rect.top, rect.left + len, rect.top, p)
        // Top-right
        canvas.drawLine(rect.right - len, rect.top, rect.right, rect.top, p)
        canvas.drawLine(rect.right, rect.top, rect.right, rect.top + len, p)
        // Bottom-left
        canvas.drawLine(rect.left, rect.bottom - len, rect.left, rect.bottom, p)
        canvas.drawLine(rect.left, rect.bottom, rect.left + len, rect.bottom, p)
        // Bottom-right
        canvas.drawLine(rect.right - len, rect.bottom, rect.right, rect.bottom, p)
        canvas.drawLine(rect.right, rect.bottom - len, rect.right, rect.bottom, p)
    }

    private fun drawBadgePill(canvas: Canvas, x: Float, y: Float, text: String, accent: Int, textSizePx: Float, tf: Typeface) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = textSizePx.coerceIn(9f, 26f)
            color = 0xFF0A0C12.toInt()
            isFakeBoldText = true
        }
        val tw = tp.measureText(text)
        val padX = textSizePx * 0.7f
        val pillH = textSizePx * 1.55f
        canvas.drawRoundRect(RectF(x, y, x + tw + padX * 2f, y + pillH), pillH * 0.45f, pillH * 0.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        canvas.drawText(text, x + padX, y + pillH * 0.73f, tp)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxW: Float,
        paint: TextPaint,
        maxLines: Int = 2,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        if (text.isBlank()) return y
        val safeW = maxW.roundToInt().coerceAtLeast(16)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(align)
            .setMaxLines(maxLines)
            .setLineSpacing(0f, 1.08f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}

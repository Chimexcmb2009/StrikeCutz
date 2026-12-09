package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.SpeedChangeEffect
import com.example.model.AspectRatioPreset
import com.example.model.ColorGradeConfig
import com.example.model.KillCalloutType
import com.example.model.LutPreset
import com.example.model.OverlayConfig
import com.example.model.SpeedPreset
import com.example.model.TransitionStyle
import kotlin.math.cos
import kotlin.math.sin

@OptIn(UnstableApi::class)
object StrikeEffectsBuilder {

    fun buildPreviewVideoEffects(
        colorGrade: ColorGradeConfig,
        overlay: OverlayConfig,
        aspectRatio: AspectRatioPreset,
        includeOverlayBitmap: Boolean = true,
    ): List<Effect> {
        val effects = mutableListOf<Effect>()
        effects += buildColorEffects(colorGrade)

        if (overlay.screenShakeEnabled) {
            effects += MatrixTransformation { timeUs ->
                val matrix = Matrix()
                val t = timeUs / 1_000_000f
                val dx = sin(t * 26f) * 0.012f
                val dy = cos(t * 31f) * 0.012f
                matrix.postScale(1.04f, 1.04f)
                matrix.postTranslate(dx, dy)
                matrix
            }
        } else if (overlay.zoomPunchOnCut) {
            effects += MatrixTransformation { timeUs ->
                val matrix = Matrix()
                val progress = (timeUs / 320_000f).coerceIn(0f, 1f)
                val scale = 1.12f - (0.12f * progress)
                matrix.postScale(scale, scale)
                matrix
            }
        }

        effects += Presentation.createForAspectRatio(
            aspectRatio.ratioFloat,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
        )

        if (includeOverlayBitmap && hasVisualOverlay(colorGrade, overlay)) {
            val bitmap = renderOverlayBitmap(
                width = 1080,
                height = when (aspectRatio) {
                    AspectRatioPreset.PORTRAIT_9_16 -> 1920
                    AspectRatioPreset.LANDSCAPE_16_9 -> 608
                    AspectRatioPreset.FEED_4_5 -> 1350
                    AspectRatioPreset.SQUARE_1_1 -> 1080
                },
                colorGrade = colorGrade,
                overlay = overlay,
            )
            effects += OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(bitmap)))
        }

        return effects
    }

    fun buildExportClipVideoEffects(
        colorGrade: ColorGradeConfig,
        overlay: OverlayConfig,
        aspectRatio: AspectRatioPreset,
        targetShortSide: Int,
        speedPreset: SpeedPreset,
        transitionIn: TransitionStyle,
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        if (speedPreset != SpeedPreset.NORMAL_1X) {
            effects += SpeedChangeEffect(speedPreset.multiplier)
        }

        effects += buildColorEffects(colorGrade)

        when (transitionIn) {
            TransitionStyle.ZOOM_PUNCH -> {
                effects += MatrixTransformation { timeUs ->
                    val matrix = Matrix()
                    val p = (timeUs / 280_000f).coerceIn(0f, 1f)
                    val s = 1.24f - 0.24f * p
                    matrix.postScale(s, s)
                    matrix
                }
            }
            TransitionStyle.GLITCH_SNAP -> {
                effects += MatrixTransformation { timeUs ->
                    val matrix = Matrix()
                    if (timeUs < 220_000L) {
                        val jitter = sin(timeUs / 12_000f) * 0.04f
                        matrix.postScale(1.08f, 1.08f)
                        matrix.postTranslate(jitter, -jitter * 0.5f)
                    }
                    matrix
                }
            }
            TransitionStyle.CRIMSON_FLASH, TransitionStyle.BLACK_WIPE, TransitionStyle.NONE -> {
                if (overlay.zoomPunchOnCut) {
                    effects += MatrixTransformation { timeUs ->
                        val matrix = Matrix()
                        val p = (timeUs / 300_000f).coerceIn(0f, 1f)
                        val s = 1.10f - 0.10f * p
                        matrix.postScale(s, s)
                        matrix
                    }
                }
            }
        }

        if (overlay.screenShakeEnabled) {
            effects += MatrixTransformation { timeUs ->
                val matrix = Matrix()
                val t = timeUs / 1_000_000f
                matrix.postScale(1.04f, 1.04f)
                matrix.postTranslate(sin(t * 28f) * 0.014f, cos(t * 33f) * 0.014f)
                matrix
            }
        }

        val (outW, outH) = computeOutputDimensions(aspectRatio, targetShortSide)
        effects += Presentation.createForWidthAndHeight(
            outW,
            outH,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
        )

        if (hasVisualOverlay(colorGrade, overlay)) {
            val bitmap = renderOverlayBitmap(
                width = outW,
                height = outH,
                colorGrade = colorGrade,
                overlay = overlay,
            )
            effects += OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(bitmap)))
        }

        return effects
    }

    fun computeOutputDimensions(aspectRatio: AspectRatioPreset, shortSide: Int): Pair<Int, Int> {
        val alignedShort = (shortSide / 2) * 2
        return when (aspectRatio) {
            AspectRatioPreset.PORTRAIT_9_16 -> {
                val h = ((alignedShort * 16f / 9f).toInt() / 2) * 2
                alignedShort to h
            }
            AspectRatioPreset.LANDSCAPE_16_9 -> {
                val w = ((alignedShort * 16f / 9f).toInt() / 2) * 2
                w to alignedShort
            }
            AspectRatioPreset.FEED_4_5 -> {
                val h = ((alignedShort * 5f / 4f).toInt() / 2) * 2
                alignedShort to h
            }
            AspectRatioPreset.SQUARE_1_1 -> alignedShort to alignedShort
        }
    }

    private fun buildColorEffects(colorGrade: ColorGradeConfig): List<Effect> {
        val lut = colorGrade.lutPreset
        val ultraBoost = if (colorGrade.ultraCrispEnabled) 0.14f else 0f
        val totalBrightness = (lut.brightness + colorGrade.brightness).coerceIn(-0.8f, 0.8f)
        val totalContrast = (lut.contrast + colorGrade.contrast + ultraBoost).coerceIn(-0.8f, 0.9f)
        val totalSaturation = ((lut.saturation + colorGrade.saturation + ultraBoost * 0.5f) * 100f)
            .coerceIn(-100f, 100f)

        val warmRed = (colorGrade.temperature.coerceAtLeast(0f) * 0.25f)
        val coolBlue = ((-colorGrade.temperature).coerceAtLeast(0f) * 0.25f)

        val rGain = (lut.redGain * colorGrade.redBoost + warmRed).coerceIn(0.4f, 2.0f)
        val gGain = lut.greenGain.coerceIn(0.4f, 2.0f)
        val bGain = (lut.blueGain + coolBlue).coerceIn(0.4f, 2.0f)

        val list = mutableListOf<Effect>()
        if (totalBrightness != 0f) {
            list += Brightness(totalBrightness)
        }
        if (totalContrast != 0f) {
            list += Contrast(totalContrast)
        }
        if (totalSaturation != 0f || lut.hueShift != 0f) {
            list += HslAdjustment.Builder()
                .adjustHue(lut.hueShift)
                .adjustSaturation(totalSaturation)
                .build()
        }
        if (lut != LutPreset.NONE || rGain != 1f || gGain != 1f || bGain != 1f) {
            list += RgbAdjustment.Builder()
                .setRedScale(rGain)
                .setGreenScale(gGain)
                .setBlueScale(bGain)
                .build()
        }
        return list
    }

    private fun hasVisualOverlay(colorGrade: ColorGradeConfig, overlay: OverlayConfig): Boolean {
        return colorGrade.vignetteStrength > 0.05f ||
            overlay.showWatermark ||
            overlay.calloutType != KillCalloutType.NONE ||
            overlay.headlineText.isNotBlank()
    }

    private fun renderOverlayBitmap(
        width: Int,
        height: Int,
        colorGrade: ColorGradeConfig,
        overlay: OverlayConfig,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val minSide = minOf(width, height).toFloat()

        // 1. Tactical Blood Vignette
        if (colorGrade.vignetteStrength > 0.05f) {
            val alpha = (colorGrade.vignetteStrength.coerceIn(0f, 1f) * 185).toInt()
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width / 2f,
                    height / 2f,
                    maxOf(width, height) * 0.68f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((alpha * 0.25f).toInt(), 25, 0, 6),
                        Color.argb(alpha, 8, 2, 5),
                    ),
                    floatArrayOf(0.45f, 0.78f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
        }

        // 2. Killstreak Callout Badge (Top-Center Tactical HUD)
        if (overlay.calloutType != KillCalloutType.NONE) {
            val badgeText = overlay.calloutType.badgeText
            val accent = overlay.calloutType.accentHex.toInt()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = minSide * 0.036f
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            val textWidth = textPaint.measureText(badgeText)
            val padX = minSide * 0.035f
            val boxW = textWidth + padX * 2.2f
            val boxH = minSide * 0.075f
            val left = (width - boxW) / 2f
            val top = height * 0.085f
            val rect = RectF(left, top, left + boxW, top + boxH)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left,
                    rect.top,
                    rect.right,
                    rect.bottom,
                    Color.argb(220, 20, 10, 14),
                    Color.argb(220, 45, 8, 16),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(rect, 14f, 14f, bgPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = minSide * 0.004f
                color = accent
            }
            canvas.drawRoundRect(rect, 14f, 14f, borderPaint)

            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(
                RectF(rect.left + 8f, rect.top + 8f, rect.left + 16f, rect.bottom - 8f),
                4f,
                4f,
                barPaint,
            )

            val fm = textPaint.fontMetrics
            val textY = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(badgeText, rect.left + padX * 1.25f, textY, textPaint)
        }

        // 3. Kinetic Headline Banner (Bottom-Third safe above TikTok/Reels controls)
        if (overlay.headlineText.isNotBlank()) {
            val text = overlay.headlineText.trim().uppercase()
            val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = minSide * 0.056f
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                setShadowLayer(12f, 0f, 4f, overlay.headlineColorHex.toInt())
            }
            canvas.drawText(text, width / 2f, height * 0.78f, headlinePaint)
        }

        // 4. Creator Watermark Tag
        if (overlay.showWatermark && overlay.watermarkText.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 245, 247, 250)
                textSize = minSide * 0.032f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setShadowLayer(8f, 0f, 2f, Color.argb(200, 255, 30, 56))
            }
            canvas.drawText(
                overlay.watermarkText.trim(),
                width * 0.05f,
                height * 0.92f,
                wmPaint,
            )
        }

        return bitmap
    }
}

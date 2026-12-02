package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.model.WatermarkCardStyle
import com.example.domain.model.WatermarkConfig
import com.example.domain.model.WatermarkPosition
import com.example.domain.model.WatermarkTemplate
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class WatermarkPayload(
    val dateTimeText: String,
    val addressText: String,
    val coordinatesText: String,
    val accuracyText: String,
    val mapsUrlText: String,
    val customNote: String,
    val isWeakAccuracy: Boolean = false
)

@Singleton
class WatermarkRenderer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val displayTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }
    private val bodyTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
            ?: Typeface.DEFAULT
    }
    private val monoTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE
    }

    fun burnWatermark(
        bitmap: Bitmap,
        payload: WatermarkPayload,
        config: WatermarkConfig
    ) {
        val canvas = Canvas(bitmap)
        drawWatermark(canvas, bitmap.width, bitmap.height, payload, config)
    }

    fun drawWatermark(
        canvas: Canvas,
        width: Int,
        height: Int,
        payload: WatermarkPayload,
        config: WatermarkConfig
    ) {
        if (width <= 0 || height <= 0) return
        val scale = min(width, height) / 1080f
        val fontMul = config.fontSize.multiplier
        val s = scale * fontMul

        val isLightCard = config.cardStyle == WatermarkCardStyle.LIGHT
        val isTransparentCard = config.cardStyle == WatermarkCardStyle.TRANSPARENT
        val bgAlpha = when {
            config.template == WatermarkTemplate.CLEAN_TEXT_OVERLAY -> 0
            isTransparentCard -> (config.opacity * 0.35f * 255f).roundToInt().coerceIn(0, 255)
            else -> (config.opacity * 255f).roundToInt().coerceIn(0, 255)
        }

        val bgColor = if (isLightCard) {
            Color.argb(bgAlpha, 248, 251, 249)
        } else {
            Color.argb(bgAlpha, 11, 18, 16)
        }

        val primaryTextColor = if (isLightCard && config.template != WatermarkTemplate.CLEAN_TEXT_OVERLAY) {
            Color.rgb(18, 28, 24)
        } else {
            Color.WHITE
        }

        val secondaryTextColor = if (isLightCard && config.template != WatermarkTemplate.CLEAN_TEXT_OVERLAY) {
            Color.rgb(63, 73, 68)
        } else {
            Color.argb(230, 224, 236, 231)
        }

        val accentColor = if (isLightCard && config.template != WatermarkTemplate.CLEAN_TEXT_OVERLAY) {
            Color.rgb(11, 110, 79)
        } else {
            Color.rgb(94, 226, 179)
        }

        when (config.template) {
            WatermarkTemplate.MINIMAL_PROFESSIONAL -> drawMinimalProfessional(
                canvas, width, height, scale, s, payload, config,
                bgColor, primaryTextColor, secondaryTextColor, accentColor
            )
            WatermarkTemplate.CLASSIC_LOCATION_CARD -> drawClassicLocationCard(
                canvas, width, height, scale, s, payload, config,
                bgColor, primaryTextColor, secondaryTextColor, accentColor
            )
            WatermarkTemplate.COMPACT_CORNER -> drawCompactCorner(
                canvas, width, height, scale, s, payload, config,
                bgColor, primaryTextColor, secondaryTextColor, accentColor
            )
            WatermarkTemplate.MODERN_GLASS_BANNER -> drawModernGlassBanner(
                canvas, width, height, scale, s, payload, config,
                bgColor, primaryTextColor, secondaryTextColor, accentColor
            )
            WatermarkTemplate.CLEAN_TEXT_OVERLAY -> drawCleanTextOverlay(
                canvas, width, height, scale, s, payload, config
            )
        }
    }

    private fun drawMinimalProfessional(
        canvas: Canvas,
        width: Int,
        height: Int,
        scale: Float,
        s: Float,
        payload: WatermarkPayload,
        config: WatermarkConfig,
        bgColor: Int,
        primaryTextColor: Int,
        secondaryTextColor: Int,
        accentColor: Int
    ) {
        val outerMargin = 28f * scale
        val padH = 26f * scale
        val padV = 22f * scale
        val cardWidth = width - (outerMargin * 2f)
        val pinSize = 30f * s
        val pinGap = 16f * scale

        val titlePaint = makeTextPaint(25f * s, primaryTextColor, bodyTypeface, bold = true)
        val metaPaint = makeTextPaint(20f * s, secondaryTextColor, monoTypeface, bold = false)
        val notePaint = makeTextPaint(21f * s, accentColor, bodyTypeface, bold = true)

        val textMaxWidth = (cardWidth - padH * 2f - pinSize - pinGap).toInt().coerceAtLeast(100)

        val addressLayout = if (config.showAddress) {
            buildLayout(payload.addressText, titlePaint, textMaxWidth)
        } else null

        val metaLine = buildMetaLine(payload, config, includeDateTime = true)
        val metaLayout = if (metaLine.isNotBlank()) buildLayout(metaLine, metaPaint, textMaxWidth) else null

        val noteLayout = if (config.showCustomNote && payload.customNote.isNotBlank()) {
            buildLayout("Note: ${payload.customNote}", notePaint, textMaxWidth)
        } else null

        val mapsLayout = if (config.showMapsUrl) {
            buildLayout(payload.mapsUrlText, makeTextPaint(18f * s, accentColor, monoTypeface), textMaxWidth)
        } else null

        val contentHeight = listOfNotNull(addressLayout, metaLayout, mapsLayout, noteLayout)
            .sumOf { it.height }
            .toFloat() + (8f * scale * 2f)
        val boxHeight = max(contentHeight + padV * 2f, pinSize + padV * 2f)

        val top = if (config.position == WatermarkPosition.TOP) {
            outerMargin
        } else {
            height - outerMargin - boxHeight
        }
        val rect = RectF(outerMargin, top, width - outerMargin, top + boxHeight)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val radius = 20f * scale
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle top/left accent stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
            color = Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        // Location Pin icon
        drawLocationPin(
            canvas = canvas,
            cx = rect.left + padH + pinSize / 2f,
            cy = rect.top + padV + pinSize / 2f,
            size = pinSize,
            color = accentColor
        )

        var y = rect.top + padV
        val textX = rect.left + padH + pinSize + pinGap
        addressLayout?.let {
            drawLayout(canvas, it, textX, y)
            y += it.height + 6f * scale
        }
        metaLayout?.let {
            drawLayout(canvas, it, textX, y)
            y += it.height + 4f * scale
        }
        mapsLayout?.let {
            drawLayout(canvas, it, textX, y)
            y += it.height + 4f * scale
        }
        noteLayout?.let {
            drawLayout(canvas, it, textX, y)
        }
    }

    private fun drawClassicLocationCard(
        canvas: Canvas,
        width: Int,
        height: Int,
        scale: Float,
        s: Float,
        payload: WatermarkPayload,
        config: WatermarkConfig,
        bgColor: Int,
        primaryTextColor: Int,
        secondaryTextColor: Int,
        accentColor: Int
    ) {
        val outerMargin = 28f * scale
        val pad = 24f * scale
        val accentBarW = 10f * scale
        val cardWidth = width - outerMargin * 2f
        val textMaxWidth = (cardWidth - pad * 2f - accentBarW - 14f * scale).toInt().coerceAtLeast(100)

        val headerPaint = makeTextPaint(22f * s, accentColor, displayTypeface, bold = true)
        val addressPaint = makeTextPaint(25f * s, primaryTextColor, bodyTypeface, bold = true)
        val coordPaint = makeTextPaint(20f * s, secondaryTextColor, monoTypeface)
        val notePaint = makeTextPaint(20f * s, primaryTextColor, bodyTypeface)

        val headerText = buildString {
            if (config.showDateTime) append(payload.dateTimeText)
            if (config.showAccuracy) {
                if (isNotEmpty()) append("  •  ")
                append(payload.accuracyText)
            }
        }
        val headerLayout = if (headerText.isNotBlank()) buildLayout(headerText, headerPaint, textMaxWidth) else null
        val addressLayout = if (config.showAddress) buildLayout(payload.addressText, addressPaint, textMaxWidth) else null
        val coordText = buildString {
            if (config.showCoordinates) append(payload.coordinatesText)
            if (config.showMapsUrl) {
                if (isNotEmpty()) append("\n")
                append(payload.mapsUrlText)
            }
        }
        val coordLayout = if (coordText.isNotBlank()) buildLayout(coordText, coordPaint, textMaxWidth) else null
        val noteLayout = if (config.showCustomNote && payload.customNote.isNotBlank()) {
            buildLayout("📝 ${payload.customNote}", notePaint, textMaxWidth)
        } else null

        val layouts = listOfNotNull(headerLayout, addressLayout, coordLayout, noteLayout)
        val totalTextHeight = layouts.sumOf { it.height }.toFloat() + (layouts.size - 1).coerceAtLeast(0) * (7f * scale)
        val boxHeight = totalTextHeight + pad * 2f

        val top = if (config.position == WatermarkPosition.TOP) outerMargin else height - outerMargin - boxHeight
        val rect = RectF(outerMargin, top, width - outerMargin, top + boxHeight)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val radius = 16f * scale
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Left accent stripe
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val barRect = RectF(rect.left + 10f * scale, rect.top + 14f * scale, rect.left + 10f * scale + accentBarW, rect.bottom - 14f * scale)
        canvas.drawRoundRect(barRect, accentBarW / 2f, accentBarW / 2f, accentPaint)

        var y = rect.top + pad
        val x = barRect.right + 16f * scale
        headerLayout?.let {
            drawLayout(canvas, it, x, y)
            y += it.height + 7f * scale
        }
        addressLayout?.let {
            drawLayout(canvas, it, x, y)
            y += it.height + 7f * scale
        }
        coordLayout?.let {
            drawLayout(canvas, it, x, y)
            y += it.height + 7f * scale
        }
        noteLayout?.let {
            drawLayout(canvas, it, x, y)
        }
    }

    private fun drawCompactCorner(
        canvas: Canvas,
        width: Int,
        height: Int,
        scale: Float,
        s: Float,
        payload: WatermarkPayload,
        config: WatermarkConfig,
        bgColor: Int,
        primaryTextColor: Int,
        secondaryTextColor: Int,
        accentColor: Int
    ) {
        val outerMargin = 28f * scale
        val padH = 22f * scale
        val padV = 16f * scale
        val maxPillWidth = ((width - outerMargin * 2f) * 0.72f).toInt().coerceAtLeast(200)

        val titlePaint = makeTextPaint(20f * s, primaryTextColor, bodyTypeface, bold = true)
        val subPaint = makeTextPaint(17.5f * s, secondaryTextColor, monoTypeface)
        val accentPaint = makeTextPaint(17f * s, accentColor, monoTypeface, bold = true)

        val lines = mutableListOf<StaticLayout>()
        if (config.showAddress) {
            val shortAddr = payload.addressText.take(72) + if (payload.addressText.length > 72) "…" else ""
            lines += buildLayout(shortAddr, titlePaint, maxPillWidth - (padH * 2f).toInt())
        }
        val line2 = buildMetaLine(payload, config, includeDateTime = true)
        if (line2.isNotBlank()) {
            lines += buildLayout(line2, subPaint, maxPillWidth - (padH * 2f).toInt())
        }
        if (config.showMapsUrl) {
            lines += buildLayout(payload.mapsUrlText, accentPaint, maxPillWidth - (padH * 2f).toInt())
        }
        if (config.showCustomNote && payload.customNote.isNotBlank()) {
            lines += buildLayout(payload.customNote, titlePaint, maxPillWidth - (padH * 2f).toInt())
        }

        if (lines.isEmpty()) return

        var maxLineW = 0f
        for (layout in lines) {
            for (i in 0 until layout.lineCount) {
                maxLineW = max(maxLineW, layout.getLineWidth(i))
            }
        }
        val boxW = min(maxLineW + padH * 2f, maxPillWidth.toFloat())
        val boxH = lines.sumOf { it.height }.toFloat() + (lines.size - 1) * (4f * scale) + padV * 2f

        val top = if (config.position == WatermarkPosition.TOP) outerMargin else height - outerMargin - boxH
        val rect = RectF(outerMargin, top, outerMargin + boxW, top + boxH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, 18f * scale, 18f * scale, bgPaint)

        var y = rect.top + padV
        for (layout in lines) {
            drawLayout(canvas, layout, rect.left + padH, y)
            y += layout.height + 4f * scale
        }
    }

    private fun drawModernGlassBanner(
        canvas: Canvas,
        width: Int,
        height: Int,
        scale: Float,
        s: Float,
        payload: WatermarkPayload,
        config: WatermarkConfig,
        bgColor: Int,
        primaryTextColor: Int,
        secondaryTextColor: Int,
        accentColor: Int
    ) {
        val padH = 30f * scale
        val padV = 22f * scale
        val gap = 24f * scale
        val usableW = width - padH * 2f - gap
        val leftW = (usableW * 0.54f).toInt().coerceAtLeast(100)
        val rightW = (usableW * 0.46f).toInt().coerceAtLeast(100)

        val addrPaint = makeTextPaint(23f * s, primaryTextColor, bodyTypeface, bold = true)
        val notePaint = makeTextPaint(19.5f * s, accentColor, bodyTypeface, bold = true)
        val rightTitlePaint = makeTextPaint(20f * s, accentColor, monoTypeface, bold = true)
        val rightBodyPaint = makeTextPaint(18.5f * s, secondaryTextColor, monoTypeface)

        val leftText = buildString {
            if (config.showAddress) append(payload.addressText)
        }
        val leftAddrLayout = if (leftText.isNotBlank()) buildLayout(leftText, addrPaint, leftW) else null
        val leftNoteLayout = if (config.showCustomNote && payload.customNote.isNotBlank()) {
            buildLayout("Note: ${payload.customNote}", notePaint, leftW)
        } else null

        val rightTopText = buildString {
            if (config.showDateTime) append(payload.dateTimeText)
        }
        val rightTopLayout = if (rightTopText.isNotBlank()) {
            buildLayout(rightTopText, rightTitlePaint, rightW, Layout.Alignment.ALIGN_OPPOSITE)
        } else null

        val rightSubText = buildString {
            if (config.showCoordinates) append(payload.coordinatesText)
            if (config.showAccuracy) {
                if (isNotEmpty()) append(" • ")
                append(payload.accuracyText)
            }
            if (config.showMapsUrl) {
                if (isNotEmpty()) append("\n")
                append(payload.mapsUrlText)
            }
        }
        val rightSubLayout = if (rightSubText.isNotBlank()) {
            buildLayout(rightSubText, rightBodyPaint, rightW, Layout.Alignment.ALIGN_OPPOSITE)
        } else null

        val leftH = (leftAddrLayout?.height ?: 0) + (leftNoteLayout?.let { it.height + (6f * scale).toInt() } ?: 0)
        val rightH = (rightTopLayout?.height ?: 0) + (rightSubLayout?.let { it.height + (6f * scale).toInt() } ?: 0)
        val boxH = max(leftH, rightH) + padV * 2f

        val top = if (config.position == WatermarkPosition.TOP) 0f else height - boxH
        val rect = RectF(0f, top, width.toFloat(), top + boxH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRect(rect, bgPaint)

        // Divider rule
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            strokeWidth = 2f * scale
        }
        val divX = padH + leftW + gap / 2f
        canvas.drawLine(divX, rect.top + padV, divX, rect.bottom - padV, dividerPaint)

        var ly = rect.top + padV
        leftAddrLayout?.let {
            drawLayout(canvas, it, padH, ly)
            ly += it.height + 6f * scale
        }
        leftNoteLayout?.let {
            drawLayout(canvas, it, padH, ly)
        }

        var ry = rect.top + padV
        val rx = padH + leftW + gap
        rightTopLayout?.let {
            drawLayout(canvas, it, rx, ry)
            ry += it.height + 6f * scale
        }
        rightSubLayout?.let {
            drawLayout(canvas, it, rx, ry)
        }
    }

    private fun drawCleanTextOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        scale: Float,
        s: Float,
        payload: WatermarkPayload,
        config: WatermarkConfig
    ) {
        val margin = 32f * scale
        val maxW = (width - margin * 2f).toInt().coerceAtLeast(100)
        val shadowRadius = 6f * scale
        val shadowOffset = 2f * scale

        val primaryPaint = makeTextPaint(26f * s, Color.WHITE, bodyTypeface, bold = true).apply {
            setShadowLayer(shadowRadius, shadowOffset, shadowOffset, Color.argb(230, 0, 0, 0))
        }
        val monoPaint = makeTextPaint(21f * s, Color.WHITE, monoTypeface, bold = true).apply {
            setShadowLayer(shadowRadius, shadowOffset, shadowOffset, Color.argb(230, 0, 0, 0))
        }
        val accentPaint = makeTextPaint(20f * s, Color.rgb(160, 255, 215), monoTypeface, bold = true).apply {
            setShadowLayer(shadowRadius, shadowOffset, shadowOffset, Color.argb(240, 0, 0, 0))
        }

        val layouts = mutableListOf<StaticLayout>()
        if (config.showAddress) layouts += buildLayout(payload.addressText, primaryPaint, maxW)
        val meta = buildMetaLine(payload, config, includeDateTime = true)
        if (meta.isNotBlank()) layouts += buildLayout(meta, monoPaint, maxW)
        if (config.showMapsUrl) layouts += buildLayout(payload.mapsUrlText, accentPaint, maxW)
        if (config.showCustomNote && payload.customNote.isNotBlank()) {
            layouts += buildLayout("Note: ${payload.customNote}", primaryPaint, maxW)
        }

        if (layouts.isEmpty()) return

        val totalH = layouts.sumOf { it.height }.toFloat() + (layouts.size - 1) * (6f * scale)
        var y = if (config.position == WatermarkPosition.TOP) margin else height - margin - totalH
        for (layout in layouts) {
            drawLayout(canvas, layout, margin, y)
            y += layout.height + 6f * scale
        }
    }

    private fun buildMetaLine(
        payload: WatermarkPayload,
        config: WatermarkConfig,
        includeDateTime: Boolean
    ): String {
        val parts = mutableListOf<String>()
        if (includeDateTime && config.showDateTime) parts += payload.dateTimeText
        if (config.showCoordinates) parts += payload.coordinatesText
        if (config.showAccuracy) parts += payload.accuracyText
        return parts.joinToString("  •  ")
    }

    private fun makeTextPaint(
        textSizePx: Float,
        textColor: Int,
        tf: Typeface,
        bold: Boolean = false
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = textColor
        textSize = textSizePx
        typeface = if (bold) Typeface.create(tf, Typeface.BOLD) else tf
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        maxWidth: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(alignment)
            .setLineSpacing(2f, 1.05f)
            .setIncludePad(false)
            .build()

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawLocationPin(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int
    ) {
        val r = size * 0.36f
        val topY = cy - size * 0.12f
        val tipY = cy + size * 0.48f
        val path = Path().apply {
            moveTo(cx, tipY)
            cubicTo(cx - r * 1.1f, cy + size * 0.1f, cx - r, topY - r * 0.1f, cx - r, topY)
            arcTo(RectF(cx - r, topY - r, cx + r, topY + r), 180f, 180f, false)
            cubicTo(cx + r, topY - r * 0.1f, cx + r * 1.1f, cy + size * 0.1f, cx, tipY)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)

        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(230, 11, 18, 16)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, topY, r * 0.4f, innerPaint)
    }
}

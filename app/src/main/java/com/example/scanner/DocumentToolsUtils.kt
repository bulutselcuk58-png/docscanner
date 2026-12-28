package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import com.example.core.CrashGuard
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object DocumentToolsUtils {

    /**
     * Stitches front and back ID card photos cleanly onto a single centered A4 portrait sheet (200 DPI).
     * Optionally draws dashed card outlines, front/back labels, and a diagonal security watermark.
     */
    fun stitchIdCardPages(
        front: Bitmap,
        back: Bitmap,
        includeBorder: Boolean = true,
        includeLabels: Boolean = true,
        watermarkText: String = "",
        outW: Int = 1654,
        outH: Int = 2339,
        watermarkColorArgb: Int = Color.rgb(185, 28, 28),
        watermarkOpacity: Float = 0.36f,
        watermarkTiled: Boolean = true,
        watermarkIncludeDate: Boolean = true
    ): Bitmap {
        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 194, 210)
            style = Paint.Style.STROKE
            strokeWidth = (outW * 0.0024f).coerceAtLeast(2f)
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = (outW * 0.02f).coerceAtLeast(22f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = (outW * 0.015f).coerceAtLeast(18f)
            textAlign = Paint.Align.CENTER
        }

        val todayStr = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.forLanguageTag("tr-TR"))
            .format(java.util.Date())
        val baseWm = watermarkText.trim().uppercase(java.util.Locale.forLanguageTag("tr-TR"))
        val fullWmText = when {
            baseWm.isEmpty() -> ""
            watermarkIncludeDate -> "$baseWm • $todayStr"
            else -> baseWm
        }
        val clampedAlpha = (watermarkOpacity.coerceIn(0.15f, 0.7f) * 255f).toInt()
        val wmR = Color.red(watermarkColorArgb)
        val wmG = Color.green(watermarkColorArgb)
        val wmB = Color.blue(watermarkColorArgb)

        val maxCardW = outW * 0.72f
        val maxCardH = outH * 0.30f

        fun drawCard(bmp: Bitmap, centerY: Float, label: String) {
            val scale = min(maxCardW / bmp.width.toFloat(), maxCardH / bmp.height.toFloat())
            val w = bmp.width * scale
            val h = bmp.height * scale
            val left = (outW - w) / 2f
            val top = centerY - h / 2f
            val rect = RectF(left, top, left + w, top + h)
            val pad = outW * 0.013f
            if (includeBorder) {
                canvas.drawRoundRect(
                    RectF(left - pad, top - pad, left + w + pad, top + h + pad),
                    22f,
                    22f,
                    borderPaint
                )
            }
            canvas.drawBitmap(bmp, null, rect, paint)
            if (fullWmText.isNotEmpty()) {
                val bandAlpha = (clampedAlpha * 0.24f).toInt().coerceIn(14, 58)
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(bandAlpha, wmR, wmG, wmB)
                    style = Paint.Style.FILL
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((clampedAlpha * 0.72f).toInt().coerceIn(32, 160), wmR, wmG, wmB)
                    style = Paint.Style.STROKE
                    strokeWidth = (outW * 0.0014f).coerceAtLeast(1.2f)
                }
                val targetTextSize = if (watermarkTiled) {
                    (w * 0.042f).coerceIn(12f, 34f)
                } else {
                    (w * 0.056f).coerceIn(15f, 44f)
                }
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(clampedAlpha.coerceIn(40, 195), wmR, wmG, wmB)
                    textSize = targetTextSize
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                val maxTextW = w * 1.18f
                val measuredW = wmPaint.measureText(fullWmText)
                if (measuredW > maxTextW && measuredW > 1f) {
                    wmPaint.textSize = (wmPaint.textSize * (maxTextW / measuredW)).coerceAtLeast(9f)
                }

                canvas.save()
                canvas.clipRect(rect)
                canvas.rotate(-22f, rect.centerX(), rect.centerY())

                val stripH = wmPaint.textSize * 2.15f
                val offsets = if (watermarkTiled) {
                    listOf(-h * 0.36f, 0f, h * 0.36f)
                } else {
                    listOf(0f)
                }
                offsets.forEach { dy ->
                    val cy = rect.centerY() + dy
                    val bandTop = cy - stripH / 2f
                    val bandBottom = cy + stripH / 2f
                    canvas.drawRect(rect.left - w * 0.5f, bandTop, rect.right + w * 0.5f, bandBottom, bandPaint)
                    canvas.drawLine(rect.left - w * 0.5f, bandTop, rect.right + w * 0.5f, bandTop, linePaint)
                    canvas.drawLine(rect.left - w * 0.5f, bandBottom, rect.right + w * 0.5f, bandBottom, linePaint)
                    val baseline = cy - (wmPaint.ascent() + wmPaint.descent()) / 2f
                    canvas.drawText(fullWmText, rect.centerX(), baseline, wmPaint)
                }
                canvas.restore()
            }
            if (includeLabels) {
                canvas.drawText(label, outW / 2f, top + h + pad + outH * 0.024f, labelPaint)
            }
        }

        if (includeLabels) {
            canvas.drawText("A4 Kimlik Fotokopisi • Ön ve Arka Yüz", outW / 2f, outH * 0.065f, headerPaint)
        }
        drawCard(front, outH * 0.30f, "Ön Yüz")
        drawCard(back, outH * 0.69f, "Arka Yüz")
        if (fullWmText.isNotEmpty() && includeLabels) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((clampedAlpha * 0.9f).toInt().coerceIn(70, 210), wmR, wmG, wmB)
                textSize = (outW * 0.015f).coerceAtLeast(15f)
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText("GÜVENLİK NOTU: $fullWmText", outW / 2f, outH * 0.94f, footerPaint)
        }
        return result
    }

    /**
     * Splits a horizontal two-page book spread into crisp Left and Right page bitmaps.
     * Scans the central band (42%..58% width) to locate the book spine crease and trims
     * narrow binding shadow when present, falling back to an exact 50/50 split.
     */
    fun splitBookSpread(source: Bitmap): Pair<Bitmap, Bitmap> {
        val w = source.width
        val h = source.height
        if (w < 16 || h < 16) {
            val mid = (w / 2).coerceAtLeast(1)
            val left = Bitmap.createBitmap(source, 0, 0, mid, h.coerceAtLeast(1))
            val right = Bitmap.createBitmap(source, mid.coerceAtMost(w - 1), 0, (w - mid).coerceAtLeast(1), h.coerceAtLeast(1))
            return left to right
        }

        val bandStart = (w * 0.42f).toInt().coerceIn(2, w - 3)
        val bandEnd = (w * 0.58f).toInt().coerceIn(bandStart + 1, w - 2)
        val bandWidth = bandEnd - bandStart + 1
        val yStart = (h * 0.14f).toInt().coerceIn(0, h - 1)
        val yEnd = (h * 0.86f).toInt().coerceIn(yStart + 1, h)
        val yStep = ((yEnd - yStart) / 48).coerceAtLeast(1)

        val colAvg = FloatArray(bandWidth)
        val rowPixels = IntArray(bandWidth)
        var samples = 0
        var y = yStart
        while (y < yEnd) {
            source.getPixels(rowPixels, 0, bandWidth, bandStart, y, bandWidth, 1)
            for (i in 0 until bandWidth) {
                val p = rowPixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                colAvg[i] += (0.299f * r + 0.587f * g + 0.114f * b)
            }
            samples++
            y += yStep
        }

        var spineX = w / 2
        var gutterTrim = 0
        if (samples > 0) {
            for (i in 0 until bandWidth) colAvg[i] /= samples.toFloat()
            // Smooth lightly across 5-column window so a dark text line doesn't bias the crease
            var minVal = Float.MAX_VALUE
            var minIdx = bandWidth / 2
            var sumVal = 0f
            for (i in 0 until bandWidth) {
                var acc = 0f
                var cnt = 0
                for (k in -2..2) {
                    val idx = i + k
                    if (idx in 0 until bandWidth) {
                        acc += colAvg[idx]
                        cnt++
                    }
                }
                val smoothed = acc / cnt.coerceAtLeast(1)
                sumVal += smoothed
                if (smoothed < minVal) {
                    minVal = smoothed
                    minIdx = i
                }
            }
            val meanBandLuma = sumVal / bandWidth.toFloat()
            // Only shift from center & trim gutter if there's a real dark spine crease
            if (meanBandLuma - minVal >= 10f) {
                spineX = (bandStart + minIdx).coerceIn((w * 0.40f).toInt(), (w * 0.60f).toInt())
                gutterTrim = (w * 0.006f).toInt().coerceIn(2, 14)
            }
        }

        val leftW = (spineX - gutterTrim).coerceIn(1, w - 1)
        val rightStart = (spineX + gutterTrim).coerceIn(1, w - 1)
        val rightW = (w - rightStart).coerceAtLeast(1)

        val left = Bitmap.createBitmap(source, 0, 0, leftW, h)
        val right = Bitmap.createBitmap(source, rightStart, 0, rightW, h)
        return left to right
    }

    /**
     * Stamps a transparent-background signature PNG onto a document page bitmap.
     */
    fun stampSignature(
        pageBitmap: Bitmap,
        signatureBitmap: Bitmap,
        centerNormX: Float,
        centerNormY: Float,
        widthFraction: Float,
        stampText: String = "",
        dateText: String = "",
        stampColorArgb: Int = android.graphics.Color.parseColor("#1E3A8A")
    ): Bitmap {
        val out = pageBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val targetW = (out.width * widthFraction.coerceIn(0.12f, 0.75f))
        val ratio = signatureBitmap.height.toFloat() / signatureBitmap.width.toFloat().coerceAtLeast(1f)
        val sigH = targetW * ratio
        val cleanStamp = stampText.trim()
        val cleanDate = dateText.trim()
        val hasFooter = cleanStamp.isNotEmpty() || cleanDate.isNotEmpty()
        val extraH = if (hasFooter) (targetW * 0.24f).coerceIn(36f, 120f) else 0f
        val totalH = sigH + extraH

        val left = (out.width * centerNormX - targetW / 2f).coerceIn(0f, (out.width - targetW).coerceAtLeast(0f))
        val top = (out.height * centerNormY - totalH / 2f).coerceIn(0f, (out.height - totalH).coerceAtLeast(0f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(signatureBitmap, null, RectF(left, top, left + targetW, top + sigH), paint)

        if (hasFooter) {
            val bandTop = top + sigH + (extraH * 0.08f)
            val fontSize = (extraH * 0.34f).coerceIn(14f, 44f)
            val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColorArgb
                textSize = fontSize
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColorArgb
                textSize = fontSize * 0.80f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val cx = left + targetW / 2f
            val boxLabel = when {
                cleanStamp.isNotEmpty() && cleanDate.isNotEmpty() -> "$cleanStamp  •  $cleanDate"
                cleanStamp.isNotEmpty() -> cleanStamp
                else -> cleanDate
            }
            val activePaint = if (cleanStamp.isNotEmpty()) stampPaint else datePaint
            val textW = activePaint.measureText(boxLabel)
            val maxBoxW = targetW * 1.15f
            val padX = fontSize * 0.55f
            val padY = fontSize * 0.34f
            if (textW + padX * 2f > maxBoxW && cleanStamp.isNotEmpty() && cleanDate.isNotEmpty()) {
                // Two-line compact rubber stamp
                val lineW = maxOf(stampPaint.measureText(cleanStamp), datePaint.measureText(cleanDate))
                val boxHalfW = (lineW / 2f + padX).coerceAtMost(out.width / 2f - 4f)
                val boxRect = RectF(
                    (cx - boxHalfW).coerceAtLeast(4f),
                    bandTop,
                    (cx + boxHalfW).coerceAtMost(out.width - 4f),
                    bandTop + fontSize * 2.15f + padY
                )
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stampColorArgb
                    style = Paint.Style.STROKE
                    strokeWidth = (fontSize * 0.10f).coerceIn(2f, 5f)
                }
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(
                        24,
                        android.graphics.Color.red(stampColorArgb),
                        android.graphics.Color.green(stampColorArgb),
                        android.graphics.Color.blue(stampColorArgb)
                    )
                }
                canvas.drawRoundRect(boxRect, 8f, 8f, bgPaint)
                canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)
                canvas.drawText(cleanStamp, boxRect.centerX(), boxRect.top + fontSize * 1.05f, stampPaint)
                canvas.drawText(cleanDate, boxRect.centerX(), boxRect.top + fontSize * 2.0f, datePaint)
            } else {
                val boxHalfW = (textW / 2f + padX).coerceAtMost(out.width / 2f - 4f)
                val boxRect = RectF(
                    (cx - boxHalfW).coerceAtLeast(4f),
                    bandTop,
                    (cx + boxHalfW).coerceAtMost(out.width - 4f),
                    bandTop + fontSize + padY * 2f
                )
                if (cleanStamp.isNotEmpty()) {
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = stampColorArgb
                        style = Paint.Style.STROKE
                        strokeWidth = (fontSize * 0.10f).coerceIn(2f, 5f)
                    }
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.argb(
                            22,
                            android.graphics.Color.red(stampColorArgb),
                            android.graphics.Color.green(stampColorArgb),
                            android.graphics.Color.blue(stampColorArgb)
                        )
                    }
                    canvas.drawRoundRect(boxRect, 8f, 8f, bgPaint)
                    canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)
                }
                canvas.drawText(boxLabel, boxRect.centerX(), boxRect.centerY() + fontSize * 0.34f, activePaint)
            }
        }
        return out
    }

    /**
     * Trims empty transparent margins around a drawn signature bitmap so drag/resize boxes hug the ink tightly.
     */
    fun trimTransparentMargins(source: Bitmap, paddingPx: Int = 14): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > 12) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) return source

        val left = (minX - paddingPx).coerceAtLeast(0)
        val top = (minY - paddingPx).coerceAtLeast(0)
        val right = (maxX + paddingPx).coerceAtMost(w - 1)
        val bottom = (maxY + paddingPx).coerceAtMost(h - 1)
        val cropW = (right - left + 1).coerceAtLeast(1)
        val cropH = (bottom - top + 1).coerceAtLeast(1)
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    /**
     * Saves a transparent PNG signature bitmap (auto-trimmed) into permanent filesDir/signatures/.
     */
    fun saveSignaturePng(context: Context, bitmap: Bitmap): File {
        var trimmed: Bitmap? = null
        var file: File? = null
        try {
            val outBmp = trimTransparentMargins(bitmap)
            trimmed = outBmp
            val dir = File(context.filesDir, "signatures").apply { mkdirs() }
            val target = File(dir, "sig_${System.currentTimeMillis()}.png")
            file = target
            FileOutputStream(target).use { out ->
                outBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            return target
        } catch (e: Throwable) {
            runCatching { file?.delete() }
            CrashGuard.recordException(context, "İmza PNG Kaydetme", e)
            throw e
        } finally {
            if (trimmed != null && trimmed !== bitmap) {
                runCatching { trimmed.recycle() }
            }
        }
    }

    /**
     * Renders normalized freehand ink strokes, highlighter strokes, solid black redaction boxes,
     * and text/date stamps onto a high-resolution copy of the page bitmap.
     */
    fun renderAnnotations(
        pageBitmap: Bitmap,
        strokes: List<NormalizedStroke>,
        redactions: List<NormalizedRectBox>,
        textNotes: List<NormalizedTextStamp>
    ): Bitmap {
        val out = pageBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val scaleRef = min(w, h).coerceAtLeast(1f)

        // 1) Draw highlighter strokes under ink so text remains readable
        strokes.filter { it.isHighlighter }.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val path = android.graphics.Path().apply {
                moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
                }
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.argbColor
                alpha = 95
                style = Paint.Style.STROKE
                strokeWidth = (stroke.widthFraction * scaleRef).coerceAtLeast(6f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, paint)
        }

        // 2) Draw regular pen strokes
        strokes.filter { !it.isHighlighter }.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val path = android.graphics.Path().apply {
                moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
                }
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.argbColor
                style = Paint.Style.STROKE
                strokeWidth = (stroke.widthFraction * scaleRef).coerceAtLeast(2.5f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, paint)
        }

        // 3) Draw solid redaction rectangles
        redactions.forEach { box ->
            val rect = RectF(
                box.left * w,
                box.top * h,
                box.right * w,
                box.bottom * h
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = box.argbColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(rect, 4f, 4f, paint)
        }

        // 4) Draw text & date stamps
        textNotes.forEach { note ->
            val fontSize = (note.fontSizeFraction * scaleRef).coerceIn(18f, 120f)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = note.argbColor
                textSize = fontSize
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val cx = note.centerX * w
            val cy = note.centerY * h
            val textW = textPaint.measureText(note.text)
            val fm = textPaint.fontMetrics
            val padX = fontSize * 0.45f
            val padY = fontSize * 0.25f

            if (note.hasPillBackground) {
                val bgRect = RectF(
                    cx - textW / 2f - padX,
                    cy + fm.ascent - padY,
                    cx + textW / 2f + padX,
                    cy + fm.descent + padY
                )
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(228, 255, 255, 255)
                    style = Paint.Style.FILL
                }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = note.argbColor
                    style = Paint.Style.STROKE
                    strokeWidth = (fontSize * 0.08f).coerceAtLeast(2f)
                }
                canvas.drawRoundRect(bgRect, 12f, 12f, bgPaint)
                canvas.drawRoundRect(bgRect, 12f, 12f, borderPaint)
            }
            canvas.drawText(note.text, cx, cy, textPaint)
        }

        return out
    }

    /**
     * Stitches multiple document pages vertically into a single high-resolution long JPEG image.
     * Dynamically scales width to stay within safe memory limits on very long documents.
     */
    fun stitchLongImage(
        context: Context,
        title: String,
        imagePaths: List<String>,
        watermarkText: String = "",
        spacingPx: Int = 18
    ): File? {
        if (imagePaths.isEmpty()) return null
        val targetWidth = when {
            imagePaths.size <= 4 -> 1080
            imagePaths.size <= 8 -> 900
            else -> 760
        }
        val maxTotalHeight = 14_000

        // First pass: measure scaled heights without holding all bitmaps in memory
        val scaledHeights = mutableListOf<Int>()
        imagePaths.forEach { path ->
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(path, bounds)
            val srcW = bounds.outWidth.coerceAtLeast(1)
            val srcH = bounds.outHeight.coerceAtLeast(1)
            val h = ((srcH.toFloat() / srcW.toFloat()) * targetWidth).toInt().coerceAtLeast(120)
            scaledHeights.add(h)
        }
        val totalSpacing = spacingPx * (imagePaths.size + 1)
        val rawTotalH = scaledHeights.sum() + totalSpacing
        val maxTotalPixels = 12_000_000f
        val heightScale = if (rawTotalH > maxTotalHeight) {
            maxTotalHeight.toFloat() / rawTotalH.toFloat()
        } else 1f
        val projectedPixels = targetWidth.toFloat() * rawTotalH.toFloat()
        val pixelScale = if (projectedPixels > maxTotalPixels) {
            kotlin.math.sqrt(maxTotalPixels / projectedPixels)
        } else 1f
        val globalScale = minOf(heightScale, pixelScale)

        val outW = (targetWidth * globalScale).toInt().coerceAtLeast(320)
        val finalHeights = scaledHeights.map { (it * globalScale).toInt().coerceAtLeast(60) }
        val finalSpacing = (spacingPx * globalScale).toInt().coerceAtLeast(4)
        val outH = (finalHeights.sum() + finalSpacing * (imagePaths.size + 1)).coerceAtLeast(120)

        var result: Bitmap? = null
        var outFile: File? = null
        try {
            val canvasBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
            result = canvasBmp
            val canvas = Canvas(canvasBmp)
            canvas.drawColor(Color.rgb(241, 245, 249))

            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(42, 15, 118, 110)
                textSize = (outW * 0.08f).coerceIn(22f, 64f)
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }

            val sidePad = (finalSpacing * 0.5f).coerceAtLeast(4f)
            var cursorY = finalSpacing.toFloat()

            imagePaths.forEachIndexed { idx, path ->
                val bmp = DocumentImageProcessor.loadBitmapFromFile(path, maxDimPx = (outW * 1.4f).toInt().coerceAtLeast(800))
                val h = finalHeights[idx].toFloat()
                val rect = RectF(sidePad, cursorY, outW - sidePad, cursorY + h)
                canvas.drawRect(rect, Paint().apply { color = Color.WHITE })
                if (bmp != null) {
                    try {
                        canvas.drawBitmap(bmp, null, rect, bmpPaint)
                    } finally {
                        bmp.recycle()
                    }
                }
                canvas.drawRect(rect, borderPaint)

                if (watermarkText.isNotBlank()) {
                    canvas.save()
                    canvas.clipRect(rect)
                    canvas.rotate(-28f, rect.centerX(), rect.centerY())
                    canvas.drawText(watermarkText.uppercase(), rect.centerX(), rect.centerY(), wmPaint)
                    canvas.restore()
                }

                cursorY += h + finalSpacing
            }

            val dir = DocumentImageProcessor.getExportDir(context)
            val safeName = title
                .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .ifBlank { "docscanner_Uzun" }
                .take(36)
            val target = File(dir, "${safeName}_uzun_${System.currentTimeMillis()}.jpg")
            outFile = target
            FileOutputStream(target).use { out ->
                canvasBmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            return target
        } catch (e: Throwable) {
            runCatching { outFile?.delete() }
            CrashGuard.recordException(context, "Uzun Görsel Birleştirme", e)
            throw e
        } finally {
            runCatching { result?.recycle() }
        }
    }

    /**
     * Saves plain extracted/translated text as a shareable UTF-8 .txt file.
     */
    fun saveTextFile(context: Context, title: String, content: String): File {
        var file: File? = null
        try {
            val dir = DocumentImageProcessor.getExportDir(context)
            val safeName = title
                .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .ifBlank { "docscanner_Metin" }
                .take(40)
            val target = File(dir, "${safeName}_${System.currentTimeMillis()}.txt")
            file = target
            target.writeText(content, Charsets.UTF_8)
            return target
        } catch (e: Throwable) {
            runCatching { file?.delete() }
            CrashGuard.recordException(context, "Metin Dosyası Kaydetme", e)
            throw e
        }
    }

    /**
     * Saves CSV report content with UTF-8 BOM so Turkish characters open properly in Excel/Sheets.
     */
    fun saveCsvFile(context: Context, title: String, csvContent: String): File {
        var file: File? = null
        try {
            val dir = DocumentImageProcessor.getExportDir(context)
            val safeName = title
                .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .ifBlank { "docscanner_Rapor" }
                .take(40)
            val target = File(dir, "${safeName}_${System.currentTimeMillis()}.csv")
            file = target
            val contentWithBom = if (csvContent.startsWith("\uFEFF")) csvContent else "\uFEFF$csvContent"
            target.writeText(contentWithBom, Charsets.UTF_8)
            return target
        } catch (e: Throwable) {
            runCatching { file?.delete() }
            CrashGuard.recordException(context, "CSV Dosyası Kaydetme", e)
            throw e
        }
    }

    /**
     * Exports a contact card as a UTF-8 vCard 3.0 (.vcf) file for easy sharing or importing.
     */
    fun saveVCardFile(context: Context, card: AiBusinessCardData): File {
        var file: File? = null
        try {
            fun esc(value: String): String = value
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")

            val lines = buildList {
                add("BEGIN:VCARD")
                add("VERSION:3.0")
                val displayName = card.fullName.ifBlank { card.company.ifBlank { "Kisi" } }
                add("FN:${esc(displayName)}")
                add("N:${esc(displayName)};;;;")
                if (card.company.isNotBlank()) add("ORG:${esc(card.company)}")
                if (card.jobTitle.isNotBlank()) add("TITLE:${esc(card.jobTitle)}")
                if (card.phone.isNotBlank()) add("TEL;TYPE=CELL,VOICE:${esc(card.phone)}")
                if (card.secondaryPhone.isNotBlank()) add("TEL;TYPE=WORK,VOICE:${esc(card.secondaryPhone)}")
                if (card.email.isNotBlank()) add("EMAIL;TYPE=INTERNET:${esc(card.email)}")
                if (card.website.isNotBlank()) add("URL:${esc(card.website)}")
                if (card.address.isNotBlank()) add("ADR;TYPE=WORK:;;${esc(card.address)};;;;")
                add("END:VCARD")
            }

            val dir = DocumentImageProcessor.getExportDir(context)
            val safeName = (card.fullName.ifBlank { card.company }.ifBlank { "Kartvizit" })
                .replace(Regex("[^a-zA-Z0-9çÇğĞıİöÖşŞüÜ _-]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .ifBlank { "Kartvizit" }
                .take(36)
            val target = File(dir, "${safeName}_${System.currentTimeMillis()}.vcf")
            file = target
            target.writeText(lines.joinToString("\r\n") + "\r\n", Charsets.UTF_8)
            return target
        } catch (e: Throwable) {
            runCatching { file?.delete() }
            CrashGuard.recordException(context, "vCard Dosyası Kaydetme", e)
            throw e
        }
    }

    /**
     * Stamps an authentic double-bordered official rubber stamp (e.g. ONAYLANDI, ÖDENDİ, GİZLİ)
     * with an optional date line onto a page bitmap at normalized coordinates with scale & tilt.
     */
    fun stampOfficialBadge(
        pageBitmap: Bitmap,
        stampText: String,
        dateText: String?,
        colorArgb: Int,
        centerNormX: Float = 0.72f,
        centerNormY: Float = 0.80f,
        scaleFraction: Float = 0.34f,
        rotationDegrees: Float = -14f
    ): Bitmap {
        val out = pageBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat().coerceAtLeast(1f)
        val h = out.height.toFloat().coerceAtLeast(1f)

        val mainLabel = stampText.trim().ifBlank { "ONAYLANDI" }.uppercase(java.util.Locale.forLanguageTag("tr-TR"))
        val cleanDate = dateText?.trim()?.takeIf { it.isNotEmpty() }

        val targetWidth = (w * scaleFraction.coerceIn(0.18f, 0.70f)).coerceAtLeast(150f)
        val mainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            letterSpacing = 0.08f
            textSize = (targetWidth * 0.22f).coerceIn(22f, 110f)
        }
        // Shrink text dynamically if label is long so it stays inside the stamp box
        val maxTextW = targetWidth * 0.82f
        val measuredMainW = mainTextPaint.measureText(mainLabel)
        if (measuredMainW > maxTextW && measuredMainW > 0f) {
            mainTextPaint.textSize = (mainTextPaint.textSize * (maxTextW / measuredMainW)).coerceAtLeast(18f)
        }

        val dateTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            letterSpacing = 0.05f
            textSize = (mainTextPaint.textSize * 0.56f).coerceAtLeast(14f)
        }

        val mainFm = mainTextPaint.fontMetrics
        val mainHeight = mainFm.descent - mainFm.ascent
        val dateFm = dateTextPaint.fontMetrics
        val dateHeight = if (cleanDate != null) (dateFm.descent - dateFm.ascent) else 0f

        val actualTextW = maxOf(
            mainTextPaint.measureText(mainLabel),
            cleanDate?.let { dateTextPaint.measureText(it) } ?: 0f
        )
        val boxW = maxOf(targetWidth, actualTextW + mainTextPaint.textSize * 1.1f)
        val padV = mainTextPaint.textSize * 0.52f
        val gap = if (cleanDate != null) mainTextPaint.textSize * 0.22f else 0f
        val boxH = padV * 2f + mainHeight + gap + dateHeight

        val cx = (centerNormX.coerceIn(0.10f, 0.90f)) * w
        val cy = (centerNormY.coerceIn(0.08f, 0.92f)) * h

        val outerRect = RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f)
        val inset = (boxH * 0.085f).coerceIn(4f, 12f)
        val innerRect = RectF(
            outerRect.left + inset,
            outerRect.top + inset,
            outerRect.right - inset,
            outerRect.bottom - inset
        )

        val bgFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, Color.red(colorArgb), Color.green(colorArgb), Color.blue(colorArgb))
            style = Paint.Style.FILL
        }
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(232, Color.red(colorArgb), Color.green(colorArgb), Color.blue(colorArgb))
            style = Paint.Style.STROKE
            strokeWidth = (boxH * 0.055f).coerceIn(3f, 10f)
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, Color.red(colorArgb), Color.green(colorArgb), Color.blue(colorArgb))
            style = Paint.Style.STROKE
            strokeWidth = (outerBorderPaint.strokeWidth * 0.55f).coerceAtLeast(1.8f)
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotationDegrees.coerceIn(-35f, 35f))

        val cornerR = (boxH * 0.16f).coerceIn(10f, 24f)
        canvas.drawRoundRect(outerRect, cornerR, cornerR, bgFillPaint)
        canvas.drawRoundRect(outerRect, cornerR, cornerR, outerBorderPaint)
        canvas.drawRoundRect(innerRect, (cornerR - inset).coerceAtLeast(6f), (cornerR - inset).coerceAtLeast(6f), innerBorderPaint)

        if (cleanDate == null) {
            val baseline = -(mainFm.ascent + mainFm.descent) / 2f
            canvas.drawText(mainLabel, 0f, baseline, mainTextPaint)
        } else {
            val topY = -boxH / 2f + padV
            val mainBaseline = topY - mainFm.ascent
            canvas.drawText(mainLabel, 0f, mainBaseline, mainTextPaint)

            val divY = topY + mainHeight + gap * 0.45f
            canvas.drawLine(
                innerRect.left + inset * 1.4f,
                divY,
                innerRect.right - inset * 1.4f,
                divY,
                innerBorderPaint
            )

            val dateBaseline = topY + mainHeight + gap - dateFm.ascent
            canvas.drawText(cleanDate, 0f, dateBaseline, dateTextPaint)
        }

        canvas.restore()
        return out
    }
}

data class NormalizedStroke(
    val points: List<NormPoint>,
    val argbColor: Int,
    val widthFraction: Float,
    val isHighlighter: Boolean
)

data class NormalizedRectBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val argbColor: Int = Color.BLACK
)

data class NormalizedTextStamp(
    val id: String,
    val text: String,
    val centerX: Float,
    val centerY: Float,
    val argbColor: Int,
    val fontSizeFraction: Float = 0.036f,
    val hasPillBackground: Boolean = true
)

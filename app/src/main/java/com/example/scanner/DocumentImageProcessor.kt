package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.example.core.CrashGuard
import com.example.ui.components.DocumentImageMetrics
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object DocumentImageProcessor {

    private const val SCANS_DIR_NAME = "scans"
    private const val TEMP_DIR_NAME = "temp_scans"
    private const val EXPORT_DIR_NAME = "exports"

    fun getScansDir(context: Context): File =
        File(context.filesDir, SCANS_DIR_NAME).apply { mkdirs() }

    fun getTempDir(context: Context): File =
        File(context.cacheDir, TEMP_DIR_NAME).apply { mkdirs() }

    fun getExportDir(context: Context): File =
        File(context.cacheDir, EXPORT_DIR_NAME).apply { mkdirs() }

    fun loadBitmapFromUri(context: Context, uri: Uri, maxDimPx: Int = 3000): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimPx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotation = readExifRotation(context, uri)
            if (rotation != 0) rotateBitmap(raw, rotation) else raw
        } catch (e: Exception) {
            CrashGuard.recordException(context, "Görsel URI Yükleme", e)
            null
        }
    }

    fun loadBitmapFromFile(path: String, maxDimPx: Int = 3000): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOpts)
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimPx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return null
            val rotation = readExifRotationFromFile(path)
            if (rotation != 0) rotateBitmap(raw, rotation) else raw
        } catch (e: Exception) {
            Log.w("DocumentImageProcessor", "Failed to load bitmap from file: $path", e)
            null
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                exifOrientationToDegrees(
                    exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                )
            } ?: 0
        } catch (e: Exception) {
            CrashGuard.recordException(context, "EXIF Yön Okuma (URI)", e)
            0
        }
    }

    private fun readExifRotationFromFile(path: String): Int {
        return try {
            val exif = ExifInterface(path)
            exifOrientationToDegrees(
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            )
        } catch (e: Exception) {
            Log.w("DocumentImageProcessor", "Failed to read EXIF rotation from file: $path", e)
            0
        }
    }

    private fun exifOrientationToDegrees(orientation: Int): Int = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / sample > maxDim * 1.15f) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return source
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (rotated !== source) source.recycle()
        return rotated
    }

    fun downscaleIfNeeded(source: Bitmap, maxDimPx: Int): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= maxDimPx) return source
        val scale = maxDimPx.toFloat() / maxSide.toFloat()
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    /**
     * Computes perspective-rectified output dimensions compensating for camera-tilt
     * foreshortening so text lines, tables, and circular graphics keep natural proportions.
     */
    fun computeRectifiedOutputDimensions(
        topWidth: Float,
        bottomWidth: Float,
        leftHeight: Float,
        rightHeight: Float,
        maxOutputDimPx: Int = 3000
    ): Pair<Int, Int> {
        val safeTop = topWidth.takeIf { it.isFinite() && it > 1f } ?: 160f
        val safeBottom = bottomWidth.takeIf { it.isFinite() && it > 1f } ?: 160f
        val safeLeft = leftHeight.takeIf { it.isFinite() && it > 1f } ?: 160f
        val safeRight = rightHeight.takeIf { it.isFinite() && it > 1f } ?: 160f

        val maxW = max(safeTop, safeBottom)
        val minW = min(safeTop, safeBottom).coerceAtLeast(1f)
        val maxH = max(safeLeft, safeRight)
        val minH = min(safeLeft, safeRight).coerceAtLeast(1f)

        val widthTaper = maxW / minW
        val heightTaper = maxH / minH

        // Undo perspective compression along the tilted axis when a trapezoid is detected
        val heightBoost = if (widthTaper > 1.06f) {
            (1f + (widthTaper - 1f) * 0.62f).coerceIn(1f, 1.48f)
        } else {
            1f
        }
        val widthBoost = if (heightTaper > 1.06f) {
            (1f + (heightTaper - 1f) * 0.62f).coerceIn(1f, 1.48f)
        } else {
            1f
        }

        var outW = (maxW * widthBoost).roundToInt().coerceAtLeast(160)
        var outH = (maxH * heightBoost).roundToInt().coerceAtLeast(160)

        val safeMaxDim = maxOutputDimPx.coerceAtLeast(160)
        val largest = max(outW, outH)
        if (largest > safeMaxDim) {
            val scale = safeMaxDim.toFloat() / largest.toFloat()
            outW = (outW * scale).roundToInt().coerceAtLeast(160)
            outH = (outH * scale).roundToInt().coerceAtLeast(160)
        }
        return outW to outH
    }

    /**
     * Pure-Kotlin peak selector for dual-axis skew estimation.
     * Returns 0° when skew is negligible or projection sharpness does not convincingly beat 0°.
     */
    fun estimateRotationCorrectionAngle(
        scoredAngles: List<Pair<Float, Double>>,
        zeroScore: Double,
        minAngleDeg: Float = 0.35f,
        minImprovementRatio: Double = 1.032
    ): Float {
        if (scoredAngles.isEmpty() || !zeroScore.isFinite() || zeroScore <= 0.0) return 0f
        var bestAngle = 0f
        var bestScore = zeroScore
        for ((angle, score) in scoredAngles) {
            if (!angle.isFinite() || !score.isFinite()) continue
            if (score > bestScore) {
                bestScore = score
                bestAngle = angle
            }
        }
        val improvement = bestScore / zeroScore
        return if (abs(bestAngle) >= minAngleDeg && improvement >= minImprovementRatio) {
            bestAngle
        } else {
            0f
        }
    }

    /**
     * Pure-Kotlin median shear estimator from vertical stroke slopes (dx / dy).
     * Filters outliers (italic text, diagonal chart arrows) using MAD consistency so only
     * genuine off-axis camera tilt produces a horizontal shear correction.
     */
    fun estimateHorizontalShearCorrection(
        verticalLineSlopes: List<Float>,
        maxAbsShear: Float = 0.22f,
        minSamples: Int = 4
    ): Float {
        val valid = verticalLineSlopes
            .filter { it.isFinite() && abs(it) <= maxAbsShear }
            .sorted()
        if (valid.size < minSamples) return 0f
        val median = valid[valid.size / 2]
        if (abs(median) < 0.018f) return 0f
        val deviations = valid.map { abs(it - median) }.sorted()
        val mad = deviations[deviations.size / 2]
        if (mad > 0.055f) return 0f
        val consistentCount = valid.count { abs(it - median) <= 0.065f }
        if (consistentCount < (valid.size * 0.55f).roundToInt()) return 0f
        return median.coerceIn(-maxAbsShear, maxAbsShear)
    }

    /**
     * Computes a uniform scale factor (0.72f..1.0f) so rotating by [rotationDeg] and
     * skewing horizontally by [shearX] keeps all four document corners inside the canvas.
     */
    fun computeManualStraightenFitScale(
        width: Float,
        height: Float,
        rotationDeg: Float,
        shearX: Float
    ): Float {
        if (!width.isFinite() || !height.isFinite() || width <= 1f || height <= 1f) return 1f
        val safeDeg = if (rotationDeg.isFinite()) rotationDeg.coerceIn(-25f, 25f) else 0f
        val safeShear = if (shearX.isFinite()) shearX.coerceIn(-0.30f, 0.30f) else 0f
        if (abs(safeDeg) < 0.05f && abs(safeShear) < 0.002f) return 1f

        val rad = Math.toRadians(safeDeg.toDouble())
        val cosA = kotlin.math.cos(rad).toFloat()
        val sinA = kotlin.math.sin(rad).toFloat()
        val halfW = width * 0.5f
        val halfH = height * 0.5f

        val corners = arrayOf(
            -halfW to -halfH,
            halfW to -halfH,
            halfW to halfH,
            -halfW to halfH
        )
        var maxAbsX = halfW
        var maxAbsY = halfH
        for ((x, y) in corners) {
            val rx = x * cosA - y * sinA
            val ry = x * sinA + y * cosA
            val sx = rx - safeShear * ry
            if (abs(sx) > maxAbsX) maxAbsX = abs(sx)
            if (abs(ry) > maxAbsY) maxAbsY = abs(ry)
        }
        val fitX = halfW / maxAbsX.coerceAtLeast(halfW)
        val fitY = halfH / maxAbsY.coerceAtLeast(halfH)
        return min(fitX, fitY).coerceIn(0.72f, 1f)
    }

    /**
     * Applies user-specified fine rotation ([rotationDeg], degrees) and horizontal shear
     * ([shearX], dx/dy ratio) around the center of [source] with white paper fill.
     * Returns [source] directly when both adjustments are negligible.
     */
    fun applyManualTiltAndShear(
        source: Bitmap,
        rotationDeg: Float,
        shearX: Float
    ): Bitmap {
        val safeDeg = if (rotationDeg.isFinite()) rotationDeg.coerceIn(-20f, 20f) else 0f
        val safeShear = if (shearX.isFinite()) shearX.coerceIn(-0.25f, 0.25f) else 0f
        if (abs(safeDeg) < 0.05f && abs(safeShear) < 0.002f) return source

        val w = source.width
        val h = source.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val fitScale = computeManualStraightenFitScale(w.toFloat(), h.toFloat(), safeDeg, safeShear)

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val matrix = Matrix().apply {
            postTranslate(-cx, -cy)
            if (abs(safeDeg) >= 0.05f) postRotate(safeDeg)
            if (abs(safeShear) >= 0.002f) postSkew(-safeShear, 0f)
            if (fitScale < 0.999f) postScale(fitScale, fitScale)
            postTranslate(cx, cy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return out
    }

    /**
     * Performs a real 4-point projective perspective warp (3x3 DLT homography solved via
     * Gaussian elimination with partial pivoting) and vanishing-point aspect-ratio recovery,
     * falling back to pure-Kotlin bilinear inverse mapping or safe bounding-box crop on
     * degenerate quadrilaterals.
     */
    fun warpPerspective(
        source: Bitmap,
        quad: DocumentQuad,
        maxOutputDimPx: Int = 3000
    ): Bitmap {
        val q = quad.coerceInBounds()
        return runCatching {
            PerspectiveCorrectionEngine.flattenAndCropBitmap(
                source = source,
                quad = q,
                maxOutputDimPx = maxOutputDimPx
            )
        }.getOrElse {
            val w = source.width.toFloat()
            val h = source.height.toFloat()
            val tlx = q.topLeft.x * w; val tly = q.topLeft.y * h
            val trx = q.topRight.x * w; val tryY = q.topRight.y * h
            val brx = q.bottomRight.x * w; val bry = q.bottomRight.y * h
            val blx = q.bottomLeft.x * w; val bly = q.bottomLeft.y * h
            val minX = min(min(tlx, trx), min(blx, brx)).roundToInt().coerceIn(0, source.width - 1)
            val minY = min(min(tly, tryY), min(bly, bry)).roundToInt().coerceIn(0, source.height - 1)
            val maxX = max(max(tlx, trx), max(blx, brx)).roundToInt().coerceIn(minX + 1, source.width)
            val maxY = max(max(tly, tryY), max(bly, bry)).roundToInt().coerceIn(minY + 1, source.height)
            Bitmap.createBitmap(source, minX, minY, maxX - minX, maxY - minY)
        }
    }

    /**
     * Applies realistic document enhancement filters (Magic Color, B&W Magic Color, Auto,
     * Vivid, Grayscale Thresholding, Grayscale, adaptive Bradley-Roth B&W, Low-Light Sauvola,
     * Night Color, Brighten) plus shadow-removal strength, threshold bias, and fine tone tuning.
     */
    fun applyFilter(
        source: Bitmap,
        filter: ScanFilter,
        brightness: Float = 0f, // -0.5f..0.5f
        contrast: Float = 1f,   // 0.5f..1.8f
        cleanShadows: Boolean = false,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val clampedShadowStrength = shadowStrength.coerceIn(0f, 1f)
        val clampedBias = thresholdBias.coerceIn(-0.25f, 0.25f)
        val applyPreShadow = cleanShadows && clampedShadowStrength > 0.02f && filter != ScanFilter.ORIGINAL
        val normalizedSource = if (applyPreShadow) {
            removeShadowsAndCreases(source, strength = clampedShadowStrength)
        } else {
            source
        }

        val base = try {
            when (filter) {
                ScanFilter.ORIGINAL -> copyBitmap(normalizedSource)
                ScanFilter.MAGIC_COLOR -> applyMagicColorPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength
                )
                ScanFilter.BW_MAGIC_COLOR -> applyBwMagicColor(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.AUTO -> applyAutoMagicColor(normalizedSource, strength = 0.85f)
                ScanFilter.VIVID -> applyAutoMagicColor(normalizedSource, strength = 1.25f)
                ScanFilter.GRAY_THRESHOLD -> applyGrayscaleThresholding(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.BW -> applyAdaptiveThresholdBw(
                    normalizedSource,
                    highContrast = false,
                    thresholdBias = clampedBias
                )
                ScanFilter.BW_HIGH_CONTRAST -> applyAdaptiveThresholdBw(
                    normalizedSource,
                    highContrast = true,
                    thresholdBias = clampedBias
                )
                ScanFilter.BW_OTSU -> applyOtsuBwPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.WOLF_BW -> applyWolfBwPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.LOW_LIGHT_ADAPTIVE -> applyLowLightSauvolaThreshold(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    thresholdBias = clampedBias
                )
                ScanFilter.NIGHT_ENHANCE -> applyNightEnhanceColor(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f
                )
                ScanFilter.WHITEBOARD -> applyWhiteboardPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength
                )
                ScanFilter.OCR_ULTRA -> applyOcrUltraPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.ECO_PRINT -> applyEcoPrintPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.INK_POP -> applyInkPopPreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.SEPIA_ARCHIVE -> applySepiaArchivePreset(
                    normalizedSource,
                    alreadyShadowCleaned = applyPreShadow && clampedShadowStrength >= 0.65f,
                    shadowStrength = clampedShadowStrength,
                    thresholdBias = clampedBias
                )
                ScanFilter.GRAY -> applyGrayscaleDocument(normalizedSource, thresholdBias = clampedBias)
                ScanFilter.BRIGHTEN -> applyColorMatrix(
                    normalizedSource,
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, 22f,
                            0f, 1.08f, 0f, 0f, 22f,
                            0f, 0f, 1.08f, 0f, 22f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        } finally {
            if (normalizedSource !== source) normalizedSource.recycle()
        }

        if (brightness == 0f && contrast == 1f) return base
        val adjusted = applyBrightnessContrast(base, brightness, contrast)
        if (adjusted !== base) base.recycle()
        return adjusted
    }

    /**
     * CamScanner-style dual-axis rectification for text lines, tables, charts, and graphics:
     * 1. Estimates rotation skew (-18°..+18°) combining horizontal text-line projection variance
     *    and vertical structural edge projection variance.
     * 2. Estimates residual horizontal shear (dx/dy) from strong vertical strokes (table borders,
     *    chart bars, form boxes) to straighten slanted shapes without warping horizontal text.
     * 3. Fits the rectified page cleanly onto a white canvas without clipping corners.
     */
    fun autoDeskewBitmap(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 64 || h < 64) return copyBitmap(source)

        val scale = min(1f, 320f / max(w, h).toFloat())
        val dw = (w * scale).roundToInt().coerceIn(48, w)
        val dh = (h * scale).roundToInt().coerceIn(48, h)
        val small = if (dw == w && dh == h) source else Bitmap.createScaledBitmap(source, dw, dh, true)
        val smallPixels = IntArray(dw * dh)
        small.getPixels(smallPixels, 0, dw, 0, 0, dw, dh)
        if (small !== source) small.recycle()

        var lumaSum = 0L
        val hist = IntArray(256)
        val luma = IntArray(dw * dh) { i ->
            val p = smallPixels[i]
            val g = ((Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8).coerceIn(0, 255)
            lumaSum += g
            hist[g]++
            g
        }
        val meanLuma = (lumaSum / luma.size.coerceAtLeast(1)).toInt()
        // Estimate lower-quartile ink level so faint graphs & pencil lines still contribute cleanly
        var acc = 0
        val q15Target = (luma.size * 0.15f).toInt()
        var p15 = meanLuma - 30
        for (bin in 0..255) {
            acc += hist[bin]
            if (acc >= q15Target) {
                p15 = bin
                break
            }
        }
        val inkThresh = ((meanLuma + p15) / 2).coerceIn(40, (meanLuma - 14).coerceAtLeast(45)).coerceAtMost(205)

        // Collect downsampled dark ink & strong structural edge coordinates inside central 86%
        val xMargin = dw / 14
        val yMargin = dh / 14
        val maxPts = ((dw * dh) / 4) + 16
        val xs = FloatArray(maxPts)
        val ys = FloatArray(maxPts)
        val edgeFlags = ByteArray(maxPts) // 1 = strong horizontal/vertical stroke pixel
        var ptCount = 0
        val cx = dw / 2f
        val cy = dh / 2f
        for (y in max(1, yMargin) until min(dh - 1, dh - yMargin) step 2) {
            val rowOff = y * dw
            for (x in max(1, xMargin) until min(dw - 1, dw - xMargin) step 2) {
                val idx = rowOff + x
                val gx = abs(luma[idx + 1] - luma[idx - 1])
                val gy = abs(luma[idx + dw] - luma[idx - dw])
                val isInk = luma[idx] < inkThresh
                val isStrongEdge = (gx + gy) >= 56
                if ((isInk || isStrongEdge) && ptCount < maxPts) {
                    xs[ptCount] = x - cx
                    ys[ptCount] = y - cy
                    edgeFlags[ptCount] = if (gx > 32 && gx > gy * 1.4f) 1 else 0
                    ptCount++
                }
            }
        }
        if (ptCount < 35) return copyBitmap(source)

        fun scoreAngle(deg: Float): Double {
            val rad = Math.toRadians(deg.toDouble())
            val s = sin(rad).toFloat()
            val c = cos(rad).toFloat()
            val rowBins = IntArray(dh)
            val colBins = IntArray(dw)
            for (i in 0 until ptCount) {
                val rx = (xs[i] * c - ys[i] * s + cx).roundToInt()
                val ry = (xs[i] * s + ys[i] * c + cy).roundToInt()
                if (ry in 0 until dh) rowBins[ry]++
                if (edgeFlags[i].toInt() == 1 && rx in 0 until dw) colBins[rx]++
            }
            var rowSq = 0.0
            for (b in rowBins) rowSq += b.toDouble() * b.toDouble()
            var colSq = 0.0
            for (b in colBins) colSq += b.toDouble() * b.toDouble()
            // Weighted blend aligns both text baselines (rows) and chart/table walls (columns)
            return rowSq + colSq * 0.42
        }

        val zeroScore = scoreAngle(0f)
        val coarseScores = ArrayList<Pair<Float, Double>>(37)
        var angle = -18.0f
        var coarseBest = 0f
        var coarseBestScore = zeroScore
        while (angle <= 18.01f) {
            val sc = scoreAngle(angle)
            coarseScores.add(angle to sc)
            if (sc > coarseBestScore) {
                coarseBestScore = sc
                coarseBest = angle
            }
            angle += 1.0f
        }

        val fineScores = ArrayList<Pair<Float, Double>>(14)
        val fineStart = (coarseBest - 1.1f).coerceAtLeast(-18.4f)
        val fineEnd = (coarseBest + 1.1f).coerceAtMost(18.4f)
        var fine = fineStart
        while (fine <= fineEnd + 0.01f) {
            fineScores.add(fine to scoreAngle(fine))
            fine += 0.2f
        }
        val bestAngle = estimateRotationCorrectionAngle(
            scoredAngles = coarseScores + fineScores,
            zeroScore = zeroScore,
            minAngleDeg = 0.35f,
            minImprovementRatio = 1.032
        )

        // Stage 2: Estimate residual horizontal shear from vertical edge runs after rotation
        val shearX = estimateResidualVerticalShear(luma, dw, dh, bestAngle)

        if (abs(bestAngle) < 0.35f && abs(shearX) < 0.018f) {
            return copyBitmap(source)
        }

        val rawMatrix = Matrix().apply {
            if (abs(bestAngle) >= 0.35f) {
                postRotate(bestAngle, w / 2f, h / 2f)
            }
            if (abs(shearX) >= 0.018f) {
                postTranslate(-w / 2f, -h / 2f)
                postSkew(-shearX, 0f)
                postTranslate(w / 2f, h / 2f)
            }
        }

        // Fit the full transformed page inside the canvas so no corner text or chart edge clips
        val corners = floatArrayOf(0f, 0f, w.toFloat(), 0f, w.toFloat(), h.toFloat(), 0f, h.toFloat())
        rawMatrix.mapPoints(corners)
        val minX = min(min(corners[0], corners[2]), min(corners[4], corners[6]))
        val maxX = max(max(corners[0], corners[2]), max(corners[4], corners[6]))
        val minY = min(min(corners[1], corners[3]), min(corners[5], corners[7]))
        val maxY = max(max(corners[1], corners[3]), max(corners[5], corners[7]))
        val boundW = (maxX - minX).coerceAtLeast(1f)
        val boundH = (maxY - minY).coerceAtLeast(1f)
        val fitScale = min(w.toFloat() / boundW, h.toFloat() / boundH).coerceIn(0.75f, 1.0f)

        val finalMatrix = Matrix(rawMatrix).apply {
            postScale(fitScale, fitScale, w / 2f, h / 2f)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(source, finalMatrix, paint)
        return out
    }

    /**
     * Traces strong vertical edge segments (table borders, form columns, chart bars) in the
     * rotation-corrected thumbnail to detect systematic residual slant (dx / dy).
     */
    private fun estimateResidualVerticalShear(
        luma: IntArray,
        w: Int,
        h: Int,
        rotationDeg: Float
    ): Float {
        if (w < 48 || h < 48) return 0f
        val rad = Math.toRadians(rotationDeg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f

        fun sampleRotatedLuma(rx: Int, ry: Int): Int {
            val dx = rx - cx
            val dy = ry - cy
            val sx = (dx * c + dy * s + cx).roundToInt()
            val sy = (-dx * s + dy * c + cy).roundToInt()
            if (sx !in 0 until w || sy !in 0 until h) return 245
            return luma[sy * w + sx]
        }

        val slopes = ArrayList<Float>(64)
        val xStart = w / 10
        val xEnd = w - xStart
        val yStart = h / 10
        val yEnd = h - yStart
        val segSpan = max(16, h / 10)

        for (y0 in yStart until (yEnd - segSpan) step max(8, segSpan / 2)) {
            var x = xStart + 2
            while (x < xEnd - 2) {
                val gx = abs(sampleRotatedLuma(x + 1, y0) - sampleRotatedLuma(x - 1, y0))
                val gy = abs(sampleRotatedLuma(x, y0 + 1) - sampleRotatedLuma(x, y0 - 1))
                if (gx > 34 && gx > gy * 2) {
                    // Search small horizontal offset at y0 + segSpan for matching strong vertical edge
                    var bestDx = 0
                    var bestGrad = 0
                    val maxShift = (segSpan * 0.22f).roundToInt().coerceAtLeast(3)
                    for (shift in -maxShift..maxShift) {
                        val tx = x + shift
                        if (tx !in 1 until (w - 1)) continue
                        val g2 = abs(sampleRotatedLuma(tx + 1, y0 + segSpan) - sampleRotatedLuma(tx - 1, y0 + segSpan))
                        val gy2 = abs(sampleRotatedLuma(tx, y0 + segSpan + 1) - sampleRotatedLuma(tx, y0 + segSpan - 1))
                        if (g2 > bestGrad && g2 > gy2 * 2) {
                            bestGrad = g2
                            bestDx = shift
                        }
                    }
                    if (bestGrad > 34) {
                        // Verify midpoint continuity so random adjacent letters aren't mistaken for a wall
                        val midX = x + (bestDx / 2)
                        val midY = y0 + (segSpan / 2)
                        val midGx = abs(sampleRotatedLuma(midX + 1, midY) - sampleRotatedLuma(midX - 1, midY))
                        if (midGx > 28) {
                            slopes.add(bestDx.toFloat() / segSpan.toFloat())
                        }
                    }
                    x += max(6, w / 28)
                } else {
                    x += 2
                }
            }
        }
        return estimateHorizontalShearCorrection(slopes)
    }

    /**
     * Luminance-aware high-pass unsharp filter so small scanned letters stay crisp
     * after perspective warping without introducing chroma/color noise.
     */
    fun applyGentleTextSharpening(source: Bitmap, amount: Float = 0.38f): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 12 || h < 12 || amount <= 0.01f) return copyBitmap(source)

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val luma = FloatArray(w * h) { i ->
            val p = pixels[i]
            0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
        }
        val outPixels = pixels.copyOf()

        for (y in 1 until h - 1) {
            val row = y * w
            val prev = row - w
            val next = row + w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = pixels[idx]
                val cl = luma[idx]
                val neighborAvg = (
                    luma[prev + x] + luma[next + x] +
                        luma[idx - 1] + luma[idx + 1]
                    ) * 0.25f
                val detail = cl - neighborAvg
                // Mild coring threshold suppresses flat-paper grain while sharpening ink strokes
                if (abs(detail) < 3.5f) continue
                val delta = (detail * amount).coerceIn(-48f, 48f)
                val nr = (Color.red(c) + delta).roundToInt().coerceIn(0, 255)
                val ng = (Color.green(c) + delta).roundToInt().coerceIn(0, 255)
                val nb = (Color.blue(c) + delta).roundToInt().coerceIn(0, 255)
                outPixels[idx] = Color.rgb(nr, ng, nb)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Pure-Kotlin check determining whether local illumination across document quadrants
     * varies enough to warrant morphological shadow/crease flattening.
     */
    fun shouldApplyShadowCleanup(quadrantMeans: List<Float>, minSpread: Float = 18f, darkThreshold: Float = 182f): Boolean {
        if (quadrantMeans.isEmpty()) return false
        val minMean = quadrantMeans.minOrNull() ?: return false
        val maxMean = quadrantMeans.maxOrNull() ?: return false
        return (maxMean - minMean) >= minSpread || minMean < darkThreshold
    }

    private fun detectUnevenLighting(source: Bitmap): Boolean {
        val w = source.width
        val h = source.height
        if (w < 16 || h < 16) return false
        val gridCols = 4
        val gridRows = 4
        val step = max(1, min(w, h) / 36)
        val sums = DoubleArray(gridCols * gridRows)
        val counts = IntArray(gridCols * gridRows)
        var y = 0
        while (y < h) {
            val gy = ((y * gridRows) / h).coerceIn(0, gridRows - 1)
            var x = 0
            while (x < w) {
                val p = source.getPixel(x, y)
                val luma = 0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
                val gx = ((x * gridCols) / w).coerceIn(0, gridCols - 1)
                val tile = gy * gridCols + gx
                sums[tile] += luma
                counts[tile]++
                x += step
            }
            y += step
        }
        val means = (0 until gridCols * gridRows).mapNotNull { idx ->
            if (counts[idx] > 0) (sums[idx] / counts[idx]).toFloat() else null
        }
        return shouldApplyShadowCleanup(means)
    }

    /**
     * Pure-Kotlin helper computing the shadow normalization gain for an estimated local
     * illumination value, scaled by user-tunable [strength] (0..1).
     */
    fun computeShadowRemovalGain(
        localIllum: Float,
        targetWhite: Float = 248f,
        strength: Float = 1f
    ): Float {
        val s = strength.coerceIn(0f, 1f)
        if (s <= 0.01f) return 1f
        val safeIllum = localIllum.coerceAtLeast(36f)
        val fullGain = (targetWhite / safeIllum).coerceIn(0.85f, 2.65f)
        return 1f + (fullGain - 1f) * s
    }

    /**
     * Pure-Kotlin helper blending raw and illumination-normalized pixel channels cleanly.
     */
    fun blendShadowCleanedChannel(
        rawChannel: Int,
        normalizedChannel: Int,
        strength: Float
    ): Int {
        val s = strength.coerceIn(0f, 1f)
        return (rawChannel + (normalizedChannel - rawChannel) * s).roundToInt().coerceIn(0, 255)
    }

    /**
     * One-tap on-device scan cleanup: straightens tilt (up to ±18° using dual-axis text/graphic
     * projection variance plus residual horizontal shear correction), automatically flattens
     * detected shadows/uneven lighting, and gently sharpens ink edges for crisp pages.
     */
    fun oneTapFixPerspectiveAndShadows(source: Bitmap): Bitmap {
        val shadowCleaned = if (detectUnevenLighting(source)) {
            removeShadowsAndCreases(source, strength = 1f)
        } else {
            source
        }
        val deskewed = try {
            autoDeskewBitmap(shadowCleaned)
        } finally {
            if (shadowCleaned !== source) shadowCleaned.recycle()
        }
        return try {
            applyGentleTextSharpening(deskewed, amount = 0.40f)
        } finally {
            if (deskewed !== source) deskewed.recycle()
        }
    }

    /**
     * Removes uneven lighting, hand/camera shadows, and paper fold creases on-device
     * by estimating a smooth 2-pass morphological background illumination surface and normalizing
     * each pixel against its local paper brightness while preserving ink chromaticity.
     */
    fun removeShadowsAndCreases(source: Bitmap, strength: Float = 1f): Bitmap {
        val s = strength.coerceIn(0f, 1f)
        val w = source.width
        val h = source.height
        if (w < 16 || h < 16 || s <= 0.01f) return copyBitmap(source)

        // Downscale to coarse illumination grid (~210px max side) for smooth shadow tracking
        val scale = min(1f, 210f / max(w, h).toFloat())
        val dw = (w * scale).roundToInt().coerceIn(24, w)
        val dh = (h * scale).roundToInt().coerceIn(24, h)
        val small = if (dw == w && dh == h) source else Bitmap.createScaledBitmap(source, dw, dh, true)
        val smallPixels = IntArray(dw * dh)
        small.getPixels(smallPixels, 0, dw, 0, 0, dw, dh)
        if (small !== source) small.recycle()

        val smallR = IntArray(dw * dh)
        val smallG = IntArray(dw * dh)
        val smallB = IntArray(dw * dh)
        for (i in smallPixels.indices) {
            val p = smallPixels[i]
            smallR[i] = Color.red(p)
            smallG[i] = Color.green(p)
            smallB[i] = Color.blue(p)
        }

        // Separable morphological dilation (local max) bridges over dark ink & narrow fold creases
        val dilRadius = max(6, min(dw, dh) / 14)
        val maxHR = IntArray(dw * dh); val maxHG = IntArray(dw * dh); val maxHB = IntArray(dw * dh)
        for (y in 0 until dh) {
            val rowOff = y * dw
            for (x in 0 until dw) {
                var mr = 0; var mg = 0; var mb = 0
                val xStart = max(0, x - dilRadius)
                val xEnd = min(dw - 1, x + dilRadius)
                for (nx in xStart..xEnd) {
                    val idx = rowOff + nx
                    if (smallR[idx] > mr) mr = smallR[idx]
                    if (smallG[idx] > mg) mg = smallG[idx]
                    if (smallB[idx] > mb) mb = smallB[idx]
                }
                maxHR[rowOff + x] = mr
                maxHG[rowOff + x] = mg
                maxHB[rowOff + x] = mb
            }
        }

        val bgR = IntArray(dw * dh); val bgG = IntArray(dw * dh); val bgB = IntArray(dw * dh)
        for (x in 0 until dw) {
            for (y in 0 until dh) {
                var mr = 0; var mg = 0; var mb = 0
                val yStart = max(0, y - dilRadius)
                val yEnd = min(dh - 1, y + dilRadius)
                for (ny in yStart..yEnd) {
                    val idx = ny * dw + x
                    if (maxHR[idx] > mr) mr = maxHR[idx]
                    if (maxHG[idx] > mg) mg = maxHG[idx]
                    if (maxHB[idx] > mb) mb = maxHB[idx]
                }
                bgR[y * dw + x] = mr
                bgG[y * dw + x] = mg
                bgB[y * dw + x] = mb
            }
        }

        // True 2-pass O(W*H) running-sum separable box blur approximates a silky Gaussian surface
        val blurRadius = max(4, dilRadius / 2)
        repeat(2) {
            smoothChannelInPlace(bgR, dw, dh, blurRadius)
            smoothChannelInPlace(bgG, dw, dh, blurRadius)
            smoothChannelInPlace(bgB, dw, dh, blurRadius)
        }

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val scaleX = (dw - 1).toFloat() / max(1, w - 1).toFloat()
        val scaleY = (dh - 1).toFloat() / max(1, h - 1).toFloat()

        for (y in 0 until h) {
            val fy = y * scaleY
            val y0 = fy.toInt().coerceIn(0, dh - 1)
            val y1 = (y0 + 1).coerceAtMost(dh - 1)
            val wy = fy - y0
            val wyInv = 1f - wy
            val rowOff = y * w
            val row0 = y0 * dw
            val row1 = y1 * dw

            for (x in 0 until w) {
                val fx = x * scaleX
                val x0 = fx.toInt().coerceIn(0, dw - 1)
                val x1 = (x0 + 1).coerceAtMost(dw - 1)
                val wx = fx - x0
                val wxInv = 1f - wx

                val w00 = wxInv * wyInv
                val w10 = wx * wyInv
                val w01 = wxInv * wy
                val w11 = wx * wy

                val estR = (bgR[row0 + x0] * w00 + bgR[row0 + x1] * w10 + bgR[row1 + x0] * w01 + bgR[row1 + x1] * w11).coerceAtLeast(36f)
                val estG = (bgG[row0 + x0] * w00 + bgG[row0 + x1] * w10 + bgG[row1 + x0] * w01 + bgG[row1 + x1] * w11).coerceAtLeast(36f)
                val estB = (bgB[row0 + x0] * w00 + bgB[row0 + x1] * w10 + bgB[row1 + x0] * w01 + bgB[row1 + x1] * w11).coerceAtLeast(36f)
                val estLuma = (0.299f * estR + 0.587f * estG + 0.114f * estB).coerceAtLeast(36f)

                val p = pixels[rowOff + x]
                val rawR = Color.red(p)
                val rawG = Color.green(p)
                val rawB = Color.blue(p)

                val lumaGain = computeShadowRemovalGain(estLuma, targetWhite = 248f, strength = s)
                val wbGainR = computeShadowRemovalGain(estR, targetWhite = 248f, strength = s)
                val wbGainG = computeShadowRemovalGain(estG, targetWhite = 248f, strength = s)
                val wbGainB = computeShadowRemovalGain(estB, targetWhite = 248f, strength = s)

                // Blend 72% white-balance normalization + 28% neutral luminance gain to preserve ink hue
                val gainR = wbGainR * 0.72f + lumaGain * 0.28f
                val gainG = wbGainG * 0.72f + lumaGain * 0.28f
                val gainB = wbGainB * 0.72f + lumaGain * 0.28f

                val nr = (rawR * gainR).roundToInt().coerceIn(0, 255)
                val ng = (rawG * gainG).roundToInt().coerceIn(0, 255)
                val nb = (rawB * gainB).roundToInt().coerceIn(0, 255)
                pixels[rowOff + x] = Color.rgb(nr, ng, nb)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun smoothChannelInPlace(data: IntArray, w: Int, h: Int, radius: Int) {
        if (w <= 0 || h <= 0 || radius <= 0) return
        val temp = IntArray(w * h)
        // O(W*H) horizontal sliding-window running sum
        for (y in 0 until h) {
            val rowOff = y * w
            var sum = 0
            var cnt = 0
            val initialEnd = min(w - 1, radius)
            for (nx in 0..initialEnd) {
                sum += data[rowOff + nx]
                cnt++
            }
            temp[rowOff] = sum / max(1, cnt)
            for (x in 1 until w) {
                val addIdx = x + radius
                if (addIdx < w) {
                    sum += data[rowOff + addIdx]
                    cnt++
                }
                val remIdx = x - radius - 1
                if (remIdx >= 0) {
                    sum -= data[rowOff + remIdx]
                    cnt--
                }
                temp[rowOff + x] = sum / max(1, cnt)
            }
        }
        // O(W*H) vertical sliding-window running sum
        for (x in 0 until w) {
            var sum = 0
            var cnt = 0
            val initialEnd = min(h - 1, radius)
            for (ny in 0..initialEnd) {
                sum += temp[ny * w + x]
                cnt++
            }
            data[x] = sum / max(1, cnt)
            for (y in 1 until h) {
                val addRow = y + radius
                if (addRow < h) {
                    sum += temp[addRow * w + x]
                    cnt++
                }
                val remRow = y - radius - 1
                if (remRow >= 0) {
                    sum -= temp[remRow * w + x]
                    cnt--
                }
                data[y * w + x] = sum / max(1, cnt)
            }
        }
    }

    private fun copyBitmap(source: Bitmap): Bitmap =
        source.copy(Bitmap.Config.ARGB_8888, true)

    private fun applyColorMatrix(source: Bitmap, colorMatrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun applyBrightnessContrast(source: Bitmap, brightness: Float, contrast: Float): Bitmap {
        val translate = (-0.5f * contrast + 0.5f + brightness) * 255f
        val matrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return applyColorMatrix(source, matrix)
    }

    /**
     * Pure-Kotlin adaptive percentile stretch bounds for Grayscale documents.
     * Clips extreme dark/bright noise while mapping dull paper to crisp white and faded ink to deep charcoal.
     */
    fun computeGrayscaleStretchBounds(
        histogram: IntArray,
        totalPixels: Int
    ): Pair<Int, Int> {
        if (histogram.size < 256 || totalPixels <= 0) return 16 to 232
        val lowTarget = (totalPixels * 0.02f).toInt().coerceAtLeast(1)
        val highTarget = (totalPixels * 0.94f).toInt().coerceAtLeast(lowTarget + 1)
        var acc = 0
        var blackPoint = 16
        for (bin in 0..255) {
            acc += histogram[bin]
            if (acc >= lowTarget) {
                blackPoint = bin
                break
            }
        }
        acc = 0
        var whitePoint = 232
        for (bin in 0..255) {
            acc += histogram[bin]
            if (acc >= highTarget) {
                whitePoint = bin
                break
            }
        }
        val safeBlack = blackPoint.coerceIn(0, 95)
        val safeWhite = whitePoint.coerceIn(max(safeBlack + 60, 140), 250)
        return safeBlack to safeWhite
    }

    private fun applyGrayscaleDocument(source: Bitmap, thresholdBias: Float = 0f): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 4 || h < 4) {
            val gray = ColorMatrix().apply { setSaturation(0f) }
            return applyColorMatrix(source, gray)
        }
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val hist = IntArray(256)
        val step = max(1, (w * h) / 25000)
        var total = 0
        var i = 0
        while (i < pixels.size) {
            val p = pixels[i]
            val l = (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            hist[l.coerceIn(0, 255)]++
            total++
            i += step
        }
        val (blackPoint, whitePoint) = computeGrayscaleStretchBounds(hist, total)
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        // Negative bias lifts paper brighter; positive bias darkens faint ink strokes
        val effWhite = (whitePoint + bias * 40f).coerceIn(max(blackPoint + 55f, 130f), 252f)
        val effBlack = (blackPoint + bias * 28f).coerceIn(0f, effWhite - 50f)
        val span = max(1f, effWhite - effBlack)
        val gamma = (0.94f + bias * 0.65f).coerceIn(0.75f, 1.25f)
        val lut = IntArray(256) { v ->
            val t = ((v - effBlack) / span).coerceIn(0f, 1f)
            val curved = Math.pow(t.toDouble(), gamma.toDouble()).toFloat()
            val sCurve = curved * curved * (3f - 2f * curved)
            val out = (curved * 0.58f + sCurve * 0.42f) * 255f
            out.roundToInt().coerceIn(0, 255)
        }
        for (idx in pixels.indices) {
            val p = pixels[idx]
            val l = ((Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8).coerceIn(0, 255)
            val g = lut[l]
            pixels[idx] = Color.rgb(g, g, g)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Pure-Kotlin soft grayscale thresholding transfer function:
     * snaps paper background above the adaptive paper threshold to pure white (255),
     * anchors deep ink to charcoal-black (0..12), and preserves smooth anti-aliased
     * grayscale midtones (pencil, diagrams, stamps, thin text edges) between them.
     */
    fun computeSoftGrayscaleThresholdValue(
        luma: Int,
        localBackground: Float,
        thresholdBias: Float = 0f
    ): Int {
        val clampedLuma = luma.coerceIn(0, 255).toFloat()
        val bg = localBackground.coerceIn(72f, 255f)
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        val paperThreshold = (bg * (0.91f + bias * 0.22f)).coerceIn(68f, 246f)
        val blackFloor = (bg * (0.28f + bias * 0.14f)).coerceIn(8f, paperThreshold - 28f)

        if (clampedLuma >= paperThreshold) return 255
        if (clampedLuma <= blackFloor) return ((clampedLuma / blackFloor) * 12f).roundToInt().coerceIn(0, 12)

        val t = ((clampedLuma - blackFloor) / (paperThreshold - blackFloor)).coerceIn(0f, 1f)
        val curved = Math.pow(t.toDouble(), 1.16).toFloat()
        val sCurve = curved * curved * (3f - 2f * curved)
        val mapped = 12f + (curved * 0.55f + sCurve * 0.45f) * 243f
        return mapped.roundToInt().coerceIn(0, 255)
    }

    /**
     * Professional Grayscale Thresholding filter:
     * removes uneven illumination and shadows first, estimates local background luminance via
     * integral mean over clean neighborhoods, then applies soft grayscale thresholding so paper
     * becomes spotless white while preserving crisp anti-aliased grayscale ink & tonal details.
     */
    private fun applyGrayscaleThresholding(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyGrayscaleDocument(source, thresholdBias)

        val effectiveStrength = if (shadowStrength > 0.05f) max(0.85f, shadowStrength) else 0.9f
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }

        val thresholded = try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h)
            val integral = LongArray(w * h)
            for (y in 0 until h) {
                var rowSum = 0L
                val rowOff = y * w
                for (x in 0 until w) {
                    val p = pixels[rowOff + x]
                    val g = (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
                    gray[rowOff + x] = g
                    rowSum += g
                    integral[rowOff + x] = rowSum + if (y > 0) integral[rowOff - w + x] else 0L
                }
            }

            val radius = max(12, min(w, h) / 22)
            for (y in 0 until h) {
                val y1 = max(0, y - radius)
                val y2 = min(h - 1, y + radius)
                val rowOff = y * w
                for (x in 0 until w) {
                    val x1 = max(0, x - radius)
                    val x2 = min(w - 1, x + radius)
                    val count = (x2 - x1 + 1) * (y2 - y1 + 1)
                    val a = integral[y2 * w + x2]
                    val b = if (y1 > 0) integral[(y1 - 1) * w + x2] else 0L
                    val c = if (x1 > 0) integral[y2 * w + (x1 - 1)] else 0L
                    val d = if (y1 > 0 && x1 > 0) integral[(y1 - 1) * w + (x1 - 1)] else 0L
                    val localMean = (a - b - c + d).toFloat() / count.toFloat()
                    // Estimate local paper background slightly above neighborhood mean to prevent darkening near dense text
                    val localBg = (localMean * 1.07f).coerceIn(145f, 255f)
                    val outGray = computeSoftGrayscaleThresholdValue(
                        luma = gray[rowOff + x],
                        localBackground = localBg,
                        thresholdBias = thresholdBias
                    )
                    pixels[rowOff + x] = Color.rgb(outGray, outGray, outGray)
                }
            }

            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } finally {
            if (balanced !== source) balanced.recycle()
        }

        if (w < 32 || h < 32) return thresholded
        return try {
            applyGentleTextSharpening(thresholded, amount = 0.28f)
        } finally {
            thresholded.recycle()
        }
    }

    /**
     * Auto Magic Color: estimates the local paper white level via coarse histogram percentile,
     * stretches dynamic range to turn grayish paper bright crisp white while preserving ink color.
     */
    private fun applyAutoMagicColor(source: Bitmap, strength: Float): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Build luminance histogram from sampled pixels
        val hist = IntArray(256)
        val step = max(1, (w * h) / 25000)
        var total = 0
        var i = 0
        while (i < pixels.size) {
            val p = pixels[i]
            val l = (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            hist[l.coerceIn(0, 255)]++
            total++
            i += step
        }

        val lowTarget = (total * 0.04f).toInt()
        val highTarget = (total * (0.90f - 0.08f * (strength - 0.85f).coerceIn(0f, 0.5f))).toInt()
        var acc = 0
        var blackPoint = 25
        for (bin in 0..255) {
            acc += hist[bin]
            if (acc >= lowTarget) {
                blackPoint = bin
                break
            }
        }
        acc = 0
        var whitePoint = 215
        for (bin in 0..255) {
            acc += hist[bin]
            if (acc >= highTarget) {
                whitePoint = bin
                break
            }
        }

        blackPoint = blackPoint.coerceIn(0, 80)
        whitePoint = whitePoint.coerceIn(max(blackPoint + 70, 145), 245)
        val gain = 255f / (whitePoint - blackPoint).toFloat()

        // Slight paper whitening gamma/lift for crisp readability
        val gammaPow = if (strength > 1f) 1.08f else 0.96f
        val lut = IntArray(256) { v ->
            val stretched = ((v - blackPoint) * gain).coerceIn(0f, 255f) / 255f
            val lifted = Math.pow(stretched.toDouble(), gammaPow.toDouble()).toFloat()
            val sCurve = if (strength > 1f) {
                (lifted * lifted * (3f - 2f * lifted))
            } else {
                lifted
            }
            (sCurve * 255f).roundToInt().coerceIn(0, 255)
        }

        val satBoost = if (strength > 1f) 1.24f else 1.10f
        for (idx in pixels.indices) {
            val p = pixels[idx]
            val (nr, ng, nb) = computeMagicColorPixel(
                r0 = lut[Color.red(p)],
                g0 = lut[Color.green(p)],
                b0 = lut[Color.blue(p)],
                strength = strength,
                satBoost = satBoost
            )
            pixels[idx] = Color.rgb(nr, ng, nb)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Pure-Kotlin Magic Color pixel enhancer:
     * neutralizes warm/cool low-chroma paper cast toward spotless white while boosting
     * saturated red/blue stamps, signatures, and highlighter marks for maximum legibility.
     */
    fun computeMagicColorPixel(
        r0: Int,
        g0: Int,
        b0: Int,
        strength: Float = 1.12f,
        satBoost: Float = 1.22f
    ): Triple<Int, Int, Int> {
        val rr = r0.coerceIn(0, 255)
        val gg = g0.coerceIn(0, 255)
        val bb = b0.coerceIn(0, 255)
        val l = 0.299f * rr + 0.587f * gg + 0.114f * bb
        val maxC = max(rr, max(gg, bb))
        val minC = min(rr, min(gg, bb))
        val chroma = maxC - minC

        // Neutralize slight yellow/gray cast on bright paper without touching colored stamps
        if (l > 168f && chroma < 38) {
            val paperFactor = ((l - 168f) / 87f).coerceIn(0f, 1f)
            val desatBlend = (paperFactor * (1f - chroma / 42f)).coerceIn(0f, 1f)
            val lifted = (l * (1f + paperFactor * 0.18f * strength)).coerceIn(0f, 255f)
            val finalR = (rr * (1f - desatBlend) + lifted * desatBlend).roundToInt().coerceIn(0, 255)
            val finalG = (gg * (1f - desatBlend) + lifted * desatBlend).roundToInt().coerceIn(0, 255)
            val finalB = (bb * (1f - desatBlend) + lifted * desatBlend).roundToInt().coerceIn(0, 255)
            return Triple(finalR, finalG, finalB)
        }

        val effSat = if (chroma >= 30) satBoost else 1.0f + (satBoost - 1.0f) * 0.4f
        val r = (l + (rr - l) * effSat).roundToInt().coerceIn(0, 255)
        val g = (l + (gg - l) * effSat).roundToInt().coerceIn(0, 255)
        val b = (l + (bb - l) * effSat).roundToInt().coerceIn(0, 255)
        return Triple(r, g, b)
    }

    /**
     * Magic Color preset: flattens uneven lighting when needed, lifts paper white while keeping
     * stamps/signatures vibrant, and gently sharpens ink edges for print-ready clarity.
     */
    private fun applyMagicColorPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 0.9f
    ): Bitmap {
        val balanced = if (!alreadyShadowCleaned && source.width >= 32 && source.height >= 32) {
            val s = if (detectUnevenLighting(source)) max(0.92f, shadowStrength) else min(0.65f, shadowStrength.coerceAtLeast(0.55f))
            removeShadowsAndCreases(source, strength = s)
        } else {
            source
        }
        val colored = try {
            applyAutoMagicColor(balanced, strength = 1.12f)
        } finally {
            if (balanced !== source) balanced.recycle()
        }
        if (source.width < 64 || source.height < 64) return colored
        return try {
            applyGentleTextSharpening(colored, amount = 0.34f)
        } finally {
            colored.recycle()
        }
    }

    /**
     * Pure-Kotlin pixel classifier for B&W Magic Color: combines Sauvola variance-aware
     * adaptive thresholding with smooth anti-aliased edge transition and flat-paper noise suppression.
     * Returns grayscale luminance (10..255).
     */
    fun computeBwMagicColorPixel(
        luma: Int,
        localMean: Float,
        localStdDev: Float,
        thresholdBias: Float = 0f
    ): Int {
        val g = luma.coerceIn(0, 255).toFloat()
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        // Suppress smooth textureless background smudges before thresholding
        if (localStdDev < 4.5f && g > localMean * (0.78f - bias * 0.25f) && g > 85f) {
            return 255
        }
        val sauvola = computeSauvolaThreshold(localMean = localMean, localStdDev = localStdDev, k = 0.22f)
        val effThreshold = (sauvola + bias * 60f).coerceIn(28f, 238f)
        val softBand = (localStdDev * 0.34f).coerceIn(6f, 18f)
        val whiteCutoff = (effThreshold + softBand * 0.45f).coerceAtMost(250f)
        val blackCutoff = (effThreshold - softBand * 0.85f).coerceAtLeast(8f)

        if (g >= whiteCutoff) return 255
        if (g <= blackCutoff) return 12
        val t = ((g - blackCutoff) / max(1f, whiteCutoff - blackCutoff)).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        return (12f + smooth * 243f).roundToInt().coerceIn(12, 255)
    }

    /**
     * B&W Magic Color preset: flattens shadows and paper gradients, applies Sauvola variance-aware
     * adaptive thresholding with soft anti-aliased glyph edges so letters never appear jagged,
     * and sharpens strokes for razor-sharp print-grade monochrome clarity.
     */
    private fun applyBwMagicColor(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyAdaptiveThresholdBw(source, highContrast = true, thresholdBias = thresholdBias)

        val effectiveStrength = if (shadowStrength > 0.05f) max(0.85f, shadowStrength) else 0.9f
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }

        val magicBw = try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }

            val radius = max(12, min(w, h) / 24)
            forEachLocalGrayStats(gray, w, h, radius) { idx, luma, mean, stdDev ->
                val pxGray = computeBwMagicColorPixel(
                    luma = luma,
                    localMean = mean,
                    localStdDev = stdDev,
                    thresholdBias = thresholdBias
                )
                pixels[idx] = Color.rgb(pxGray, pxGray, pxGray)
            }

            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } finally {
            if (balanced !== source) balanced.recycle()
        }

        if (w < 32 || h < 32) return magicBw
        return try {
            applyGentleTextSharpening(magicBw, amount = 0.25f)
        } finally {
            magicBw.recycle()
        }
    }

    /**
     * Pure threshold decision used by adaptive B&W presets (standard and high-contrast).
     */
    fun computeBwInkDecision(
        luma: Int,
        localMean: Float,
        highContrast: Boolean,
        thresholdBias: Float = 0f
    ): Boolean {
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        val tFactor = ((if (highContrast) 0.90f else 0.86f) + bias * 0.24f).coerceIn(0.72f, 0.98f)
        val maxInkLuma = ((if (highContrast) 205 else 185) + (bias * 60f).roundToInt()).coerceIn(130, 235)
        return luma < localMean * tFactor && luma < maxInkLuma
    }

    /**
     * Bradley-Roth integral-image local adaptive threshold for crisp shadow-free B&W documents.
     */
    private fun applyAdaptiveThresholdBw(
        source: Bitmap,
        highContrast: Boolean = false,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = IntArray(w * h)
        val integral = LongArray(w * h)

        for (y in 0 until h) {
            var rowSum = 0L
            val rowOff = y * w
            for (x in 0 until w) {
                val p = pixels[rowOff + x]
                val g = (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
                gray[rowOff + x] = g
                rowSum += g
                integral[rowOff + x] = rowSum + if (y > 0) integral[rowOff - w + x] else 0L
            }
        }

        val radius = max(12, min(w, h) / (if (highContrast) 24 else 28))
        val inkColor = if (highContrast) Color.BLACK else Color.rgb(18, 22, 28)

        for (y in 0 until h) {
            val y1 = max(0, y - radius)
            val y2 = min(h - 1, y + radius)
            val rowOff = y * w
            for (x in 0 until w) {
                val x1 = max(0, x - radius)
                val x2 = min(w - 1, x + radius)
                val count = (x2 - x1 + 1) * (y2 - y1 + 1)
                val a = integral[y2 * w + x2]
                val b = if (y1 > 0) integral[(y1 - 1) * w + x2] else 0L
                val c = if (x1 > 0) integral[y2 * w + (x1 - 1)] else 0L
                val d = if (y1 > 0 && x1 > 0) integral[(y1 - 1) * w + (x1 - 1)] else 0L
                val sum = a - b - c + d
                val localMean = sum.toFloat() / count.toFloat()
                val valG = gray[rowOff + x]
                pixels[rowOff + x] = if (computeBwInkDecision(valG, localMean, highContrast, thresholdBias)) {
                    inkColor
                } else {
                    Color.WHITE
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Pure-Kotlin Sauvola local adaptive threshold calculation:
     * T = mean * (1 + k * ((stdDev / R) - 1)).
     * Ideal for separating faint ink from grainy, shadowed, low-light paper backgrounds.
     */
    fun computeSauvolaThreshold(
        localMean: Float,
        localStdDev: Float,
        k: Float = 0.24f,
        r: Float = 128f
    ): Float {
        val safeR = r.coerceAtLeast(1f)
        return (localMean * (1f + k * ((localStdDev / safeR) - 1f))).coerceIn(0f, 255f)
    }

    /**
     * Pure-Kotlin Otsu's between-class variance maximizing global threshold (0..255).
     * Ideal for clean printed documents, thick headlines, stamps, and QR codes where
     * local-window methods can hollow out large solid dark strokes.
     */
    fun computeOtsuThreshold(
        histogram: IntArray,
        totalPixels: Int
    ): Int {
        if (histogram.size < 256 || totalPixels <= 0) return 128
        var sumTotal = 0.0
        for (bin in 0..255) {
            sumTotal += bin.toDouble() * histogram[bin].toDouble()
        }
        var sumBg = 0.0
        var weightBg = 0.0
        var maxVariance = -1.0
        var bestThresholdSum = 0
        var bestThresholdCount = 0
        for (t in 0..255) {
            val count = histogram[t].toDouble()
            weightBg += count
            if (weightBg <= 0.0) continue
            val weightFg = totalPixels.toDouble() - weightBg
            if (weightFg <= 0.0) break
            sumBg += t.toDouble() * count
            val meanBg = sumBg / weightBg
            val meanFg = (sumTotal - sumBg) / weightFg
            val diff = meanBg - meanFg
            val betweenClassVariance = weightBg * weightFg * diff * diff
            if (betweenClassVariance > maxVariance + 1e-6) {
                maxVariance = betweenClassVariance
                bestThresholdSum = t
                bestThresholdCount = 1
            } else if (kotlin.math.abs(betweenClassVariance - maxVariance) <= 1e-6 && maxVariance >= 0.0) {
                bestThresholdSum += t
                bestThresholdCount++
            }
        }
        val bestThreshold = if (bestThresholdCount > 0) {
            (bestThresholdSum.toFloat() / bestThresholdCount.toFloat()).roundToInt()
        } else {
            128
        }
        return bestThreshold.coerceIn(1, 254)
    }

    /**
     * Pure-Kotlin Wolf-Jolion local adaptive thresholding formula:
     * T = (1 - k) * mean + k * minLuma + k * (stdDev / maxStdDev) * (mean - minLuma).
     * Excels on faded thermal receipts, pencil notes, and low-contrast documents.
     */
    fun computeWolfJolionThreshold(
        localMean: Float,
        localStdDev: Float,
        minLuma: Float,
        maxStdDev: Float,
        k: Float = 0.30f
    ): Float {
        val safeMaxStd = maxStdDev.coerceAtLeast(1f)
        val clampedRatio = (localStdDev / safeMaxStd).coerceIn(0f, 1.5f)
        val t = (1f - k) * localMean + k * minLuma + k * clampedRatio * (localMean - minLuma)
        return t.coerceIn(0f, 255f)
    }

    /**
     * Shadow-normalized Otsu B&W thresholding preset preserving solid dark headers and QR codes.
     */
    private fun applyOtsuBwPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyAdaptiveThresholdBw(source, highContrast = true, thresholdBias = thresholdBias)

        val effectiveStrength = if (shadowStrength > 0.05f) max(0.85f, shadowStrength) else 0.9f
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        return try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h)
            val hist = IntArray(256)
            for (i in pixels.indices) {
                val p = pixels[i]
                val g = ((Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8).coerceIn(0, 255)
                gray[i] = g
                hist[g]++
            }
            val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
            val otsu = computeOtsuThreshold(hist, gray.size)
            val threshold = (otsu + (bias * 75f).roundToInt()).coerceIn(24, 240)
            for (i in pixels.indices) {
                pixels[i] = if (gray[i] < threshold) Color.rgb(8, 10, 14) else Color.WHITE
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
    }

    /**
     * Wolf-Jolion adaptive B&W thresholding preset tuned for faded receipts, pencil notes,
     * and uneven low-contrast documents.
     */
    private fun applyWolfBwPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyAdaptiveThresholdBw(source, highContrast = true, thresholdBias = thresholdBias)

        val effectiveStrength = if (shadowStrength > 0.05f) max(0.85f, shadowStrength) else 0.9f
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        return try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h)
            var minLuma = 255
            for (i in pixels.indices) {
                val p = pixels[i]
                val g = ((Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8).coerceIn(0, 255)
                gray[i] = g
                if (g < minLuma) minLuma = g
            }
            val radius = max(12, min(w, h) / 24)
            var maxStdDev = 1f
            forEachLocalGrayStats(gray, w, h, radius) { _, _, _, stdDev ->
                if (stdDev > maxStdDev) maxStdDev = stdDev
            }
            val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
            val minLumaF = minLuma.toFloat()
            val inkCeiling = 220 + (bias * 36f).roundToInt()
            forEachLocalGrayStats(gray, w, h, radius) { idx, luma, mean, stdDev ->
                val thresh = (computeWolfJolionThreshold(
                    localMean = mean,
                    localStdDev = stdDev,
                    minLuma = minLumaF,
                    maxStdDev = maxStdDev,
                    k = 0.30f
                ) + bias * 52f).coerceIn(18f, 242f)
                val isInk = stdDev > 4.2f && luma < thresh && luma < inkCeiling
                pixels[idx] = if (isInk) Color.rgb(10, 14, 20) else Color.WHITE
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
    }

    /**
     * Pure-Kotlin gamma exponent tailored for rescuing under-exposed document photos
     * without clipping bright paper highlights.
     */
    fun computeLowLightGamma(meanLuma: Float): Float {
        val m = meanLuma.coerceIn(0f, 255f)
        return when {
            m < 75f -> 0.54f
            m < 110f -> 0.66f
            m < 145f -> 0.78f
            m < 175f -> 0.88f
            else -> 0.96f
        }
    }

    /**
     * Pure-Kotlin recommendation for EnhanceScreen's brightness and contrast sliders based on
     * measured scene luminance. Output stays strictly within EnhancePresetHelpers bounds.
     */
    fun computeRecommendedLowLightSliders(meanLuma: Float): Pair<Float, Float> {
        val m = meanLuma.coerceIn(0f, 255f)
        val brightness = ((178f - m) / 360f).coerceIn(0f, 0.32f)
        val contrast = when {
            m < 85f -> 1.38f
            m < 120f -> 1.30f
            m < 155f -> 1.22f
            else -> 1.12f
        }.coerceIn(0.65f, 1.55f)
        return brightness to contrast
    }

    /**
     * Samples the bitmap on a fast grid to return average perceptual luminance (0..255).
     */
    fun measureMeanLuminance(source: Bitmap): Float {
        return analyzeDocumentImageMetrics(source).meanLuma
    }

    /**
     * Samples the bitmap in a single fast grid pass to estimate luminance, contrast spread,
     * border-to-center shadow gradient, and colorful pixel coverage for auto filter suggestion.
     */
    fun analyzeDocumentImageMetrics(source: Bitmap): DocumentImageMetrics {
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) {
            return DocumentImageMetrics(meanLuma = 200f, lumaStdDev = 55f, shadowGradient = 6f, colorfulRatio = 0.05f)
        }
        val step = max(1, min(w, h) / 36)
        var sum = 0.0
        var sumSq = 0.0
        var count = 0
        var colorfulCount = 0
        var centerSum = 0.0
        var centerCount = 0
        var borderSum = 0.0
        var borderCount = 0

        val centerLeft = w * 0.25f
        val centerRight = w * 0.75f
        val centerTop = h * 0.25f
        val centerBottom = h * 0.75f

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = source.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                val luma = 0.299 * r + 0.587 * g + 0.114 * b
                sum += luma
                sumSq += luma * luma
                count++

                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                if (maxC - minC >= 28 && maxC >= 45) {
                    colorfulCount++
                }

                if (x >= centerLeft && x <= centerRight && y >= centerTop && y <= centerBottom) {
                    centerSum += luma
                    centerCount++
                } else {
                    borderSum += luma
                    borderCount++
                }
                x += step
            }
            y += step
        }
        if (count == 0) {
            return DocumentImageMetrics(meanLuma = 200f, lumaStdDev = 55f, shadowGradient = 6f, colorfulRatio = 0.05f)
        }
        val mean = (sum / count).toFloat()
        val variance = ((sumSq / count) - (mean.toDouble() * mean.toDouble())).coerceAtLeast(0.0)
        val stdDev = sqrt(variance).toFloat()
        val centerMean = if (centerCount > 0) (centerSum / centerCount).toFloat() else mean
        val borderMean = if (borderCount > 0) (borderSum / borderCount).toFloat() else mean
        val shadowGradient = abs(centerMean - borderMean)
        val colorfulRatio = colorfulCount.toFloat() / count.toFloat()
        return DocumentImageMetrics(
            meanLuma = mean,
            lumaStdDev = stdDev,
            shadowGradient = shadowGradient,
            colorfulRatio = colorfulRatio
        )
    }

    /**
     * Mild 3x3 luminance-preserving box smoothing to suppress low-light ISO speckles before binarizing.
     */
    private fun smoothGrayForLowLight(gray: IntArray, w: Int, h: Int): IntArray {
        if (w < 4 || h < 4) return gray
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            val rowOff = y * w
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var sum = 0
                var cnt = 0
                for (ny in y0..y1) {
                    val nr = ny * w
                    for (nx in x0..x1) {
                        sum += gray[nr + nx]
                        cnt++
                    }
                }
                // Weighted blend keeps crisp letter edges while calming single-pixel sensor grain
                out[rowOff + x] = (gray[rowOff + x] * 2 + (sum / max(1, cnt))) / 3
            }
        }
        return out
    }

    /**
     * Low-light adaptive Sauvola binarization using integral mean & variance images.
     * Flattens uneven shadow falloff first, suppresses ISO grain, then applies Sauvola thresholding
     * so dim, noisy document photos render razor-sharp black ink on crisp white paper.
     */
    private fun applyLowLightSauvolaThreshold(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        thresholdBias: Float = 0f
    ): Bitmap {
        val balanced = if (!alreadyShadowCleaned && source.width >= 32 && source.height >= 32) {
            removeShadowsAndCreases(source)
        } else {
            source
        }
        return try {
            val w = balanced.width
            val h = balanced.height
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)

            val rawGray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }
            val gray = smoothGrayForLowLight(rawGray, w, h)

            val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
            val radius = max(14, min(w, h) / 22)
            val inkCeiling = 210 + (bias * 40f).roundToInt()
            forEachLocalGrayStats(gray, w, h, radius) { idx, g, mean, stdDev ->
                val thresh = (computeSauvolaThreshold(localMean = mean, localStdDev = stdDev, k = 0.24f) + bias * 55f)
                    .coerceIn(15f, 240f)
                // Ignore flat featureless noise patches where stdDev is tiny
                val isInk = stdDev > 6.5f && g < thresh && g < inkCeiling
                pixels[idx] = if (isInk) Color.rgb(12, 16, 22) else Color.WHITE
            }

            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } finally {
            if (balanced !== source) balanced.recycle()
        }
    }

    /**
     * Low-light color enhancement: flattens dark lighting gradients, applies an adaptive shadow-lifting
     * gamma curve that preserves ink and colored stamps, and finishes with gentle unsharp clarity.
     */
    private fun applyNightEnhanceColor(source: Bitmap, alreadyShadowCleaned: Boolean): Bitmap {
        val balanced = if (!alreadyShadowCleaned && source.width >= 32 && source.height >= 32) {
            removeShadowsAndCreases(source)
        } else {
            source
        }
        val lifted = try {
            val w = balanced.width
            val h = balanced.height
            val meanLuma = measureMeanLuminance(balanced)
            val gamma = computeLowLightGamma(meanLuma)
            val lut = IntArray(256) { v ->
                val norm = (v / 255.0)
                val curved = Math.pow(norm, gamma.toDouble()).toFloat()
                // Soft highlight-preserving S-contrast
                val polished = (curved * 0.85f) + (curved * curved * (3f - 2f * curved) * 0.15f)
                (polished * 255f).roundToInt().coerceIn(0, 255)
            }
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) {
                val p = pixels[i]
                pixels[i] = Color.rgb(
                    lut[Color.red(p)],
                    lut[Color.green(p)],
                    lut[Color.blue(p)]
                )
            }
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } finally {
            if (balanced !== source) balanced.recycle()
        }
        if (lifted.width < 32 || lifted.height < 32) return lifted
        return try {
            applyGentleTextSharpening(lifted, amount = 0.34f)
        } finally {
            lifted.recycle()
        }
    }

    /**
     * Pure-Kotlin pixel enhancer for Whiteboard / presentation captures:
     * neutralizes glossy glare and background cast into clean white while boosting colored
     * dry-erase marker strokes so blue, red, and green ink stay crisp and saturated.
     */
    fun computeWhiteboardPixel(
        r: Int,
        g: Int,
        b: Int,
        localMean: Float,
        localStdDev: Float
    ): Triple<Int, Int, Int> {
        val rf = r.coerceIn(0, 255).toFloat()
        val gf = g.coerceIn(0, 255).toFloat()
        val bf = b.coerceIn(0, 255).toFloat()
        val luma = 0.299f * rf + 0.587f * gf + 0.114f * bf
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val chroma = maxC - minC

        val bgRef = localMean.coerceIn(110f, 255f)
        val isNeutralBackground = chroma < 24f && (luma >= bgRef * 0.87f || (localStdDev < 8f && luma >= bgRef * 0.80f))
        if (isNeutralBackground) {
            return Triple(255, 255, 255)
        }

        // Lift bright paper-like cast slightly while boosting saturated marker strokes
        val satBoost = if (chroma >= 18f) 1.48f else 1.0f
        val contrast = 1.28f
        fun boostChannel(c: Float): Int {
            val saturated = luma + (c - luma) * satBoost
            val stretched = (saturated - bgRef * 0.90f) * contrast + 242f
            return if (chroma >= 18f) {
                (saturated * 0.68f + stretched * 0.32f).roundToInt().coerceIn(0, 255)
            } else {
                // Dark dry-erase black marker -> crisp deep charcoal
                val t = ((luma - bgRef * 0.35f) / max(1f, bgRef * 0.52f)).coerceIn(0f, 1f)
                (14f + t * t * 238f).roundToInt().coerceIn(10, 255)
            }
        }
        return Triple(boostChannel(rf), boostChannel(gf), boostChannel(bf))
    }

    /**
     * Pure-Kotlin pixel classifier optimized for OCR accuracy on tiny, faded, or dense print.
     * Combines tight Sauvola local thresholding with anti-aliased edge ramp and background whitening.
     */
    fun computeOcrUltraLuma(
        luma: Int,
        localMean: Float,
        localStdDev: Float,
        thresholdBias: Float = 0f
    ): Int {
        val g = luma.coerceIn(0, 255).toFloat()
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        // Aggressive background cleanup keeps OCR engines free from paper texture noise
        if (localStdDev < 5.5f && g > localMean * (0.82f - bias * 0.20f) && g > 92f) {
            return 255
        }
        val sauvola = computeSauvolaThreshold(localMean = localMean, localStdDev = localStdDev, k = 0.20f)
        val effThreshold = (sauvola + bias * 58f).coerceIn(32f, 236f)
        val softBand = (localStdDev * 0.22f).coerceIn(3.5f, 10f)
        val whiteCutoff = (effThreshold + softBand * 0.40f).coerceAtMost(248f)
        val blackCutoff = (effThreshold - softBand * 0.65f).coerceAtLeast(4f)
        if (g >= whiteCutoff) return 255
        if (g <= blackCutoff) return 0
        val t = ((g - blackCutoff) / max(1f, whiteCutoff - blackCutoff)).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        return (smooth * 255f).roundToInt().coerceIn(0, 255)
    }

    /**
     * Pure-Kotlin toner-saving Eco Print transfer:
     * forces background to pure white (0% ink), suppresses light stains/halftones, and converts
     * solid heavy ink strokes into legible medium-dark charcoal to reduce printer toner usage.
     */
    fun computeEcoPrintLuma(
        luma: Int,
        localMean: Float,
        localStdDev: Float,
        thresholdBias: Float = 0f
    ): Int {
        val g = luma.coerceIn(0, 255).toFloat()
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        // Aggressively bleach off-white/gray regions to pure white to waste zero ink
        if (localStdDev < 7.0f && g > localMean * (0.76f - bias * 0.22f) && g > 80f) {
            return 255
        }
        val cutoff = (localMean * (0.83f + bias * 0.22f)).coerceIn(48f, 230f)
        if (g >= cutoff) return 255
        // Cap darkest ink at ~32% gray (charcoal 78..96) to cut heavy solid toner coverage
        val inkFloor = if (localStdDev < 12f) 118f else 74f
        val norm = (g / max(1f, cutoff)).coerceIn(0f, 1f)
        return (inkFloor + norm * (215f - inkFloor)).roundToInt().coerceIn(72, 255)
    }

    private fun applyWhiteboardPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyAutoMagicColor(source, strength = 1.18f)
        val effectiveStrength = max(0.82f, shadowStrength)
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        val out = try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }
            val radius = max(14, min(w, h) / 20)
            forEachLocalGrayStats(gray, w, h, radius) { idx, _, mean, stdDev ->
                val p = pixels[idx]
                val (nr, ng, nb) = computeWhiteboardPixel(
                    r = Color.red(p),
                    g = Color.green(p),
                    b = Color.blue(p),
                    localMean = mean,
                    localStdDev = stdDev
                )
                pixels[idx] = Color.rgb(nr, ng, nb)
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
        if (w < 32 || h < 32) return out
        return try {
            applyGentleTextSharpening(out, amount = 0.30f)
        } finally {
            out.recycle()
        }
    }

    private fun applyOcrUltraPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyAdaptiveThresholdBw(source, highContrast = true, thresholdBias = thresholdBias)
        val effectiveStrength = max(0.88f, shadowStrength)
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        val crisp = try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }
            val radius = max(10, min(w, h) / 28)
            forEachLocalGrayStats(gray, w, h, radius) { idx, luma, mean, stdDev ->
                val px = computeOcrUltraLuma(
                    luma = luma,
                    localMean = mean,
                    localStdDev = stdDev,
                    thresholdBias = thresholdBias
                )
                pixels[idx] = Color.rgb(px, px, px)
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
        if (w < 32 || h < 32) return crisp
        return try {
            applyGentleTextSharpening(crisp, amount = 0.42f)
        } finally {
            crisp.recycle()
        }
    }

    private fun applyEcoPrintPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyGrayscaleDocument(source, thresholdBias = thresholdBias)
        val effectiveStrength = max(0.85f, shadowStrength)
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        return try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }
            val radius = max(12, min(w, h) / 24)
            forEachLocalGrayStats(gray, w, h, radius) { idx, luma, mean, stdDev ->
                val px = computeEcoPrintLuma(
                    luma = luma,
                    localMean = mean,
                    localStdDev = stdDev,
                    thresholdBias = thresholdBias
                )
                pixels[idx] = Color.rgb(px, px, px)
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
    }

    /**
     * Pure-Kotlin color-preserving Ink Pop transfer:
     * snaps neutral uneven paper background to pure white while selectively deepening
     * colored pen ink, signatures, stamps, and dark text strokes for high legibility.
     */
    fun computeInkPopPixel(
        r: Int,
        g: Int,
        b: Int,
        localMean: Float,
        localStdDev: Float,
        thresholdBias: Float = 0f
    ): Triple<Int, Int, Int> {
        val rf = r.coerceIn(0, 255).toFloat()
        val gf = g.coerceIn(0, 255).toFloat()
        val bf = b.coerceIn(0, 255).toFloat()
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        val luma = 0.299f * rf + 0.587f * gf + 0.114f * bf
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val chroma = maxC - minC

        // Neutral bright paper background snaps to clean pure white
        val paperCutoff = (localMean * (0.88f + bias * 0.18f)).coerceIn(96f, 236f)
        if (chroma < 26f && luma >= paperCutoff && localStdDev < 18f) {
            return Triple(255, 255, 255)
        }

        // Preserve & boost chromatic pen/stamp ink while deepening stroke density
        if (chroma >= 24f) {
            val boost = 1.48f
            val depth = (0.86f - bias * 0.25f).coerceIn(0.68f, 1.0f)
            val nr = ((luma + (rf - luma) * boost) * depth).roundToInt().coerceIn(0, 255)
            val ng = ((luma + (gf - luma) * boost) * depth).roundToInt().coerceIn(0, 255)
            val nb = ((luma + (bf - luma) * boost) * depth).roundToInt().coerceIn(0, 255)
            return Triple(nr, ng, nb)
        }

        // Crisp dark ink curve for black/gray text strokes
        val whiteEdge = (localMean * (0.91f + bias * 0.16f)).coerceIn(110f, 244f)
        val blackEdge = (whiteEdge * 0.42f).coerceAtLeast(18f)
        val t = ((luma - blackEdge) / max(1f, whiteEdge - blackEdge)).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        val out = (smooth * 255f).roundToInt().coerceIn(0, 255)
        return Triple(out, out, out)
    }

    /**
     * Pure-Kotlin Archival Sepia transfer:
     * produces warm cream paper tones with deep espresso-brown ink for glare-free long reading.
     */
    fun computeSepiaArchivePixel(
        luma: Int,
        localMean: Float,
        localStdDev: Float,
        thresholdBias: Float = 0f
    ): Triple<Int, Int, Int> {
        val g = luma.coerceIn(0, 255).toFloat()
        val bias = thresholdBias.coerceIn(-0.25f, 0.25f)
        val paperWhite = (localMean * (0.92f + bias * 0.16f)).coerceIn(108f, 240f)
        val inkFloor = (paperWhite * 0.34f).coerceAtLeast(10f)
        val norm = if (localStdDev < 6.5f && g >= paperWhite * 0.90f) {
            1f
        } else {
            val t = ((g - inkFloor) / max(1f, paperWhite - inkFloor)).coerceIn(0f, 1f)
            t * t * (3f - 2f * t)
        }
        // Dark espresso ink (42, 31, 22) -> warm archival parchment (246, 236, 214)
        val rOut = (42f + norm * (246f - 42f)).roundToInt().coerceIn(0, 255)
        val gOut = (31f + norm * (236f - 31f)).roundToInt().coerceIn(0, 255)
        val bOut = (22f + norm * (214f - 22f)).roundToInt().coerceIn(0, 255)
        return Triple(rOut, gOut, bOut)
    }

    private fun applyInkPopPreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyAutoMagicColor(source, strength = 1.25f)
        val effectiveStrength = max(0.84f, shadowStrength)
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        val out = try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }
            val radius = max(12, min(w, h) / 24)
            forEachLocalGrayStats(gray, w, h, radius) { idx, _, mean, stdDev ->
                val p = pixels[idx]
                val (nr, ng, nb) = computeInkPopPixel(
                    r = Color.red(p),
                    g = Color.green(p),
                    b = Color.blue(p),
                    localMean = mean,
                    localStdDev = stdDev,
                    thresholdBias = thresholdBias
                )
                pixels[idx] = Color.rgb(nr, ng, nb)
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
        if (w < 32 || h < 32) return out
        return try {
            applyGentleTextSharpening(out, amount = 0.34f)
        } finally {
            out.recycle()
        }
    }

    private fun applySepiaArchivePreset(
        source: Bitmap,
        alreadyShadowCleaned: Boolean,
        shadowStrength: Float = 1f,
        thresholdBias: Float = 0f
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) return applyGrayscaleDocument(source, thresholdBias = thresholdBias)
        val effectiveStrength = max(0.75f, shadowStrength)
        val balanced = if (!alreadyShadowCleaned && w >= 16 && h >= 16) {
            removeShadowsAndCreases(source, strength = effectiveStrength)
        } else {
            source
        }
        return try {
            val pixels = IntArray(w * h)
            balanced.getPixels(pixels, 0, w, 0, 0, w, h)
            val gray = IntArray(w * h) { i ->
                val p = pixels[i]
                (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            }
            val radius = max(14, min(w, h) / 22)
            forEachLocalGrayStats(gray, w, h, radius) { idx, luma, mean, stdDev ->
                val (nr, ng, nb) = computeSepiaArchivePixel(
                    luma = luma,
                    localMean = mean,
                    localStdDev = stdDev,
                    thresholdBias = thresholdBias
                )
                pixels[idx] = Color.rgb(nr, ng, nb)
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } finally {
            if (balanced !== source) balanced.recycle()
        }
    }

    /**
     * Zero-allocation integral-image pass providing exact local window mean and standard
     * deviation for every pixel in [gray]. Shared across all adaptive document filters.
     */
    private inline fun forEachLocalGrayStats(
        gray: IntArray,
        w: Int,
        h: Int,
        radius: Int,
        block: (idx: Int, luma: Int, mean: Float, stdDev: Float) -> Unit
    ) {
        val size = w * h
        val integral = LongArray(size)
        val integralSq = DoubleArray(size)
        for (y in 0 until h) {
            var rowSum = 0L
            var rowSqSum = 0.0
            val rowOff = y * w
            for (x in 0 until w) {
                val g = gray[rowOff + x]
                rowSum += g
                rowSqSum += g.toDouble() * g.toDouble()
                val up = if (y > 0) integral[rowOff - w + x] else 0L
                val upSq = if (y > 0) integralSq[rowOff - w + x] else 0.0
                integral[rowOff + x] = rowSum + up
                integralSq[rowOff + x] = rowSqSum + upSq
            }
        }
        val safeRadius = radius.coerceAtLeast(1)
        for (y in 0 until h) {
            val y1 = max(0, y - safeRadius)
            val y2 = min(h - 1, y + safeRadius)
            val rowOff = y * w
            for (x in 0 until w) {
                val x1 = max(0, x - safeRadius)
                val x2 = min(w - 1, x + safeRadius)
                val count = ((x2 - x1 + 1) * (y2 - y1 + 1)).toDouble()

                val a = integral[y2 * w + x2]
                val b = if (y1 > 0) integral[(y1 - 1) * w + x2] else 0L
                val c = if (x1 > 0) integral[y2 * w + (x1 - 1)] else 0L
                val d = if (y1 > 0 && x1 > 0) integral[(y1 - 1) * w + (x1 - 1)] else 0L
                val mean = (a - b - c + d).toDouble() / count

                val aSq = integralSq[y2 * w + x2]
                val bSq = if (y1 > 0) integralSq[(y1 - 1) * w + x2] else 0.0
                val cSq = if (x1 > 0) integralSq[y2 * w + (x1 - 1)] else 0.0
                val dSq = if (y1 > 0 && x1 > 0) integralSq[(y1 - 1) * w + (x1 - 1)] else 0.0
                val variance = ((aSq - bSq - cSq + dSq) / count - mean * mean).coerceAtLeast(0.0)
                val stdDev = kotlin.math.sqrt(variance).toFloat()

                val idx = rowOff + x
                block(idx, gray[idx], mean.toFloat(), stdDev)
            }
        }
    }

    data class EraserStrokePoint(val x: Float, val y: Float)

    data class EraserStroke(
        val points: List<EraserStrokePoint>,
        val radiusFraction: Float = 0.045f,
        val pureWhite: Boolean = false
    )

    /**
     * Pure-Kotlin helper that estimates the underlying paper color from surrounding border samples
     * by picking the 75th-percentile bright sample so ink smudges or dark fingers do not darken the fill.
     */
    fun computePaperSampleColor(samples: List<Triple<Int, Int, Int>>): Triple<Int, Int, Int> {
        if (samples.isEmpty()) return Triple(255, 255, 255)
        val sorted = samples.sortedBy { (r, g, b) ->
            0.299f * r + 0.587f * g + 0.114f * b
        }
        val idx = ((sorted.size - 1) * 0.75f).roundToInt().coerceIn(0, sorted.lastIndex)
        val pick = sorted[idx]
        return Triple(
            pick.first.coerceIn(0, 255),
            pick.second.coerceIn(0, 255),
            pick.third.coerceIn(0, 255)
        )
    }

    /**
     * Applies soft radial feathered touch-up brush strokes to remove fingers, coffee stains,
     * punch holes, or crease shadows offline. Each stroke samples the surrounding paper tone
     * so erased patches blend smoothly into the page.
     */
    fun applyTouchUpEraserStrokes(
        source: Bitmap,
        strokes: List<EraserStroke>
    ): Bitmap {
        if (strokes.isEmpty()) return source.copy(Bitmap.Config.ARGB_8888, false)
        val w = source.width
        val h = source.height
        if (w < 4 || h < 4) return source.copy(Bitmap.Config.ARGB_8888, false)

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val minDim = min(w, h).toFloat()

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val brushRadius = (stroke.radiusFraction.coerceIn(0.015f, 0.14f) * minDim).coerceAtLeast(3f)
            val fillColor = if (stroke.pureWhite) {
                Triple(255, 255, 255)
            } else {
                // Sample a ring outside the stroke bounding box to find surrounding paper color
                val minX = stroke.points.minOf { it.x.coerceIn(0f, 1f) } * (w - 1)
                val maxX = stroke.points.maxOf { it.x.coerceIn(0f, 1f) } * (w - 1)
                val minY = stroke.points.minOf { it.y.coerceIn(0f, 1f) } * (h - 1)
                val maxY = stroke.points.maxOf { it.y.coerceIn(0f, 1f) } * (h - 1)
                val pad = brushRadius * 1.45f
                val sLeft = (minX - pad).roundToInt().coerceIn(0, w - 1)
                val sRight = (maxX + pad).roundToInt().coerceIn(0, w - 1)
                val sTop = (minY - pad).roundToInt().coerceIn(0, h - 1)
                val sBottom = (maxY + pad).roundToInt().coerceIn(0, h - 1)
                val step = max(1, (brushRadius / 2f).roundToInt())
                val samples = ArrayList<Triple<Int, Int, Int>>(64)
                var sx = sLeft
                while (sx <= sRight) {
                    val pTop = pixels[sTop * w + sx]
                    val pBot = pixels[sBottom * w + sx]
                    samples.add(Triple(Color.red(pTop), Color.green(pTop), Color.blue(pTop)))
                    samples.add(Triple(Color.red(pBot), Color.green(pBot), Color.blue(pBot)))
                    sx += step
                }
                var sy = sTop
                while (sy <= sBottom) {
                    val pL = pixels[sy * w + sLeft]
                    val pR = pixels[sy * w + sRight]
                    samples.add(Triple(Color.red(pL), Color.green(pL), Color.blue(pL)))
                    samples.add(Triple(Color.red(pR), Color.green(pR), Color.blue(pR)))
                    sy += step
                }
                computePaperSampleColor(samples)
            }

            val fr = fillColor.first.toFloat()
            val fg = fillColor.second.toFloat()
            val fb = fillColor.third.toFloat()
            val innerR = brushRadius * 0.62f
            val rSq = brushRadius * brushRadius
            val innerSq = innerR * innerR

            fun stampAt(cx: Float, cy: Float) {
                val x1 = (cx - brushRadius).toInt().coerceIn(0, w - 1)
                val x2 = (cx + brushRadius).toInt().coerceIn(0, w - 1)
                val y1 = (cy - brushRadius).toInt().coerceIn(0, h - 1)
                val y2 = (cy + brushRadius).toInt().coerceIn(0, h - 1)
                for (y in y1..y2) {
                    val dy = y - cy
                    val dy2 = dy * dy
                    val rowOff = y * w
                    for (x in x1..x2) {
                        val dx = x - cx
                        val distSq = dx * dx + dy2
                        if (distSq > rSq) continue
                        val alpha = if (distSq <= innerSq) {
                            1f
                        } else {
                            val dist = kotlin.math.sqrt(distSq)
                            val t = ((brushRadius - dist) / max(1f, brushRadius - innerR)).coerceIn(0f, 1f)
                            t * t * (3f - 2f * t)
                        }
                        val idx = rowOff + x
                        val cur = pixels[idx]
                        val nr = (Color.red(cur) * (1f - alpha) + fr * alpha).roundToInt().coerceIn(0, 255)
                        val ng = (Color.green(cur) * (1f - alpha) + fg * alpha).roundToInt().coerceIn(0, 255)
                        val nb = (Color.blue(cur) * (1f - alpha) + fb * alpha).roundToInt().coerceIn(0, 255)
                        pixels[idx] = Color.rgb(nr, ng, nb)
                    }
                }
            }

            val pts = stroke.points
            if (pts.size == 1) {
                stampAt(pts[0].x.coerceIn(0f, 1f) * (w - 1), pts[0].y.coerceIn(0f, 1f) * (h - 1))
            } else {
                val spacing = max(2f, brushRadius * 0.28f)
                for (i in 0 until pts.lastIndex) {
                    val x0 = pts[i].x.coerceIn(0f, 1f) * (w - 1)
                    val y0 = pts[i].y.coerceIn(0f, 1f) * (h - 1)
                    val x1 = pts[i + 1].x.coerceIn(0f, 1f) * (w - 1)
                    val y1 = pts[i + 1].y.coerceIn(0f, 1f) * (h - 1)
                    val dist = kotlin.math.hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat()
                    val steps = max(1, (dist / spacing).roundToInt())
                    for (s in 0..steps) {
                        val t = s.toFloat() / steps.toFloat()
                        stampAt(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
                    }
                }
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun saveBitmapAsJpeg(
        bitmap: Bitmap,
        directory: File,
        prefix: String = "scan",
        quality: Int = 95
    ): File {
        directory.mkdirs()
        val file = File(directory, "${prefix}_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 100), out)
        }
        return file
    }

    fun calculateFolderSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.1f MB", mb)
    }

    fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            File(path).delete()
        } catch (e: Exception) {
            Log.w("DocumentImageProcessor", "Failed to delete file safely: $path", e)
        }
    }
}

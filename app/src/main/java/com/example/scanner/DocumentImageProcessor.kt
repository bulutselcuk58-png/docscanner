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

    fun loadBitmapFromUri(context: Context, uri: Uri, maxDimPx: Int = 2200): Bitmap? {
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
        } catch (_: Exception) {
            null
        }
    }

    fun loadBitmapFromFile(path: String, maxDimPx: Int = 2200): Bitmap? {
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
        } catch (_: Exception) {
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
        } catch (_: Exception) {
            0
        }
    }

    private fun readExifRotationFromFile(path: String): Int {
        return try {
            val exif = ExifInterface(path)
            exifOrientationToDegrees(
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            )
        } catch (_: Exception) {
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
        while (largest / sample > maxDim * 1.4f) {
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
     * Performs a real 4-point perspective warp (homography) using Android Matrix.setPolyToPoly.
     */
    fun warpPerspective(
        source: Bitmap,
        quad: DocumentQuad,
        maxOutputDimPx: Int = 2200
    ): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val q = quad.coerceInBounds()

        val tlx = q.topLeft.x * w; val tly = q.topLeft.y * h
        val trx = q.topRight.x * w; val tryY = q.topRight.y * h
        val brx = q.bottomRight.x * w; val bry = q.bottomRight.y * h
        val blx = q.bottomLeft.x * w; val bly = q.bottomLeft.y * h

        val topWidth = hypot(trx - tlx, tryY - tly)
        val bottomWidth = hypot(brx - blx, bry - bly)
        val leftHeight = hypot(blx - tlx, bly - tly)
        val rightHeight = hypot(brx - trx, bry - tryY)

        var outW = max(topWidth, bottomWidth).roundToInt().coerceAtLeast(120)
        var outH = max(leftHeight, rightHeight).roundToInt().coerceAtLeast(120)

        val largest = max(outW, outH)
        if (largest > maxOutputDimPx) {
            val scale = maxOutputDimPx.toFloat() / largest.toFloat()
            outW = (outW * scale).roundToInt().coerceAtLeast(120)
            outH = (outH * scale).roundToInt().coerceAtLeast(120)
        }

        val src = floatArrayOf(tlx, tly, trx, tryY, brx, bry, blx, bly)
        val dst = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())

        val matrix = Matrix()
        val mapped = matrix.setPolyToPoly(src, 0, dst, 0, 4)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (mapped) {
            canvas.drawBitmap(source, matrix, paint)
        } else {
            // Fallback safe bounding-box crop if degenerate quad is provided
            val minX = min(min(tlx, trx), min(blx, brx)).roundToInt().coerceIn(0, source.width - 1)
            val minY = min(min(tly, tryY), min(bly, bry)).roundToInt().coerceIn(0, source.height - 1)
            val maxX = max(max(tlx, trx), max(blx, brx)).roundToInt().coerceIn(minX + 1, source.width)
            val maxY = max(max(tly, tryY), max(bly, bry)).roundToInt().coerceIn(minY + 1, source.height)
            return Bitmap.createBitmap(source, minX, minY, maxX - minX, maxY - minY)
        }
        return output
    }

    /**
     * Applies realistic document enhancement filters (Auto Magic Color, Vivid,
     * adaptive Bradley-Roth B&W, Grayscale, Brighten) plus fine brightness/contrast tuning.
     */
    fun applyFilter(
        source: Bitmap,
        filter: ScanFilter,
        brightness: Float = 0f, // -0.5f..0.5f
        contrast: Float = 1f,   // 0.5f..1.8f
        cleanShadows: Boolean = false
    ): Bitmap {
        val normalizedSource = if (cleanShadows) {
            removeShadowsAndCreases(source)
        } else {
            source
        }

        val base = try {
            when (filter) {
                ScanFilter.ORIGINAL -> copyBitmap(normalizedSource)
                ScanFilter.AUTO -> applyAutoMagicColor(normalizedSource, strength = 0.85f)
                ScanFilter.VIVID -> applyAutoMagicColor(normalizedSource, strength = 1.25f)
                ScanFilter.BW -> applyAdaptiveThresholdBw(normalizedSource)
                ScanFilter.GRAY -> applyGrayscaleDocument(normalizedSource)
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
     * Estimates text-line skew angle (-5.5°..+5.5°) via horizontal projection variance
     * and rotates the document smoothly against white paper background if skew >= 0.4°.
     */
    fun autoDeskewBitmap(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 64 || h < 64) return copyBitmap(source)

        val scale = min(1f, 260f / max(w, h).toFloat())
        val dw = (w * scale).roundToInt().coerceIn(48, w)
        val dh = (h * scale).roundToInt().coerceIn(48, h)
        val small = if (dw == w && dh == h) source else Bitmap.createScaledBitmap(source, dw, dh, true)
        val smallPixels = IntArray(dw * dh)
        small.getPixels(smallPixels, 0, dw, 0, 0, dw, dh)
        if (small !== source) small.recycle()

        var lumaSum = 0L
        val luma = IntArray(dw * dh) { i ->
            val p = smallPixels[i]
            val g = (Color.red(p) * 77 + Color.green(p) * 150 + Color.blue(p) * 29) shr 8
            lumaSum += g
            g
        }
        val meanLuma = (lumaSum / luma.size.coerceAtLeast(1)).toInt()
        val inkThresh = (meanLuma - 26).coerceIn(45, 190)
        // Collect downsampled dark ink coordinates inside central 82% to ignore border artifacts
        val xMargin = dw / 11
        val yMargin = dh / 11
        val xs = FloatArray(dw * dh)
        val ys = FloatArray(dw * dh)
        var ptCount = 0
        val cx = dw / 2f
        val cy = dh / 2f
        for (y in yMargin until (dh - yMargin) step 2) {
            val rowOff = y * dw
            for (x in xMargin until (dw - xMargin) step 2) {
                if (luma[rowOff + x] < inkThresh) {
                    xs[ptCount] = x - cx
                    ys[ptCount] = y - cy
                    ptCount++
                }
            }
        }
        if (ptCount < 35) return copyBitmap(source)

        fun scoreAngle(deg: Float): Double {
            val rad = Math.toRadians(deg.toDouble())
            val s = sin(rad).toFloat()
            val c = cos(rad).toFloat()
            val bins = IntArray(dh)
            for (i in 0 until ptCount) {
                val ry = (xs[i] * s + ys[i] * c + cy).roundToInt()
                if (ry in 0 until dh) bins[ry]++
            }
            var sqSum = 0.0
            for (b in bins) {
                sqSum += b.toDouble() * b.toDouble()
            }
            return sqSum
        }

        var bestAngle = 0f
        var bestScore = scoreAngle(0f)
        var angle = -5.5f
        while (angle <= 5.51f) {
            val s = scoreAngle(angle)
            if (s > bestScore) {
                bestScore = s
                bestAngle = angle
            }
            angle += 0.5f
        }
        val fineStart = (bestAngle - 0.6f).coerceAtLeast(-6f)
        val fineEnd = (bestAngle + 0.6f).coerceAtMost(6f)
        var fine = fineStart
        while (fine <= fineEnd + 0.01f) {
            val s = scoreAngle(fine)
            if (s > bestScore) {
                bestScore = s
                bestAngle = fine
            }
            fine += 0.2f
        }

        if (abs(bestAngle) < 0.4f) {
            return copyBitmap(source)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val matrix = Matrix().apply {
            postRotate(bestAngle, w / 2f, h / 2f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return out
    }

    /**
     * Subtle high-pass unsharp filter so small scanned letters stay crisp after warping.
     */
    fun applyGentleTextSharpening(source: Bitmap, amount: Float = 0.28f): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 12 || h < 12 || amount <= 0.01f) return copyBitmap(source)

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val outPixels = pixels.copyOf()

        for (y in 1 until h - 1) {
            val row = y * w
            val prev = row - w
            val next = row + w
            for (x in 1 until w - 1) {
                val c = pixels[row + x]
                val u = pixels[prev + x]
                val d = pixels[next + x]
                val l = pixels[row + x - 1]
                val r = pixels[row + x + 1]

                val cr = Color.red(c); val cg = Color.green(c); val cb = Color.blue(c)
                val avgR = (Color.red(u) + Color.red(d) + Color.red(l) + Color.red(r)) * 0.25f
                val avgG = (Color.green(u) + Color.green(d) + Color.green(l) + Color.green(r)) * 0.25f
                val avgB = (Color.blue(u) + Color.blue(d) + Color.blue(l) + Color.blue(r)) * 0.25f

                val nr = (cr + (cr - avgR) * amount).roundToInt().coerceIn(0, 255)
                val ng = (cg + (cg - avgG) * amount).roundToInt().coerceIn(0, 255)
                val nb = (cb + (cb - avgB) * amount).roundToInt().coerceIn(0, 255)
                outPixels[row + x] = Color.rgb(nr, ng, nb)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * One-tap on-device scan cleanup: straightens skew and gently sharpens ink edges
     * so shadow normalization + Auto Magic Color deliver crisp, flat pages.
     */
    fun oneTapFixPerspectiveAndShadows(source: Bitmap): Bitmap {
        val deskewed = autoDeskewBitmap(source)
        val sharpened = try {
            applyGentleTextSharpening(deskewed, amount = 0.26f)
        } finally {
            if (deskewed !== source) deskewed.recycle()
        }
        return sharpened
    }

    /**
     * Removes uneven lighting, hand/camera shadows, and paper fold creases on-device
     * by estimating a smooth morphological background illumination surface and normalizing
     * each pixel against its local paper brightness.
     */
    fun removeShadowsAndCreases(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 16 || h < 16) return copyBitmap(source)

        // Downscale to coarse illumination grid (~180px max side) for fast background estimation
        val scale = min(1f, 180f / max(w, h).toFloat())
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

        // Separable morphological dilation (local max) bridges over dark ink & narrow fold lines
        val dilRadius = max(5, min(dw, dh) / 16)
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

        // Smooth the illumination surface with a 2-pass separable box blur so transitions are silky
        val blurRadius = max(4, dilRadius / 2)
        smoothChannelInPlace(bgR, dw, dh, blurRadius)
        smoothChannelInPlace(bgG, dw, dh, blurRadius)
        smoothChannelInPlace(bgB, dw, dh, blurRadius)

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

                val p = pixels[rowOff + x]
                val nr = ((Color.red(p) * 246f) / estR).roundToInt().coerceIn(0, 255)
                val ng = ((Color.green(p) * 246f) / estG).roundToInt().coerceIn(0, 255)
                val nb = ((Color.blue(p) * 246f) / estB).roundToInt().coerceIn(0, 255)
                pixels[rowOff + x] = Color.rgb(nr, ng, nb)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun smoothChannelInPlace(data: IntArray, w: Int, h: Int, radius: Int) {
        val temp = IntArray(w * h)
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                var sum = 0
                var cnt = 0
                val xStart = max(0, x - radius)
                val xEnd = min(w - 1, x + radius)
                for (nx in xStart..xEnd) {
                    sum += data[rowOff + nx]
                    cnt++
                }
                temp[rowOff + x] = sum / max(1, cnt)
            }
        }
        for (x in 0 until w) {
            for (y in 0 until h) {
                var sum = 0
                var cnt = 0
                val yStart = max(0, y - radius)
                val yEnd = min(h - 1, y + radius)
                for (ny in yStart..yEnd) {
                    sum += temp[ny * w + x]
                    cnt++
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

    private fun applyGrayscaleDocument(source: Bitmap): Bitmap {
        val gray = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.32f
        val offset = -24f
        val enhance = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, offset,
                0f, contrast, 0f, 0f, offset,
                0f, 0f, contrast, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        gray.postConcat(enhance)
        return applyColorMatrix(source, gray)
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

        val satBoost = if (strength > 1f) 1.18f else 1.08f
        for (idx in pixels.indices) {
            val p = pixels[idx]
            val r0 = lut[Color.red(p)]
            val g0 = lut[Color.green(p)]
            val b0 = lut[Color.blue(p)]
            val l = 0.299f * r0 + 0.587f * g0 + 0.114f * b0
            // Softly brighten near-white paper pixels so shadows fade cleanly
            val paperBoost = if (l > 175f) 1f + (l - 175f) / 80f * 0.14f * strength else 1f
            val r = ((l + (r0 - l) * satBoost) * paperBoost).roundToInt().coerceIn(0, 255)
            val g = ((l + (g0 - l) * satBoost) * paperBoost).roundToInt().coerceIn(0, 255)
            val b = ((l + (b0 - l) * satBoost) * paperBoost).roundToInt().coerceIn(0, 255)
            pixels[idx] = Color.rgb(r, g, b)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Bradley-Roth integral-image local adaptive threshold for crisp shadow-free B&W documents.
     */
    private fun applyAdaptiveThresholdBw(source: Bitmap): Bitmap {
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

        val radius = max(12, min(w, h) / 28)
        val tFactor = 0.86f // Pixels < 86% of local mean become crisp dark ink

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
                pixels[rowOff + x] = if (valG < localMean * tFactor && valG < 185) {
                    Color.rgb(18, 22, 28)
                } else {
                    Color.WHITE
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    fun saveBitmapAsJpeg(
        bitmap: Bitmap,
        directory: File,
        prefix: String = "scan",
        quality: Int = 90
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
        } catch (_: Exception) {
        }
    }
}

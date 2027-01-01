// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Utilidad para cargar imágenes respetando orientación EXIF y aplicar recorte automático
 * de bordes para tarjetas de presentación subidas desde la galería.
 */
object CardAutoCropper {

    private const val MAX_DIMENSION = 1800
    private const val TARGET_CARD_ASPECT = 1.65f // Proporción típica entre ISO 85.6x54 (1.586) y 90x50 (1.8)

    fun loadOrientedBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > MAX_DIMENSION ||
            boundsOpts.outHeight / sampleSize > MAX_DIMENSION
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotation = readExifRotation(context, uri)
        if (rotation == 0) return decoded

        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated != decoded) decoded.recycle()
        return rotated
    }

    fun loadAndAutoCrop(context: Context, uri: Uri): Bitmap? {
        val bitmap = loadOrientedBitmap(context, uri) ?: return null
        val cropped = autoCropCard(bitmap)
        if (cropped != bitmap) bitmap.recycle()
        val horizontal = ensureLandscapeCard(cropped)
        if (horizontal != cropped) cropped.recycle()
        return horizontal
    }

    /**
     * Si la tarjeta recortada quedó en vertical (por ejemplo al fotografiarla en retrato),
     * la gira automáticamente 90° para que encaje en horizontal dentro de Cardeck.
     */
    private fun ensureLandscapeCard(source: Bitmap): Bitmap {
        if (source.height <= source.width * 1.12f) return source
        val matrix = Matrix().apply { postRotate(-90f) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Detecta la región principal de la tarjeta comparando contra el color promedio del borde
     * de la foto (mesa, fondo liso, etc.) en una versión reducida para velocidad.
     */
    fun autoCropCard(source: Bitmap): Bitmap {
        val srcW = source.width
        val srcH = source.height
        if (srcW < 80 || srcH < 80) return source

        val sampleScale = max(1, max(srcW, srcH) / 240)
        val w = max(24, srcW / sampleScale)
        val h = max(24, srcH / sampleScale)
        val small = Bitmap.createScaledBitmap(source, w, h, true)

        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        small.recycle()

        // Muestrear los bordes exteriores para estimar el color de fondo
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        val margin = max(2, min(w, h) / 20)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x < margin || x >= w - margin || y < margin || y >= h - margin) {
                    val p = pixels[y * w + x]
                    rSum += Color.red(p)
                    gSum += Color.green(p)
                    bSum += Color.blue(p)
                    count++
                }
            }
        }
        if (count == 0) return source

        val bgR = (rSum / count).toInt()
        val bgG = (gSum / count).toInt()
        val bgB = (bSum / count).toInt()

        // Calcular desviación del fondo para elegir umbral adaptativo
        var distSum = 0.0
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x < margin || x >= w - margin || y < margin || y >= h - margin) {
                    distSum += colorDistance(pixels[y * w + x], bgR, bgG, bgB)
                }
            }
        }
        val avgBorderDist = distSum / count
        val threshold = max(28.0, min(72.0, avgBorderDist * 1.9 + 20.0))

        // Proyección por filas y columnas de píxeles distintos al fondo
        val rowCounts = IntArray(h)
        val colCounts = IntArray(w)
        for (y in 0 until h) {
            var rowHits = 0
            val offset = y * w
            for (x in 0 until w) {
                if (colorDistance(pixels[offset + x], bgR, bgG, bgB) > threshold) {
                    rowHits++
                    colCounts[x]++
                }
            }
            rowCounts[y] = rowHits
        }

        val minRowHits = max(3, (w * 0.14f).roundToInt())
        val minColHits = max(3, (h * 0.14f).roundToInt())

        val top = rowCounts.indexOfFirst { it >= minRowHits }.takeIf { it >= 0 } ?: 0
        val bottom = rowCounts.indexOfLast { it >= minRowHits }.takeIf { it >= 0 } ?: (h - 1)
        val left = colCounts.indexOfFirst { it >= minColHits }.takeIf { it >= 0 } ?: 0
        val right = colCounts.indexOfLast { it >= minColHits }.takeIf { it >= 0 } ?: (w - 1)

        val cropW = right - left + 1
        val cropH = bottom - top + 1
        val areaRatio = (cropW.toFloat() * cropH.toFloat()) / (w * h).toFloat()

        // Validar que el recorte detectado sea razonable (ni demasiado diminuto ni casi igual al original)
        val detectedValid = areaRatio in 0.15f..0.94f && cropW > w * 0.30f && cropH > h * 0.25f

        val finalRect = if (detectedValid) {
            val padX = (srcW * 0.012f).roundToInt()
            val padY = (srcH * 0.012f).roundToInt()
            val x0 = max(0, left * sampleScale - padX)
            val y0 = max(0, top * sampleScale - padY)
            val x1 = min(srcW, (right + 1) * sampleScale + padX)
            val y1 = min(srcH, (bottom + 1) * sampleScale + padY)
            intArrayOf(x0, y0, max(1, x1 - x0), max(1, y1 - y0))
        } else {
            // Si la foto ya llena el encuadre o el fondo es muy complejo, ajustar suavemente
            // si es extremadamente alta/ancha para acercarla a proporción de tarjeta.
            val currentAspect = srcW.toFloat() / srcH.toFloat()
            if (currentAspect < 0.85f) {
                // Imagen muy vertical: recortar centrado a proporción horizontal de tarjeta
                val targetH = min(srcH, (srcW / TARGET_CARD_ASPECT).roundToInt())
                val y0 = (srcH - targetH) / 2
                intArrayOf(0, y0, srcW, targetH)
            } else {
                intArrayOf(0, 0, srcW, srcH)
            }
        }

        val x = finalRect[0]
        val y = finalRect[1]
        val cw = finalRect[2]
        val ch = finalRect[3]

        val cropped = if (x == 0 && y == 0 && cw == srcW && ch == srcH) {
            source
        } else {
            Bitmap.createBitmap(source, x, y, cw, ch)
        }

        // Si la tarjeta recortada quedó vertical (p. ej. fotografiada a lo largo con el teléfono en vertical),
        // girarla automáticamente 90° para que quede en formato horizontal de tarjeta de presentación.
        if (cropped.height > cropped.width * 1.12f) {
            val matrix = Matrix().apply { postRotate(90f) }
            val landscape = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
            if (landscape != cropped && cropped != source) {
                cropped.recycle()
            }
            return landscape
        }
        return cropped
    }

    fun extractAccentColorHex(filePath: String?): String {
        if (filePath.isNullOrBlank()) return "#0F766E"
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val bmp = BitmapFactory.decodeFile(filePath, opts) ?: return "#0F766E"
            val w = bmp.width
            val h = bmp.height
            var r = 0L
            var g = 0L
            var b = 0L
            var count = 0
            val stepX = max(1, w / 16)
            val stepY = max(1, h / 16)
            for (yy in 0 until h step stepY) {
                for (xx in 0 until w step stepX) {
                    val p = bmp.getPixel(xx, yy)
                    val rr = Color.red(p)
                    val gg = Color.green(p)
                    val bb = Color.blue(p)
                    // Ignorar blanco puro y negro puro para obtener un color representativo
                    val lum = (rr + gg + bb) / 3
                    if (lum in 28..232) {
                        r += rr
                        g += gg
                        b += bb
                        count++
                    }
                }
            }
            bmp.recycle()
            if (count == 0) "#0F766E"
            else String.format("#%02X%02X%02X", (r / count).toInt(), (g / count).toInt(), (b / count).toInt())
        }.getOrDefault("#0F766E")
    }

    private fun colorDistance(pixel: Int, r: Int, g: Int, b: Int): Double {
        val dr = Color.red(pixel) - r
        val dg = Color.green(pixel) - g
        val db = Color.blue(pixel) - b
        return sqrt((dr * dr + dg * dg + db * db).toDouble())
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }
}

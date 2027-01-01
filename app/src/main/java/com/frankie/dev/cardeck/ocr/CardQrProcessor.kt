// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ocr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.qrcode.QRCodeMultiReader
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Detector híbrido de códigos QR en tarjetas de presentación:
 * 1) Principal: Google ML Kit Barcode Scanning (lee QR estilizados como TikTok/Instagram,
 *    ojos circulares, puntos redondeados, logos incrustados y múltiples QRs lado a lado).
 * 2) Respaldo: ZXing Core (multi-reader + luminancia invertida para tarjetas oscuras).
 * 3) Generación: ZXing QRCodeWriter para reconstruir bitmaps QR nítidos.
 */
object CardQrProcessor {

    private const val MAX_DECODE_DIMENSION = 2000

    private val mlKitScanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    private val decodeHints: Map<DecodeHintType, Any> = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.CHARACTER_SET to "UTF-8",
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
    )

    suspend fun extractQrCodes(path: String?): List<String> = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext emptyList()
        val file = File(path)
        if (!file.exists()) return@withContext emptyList()

        val bitmap = decodeOrientedBitmap(path) ?: return@withContext emptyList()
        val found = LinkedHashSet<String>()
        try {
            val w = bitmap.width
            val h = bitmap.height

            // 1. Imagen completa
            scanRegionHybrid(bitmap, 0, 0, w, h, upscaleSmall = false, out = found)

            // 2. Mitades horizontales completas (clave para 2 QRs lado a lado centrados verticalmente, ej. Web + TikTok)
            if (w >= 240 && h >= 160) {
                val halfW = (w * 0.56f).roundToInt().coerceAtMost(w)
                val rightX = (w - halfW).coerceAtLeast(0)
                scanRegionHybrid(bitmap, 0, 0, halfW, h, upscaleSmall = true, out = found)
                scanRegionHybrid(bitmap, rightX, 0, w - rightX, h, upscaleSmall = true, out = found)
            }

            // 3. Cuadrantes solapados 2x2 (esquinas y laterales típicos)
            if (w >= 240 && h >= 180) {
                val halfW = (w * 0.56f).roundToInt().coerceAtMost(w)
                val halfH = (h * 0.62f).roundToInt().coerceAtMost(h)
                val rightX = (w - halfW).coerceAtLeast(0)
                val bottomY = (h - halfH).coerceAtLeast(0)

                scanRegionHybrid(bitmap, 0, 0, halfW, halfH, upscaleSmall = true, out = found)
                scanRegionHybrid(bitmap, rightX, 0, w - rightX, halfH, upscaleSmall = true, out = found)
                scanRegionHybrid(bitmap, 0, bottomY, halfW, h - bottomY, upscaleSmall = true, out = found)
                scanRegionHybrid(bitmap, rightX, bottomY, w - rightX, h - bottomY, upscaleSmall = true, out = found)
            }

            // 4. Rejilla fina 3x2 con upscale para QRs pequeños (~1.2cm en esquinas)
            if (w >= 360 && h >= 220) {
                val cellW = (w * 0.42f).roundToInt().coerceAtMost(w)
                val cellH = (h * 0.55f).roundToInt().coerceAtMost(h)
                val xs = listOf(0, ((w - cellW) / 2).coerceAtLeast(0), (w - cellW).coerceAtLeast(0)).distinct()
                val ys = listOf(0, (h - cellH).coerceAtLeast(0)).distinct()
                for (yy in ys) {
                    for (xx in xs) {
                        val cw = cellW.coerceAtMost(w - xx)
                        val ch = cellH.coerceAtMost(h - yy)
                        scanRegionHybrid(bitmap, xx, yy, cw, ch, upscaleSmall = true, out = found)
                    }
                }
            }
        } finally {
            bitmap.recycle()
        }
        found.toList()
    }

    fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(trimmed, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val darkColor = 0xFF111827.toInt()
            val lightColor = Color.WHITE
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun labelForQr(raw: String): String {
        val lower = raw.trim().lowercase()
        return when {
            lower.contains("linkedin.com") -> "LinkedIn"
            lower.contains("wa.me") || lower.contains("whatsapp.com") -> "WhatsApp"
            lower.contains("instagram.com") -> "Instagram"
            lower.contains("facebook.com") || lower.contains("fb.com") -> "Facebook"
            lower.contains("tiktok.com") || lower.contains("vm.tiktok.com") -> "TikTok"
            lower.contains("youtube.com") || lower.contains("youtu.be") -> "YouTube"
            lower.contains("x.com") || lower.contains("twitter.com") -> "X / Twitter"
            lower.startsWith("mailto:") -> "Correo"
            lower.startsWith("tel:") -> "Teléfono"
            lower.startsWith("begin:vcard") -> "vCard"
            lower.startsWith("wifi:") -> "Wi-Fi"
            lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.") -> "Enlace"
            else -> "Código QR"
        }
    }

    fun previewForQr(raw: String): String {
        val trimmed = raw.trim()
        return trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("mailto:")
            .removePrefix("tel:")
            .lineSequence()
            .firstOrNull()
            .orEmpty()
            .ifBlank { trimmed }
    }

    private fun decodeOrientedBitmap(path: String): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DECODE_DIMENSION) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
            val rotation = readExifRotation(path)
            if (rotation == 0) {
                decoded
            } else {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (rotated != decoded) decoded.recycle()
                rotated
            }
        }.getOrNull()
    }

    private fun readExifRotation(path: String): Int {
        return runCatching {
            when (ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    private suspend fun scanRegionHybrid(
        bitmap: Bitmap,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        upscaleSmall: Boolean,
        out: MutableSet<String>
    ) {
        val safeW = width.coerceAtMost(bitmap.width - x)
        val safeH = height.coerceAtMost(bitmap.height - y)
        if (safeW <= 20 || safeH <= 20) return

        val isFullBitmap = x == 0 && y == 0 && safeW == bitmap.width && safeH == bitmap.height
        val crop = if (isFullBitmap) bitmap else Bitmap.createBitmap(bitmap, x, y, safeW, safeH)
        val working = if (upscaleSmall && max(safeW, safeH) < 900) {
            val scaled = Bitmap.createScaledBitmap(crop, safeW * 2, safeH * 2, true)
            if (crop !== bitmap && scaled !== crop) crop.recycle()
            scaled
        } else {
            crop
        }

        try {
            // 1) ML Kit Barcode Scanning (soporta QR estilizados, circulares, con logo, baja nitidez)
            runCatching {
                val inputImage = InputImage.fromBitmap(working, 0)
                val barcodes = mlKitScanner.process(inputImage).await()
                barcodes.forEach { barcode ->
                    barcode.rawValue?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
                }
            }

            // 2) Respaldo ZXing (normal + invertido para fondos oscuros)
            val tw = working.width
            val th = working.height
            val pixels = IntArray(tw * th)
            working.getPixels(pixels, 0, tw, 0, 0, tw, th)
            val source = RGBLuminanceSource(tw, th, pixels)
            tryDecodeLuminance(source, out)
            tryDecodeLuminance(source.invert(), out)
        } finally {
            if (working !== bitmap) {
                working.recycle()
            }
        }
    }

    private fun tryDecodeLuminance(source: LuminanceSource, out: MutableSet<String>) {
        val multiReader = QRCodeMultiReader()
        val singleReader = QRCodeReader()

        val hybrid = BinaryBitmap(HybridBinarizer(source))
        val multiHybrid = runCatching { multiReader.decodeMultiple(hybrid, decodeHints) }.getOrNull()
        if (multiHybrid != null && multiHybrid.isNotEmpty()) {
            multiHybrid.forEach { res ->
                res.text?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
            }
            return
        }

        val global = BinaryBitmap(GlobalHistogramBinarizer(source))
        val multiGlobal = runCatching { multiReader.decodeMultiple(global, decodeHints) }.getOrNull()
        if (multiGlobal != null && multiGlobal.isNotEmpty()) {
            multiGlobal.forEach { res ->
                res.text?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
            }
            return
        }

        runCatching { singleReader.decode(hybrid, decodeHints) }.getOrNull()
            ?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
            ?: runCatching { singleReader.decode(global, decodeHints) }.getOrNull()
                ?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
    }
}

// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

data class CardOcrResult(
    val rawFrontText: String,
    val rawBackText: String,
    val parsed: ParsedCardInfo,
    val qrCodes: List<String> = emptyList()
)

/**
 * Motor de reconocimiento de texto en dispositivo usando Google ML Kit Text Recognition
 * (misma familia de modelos OCR usada por Google Lens) y detección de códigos QR.
 */
class CardOcrProcessor(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun processCardSides(
        frontPath: String?,
        backPath: String?
    ): CardOcrResult = withContext(Dispatchers.IO) {
        val frontText = extractTextFromPath(frontPath)
        val backText = extractTextFromPath(backPath)
        val parsed = CardTextParser.parse(frontText, backText)
        val qrCodes = (CardQrProcessor.extractQrCodes(frontPath) + CardQrProcessor.extractQrCodes(backPath))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        CardOcrResult(
            rawFrontText = frontText,
            rawBackText = backText,
            parsed = parsed,
            qrCodes = qrCodes
        )
    }

    private suspend fun extractTextFromPath(path: String?): String {
        if (path.isNullOrBlank()) return ""
        val file = File(path)
        if (!file.exists()) return ""
        return runCatching {
            val image = InputImage.fromFilePath(context, Uri.fromFile(file))
            val result = recognizer.process(image).await()
            result.text.trim()
        }.getOrDefault("")
    }
}

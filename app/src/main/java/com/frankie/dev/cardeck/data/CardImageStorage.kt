// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.frankie.dev.cardeck.ocr.CardAutoCropper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class CardImageStorage(private val context: Context) {

    private val cardsDir: File
        get() = File(context.filesDir, "cards").apply {
            if (!exists()) mkdirs()
        }

    /**
     * Guarda una imagen escaneada (por ejemplo, ya recortada por ML Kit Document Scanner)
     * o una imagen de galería aplicándole recorte automático si [applyAutoCrop] es true.
     */
    suspend fun importImage(
        uri: Uri,
        applyAutoCrop: Boolean
    ): String? = withContext(Dispatchers.IO) {
        val bitmap = if (applyAutoCrop) {
            CardAutoCropper.loadAndAutoCrop(context, uri)
        } else {
            CardAutoCropper.loadOrientedBitmap(context, uri)
        } ?: return@withContext null

        val targetFile = File(cardsDir, "card_${UUID.randomUUID()}.jpg")
        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        bitmap.recycle()
        targetFile.absolutePath
    }

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile == cardsDir) {
                file.delete()
            }
        }
    }
}

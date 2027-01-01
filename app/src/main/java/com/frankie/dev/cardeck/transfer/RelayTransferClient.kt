// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.transfer

import android.content.Context
import android.net.Uri
import com.frankie.dev.cardeck.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

@Serializable
private data class RelayUploadResponse(
    val id: String,
    val key: String = "plain"
)

/**
 * Cliente preparado para el futuro Cloudflare Worker de Cardeck (`cardeck://v1/relay?id=...&k=...`).
 * El endpoint se inyecta vía BuildConfig.RELAY_BASE_URL (propiedad Gradle `cardeck.relayBaseUrl`
 * o variable de entorno `CARDECK_RELAY_BASE_URL`).
 */
class RelayTransferClient(
    private val context: Context,
    private val baseUrl: String = BuildConfig.RELAY_BASE_URL.trim().trimEnd('/')
) {
    private val json = Json { ignoreUnknownKeys = true }

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") || baseUrl.startsWith("http://")

    private val receivedDir: File
        get() = File(context.cacheDir, "received_cards").apply { if (!exists()) mkdirs() }

    suspend fun uploadCardPackage(cardFile: File): Result<CardTransferLink.Relay> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("El servidor Cloudflare Worker aún no está configurado en esta compilación.")
                )
            }
            runCatching {
                val endpoint = URL("$baseUrl/v1/cards")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/vnd.cardeck+zip")
                    setRequestProperty("X-Cardeck-Version", BuildConfig.BASE_VERSION_NAME)
                }
                try {
                    conn.outputStream.use { out ->
                        cardFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("El relay respondió HTTP $code")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val parsed = json.decodeFromString<RelayUploadResponse>(body)
                    CardTransferLink.Relay(
                        transferId = parsed.id,
                        encryptionKey = parsed.key
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun downloadCardPackage(link: CardTransferLink.Relay): Result<Uri> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Esta versión aún no tiene configurado el servidor Cloudflare Worker para enlaces en la nube.")
                )
            }
            runCatching {
                val endpoint = URL("$baseUrl/v1/cards/${Uri.encode(link.transferId)}")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("X-Cardeck-Key", link.encryptionKey)
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("No se encontró la tarjeta en la nube (HTTP $code)")
                    }
                    val destFile = File(receivedDir, "relay_${UUID.randomUUID()}.cardeck")
                    conn.inputStream.use { input ->
                        FileOutputStream(destFile).use { output -> input.copyTo(output) }
                    }
                    if (!destFile.exists() || destFile.length() <= 0L) {
                        error("El archivo descargado está vacío")
                    }
                    Uri.fromFile(destFile)
                } finally {
                    conn.disconnect()
                }
            }
        }
}

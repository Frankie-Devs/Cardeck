// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.transfer

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow
import java.security.SecureRandom

/**
 * Tipo de contenido anunciado en el código QR de transferencia de Cardeck.
 */
enum class CardTransferKind(val wireValue: String) {
    CARD("card"),
    FOLDER("folder"),
    DECK("deck");

    companion object {
        fun fromWire(raw: String?): CardTransferKind = when (raw?.trim()?.lowercase()) {
            FOLDER.wireValue -> FOLDER
            DECK.wireValue -> DECK
            else -> CARD
        }
    }
}

/**
 * Enlace versionado contenido en el código QR de transferencia de Cardeck.
 * Soporta transferencia P2P offline (Nearby Connections) y deja listo el formato
 * para el futuro relay cifrado en Cloudflare Worker.
 */
sealed interface CardTransferLink {
    data class Nearby(
        val sessionToken: String,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferLink

    data class Relay(
        val transferId: String,
        val encryptionKey: String,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferLink
}

object CardTransferProtocol {
    const val SCHEME = "cardeck"
    const val HOST_V1 = "v1"
    const val PATH_NEARBY = "/nearby"
    const val PATH_RELAY = "/relay"

    private const val TOKEN_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun generateSessionToken(length: Int = 6): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(TOKEN_ALPHABET[secureRandom.nextInt(TOKEN_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun buildNearbyUri(
        sessionToken: String,
        kind: CardTransferKind = CardTransferKind.CARD
    ): String {
        val clean = sessionToken.trim().uppercase()
        return "$SCHEME://$HOST_V1$PATH_NEARBY?s=$clean&t=${kind.wireValue}"
    }

    fun buildRelayUri(
        transferId: String,
        encryptionKey: String,
        kind: CardTransferKind = CardTransferKind.CARD
    ): String {
        return "$SCHEME://$HOST_V1$PATH_RELAY?id=${Uri.encode(transferId)}&k=${Uri.encode(encryptionKey)}&t=${kind.wireValue}"
    }

    fun parse(raw: String?): CardTransferLink? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val lower = trimmed.lowercase()
        val expectedPrefix = "$SCHEME://$HOST_V1"
        if (!lower.startsWith(expectedPrefix)) return null

        val afterHost = trimmed.substring(expectedPrefix.length)
        val path = afterHost.substringBefore('?').lowercase()
        val query = afterHost.substringAfter('?', "")
        val params = parseQueryParams(query)
        val kind = CardTransferKind.fromWire(params["t"])

        return when (path) {
            PATH_NEARBY -> {
                val token = params["s"]?.trim()?.uppercase()
                if (!token.isNullOrEmpty() && token.length in 4..16) {
                    CardTransferLink.Nearby(sessionToken = token, kind = kind)
                } else {
                    null
                }
            }
            PATH_RELAY -> {
                val id = params["id"]?.trim()
                val key = params["k"]?.trim()
                if (!id.isNullOrEmpty() && !key.isNullOrEmpty()) {
                    CardTransferLink.Relay(transferId = id, encryptionKey = key, kind = kind)
                } else {
                    null
                }
            }
            else -> null
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        query.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = pair.substring(0, idx).lowercase()
                val rawVal = pair.substring(idx + 1)
                val decoded = runCatching { Uri.decode(rawVal) }.getOrDefault(rawVal)
                result[k] = decoded
            }
        }
        return result
    }
}

sealed interface CardTransferState {
    data object Idle : CardTransferState
    data class Preparing(val kind: CardTransferKind = CardTransferKind.CARD) : CardTransferState
    data class MissingPermissions(val permissions: List<String>) : CardTransferState
    data class RadiosDisabled(
        val bluetoothOff: Boolean,
        val wifiOff: Boolean,
        val locationOff: Boolean
    ) : CardTransferState
    data class Advertising(
        val sessionToken: String,
        val qrPayload: String,
        val cardTitle: String,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferState
    data class Discovering(
        val sessionToken: String,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferState
    data class Connecting(
        val peerLabel: String,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferState
    data class Transferring(
        val progress: Float,
        val isSending: Boolean,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferState
    data class SentSuccess(
        val cardTitle: String,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferState
    data class ReceivedSuccess(
        val fileUri: Uri,
        val kind: CardTransferKind = CardTransferKind.CARD
    ) : CardTransferState
    data class Error(
        val message: String,
        val canFallbackToFile: Boolean = true
    ) : CardTransferState
}

interface CardTransferTransport {
    val state: StateFlow<CardTransferState>
    fun cancel()
}

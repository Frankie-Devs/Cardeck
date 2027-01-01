// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import java.security.MessageDigest
import java.util.UUID

/**
 * Genera y compara identificadores únicos estables para cada tarjeta de presentación:
 * - Con 2 o más teléfonos: hash determinista de los 2 primeros teléfonos normalizados (CD-P2-...).
 * - Con 1 teléfono: hash determinista del primer teléfono normalizado (CD-P1-...).
 * - Sin teléfonos: identificador único aleatorio persistente (CD-R-...).
 *
 * De este modo, si dos personas fotografían la misma tarjeta o alguien vuelve a compartir
 * una tarjeta actualizada, Cardeck puede reconocerla y ofrecer actualizarla en lugar de duplicarla.
 */
object CardUidGenerator {

    private const val PREFIX_TWO_PHONES = "CD-P2-"
    private const val PREFIX_ONE_PHONE = "CD-P1-"
    private const val PREFIX_RANDOM = "CD-R-"

    fun normalizePhone(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 6) return null
        val noIntl = if (digits.startsWith("00") && digits.length > 8) digits.drop(2) else digits
        val normalized = when {
            noIntl.length == 11 && noIntl.startsWith("519") -> noIntl.drop(2)
            noIntl.length == 10 && noIntl.startsWith("51") -> noIntl.drop(2)
            noIntl.length == 11 && noIntl.startsWith("1") -> noIntl.drop(1)
            noIntl.length == 9 && noIntl.startsWith("0") -> noIntl.drop(1)
            noIntl.length > 10 -> noIntl.takeLast(9)
            else -> noIntl
        }
        return normalized.takeIf { it.length >= 6 }
    }

    fun extractKeyPhones(phones: List<String>): List<String> =
        phones.mapNotNull(::normalizePhone).distinct().take(2)

    fun deterministicPhoneUid(phones: List<String>): String? {
        val keyPhones = extractKeyPhones(phones)
        return when {
            keyPhones.size >= 2 -> {
                val seed = "cardeck:v1:p2:${keyPhones.sorted().joinToString("|")}"
                "$PREFIX_TWO_PHONES${sha256Prefix(seed)}"
            }
            keyPhones.size == 1 -> {
                val seed = "cardeck:v1:p1:${keyPhones.first()}"
                "$PREFIX_ONE_PHONE${sha256Prefix(seed)}"
            }
            else -> null
        }
    }

    fun generate(phones: List<String>, existingUid: String? = null): String {
        deterministicPhoneUid(phones)?.let { return it }
        val existingClean = existingUid?.trim().orEmpty()
        if (existingClean.isNotEmpty()) return existingClean
        return "$PREFIX_RANDOM${UUID.randomUUID().toString().replace("-", "").take(12).uppercase()}"
    }

    fun isPhoneBasedUid(uid: String?): Boolean {
        val v = uid?.trim().orEmpty()
        return v.startsWith(PREFIX_TWO_PHONES) || v.startsWith(PREFIX_ONE_PHONE)
    }

    /**
     * Busca si una tarjeta recibida corresponde a una tarjeta ya guardada localmente:
     * 1) Coincidencia exacta por cardUid (cubre reenvíos de tarjetas con o sin teléfonos).
     * 2) Coincidencia por ID determinista de los 2 primeros teléfonos (o el 1ro si solo hay uno).
     * 3) Coincidencia puente cuando una copia tenía solo 1 teléfono y la otra ya tiene 2
     *    (si el teléfono único forma parte de los 2 primeros teléfonos de la otra).
     */
    fun findMatchingCard(
        incomingUid: String?,
        incomingPhones: List<String>,
        existingCards: List<BusinessCardEntity>
    ): BusinessCardEntity? {
        val cleanIncomingUid = incomingUid?.trim().orEmpty()
        val incomingPhoneUid = deterministicPhoneUid(incomingPhones)
        val incomingKeyPhones = extractKeyPhones(incomingPhones)

        if (cleanIncomingUid.isNotEmpty()) {
            existingCards.firstOrNull {
                it.cardUid.equals(cleanIncomingUid, ignoreCase = true)
            }?.let { return it }
        }

        if (incomingPhoneUid != null) {
            existingCards.firstOrNull { card ->
                card.cardUid.equals(incomingPhoneUid, ignoreCase = true) ||
                    deterministicPhoneUid(card.phones).equals(incomingPhoneUid, ignoreCase = true)
            }?.let { return it }
        }

        if (incomingKeyPhones.isNotEmpty()) {
            existingCards.firstOrNull { card ->
                val existingKeyPhones = extractKeyPhones(card.phones)
                when {
                    incomingKeyPhones.size == 1 && existingKeyPhones.size == 2 ->
                        incomingKeyPhones.first() in existingKeyPhones
                    incomingKeyPhones.size == 2 && existingKeyPhones.size == 1 ->
                        existingKeyPhones.first() in incomingKeyPhones
                    else -> false
                }
            }?.let { return it }
        }

        return null
    }

    private fun sha256Prefix(input: String, length: Int = 12): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02X", b))
        }
        return sb.substring(0, length.coerceAtMost(sb.length))
    }
}

// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Nota individual asociada a una tarjeta.
 * Las notas bloqueadas (`isLocked = true`) no se pueden editar ni eliminar hasta desbloquearlas,
 * y nunca se incluyen al compartir tarjetas, carpetas o el perfil completo.
 */
@Serializable
data class CardNote(
    val id: String = UUID.randomUUID().toString(),
    val content: String = "",
    val isLocked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "business_cards",
    foreignKeys = [
        ForeignKey(
            entity = CardGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["cardUid"])
    ]
)
data class BusinessCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cardUid: String = "",
    val groupId: Long,
    val groupIdsJson: String = "[]",
    val frontImagePath: String? = null,
    val backImagePath: String? = null,
    val accentColorHex: String = "#0F766E",
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val phonesJson: String = "[]",
    val bankAccountsJson: String = "[]",
    val interbankAccountsJson: String = "[]",
    val emailsJson: String = "[]",
    val websitesJson: String = "[]",
    val socialsJson: String = "[]",
    val qrCodesJson: String = "[]",
    val address: String = "",
    val notes: String = "",
    val notesJson: String = "[]",
    val rawFrontText: String = "",
    val rawBackText: String = "",
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val groupIds: List<Long>
        get() = decodeLongList(groupIdsJson).ifEmpty { listOf(groupId) }
    val phones: List<String> get() = decodeStringList(phonesJson)
    val bankAccounts: List<String> get() = decodeStringList(bankAccountsJson)
    val interbankAccounts: List<String> get() = decodeStringList(interbankAccountsJson)
    val emails: List<String> get() = decodeStringList(emailsJson)
    val websites: List<String> get() = decodeStringList(websitesJson)
    val socials: List<String> get() = decodeStringList(socialsJson)
    val qrCodes: List<String> get() = decodeStringList(qrCodesJson)

    val noteItems: List<CardNote>
        get() {
            val decoded = decodeNotesList(notesJson)
            if (decoded.isNotEmpty()) return decoded
            val legacy = notes.trim()
            return if (legacy.isNotEmpty()) {
                listOf(
                    CardNote(
                        id = "legacy-$id",
                        content = legacy,
                        isLocked = false,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                )
            } else {
                emptyList()
            }
        }

    /**
     * Notas permitidas para compartir (excluye todas las notas bloqueadas).
     */
    val shareableNoteItems: List<CardNote>
        get() = noteItems.filter { !it.isLocked && it.content.isNotBlank() }

    val shareableNotesText: String
        get() = shareableNoteItems.joinToString("\n\n") { it.content.trim() }

    /**
     * Texto consolidado de todas las notas para búsqueda local dentro de la app.
     */
    val allNotesSearchText: String
        get() = noteItems.joinToString("\n") { it.content }

    fun withUpdatedNotes(updatedNotes: List<CardNote>): BusinessCardEntity = copy(
        notes = "",
        notesJson = encodeNotesList(updatedNotes)
    )

    val displayTitle: String
        get() = when {
            fullName.isNotBlank() -> fullName
            company.isNotBlank() -> company
            emails.isNotEmpty() -> emails.first()
            phones.isNotEmpty() -> phones.first()
            else -> "Tarjeta sin nombre"
        }

    val displaySubtitle: String
        get() = listOf(jobTitle, company)
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    fun toPlainContactText(): String {
        val lines = mutableListOf<String>()
        if (fullName.isNotBlank()) lines += "Nombre: $fullName"
        if (jobTitle.isNotBlank()) lines += "Cargo: $jobTitle"
        if (company.isNotBlank()) lines += "Empresa: $company"
        phones.forEach { lines += "Teléfono: $it" }
        bankAccounts.forEach { lines += "Cuenta bancaria: $it" }
        interbankAccounts.forEach { lines += "Cuenta interbancaria (CCI): $it" }
        emails.forEach { lines += "Correo: $it" }
        websites.forEach { lines += "Web: $it" }
        socials.forEach { lines += "Red social: $it" }
        qrCodes.forEach { lines += "QR: $it" }
        if (address.isNotBlank()) lines += "Dirección: $address"
        shareableNoteItems.forEach { note ->
            lines += "Nota: ${note.content.trim()}"
        }
        return lines.joinToString("\n")
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encodeStringList(items: List<String>): String =
            json.encodeToString(items.map { it.trim() }.filter { it.isNotEmpty() }.distinct())

        fun decodeStringList(raw: String): List<String> = try {
            json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }

        fun encodeLongList(items: List<Long>): String =
            json.encodeToString(items.distinct())

        fun decodeLongList(raw: String): List<Long> = try {
            json.decodeFromString<List<Long>>(raw).distinct()
        } catch (_: Exception) {
            emptyList()
        }

        fun encodeNotesList(items: List<CardNote>): String =
            json.encodeToString(
                items.mapNotNull { note ->
                    val trimmed = note.content.trim()
                    if (trimmed.isEmpty()) null else note.copy(content = trimmed)
                }
            )

        fun decodeNotesList(raw: String): List<CardNote> = try {
            if (raw.isBlank() || raw == "[]") emptyList()
            else json.decodeFromString<List<CardNote>>(raw)
                .filter { it.content.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Metadatos portables de una carpeta compartida (nombre, ícono y color).
 */
@Serializable
data class SharedGroupMeta(
    val name: String,
    val iconKey: String = "work",
    val accentColorHex: String = "#14B8A6"
)

/**
 * Contenido portable de una tarjeta individual compartida (.cardeck).
 * Incluye todos los campos, imágenes (anverso/reverso), códigos QR y la carpeta sugerida de origen.
 */
@Serializable
data class SharedCardPayload(
    val formatVersion: Int = 2,
    val type: String = CardShareManager.TYPE_SINGLE_CARD,
    val cardUid: String = "",
    val exportedAt: Long = System.currentTimeMillis(),
    val suggestedGroup: SharedGroupMeta? = null,
    val frontImageEntry: String? = null,
    val backImageEntry: String? = null,
    val accentColorHex: String = "#0F766E",
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val phones: List<String> = emptyList(),
    val bankAccounts: List<String> = emptyList(),
    val interbankAccounts: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val websites: List<String> = emptyList(),
    val socials: List<String> = emptyList(),
    val qrCodes: List<String> = emptyList(),
    val address: String = "",
    val notes: String = "",
    val noteItems: List<CardNote> = emptyList(),
    val rawFrontText: String = "",
    val rawBackText: String = ""
) {
    val displayTitle: String
        get() = when {
            fullName.isNotBlank() -> fullName.trim()
            company.isNotBlank() -> company.trim()
            emails.isNotEmpty() -> emails.first().trim()
            phones.isNotEmpty() -> phones.first().trim()
            else -> "Tarjeta sin nombre"
        }

    val displaySubtitle: String
        get() = listOf(jobTitle.trim(), company.trim())
            .filter { it.isNotBlank() }
            .joinToString(" · ")
}

@Serializable
data class SharedCollectionCard(
    val cardUid: String = "",
    val groupNames: List<String> = emptyList(),
    val frontImageEntry: String? = null,
    val backImageEntry: String? = null,
    val accentColorHex: String = "#0F766E",
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val phones: List<String> = emptyList(),
    val bankAccounts: List<String> = emptyList(),
    val interbankAccounts: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val websites: List<String> = emptyList(),
    val socials: List<String> = emptyList(),
    val qrCodes: List<String> = emptyList(),
    val address: String = "",
    val notes: String = "",
    val noteItems: List<CardNote> = emptyList(),
    val rawFrontText: String = "",
    val rawBackText: String = ""
)

/**
 * Contenido portable de una carpeta específica o del tarjetero completo (.cardeck).
 */
@Serializable
data class SharedCollectionPayload(
    val formatVersion: Int = 1,
    val type: String = CardShareManager.TYPE_COLLECTION,
    val scope: String = CardShareManager.SCOPE_FOLDER,
    val title: String = "",
    val exportedAt: Long = System.currentTimeMillis(),
    val groups: List<SharedGroupMeta> = emptyList(),
    val cards: List<SharedCollectionCard> = emptyList()
) {
    val isFullDeck: Boolean
        get() = scope.equals(CardShareManager.SCOPE_DECK, ignoreCase = true)
}

sealed interface InspectedCardeckPackage {
    data class SingleCard(val payload: SharedCardPayload) : InspectedCardeckPackage
    data class Collection(val payload: SharedCollectionPayload) : InspectedCardeckPackage
}

data class CollectionImportSummary(
    val groupsCreated: Int,
    val cardsImported: Int,
    val cardsUpdated: Int,
    val firstCardId: Long? = null
)

/**
 * Exporta e importa paquetes .cardeck (tarjeta individual con carpeta sugerida,
 * carpeta completa o tarjetero completo), contactos vCard 3.0 (.vcf) y texto plano.
 */
class CardShareManager(
    private val context: Context,
    private val dao: CardeckDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val shareDir: File
        get() = File(context.cacheDir, "shared_cards").apply { if (!exists()) mkdirs() }

    private val cardsDir: File
        get() = File(context.filesDir, "cards").apply { if (!exists()) mkdirs() }

    suspend fun exportCardPackageToFile(card: BusinessCardEntity): File =
        withContext(Dispatchers.IO) {
            pruneOldSharedFiles()
            val fileName = "${sanitizeFileName(card.displayTitle)}.cardeck"
            val outFile = File(shareDir, fileName)

            val groups = dao.getGroupsSnapshot()
            val primaryGroup = card.groupIds
                .filter { it != CardGroupEntity.UNCATEGORIZED_ID }
                .firstNotNullOfOrNull { gid -> groups.firstOrNull { it.id == gid && !it.isUncategorized } }
            val suggestedGroup = primaryGroup?.let {
                SharedGroupMeta(
                    name = it.name,
                    iconKey = it.iconKey,
                    accentColorHex = it.accentColorHex
                )
            }

            val imageFiles = linkedMapOf<String, File>()
            val frontEntry = card.frontImagePath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    val entry = "images/front.jpg"
                    imageFiles[entry] = f
                    entry
                } else null
            }
            val backEntry = card.backImagePath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    val entry = "images/back.jpg"
                    imageFiles[entry] = f
                    entry
                } else null
            }

            val shareableNotes = card.shareableNoteItems.map { it.copy(isLocked = false) }
            val resolvedCardUid = card.cardUid.ifBlank { CardUidGenerator.generate(card.phones) }
            val payload = SharedCardPayload(
                cardUid = resolvedCardUid,
                suggestedGroup = suggestedGroup,
                frontImageEntry = frontEntry,
                backImageEntry = backEntry,
                accentColorHex = card.accentColorHex,
                fullName = card.fullName,
                jobTitle = card.jobTitle,
                company = card.company,
                phones = card.phones,
                bankAccounts = card.bankAccounts,
                interbankAccounts = card.interbankAccounts,
                emails = card.emails,
                websites = card.websites,
                socials = card.socials,
                qrCodes = card.qrCodes,
                address = card.address,
                notes = card.shareableNotesText,
                noteItems = shareableNotes,
                rawFrontText = card.rawFrontText,
                rawBackText = card.rawBackText
            )
            val jsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
            writeZipPackage(outFile, jsonBytes, imageFiles)
            outFile
        }

    suspend fun exportFolderPackageToFile(
        group: CardGroupEntity,
        cards: List<BusinessCardEntity>
    ): File = withContext(Dispatchers.IO) {
        pruneOldSharedFiles()
        val fileName = "${sanitizeFileName("carpeta_${group.name}")}.cardeck"
        val outFile = File(shareDir, fileName)
        val groupMeta = SharedGroupMeta(
            name = group.name,
            iconKey = group.iconKey,
            accentColorHex = group.accentColorHex
        )

        val imageFiles = linkedMapOf<String, File>()
        val packedCards = cards.mapIndexed { idx, card ->
            val frontEntry = card.frontImagePath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    val entry = "images/card_${idx}_front.jpg"
                    imageFiles[entry] = f
                    entry
                } else null
            }
            val backEntry = card.backImagePath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    val entry = "images/card_${idx}_back.jpg"
                    imageFiles[entry] = f
                    entry
                } else null
            }
            val shareableNotes = card.shareableNoteItems.map { it.copy(isLocked = false) }
            SharedCollectionCard(
                cardUid = card.cardUid.ifBlank { CardUidGenerator.generate(card.phones) },
                groupNames = listOf(group.name),
                frontImageEntry = frontEntry,
                backImageEntry = backEntry,
                accentColorHex = card.accentColorHex,
                fullName = card.fullName,
                jobTitle = card.jobTitle,
                company = card.company,
                phones = card.phones,
                bankAccounts = card.bankAccounts,
                interbankAccounts = card.interbankAccounts,
                emails = card.emails,
                websites = card.websites,
                socials = card.socials,
                qrCodes = card.qrCodes,
                address = card.address,
                notes = card.shareableNotesText,
                noteItems = shareableNotes,
                rawFrontText = card.rawFrontText,
                rawBackText = card.rawBackText
            )
        }

        val payload = SharedCollectionPayload(
            scope = SCOPE_FOLDER,
            title = group.name,
            groups = listOf(groupMeta),
            cards = packedCards
        )
        val jsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        writeZipPackage(outFile, jsonBytes, imageFiles)
        outFile
    }

    suspend fun exportDeckPackageToFile(
        groups: List<CardGroupEntity>,
        cards: List<BusinessCardEntity>
    ): File = withContext(Dispatchers.IO) {
        pruneOldSharedFiles()
        val fileName = "tarjetero_cardeck.cardeck"
        val outFile = File(shareDir, fileName)

        val normalGroups = groups.filterNot { it.isUncategorized }
        val groupNameById = normalGroups.associate { it.id to it.name }
        val packedGroups = normalGroups.map {
            SharedGroupMeta(
                name = it.name,
                iconKey = it.iconKey,
                accentColorHex = it.accentColorHex
            )
        }

        val imageFiles = linkedMapOf<String, File>()
        val packedCards = cards.mapIndexed { idx, card ->
            val frontEntry = card.frontImagePath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    val entry = "images/card_${idx}_front.jpg"
                    imageFiles[entry] = f
                    entry
                } else null
            }
            val backEntry = card.backImagePath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    val entry = "images/card_${idx}_back.jpg"
                    imageFiles[entry] = f
                    entry
                } else null
            }
            val shareableNotes = card.shareableNoteItems.map { it.copy(isLocked = false) }
            val cardGroupNames = card.groupIds.mapNotNull { groupNameById[it] }.distinct()
            SharedCollectionCard(
                cardUid = card.cardUid.ifBlank { CardUidGenerator.generate(card.phones) },
                groupNames = cardGroupNames,
                frontImageEntry = frontEntry,
                backImageEntry = backEntry,
                accentColorHex = card.accentColorHex,
                fullName = card.fullName,
                jobTitle = card.jobTitle,
                company = card.company,
                phones = card.phones,
                bankAccounts = card.bankAccounts,
                interbankAccounts = card.interbankAccounts,
                emails = card.emails,
                websites = card.websites,
                socials = card.socials,
                qrCodes = card.qrCodes,
                address = card.address,
                notes = card.shareableNotesText,
                noteItems = shareableNotes,
                rawFrontText = card.rawFrontText,
                rawBackText = card.rawBackText
            )
        }

        val payload = SharedCollectionPayload(
            scope = SCOPE_DECK,
            title = "Tarjetero Cardeck",
            groups = packedGroups,
            cards = packedCards
        )
        val jsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        writeZipPackage(outFile, jsonBytes, imageFiles)
        outFile
    }

    suspend fun createCardPackageShareIntent(card: BusinessCardEntity): Intent =
        withContext(Dispatchers.IO) {
            val outFile = exportCardPackageToFile(card)
            buildFileShareIntent(
                outFile = outFile,
                subject = "Tarjeta Cardeck: ${card.displayTitle}",
                text = "Tarjeta compartida desde Cardeck: ${card.displayTitle}",
                chooserTitle = "Compartir tarjeta (.cardeck)"
            )
        }

    suspend fun createFolderPackageShareIntent(
        group: CardGroupEntity,
        cards: List<BusinessCardEntity>
    ): Intent = withContext(Dispatchers.IO) {
        val outFile = exportFolderPackageToFile(group, cards)
        buildFileShareIntent(
            outFile = outFile,
            subject = "Carpeta Cardeck: ${group.name}",
            text = "Carpeta \"${group.name}\" (${cards.size} tarjetas) compartida desde Cardeck",
            chooserTitle = "Compartir carpeta (.cardeck)"
        )
    }

    suspend fun createDeckPackageShareIntent(
        groups: List<CardGroupEntity>,
        cards: List<BusinessCardEntity>
    ): Intent = withContext(Dispatchers.IO) {
        val outFile = exportDeckPackageToFile(groups, cards)
        buildFileShareIntent(
            outFile = outFile,
            subject = "Tarjetero Cardeck (${cards.size} tarjetas)",
            text = "Tarjetero completo compartido desde Cardeck (${cards.size} tarjetas)",
            chooserTitle = "Compartir tarjetero (.cardeck)"
        )
    }

    suspend fun createVCardShareIntent(card: BusinessCardEntity): Intent =
        withContext(Dispatchers.IO) {
            pruneOldSharedFiles()
            val fileName = "${sanitizeFileName(card.displayTitle)}.vcf"
            val outFile = File(shareDir, fileName)
            val vcfContent = buildVCardContent(card)
            outFile.writeText(vcfContent, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/x-vcard"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, card.displayTitle)
                clipData = ClipData.newUri(context.contentResolver, fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(sendIntent, "Compartir contacto (.vcf)")
        }

    fun createPlainTextShareIntent(card: BusinessCardEntity): Intent {
        val body = card.toPlainContactText().ifBlank {
            listOf(card.rawFrontText, card.rawBackText)
                .filter { it.isNotBlank() }
                .joinToString("\n")
        }.ifBlank { card.displayTitle }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, card.displayTitle)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return Intent.createChooser(sendIntent, "Compartir como texto")
    }

    suspend fun inspectPackage(sourceUri: Uri): InspectedCardeckPackage =
        withContext(Dispatchers.IO) {
            var cardJson: String? = null
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val safeName = entry.name
                        if (!entry.isDirectory && safeName == CARD_JSON_ENTRY) {
                            cardJson = zis.readBytes().toString(Charsets.UTF_8)
                            zis.closeEntry()
                            break
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("No se pudo abrir el archivo .cardeck")

            val rawJson = cardJson ?: error("El archivo no es un paquete válido de Cardeck (falta card.json)")
            decodeInspectedPackage(rawJson)
        }

    suspend fun importSharedCardCreatingGroup(
        sourceUri: Uri,
        groupMeta: SharedGroupMeta
    ): BusinessCardEntity = withContext(Dispatchers.IO) {
        val existingGroups = dao.getGroupsSnapshot().filterNot { it.isUncategorized }
        val existing = existingGroups.firstOrNull { it.name.equals(groupMeta.name.trim(), ignoreCase = true) }
        val targetGroupId = existing?.id ?: run {
            val nextOrder = (existingGroups.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.insertGroup(
                CardGroupEntity(
                    name = groupMeta.name.trim().ifBlank { "Compartidas" },
                    iconKey = groupMeta.iconKey.ifBlank { "work" },
                    accentColorHex = groupMeta.accentColorHex.ifBlank { "#14B8A6" },
                    sortOrder = nextOrder
                )
            )
        }
        importSharedCardFromUri(sourceUri, targetGroupId)
    }

    suspend fun importSharedCardFromUri(
        sourceUri: Uri,
        targetGroupId: Long
    ): BusinessCardEntity = withContext(Dispatchers.IO) {
        var cardJson: String? = null
        val extractedImages = mutableMapOf<String, File>()

        try {
            extractPackageEntries(sourceUri, extractedImages) { cardJson = it }

            val rawJson = cardJson ?: error("El archivo no es una tarjeta válida de Cardeck (falta card.json)")
            val payload = json.decodeFromString<SharedCardPayload>(rawJson)

            if (targetGroupId == CardGroupEntity.UNCATEGORIZED_ID) {
                dao.insertGroupIfAbsent(CardGroupEntity.uncategorized())
            }

            val frontPath = payload.frontImageEntry?.let { extractedImages[it]?.absolutePath }
            val backPath = payload.backImageEntry?.let { extractedImages[it]?.absolutePath }
            val resolvedCardUid = CardUidGenerator.generate(
                phones = payload.phones,
                existingUid = payload.cardUid
            )

            val incomingNotes = resolveIncomingSharedNotes(payload.noteItems, payload.notes)
            val now = System.currentTimeMillis()
            val newCard = BusinessCardEntity(
                cardUid = resolvedCardUid,
                groupId = targetGroupId,
                groupIdsJson = BusinessCardEntity.encodeLongList(listOf(targetGroupId)),
                frontImagePath = frontPath,
                backImagePath = backPath,
                accentColorHex = payload.accentColorHex,
                fullName = payload.fullName.trim(),
                jobTitle = payload.jobTitle.trim(),
                company = payload.company.trim(),
                phonesJson = BusinessCardEntity.encodeStringList(payload.phones),
                bankAccountsJson = BusinessCardEntity.encodeStringList(payload.bankAccounts),
                interbankAccountsJson = BusinessCardEntity.encodeStringList(payload.interbankAccounts),
                emailsJson = BusinessCardEntity.encodeStringList(payload.emails),
                websitesJson = BusinessCardEntity.encodeStringList(payload.websites),
                socialsJson = BusinessCardEntity.encodeStringList(payload.socials),
                qrCodesJson = BusinessCardEntity.encodeStringList(payload.qrCodes),
                address = payload.address.trim(),
                notes = "",
                notesJson = BusinessCardEntity.encodeNotesList(incomingNotes),
                rawFrontText = payload.rawFrontText,
                rawBackText = payload.rawBackText,
                isFavorite = false,
                createdAt = now,
                updatedAt = now
            )

            val insertedId = dao.insertCard(newCard)
            newCard.copy(id = insertedId)
        } catch (e: Exception) {
            extractedImages.values.forEach { file -> runCatching { file.delete() } }
            throw e
        }
    }

    suspend fun updateExistingCardFromUri(
        sourceUri: Uri,
        existingCard: BusinessCardEntity
    ): BusinessCardEntity = withContext(Dispatchers.IO) {
        var cardJson: String? = null
        val extractedImages = mutableMapOf<String, File>()

        try {
            extractPackageEntries(sourceUri, extractedImages) { cardJson = it }

            val rawJson = cardJson ?: error("El archivo no es una tarjeta válida de Cardeck (falta card.json)")
            val payload = json.decodeFromString<SharedCardPayload>(rawJson)

            val newFrontPath = payload.frontImageEntry?.let { extractedImages[it]?.absolutePath }
            val newBackPath = payload.backImageEntry?.let { extractedImages[it]?.absolutePath }
            val oldFrontPath = existingCard.frontImagePath
            val oldBackPath = existingCard.backImagePath

            val resolvedPhones = payload.phones.ifEmpty { existingCard.phones }
            val resolvedUid = CardUidGenerator.generate(
                phones = resolvedPhones,
                existingUid = payload.cardUid.ifBlank { existingCard.cardUid }
            )

            val incomingNotes = resolveIncomingSharedNotes(payload.noteItems, payload.notes)
            val mergedNotes = mergeLocalAndIncomingNotes(existingCard.noteItems, incomingNotes)
            val updatedCard = existingCard.copy(
                cardUid = resolvedUid,
                frontImagePath = newFrontPath ?: oldFrontPath,
                backImagePath = newBackPath ?: oldBackPath,
                accentColorHex = payload.accentColorHex.ifBlank { existingCard.accentColorHex },
                fullName = payload.fullName.trim().ifBlank { existingCard.fullName },
                jobTitle = payload.jobTitle.trim().ifBlank { existingCard.jobTitle },
                company = payload.company.trim().ifBlank { existingCard.company },
                phonesJson = BusinessCardEntity.encodeStringList(resolvedPhones),
                bankAccountsJson = BusinessCardEntity.encodeStringList(payload.bankAccounts.ifEmpty { existingCard.bankAccounts }),
                interbankAccountsJson = BusinessCardEntity.encodeStringList(payload.interbankAccounts.ifEmpty { existingCard.interbankAccounts }),
                emailsJson = BusinessCardEntity.encodeStringList(payload.emails.ifEmpty { existingCard.emails }),
                websitesJson = BusinessCardEntity.encodeStringList(payload.websites.ifEmpty { existingCard.websites }),
                socialsJson = BusinessCardEntity.encodeStringList(payload.socials.ifEmpty { existingCard.socials }),
                qrCodesJson = BusinessCardEntity.encodeStringList(payload.qrCodes.ifEmpty { existingCard.qrCodes }),
                address = payload.address.trim().ifBlank { existingCard.address },
                notes = "",
                notesJson = BusinessCardEntity.encodeNotesList(mergedNotes),
                rawFrontText = payload.rawFrontText.ifBlank { existingCard.rawFrontText },
                rawBackText = payload.rawBackText.ifBlank { existingCard.rawBackText },
                updatedAt = System.currentTimeMillis()
            )

            dao.updateCard(updatedCard)

            if (newFrontPath != null && !oldFrontPath.isNullOrBlank() && oldFrontPath != newFrontPath) {
                runCatching { File(oldFrontPath).delete() }
            }
            if (newBackPath != null && !oldBackPath.isNullOrBlank() && oldBackPath != newBackPath) {
                runCatching { File(oldBackPath).delete() }
            }

            updatedCard
        } catch (e: Exception) {
            extractedImages.values.forEach { file -> runCatching { file.delete() } }
            throw e
        }
    }

    suspend fun importCollectionFromUri(
        sourceUri: Uri,
        updateMatchingCards: Boolean,
        targetGroupOverrideId: Long? = null
    ): CollectionImportSummary = withContext(Dispatchers.IO) {
        var cardJson: String? = null
        val extractedImages = mutableMapOf<String, File>()

        try {
            extractPackageEntries(sourceUri, extractedImages) { cardJson = it }

            val rawJson = cardJson ?: error("El archivo no es un paquete válido de Cardeck (falta card.json)")
            val payload = json.decodeFromString<SharedCollectionPayload>(rawJson)

            val existingGroups = dao.getGroupsSnapshot().filterNot { it.isUncategorized }.toMutableList()
            val groupIdByName = mutableMapOf<String, Long>()
            existingGroups.forEach { groupIdByName[it.name.trim().lowercase()] = it.id }

            var groupsCreated = 0
            if (targetGroupOverrideId != null) {
                if (targetGroupOverrideId == CardGroupEntity.UNCATEGORIZED_ID) {
                    dao.insertGroupIfAbsent(CardGroupEntity.uncategorized())
                }
            } else {
                var nextSortOrder = (existingGroups.maxOfOrNull { it.sortOrder } ?: -1) + 1
                for (meta in payload.groups) {
                    val cleanName = meta.name.trim()
                    if (cleanName.isEmpty()) continue
                    val key = cleanName.lowercase()
                    if (key !in groupIdByName) {
                        val insertedId = dao.insertGroup(
                            CardGroupEntity(
                                name = cleanName,
                                iconKey = meta.iconKey.ifBlank { "work" },
                                accentColorHex = meta.accentColorHex.ifBlank { "#14B8A6" },
                                sortOrder = nextSortOrder++
                            )
                        )
                        groupIdByName[key] = insertedId
                        groupsCreated++
                    }
                }
            }

            val defaultGroupId = targetGroupOverrideId
                ?: payload.groups.firstOrNull()?.name?.trim()?.lowercase()?.let { groupIdByName[it] }
                ?: CardGroupEntity.UNCATEGORIZED_ID
            val existingCards = dao.getAllCardsSnapshot().toMutableList()
            val usedImageFiles = mutableSetOf<String>()
            var cardsImported = 0
            var cardsUpdated = 0
            var firstCardId: Long? = null

            for (item in payload.cards) {
                val resolvedGroupIds = if (targetGroupOverrideId != null) {
                    listOf(targetGroupOverrideId)
                } else {
                    item.groupNames
                        .mapNotNull { groupIdByName[it.trim().lowercase()] }
                        .distinct()
                        .ifEmpty { listOf(defaultGroupId) }
                }
                if (CardGroupEntity.UNCATEGORIZED_ID in resolvedGroupIds) {
                    dao.insertGroupIfAbsent(CardGroupEntity.uncategorized())
                }

                val newFrontFile = item.frontImageEntry?.let { extractedImages[it] }
                val newBackFile = item.backImageEntry?.let { extractedImages[it] }
                val newFrontPath = newFrontFile?.absolutePath
                val newBackPath = newBackFile?.absolutePath

                val matched = if (updateMatchingCards) {
                    CardUidGenerator.findMatchingCard(
                        incomingUid = item.cardUid,
                        incomingPhones = item.phones,
                        existingCards = existingCards
                    )
                } else {
                    null
                }

                if (matched != null) {
                    val mergedPhones = item.phones.ifEmpty { matched.phones }
                    val resolvedUid = CardUidGenerator.generate(
                        phones = mergedPhones,
                        existingUid = item.cardUid.ifBlank { matched.cardUid }
                    )
                    val mergedGroupIds = (matched.groupIds.filter { it != CardGroupEntity.UNCATEGORIZED_ID } +
                        resolvedGroupIds.filter { it != CardGroupEntity.UNCATEGORIZED_ID })
                        .distinct()
                        .ifEmpty { resolvedGroupIds }

                    val updated = matched.copy(
                        cardUid = resolvedUid,
                        groupId = mergedGroupIds.first(),
                        groupIdsJson = BusinessCardEntity.encodeLongList(mergedGroupIds),
                        frontImagePath = newFrontPath ?: matched.frontImagePath,
                        backImagePath = newBackPath ?: matched.backImagePath,
                        accentColorHex = item.accentColorHex.ifBlank { matched.accentColorHex },
                        fullName = item.fullName.trim().ifBlank { matched.fullName },
                        jobTitle = item.jobTitle.trim().ifBlank { matched.jobTitle },
                        company = item.company.trim().ifBlank { matched.company },
                        phonesJson = BusinessCardEntity.encodeStringList(mergedPhones),
                        bankAccountsJson = BusinessCardEntity.encodeStringList(item.bankAccounts.ifEmpty { matched.bankAccounts }),
                        interbankAccountsJson = BusinessCardEntity.encodeStringList(item.interbankAccounts.ifEmpty { matched.interbankAccounts }),
                        emailsJson = BusinessCardEntity.encodeStringList(item.emails.ifEmpty { matched.emails }),
                        websitesJson = BusinessCardEntity.encodeStringList(item.websites.ifEmpty { matched.websites }),
                        socialsJson = BusinessCardEntity.encodeStringList(item.socials.ifEmpty { matched.socials }),
                        qrCodesJson = BusinessCardEntity.encodeStringList(item.qrCodes.ifEmpty { matched.qrCodes }),
                        address = item.address.trim().ifBlank { matched.address },
                        notes = "",
                        notesJson = BusinessCardEntity.encodeNotesList(
                            mergeLocalAndIncomingNotes(
                                localNotes = matched.noteItems,
                                incomingNotes = resolveIncomingSharedNotes(item.noteItems, item.notes)
                            )
                        ),
                        rawFrontText = item.rawFrontText.ifBlank { matched.rawFrontText },
                        rawBackText = item.rawBackText.ifBlank { matched.rawBackText },
                        updatedAt = System.currentTimeMillis()
                    )
                    dao.updateCard(updated)
                    if (newFrontPath != null) {
                        usedImageFiles += newFrontPath
                        if (!matched.frontImagePath.isNullOrBlank() && matched.frontImagePath != newFrontPath) {
                            runCatching { File(matched.frontImagePath).delete() }
                        }
                    }
                    if (newBackPath != null) {
                        usedImageFiles += newBackPath
                        if (!matched.backImagePath.isNullOrBlank() && matched.backImagePath != newBackPath) {
                            runCatching { File(matched.backImagePath).delete() }
                        }
                    }
                    val idxInCache = existingCards.indexOfFirst { it.id == matched.id }
                    if (idxInCache >= 0) existingCards[idxInCache] = updated
                    if (firstCardId == null) firstCardId = updated.id
                    cardsUpdated++
                } else {
                    val now = System.currentTimeMillis()
                    val resolvedUid = CardUidGenerator.generate(
                        phones = item.phones,
                        existingUid = item.cardUid
                    )
                    val inserted = BusinessCardEntity(
                        cardUid = resolvedUid,
                        groupId = resolvedGroupIds.first(),
                        groupIdsJson = BusinessCardEntity.encodeLongList(resolvedGroupIds),
                        frontImagePath = newFrontPath,
                        backImagePath = newBackPath,
                        accentColorHex = item.accentColorHex,
                        fullName = item.fullName.trim(),
                        jobTitle = item.jobTitle.trim(),
                        company = item.company.trim(),
                        phonesJson = BusinessCardEntity.encodeStringList(item.phones),
                        bankAccountsJson = BusinessCardEntity.encodeStringList(item.bankAccounts),
                        interbankAccountsJson = BusinessCardEntity.encodeStringList(item.interbankAccounts),
                        emailsJson = BusinessCardEntity.encodeStringList(item.emails),
                        websitesJson = BusinessCardEntity.encodeStringList(item.websites),
                        socialsJson = BusinessCardEntity.encodeStringList(item.socials),
                        qrCodesJson = BusinessCardEntity.encodeStringList(item.qrCodes),
                        address = item.address.trim(),
                        notes = "",
                        notesJson = BusinessCardEntity.encodeNotesList(
                            resolveIncomingSharedNotes(item.noteItems, item.notes)
                        ),
                        rawFrontText = item.rawFrontText,
                        rawBackText = item.rawBackText,
                        isFavorite = false,
                        createdAt = now,
                        updatedAt = now
                    )
                    val newId = dao.insertCard(inserted)
                    if (newFrontPath != null) usedImageFiles += newFrontPath
                    if (newBackPath != null) usedImageFiles += newBackPath
                    existingCards += inserted.copy(id = newId)
                    if (firstCardId == null) firstCardId = newId
                    cardsImported++
                }
            }

            // Limpiar imágenes que no se hayan usado
            extractedImages.values.forEach { file ->
                if (file.absolutePath !in usedImageFiles) {
                    runCatching { file.delete() }
                }
            }

            CollectionImportSummary(
                groupsCreated = groupsCreated,
                cardsImported = cardsImported,
                cardsUpdated = cardsUpdated,
                firstCardId = firstCardId
            )
        } catch (e: Exception) {
            extractedImages.values.forEach { file -> runCatching { file.delete() } }
            throw e
        }
    }

    private fun writeZipPackage(
        outFile: File,
        jsonBytes: ByteArray,
        imageFiles: Map<String, File>
    ) {
        FileOutputStream(outFile).use { fos ->
            ZipOutputStream(fos).use { zos ->
                zos.putNextEntry(ZipEntry(CARD_JSON_ENTRY))
                zos.write(jsonBytes)
                zos.closeEntry()

                imageFiles.forEach { (entryName, file) ->
                    zos.putNextEntry(ZipEntry(entryName))
                    FileInputStream(file).use { fis -> fis.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }

    private fun extractPackageEntries(
        sourceUri: Uri,
        extractedImages: MutableMap<String, File>,
        onCardJson: (String) -> Unit
    ) {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val safeName = entry.name
                    if (!entry.isDirectory && !safeName.contains("..")) {
                        when {
                            safeName == CARD_JSON_ENTRY -> {
                                onCardJson(zis.readBytes().toString(Charsets.UTF_8))
                            }
                            safeName.startsWith("images/") -> {
                                val destFile = File(cardsDir, "card_${UUID.randomUUID()}.jpg")
                                FileOutputStream(destFile).use { fos -> zis.copyTo(fos) }
                                extractedImages[safeName] = destFile
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: error("No se pudo abrir el archivo .cardeck")
    }

    private fun buildFileShareIntent(
        outFile: File,
        subject: String,
        text: String,
        chooserTitle: String
    ): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newUri(context.contentResolver, outFile.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    private fun buildVCardContent(card: BusinessCardEntity): String {
        val lines = mutableListOf<String>()
        lines += "BEGIN:VCARD"
        lines += "VERSION:3.0"

        val displayName = card.fullName.ifBlank { card.displayTitle }
        lines += "FN:${escapeVCard(displayName)}"

        val parts = card.fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val (firstName, lastName) = when {
            parts.size >= 2 -> parts.first() to parts.drop(1).joinToString(" ")
            parts.size == 1 -> parts.first() to ""
            else -> displayName to ""
        }
        lines += "N:${escapeVCard(lastName)};${escapeVCard(firstName)};;;"

        if (card.company.isNotBlank()) {
            lines += "ORG:${escapeVCard(card.company)}"
        }
        if (card.jobTitle.isNotBlank()) {
            lines += "TITLE:${escapeVCard(card.jobTitle)}"
        }
        card.phones.forEachIndexed { idx, phone ->
            val type = if (idx == 0) "CELL,VOICE" else "WORK,VOICE"
            lines += "TEL;TYPE=$type:${escapeVCard(phone)}"
        }
        card.emails.forEach { email ->
            lines += "EMAIL;TYPE=INTERNET:${escapeVCard(email)}"
        }
        card.websites.forEach { web ->
            val url = if (web.startsWith("http", ignoreCase = true)) web else "https://$web"
            lines += "URL:${escapeVCard(url)}"
        }
        if (card.address.isNotBlank()) {
            lines += "ADR;TYPE=WORK:;;${escapeVCard(card.address)};;;;"
        }

        val noteSections = buildList {
            if (card.shareableNotesText.isNotBlank()) add(card.shareableNotesText)
            if (card.bankAccounts.isNotEmpty()) {
                add("Cuentas bancarias:\n" + card.bankAccounts.joinToString("\n"))
            }
            if (card.interbankAccounts.isNotEmpty()) {
                add("Cuentas interbancarias (CCI):\n" + card.interbankAccounts.joinToString("\n"))
            }
            if (card.socials.isNotEmpty()) {
                add("Redes sociales:\n" + card.socials.joinToString("\n"))
            }
            if (card.qrCodes.isNotEmpty()) {
                add("Códigos QR:\n" + card.qrCodes.joinToString("\n"))
            }
        }
        if (noteSections.isNotEmpty()) {
            lines += "NOTE:${escapeVCard(noteSections.joinToString("\n\n"))}"
        }

        // Incluir miniatura JPEG del anverso (o reverso si falta) para apps de Contactos
        val photoBase64 = encodeThumbnailBase64(card.frontImagePath ?: card.backImagePath)
        if (!photoBase64.isNullOrBlank()) {
            lines += foldVCardLine("PHOTO;ENCODING=b;TYPE=JPEG:$photoBase64")
        }

        lines += "END:VCARD"
        return lines.joinToString("\r\n") + "\r\n"
    }

    private fun encodeThumbnailBase64(path: String?): String? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxDim = 480
            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return null

            val scale = minOf(1f, maxDim.toFloat() / max(decoded.width, decoded.height).toFloat())
            val finalBitmap = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).roundToInt().coerceAtLeast(1),
                    (decoded.height * scale).roundToInt().coerceAtLeast(1),
                    true
                ).also { if (it != decoded) decoded.recycle() }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 72, out)
            finalBitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun escapeVCard(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace("\r", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")
    }

    private fun foldVCardLine(line: String, maxLen: Int = 74): String {
        if (line.length <= maxLen) return line
        val sb = StringBuilder()
        var idx = 0
        while (idx < line.length) {
            val end = (idx + maxLen).coerceAtMost(line.length)
            if (idx > 0) sb.append("\r\n ")
            sb.append(line, idx, end)
            idx = end
        }
        return sb.toString()
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .take(48)
        return cleaned.ifBlank { "tarjeta_cardeck" }
    }

    private fun pruneOldSharedFiles() {
        val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
        shareDir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    companion object {
        const val CARD_JSON_ENTRY = "card.json"
        const val TYPE_SINGLE_CARD = "cardeck_card"
        const val TYPE_COLLECTION = "cardeck_collection"
        const val SCOPE_FOLDER = "folder"
        const val SCOPE_DECK = "deck"

        private val packageJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        internal fun resolveIncomingSharedNotes(
            noteItems: List<CardNote>,
            legacyNotes: String
        ): List<CardNote> {
            val unlocked = noteItems
                .filter { !it.isLocked && it.content.isNotBlank() }
                .map { note ->
                    note.copy(
                        id = note.id.ifBlank { UUID.randomUUID().toString() },
                        content = note.content.trim(),
                        isLocked = false
                    )
                }
            if (unlocked.isNotEmpty()) return unlocked
            val trimmedLegacy = legacyNotes.trim()
            return if (trimmedLegacy.isNotEmpty()) {
                listOf(CardNote(content = trimmedLegacy, isLocked = false))
            } else {
                emptyList()
            }
        }

        internal fun mergeLocalAndIncomingNotes(
            localNotes: List<CardNote>,
            incomingNotes: List<CardNote>
        ): List<CardNote> {
            if (incomingNotes.isEmpty()) return localNotes
            val existingContents = localNotes.map { it.content.trim() }.toSet()
            val newUnique = incomingNotes.filter { it.content.trim() !in existingContents }
            return localNotes + newUnique
        }

        internal fun encodeSingleCardJson(payload: SharedCardPayload): String =
            packageJson.encodeToString(payload)

        internal fun encodeCollectionJson(payload: SharedCollectionPayload): String =
            packageJson.encodeToString(payload)

        internal fun decodeInspectedPackage(rawJson: String): InspectedCardeckPackage {
            val rootObj = runCatching {
                packageJson.parseToJsonElement(rawJson).jsonObject
            }.getOrNull()
            val rootType = rootObj?.get("type")?.jsonPrimitive?.content
            val hasCollectionFields = rootObj != null &&
                ("cards" in rootObj || "groups" in rootObj || "scope" in rootObj)

            return if (rootType == TYPE_COLLECTION || (rootType.isNullOrBlank() && hasCollectionFields)) {
                InspectedCardeckPackage.Collection(
                    packageJson.decodeFromString<SharedCollectionPayload>(rawJson)
                )
            } else {
                InspectedCardeckPackage.SingleCard(
                    packageJson.decodeFromString<SharedCardPayload>(rawJson)
                )
            }
        }
    }
}

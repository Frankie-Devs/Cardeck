// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import android.content.Context
import android.net.Uri
import com.frankie.dev.cardeck.ui.model.AppThemeMode
import com.frankie.dev.cardeck.ui.model.AppearanceSettings
import com.frankie.dev.cardeck.ui.model.CardViewMode
import com.frankie.dev.cardeck.ui.model.Cascade3DSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupAppSettings(
    val themeMode: String = AppThemeMode.DARK.name,
    val pureBlackBackground: Boolean = false,
    val dynamicColors: Boolean = false,
    val accentHex: String = "#14B8A6",
    val adaptiveAccentContrast: Boolean = true,
    val recentColors: List<String> = emptyList(),
    val viewMode: String = CardViewMode.CASCADE.name,
    val baseTiltDeg: Float = 6f,
    val depthTiltStepDeg: Float = 3.5f,
    val cardSpacingDp: Float = 58f,
    val depthScaleStep: Float = 0.03f,
    val cameraDistance: Float = 14f
) {
    fun toAppearanceSettings(): AppearanceSettings = AppearanceSettings(
        themeMode = runCatching { AppThemeMode.valueOf(themeMode) }.getOrDefault(AppThemeMode.DARK),
        pureBlackBackground = pureBlackBackground,
        dynamicColors = dynamicColors,
        accentHex = accentHex.ifBlank { "#14B8A6" },
        adaptiveAccentContrast = adaptiveAccentContrast,
        recentColors = recentColors.filter { it.startsWith("#") && it.length == 7 }.take(5)
    )

    fun toCascade3DSettings(): Cascade3DSettings = Cascade3DSettings(
        viewMode = runCatching { CardViewMode.valueOf(viewMode) }.getOrDefault(CardViewMode.CASCADE),
        baseTiltDeg = baseTiltDeg.coerceIn(0f, 24f),
        depthTiltStepDeg = depthTiltStepDeg.coerceIn(0f, 8f),
        cardSpacingDp = cardSpacingDp.coerceIn(34f, 92f),
        depthScaleStep = depthScaleStep.coerceIn(0f, 0.06f),
        cameraDistance = cameraDistance.coerceIn(6f, 24f)
    )

    companion object {
        fun from(
            appearance: AppearanceSettings,
            cascade: Cascade3DSettings
        ): BackupAppSettings = BackupAppSettings(
            themeMode = appearance.themeMode.name,
            pureBlackBackground = appearance.pureBlackBackground,
            dynamicColors = appearance.dynamicColors,
            accentHex = appearance.accentHex,
            adaptiveAccentContrast = appearance.adaptiveAccentContrast,
            recentColors = appearance.recentColors.take(5),
            viewMode = cascade.viewMode.name,
            baseTiltDeg = cascade.baseTiltDeg,
            depthTiltStepDeg = cascade.depthTiltStepDeg,
            cardSpacingDp = cascade.cardSpacingDp,
            depthScaleStep = cascade.depthScaleStep,
            cameraDistance = cascade.cameraDistance
        )
    }
}

@Serializable
data class BackupPayload(
    val formatVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val groups: List<BackupGroup> = emptyList(),
    val cards: List<BackupCard> = emptyList(),
    val settings: BackupAppSettings? = null
)

@Serializable
data class BackupGroup(
    val id: Long,
    val name: String,
    val iconKey: String,
    val accentColorHex: String,
    val sortOrder: Int,
    val createdAt: Long
)

@Serializable
data class BackupCard(
    val cardUid: String = "",
    val groupId: Long,
    val groupIdsJson: String = "[]",
    val frontImageEntry: String? = null,
    val backImageEntry: String? = null,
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
)

data class BackupSummary(
    val groupsCount: Int,
    val cardsCount: Int,
    val imagesCount: Int,
    val restoredAppearance: AppearanceSettings? = null,
    val restoredCascade: Cascade3DSettings? = null
)

/**
 * Exporta e importa un archivo .zip completo con todos los grupos, tarjetas, fotos (frente/reverso)
 * y la configuración completa de la aplicación (apariencia, tema, acento y vista 3D).
 */
class CardeckBackupManager(
    private val context: Context,
    private val dao: CardeckDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val cardsDir: File
        get() = File(context.filesDir, "cards").apply { if (!exists()) mkdirs() }

    suspend fun exportToUri(
        targetUri: Uri,
        cards: List<BusinessCardEntity>,
        appearance: AppearanceSettings,
        cascade: Cascade3DSettings
    ): BackupSummary =
        withContext(Dispatchers.IO) {
            val hasUncategorized = cards.any { CardGroupEntity.UNCATEGORIZED_ID in it.groupIds }
            val groups = dao.getGroupsSnapshot()
                .filter { !it.isUncategorized || hasUncategorized }
            val backupGroups = groups.map {
                BackupGroup(
                    id = it.id,
                    name = it.name,
                    iconKey = it.iconKey,
                    accentColorHex = it.accentColorHex,
                    sortOrder = it.sortOrder,
                    createdAt = it.createdAt
                )
            }

            val imageFilesToPack = linkedMapOf<String, File>()
            val backupCards = cards.mapIndexed { idx, card ->
                val frontEntry = card.frontImagePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) {
                        val entryName = "images/card_${idx}_front.jpg"
                        imageFilesToPack[entryName] = f
                        entryName
                    } else null
                }
                val backEntry = card.backImagePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) {
                        val entryName = "images/card_${idx}_back.jpg"
                        imageFilesToPack[entryName] = f
                        entryName
                    } else null
                }

                BackupCard(
                    cardUid = card.cardUid.ifBlank { CardUidGenerator.generate(card.phones) },
                    groupId = card.groupId,
                    groupIdsJson = card.groupIdsJson,
                    frontImageEntry = frontEntry,
                    backImageEntry = backEntry,
                    accentColorHex = card.accentColorHex,
                    fullName = card.fullName,
                    jobTitle = card.jobTitle,
                    company = card.company,
                    phonesJson = card.phonesJson,
                    bankAccountsJson = card.bankAccountsJson,
                    interbankAccountsJson = card.interbankAccountsJson,
                    emailsJson = card.emailsJson,
                    websitesJson = card.websitesJson,
                    socialsJson = card.socialsJson,
                    qrCodesJson = card.qrCodesJson,
                    address = card.address,
                    notes = card.notes,
                    notesJson = card.notesJson,
                    rawFrontText = card.rawFrontText,
                    rawBackText = card.rawBackText,
                    isFavorite = card.isFavorite,
                    sortOrder = card.sortOrder,
                    createdAt = card.createdAt,
                    updatedAt = card.updatedAt
                )
            }

            val payload = BackupPayload(
                formatVersion = 2,
                groups = backupGroups,
                cards = backupCards,
                settings = BackupAppSettings.from(appearance, cascade)
            )
            val payloadBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)

            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                ZipOutputStream(os).use { zos ->
                    zos.putNextEntry(ZipEntry("backup.json"))
                    zos.write(payloadBytes)
                    zos.closeEntry()

                    imageFilesToPack.forEach { (entryName, file) ->
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } ?: error("No se pudo abrir el archivo de destino")

            BackupSummary(
                groupsCount = backupGroups.size,
                cardsCount = backupCards.size,
                imagesCount = imageFilesToPack.size
            )
        }

    suspend fun importFromUri(sourceUri: Uri): BackupSummary =
        withContext(Dispatchers.IO) {
            var jsonContent: String? = null
            val extractedImages = mutableMapOf<String, File>()

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && !entry.name.contains("..")) {
                            when {
                                entry.name == "backup.json" -> {
                                    jsonContent = zis.readBytes().toString(Charsets.UTF_8)
                                }
                                entry.name.startsWith("images/") -> {
                                    val destFile = File(cardsDir, "card_${UUID.randomUUID()}.jpg")
                                    FileOutputStream(destFile).use { fos -> zis.copyTo(fos) }
                                    extractedImages[entry.name] = destFile
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("No se pudo leer el archivo de respaldo")

            val rawJson = jsonContent ?: error("El archivo .zip no contiene backup.json")
            val payload = json.decodeFromString<BackupPayload>(rawJson)

            // Mapear grupos existentes por nombre (case-insensitive) o crear los que falten
            val existingGroups = dao.getGroupsSnapshot().toMutableList()
            val oldToNewGroupId = mutableMapOf<Long, Long>()

            for (bg in payload.groups) {
                if (bg.id == CardGroupEntity.UNCATEGORIZED_ID || bg.iconKey == CardGroupEntity.UNCATEGORIZED_ICON_KEY) {
                    dao.insertGroupIfAbsent(CardGroupEntity.uncategorized())
                    oldToNewGroupId[bg.id] = CardGroupEntity.UNCATEGORIZED_ID
                    continue
                }
                val match = existingGroups.firstOrNull { !it.isUncategorized && it.name.equals(bg.name, ignoreCase = true) }
                if (match != null) {
                    oldToNewGroupId[bg.id] = match.id
                } else {
                    val insertedId = dao.insertGroup(
                        CardGroupEntity(
                            name = bg.name,
                            iconKey = bg.iconKey,
                            accentColorHex = bg.accentColorHex,
                            sortOrder = existingGroups.count { !it.isUncategorized },
                            createdAt = bg.createdAt
                        )
                    )
                    oldToNewGroupId[bg.id] = insertedId
                    existingGroups.add(
                        CardGroupEntity(
                            id = insertedId,
                            name = bg.name,
                            iconKey = bg.iconKey,
                            accentColorHex = bg.accentColorHex,
                            sortOrder = existingGroups.count { !it.isUncategorized }
                        )
                    )
                }
            }

            val fallbackGroupId = existingGroups.firstOrNull { !it.isUncategorized }?.id
                ?: dao.insertGroup(CardGroupEntity(name = "General", iconKey = "work"))

            var importedCards = 0
            for (bc in payload.cards) {
                val targetGroupId = oldToNewGroupId[bc.groupId] ?: fallbackGroupId
                val mappedGroupIds = BusinessCardEntity.decodeLongList(bc.groupIdsJson)
                    .mapNotNull { oldToNewGroupId[it] }
                    .distinct()
                    .ifEmpty { listOf(targetGroupId) }
                val primaryGroupId = mappedGroupIds.first()
                val frontPath = bc.frontImageEntry?.let { extractedImages[it]?.absolutePath }
                val backPath = bc.backImageEntry?.let { extractedImages[it]?.absolutePath }

                val resolvedCardUid = bc.cardUid.ifBlank {
                    CardUidGenerator.generate(BusinessCardEntity.decodeStringList(bc.phonesJson))
                }
                dao.insertCard(
                    BusinessCardEntity(
                        cardUid = resolvedCardUid,
                        groupId = primaryGroupId,
                        groupIdsJson = BusinessCardEntity.encodeLongList(mappedGroupIds),
                        frontImagePath = frontPath,
                        backImagePath = backPath,
                        accentColorHex = bc.accentColorHex,
                        fullName = bc.fullName,
                        jobTitle = bc.jobTitle,
                        company = bc.company,
                        phonesJson = bc.phonesJson,
                        bankAccountsJson = bc.bankAccountsJson,
                        interbankAccountsJson = bc.interbankAccountsJson,
                        emailsJson = bc.emailsJson,
                        websitesJson = bc.websitesJson,
                        socialsJson = bc.socialsJson,
                        qrCodesJson = bc.qrCodesJson,
                        address = bc.address,
                        notes = bc.notes,
                        notesJson = bc.notesJson,
                        rawFrontText = bc.rawFrontText,
                        rawBackText = bc.rawBackText,
                        isFavorite = bc.isFavorite,
                        sortOrder = bc.sortOrder,
                        createdAt = bc.createdAt,
                        updatedAt = bc.updatedAt
                    )
                )
                importedCards++
            }

            BackupSummary(
                groupsCount = payload.groups.size,
                cardsCount = importedCards,
                imagesCount = extractedImages.size,
                restoredAppearance = payload.settings?.toAppearanceSettings(),
                restoredCascade = payload.settings?.toCascade3DSettings()
            )
        }
}

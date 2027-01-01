// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.frankie.dev.cardeck.data.BusinessCardEntity
import com.frankie.dev.cardeck.data.CardGroupEntity
import com.frankie.dev.cardeck.data.CardImageStorage
import com.frankie.dev.cardeck.data.CardNote
import com.frankie.dev.cardeck.data.CardShareManager
import com.frankie.dev.cardeck.data.CardUidGenerator
import com.frankie.dev.cardeck.data.CardeckBackupManager
import com.frankie.dev.cardeck.data.CardeckDatabase
import com.frankie.dev.cardeck.data.InspectedCardeckPackage
import com.frankie.dev.cardeck.data.SharedCardPayload
import com.frankie.dev.cardeck.data.SharedCollectionPayload
import com.frankie.dev.cardeck.data.SharedGroupMeta
import com.frankie.dev.cardeck.ocr.CardAutoCropper
import com.frankie.dev.cardeck.ocr.CardOcrProcessor
import com.frankie.dev.cardeck.ocr.CardQrProcessor
import com.frankie.dev.cardeck.transfer.CardTransferKind
import com.frankie.dev.cardeck.transfer.CardTransferLink
import com.frankie.dev.cardeck.transfer.CardTransferProtocol
import com.frankie.dev.cardeck.transfer.CardTransferState
import com.frankie.dev.cardeck.transfer.NearbyCardTransferManager
import com.frankie.dev.cardeck.transfer.RelayTransferClient
import com.frankie.dev.cardeck.ui.model.AppThemeMode
import com.frankie.dev.cardeck.ui.model.AppearancePreferences
import com.frankie.dev.cardeck.ui.model.AppearanceSettings
import com.frankie.dev.cardeck.ui.model.Cascade3DPreferences
import com.frankie.dev.cardeck.ui.model.Cascade3DSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PendingPackageImport {
    val uri: Uri

    data class SingleCard(
        override val uri: Uri,
        val payload: SharedCardPayload,
        val resolvedUid: String,
        val matchingCard: BusinessCardEntity? = null,
        val forceCreateNew: Boolean = false
    ) : PendingPackageImport

    data class Collection(
        override val uri: Uri,
        val payload: SharedCollectionPayload,
        val matchingCardsCount: Int
    ) : PendingPackageImport
}

private sealed interface NearbySendTarget {
    data class SingleCard(val card: BusinessCardEntity) : NearbySendTarget
    data class Folder(val group: CardGroupEntity) : NearbySendTarget
    data object FullDeck : NearbySendTarget
}

data class CardeckUiState(
    val groups: List<CardGroupEntity> = emptyList(),
    val normalGroups: List<CardGroupEntity> = emptyList(),
    val allCards: List<BusinessCardEntity> = emptyList(),
    val filteredCards: List<BusinessCardEntity> = emptyList(),
    val cardsByGroup: Map<Long, List<BusinessCardEntity>> = emptyMap(),
    val focusedCardId: Long? = null,
    val isCardFlipped: Boolean = false,
    val searchQuery: String = "",
    val appearance: AppearanceSettings = AppearanceSettings(),
    val cascadeSettings: Cascade3DSettings = Cascade3DSettings.PRESET_SOFT_3D,
    val isProcessing: Boolean = false,
    val processingMessage: String = "",
    val snackbarMessage: String? = null
) {
    val focusedCard: BusinessCardEntity?
        get() = focusedCardId?.let { id -> allCards.firstOrNull { it.id == id } }
}

class CardeckViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = CardeckDatabase.getInstance(application).dao()
    private val imageStorage = CardImageStorage(application)
    private val ocrProcessor = CardOcrProcessor(application)
    private val backupManager = CardeckBackupManager(application, dao)
    private val shareManager = CardShareManager(application, dao)
    private val nearbyTransfer = NearbyCardTransferManager(application)
    private val relayClient = RelayTransferClient(application)
    private val appearancePrefs = AppearancePreferences(application)
    private val cascadePrefs = Cascade3DPreferences(application)

    private val _pendingPackageImport = MutableStateFlow<PendingPackageImport?>(null)
    val pendingPackageImport: StateFlow<PendingPackageImport?> = _pendingPackageImport.asStateFlow()

    val transferState: StateFlow<CardTransferState> = nearbyTransfer.state
    val isRelayConfigured: Boolean get() = relayClient.isConfigured

    private var lastSendTarget: NearbySendTarget? = null
    private var lastReceiveSessionToken: String? = null
    private var lastReceiveKind: CardTransferKind = CardTransferKind.CARD

    private val _focusedCardId = MutableStateFlow<Long?>(null)
    private val _isCardFlipped = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _appearance = MutableStateFlow(appearancePrefs.load())
    private val _cascadeSettings = MutableStateFlow(cascadePrefs.load())
    private val _processingState = MutableStateFlow(Pair(false, ""))
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CardeckUiState> = combine(
        dao.observeGroups(),
        dao.observeAllCards(),
        _focusedCardId,
        _isCardFlipped,
        _searchQuery,
        _appearance,
        _cascadeSettings,
        _processingState,
        _snackbarMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawGroups = values[0] as List<CardGroupEntity>
        @Suppress("UNCHECKED_CAST")
        val cards = values[1] as List<BusinessCardEntity>
        val focusedId = values[2] as Long?
        val isFlipped = values[3] as Boolean
        val query = values[4] as String
        val appearance = values[5] as AppearanceSettings
        val cascadeSettings = values[6] as Cascade3DSettings
        @Suppress("UNCHECKED_CAST")
        val processing = values[7] as Pair<Boolean, String>
        val snackbar = values[8] as String?

        val validGroupIds = rawGroups.map { it.id }.toSet()
        val cardsGrouped = buildMap<Long, MutableList<BusinessCardEntity>> {
            for (card in cards) {
                val assigned = card.groupIds.filter {
                    it == CardGroupEntity.UNCATEGORIZED_ID || it in validGroupIds
                }
                val effectiveIds = assigned.ifEmpty { listOf(CardGroupEntity.UNCATEGORIZED_ID) }
                for (gid in effectiveIds.distinct()) {
                    getOrPut(gid) { mutableListOf() }.add(card)
                }
            }
        }
        val normalGroups = rawGroups
            .filterNot { it.isUncategorized }
            .sortedWith(compareBy<CardGroupEntity> { it.sortOrder }.thenBy { it.createdAt })
        val hasUncategorizedCards = !cardsGrouped[CardGroupEntity.UNCATEGORIZED_ID].isNullOrEmpty()
        val visibleGroups = if (hasUncategorizedCards) {
            listOf(CardGroupEntity.uncategorized()) + normalGroups
        } else {
            normalGroups
        }

        val filteredCards = if (query.isBlank()) {
            cards
        } else {
            val q = query.trim().lowercase()
            cards.filter { card ->
                card.fullName.lowercase().contains(q) ||
                    card.company.lowercase().contains(q) ||
                    card.jobTitle.lowercase().contains(q) ||
                    card.phonesJson.lowercase().contains(q) ||
                    card.bankAccountsJson.lowercase().contains(q) ||
                    card.interbankAccountsJson.lowercase().contains(q) ||
                    card.emailsJson.lowercase().contains(q) ||
                    card.allNotesSearchText.lowercase().contains(q) ||
                    card.rawFrontText.lowercase().contains(q) ||
                    card.rawBackText.lowercase().contains(q)
            }
        }

        CardeckUiState(
            groups = visibleGroups,
            normalGroups = normalGroups,
            allCards = cards,
            filteredCards = filteredCards,
            cardsByGroup = cardsGrouped,
            focusedCardId = focusedId,
            isCardFlipped = isFlipped,
            searchQuery = query,
            appearance = appearance,
            cascadeSettings = cascadeSettings,
            isProcessing = processing.first,
            processingMessage = processing.second,
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CardeckUiState()
    )

    init {
        ensureDefaultGroups()
        backfillMissingCardUids()
    }

    private fun backfillMissingCardUids() {
        viewModelScope.launch(Dispatchers.IO) {
            val cards = dao.getAllCardsSnapshot()
            for (card in cards) {
                if (card.cardUid.isBlank()) {
                    val uid = CardUidGenerator.generate(card.phones)
                    dao.updateCard(card.copy(cardUid = uid))
                }
            }
        }
    }

    private fun ensureDefaultGroups() {
        viewModelScope.launch {
            if (dao.getNormalGroupCount() == 0) {
                dao.insertGroup(
                    CardGroupEntity(
                        name = "Trabajo",
                        iconKey = "work",
                        accentColorHex = "#14B8A6",
                        sortOrder = 0
                    )
                )
                dao.insertGroup(
                    CardGroupEntity(
                        name = "Clientes",
                        iconKey = "clients",
                        accentColorHex = "#38BDF8",
                        sortOrder = 1
                    )
                )
                dao.insertGroup(
                    CardGroupEntity(
                        name = "Personal",
                        iconKey = "personal",
                        accentColorHex = "#A855F7",
                        sortOrder = 2
                    )
                )
            }
        }
    }

    private fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        val next = transform(_appearance.value)
        _appearance.value = next
        appearancePrefs.save(next)
    }

    fun setThemeMode(mode: AppThemeMode) = updateAppearance { it.copy(themeMode = mode) }

    fun setPureBlackBackground(enabled: Boolean) = updateAppearance { it.copy(pureBlackBackground = enabled) }

    fun setDynamicColors(enabled: Boolean) = updateAppearance { it.copy(dynamicColors = enabled) }

    fun setAdaptiveContrast(enabled: Boolean) = updateAppearance { it.copy(adaptiveAccentContrast = enabled) }

    fun setAccentColor(color: Color, hex: String) = updateAppearance { current ->
        val normalized = hex.uppercase()
        val updatedRecents = (listOf(normalized) + current.recentColors.filterNot { it.equals(normalized, true) }).take(5)
        current.copy(
            dynamicColors = false,
            accentHex = normalized,
            recentColors = updatedRecents
        )
    }

    fun exportBackup(targetUri: Uri) {
        viewModelScope.launch {
            _processingState.value = true to "Creando archivo de respaldo..."
            try {
                val summary = backupManager.exportToUri(
                    targetUri = targetUri,
                    cards = uiState.value.allCards,
                    appearance = _appearance.value,
                    cascade = _cascadeSettings.value
                )
                _snackbarMessage.value = "Respaldo guardado (${summary.cardsCount} tarjetas, ${summary.imagesCount} fotos y configuración)"
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al exportar respaldo: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun importBackup(sourceUri: Uri) {
        viewModelScope.launch {
            _processingState.value = true to "Restaurando respaldo..."
            try {
                val summary = backupManager.importFromUri(sourceUri)
                summary.restoredAppearance?.let { restored ->
                    _appearance.value = restored
                    appearancePrefs.save(restored)
                }
                summary.restoredCascade?.let { restored ->
                    _cascadeSettings.value = restored
                    cascadePrefs.save(restored)
                }
                val configSuffix = if (summary.restoredAppearance != null) " y configuración" else ""
                _snackbarMessage.value = "Restaurado: ${summary.cardsCount} tarjetas, ${summary.groupsCount} grupos$configSuffix"
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al restaurar respaldo: ${e.message ?: "archivo inválido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun updateCascadeSettings(settings: Cascade3DSettings) {
        _cascadeSettings.value = settings
        cascadePrefs.save(settings)
    }

    fun resetCascadeSettings() {
        val defaultSettings = Cascade3DSettings.PRESET_SOFT_3D
        _cascadeSettings.value = defaultSettings
        cascadePrefs.save(defaultSettings)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun focusCard(cardId: Long) {
        _isCardFlipped.value = false
        _focusedCardId.value = cardId
    }

    fun clearFocus() {
        _focusedCardId.value = null
        _isCardFlipped.value = false
    }

    fun toggleFlip() {
        _isCardFlipped.update { !it }
    }

    fun setFlipped(flipped: Boolean) {
        _isCardFlipped.value = flipped
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun requestImportCard(uri: Uri) {
        viewModelScope.launch {
            _processingState.value = true to "Leyendo paquete (.cardeck)..."
            try {
                val existingCards = withContext(Dispatchers.IO) { dao.getAllCardsSnapshot() }
                when (val inspected = shareManager.inspectPackage(uri)) {
                    is InspectedCardeckPackage.SingleCard -> {
                        val payload = inspected.payload
                        val resolvedUid = CardUidGenerator.generate(
                            phones = payload.phones,
                            existingUid = payload.cardUid
                        )
                        val match = CardUidGenerator.findMatchingCard(
                            incomingUid = payload.cardUid.ifBlank { resolvedUid },
                            incomingPhones = payload.phones,
                            existingCards = existingCards
                        )
                        _pendingPackageImport.value = PendingPackageImport.SingleCard(
                            uri = uri,
                            payload = payload,
                            resolvedUid = resolvedUid,
                            matchingCard = match,
                            forceCreateNew = false
                        )
                    }
                    is InspectedCardeckPackage.Collection -> {
                        val payload = inspected.payload
                        val matchesCount = payload.cards.count { item ->
                            CardUidGenerator.findMatchingCard(
                                incomingUid = item.cardUid,
                                incomingPhones = item.phones,
                                existingCards = existingCards
                            ) != null
                        }
                        _pendingPackageImport.value = PendingPackageImport.Collection(
                            uri = uri,
                            payload = payload,
                            matchingCardsCount = matchesCount
                        )
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "No se pudo leer el paquete: ${e.message ?: "archivo inválido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun chooseImportAsNewCard() {
        _pendingPackageImport.update { current ->
            (current as? PendingPackageImport.SingleCard)?.copy(forceCreateNew = true) ?: current
        }
    }

    fun dismissImportCard() {
        _pendingPackageImport.value = null
    }

    fun updateExistingCardFromImport(
        pending: PendingPackageImport.SingleCard,
        focusAfterUpdate: Boolean = true
    ) {
        val existing = pending.matchingCard ?: return
        _pendingPackageImport.value = null
        viewModelScope.launch {
            _processingState.value = true to "Actualizando tarjeta..."
            try {
                val updated = shareManager.updateExistingCardFromUri(pending.uri, existing)
                if (focusAfterUpdate) {
                    _isCardFlipped.value = false
                    _focusedCardId.value = updated.id
                }
                _snackbarMessage.value = "Tarjeta \"${updated.displayTitle}\" actualizada"
            } catch (e: Exception) {
                _snackbarMessage.value = "No se pudo actualizar: ${e.message ?: "archivo inválido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun importSharedCard(uri: Uri, targetGroupId: Long, focusAfterImport: Boolean = true) {
        _pendingPackageImport.value = null
        viewModelScope.launch {
            _processingState.value = true to "Importando tarjeta..."
            try {
                val imported = shareManager.importSharedCardFromUri(uri, targetGroupId)
                if (focusAfterImport) {
                    _isCardFlipped.value = false
                    _focusedCardId.value = imported.id
                }
                _snackbarMessage.value = "Tarjeta \"${imported.displayTitle}\" importada"
            } catch (e: Exception) {
                _snackbarMessage.value = "No se pudo importar: ${e.message ?: "archivo inválido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun importSharedCardCreatingGroup(
        uri: Uri,
        groupMeta: SharedGroupMeta,
        focusAfterImport: Boolean = true
    ) {
        _pendingPackageImport.value = null
        viewModelScope.launch {
            _processingState.value = true to "Creando carpeta e importando tarjeta..."
            try {
                val imported = shareManager.importSharedCardCreatingGroup(uri, groupMeta)
                if (focusAfterImport) {
                    _isCardFlipped.value = false
                    _focusedCardId.value = imported.id
                }
                _snackbarMessage.value = "Tarjeta \"${imported.displayTitle}\" guardada en \"${groupMeta.name}\""
            } catch (e: Exception) {
                _snackbarMessage.value = "No se pudo importar: ${e.message ?: "archivo inválido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun importSharedCollection(
        pending: PendingPackageImport.Collection,
        updateMatchingCards: Boolean,
        targetGroupOverrideId: Long? = null
    ) {
        _pendingPackageImport.value = null
        viewModelScope.launch {
            _processingState.value = true to if (pending.payload.isFullDeck) {
                "Importando tarjetero..."
            } else {
                "Importando carpeta \"${pending.payload.title}\"..."
            }
            try {
                val summary = shareManager.importCollectionFromUri(
                    sourceUri = pending.uri,
                    updateMatchingCards = updateMatchingCards,
                    targetGroupOverrideId = targetGroupOverrideId
                )
                val parts = buildList {
                    if (summary.cardsImported > 0) add("${summary.cardsImported} importada(s)")
                    if (summary.cardsUpdated > 0) add("${summary.cardsUpdated} actualizada(s)")
                    if (summary.groupsCreated > 0) add("${summary.groupsCreated} carpeta(s) creada(s)")
                }.joinToString(" · ")
                _snackbarMessage.value = if (parts.isNotBlank()) {
                    "Paquete importado: $parts"
                } else {
                    "Paquete procesado"
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "No se pudo importar el paquete: ${e.message ?: "archivo inválido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun shareCardPackage(card: BusinessCardEntity, onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            _processingState.value = true to "Preparando tarjeta (.cardeck)..."
            try {
                val intent = shareManager.createCardPackageShareIntent(card)
                onReady(intent)
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al compartir tarjeta: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun shareFolderPackage(group: CardGroupEntity, onReady: (Intent) -> Unit) {
        val folderCards = uiState.value.cardsByGroup[group.id].orEmpty()
        if (folderCards.isEmpty()) {
            _snackbarMessage.value = "La carpeta \"${group.name}\" no tiene tarjetas para compartir"
            return
        }
        viewModelScope.launch {
            _processingState.value = true to "Preparando carpeta \"${group.name}\"..."
            try {
                val intent = shareManager.createFolderPackageShareIntent(group, folderCards)
                onReady(intent)
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al compartir carpeta: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun shareDeckPackage(onReady: (Intent) -> Unit) {
        val allCards = uiState.value.allCards
        if (allCards.isEmpty()) {
            _snackbarMessage.value = "No hay tarjetas en el tarjetero para compartir"
            return
        }
        viewModelScope.launch {
            _processingState.value = true to "Preparando tarjetero completo..."
            try {
                val intent = shareManager.createDeckPackageShareIntent(uiState.value.normalGroups, allCards)
                onReady(intent)
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al compartir tarjetero: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun shareCardVCard(card: BusinessCardEntity, onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            _processingState.value = true to "Generando contacto (.vcf)..."
            try {
                val intent = shareManager.createVCardShareIntent(card)
                onReady(intent)
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al generar vCard: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun shareCardPlainText(card: BusinessCardEntity, onReady: (Intent) -> Unit) {
        onReady(shareManager.createPlainTextShareIntent(card))
    }

    fun startNearbySend(card: BusinessCardEntity) {
        lastSendTarget = NearbySendTarget.SingleCard(card)
        lastReceiveSessionToken = null
        viewModelScope.launch {
            try {
                val packageFile = shareManager.exportCardPackageToFile(card)
                nearbyTransfer.startSending(packageFile, card.displayTitle, CardTransferKind.CARD)
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al preparar envío cercano: ${e.message ?: "desconocido"}"
            }
        }
    }

    fun startNearbySendFolder(group: CardGroupEntity) {
        val folderCards = uiState.value.cardsByGroup[group.id].orEmpty()
        if (folderCards.isEmpty()) {
            _snackbarMessage.value = "La carpeta \"${group.name}\" no tiene tarjetas para compartir"
            return
        }
        lastSendTarget = NearbySendTarget.Folder(group)
        lastReceiveSessionToken = null
        viewModelScope.launch {
            try {
                val packageFile = shareManager.exportFolderPackageToFile(group, folderCards)
                nearbyTransfer.startSending(
                    packageFile,
                    "Carpeta: ${group.name} (${folderCards.size})",
                    CardTransferKind.FOLDER
                )
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al preparar envío de carpeta: ${e.message ?: "desconocido"}"
            }
        }
    }

    fun startNearbySendDeck() {
        val allCards = uiState.value.allCards
        if (allCards.isEmpty()) {
            _snackbarMessage.value = "No hay tarjetas en el tarjetero para compartir"
            return
        }
        lastSendTarget = NearbySendTarget.FullDeck
        lastReceiveSessionToken = null
        viewModelScope.launch {
            try {
                val packageFile = shareManager.exportDeckPackageToFile(uiState.value.normalGroups, allCards)
                nearbyTransfer.startSending(
                    packageFile,
                    "Tarjetero completo (${allCards.size} tarjetas)",
                    CardTransferKind.DECK
                )
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al preparar envío del tarjetero: ${e.message ?: "desconocido"}"
            }
        }
    }

    fun startNearbyReceive(
        sessionToken: String,
        kind: CardTransferKind = CardTransferKind.CARD
    ) {
        lastSendTarget = null
        lastReceiveSessionToken = sessionToken.trim().uppercase()
        lastReceiveKind = kind
        nearbyTransfer.startReceiving(sessionToken, kind)
    }

    fun handleTransferQrPayload(rawQr: String) {
        when (val link = CardTransferProtocol.parse(rawQr)) {
            is CardTransferLink.Nearby -> {
                startNearbyReceive(link.sessionToken, link.kind)
            }
            is CardTransferLink.Relay -> {
                if (!relayClient.isConfigured) {
                    _snackbarMessage.value = "Enlace en la nube detectado: el Cloudflare Worker aún no está activado en esta versión"
                    return
                }
                viewModelScope.launch {
                    _processingState.value = true to "Descargando tarjeta desde la nube..."
                    try {
                        val res = relayClient.downloadCardPackage(link)
                        res.onSuccess { uri ->
                            requestImportCard(uri)
                        }.onFailure { err ->
                            _snackbarMessage.value = err.message ?: "Error al descargar tarjeta desde la nube"
                        }
                    } finally {
                        _processingState.value = false to ""
                    }
                }
            }
            null -> {
                _snackbarMessage.value = "El QR escaneado no corresponde a una tarjeta de Cardeck"
            }
        }
    }

    fun retryActiveTransfer() {
        val target = lastSendTarget
        val token = lastReceiveSessionToken
        when {
            target is NearbySendTarget.SingleCard -> startNearbySend(target.card)
            target is NearbySendTarget.Folder -> startNearbySendFolder(target.group)
            target is NearbySendTarget.FullDeck -> startNearbySendDeck()
            !token.isNullOrBlank() -> startNearbyReceive(token, lastReceiveKind)
        }
    }

    fun fallbackShareActiveTransfer(onReady: (Intent) -> Unit) {
        val target = lastSendTarget
        cancelTransfer()
        when (target) {
            is NearbySendTarget.SingleCard -> shareCardPackage(target.card, onReady)
            is NearbySendTarget.Folder -> shareFolderPackage(target.group, onReady)
            is NearbySendTarget.FullDeck -> shareDeckPackage(onReady)
            null -> Unit
        }
    }

    fun consumeReceivedTransfer(uri: Uri) {
        nearbyTransfer.cancel()
        lastReceiveSessionToken = null
        requestImportCard(uri)
    }

    fun cancelTransfer() {
        nearbyTransfer.cancel()
        lastSendTarget = null
        lastReceiveSessionToken = null
    }

    override fun onCleared() {
        super.onCleared()
        nearbyTransfer.cancel()
    }

    fun createGroup(name: String, iconKey: String, accentColorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existingNormal = dao.getGroupsSnapshot().filterNot { it.isUncategorized }
            val nextOrder = (existingNormal.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.insertGroup(
                CardGroupEntity(
                    name = trimmed,
                    iconKey = iconKey,
                    accentColorHex = accentColorHex,
                    sortOrder = nextOrder
                )
            )
            _snackbarMessage.value = "Carpeta \"$trimmed\" creada"
        }
    }

    fun updateGroup(group: CardGroupEntity, name: String, iconKey: String, accentColorHex: String) {
        if (group.isUncategorized) return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            dao.updateGroup(
                group.copy(
                    name = trimmed,
                    iconKey = iconKey,
                    accentColorHex = accentColorHex
                )
            )
            _snackbarMessage.value = "Carpeta actualizada"
        }
    }

    fun reorderGroups(orderedGroupIds: List<Long>) {
        viewModelScope.launch {
            orderedGroupIds
                .filter { it != CardGroupEntity.UNCATEGORIZED_ID }
                .forEachIndexed { index, groupId ->
                    dao.updateGroupSortOrder(groupId, index)
                }
            _snackbarMessage.value = "Orden de carpetas actualizado"
        }
    }

    fun deleteGroup(group: CardGroupEntity) {
        if (group.isUncategorized) return
        viewModelScope.launch {
            val normalGroups = dao.getGroupsSnapshot().filterNot { it.isUncategorized }
            if (normalGroups.size <= 1) {
                _snackbarMessage.value = "Debe existir al menos una carpeta"
                return@launch
            }
            val cardsInGroup = uiState.value.allCards.filter { card ->
                card.groupId == group.id || group.id in card.groupIds
            }
            var movedCount = 0
            if (cardsInGroup.isNotEmpty()) {
                val now = System.currentTimeMillis()
                var ensuredUncategorized = false
                for (card in cardsInGroup) {
                    val remaining = card.groupIds.filter {
                        it != group.id && it != CardGroupEntity.UNCATEGORIZED_ID
                    }
                    if (remaining.isNotEmpty()) {
                        dao.updateCard(
                            card.copy(
                                groupId = remaining.first(),
                                groupIdsJson = BusinessCardEntity.encodeLongList(remaining),
                                updatedAt = now
                            )
                        )
                    } else {
                        if (!ensuredUncategorized) {
                            dao.insertGroupIfAbsent(CardGroupEntity.uncategorized())
                            ensuredUncategorized = true
                        }
                        dao.updateCard(
                            card.copy(
                                groupId = CardGroupEntity.UNCATEGORIZED_ID,
                                groupIdsJson = BusinessCardEntity.encodeLongList(listOf(CardGroupEntity.UNCATEGORIZED_ID)),
                                updatedAt = now
                            )
                        )
                        movedCount++
                    }
                }
            }
            dao.deleteGroup(group)
            _snackbarMessage.value = if (movedCount > 0) {
                "Carpeta \"${group.name}\" eliminada · $movedCount tarjeta(s) movida(s) a Sin carpeta"
            } else {
                "Carpeta \"${group.name}\" eliminada"
            }
        }
    }

    /**
     * Crea una tarjeta a partir de imágenes (escaneadas con ML Kit Document Scanner o subidas desde galería).
     * Aplica recorte automático cuando corresponde y ejecuta OCR en ambas caras.
     */
    fun createCardFromUris(
        groupId: Long,
        frontUri: Uri?,
        backUri: Uri?,
        autoCropFront: Boolean,
        autoCropBack: Boolean,
        focusAfterSave: Boolean = true
    ) {
        if (frontUri == null && backUri == null) {
            _snackbarMessage.value = "Agrega al menos una cara de la tarjeta"
            return
        }
        viewModelScope.launch {
            _processingState.value = true to "Recortando y analizando texto..."
            try {
                val frontPath = frontUri?.let { imageStorage.importImage(it, applyAutoCrop = autoCropFront) }
                val backPath = backUri?.let { imageStorage.importImage(it, applyAutoCrop = autoCropBack) }

                if (frontPath == null && backPath == null) {
                    _snackbarMessage.value = "No se pudieron procesar las imágenes"
                    return@launch
                }

                val ocrResult = ocrProcessor.processCardSides(frontPath, backPath)
                val accentHex = withContext(Dispatchers.IO) {
                    CardAutoCropper.extractAccentColorHex(frontPath ?: backPath)
                }

                val parsed = ocrResult.parsed
                val generatedUid = CardUidGenerator.generate(parsed.phones)
                val newCard = BusinessCardEntity(
                    cardUid = generatedUid,
                    groupId = groupId,
                    groupIdsJson = BusinessCardEntity.encodeLongList(listOf(groupId)),
                    frontImagePath = frontPath,
                    backImagePath = backPath,
                    accentColorHex = accentHex,
                    fullName = parsed.fullName,
                    jobTitle = parsed.jobTitle,
                    company = parsed.company,
                    phonesJson = BusinessCardEntity.encodeStringList(parsed.phones),
                    bankAccountsJson = BusinessCardEntity.encodeStringList(parsed.bankAccounts),
                    interbankAccountsJson = BusinessCardEntity.encodeStringList(parsed.interbankAccounts),
                    emailsJson = BusinessCardEntity.encodeStringList(parsed.emails),
                    websitesJson = BusinessCardEntity.encodeStringList(parsed.websites),
                    socialsJson = BusinessCardEntity.encodeStringList(parsed.socials),
                    qrCodesJson = BusinessCardEntity.encodeStringList(ocrResult.qrCodes),
                    address = parsed.address,
                    rawFrontText = ocrResult.rawFrontText,
                    rawBackText = ocrResult.rawBackText
                )

                val newId = dao.insertCard(newCard)
                if (focusAfterSave) {
                    _isCardFlipped.value = false
                    _focusedCardId.value = newId
                }
                val detectedCount = listOfNotNull(
                    parsed.fullName.takeIf { it.isNotBlank() },
                    parsed.company.takeIf { it.isNotBlank() },
                    parsed.phones.firstOrNull(),
                    parsed.emails.firstOrNull()
                ).size
                _snackbarMessage.value = if (detectedCount > 0) {
                    "Tarjeta creada con OCR automático"
                } else {
                    "Tarjeta guardada (puedes editar el texto en el panel inferior)"
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al crear tarjeta: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    /**
     * Reemplaza o agrega el frente o reverso de una tarjeta existente y re-ejecuta OCR.
     */
    fun attachSideImage(
        cardId: Long,
        isFront: Boolean,
        uri: Uri,
        applyAutoCrop: Boolean
    ) {
        viewModelScope.launch {
            _processingState.value = true to "Recortando y actualizando OCR..."
            try {
                val card = dao.getCardById(cardId) ?: return@launch
                val newPath = imageStorage.importImage(uri, applyAutoCrop) ?: return@launch
                if (isFront) {
                    imageStorage.deleteFile(card.frontImagePath)
                } else {
                    imageStorage.deleteFile(card.backImagePath)
                }

                val updatedFront = if (isFront) newPath else card.frontImagePath
                val updatedBack = if (isFront) card.backImagePath else newPath
                val updatedAccent = if (isFront) {
                    withContext(Dispatchers.IO) { CardAutoCropper.extractAccentColorHex(updatedFront) }
                } else {
                    card.accentColorHex
                }
                val ocr = ocrProcessor.processCardSides(updatedFront, updatedBack)
                val parsed = ocr.parsed

                val mergedPhones = (card.phones + parsed.phones).distinct()
                val mergedUid = CardUidGenerator.generate(mergedPhones, existingUid = card.cardUid)
                val merged = card.copy(
                    cardUid = mergedUid,
                    frontImagePath = updatedFront,
                    backImagePath = updatedBack,
                    accentColorHex = updatedAccent,
                    fullName = card.fullName.ifBlank { parsed.fullName },
                    jobTitle = card.jobTitle.ifBlank { parsed.jobTitle },
                    company = card.company.ifBlank { parsed.company },
                    phonesJson = BusinessCardEntity.encodeStringList(mergedPhones),
                    bankAccountsJson = BusinessCardEntity.encodeStringList((card.bankAccounts + parsed.bankAccounts).distinct()),
                    interbankAccountsJson = BusinessCardEntity.encodeStringList((card.interbankAccounts + parsed.interbankAccounts).distinct()),
                    emailsJson = BusinessCardEntity.encodeStringList((card.emails + parsed.emails).distinct()),
                    websitesJson = BusinessCardEntity.encodeStringList((card.websites + parsed.websites).distinct()),
                    socialsJson = BusinessCardEntity.encodeStringList((card.socials + parsed.socials).distinct()),
                    qrCodesJson = BusinessCardEntity.encodeStringList((card.qrCodes + ocr.qrCodes).distinct()),
                    address = card.address.ifBlank { parsed.address },
                    rawFrontText = ocr.rawFrontText,
                    rawBackText = ocr.rawBackText,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateCard(merged)
                _snackbarMessage.value = if (isFront) "Anverso actualizado con OCR" else "Reverso actualizado con OCR"
            } catch (e: Exception) {
                _snackbarMessage.value = "Error al actualizar imagen: ${e.message ?: "desconocido"}"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun reRunOcr(cardId: Long) {
        viewModelScope.launch {
            _processingState.value = true to "Re-escaneando texto con ML Kit..."
            try {
                val card = dao.getCardById(cardId) ?: return@launch
                val ocr = ocrProcessor.processCardSides(card.frontImagePath, card.backImagePath)
                val parsed = ocr.parsed
                val resolvedPhones = parsed.phones.ifEmpty { card.phones }
                val resolvedUid = CardUidGenerator.generate(resolvedPhones, existingUid = card.cardUid)
                dao.updateCard(
                    card.copy(
                        cardUid = resolvedUid,
                        fullName = parsed.fullName.ifBlank { card.fullName },
                        jobTitle = parsed.jobTitle.ifBlank { card.jobTitle },
                        company = parsed.company.ifBlank { card.company },
                        phonesJson = BusinessCardEntity.encodeStringList(resolvedPhones),
                        bankAccountsJson = BusinessCardEntity.encodeStringList(parsed.bankAccounts.ifEmpty { card.bankAccounts }),
                        interbankAccountsJson = BusinessCardEntity.encodeStringList(parsed.interbankAccounts.ifEmpty { card.interbankAccounts }),
                        emailsJson = BusinessCardEntity.encodeStringList(parsed.emails.ifEmpty { card.emails }),
                        websitesJson = BusinessCardEntity.encodeStringList(parsed.websites.ifEmpty { card.websites }),
                        socialsJson = BusinessCardEntity.encodeStringList(parsed.socials.ifEmpty { card.socials }),
                        qrCodesJson = BusinessCardEntity.encodeStringList((ocr.qrCodes + card.qrCodes).distinct()),
                        address = parsed.address.ifBlank { card.address },
                        rawFrontText = ocr.rawFrontText,
                        rawBackText = ocr.rawBackText,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                _snackbarMessage.value = "Texto OCR actualizado"
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun scanQrCodesForCard(cardId: Long) {
        viewModelScope.launch {
            _processingState.value = true to "Buscando códigos QR en la tarjeta..."
            try {
                val card = dao.getCardById(cardId) ?: return@launch
                val detected = withContext(Dispatchers.IO) {
                    (CardQrProcessor.extractQrCodes(card.frontImagePath) +
                        CardQrProcessor.extractQrCodes(card.backImagePath))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                }
                if (detected.isEmpty()) {
                    _snackbarMessage.value = "No se detectó ningún código QR en la tarjeta"
                } else {
                    val merged = (card.qrCodes + detected).distinct()
                    dao.updateCard(
                        card.copy(
                            qrCodesJson = BusinessCardEntity.encodeStringList(merged),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    _snackbarMessage.value = if (detected.size == 1) {
                        "1 código QR detectado y reconstruido"
                    } else {
                        "${detected.size} códigos QR detectados y reconstruidos"
                    }
                }
            } finally {
                _processingState.value = false to ""
            }
        }
    }

    fun updateCard(updated: BusinessCardEntity) {
        viewModelScope.launch {
            if (updated.groupId == CardGroupEntity.UNCATEGORIZED_ID ||
                CardGroupEntity.UNCATEGORIZED_ID in updated.groupIds
            ) {
                dao.insertGroupIfAbsent(CardGroupEntity.uncategorized())
            }
            val resolvedUid = CardUidGenerator.generate(
                phones = updated.phones,
                existingUid = updated.cardUid
            )
            dao.updateCard(
                updated.copy(
                    cardUid = resolvedUid,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _snackbarMessage.value = "Contacto actualizado"
        }
    }

    fun updateCardNotes(card: BusinessCardEntity, notes: List<CardNote>) {
        viewModelScope.launch {
            dao.updateCard(
                card.withUpdatedNotes(notes).copy(
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleFavorite(card: BusinessCardEntity) {
        viewModelScope.launch {
            dao.updateCard(card.copy(isFavorite = !card.isFavorite, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteCard(card: BusinessCardEntity) {
        viewModelScope.launch {
            imageStorage.deleteFile(card.frontImagePath)
            imageStorage.deleteFile(card.backImagePath)
            dao.deleteCard(card)
            if (_focusedCardId.value == card.id) {
                clearFocus()
            }
            _snackbarMessage.value = "Tarjeta eliminada"
        }
    }
}

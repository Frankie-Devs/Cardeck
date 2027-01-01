// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.frankie.dev.cardeck.BuildConfig
import com.frankie.dev.cardeck.data.BusinessCardEntity
import com.frankie.dev.cardeck.data.CardGroupEntity
import com.frankie.dev.cardeck.transfer.CardTransferState
import com.frankie.dev.cardeck.transfer.NearbyPermissionsHelper
import com.frankie.dev.cardeck.ui.components.AddCardSheet
import com.frankie.dev.cardeck.ui.components.CardCascade3D
import com.frankie.dev.cardeck.ui.components.CardTransferDialog
import com.frankie.dev.cardeck.ui.components.FocusedCardOverlay
import com.frankie.dev.cardeck.ui.components.GroupEditorDialog
import com.frankie.dev.cardeck.ui.components.PendingPackageImportDialog
import com.frankie.dev.cardeck.ui.components.PerspectiveSettingsSheet
import com.frankie.dev.cardeck.ui.components.ReorderGroupsDialog
import com.frankie.dev.cardeck.ui.components.SettingsScreen
import com.frankie.dev.cardeck.ui.components.SharePackageModeDialog
import com.frankie.dev.cardeck.ui.components.UpdateAvailableDialog
import com.frankie.dev.cardeck.ui.components.viewModeIcon
import com.frankie.dev.cardeck.ui.model.CardViewMode
import com.frankie.dev.cardeck.ui.model.GroupIconCatalog
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import com.frankie.dev.cardeck.ui.theme.CardeckTheme
import com.frankie.dev.cardeck.ui.viewmodel.CardeckViewModel
import com.frankie.dev.cardeck.update.AppUpdateManager
import com.frankie.dev.cardeck.update.AppUpdateStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ScanTarget {
    NEW_CARD,
    ATTACH_BACK_TO_FOCUSED,
    EDIT_CARD_FRONT,
    EDIT_CARD_BACK
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardeckApp(viewModel: CardeckViewModel) {
    val state by viewModel.uiState.collectAsState()
    val pendingPackageImport by viewModel.pendingPackageImport.collectAsState()
    val transferState by viewModel.transferState.collectAsState()
    val updateState by AppUpdateManager.state.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSearchBar by remember { mutableStateOf(false) }
    var isAllCardsMode by remember { mutableStateOf(false) }
    var showPerspectiveSheet by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showReorderGroupsDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<CardGroupEntity?>(null) }
    var sharingFolderGroup by remember { mutableStateOf<CardGroupEntity?>(null) }
    var showShareDeckDialog by remember { mutableStateOf(false) }
    var editingCardId by remember { mutableStateOf<Long?>(null) }
    var deletingCard by remember { mutableStateOf<BusinessCardEntity?>(null) }

    var showAddCardSheet by remember { mutableStateOf(false) }
    var pendingFrontUri by remember { mutableStateOf<Uri?>(null) }
    var pendingBackUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFrontAutoCrop by remember { mutableStateOf(true) }
    var pendingBackAutoCrop by remember { mutableStateOf(true) }
    var activeScanTarget by remember { mutableStateOf(ScanTarget.NEW_CARD) }

    val isHorizontalCarousel = state.cascadeSettings.viewMode == CardViewMode.CAROUSEL
    val horizontalPagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { state.groups.size.coerceAtLeast(1) }
    )
    val verticalPagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { state.groups.size.coerceAtLeast(1) }
    )
    val activePagerState = if (isHorizontalCarousel) verticalPagerState else horizontalPagerState
    val groupRowState = rememberLazyListState()

    LaunchedEffect(isHorizontalCarousel) {
        val targetPage = if (isHorizontalCarousel) {
            horizontalPagerState.currentPage
        } else {
            verticalPagerState.currentPage
        }.coerceIn(0, (state.groups.size - 1).coerceAtLeast(0))
        activePagerState.scrollToPage(targetPage)
    }

    LaunchedEffect(activePagerState.currentPage, isAllCardsMode, state.searchQuery) {
        if (!isAllCardsMode && state.searchQuery.isBlank() && state.groups.isNotEmpty()) {
            val target = activePagerState.currentPage.coerceIn(0, state.groups.lastIndex)
            groupRowState.animateScrollToItem(target)
        }
    }

    val currentGroup: CardGroupEntity? = state.groups.getOrNull(activePagerState.currentPage)
        ?: state.groups.firstOrNull()
    val addCardTargetGroup: CardGroupEntity? = when {
        currentGroup != null && !currentGroup.isUncategorized -> currentGroup
        else -> state.normalGroups.firstOrNull() ?: currentGroup
    }

    LaunchedEffect(Unit) {
        AppUpdateManager.checkForUpdatesOnStartup(context, BuildConfig.BASE_VERSION_NAME)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    LaunchedEffect(transferState) {
        val received = transferState as? CardTransferState.ReceivedSuccess ?: return@LaunchedEffect
        viewModel.consumeReceivedTransfer(received.fileUri)
    }

    BackHandler(enabled = showSettingsScreen || state.focusedCard != null) {
        when {
            showSettingsScreen -> showSettingsScreen = false
            state.focusedCard != null -> viewModel.clearFocus()
        }
    }

    // Launchers de Respaldo (.zip)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri)
        }
    }

    val importCardLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.requestImportCard(uri)
        }
    }

    fun launchShareChooser(intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { viewModel.showMessage("No se pudo abrir el menú para compartir") }
    }

    val nearbyPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            viewModel.retryActiveTransfer()
        } else {
            viewModel.showMessage("Se requieren permisos de dispositivos cercanos para transferir sin internet")
        }
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.retryActiveTransfer()
    }

    fun launchTransferQrScanner() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(context, options)
            .startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue
                if (!raw.isNullOrBlank()) {
                    viewModel.handleTransferQrPayload(raw)
                } else {
                    viewModel.showMessage("No se pudo leer contenido del código QR")
                }
            }
            .addOnFailureListener { e ->
                viewModel.showMessage("Escáner QR no disponible: ${e.localizedMessage ?: "intenta de nuevo"}")
            }
    }

    // Launcher ML Kit Document Scanner (auto-recorte de perspectiva frente + reverso)
    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanResult?.pages.orEmpty()
            if (pages.isNotEmpty()) {
                when (activeScanTarget) {
                    ScanTarget.NEW_CARD -> {
                        pendingFrontUri = pages.getOrNull(0)?.imageUri
                        pendingBackUri = pages.getOrNull(1)?.imageUri
                        pendingFrontAutoCrop = false
                        pendingBackAutoCrop = false
                    }
                    ScanTarget.ATTACH_BACK_TO_FOCUSED -> {
                        val focusedId = state.focusedCardId
                        val uri = pages.firstOrNull()?.imageUri
                        if (focusedId != null && uri != null) {
                            viewModel.attachSideImage(
                                cardId = focusedId,
                                isFront = false,
                                uri = uri,
                                applyAutoCrop = false
                            )
                        }
                    }
                    ScanTarget.EDIT_CARD_FRONT -> {
                        val targetId = editingCardId
                        val uri = pages.firstOrNull()?.imageUri
                        if (targetId != null && uri != null) {
                            viewModel.attachSideImage(
                                cardId = targetId,
                                isFront = true,
                                uri = uri,
                                applyAutoCrop = false
                            )
                        }
                    }
                    ScanTarget.EDIT_CARD_BACK -> {
                        val targetId = editingCardId
                        val uri = pages.firstOrNull()?.imageUri
                        if (targetId != null && uri != null) {
                            viewModel.attachSideImage(
                                cardId = targetId,
                                isFront = false,
                                uri = uri,
                                applyAutoCrop = false
                            )
                        }
                    }
                }
            }
        }
    }

    val pickFrontGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingFrontUri = uri
            pendingFrontAutoCrop = false
        }
    }

    val pickBackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingBackUri = uri
            pendingBackAutoCrop = false
        }
    }

    val editFrontGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = editingCardId
        if (targetId != null && uri != null) {
            viewModel.attachSideImage(
                cardId = targetId,
                isFront = true,
                uri = uri,
                applyAutoCrop = false
            )
        }
    }

    val editBackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = editingCardId
        if (targetId != null && uri != null) {
            viewModel.attachSideImage(
                cardId = targetId,
                isFront = false,
                uri = uri,
                applyAutoCrop = false
            )
        }
    }

    fun launchDocumentScanner(pageLimit: Int, target: ScanTarget) {
        val act = activity ?: return
        activeScanTarget = target
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(pageLimit)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        val scanner = GmsDocumentScanning.getClient(options)
        scanner.getStartScanIntent(act)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { e ->
                viewModel.showMessage("Escáner no disponible: ${e.localizedMessage ?: "usa Subir imagen"}")
            }
    }

    CardeckTheme(appearance = state.appearance) {
        val colors = CardeckColors.current
        val focusedCard = state.focusedCard

        Box(modifier = Modifier.fillMaxSize()) {
            // Pantalla principal (cascada 3D + swipe de grupos)
            AnimatedVisibility(
                visible = focusedCard == null && !showSettingsScreen,
                enter = fadeIn(),
                exit = fadeOut() + scaleOut(targetScale = 0.95f)
            ) {
                Scaffold(
                    containerColor = colors.canvas,
                    contentColor = colors.textPrimary,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (currentGroup != null) {
                            FloatingActionButton(
                                onClick = {
                                    pendingFrontUri = null
                                    pendingBackUri = null
                                    pendingFrontAutoCrop = true
                                    pendingBackAutoCrop = true
                                    showAddCardSheet = true
                                },
                                containerColor = colors.accent,
                                contentColor = colors.onAccent,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Agregar tarjeta"
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "Cardeck",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitleText = when {
                                    isAllCardsMode -> "${state.allCards.size} tarjetas · Todas las carpetas"
                                    state.cascadeSettings.viewMode == CardViewMode.CAROUSEL ->
                                        "${state.allCards.size} tarjetas · Desliza ↕ para cambiar grupo"
                                    state.cascadeSettings.viewMode == CardViewMode.VERTICAL_CAROUSEL ->
                                        "${state.allCards.size} tarjetas · Carrusel vertical"
                                    else -> "${state.allCards.size} tarjetas · Desliza para cambiar grupo"
                                }
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        showSearchBar = !showSearchBar
                                        if (!showSearchBar) viewModel.updateSearchQuery("")
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = "Buscar",
                                        tint = colors.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { showPerspectiveSheet = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = viewModeIcon(state.cascadeSettings.viewMode),
                                        contentDescription = "Ajustar vista y perspectiva 3D",
                                        tint = colors.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { showCreateGroupDialog = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CreateNewFolder,
                                        contentDescription = "Nuevo grupo",
                                        tint = colors.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { showSettingsScreen = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Configuración",
                                        tint = colors.textPrimary
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showSearchBar) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::updateSearchQuery,
                                placeholder = {
                                    Text(
                                        text = "Buscar tarjeta o contacto...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailingIcon = if (state.searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Limpiar búsqueda",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                colors = CardeckColors.outlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                            )
                        }

                        // Selector horizontal de carpetas con íconos (se deselecciona durante búsqueda global)
                        val isGlobalSearch = state.searchQuery.isNotBlank()
                        if (state.groups.isNotEmpty()) {
                            LazyRow(
                                state = groupRowState,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                itemsIndexed(state.groups, key = { _, g -> g.id }) { index, group ->
                                    val isSelected = !isGlobalSearch && !isAllCardsMode && index == activePagerState.currentPage
                                    val accent = GroupIconCatalog.parseColor(group.accentColorHex, colors.accent)
                                    val count = state.cardsByGroup[group.id]?.size ?: 0

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) accent.copy(alpha = 0.20f) else colors.surfaceCard,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) accent else colors.outlineGhost
                                        ),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .combinedClickable(
                                                onClick = {
                                                    if (isGlobalSearch) {
                                                        viewModel.updateSearchQuery("")
                                                        showSearchBar = false
                                                        isAllCardsMode = false
                                                        scope.launch { activePagerState.animateScrollToPage(index) }
                                                    } else if (isSelected) {
                                                        // Volver a tocar la carpeta activa la deselecciona para ver todas las tarjetas
                                                        isAllCardsMode = true
                                                    } else {
                                                        isAllCardsMode = false
                                                        scope.launch { activePagerState.animateScrollToPage(index) }
                                                    }
                                                },
                                                onLongClick = {
                                                    if (group.isUncategorized) {
                                                        viewModel.showMessage("\"Sin carpeta\" desaparece automáticamente al mover sus tarjetas")
                                                    } else {
                                                        editingGroup = group
                                                    }
                                                }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = GroupIconCatalog.iconFor(group.iconKey),
                                                contentDescription = group.name,
                                                tint = if (isSelected) accent else colors.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = group.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colors.textPrimary else colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) accent.copy(alpha = 0.28f)
                                                        else colors.surfaceElevated
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = count.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) accent else colors.textMuted
                                                )
                                            }
                                        }
                                    }
                                }

                                if (state.normalGroups.size > 1) {
                                    item(key = "reorder_groups_action") {
                                        Surface(
                                            onClick = { showReorderGroupsDialog = true },
                                            shape = RoundedCornerShape(16.dp),
                                            color = colors.surfaceCard,
                                            border = BorderStroke(1.dp, colors.outlineGhost),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SwapHoriz,
                                                    contentDescription = "Ordenar carpetas",
                                                    tint = colors.textMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Ordenar",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colors.textMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Búsqueda global en todas las carpetas o Pager horizontal de carpeta en carpeta
                        if (isGlobalSearch) {
                            if (state.filteredCards.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "Sin resultados para \"${state.searchQuery.trim()}\"",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Se buscó en todas las carpetas",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            } else {
                                CardCascade3D(
                                    cards = state.filteredCards,
                                    groupName = "Todas las carpetas",
                                    settings = state.cascadeSettings,
                                    onCardClick = { card -> viewModel.focusCard(card.id) },
                                    onAddCardClick = {
                                        pendingFrontUri = null
                                        pendingBackUri = null
                                        showAddCardSheet = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else if (isAllCardsMode) {
                            CardCascade3D(
                                cards = state.allCards,
                                groupName = "Todas las tarjetas",
                                settings = state.cascadeSettings,
                                onCardClick = { card -> viewModel.focusCard(card.id) },
                                onAddCardClick = {
                                    pendingFrontUri = null
                                    pendingBackUri = null
                                    showAddCardSheet = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (state.groups.isNotEmpty()) {
                            if (isHorizontalCarousel) {
                                VerticalPager(
                                    state = verticalPagerState,
                                    userScrollEnabled = true,
                                    modifier = Modifier.weight(1f)
                                ) { pageIndex ->
                                    val group = state.groups.getOrNull(pageIndex) ?: return@VerticalPager
                                    val groupCards = state.cardsByGroup[group.id].orEmpty()

                                    CardCascade3D(
                                        cards = groupCards,
                                        groupName = group.name,
                                        settings = state.cascadeSettings,
                                        onCardClick = { card -> viewModel.focusCard(card.id) },
                                        onAddCardClick = {
                                            pendingFrontUri = null
                                            pendingBackUri = null
                                            showAddCardSheet = true
                                        }
                                    )
                                }
                            } else {
                                HorizontalPager(
                                    state = horizontalPagerState,
                                    userScrollEnabled = true,
                                    modifier = Modifier.weight(1f)
                                ) { pageIndex ->
                                    val group = state.groups.getOrNull(pageIndex) ?: return@HorizontalPager
                                    val groupCards = state.cardsByGroup[group.id].orEmpty()

                                    CardCascade3D(
                                        cards = groupCards,
                                        groupName = group.name,
                                        settings = state.cascadeSettings,
                                        onCardClick = { card -> viewModel.focusCard(card.id) },
                                        onAddCardClick = {
                                            pendingFrontUri = null
                                            pendingBackUri = null
                                            showAddCardSheet = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pantalla de Configuración (clon nfc-bridge-android + Respaldo .zip)
            AnimatedVisibility(
                visible = showSettingsScreen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(
                        appearance = state.appearance,
                        updateState = updateState,
                        cardsCount = state.allCards.size,
                        groupsCount = state.groups.size,
                        onBackClick = { showSettingsScreen = false },
                        onThemeModeChange = viewModel::setThemeMode,
                        onPureBlackChange = viewModel::setPureBlackBackground,
                        onDynamicColorsChange = viewModel::setDynamicColors,
                        onAccentColorChange = viewModel::setAccentColor,
                        onAdaptiveContrastChange = viewModel::setAdaptiveContrast,
                        onExportBackupClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportBackupLauncher.launch("cardeck_backup_$stamp.zip")
                        },
                        onImportBackupClick = {
                            importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                        },
                        onImportCardClick = {
                            importCardLauncher.launch(arrayOf("*/*"))
                        },
                        onShareDeckClick = {
                            if (state.allCards.isEmpty()) {
                                viewModel.showMessage("No hay tarjetas en el tarjetero para compartir")
                            } else {
                                showShareDeckDialog = true
                            }
                        },
                        onCheckUpdatesClick = {
                            scope.launch {
                                val res = AppUpdateManager.checkForUpdates(
                                    context = context,
                                    currentVersion = BuildConfig.BASE_VERSION_NAME,
                                    openModalIfFound = true
                                )
                                when (res) {
                                    is AppUpdateStatus.UpToDate ->
                                        viewModel.showMessage("Ya tienes la última versión (v${res.checkedVersion})")
                                    is AppUpdateStatus.NoReleasesYet ->
                                        viewModel.showMessage("Aún no hay releases publicados en GitHub")
                                    is AppUpdateStatus.Error ->
                                        viewModel.showMessage("Error al buscar actualizaciones: ${res.message}")
                                    else -> Unit
                                }
                            }
                        },
                        onOpenUpdateModalClick = {
                            AppUpdateManager.openUpdateModal()
                        }
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp)
                    )
                }
            }

            // Vista en foco (las demás tarjetas desaparecen, giro 3D + panel inferior de contacto)
            AnimatedVisibility(
                visible = focusedCard != null && !showSettingsScreen,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f)
            ) {
                if (focusedCard != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        FocusedCardOverlay(
                            card = focusedCard,
                            groups = state.normalGroups,
                            isFlipped = state.isCardFlipped,
                            onClose = viewModel::clearFocus,
                            onToggleFlip = viewModel::toggleFlip,
                            onToggleFavorite = { viewModel.toggleFavorite(focusedCard) },
                            onSaveCard = { updated -> viewModel.updateCard(updated) },
                            onUpdateNotes = { updatedNotes -> viewModel.updateCardNotes(focusedCard, updatedNotes) },
                            onDeleteCard = { deletingCard = focusedCard },
                            onReRunOcr = { viewModel.reRunOcr(focusedCard.id) },
                            onScanQr = { viewModel.scanQrCodesForCard(focusedCard.id) },
                            onShareNearby = { viewModel.startNearbySend(focusedCard) },
                            onShareCardPackage = {
                                viewModel.shareCardPackage(focusedCard) { launchShareChooser(it) }
                            },
                            onShareVCard = {
                                viewModel.shareCardVCard(focusedCard) { launchShareChooser(it) }
                            },
                            onSharePlainText = {
                                viewModel.shareCardPlainText(focusedCard) { launchShareChooser(it) }
                            },
                            onRetakeFrontPhoto = {
                                editingCardId = focusedCard.id
                                launchDocumentScanner(pageLimit = 1, target = ScanTarget.EDIT_CARD_FRONT)
                            },
                            onPickFrontGallery = {
                                editingCardId = focusedCard.id
                                editFrontGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRetakeBackPhoto = {
                                editingCardId = focusedCard.id
                                launchDocumentScanner(pageLimit = 1, target = ScanTarget.EDIT_CARD_BACK)
                            },
                            onPickBackGallery = {
                                editingCardId = focusedCard.id
                                editBackGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onCopyFeedback = { msg -> viewModel.showMessage(msg) }
                        )

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 12.dp)
                        )
                    }
                }
            }

            if (state.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceCard,
                        contentColor = colors.textPrimary,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = colors.accent)
                            Text(
                                text = state.processingMessage.ifBlank { "Procesando..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (showAddCardSheet && addCardTargetGroup != null) {
            AddCardSheet(
                groupName = addCardTargetGroup.name,
                frontUri = pendingFrontUri,
                backUri = pendingBackUri,
                onScanBothSides = {
                    launchDocumentScanner(pageLimit = 2, target = ScanTarget.NEW_CARD)
                },
                onPickFrontGallery = {
                    pickFrontGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickBackGallery = {
                    pickBackGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearFront = { pendingFrontUri = null },
                onClearBack = { pendingBackUri = null },
                onSaveCard = {
                    val targetGroupId = addCardTargetGroup.id
                    showAddCardSheet = false
                    viewModel.createCardFromUris(
                        groupId = targetGroupId,
                        frontUri = pendingFrontUri,
                        backUri = pendingBackUri,
                        autoCropFront = pendingFrontAutoCrop,
                        autoCropBack = pendingBackAutoCrop,
                        focusAfterSave = true
                    )
                },
                onReceiveByQr = {
                    showAddCardSheet = false
                    launchTransferQrScanner()
                },
                onImportCardFile = {
                    showAddCardSheet = false
                    importCardLauncher.launch(arrayOf("*/*"))
                },
                onDismiss = { showAddCardSheet = false }
            )
        }

        if (showPerspectiveSheet) {
            PerspectiveSettingsSheet(
                settings = state.cascadeSettings,
                onSettingsChange = viewModel::updateCascadeSettings,
                onReset = viewModel::resetCascadeSettings,
                onDismiss = { showPerspectiveSheet = false }
            )
        }

        if (showCreateGroupDialog) {
            GroupEditorDialog(
                existingGroup = null,
                recentColors = state.appearance.recentColors,
                onDismiss = { showCreateGroupDialog = false },
                onSave = { name, iconKey, colorHex ->
                    viewModel.createGroup(name, iconKey, colorHex)
                    showCreateGroupDialog = false
                }
            )
        }

        if (showReorderGroupsDialog) {
            ReorderGroupsDialog(
                groups = state.normalGroups,
                onDismiss = { showReorderGroupsDialog = false },
                onSaveOrder = { orderedIds ->
                    viewModel.reorderGroups(orderedIds)
                    showReorderGroupsDialog = false
                }
            )
        }

        editingGroup?.let { group ->
            GroupEditorDialog(
                existingGroup = group,
                canDelete = state.normalGroups.size > 1,
                recentColors = state.appearance.recentColors,
                onDismiss = { editingGroup = null },
                onSave = { name, iconKey, colorHex ->
                    viewModel.updateGroup(group, name, iconKey, colorHex)
                    editingGroup = null
                },
                onShare = {
                    val count = state.cardsByGroup[group.id]?.size ?: 0
                    editingGroup = null
                    if (count == 0) {
                        viewModel.showMessage("La carpeta \"${group.name}\" no tiene tarjetas para compartir")
                    } else {
                        sharingFolderGroup = group
                    }
                },
                onDelete = {
                    viewModel.deleteGroup(group)
                    editingGroup = null
                }
            )
        }

        sharingFolderGroup?.let { group ->
            val count = state.cardsByGroup[group.id]?.size ?: 0
            SharePackageModeDialog(
                title = "Compartir carpeta",
                subtitle = "${group.name} · $count tarjeta(s)",
                onShareNearby = {
                    sharingFolderGroup = null
                    viewModel.startNearbySendFolder(group)
                },
                onShareFile = {
                    sharingFolderGroup = null
                    viewModel.shareFolderPackage(group) { launchShareChooser(it) }
                },
                onDismiss = { sharingFolderGroup = null }
            )
        }

        if (showShareDeckDialog) {
            SharePackageModeDialog(
                title = "Compartir tarjetero completo",
                subtitle = "${state.allCards.size} tarjeta(s) · ${state.normalGroups.size} carpeta(s)",
                onShareNearby = {
                    showShareDeckDialog = false
                    viewModel.startNearbySendDeck()
                },
                onShareFile = {
                    showShareDeckDialog = false
                    viewModel.shareDeckPackage { launchShareChooser(it) }
                },
                onDismiss = { showShareDeckDialog = false }
            )
        }

        if (updateState.showModal && updateState.hasUpdateAvailable) {
            UpdateAvailableDialog(
                updateState = updateState,
                onStartUpdate = { release ->
                    scope.launch { AppUpdateManager.downloadAndInstall(context, release) }
                },
                onInstallReadyApk = {
                    val ready = updateState.status as? AppUpdateStatus.ReadyToInstall
                    if (ready != null) {
                        AppUpdateManager.launchApkInstaller(context, ready.apkFile)
                    }
                },
                onOpenInstallPermission = {
                    AppUpdateManager.clearInstallPermissionPrompt()
                    AppUpdateManager.openInstallUnknownAppsSettings(context)
                },
                onRemindLater = { AppUpdateManager.dismissModalRemindLater() }
            )
        }

        pendingPackageImport?.let { pending ->
            PendingPackageImportDialog(
                pending = pending,
                normalGroups = state.normalGroups,
                onUpdateExistingSingleCard = { single ->
                    showSettingsScreen = false
                    viewModel.updateExistingCardFromImport(single, focusAfterUpdate = true)
                },
                onChooseImportSingleAsNew = {
                    viewModel.chooseImportAsNewCard()
                },
                onImportSingleToExistingGroup = { single, groupId ->
                    showSettingsScreen = false
                    viewModel.importSharedCard(single.uri, groupId, focusAfterImport = true)
                },
                onImportSingleCreatingGroup = { single, meta ->
                    showSettingsScreen = false
                    viewModel.importSharedCardCreatingGroup(single.uri, meta, focusAfterImport = true)
                },
                onImportCollection = { collection, updateMatching, targetGroupOverrideId ->
                    showSettingsScreen = false
                    viewModel.importSharedCollection(
                        pending = collection,
                        updateMatchingCards = updateMatching,
                        targetGroupOverrideId = targetGroupOverrideId
                    )
                },
                onDismiss = { viewModel.dismissImportCard() }
            )
        }

        CardTransferDialog(
            state = transferState,
            onRequestPermissions = { perms ->
                nearbyPermissionsLauncher.launch(perms.toTypedArray())
            },
            onRequestEnableBluetooth = {
                runCatching {
                    enableBluetoothLauncher.launch(NearbyPermissionsHelper.buildEnableBluetoothIntent())
                }.onFailure {
                    viewModel.showMessage("Activa Bluetooth desde los ajustes de tu teléfono")
                }
            },
            onOpenLocationSettings = {
                runCatching { context.startActivity(NearbyPermissionsHelper.buildLocationSettingsIntent()) }
            },
            onOpenWifiSettings = {
                runCatching { context.startActivity(NearbyPermissionsHelper.buildWifiSettingsIntent()) }
            },
            onRetry = { viewModel.retryActiveTransfer() },
            onFallbackShareFile = {
                viewModel.fallbackShareActiveTransfer { launchShareChooser(it) }
            },
            onDismiss = { viewModel.cancelTransfer() }
        )

        deletingCard?.let { card ->
            AlertDialog(
                onDismissRequest = { deletingCard = null },
                title = { Text("Eliminar tarjeta", color = colors.textPrimary) },
                text = {
                    Text(
                        "¿Seguro que deseas eliminar \"${card.displayTitle}\"? Esta acción no se puede deshacer.",
                        color = colors.textMuted
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteCard(card)
                            deletingCard = null
                        }
                    ) {
                        Text("Eliminar", color = colors.redError)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingCard = null }) {
                        Text("Cancelar", color = colors.textPrimary)
                    }
                }
            )
        }
    }
}

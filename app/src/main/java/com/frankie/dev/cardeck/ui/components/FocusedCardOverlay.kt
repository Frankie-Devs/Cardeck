// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContactPage
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frankie.dev.cardeck.data.BusinessCardEntity
import com.frankie.dev.cardeck.data.CardGroupEntity
import com.frankie.dev.cardeck.data.CardNote
import com.frankie.dev.cardeck.ocr.CardQrProcessor
import com.frankie.dev.cardeck.ui.model.GroupIconCatalog
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class ContactActionType {
    CALL,
    WHATSAPP,
    EMAIL
}

@Composable
fun FocusedCardOverlay(
    card: BusinessCardEntity,
    groups: List<CardGroupEntity>,
    isFlipped: Boolean,
    onClose: () -> Unit,
    onToggleFlip: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveCard: (BusinessCardEntity) -> Unit,
    onUpdateNotes: (List<CardNote>) -> Unit,
    onDeleteCard: () -> Unit,
    onReRunOcr: () -> Unit,
    onScanQr: () -> Unit,
    onShareNearby: () -> Unit,
    onShareCardPackage: () -> Unit,
    onShareVCard: () -> Unit,
    onSharePlainText: () -> Unit,
    onRetakeFrontPhoto: () -> Unit,
    onPickFrontGallery: () -> Unit,
    onRetakeBackPhoto: () -> Unit,
    onPickBackGallery: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val colors = CardeckColors.current

    var isEditingInline by remember(card.id) { mutableStateOf(false) }
    var isPanelExpanded by remember { mutableStateOf(false) }
    var showNotesPanel by remember(card.id) { mutableStateOf(false) }
    var showPhotoSourceModal by remember(card.id) { mutableStateOf<Boolean?>(null) } // true = anverso, false = reverso
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragTiltDeg by remember { mutableFloatStateOf(0f) }
    var bgSwipeLeftAccum by remember { mutableFloatStateOf(0f) }

    val cardNotes = remember(card.notesJson, card.notes, card.id) { card.noteItems }
    val effectivePanelExpanded = isEditingInline || isPanelExpanded
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeVisible = imeBottomPx > 0

    BackHandler(enabled = showNotesPanel) {
        showNotesPanel = false
    }

    val rotationYAnim by animateFloatAsState(
        targetValue = (if (isFlipped) 180f else 0f) + dragTiltDeg,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = 280f
        ),
        label = "cardFlip3D"
    )

    val panelHeight by animateDpAsState(
        targetValue = when {
            isEditingInline -> 530.dp
            effectivePanelExpanded -> 490.dp
            else -> 255.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bottomPanelHeight"
    )

    val edgeWidthPx = with(density) { 56.dp.toPx() }
    val edgeOpenThresholdPx = with(density) { 48.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(showNotesPanel) {
                if (showNotesPanel) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val fromRightEdge = down.position.x >= size.width - edgeWidthPx
                    if (!fromRightEdge) return@awaitEachGesture
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (dx < -edgeOpenThresholdPx && abs(dx) > abs(dy) * 1.25f) {
                            change.consume()
                            showNotesPanel = true
                            break
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .imePadding()
        ) {
            // Barra superior minimalista del modo foco (4 acciones siempre visibles sin cortes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (isEditingInline) isEditingInline = false else onClose()
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isEditingInline) "Cancelar edición" else "Volver a la cascada",
                            tint = colors.textPrimary
                        )
                    }
                    Text(
                        text = if (isFlipped) "Reverso" else "Anverso",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, end = 6.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (card.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Favorita",
                            tint = if (card.isFavorite) Color(0xFFFACC15) else colors.textMuted
                        )
                    }
                    IconButton(
                        onClick = { showNotesPanel = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                                contentDescription = "Notas de la tarjeta",
                                tint = if (cardNotes.isNotEmpty()) colors.accentContent else colors.textPrimary
                            )
                            if (cardNotes.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { isEditingInline = !isEditingInline },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isEditingInline) Icons.Rounded.Close else Icons.Rounded.Edit,
                            contentDescription = if (isEditingInline) "Cerrar edición" else "Editar contacto",
                            tint = if (isEditingInline) colors.accentContent else colors.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onDeleteCard,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar tarjeta",
                            tint = colors.redError
                        )
                    }
                }
            }

            // Contenedor del cuerpo (tarjeta + panel inferior) que se adapta dinámicamente al teclado
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val bodyHeight = maxHeight
                val compactForKeyboard = isEditingInline && isImeVisible
                val resolvedPanelHeight = if (compactForKeyboard) {
                    (bodyHeight - 120.dp)
                        .coerceAtLeast(bodyHeight * 0.65f)
                        .coerceAtMost(bodyHeight)
                } else {
                    panelHeight.coerceAtMost((bodyHeight - 140.dp).coerceAtLeast(210.dp))
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Zona central de la tarjeta con giro 3D + swipe de derecha a izquierda para abrir Notas
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(showNotesPanel) {
                                if (showNotesPanel) return@pointerInput
                                detectHorizontalDragGestures(
                                    onDragStart = { bgSwipeLeftAccum = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        if (dragAmount < 0f) {
                                            bgSwipeLeftAccum += dragAmount
                                        }
                                    },
                                    onDragEnd = {
                                        if (bgSwipeLeftAccum < -80f) {
                                            showNotesPanel = true
                                        }
                                        bgSwipeLeftAccum = 0f
                                    },
                                    onDragCancel = { bgSwipeLeftAccum = 0f }
                                )
                            }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
            val normalizedAngle = ((rotationYAnim % 360f) + 360f) % 360f
            val showBack = normalizedAngle in 90f..270f
            val activeAspectRatio = remember(card.frontImagePath, card.backImagePath, showBack) {
                val primary = if (showBack) card.backImagePath else card.frontImagePath
                val fallback = if (showBack) card.frontImagePath else card.backImagePath
                val resolved = primary?.takeIf { File(it).exists() }
                    ?: fallback?.takeIf { File(it).exists() }
                readImageAspectRatio(resolved)
            }
            val animatedAspectRatio by animateFloatAsState(
                targetValue = activeAspectRatio,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "focusedCardAspectRatio"
            )
            val chromeReserve = if (compactForKeyboard) 12.dp else 72.dp
            val availableCardHeight = (maxHeight - chromeReserve).coerceAtLeast(64.dp)
            val fittedCardWidth = minOf(maxWidth, availableCardHeight * animatedAspectRatio)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val angleRad = normalizedAngle * (PI / 180.0)
                val sinFlip = abs(sin(angleRad)).toFloat().coerceIn(0f, 1f)
                val cosFlip = abs(cos(angleRad)).toFloat().coerceIn(0f, 1f)
                val flipScale = 1f - (0.06f * sinFlip)
                val flipLiftPx = with(density) { (-8f * sinFlip).dp.toPx() }
                val cardShape = RoundedCornerShape(22.dp)

                Box(
                    modifier = Modifier
                        .width(fittedCardWidth)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragAccumX = 0f
                                    dragTiltDeg = 0f
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragAccumX += dragAmount
                                    dragTiltDeg = (dragAccumX * 0.18f).coerceIn(-38f, 38f)
                                },
                                onDragEnd = {
                                    val shouldFlip = abs(dragAccumX) > 48f
                                    dragAccumX = 0f
                                    dragTiltDeg = 0f
                                    if (shouldFlip) {
                                        onToggleFlip()
                                    }
                                },
                                onDragCancel = {
                                    dragAccumX = 0f
                                    dragTiltDeg = 0f
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onToggleFlip() }
                        .graphicsLayer {
                            rotationY = rotationYAnim
                            scaleX = flipScale
                            scaleY = flipScale
                            translationY = flipLiftPx
                            cameraDistance = 16f * density.density
                            shape = cardShape
                            clip = true
                        }
                ) {
                    if (!showBack) {
                        BusinessCardFace(
                            card = card,
                            isBackSide = false,
                            cornerRadius = 22.dp,
                            showOverlayHeader = false,
                            adaptiveAspectRatio = true
                        )
                    } else {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                rotationY = 180f
                            }
                        ) {
                            BusinessCardFace(
                                card = card,
                                isBackSide = true,
                                cornerRadius = 22.dp,
                                showOverlayHeader = false,
                                adaptiveAspectRatio = true,
                                onAddMissingBack = { showPhotoSourceModal = false }
                            )
                        }
                    }

                    // Iluminación dinámica y reflejo especular suave durante el giro 3D
                    if (sinFlip > 0.02f) {
                        val sheenSweep = (normalizedAngle % 180f) / 180f
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to Color.Black.copy(alpha = 0.20f * sinFlip),
                                        (sheenSweep * 0.85f + 0.08f).coerceIn(0.08f, 0.92f) to
                                            Color.White.copy(alpha = 0.16f * sinFlip),
                                        1f to Color.Black.copy(alpha = 0.24f * sinFlip)
                                    )
                                )
                        )
                    }

                    // Ícono en la misma tarjeta para volver a tomar foto o reemplazar por imágenes (solo en modo edición)
                    if (isEditingInline) {
                        Surface(
                            onClick = { showPhotoSourceModal = !isFlipped },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.62f),
                            modifier = Modifier
                                .align(if (showBack) Alignment.TopStart else Alignment.TopEnd)
                                .padding(10.dp)
                                .size(38.dp)
                                .graphicsLayer {
                                    rotationY = if (showBack) 180f else 0f
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = if (isFlipped) "Cambiar foto del reverso" else "Cambiar foto del anverso",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (!compactForKeyboard) {
                    // Sombra de contacto realista bajo la tarjeta (se estrecha y suaviza al girar en 3D)
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .width(fittedCardWidth * (0.28f + 0.62f * cosFlip))
                            .height(10.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = (if (colors.isDarkTheme) 0.42f else 0.18f) * (0.45f + 0.55f * cosFlip)),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        onClick = onToggleFlip,
                        shape = CircleShape,
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.outlineGhost),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlipCameraAndroid,
                                contentDescription = "Girar tarjeta",
                                tint = colors.accentContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isFlipped) "Ver anverso" else "Girar al reverso",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Panel inferior deslizable: vista en texto o edición directa en línea
        if (isEditingInline) {
            InlineEditBottomPanel(
                card = card,
                groups = groups,
                onSave = { updated ->
                    onSaveCard(updated)
                    isEditingInline = false
                },
                onCancel = { isEditingInline = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(resolvedPanelHeight)
            )
        } else {
            ContactBottomPanel(
                card = card,
                isExpanded = effectivePanelExpanded,
                onToggleExpand = { isPanelExpanded = !isPanelExpanded },
                onSetExpanded = { isPanelExpanded = it },
                onReRunOcr = onReRunOcr,
                onScanQr = onScanQr,
                onShareNearby = onShareNearby,
                onShareCardPackage = onShareCardPackage,
                onShareVCard = onShareVCard,
                onSharePlainText = onSharePlainText,
                onCopyText = { label, value ->
                    copyToClipboard(context, label, value)
                    onCopyFeedback("$label copiado")
                },
                onSaveToAndroidContacts = {
                    launchSaveContactIntent(context, card)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp)
                    .height(resolvedPanelHeight)
                    .pointerInput(showNotesPanel) {
                        if (showNotesPanel) return@pointerInput
                        var panelSwipeAccum = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { panelSwipeAccum = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount < 0f) {
                                    panelSwipeAccum += dragAmount
                                }
                            },
                            onDragEnd = {
                                if (panelSwipeAccum < -80f) {
                                    showNotesPanel = true
                                }
                                panelSwipeAccum = 0f
                            },
                            onDragCancel = { panelSwipeAccum = 0f }
                        )
                    }
            )
        }
                }
            }
    }

        // Fondo atenuado y panel lateral deslizable de Notas (desde la derecha)
        AnimatedVisibility(
            visible = showNotesPanel,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showNotesPanel = false }
            )
        }

        AnimatedVisibility(
            visible = showNotesPanel,
            enter = slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            CardNotesPanel(
                cardTitle = card.displayTitle,
                notes = cardNotes,
                onNotesChange = onUpdateNotes,
                onCopyNote = { content ->
                    copyToClipboard(context, "Nota", content)
                    onCopyFeedback("Nota copiada")
                },
                onLockedFeedback = onCopyFeedback,
                onClose = { showNotesPanel = false }
            )
        }
    }

    // Modal para volver a tomar foto (escáner/cámara) o reemplazar desde imágenes/galería
    showPhotoSourceModal?.let { isFront ->
        val sideLabel = if (isFront) "anverso" else "reverso"
        AlertDialog(
            onDismissRequest = { showPhotoSourceModal = null },
            containerColor = colors.surfaceCard,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = "Cambiar foto del $sideLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Elige si quieres volver a tomar la foto o reemplazarla con una imagen de tu galería.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                    Button(
                        onClick = {
                            showPhotoSourceModal = null
                            if (isFront) onRetakeFrontPhoto() else onRetakeBackPhoto()
                        },
                        colors = CardeckColors.filledButtonColors(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Volver a tomar foto")
                    }
                    OutlinedButton(
                        onClick = {
                            showPhotoSourceModal = null
                            if (isFront) onPickFrontGallery() else onPickBackGallery()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reemplazar desde imágenes")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoSourceModal = null }) {
                    Text("Cancelar", color = colors.textMuted)
                }
            }
        )
    }
}

@Composable
private fun InlineEditBottomPanel(
    card: BusinessCardEntity,
    groups: List<CardGroupEntity>,
    onSave: (BusinessCardEntity) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CardeckColors.current

    var fullName by remember(card.id) { mutableStateOf(card.fullName) }
    var jobTitle by remember(card.id) { mutableStateOf(card.jobTitle) }
    var company by remember(card.id) { mutableStateOf(card.company) }
    val phones = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.phones.isEmpty()) add("") else addAll(card.phones)
        }
    }
    val bankAccounts = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.bankAccounts.isEmpty()) add("") else addAll(card.bankAccounts)
        }
    }
    val interbankAccounts = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.interbankAccounts.isEmpty()) add("") else addAll(card.interbankAccounts)
        }
    }
    val emails = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.emails.isEmpty()) add("") else addAll(card.emails)
        }
    }
    val websites = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.websites.isEmpty()) add("") else addAll(card.websites)
        }
    }
    val socials = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.socials.isEmpty()) add("") else addAll(card.socials)
        }
    }
    val qrCodes = remember(card.id) {
        mutableStateListOf<String>().apply {
            if (card.qrCodes.isEmpty()) add("") else addAll(card.qrCodes)
        }
    }
    var address by remember(card.id) { mutableStateOf(card.address) }
    val selectedGroupIds = remember(card.id) {
        mutableStateListOf<Long>().apply {
            addAll(card.groupIds.filter { it != CardGroupEntity.UNCATEGORIZED_ID })
        }
    }
    var groupMenuExpanded by remember { mutableStateOf(false) }

    val selectedGroupNames = groups
        .filter { it.id in selectedGroupIds }
        .joinToString(", ") { it.name }
        .ifBlank { "Sin carpeta" }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = colors.surfaceCard,
        tonalElevation = 0.dp,
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
        ) {
            // Encabezado con el mismo lineamiento gráfico que ContactBottomPanel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp, start = 20.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.35f))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editar contacto",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Toca la cámara en la tarjeta para cambiar la foto",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = onCancel,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Cancelar", color = colors.textMuted)
                        }
                        Button(
                            onClick = {
                                val effectiveGroupIds = selectedGroupIds
                                    .filter { id -> groups.any { it.id == id } }
                                    .distinct()
                                    .ifEmpty { listOf(CardGroupEntity.UNCATEGORIZED_ID) }
                                onSave(
                                    card.copy(
                                        groupId = effectiveGroupIds.first(),
                                        groupIdsJson = BusinessCardEntity.encodeLongList(effectiveGroupIds),
                                        fullName = fullName.trim(),
                                        jobTitle = jobTitle.trim(),
                                        company = company.trim(),
                                        phonesJson = BusinessCardEntity.encodeStringList(phones),
                                        bankAccountsJson = BusinessCardEntity.encodeStringList(bankAccounts),
                                        interbankAccountsJson = BusinessCardEntity.encodeStringList(interbankAccounts),
                                        emailsJson = BusinessCardEntity.encodeStringList(emails),
                                        websitesJson = BusinessCardEntity.encodeStringList(websites),
                                        socialsJson = BusinessCardEntity.encodeStringList(socials),
                                        qrCodesJson = BusinessCardEntity.encodeStringList(qrCodes),
                                        address = address.trim()
                                    )
                                )
                            },
                            colors = CardeckColors.filledButtonColors(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar")
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineGhost)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Selector múltiple de carpetas con checkboxes y el mismo formato de fila elevada
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (groupMenuExpanded) colors.accent else colors.outlineGhost,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { groupMenuExpanded = !groupMenuExpanded }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedGroupIds.size > 1) "Carpetas (${selectedGroupIds.size})" else "Carpetas",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (groupMenuExpanded) colors.accentContent else colors.textMuted
                            )
                            Text(
                                text = selectedGroupNames,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (groupMenuExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Seleccionar carpetas",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = groupMenuExpanded,
                        onDismissRequest = { groupMenuExpanded = false },
                        containerColor = colors.surfaceCard
                    ) {
                        groups.forEach { group ->
                            val isChecked = group.id in selectedGroupIds
                            val groupAccent = GroupIconCatalog.parseColor(group.accentColorHex, colors.accent)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = null,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = colors.accent,
                                                uncheckedColor = colors.textMuted,
                                                checkmarkColor = colors.onAccent
                                            )
                                        )
                                        Icon(
                                            imageVector = GroupIconCatalog.iconFor(group.iconKey),
                                            contentDescription = null,
                                            tint = if (isChecked) groupAccent else colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = group.name,
                                            color = if (isChecked) colors.textPrimary else colors.textMuted,
                                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                },
                                onClick = {
                                    if (isChecked) {
                                        selectedGroupIds.remove(group.id)
                                    } else {
                                        selectedGroupIds.add(group.id)
                                    }
                                }
                            )
                        }
                    }
                }

                EditableContactRow(
                    icon = Icons.Rounded.Person,
                    label = "Nombre",
                    value = fullName,
                    onValueChange = { fullName = it },
                    placeholder = "Agregar nombre completo"
                )
                EditableContactRow(
                    icon = Icons.Rounded.Badge,
                    label = "Cargo",
                    value = jobTitle,
                    onValueChange = { jobTitle = it },
                    placeholder = "Agregar cargo o puesto"
                )
                EditableContactRow(
                    icon = Icons.Rounded.Business,
                    label = "Empresa",
                    value = company,
                    onValueChange = { company = it },
                    placeholder = "Agregar empresa u organización"
                )

                RepeatableContactEditSection(
                    icon = Icons.Rounded.Call,
                    itemLabel = "Teléfono",
                    addLabel = "Agregar teléfono",
                    values = phones,
                    placeholder = "Ej. +51 999 888 777",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                RepeatableContactEditSection(
                    icon = Icons.Rounded.AccountBalance,
                    itemLabel = "Cuenta bancaria",
                    addLabel = "Agregar cuenta bancaria",
                    values = bankAccounts,
                    placeholder = "Ej. 19138662923056",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                RepeatableContactEditSection(
                    icon = Icons.Rounded.SwapHoriz,
                    itemLabel = "Cuenta interbancaria (CCI)",
                    addLabel = "Agregar CCI",
                    values = interbankAccounts,
                    placeholder = "Ej. 00219113866292305658",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                RepeatableContactEditSection(
                    icon = Icons.Rounded.Email,
                    itemLabel = "Correo",
                    addLabel = "Agregar correo",
                    values = emails,
                    placeholder = "Ej. contacto@empresa.com"
                )
                RepeatableContactEditSection(
                    icon = Icons.Rounded.Language,
                    itemLabel = "Sitio web",
                    addLabel = "Agregar web",
                    values = websites,
                    placeholder = "Ej. www.empresa.com"
                )
                RepeatableContactEditSection(
                    icon = Icons.Rounded.AlternateEmail,
                    itemLabel = "Red social",
                    addLabel = "Agregar red social",
                    values = socials,
                    placeholder = "Ej. @usuario o linkedin.com/in/..."
                )

                EditableContactRow(
                    icon = Icons.Rounded.LocationOn,
                    label = "Dirección",
                    value = address,
                    onValueChange = { address = it },
                    placeholder = "Agregar dirección",
                    singleLine = false,
                    maxLines = 2
                )

                RepeatableContactEditSection(
                    icon = Icons.Rounded.QrCode2,
                    itemLabel = "Código QR",
                    addLabel = "Agregar QR",
                    values = qrCodes,
                    placeholder = "Enlace o contenido del QR"
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditableContactRow(
    icon: ImageVector,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Sentences
    ),
    onRemove: (() -> Unit)? = null
) {
    val colors = CardeckColors.current
    val density = LocalDensity.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isFocused, imeBottomPx) {
        if (isFocused) {
            bringIntoViewRequester.bringIntoView()
            if (imeBottomPx > 0) {
                delay(120)
                bringIntoViewRequester.bringIntoView()
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .border(
                width = 1.dp,
                color = if (isFocused) colors.accent else colors.outlineGhost,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accentContent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isFocused) colors.accentContent else colors.textMuted
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else maxLines,
                keyboardOptions = keyboardOptions,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(colors.accentContent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Quitar $label",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun RepeatableContactEditSection(
    icon: ImageVector,
    itemLabel: String,
    addLabel: String,
    values: MutableList<String>,
    placeholder: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Sentences
    )
) {
    val colors = CardeckColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEachIndexed { index, item ->
            EditableContactRow(
                icon = icon,
                label = if (values.size > 1) "$itemLabel ${index + 1}" else itemLabel,
                value = item,
                onValueChange = { values[index] = it },
                placeholder = placeholder,
                keyboardOptions = keyboardOptions,
                onRemove = if (values.size > 1) {
                    { values.removeAt(index) }
                } else null
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { values.add("") }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = colors.accentContent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = addLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.accentContent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ContactBottomPanel(
    card: BusinessCardEntity,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSetExpanded: (Boolean) -> Unit,
    onReRunOcr: () -> Unit,
    onScanQr: () -> Unit,
    onShareNearby: () -> Unit,
    onShareCardPackage: () -> Unit,
    onShareVCard: () -> Unit,
    onSharePlainText: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onSaveToAndroidContacts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = CardeckColors.current
    var showRawOcr by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var pendingPickerAction by remember { mutableStateOf<ContactActionType?>(null) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = colors.surfaceCard,
        tonalElevation = 0.dp,
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -18f) onSetExpanded(true)
                            else if (dragAmount > 18f) onSetExpanded(false)
                        }
                    }
                    .clickable { onToggleExpand() }
                    .padding(top = 10.dp, bottom = 8.dp, start = 20.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.35f))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.displaySubtitle.isNotBlank()) {
                            Text(
                                text = card.displaySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconButton(
                            onClick = { showShareDialog = true },
                            colors = CardeckColors.tonalIconButtonColors(),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Compartir tarjeta",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        FilledTonalIconButton(
                            onClick = {
                                val plain = card.toPlainContactText().ifBlank {
                                    listOf(card.rawFrontText, card.rawBackText)
                                        .filter { it.isNotBlank() }
                                        .joinToString("\n")
                                }
                                if (plain.isNotBlank()) {
                                    onCopyText("Contacto completo", plain)
                                }
                            },
                            colors = CardeckColors.tonalIconButtonColors(),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar todo el contacto",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                            contentDescription = if (isExpanded) "Contraer panel" else "Expandir panel",
                            tint = colors.textMuted
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                if (card.phones.isNotEmpty()) {
                    item {
                        AssistChip(
                            onClick = {
                                if (card.phones.size == 1) launchDial(context, card.phones.first())
                                else pendingPickerAction = ContactActionType.CALL
                            },
                            label = { Text("Llamar") },
                            leadingIcon = { Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                if (card.phones.size == 1) launchWhatsApp(context, card.phones.first())
                                else pendingPickerAction = ContactActionType.WHATSAPP
                            },
                            label = { Text("WhatsApp") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                if (card.emails.isNotEmpty()) {
                    item {
                        AssistChip(
                            onClick = {
                                if (card.emails.size == 1) launchEmail(context, card.emails.first())
                                else pendingPickerAction = ContactActionType.EMAIL
                            },
                            label = { Text("Correo") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                if (card.websites.isNotEmpty()) {
                    item {
                        AssistChip(
                            onClick = {
                                val raw = card.websites.first()
                                val url = if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            label = { Text("Web") },
                            leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                item {
                    AssistChip(
                        onClick = { showShareDialog = true },
                        label = { Text("Compartir") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onSaveToAndroidContacts,
                        label = { Text("Guardar en Contactos") },
                        leadingIcon = { Icon(Icons.Rounded.PersonAddAlt1, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onReRunOcr,
                        label = { Text("Re-escanear OCR") },
                        leadingIcon = { Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onScanQr,
                        label = { Text("Detectar QR") },
                        leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            HorizontalDivider(color = colors.outlineGhost)

            SelectionContainer {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (card.fullName.isNotBlank()) {
                        ContactTextRow(Icons.Rounded.Person, "Nombre", card.fullName) { onCopyText("Nombre", card.fullName) }
                    }
                    if (card.jobTitle.isNotBlank()) {
                        ContactTextRow(Icons.Rounded.Badge, "Cargo", card.jobTitle) { onCopyText("Cargo", card.jobTitle) }
                    }
                    if (card.company.isNotBlank()) {
                        ContactTextRow(Icons.Rounded.Business, "Empresa", card.company) { onCopyText("Empresa", card.company) }
                    }
                    card.phones.forEachIndexed { idx, phone ->
                        ContactTextRow(
                            Icons.Rounded.Call,
                            if (card.phones.size > 1) "Teléfono ${idx + 1}" else "Teléfono",
                            phone
                        ) { onCopyText("Teléfono", phone) }
                    }
                    card.bankAccounts.forEachIndexed { idx, account ->
                        ContactTextRow(
                            Icons.Rounded.AccountBalance,
                            if (card.bankAccounts.size > 1) "Cuenta bancaria ${idx + 1}" else "Cuenta bancaria",
                            account
                        ) { onCopyText("Cuenta bancaria", account) }
                    }
                    card.interbankAccounts.forEachIndexed { idx, cci ->
                        ContactTextRow(
                            Icons.Rounded.SwapHoriz,
                            if (card.interbankAccounts.size > 1) "Cuenta interbancaria (CCI) ${idx + 1}" else "Cuenta interbancaria (CCI)",
                            cci
                        ) { onCopyText("CCI", cci) }
                    }
                    card.emails.forEachIndexed { idx, email ->
                        ContactTextRow(
                            Icons.Rounded.Email,
                            if (card.emails.size > 1) "Correo ${idx + 1}" else "Correo",
                            email
                        ) { onCopyText("Correo", email) }
                    }
                    card.websites.forEach { web ->
                        ContactTextRow(Icons.Rounded.Language, "Sitio web", web) { onCopyText("Sitio web", web) }
                    }
                    card.socials.forEach { social ->
                        ContactTextRow(Icons.Rounded.AlternateEmail, "Red social", social) { onCopyText("Red social", social) }
                    }
                    if (card.address.isNotBlank()) {
                        ContactTextRow(Icons.Rounded.LocationOn, "Dirección", card.address) { onCopyText("Dirección", card.address) }
                    }
                    if (card.cardUid.isNotBlank()) {
                        ContactTextRow(Icons.Rounded.Fingerprint, "ID único de tarjeta", card.cardUid) {
                            onCopyText("ID de tarjeta", card.cardUid)
                        }
                    }

                    if (card.rawFrontText.isNotBlank() || card.rawBackText.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.outlineGhost)
                        TextButton(onClick = { showRawOcr = !showRawOcr }, contentPadding = PaddingValues(0.dp)) {
                            Text(
                                text = if (showRawOcr) "Ocultar texto OCR detectado" else "Ver todo el texto OCR detectado",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentContent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showRawOcr) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.accentContent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = showRawOcr, enter = expandVertically(), exit = shrinkVertically()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (card.rawFrontText.isNotBlank()) {
                                    Text("ANVERSO", style = MaterialTheme.typography.labelSmall, color = colors.accentContent, fontWeight = FontWeight.Bold)
                                    Text(card.rawFrontText, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                }
                                if (card.rawBackText.isNotBlank()) {
                                    Text("REVERSO", style = MaterialTheme.typography.labelSmall, color = colors.accentContent, fontWeight = FontWeight.Bold)
                                    Text(card.rawBackText, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                }
                            }
                        }
                    }

                    // Sección de códigos QR detectados y reconstruidos (con botón para detectar desde la imagen)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.outlineGhost)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = colors.accentContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (card.qrCodes.size) {
                                    0 -> "Códigos QR"
                                    1 -> "Código QR"
                                    else -> "Códigos QR (${card.qrCodes.size})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = onScanQr,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (card.qrCodes.isEmpty()) "Detectar QR" else "Re-detectar",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentContent
                            )
                        }
                    }
                    if (card.qrCodes.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(card.qrCodes, key = { it }) { qrValue ->
                                RegeneratedQrTile(
                                    qrValue = qrValue,
                                    onClick = { launchQrAction(context, qrValue, onCopyText) },
                                    onLongClick = { onCopyText("QR", qrValue) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Toca \"Detectar QR\" para buscar códigos QR en la foto y reconstruirlos aquí.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showShareDialog) {
        ShareCardDialog(
            cardTitle = card.displayTitle,
            onShareNearby = {
                showShareDialog = false
                onShareNearby()
            },
            onSharePackage = {
                showShareDialog = false
                onShareCardPackage()
            },
            onShareVCard = {
                showShareDialog = false
                onShareVCard()
            },
            onSharePlainText = {
                showShareDialog = false
                onSharePlainText()
            },
            onDismiss = { showShareDialog = false }
        )
    }

    pendingPickerAction?.let { action ->
        val (title, icon, options) = when (action) {
            ContactActionType.CALL -> Triple("Seleccionar número para llamar", Icons.Rounded.Call, card.phones)
            ContactActionType.WHATSAPP -> Triple("Seleccionar número para WhatsApp", Icons.AutoMirrored.Rounded.Chat, card.phones)
            ContactActionType.EMAIL -> Triple("Seleccionar correo", Icons.Rounded.Email, card.emails)
        }
        ContactOptionPickerDialog(
            title = title,
            icon = icon,
            options = options,
            onSelect = { selected ->
                pendingPickerAction = null
                when (action) {
                    ContactActionType.CALL -> launchDial(context, selected)
                    ContactActionType.WHATSAPP -> launchWhatsApp(context, selected)
                    ContactActionType.EMAIL -> launchEmail(context, selected)
                }
            },
            onDismiss = { pendingPickerAction = null }
        )
    }
}

@Composable
private fun ShareCardDialog(
    cardTitle: String,
    onShareNearby: () -> Unit,
    onSharePackage: () -> Unit,
    onShareVCard: () -> Unit,
    onSharePlainText: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CardeckColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Compartir tarjeta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = cardTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareOptionRow(
                    icon = Icons.Rounded.QrCode2,
                    title = "Enviar por cercanía (QR sin internet)",
                    description = "Bluetooth + Wi-Fi Direct · El otro teléfono escanea el QR",
                    onClick = onShareNearby
                )
                ShareOptionRow(
                    icon = Icons.Rounded.Style,
                    title = "Tarjeta Cardeck (.cardeck)",
                    description = "Incluye imágenes, todos los campos y QRs (sin carpetas)",
                    onClick = onSharePackage
                )
                ShareOptionRow(
                    icon = Icons.Rounded.ContactPage,
                    title = "Contacto vCard (.vcf)",
                    description = "Compatible con Contactos de Android/iOS y WhatsApp",
                    onClick = onShareVCard
                )
                ShareOptionRow(
                    icon = Icons.Rounded.Description,
                    title = "Texto plano",
                    description = "Datos escritos listos para pegar o enviar por mensaje",
                    onClick = onSharePlainText
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textMuted)
            }
        }
    )
}

@Composable
private fun ShareOptionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = CardeckColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
    }
}

@Composable
private fun ContactOptionPickerDialog(
    title: String,
    icon: ImageVector,
    options: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CardeckColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .clickable { onSelect(item) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(18.dp))
                        Text(item, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.textMuted) } }
    )
}

private fun launchDial(context: Context, phone: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
}

private fun launchWhatsApp(context: Context, rawPhone: String) {
    val trimmed = rawPhone.trim()
    val digitsOnly = trimmed.filter { it.isDigit() }
    if (digitsOnly.isEmpty()) return
    val normalized = if (!trimmed.startsWith("+") && digitsOnly.length == 9 && digitsOnly.startsWith("9")) {
        "51$digitsOnly"
    } else {
        digitsOnly
    }
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalized"))) }
}

private fun launchEmail(context: Context, email: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))) }
}

@Composable
private fun ContactTextRow(
    icon: ImageVector,
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    val colors = CardeckColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .clickable { onCopy() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
        }
        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar $label", tint = colors.textMuted.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RegeneratedQrTile(
    qrValue: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = CardeckColors.current
    val qrBitmap = remember(qrValue) { CardQrProcessor.generateQrBitmap(qrValue, sizePx = 280) }
    val label = remember(qrValue) { CardQrProcessor.labelForQr(qrValue) }
    val preview = remember(qrValue) { CardQrProcessor.previewForQr(qrValue) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.outlineGhost),
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Código QR: $label",
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colors.accentContent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = preview,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun launchQrAction(
    context: Context,
    rawQr: String,
    onCopyText: (String, String) -> Unit
) {
    val trimmed = rawQr.trim()
    val lower = trimmed.lowercase()
    when {
        lower.startsWith("http://") || lower.startsWith("https://") -> {
            val opened = runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)))
            }.isSuccess
            if (!opened) onCopyText("QR", trimmed)
        }
        lower.startsWith("www.") -> {
            val opened = runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://$trimmed")))
            }.isSuccess
            if (!opened) onCopyText("QR", trimmed)
        }
        lower.startsWith("mailto:") -> {
            val opened = runCatching {
                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(trimmed)))
            }.isSuccess
            if (!opened) onCopyText("QR", trimmed)
        }
        lower.startsWith("tel:") -> {
            val opened = runCatching {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(trimmed)))
            }.isSuccess
            if (!opened) onCopyText("QR", trimmed)
        }
        else -> {
            onCopyText("QR", trimmed)
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun launchSaveContactIntent(context: Context, card: BusinessCardEntity) {
    val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
        type = ContactsContract.RawContacts.CONTENT_TYPE
        if (card.fullName.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, card.fullName)
        if (card.company.isNotBlank()) putExtra(ContactsContract.Intents.Insert.COMPANY, card.company)
        if (card.jobTitle.isNotBlank()) putExtra(ContactsContract.Intents.Insert.JOB_TITLE, card.jobTitle)
        if (card.phones.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.PHONE, card.phones.first())
        if (card.phones.size > 1) putExtra(ContactsContract.Intents.Insert.SECONDARY_PHONE, card.phones[1])
        if (card.emails.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.EMAIL, card.emails.first())
        if (card.emails.size > 1) putExtra(ContactsContract.Intents.Insert.SECONDARY_EMAIL, card.emails[1])
        if (card.address.isNotBlank()) putExtra(ContactsContract.Intents.Insert.POSTAL, card.address)
        val extraNotes = buildString {
            if (card.bankAccounts.isNotEmpty()) appendLine("Cuenta bancaria: ${card.bankAccounts.joinToString(", ")}")
            if (card.interbankAccounts.isNotEmpty()) appendLine("CCI: ${card.interbankAccounts.joinToString(", ")}")
            if (card.websites.isNotEmpty()) appendLine("Web: ${card.websites.joinToString(", ")}")
            if (card.socials.isNotEmpty()) appendLine("Redes: ${card.socials.joinToString(", ")}")
            if (card.shareableNotesText.isNotBlank()) appendLine(card.shareableNotesText)
        }.trim()
        if (extraNotes.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NOTES, extraNotes)
    }
    runCatching { context.startActivity(intent) }
}

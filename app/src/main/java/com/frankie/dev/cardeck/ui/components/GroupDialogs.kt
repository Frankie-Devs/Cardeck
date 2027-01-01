// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.frankie.dev.cardeck.data.CardGroupEntity
import com.frankie.dev.cardeck.ui.model.GroupIconCatalog
import com.frankie.dev.cardeck.ui.theme.AccentContrastUtils
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun GroupEditorDialog(
    existingGroup: CardGroupEntity? = null,
    canDelete: Boolean = false,
    recentColors: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorHex: String) -> Unit,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val colors = CardeckColors.current
    var name by remember(existingGroup) { mutableStateOf(existingGroup?.name ?: "") }
    var selectedIcon by remember(existingGroup) { mutableStateOf(existingGroup?.iconKey ?: "work") }
    var selectedColorHex by remember(existingGroup) {
        mutableStateOf(existingGroup?.accentColorHex ?: GroupIconCatalog.accentColors.first())
    }
    var showCustomColorPicker by remember { mutableStateOf(false) }

    val selectedColor = GroupIconCatalog.parseColor(selectedColorHex)
    val isCustomSelected = GroupIconCatalog.accentColors.none { it.equals(selectedColorHex, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existingGroup == null) "Nuevo grupo" else "Editar grupo",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (existingGroup != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onShare != null) {
                            IconButton(
                                onClick = onShare,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Compartir carpeta",
                                    tint = colors.accentContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (canDelete && onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar grupo",
                                    tint = colors.redError,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(
                            text = "Nombre del grupo",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    placeholder = {
                        Text(
                            text = "Ej. Proveedores...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    singleLine = true,
                    maxLines = 1,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Color del grupo",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    // Botón de selector de color personalizado (con tecnología de contraste WCAG integrada)
                    item {
                        val onCustomColor = AccentContrastUtils.pickContrastingOnColor(selectedColor)
                        val customContrast = AccentContrastUtils.contrastRatio(selectedColor, colors.surfaceCard)
                        val customBorderColor = when {
                            isCustomSelected && customContrast < 1.8f -> colors.textPrimary
                            isCustomSelected -> onCustomColor
                            else -> colors.outlineGhost
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isCustomSelected) selectedColor else colors.surfaceElevated)
                                .border(
                                    width = if (isCustomSelected) 2.5.dp else 1.dp,
                                    color = customBorderColor,
                                    shape = CircleShape
                                )
                                .clickable { showCustomColorPicker = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Colorize,
                                contentDescription = "Color personalizado",
                                tint = if (isCustomSelected) onCustomColor else colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    items(GroupIconCatalog.accentColors) { hex ->
                        val color = GroupIconCatalog.parseColor(hex)
                        val isSelected = hex.equals(selectedColorHex, ignoreCase = true)
                        val onSwatch = AccentContrastUtils.pickContrastingOnColor(color)
                        val swatchContrast = AccentContrastUtils.contrastRatio(color, colors.surfaceCard)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        if (swatchContrast < 1.8f) colors.textPrimary else onSwatch
                                    } else {
                                        colors.outlineGhost.copy(alpha = 0.65f)
                                    },
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = onSwatch,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Icono del grupo",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GroupIconCatalog.options) { option ->
                        val isSelected = option.key == selectedIcon
                        val readableIconTint = AccentContrastUtils.resolveReadableAccentContent(
                            accent = selectedColor,
                            darkTheme = colors.isDarkTheme,
                            surfaceColor = colors.surfaceCard
                        )
                        val outlineTint = AccentContrastUtils.resolveAccentOutline(
                            accent = selectedColor,
                            darkTheme = colors.isDarkTheme,
                            surfaceColor = colors.surfaceCard
                        )
                        Surface(
                            onClick = { selectedIcon = option.key },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) selectedColor.copy(alpha = 0.22f)
                            else colors.surfaceElevated,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) outlineTint else Color.Transparent
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = if (isSelected) readableIconTint else colors.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), selectedIcon, selectedColorHex) },
                enabled = name.isNotBlank(),
                colors = CardeckColors.filledButtonColors(),
                border = CardeckColors.filledButtonBorder()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textMuted)
            }
        }
    )

    if (showCustomColorPicker) {
        CustomColorPickerSheet(
            initialColor = selectedColor,
            recentColors = recentColors,
            onColorSelected = { picked ->
                selectedColorHex = AccentContrastUtils.toHexRgb(picked)
            },
            onDismissRequest = { showCustomColorPicker = false }
        )
    }
}

@Composable
fun ReorderGroupsDialog(
    groups: List<CardGroupEntity>,
    onDismiss: () -> Unit,
    onSaveOrder: (List<Long>) -> Unit
) {
    val colors = CardeckColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val items = remember(groups) {
        mutableStateListOf<CardGroupEntity>().apply { addAll(groups) }
    }

    var draggedItemId by remember { mutableStateOf<Long?>(null) }
    var draggedDistance by remember { mutableFloatStateOf(0f) }

    val handleHitWidthPx = with(density) { 52.dp.toPx() }
    val buttonsHitWidthPx = with(density) { 80.dp.toPx() }
    val autoScrollEdgePx = with(density) { 44.dp.toPx() }

    fun handleDragDelta(dy: Float, pointerY: Float, viewportHeight: Float) {
        val currentId = draggedItemId ?: return
        val currentIndex = items.indexOfFirst { it.id == currentId }
        if (currentIndex == -1) return

        draggedDistance += dy
        if (currentIndex == 0 && draggedDistance < -24f) {
            draggedDistance = -24f
        } else if (currentIndex == items.lastIndex && draggedDistance > 24f) {
            draggedDistance = 24f
        }

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val currentInfo = visibleItems.firstOrNull { it.key == currentId } ?: return
        val draggedCenterY = currentInfo.offset + currentInfo.size / 2f + draggedDistance

        if (draggedDistance > 0f && currentIndex < items.lastIndex) {
            val nextInfo = visibleItems.firstOrNull { it.index == currentInfo.index + 1 }
            if (nextInfo != null && draggedCenterY > nextInfo.offset + nextInfo.size / 2f) {
                val step = (nextInfo.offset - currentInfo.offset).toFloat()
                val moved = items.removeAt(currentIndex)
                items.add(currentIndex + 1, moved)
                draggedDistance -= step
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } else if (draggedDistance < 0f && currentIndex > 0) {
            val prevInfo = visibleItems.firstOrNull { it.index == currentInfo.index - 1 }
            if (prevInfo != null && draggedCenterY < prevInfo.offset + prevInfo.size / 2f) {
                val step = (prevInfo.offset - currentInfo.offset).toFloat()
                val moved = items.removeAt(currentIndex)
                items.add(currentIndex - 1, moved)
                draggedDistance -= step
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }

        if (pointerY < autoScrollEdgePx && dy < 0f && listState.canScrollBackward) {
            scope.launch { listState.scrollBy(-18f) }
        } else if (pointerY > viewportHeight - autoScrollEdgePx && dy > 0f && listState.canScrollForward) {
            scope.launch { listState.scrollBy(18f) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Column {
                Text(
                    text = "Ordenar carpetas",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Arrastra o usa las flechas para cambiar el orden",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        },
        text = {
            LazyColumn(
                state = listState,
                userScrollEnabled = draggedItemId == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val viewportWidth = size.width.toFloat()
                            val viewportHeight = size.height.toFloat()

                            // No interceptar las flechas de subir/bajar a la derecha
                            if (down.position.x >= viewportWidth - buttonsHitWidthPx) return@awaitEachGesture

                            val touchY = down.position.y.toInt() + listState.layoutInfo.viewportStartOffset
                            val touchedItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                touchY in info.offset..(info.offset + info.size)
                            } ?: return@awaitEachGesture
                            val targetId = touchedItem.key as? Long ?: return@awaitEachGesture

                            val isOnHandle = down.position.x <= handleHitWidthPx
                            val pointerId = down.id
                            var lastY = down.position.y

                            if (!isOnHandle) {
                                // En el cuerpo de la fila, activar drag & drop tras pulsación prolongada
                                val longPressMs = viewConfiguration.longPressTimeoutMillis
                                val touchSlop = viewConfiguration.touchSlop
                                var cancelled = false
                                val exitedEarly = withTimeoutOrNull(longPressMs) {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                        if (change == null || !change.pressed) {
                                            cancelled = true
                                            return@withTimeoutOrNull true
                                        }
                                        val dx = change.position.x - down.position.x
                                        val dy = change.position.y - down.position.y
                                        if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                                            cancelled = true
                                            return@withTimeoutOrNull true
                                        }
                                        lastY = change.position.y
                                    }
                                }
                                if (exitedEarly != null || cancelled) return@awaitEachGesture
                            }

                            draggedItemId = targetId
                            draggedDistance = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    val dy = change.position.y - lastY
                                    lastY = change.position.y
                                    change.consume()
                                    if (dy != 0f) {
                                        handleDragDelta(dy, change.position.y, viewportHeight)
                                    }
                                }
                            } finally {
                                draggedItemId = null
                                draggedDistance = 0f
                            }
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(items, key = { _, g -> g.id }) { index, group ->
                    val accent = GroupIconCatalog.parseColor(group.accentColorHex, colors.accent)
                    val isDragging = draggedItemId == group.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDragging) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(
                            width = if (isDragging) 1.5.dp else 1.dp,
                            color = if (isDragging) colors.accentOutline else colors.outlineGhost
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                placementSpec = if (isDragging) null else spring(
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) draggedDistance else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                                shadowElevation = if (isDragging) with(density) { 10.dp.toPx() } else 0f
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Arrastrar para reordenar",
                                tint = if (isDragging) colors.accentContent else colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = GroupIconCatalog.iconFor(group.iconKey),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val moved = items.removeAt(index)
                                        items.add(index - 1, moved)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Subir",
                                    tint = if (index > 0) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < items.lastIndex) {
                                        val moved = items.removeAt(index)
                                        items.add(index + 1, moved)
                                    }
                                },
                                enabled = index < items.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Bajar",
                                    tint = if (index < items.lastIndex) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveOrder(items.map { it.id }) },
                colors = CardeckColors.filledButtonColors(),
                border = CardeckColors.filledButtonBorder()
            ) {
                Text("Guardar orden")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textMuted)
            }
        }
    )
}

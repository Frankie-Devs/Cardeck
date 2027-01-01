// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frankie.dev.cardeck.data.CardNote
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Panel lateral deslizable (desde la derecha) para gestionar múltiples notas por tarjeta.
 * - Permite crear, editar, copiar y eliminar notas.
 * - Cada nota puede bloquearse (`isLocked = true`) para impedir ediciones/borrado hasta desbloquearla
 *   y excluirla automáticamente al compartir la tarjeta, una carpeta o el tarjetero completo.
 */
@Composable
fun CardNotesPanel(
    cardTitle: String,
    notes: List<CardNote>,
    onNotesChange: (List<CardNote>) -> Unit,
    onCopyNote: (String) -> Unit,
    onLockedFeedback: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CardeckColors.current
    var newNoteText by remember { mutableStateOf("") }
    var newNoteLocked by remember { mutableStateOf(false) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var editingNoteText by remember { mutableStateOf("") }
    var closeDragAccum by remember { mutableFloatStateOf(0f) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.90f)
            .widthIn(max = 420.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { closeDragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            closeDragAccum += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (closeDragAccum > 96f) {
                            onClose()
                        }
                        closeDragAccum = 0f
                    },
                    onDragCancel = { closeDragAccum = 0f }
                )
            },
        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
        color = colors.surfaceCard,
        contentColor = colors.textPrimary,
        border = BorderStroke(1.dp, colors.outlineGhost),
        shadowElevation = 18.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Encabezado del panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Notas",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (notes.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.accentSoft
                                ) {
                                    Text(
                                        text = notes.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentContent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = cardTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar notas",
                        tint = colors.textPrimary
                    )
                }
            }

            // Aviso compacto sobre privacidad de notas bloqueadas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.amberPause,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Las notas bloqueadas no se editan ni se comparten.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compositor para nueva nota
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newNoteText,
                    onValueChange = { newNoteText = it },
                    label = {
                        Text(
                            text = "Nueva nota",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    placeholder = {
                        Text(
                            text = "Escribe un recordatorio, precio o detalle...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = newNoteLocked,
                        onClick = { newNoteLocked = !newNoteLocked },
                        label = {
                            Text(
                                text = if (newNoteLocked) "Bloqueada" else "Sin bloqueo",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (newNoteLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.amberPauseSoft,
                            selectedLabelColor = colors.amberPause,
                            selectedLeadingIconColor = colors.amberPause,
                            labelColor = colors.textMuted,
                            iconColor = colors.textMuted
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val trimmed = newNoteText.trim()
                            if (trimmed.isNotEmpty()) {
                                val now = System.currentTimeMillis()
                                val created = CardNote(
                                    id = UUID.randomUUID().toString(),
                                    content = trimmed,
                                    isLocked = newNoteLocked,
                                    createdAt = now,
                                    updatedAt = now
                                )
                                onNotesChange(listOf(created) + notes)
                                newNoteText = ""
                                newNoteLocked = false
                            }
                        },
                        enabled = newNoteText.isNotBlank(),
                        colors = CardeckColors.filledButtonColors(),
                        border = CardeckColors.filledButtonBorder(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Agregar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.outlineGhost)

            if (notes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                            contentDescription = null,
                            tint = colors.textMuted.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Aún no hay notas",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Las notas que agregues también aparecen al buscar tarjetas desde el inicio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        val isEditingThis = editingNoteId == note.id && !note.isLocked
                        val stamp = remember(note.updatedAt) {
                            dateFormatter.format(Date(note.updatedAt))
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (note.isLocked) colors.amberPause.copy(alpha = 0.45f) else colors.outlineGhost
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Cabecera de cada nota: estado de candado + acciones
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (note.isLocked) {
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.amberPauseSoft
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lock,
                                                        contentDescription = null,
                                                        tint = colors.amberPause,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Privada",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.amberPause,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = stamp,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val togglingToLocked = !note.isLocked
                                                if (togglingToLocked && editingNoteId == note.id) {
                                                    editingNoteId = null
                                                }
                                                val updated = notes.map { item ->
                                                    if (item.id == note.id) {
                                                        item.copy(
                                                            isLocked = togglingToLocked,
                                                            updatedAt = System.currentTimeMillis()
                                                        )
                                                    } else item
                                                }
                                                onNotesChange(updated)
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (note.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = if (note.isLocked) "Desbloquear nota" else "Bloquear nota",
                                                tint = if (note.isLocked) colors.amberPause else colors.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onCopyNote(note.content) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copiar nota",
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                if (note.isLocked) {
                                                    onLockedFeedback("Desbloquea la nota para editarla")
                                                } else if (isEditingThis) {
                                                    editingNoteId = null
                                                } else {
                                                    editingNoteId = note.id
                                                    editingNoteText = note.content
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Editar nota",
                                                tint = when {
                                                    note.isLocked -> colors.textMuted.copy(alpha = 0.35f)
                                                    isEditingThis -> colors.accentContent
                                                    else -> colors.textPrimary
                                                },
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                if (note.isLocked) {
                                                    onLockedFeedback("Desbloquea la nota para eliminarla")
                                                } else {
                                                    if (editingNoteId == note.id) editingNoteId = null
                                                    onNotesChange(notes.filterNot { it.id == note.id })
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Eliminar nota",
                                                tint = if (note.isLocked) {
                                                    colors.textMuted.copy(alpha = 0.35f)
                                                } else {
                                                    colors.redError
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (isEditingThis) {
                                    OutlinedTextField(
                                        value = editingNoteText,
                                        onValueChange = { editingNoteText = it },
                                        minLines = 2,
                                        maxLines = 6,
                                        shape = CardeckColors.inputShape,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences
                                        ),
                                        colors = CardeckColors.outlinedTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { editingNoteId = null }) {
                                            Text("Cancelar", color = colors.textMuted)
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(
                                            onClick = {
                                                val clean = editingNoteText.trim()
                                                if (clean.isNotEmpty()) {
                                                    val updated = notes.map { item ->
                                                        if (item.id == note.id) {
                                                            item.copy(
                                                                content = clean,
                                                                updatedAt = System.currentTimeMillis()
                                                            )
                                                        } else item
                                                    }
                                                    onNotesChange(updated)
                                                    editingNoteId = null
                                                }
                                            },
                                            enabled = editingNoteText.isNotBlank(),
                                            colors = CardeckColors.filledButtonColors(),
                                            border = CardeckColors.filledButtonBorder(),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Guardar")
                                        }
                                    }
                                } else {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (note.isLocked) {
                                                    onLockedFeedback("Nota bloqueada · tócala en el candado para editar")
                                                } else {
                                                    editingNoteId = note.id
                                                    editingNoteText = note.content
                                                }
                                            }
                                            .padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

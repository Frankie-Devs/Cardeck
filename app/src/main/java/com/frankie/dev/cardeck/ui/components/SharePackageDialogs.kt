// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frankie.dev.cardeck.data.CardGroupEntity
import com.frankie.dev.cardeck.data.SharedGroupMeta
import com.frankie.dev.cardeck.ui.model.GroupIconCatalog
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import com.frankie.dev.cardeck.ui.viewmodel.PendingPackageImport

private sealed interface ImportFolderChoice {
    data class CreateSuggested(val meta: SharedGroupMeta) : ImportFolderChoice
    data class ExistingGroup(val groupId: Long) : ImportFolderChoice
}

@Composable
fun SharePackageModeDialog(
    title: String,
    subtitle: String,
    onShareNearby: () -> Unit,
    onShareFile: () -> Unit,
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PackageShareOptionRow(
                    icon = Icons.Rounded.QrCode2,
                    title = "Enviar por cercanía (QR sin internet)",
                    description = "Bluetooth + Wi-Fi Direct · El otro teléfono escanea el QR",
                    onClick = onShareNearby
                )
                PackageShareOptionRow(
                    icon = Icons.Rounded.Style,
                    title = "Archivo Cardeck (.cardeck)",
                    description = "Enviar por WhatsApp, correo o guardar como archivo",
                    onClick = onShareFile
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
private fun PackageShareOptionRow(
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
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
fun PendingPackageImportDialog(
    pending: PendingPackageImport,
    normalGroups: List<CardGroupEntity>,
    onUpdateExistingSingleCard: (PendingPackageImport.SingleCard) -> Unit,
    onChooseImportSingleAsNew: () -> Unit,
    onImportSingleToExistingGroup: (PendingPackageImport.SingleCard, Long) -> Unit,
    onImportSingleCreatingGroup: (PendingPackageImport.SingleCard, SharedGroupMeta) -> Unit,
    onImportCollection: (PendingPackageImport.Collection, Boolean, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    when (pending) {
        is PendingPackageImport.SingleCard -> {
            SingleCardImportDialog(
                pending = pending,
                normalGroups = normalGroups,
                onUpdateExisting = { onUpdateExistingSingleCard(pending) },
                onChooseImportAsNew = onChooseImportSingleAsNew,
                onImportToExistingGroup = { gid -> onImportSingleToExistingGroup(pending, gid) },
                onImportCreatingGroup = { meta -> onImportSingleCreatingGroup(pending, meta) },
                onDismiss = onDismiss
            )
        }
        is PendingPackageImport.Collection -> {
            if (pending.payload.isFullDeck) {
                DeckImportDialog(
                    pending = pending,
                    onImport = { updateExisting ->
                        onImportCollection(pending, updateExisting, null)
                    },
                    onDismiss = onDismiss
                )
            } else {
                FolderImportDialog(
                    pending = pending,
                    normalGroups = normalGroups,
                    onImport = { updateExisting, targetGroupOverrideId ->
                        onImportCollection(pending, updateExisting, targetGroupOverrideId)
                    },
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun SingleCardImportDialog(
    pending: PendingPackageImport.SingleCard,
    normalGroups: List<CardGroupEntity>,
    onUpdateExisting: () -> Unit,
    onChooseImportAsNew: () -> Unit,
    onImportToExistingGroup: (Long) -> Unit,
    onImportCreatingGroup: (SharedGroupMeta) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CardeckColors.current
    val matching = pending.matchingCard

    if (matching != null && !pending.forceCreateNew) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = colors.surfaceCard,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textPrimary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Update,
                    contentDescription = null,
                    tint = colors.accentContent,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Tarjeta ya existente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ya tienes registrada una tarjeta con el mismo ID. ¿Deseas actualizarla con los datos recibidos o guardarla como una tarjeta nueva?",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.outlineGhost),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "En tu tarjetero: ${matching.displayTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val incomingTitle = pending.payload.displayTitle
                            if (!incomingTitle.equals(matching.displayTitle, ignoreCase = true)) {
                                Text(
                                    text = "Recibida: $incomingTitle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "ID: ${pending.resolvedUid}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onUpdateExisting,
                            colors = CardeckColors.filledButtonColors(),
                            border = CardeckColors.filledButtonBorder(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                        ) {
                            Text("Actualizar tarjeta")
                        }
                        FilledTonalButton(
                            onClick = onChooseImportAsNew,
                            colors = CardeckColors.tonalButtonColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                        ) {
                            Text("Guardar como tarjeta nueva")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = colors.textMuted)
                }
            }
        )
        return
    }

    val suggested = pending.payload.suggestedGroup?.takeIf { it.name.isNotBlank() }
    val matchedExistingGroup = remember(suggested, normalGroups) {
        suggested?.let { meta ->
            normalGroups.firstOrNull { it.name.equals(meta.name.trim(), ignoreCase = true) }
        }
    }
    val defaultChoice = remember(pending.uri, suggested, matchedExistingGroup, normalGroups) {
        when {
            matchedExistingGroup != null -> ImportFolderChoice.ExistingGroup(matchedExistingGroup.id)
            suggested != null -> ImportFolderChoice.CreateSuggested(suggested)
            normalGroups.isNotEmpty() -> ImportFolderChoice.ExistingGroup(normalGroups.first().id)
            else -> ImportFolderChoice.ExistingGroup(CardGroupEntity.UNCATEGORIZED_ID)
        }
    }
    var selectedChoice by remember(pending.uri, defaultChoice) { mutableStateOf(defaultChoice) }
    val importOptions = remember(normalGroups) {
        listOf(CardGroupEntity.uncategorized()) + normalGroups
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Importar tarjeta (.cardeck)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${pending.payload.displayTitle} · ${pending.resolvedUid}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (suggested != null) {
                        "Carpeta sugerida preseleccionada. Si eliges otra, no se creará la carpeta sugerida:"
                    } else {
                        "Elige en qué carpeta guardar la tarjeta recibida:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                FolderPickerList(
                    suggested = suggested,
                    matchedExistingGroup = matchedExistingGroup,
                    importOptions = importOptions,
                    selectedChoice = selectedChoice,
                    suggestedSubtitle = "Se creará con su nombre, ícono y color",
                    onSelectChoice = { selectedChoice = it }
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = colors.textMuted)
                }
                Button(
                    onClick = {
                        when (val choice = selectedChoice) {
                            is ImportFolderChoice.CreateSuggested -> onImportCreatingGroup(choice.meta)
                            is ImportFolderChoice.ExistingGroup -> onImportToExistingGroup(choice.groupId)
                        }
                    },
                    colors = CardeckColors.filledButtonColors(),
                    border = CardeckColors.filledButtonBorder(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Text(
                        text = if (selectedChoice is ImportFolderChoice.CreateSuggested) {
                            "Crear e importar"
                        } else {
                            "Importar"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    )
}

@Composable
private fun FolderImportDialog(
    pending: PendingPackageImport.Collection,
    normalGroups: List<CardGroupEntity>,
    onImport: (updateExisting: Boolean, targetGroupOverrideId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CardeckColors.current
    val payload = pending.payload
    val suggested = payload.groups.firstOrNull()?.takeIf { it.name.isNotBlank() }
        ?: payload.title.takeIf { it.isNotBlank() }?.let { SharedGroupMeta(name = it) }
    val matchedExistingGroup = remember(suggested, normalGroups) {
        suggested?.let { meta ->
            normalGroups.firstOrNull { it.name.equals(meta.name.trim(), ignoreCase = true) }
        }
    }
    val defaultChoice = remember(pending.uri, suggested, matchedExistingGroup, normalGroups) {
        when {
            matchedExistingGroup != null -> ImportFolderChoice.ExistingGroup(matchedExistingGroup.id)
            suggested != null -> ImportFolderChoice.CreateSuggested(suggested)
            normalGroups.isNotEmpty() -> ImportFolderChoice.ExistingGroup(normalGroups.first().id)
            else -> ImportFolderChoice.ExistingGroup(CardGroupEntity.UNCATEGORIZED_ID)
        }
    }
    var selectedChoice by remember(pending.uri, defaultChoice) { mutableStateOf(defaultChoice) }
    var updateMatching by remember(pending.uri) { mutableStateOf(true) }
    val importOptions = remember(normalGroups) {
        listOf(CardGroupEntity.uncategorized()) + normalGroups
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.FolderCopy,
                contentDescription = null,
                tint = colors.accentContent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Importar carpeta \"${suggested?.name ?: "Compartida"}\"",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${payload.cards.size} tarjeta(s) incluidas",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Carpeta original preseleccionada. Si eliges otra carpeta, no se creará la original y todas las tarjetas pasarán a la carpeta seleccionada:",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                FolderPickerList(
                    suggested = suggested,
                    matchedExistingGroup = matchedExistingGroup,
                    importOptions = importOptions,
                    selectedChoice = selectedChoice,
                    suggestedSubtitle = "Se creará con su nombre, ícono y color",
                    onSelectChoice = { selectedChoice = it }
                )

                if (pending.matchingCardsCount > 0) {
                    Surface(
                        onClick = { updateMatching = !updateMatching },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.outlineGhost),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = updateMatching,
                                onCheckedChange = { updateMatching = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.accent,
                                    checkmarkColor = colors.onAccent,
                                    uncheckedColor = colors.textMuted
                                )
                            )
                            Text(
                                text = "Actualizar ${pending.matchingCardsCount} tarjeta(s) ya existente(s) por ID",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = colors.textMuted)
                }
                Button(
                    onClick = {
                        when (val choice = selectedChoice) {
                            is ImportFolderChoice.CreateSuggested -> onImport(updateMatching, null)
                            is ImportFolderChoice.ExistingGroup -> onImport(updateMatching, choice.groupId)
                        }
                    },
                    colors = CardeckColors.filledButtonColors(),
                    border = CardeckColors.filledButtonBorder(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Text(
                        text = if (selectedChoice is ImportFolderChoice.CreateSuggested) {
                            "Crear e importar"
                        } else {
                            "Importar"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    )
}

@Composable
private fun FolderPickerList(
    suggested: SharedGroupMeta?,
    matchedExistingGroup: CardGroupEntity?,
    importOptions: List<CardGroupEntity>,
    selectedChoice: ImportFolderChoice,
    suggestedSubtitle: String,
    onSelectChoice: (ImportFolderChoice) -> Unit
) {
    val colors = CardeckColors.current

    if (suggested != null && matchedExistingGroup == null) {
        val isSelected = selectedChoice is ImportFolderChoice.CreateSuggested
        val suggestedColor = GroupIconCatalog.parseColor(suggested.accentColorHex, colors.accent)
        Surface(
            onClick = { onSelectChoice(ImportFolderChoice.CreateSuggested(suggested)) },
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) colors.accentSoft else colors.surfaceElevated,
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.accentOutline else colors.outlineGhost
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(suggestedColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = GroupIconCatalog.iconFor(suggested.iconKey),
                        contentDescription = null,
                        tint = suggestedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Crear carpeta \"${suggested.name}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircleOutline,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = suggestedSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) colors.accentContent else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    importOptions.forEach { group ->
        val isSelected = (selectedChoice as? ImportFolderChoice.ExistingGroup)?.groupId == group.id
        val isSuggestedMatch = matchedExistingGroup?.id == group.id
        val groupAccent = GroupIconCatalog.parseColor(group.accentColorHex, colors.accent)
        Surface(
            onClick = { onSelectChoice(ImportFolderChoice.ExistingGroup(group.id)) },
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) colors.accentSoft else colors.surfaceElevated,
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.accentOutline else colors.outlineGhost
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = GroupIconCatalog.iconFor(group.iconKey),
                    contentDescription = null,
                    tint = if (group.isUncategorized) colors.textMuted else groupAccent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSuggestedMatch) {
                        Text(
                            text = "Carpeta sugerida",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentContent
                        )
                    }
                }
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) colors.accentContent else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DeckImportDialog(
    pending: PendingPackageImport.Collection,
    onImport: (updateExisting: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CardeckColors.current
    val payload = pending.payload

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.FolderCopy,
                contentDescription = null,
                tint = colors.accentContent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Importar tarjetero completo",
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
                    text = "Se importarán ${payload.cards.size} tarjeta(s) y ${payload.groups.size} carpeta(s) con su nombre, ícono y color originales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                if (payload.groups.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(payload.groups) { meta ->
                            val groupColor = GroupIconCatalog.parseColor(meta.accentColorHex, colors.accent)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, groupColor.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = GroupIconCatalog.iconFor(meta.iconKey),
                                        contentDescription = null,
                                        tint = groupColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = meta.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (pending.matchingCardsCount > 0) {
                    Text(
                        text = "${pending.matchingCardsCount} tarjeta(s) coinciden por ID con tarjetas que ya tienes.",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentContent,
                        fontWeight = FontWeight.Medium
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onImport(true) },
                            colors = CardeckColors.filledButtonColors(),
                            border = CardeckColors.filledButtonBorder(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                        ) {
                            Text(
                                text = "Actualizar (${pending.matchingCardsCount}) e importar nuevas",
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { onImport(false) },
                            colors = CardeckColors.tonalButtonColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                        ) {
                            Text("Importar todas como nuevas")
                        }
                    }
                } else {
                    Button(
                        onClick = { onImport(true) },
                        colors = CardeckColors.filledButtonColors(),
                        border = CardeckColors.filledButtonBorder(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                    ) {
                        Text("Importar tarjetero")
                    }
                }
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

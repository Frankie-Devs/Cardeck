// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.frankie.dev.cardeck.data.BusinessCardEntity
import com.frankie.dev.cardeck.data.CardGroupEntity
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCardDialog(
    card: BusinessCardEntity,
    groups: List<CardGroupEntity>,
    onReplaceFrontScan: () -> Unit,
    onReplaceFrontGallery: () -> Unit,
    onReplaceBackScan: () -> Unit,
    onReplaceBackGallery: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (BusinessCardEntity) -> Unit
) {
    val colors = CardeckColors.current

    // Keyed por card.id para que cambiar la imagen de Anverso/Reverso no borre lo que el usuario esté escribiendo
    var fullName by remember(card.id) { mutableStateOf(card.fullName) }
    var jobTitle by remember(card.id) { mutableStateOf(card.jobTitle) }
    var company by remember(card.id) { mutableStateOf(card.company) }
    var phonesText by remember(card.id) { mutableStateOf(card.phones.joinToString("\n")) }
    var bankAccountsText by remember(card.id) { mutableStateOf(card.bankAccounts.joinToString("\n")) }
    var interbankAccountsText by remember(card.id) { mutableStateOf(card.interbankAccounts.joinToString("\n")) }
    var emailsText by remember(card.id) { mutableStateOf(card.emails.joinToString("\n")) }
    var websitesText by remember(card.id) { mutableStateOf(card.websites.joinToString("\n")) }
    var socialsText by remember(card.id) { mutableStateOf(card.socials.joinToString("\n")) }
    var address by remember(card.id) { mutableStateOf(card.address) }
    var selectedGroupId by remember(card.id) { mutableLongStateOf(card.groupId) }
    var groupMenuExpanded by remember { mutableStateOf(false) }

    val selectedGroupName = groups.firstOrNull { it.id == selectedGroupId }?.name ?: "Grupo"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Text(
                text = "Editar tarjeta",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sección de imágenes (Anverso y Reverso) para reemplazar fotos en cualquier momento
                Text(
                    text = "Imágenes de la tarjeta",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditableCardImageSlot(
                        label = "Anverso",
                        imagePath = card.frontImagePath,
                        onScan = onReplaceFrontScan,
                        onGallery = onReplaceFrontGallery,
                        modifier = Modifier.weight(1f)
                    )
                    EditableCardImageSlot(
                        label = "Reverso",
                        imagePath = card.backImagePath,
                        onScan = onReplaceBackScan,
                        onGallery = onReplaceBackGallery,
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = groupMenuExpanded,
                    onExpandedChange = { groupMenuExpanded = !groupMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedGroupName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Grupo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupMenuExpanded) },
                        colors = CardeckColors.outlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = groupMenuExpanded,
                        onDismissRequest = { groupMenuExpanded = false }
                    ) {
                        groups.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.name) },
                                onClick = {
                                    selectedGroupId = group.id
                                    groupMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                val sentenceKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nombre completo") },
                    singleLine = true,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jobTitle,
                    onValueChange = { jobTitle = it },
                    label = { Text("Cargo") },
                    singleLine = true,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Empresa") },
                    singleLine = true,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phonesText,
                    onValueChange = { phonesText = it },
                    label = { Text("Teléfonos (uno por línea)") },
                    maxLines = 3,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankAccountsText,
                    onValueChange = { bankAccountsText = it },
                    label = { Text("Cuentas bancarias (una por línea)") },
                    maxLines = 3,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = interbankAccountsText,
                    onValueChange = { interbankAccountsText = it },
                    label = { Text("Cuentas interbancarias CCI (una por línea)") },
                    maxLines = 3,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emailsText,
                    onValueChange = { emailsText = it },
                    label = { Text("Correos (uno por línea)") },
                    maxLines = 3,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = websitesText,
                    onValueChange = { websitesText = it },
                    label = { Text("Sitios web (uno por línea)") },
                    maxLines = 2,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = socialsText,
                    onValueChange = { socialsText = it },
                    label = { Text("Redes sociales (una por línea)") },
                    maxLines = 2,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección") },
                    maxLines = 2,
                    shape = CardeckColors.inputShape,
                    keyboardOptions = sentenceKeyboard,
                    colors = CardeckColors.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        card.copy(
                            groupId = selectedGroupId,
                            fullName = fullName.trim(),
                            jobTitle = jobTitle.trim(),
                            company = company.trim(),
                            phonesJson = BusinessCardEntity.encodeStringList(phonesText.lines()),
                            bankAccountsJson = BusinessCardEntity.encodeStringList(bankAccountsText.lines()),
                            interbankAccountsJson = BusinessCardEntity.encodeStringList(interbankAccountsText.lines()),
                            emailsJson = BusinessCardEntity.encodeStringList(emailsText.lines()),
                            websitesJson = BusinessCardEntity.encodeStringList(websitesText.lines()),
                            socialsJson = BusinessCardEntity.encodeStringList(socialsText.lines()),
                            address = address.trim()
                        )
                    )
                },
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
}

@Composable
private fun EditableCardImageSlot(
    label: String,
    imagePath: String?,
    onScan: () -> Unit,
    onGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CardeckColors.current
    val hasImage = !imagePath.isNullOrBlank() && File(imagePath).exists()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(BUSINESS_CARD_ASPECT_RATIO)
                .clickable { onScan() },
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.outlineGhost)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (hasImage) {
                    AsyncImage(
                        model = File(imagePath!!),
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Sin imagen",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalButton(
                onClick = onScan,
                colors = CardeckColors.tonalButtonColors(),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = "Escanear $label",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Cámara", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                onClick = onGallery,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Galería $label",
                    tint = colors.accentContent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Galería", style = MaterialTheme.typography.labelSmall, color = colors.accentContent)
            }
        }
    }
}

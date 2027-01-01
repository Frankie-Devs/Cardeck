// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frankie.dev.cardeck.BuildConfig
import com.frankie.dev.cardeck.ui.model.AppThemeMode
import com.frankie.dev.cardeck.ui.model.AppearanceSettings
import com.frankie.dev.cardeck.ui.theme.AccentContrastUtils
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import com.frankie.dev.cardeck.ui.theme.DisplayCapabilitiesHelper
import com.frankie.dev.cardeck.update.AppUpdateStatus
import com.frankie.dev.cardeck.update.AppUpdateUiState

private val PresetAccentColors = listOf(
    Color(0xFF14B8A6) to "#14B8A6", // Teal
    Color(0xFF3B82F6) to "#3B82F6", // Azul eléctrico
    Color(0xFFEF4444) to "#EF4444", // Rojo coral
    Color(0xFF10B981) to "#10B981", // Esmeralda
    Color(0xFF8B5CF6) to "#8B5CF6", // Violeta
    Color(0xFFEC4899) to "#EC4899", // Rosa
    Color(0xFFF59E0B) to "#F59E0B"  // Ámbar
)

@Composable
fun SettingsScreen(
    appearance: AppearanceSettings,
    updateState: AppUpdateUiState,
    cardsCount: Int,
    groupsCount: Int,
    onBackClick: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPureBlackChange: (Boolean) -> Unit,
    onDynamicColorsChange: (Boolean) -> Unit,
    onAccentColorChange: (Color, String) -> Unit,
    onAdaptiveContrastChange: (Boolean) -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onImportCardClick: () -> Unit,
    onShareDeckClick: () -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onOpenUpdateModalClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CardeckColors.current
    val context = LocalContext.current
    val isOledSupported = remember(context) { DisplayCapabilitiesHelper.isOledDisplayLikely(context) }
    var showColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Barra superior
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Volver",
                    tint = colors.textPrimary
                )
            }
            Text(
                text = "Configuración",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        // 1. Vista previa en vivo (clon nfc-bridge-android)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("VISTA PREVIA EN VIVO")

            Surface(
                color = colors.surfaceCard,
                contentColor = colors.textPrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.outlineGhost),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Componentes de interfaz",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                        val effectiveHex = AccentContrastUtils.toHexRgb(colors.accent)
                        val hexDisplay = when {
                            appearance.dynamicColors -> "Material You"
                            appearance.adaptiveAccentContrast &&
                                AccentContrastUtils.colorsDiffer(colors.accent, appearance.accentColor) ->
                                "${appearance.accentHex} → $effectiveHex"
                            else -> appearance.accentHex
                        }
                        Text(
                            text = hexDisplay,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = colors.textMuted
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {},
                            shape = RoundedCornerShape(12.dp),
                            border = CardeckColors.filledButtonBorder(),
                            colors = CardeckColors.filledButtonColors()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Acción", fontSize = 13.sp)
                        }

                        Surface(
                            shape = RoundedCornerShape(9999.dp),
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accentOutline)
                        ) {
                            Text(
                                text = "Activo",
                                color = colors.accentContent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Switch(
                            checked = true,
                            onCheckedChange = {},
                            colors = CardeckColors.switchColors()
                        )
                    }
                }
            }
        }

        // 2. Tema de la aplicación
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("TEMA DE LA APLICACIÓN")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeModeTile(
                    icon = Icons.Rounded.BrightnessAuto,
                    label = "Sistema",
                    selected = appearance.themeMode == AppThemeMode.SYSTEM,
                    onClick = { onThemeModeChange(AppThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
                ThemeModeTile(
                    icon = Icons.Rounded.LightMode,
                    label = "Claro",
                    selected = appearance.themeMode == AppThemeMode.LIGHT,
                    onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )
                ThemeModeTile(
                    icon = Icons.Rounded.DarkMode,
                    label = "Oscuro",
                    selected = appearance.themeMode == AppThemeMode.DARK,
                    onClick = { onThemeModeChange(AppThemeMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
            }

            val isDarkActive = appearance.themeMode == AppThemeMode.DARK ||
                (appearance.themeMode == AppThemeMode.SYSTEM && isSystemInDarkTheme())
            AnimatedVisibility(
                visible = isDarkActive && isOledSupported,
                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Surface(
                    color = colors.surfaceCard,
                    contentColor = colors.textPrimary,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.outlineGhost),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsSwitchTile(
                        title = "Fondo negro puro (OLED)",
                        description = "Usa #000000 en el fondo principal para máximo ahorro de batería",
                        checked = appearance.pureBlackBackground,
                        onCheckedChange = onPureBlackChange
                    )
                }
            }
        }

        // 3. Color de acento y contraste adaptativo (clon nfc-bridge-android)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("COLOR DE ACENTO")

            Surface(
                color = colors.surfaceCard,
                contentColor = colors.textPrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.outlineGhost),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsSwitchTile(
                        title = "Colores dinámicos (Material You)",
                        description = "Adapta la paleta al fondo de pantalla en Android 12+",
                        checked = appearance.dynamicColors,
                        onCheckedChange = onDynamicColorsChange
                    )

                    AnimatedVisibility(
                        visible = !appearance.dynamicColors,
                        enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                    ) {
                        Column {
                            HorizontalDivider(color = colors.outlineGhost)

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Color preestablecido o selector manual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PresetAccentColors.take(4).forEach { (color, hex) ->
                                            AccentSwatchCircle(
                                                color = color,
                                                selected = appearance.accentHex.equals(hex, ignoreCase = true),
                                                onClick = { onAccentColorChange(color, hex) }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PresetAccentColors.drop(4).forEach { (color, hex) ->
                                            AccentSwatchCircle(
                                                color = color,
                                                selected = appearance.accentHex.equals(hex, ignoreCase = true),
                                                onClick = { onAccentColorChange(color, hex) }
                                            )
                                        }

                                        val isCustomSelected = PresetAccentColors.none { (_, hex) ->
                                            appearance.accentHex.equals(hex, ignoreCase = true)
                                        }
                                        val customColor = colors.accent
                                        val onCustomColor = AccentContrastUtils.pickContrastingOnColor(customColor)
                                        val customContrast = AccentContrastUtils.contrastRatio(customColor, colors.surfaceCard)
                                        val customBorder = when {
                                            isCustomSelected && customContrast < 1.8f -> colors.textPrimary
                                            isCustomSelected -> onCustomColor
                                            else -> colors.outlineGhost
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (isCustomSelected) customColor else colors.surfaceElevated)
                                                .border(
                                                    width = if (isCustomSelected) 2.5.dp else 1.dp,
                                                    color = customBorder,
                                                    shape = CircleShape
                                                )
                                                .clickable { showColorPicker = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Colorize,
                                                contentDescription = "Color personalizado",
                                                tint = if (isCustomSelected) onCustomColor else colors.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.outlineGhost)
                            SettingsSwitchTile(
                                title = "Contraste adaptativo WCAG",
                                description = "Ajusta automáticamente la luminosidad si el acento es poco legible sobre el tema activo",
                                checked = appearance.adaptiveAccentContrast,
                                onCheckedChange = onAdaptiveContrastChange
                            )
                        }
                    }
                }
            }
        }

        // 4. Respaldo y restauración (.zip con grupos, contactos y fotos)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("RESPALDO Y RESTAURACIÓN")

            Surface(
                color = colors.surfaceCard,
                contentColor = colors.textPrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.outlineGhost),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ActionSettingsRow(
                        icon = Icons.Rounded.Upload,
                        title = "Restaurar desde respaldo (.zip)",
                        description = "Importa grupos, contactos, fotos y configuración desde un respaldo previo",
                        onClick = onImportBackupClick
                    )
                    HorizontalDivider(color = colors.outlineGhost)
                    ActionSettingsRow(
                        icon = Icons.Rounded.Download,
                        title = "Crear archivo de respaldo (.zip)",
                        description = "Guarda $cardsCount tarjetas, $groupsCount grupos, fotos y toda tu configuración",
                        onClick = onExportBackupClick
                    )
                    HorizontalDivider(color = colors.outlineGhost)
                    ActionSettingsRow(
                        icon = Icons.Rounded.Share,
                        title = "Compartir tarjetero completo",
                        description = "Envía tus $cardsCount tarjetas y $groupsCount carpetas por QR cercano o archivo .cardeck",
                        onClick = onShareDeckClick
                    )
                    HorizontalDivider(color = colors.outlineGhost)
                    ActionSettingsRow(
                        icon = Icons.Rounded.FileOpen,
                        title = "Importar paquete (.cardeck)",
                        description = "Agrega una tarjeta, una carpeta o un tarjetero completo con imágenes y códigos QR",
                        onClick = onImportCardClick
                    )
                }
            }
        }

        // 5. Actualizaciones vía GitHub
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("ACTUALIZACIONES (GITHUB)")

            Surface(
                color = colors.surfaceCard,
                contentColor = colors.textPrimary,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (updateState.hasUpdateAvailable) colors.accentOutline else colors.outlineGhost
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    val status = updateState.status
                    val statusDescription = when (status) {
                        is AppUpdateStatus.Idle -> "Versión instalada: v${BuildConfig.BASE_VERSION_NAME}"
                        is AppUpdateStatus.Checking -> "Buscando nuevas versiones en GitHub..."
                        is AppUpdateStatus.UpToDate -> "Estás al día (v${status.checkedVersion})"
                        is AppUpdateStatus.UpdateAvailable -> "Nueva versión v${status.release.version} disponible"
                        is AppUpdateStatus.Downloading -> "Descargando v${status.release.version} (${(status.progress * 100).toInt()}%)..."
                        is AppUpdateStatus.ReadyToInstall -> "v${status.release.version} lista para instalar"
                        is AppUpdateStatus.NoReleasesYet -> "Aún no hay releases publicados en GitHub"
                        is AppUpdateStatus.Error -> "Error al comprobar: ${status.message}"
                    }

                    if (updateState.hasUpdateAvailable && updateState.availableRelease != null) {
                        ActionSettingsRow(
                            icon = Icons.Rounded.SystemUpdate,
                            title = "Actualizar a v${updateState.availableRelease!!.version}",
                            description = statusDescription,
                            onClick = onOpenUpdateModalClick
                        )
                        HorizontalDivider(color = colors.outlineGhost)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = status !is AppUpdateStatus.Checking && status !is AppUpdateStatus.Downloading) {
                                onCheckUpdatesClick()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            if (status is AppUpdateStatus.Checking) {
                                CircularProgressIndicator(
                                    color = colors.accentContent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.accentContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Buscar actualización",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = statusDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (updateState.hasUpdateAvailable) colors.accentContent else colors.textMuted,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // 6. Versión
        Text(
            text = "Cardeck v${BuildConfig.BASE_VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (showColorPicker) {
        CustomColorPickerSheet(
            initialColor = appearance.accentColor,
            recentColors = appearance.recentColors,
            onColorSelected = { color ->
                onAccentColorChange(color, AccentContrastUtils.toHexRgb(color))
            },
            onDismissRequest = { showColorPicker = false }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = CardeckColors.current.accentContent,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun ThemeModeTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CardeckColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (selected) colors.accentSoft else colors.surfaceCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (selected) colors.accentOutline else colors.outlineGhost
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 15.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accentContent else colors.textMuted,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.textPrimary else colors.textMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun AccentSwatchCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = CardeckColors.current
    val swatchOnColor = AccentContrastUtils.pickContrastingOnColor(color)
    val swatchContrast = AccentContrastUtils.contrastRatio(color, colors.surfaceCard)
    val unselectedBorder = if (swatchContrast < 1.8f) {
        colors.textMuted.copy(alpha = 0.55f)
    } else {
        colors.outlineGhost.copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) {
                    if (swatchContrast < 1.8f) colors.textPrimary else swatchOnColor
                } else {
                    unselectedBorder
                },
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = swatchOnColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchTile(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = CardeckColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                lineHeight = 16.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CardeckColors.switchColors()
        )
    }
}

@Composable
private fun ActionSettingsRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = CardeckColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentContent,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                lineHeight = 16.sp
            )
        }
    }
}

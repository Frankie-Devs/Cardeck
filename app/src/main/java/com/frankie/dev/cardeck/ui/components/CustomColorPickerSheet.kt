// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frankie.dev.cardeck.ui.theme.AccentContrastUtils
import com.frankie.dev.cardeck.ui.theme.CardeckColors

private val DefaultRecentPresets = listOf(
    Color(0xFF14B8A6),
    Color(0xFF3B82F6),
    Color(0xFF10B981),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899)
)

/**
 * Selector de color personalizado 2D (Saturación/Brillo + Tono Arcoíris + HEX/RGB +
 * evaluación de contraste WCAG 2.1 con botón "Corregir"), clonado de nfc-bridge-android.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColorPickerSheet(
    initialColor: Color,
    recentColors: List<String>,
    onColorSelected: (Color) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current
    val colors = CardeckColors.current

    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColor.toArgb(), hsv)
        hsv
    }

    var hue by remember(initialColor) {
        mutableFloatStateOf(if (initialHsv[0] == 0f && initialHsv[1] == 0f) 173f else initialHsv[0])
    }
    var saturation by remember(initialColor) { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember(initialColor) { mutableFloatStateOf(initialHsv[2].coerceIn(0f, 1f)) }

    val currentColor = remember(hue, saturation, value) { Color.hsv(hue, saturation, value) }
    val hexString = AccentContrastUtils.toHexRgb(currentColor)
    val argb = currentColor.toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF

    val surfaceColor = colors.surfaceCard
    val isDarkSurface = colors.isDarkTheme
    val surfaceContrast = AccentContrastUtils.contrastRatio(currentColor, surfaceColor)
    val goodContrast = surfaceContrast >= 2.2f
    val onCurrentColor = AccentContrastUtils.pickContrastingOnColor(currentColor)

    var satValBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var hueSliderSize by remember { mutableStateOf(IntSize.Zero) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Color personalizado",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                )
                Text(
                    text = "Restablecer",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentContent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            hue = 173f
                            saturation = 0.89f
                            value = 0.72f
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            // Caja 2D de Saturación y Brillo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .onSizeChanged { satValBoxSize = it }
                    .background(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val w = satValBoxSize.width.toFloat()
                            val h = satValBoxSize.height.toFloat()
                            if (w > 0f && h > 0f) {
                                saturation = (offset.x / w).coerceIn(0f, 1f)
                                value = (1f - (offset.y / h)).coerceIn(0f, 1f)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val w = satValBoxSize.width.toFloat()
                            val h = satValBoxSize.height.toFloat()
                            if (w > 0f && h > 0f) {
                                saturation = (change.position.x / w).coerceIn(0f, 1f)
                                value = (1f - (change.position.y / h)).coerceIn(0f, 1f)
                            }
                        }
                    }
            ) {
                if (satValBoxSize.width > 0 && satValBoxSize.height > 0) {
                    val thumbRadiusPx = with(density) { 12.dp.toPx() }
                    val maxXPx = (satValBoxSize.width - 2 * thumbRadiusPx).coerceAtLeast(0f)
                    val maxYPx = (satValBoxSize.height - 2 * thumbRadiusPx).coerceAtLeast(0f)
                    val offsetX = ((saturation * satValBoxSize.width) - thumbRadiusPx).coerceIn(0f, maxXPx)
                    val offsetY = (((1f - value) * satValBoxSize.height) - thumbRadiusPx).coerceIn(0f, maxYPx)

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
                            .size(24.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, Color.White, CircleShape)
                            .background(currentColor)
                    )
                }
            }

            // Slider arcoíris de tono (Hue)
            val rainbowColors = remember {
                listOf(
                    Color.Red,
                    Color(0xFFFF7F00),
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color(0xFF8B00FF),
                    Color.Magenta,
                    Color.Red
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(9999.dp))
                    .onSizeChanged { hueSliderSize = it }
                    .background(Brush.horizontalGradient(rainbowColors))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val w = hueSliderSize.width.toFloat()
                            if (w > 0f) hue = (offset.x / w * 360f).coerceIn(0f, 360f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val w = hueSliderSize.width.toFloat()
                            if (w > 0f) hue = (change.position.x / w * 360f).coerceIn(0f, 360f)
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                if (hueSliderSize.width > 0) {
                    val thumbRadiusPx = with(density) { 11.dp.toPx() }
                    val maxXPx = (hueSliderSize.width - 2 * thumbRadiusPx).coerceAtLeast(0f)
                    val offsetX = ((hue / 360f * hueSliderSize.width) - thumbRadiusPx).coerceIn(0f, maxXPx)

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(offsetX.toInt(), 0) }
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                            .background(Color.hsv(hue, 1f, 1f))
                    )
                }
            }

            // Muestra, HEX y RGB
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sampleLowContrast = AccentContrastUtils.isLowSurfaceContrast(currentColor, surfaceColor)
                val sampleOutline = AccentContrastUtils.resolveAccentOutline(currentColor, isDarkSurface, surfaceColor)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "Muestra", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(currentColor)
                            .border(
                                width = 1.2.dp,
                                color = if (sampleLowContrast) sampleOutline else colors.outlineGhost,
                                shape = RoundedCornerShape(8.dp)
                            )
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "HEX", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.outlineGhost, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = hexString,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "RGB", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.outlineGhost, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "$r , $g , $b",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Vista previa + diagnóstico WCAG de contraste
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceElevated.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val sampleLowContrast = AccentContrastUtils.isLowSurfaceContrast(currentColor, surfaceColor)
                    val sampleOutline = AccentContrastUtils.resolveAccentOutline(currentColor, isDarkSurface, surfaceColor)
                    val sampleContent = AccentContrastUtils.resolveReadableAccentContent(currentColor, isDarkSurface, surfaceColor)
                    val sampleSoftBg = (if (sampleLowContrast) sampleOutline else currentColor)
                        .copy(alpha = if (isDarkSurface) 0.20f else 0.14f)

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(currentColor)
                            .then(
                                if (sampleLowContrast) Modifier.border(1.dp, sampleOutline, RoundedCornerShape(6.dp))
                                else Modifier
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Botón", color = onCurrentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Switch(
                        checked = true,
                        onCheckedChange = {},
                        modifier = Modifier.size(width = 38.dp, height = 24.dp),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = onCurrentColor,
                            checkedTrackColor = currentColor,
                            checkedBorderColor = if (sampleLowContrast) sampleOutline else Color.Transparent
                        )
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9999.dp))
                            .background(sampleSoftBg)
                            .border(1.dp, sampleOutline, RoundedCornerShape(9999.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Style,
                            contentDescription = null,
                            tint = sampleContent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (goodContrast) colors.ledGreen else colors.amberPause)
                    )
                    Text(
                        text = if (goodContrast) "Buen contraste" else "Bajo contraste",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (goodContrast) colors.ledGreen else colors.amberPause,
                        fontSize = 11.5.sp
                    )
                    if (!goodContrast) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(colors.amberPauseSoft)
                                .border(1.dp, colors.amberPause.copy(alpha = 0.55f), RoundedCornerShape(9999.dp))
                                .clickable {
                                    val fixed = AccentContrastUtils.resolveAccessibleAccent(
                                        rawAccent = currentColor,
                                        darkTheme = isDarkSurface,
                                        surfaceColor = surfaceColor,
                                        minContrast = 100f,
                                        targetContrast = 4.2f
                                    )
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(fixed.toArgb(), hsv)
                                    hue = if (hsv[1] <= 0.001f) hue else hsv[0]
                                    saturation = hsv[1]
                                    value = hsv[2]
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Corregir",
                                color = colors.amberPause,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Recientes
            val displayedRecents = remember(recentColors) {
                if (recentColors.isNotEmpty()) {
                    recentColors.mapNotNull { hex ->
                        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
                    }
                } else {
                    DefaultRecentPresets
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Recientes", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    displayedRecents.forEach { preset ->
                        val isPresetSelected = currentColor.toArgb() == preset.toArgb()
                        val presetLowContrast = AccentContrastUtils.contrastRatio(preset, surfaceColor) < 1.8f
                        val recentBorderColor = when {
                            isPresetSelected -> colors.textPrimary
                            presetLowContrast -> colors.textMuted.copy(alpha = 0.65f)
                            else -> colors.outlineGhost
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(preset)
                                .border(
                                    width = if (isPresetSelected) 2.2.dp else 1.2.dp,
                                    color = recentBorderColor,
                                    shape = CircleShape
                                )
                                .clickable {
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(preset.toArgb(), hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    value = hsv[2]
                                }
                        )
                    }
                }
            }

            // Botones Cancelar / Aplicar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.textPrimary
                    )
                ) {
                    Text(text = "Cancelar", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                }

                Button(
                    onClick = {
                        onColorSelected(currentColor)
                        onDismissRequest()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = CardeckColors.filledButtonBorder(),
                    colors = CardeckColors.filledButtonColors()
                ) {
                    Text(text = "Aplicar", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}

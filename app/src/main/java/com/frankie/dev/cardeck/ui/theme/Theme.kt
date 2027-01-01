// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.frankie.dev.cardeck.ui.model.AppThemeMode
import com.frankie.dev.cardeck.ui.model.AppearanceSettings

// Superficies Oscuras base
private val CanvasDark = Color(0xFF121212)
private val SurfaceCardDark = Color(0xFF1E1E1E)
private val SurfaceElevatedDark = Color(0xFF262626)
private val OutlineGhostDark = Color(0xFF313030)
private val OutlineVariantDark = Color(0xFF474646)
private val TextPrimaryDark = Color(0xFFF3F0EF)
private val TextMutedDark = Color(0xFFADABAA)

// Superficies Claras base
private val CanvasLight = Color(0xFFF8F9FA)
private val SurfaceCardLight = Color(0xFFFFFFFF)
private val SurfaceElevatedLight = Color(0xFFECEEF2)
private val OutlineGhostLight = Color(0xFFD8DCE3)
private val OutlineVariantLight = Color(0xFFC5CAD4)
private val TextPrimaryLight = Color(0xFF121316)
private val TextMutedLight = Color(0xFF5C606B)

private val DefaultTeal = Color(0xFF14B8A6)
private val StatusGreen = Color(0xFF22C55E)
private val StatusAmber = Color(0xFFF59E0B)
private val StatusAmberLight = Color(0xFFD97706)
private val StatusAmberSoft = Color(0xFF2A1F0A)
private val StatusAmberSoftLight = Color(0xFFFEF3C7)
private val StatusRed = Color(0xFFEF4444)
private val StatusRedLight = Color(0xFFDC2626)

@Immutable
data class CardeckCustomColors(
    val canvas: Color = CanvasDark,
    val surfaceCard: Color = SurfaceCardDark,
    val surfaceElevated: Color = SurfaceElevatedDark,
    val outlineGhost: Color = OutlineGhostDark,
    val textPrimary: Color = TextPrimaryDark,
    val textMuted: Color = TextMutedDark,
    val accent: Color = DefaultTeal,
    val onAccent: Color = Color(0xFF042F2E),
    val accentSoft: Color = Color(0x3814B8A6),
    val accentContent: Color = DefaultTeal,
    val accentOutline: Color = DefaultTeal,
    val hasLowSurfaceContrast: Boolean = false,
    val isDarkTheme: Boolean = true,
    val isDynamic: Boolean = false,
    val ledGreen: Color = StatusGreen,
    val amberPause: Color = StatusAmber,
    val amberPauseSoft: Color = StatusAmberSoft,
    val redError: Color = StatusRed
)

val LocalCardeckColors = staticCompositionLocalOf { CardeckCustomColors() }

@Composable
fun CardeckTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (appearance.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val isOledSupported = remember(context) { DisplayCapabilitiesHelper.isOledDisplayLikely(context) }
    val effectivePureBlack = appearance.pureBlackBackground && isOledSupported
    val isDynamicAvailable = appearance.dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicScheme = if (isDynamicAvailable) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val contrastReferenceSurface = when {
        darkTheme && effectivePureBlack -> Color(0xFF0E0E0E)
        darkTheme -> SurfaceCardDark
        else -> SurfaceCardLight
    }

    val (activeAccent, activeOnAccent) = if (dynamicScheme != null) {
        dynamicScheme.primary to dynamicScheme.onPrimary
    } else {
        val rawAccent = appearance.accentColor
        val effectiveAccent = if (appearance.adaptiveAccentContrast) {
            AccentContrastUtils.resolveAccessibleAccent(
                rawAccent = rawAccent,
                darkTheme = darkTheme,
                surfaceColor = contrastReferenceSurface
            )
        } else {
            rawAccent
        }
        val onAccent = AccentContrastUtils.pickContrastingOnColor(effectiveAccent)
        effectiveAccent to onAccent
    }

    val activeAccentContent = AccentContrastUtils.resolveReadableAccentContent(
        accent = activeAccent,
        darkTheme = darkTheme,
        surfaceColor = contrastReferenceSurface
    )
    val activeAccentOutline = AccentContrastUtils.resolveAccentOutline(
        accent = activeAccent,
        darkTheme = darkTheme,
        surfaceColor = contrastReferenceSurface
    )
    val lowSurfaceContrast = AccentContrastUtils.isLowSurfaceContrast(
        accent = activeAccent,
        surfaceColor = contrastReferenceSurface
    )
    val softTintBase = if (lowSurfaceContrast) activeAccentOutline else activeAccent
    val activeAccentSoft = if (darkTheme) {
        lerp(
            if (effectivePureBlack) Color(0xFF141414) else SurfaceElevatedDark,
            softTintBase,
            0.26f
        )
    } else {
        lerp(Color.White, softTintBase, 0.16f)
    }

    // Superficies teñidas suavemente con el acento activo para armonizar tarjetas, paneles e inputs
    val customColors = when {
        dynamicScheme != null -> {
            if (darkTheme) {
                val dynCanvas = if (effectivePureBlack) Color.Black else dynamicScheme.background
                val dynCard = if (effectivePureBlack) {
                    lerp(Color(0xFF0C0C0E), activeAccent, 0.04f)
                } else {
                    dynamicScheme.surfaceContainer
                }
                val dynElevated = if (effectivePureBlack) {
                    lerp(Color(0xFF151518), activeAccent, 0.08f)
                } else {
                    dynamicScheme.surfaceContainerHigh
                }
                CardeckCustomColors(
                    canvas = dynCanvas,
                    surfaceCard = dynCard,
                    surfaceElevated = dynElevated,
                    outlineGhost = dynamicScheme.outlineVariant,
                    textPrimary = dynamicScheme.onBackground,
                    textMuted = dynamicScheme.onSurfaceVariant,
                    accent = activeAccent,
                    onAccent = activeOnAccent,
                    accentSoft = activeAccentSoft,
                    accentContent = activeAccentContent,
                    accentOutline = activeAccentOutline,
                    hasLowSurfaceContrast = lowSurfaceContrast,
                    isDarkTheme = true,
                    isDynamic = true,
                    amberPause = StatusAmber,
                    amberPauseSoft = StatusAmberSoft,
                    redError = StatusRed
                )
            } else {
                CardeckCustomColors(
                    canvas = dynamicScheme.background,
                    surfaceCard = dynamicScheme.surfaceContainerLow,
                    surfaceElevated = dynamicScheme.surfaceContainerHigh,
                    outlineGhost = dynamicScheme.outlineVariant,
                    textPrimary = dynamicScheme.onBackground,
                    textMuted = dynamicScheme.onSurfaceVariant,
                    accent = activeAccent,
                    onAccent = activeOnAccent,
                    accentSoft = activeAccentSoft,
                    accentContent = activeAccentContent,
                    accentOutline = activeAccentOutline,
                    hasLowSurfaceContrast = lowSurfaceContrast,
                    isDarkTheme = false,
                    isDynamic = true,
                    amberPause = StatusAmberLight,
                    amberPauseSoft = StatusAmberSoftLight,
                    redError = StatusRedLight
                )
            }
        }
        darkTheme -> {
            val tintedCanvas = if (effectivePureBlack) {
                Color.Black
            } else {
                lerp(CanvasDark, softTintBase, 0.03f)
            }
            val tintedCard = if (effectivePureBlack) {
                lerp(Color(0xFF0E0E10), softTintBase, 0.05f)
            } else {
                lerp(SurfaceCardDark, softTintBase, 0.07f)
            }
            val tintedElevated = if (effectivePureBlack) {
                lerp(Color(0xFF17171A), softTintBase, 0.09f)
            } else {
                lerp(SurfaceElevatedDark, softTintBase, 0.12f)
            }
            val tintedOutline = lerp(OutlineGhostDark, softTintBase, 0.16f)

            CardeckCustomColors(
                canvas = tintedCanvas,
                surfaceCard = tintedCard,
                surfaceElevated = tintedElevated,
                outlineGhost = tintedOutline,
                textPrimary = TextPrimaryDark,
                textMuted = TextMutedDark,
                accent = activeAccent,
                onAccent = activeOnAccent,
                accentSoft = activeAccentSoft,
                accentContent = activeAccentContent,
                accentOutline = activeAccentOutline,
                hasLowSurfaceContrast = lowSurfaceContrast,
                isDarkTheme = true,
                isDynamic = false,
                amberPause = StatusAmber,
                amberPauseSoft = StatusAmberSoft,
                redError = StatusRed
            )
        }
        else -> {
            val tintedCanvas = lerp(CanvasLight, softTintBase, 0.025f)
            val tintedCard = lerp(SurfaceCardLight, softTintBase, 0.035f)
            val tintedElevated = lerp(SurfaceElevatedLight, softTintBase, 0.085f)
            val tintedOutline = lerp(OutlineGhostLight, softTintBase, 0.16f)

            CardeckCustomColors(
                canvas = tintedCanvas,
                surfaceCard = tintedCard,
                surfaceElevated = tintedElevated,
                outlineGhost = tintedOutline,
                textPrimary = TextPrimaryLight,
                textMuted = TextMutedLight,
                accent = activeAccent,
                onAccent = activeOnAccent,
                accentSoft = activeAccentSoft,
                accentContent = activeAccentContent,
                accentOutline = activeAccentOutline,
                hasLowSurfaceContrast = lowSurfaceContrast,
                isDarkTheme = false,
                isDynamic = false,
                amberPause = StatusAmberLight,
                amberPauseSoft = StatusAmberSoftLight,
                redError = StatusRedLight
            )
        }
    }

    val colorScheme = when {
        dynamicScheme != null -> {
            if (darkTheme && effectivePureBlack) {
                dynamicScheme.copy(
                    background = Color.Black,
                    surface = customColors.surfaceCard,
                    surfaceContainer = customColors.surfaceCard,
                    surfaceContainerLow = Color(0xFF090909),
                    surfaceContainerHigh = customColors.surfaceElevated,
                    secondaryContainer = customColors.accentSoft,
                    onSecondaryContainer = customColors.accentContent
                )
            } else {
                dynamicScheme.copy(
                    secondaryContainer = customColors.accentSoft,
                    onSecondaryContainer = customColors.accentContent
                )
            }
        }
        darkTheme -> darkColorScheme(
            primary = activeAccent,
            onPrimary = activeOnAccent,
            primaryContainer = customColors.accentSoft,
            onPrimaryContainer = customColors.accentContent,
            secondary = activeAccentContent,
            onSecondary = activeOnAccent,
            secondaryContainer = customColors.accentSoft,
            onSecondaryContainer = customColors.accentContent,
            tertiary = activeAccentContent,
            onTertiary = activeOnAccent,
            tertiaryContainer = customColors.accentSoft,
            onTertiaryContainer = customColors.accentContent,
            background = customColors.canvas,
            onBackground = customColors.textPrimary,
            surface = customColors.surfaceCard,
            onSurface = customColors.textPrimary,
            surfaceVariant = customColors.surfaceElevated,
            onSurfaceVariant = customColors.textMuted,
            surfaceTint = activeAccent,
            surfaceContainerLowest = customColors.canvas,
            surfaceContainerLow = customColors.surfaceCard,
            surfaceContainer = customColors.surfaceCard,
            surfaceContainerHigh = customColors.surfaceElevated,
            surfaceContainerHighest = lerp(Color(0xFF303030), softTintBase, 0.14f),
            outline = customColors.outlineGhost,
            outlineVariant = lerp(OutlineVariantDark, softTintBase, 0.14f),
            error = StatusRed,
            onError = Color.Black
        )
        else -> lightColorScheme(
            primary = activeAccent,
            onPrimary = activeOnAccent,
            primaryContainer = customColors.accentSoft,
            onPrimaryContainer = customColors.accentContent,
            secondary = activeAccentContent,
            onSecondary = activeOnAccent,
            secondaryContainer = customColors.accentSoft,
            onSecondaryContainer = customColors.accentContent,
            tertiary = activeAccentContent,
            onTertiary = activeOnAccent,
            tertiaryContainer = customColors.accentSoft,
            onTertiaryContainer = customColors.accentContent,
            background = customColors.canvas,
            onBackground = customColors.textPrimary,
            surface = customColors.surfaceCard,
            onSurface = customColors.textPrimary,
            surfaceVariant = customColors.surfaceElevated,
            onSurfaceVariant = customColors.textMuted,
            surfaceTint = activeAccent,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = customColors.canvas,
            surfaceContainer = customColors.surfaceCard,
            surfaceContainerHigh = customColors.surfaceElevated,
            surfaceContainerHighest = lerp(Color(0xFFE0E4EC), softTintBase, 0.12f),
            outline = customColors.outlineGhost,
            outlineVariant = lerp(OutlineVariantLight, softTintBase, 0.14f),
            error = StatusRedLight,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findComponentActivity() ?: return@SideEffect
            val transparent = android.graphics.Color.TRANSPARENT
            val legacyDarkScrim = android.graphics.Color.argb(0x80, 0x1B, 0x1B, 0x1B)
            activity.enableEdgeToEdge(
                statusBarStyle = if (darkTheme) {
                    SystemBarStyle.dark(transparent)
                } else {
                    SystemBarStyle.light(transparent, legacyDarkScrim)
                },
                navigationBarStyle = if (darkTheme) {
                    SystemBarStyle.dark(transparent)
                } else {
                    SystemBarStyle.light(transparent, legacyDarkScrim)
                }
            )
            val window = activity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalCardeckColors provides customColors,
        LocalContentColor provides customColors.textPrimary
    ) {
        MaterialTheme(colorScheme = colorScheme) {
            CompositionLocalProvider(
                LocalContentColor provides customColors.textPrimary,
                content = content
            )
        }
    }
}

object CardeckColors {
    val current: CardeckCustomColors
        @Composable
        get() = LocalCardeckColors.current

    val inputShape: RoundedCornerShape = RoundedCornerShape(14.dp)

    @Composable
    fun filledButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = current.accent,
        contentColor = current.onAccent,
        disabledContainerColor = current.surfaceElevated,
        disabledContentColor = current.textMuted.copy(alpha = 0.55f)
    )

    @Composable
    fun tonalButtonColors(): ButtonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = current.accentSoft,
        contentColor = current.accentContent,
        disabledContainerColor = current.surfaceElevated,
        disabledContentColor = current.textMuted.copy(alpha = 0.55f)
    )

    @Composable
    fun tonalIconButtonColors(): IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = current.accentSoft,
        contentColor = current.accentContent,
        disabledContainerColor = current.surfaceElevated,
        disabledContentColor = current.textMuted.copy(alpha = 0.55f)
    )

    @Composable
    fun filledButtonBorder(): BorderStroke? =
        if (current.hasLowSurfaceContrast) BorderStroke(1.dp, current.accentOutline) else null

    @Composable
    fun switchColors(): SwitchColors {
        val isLight = !current.isDarkTheme
        return if (current.isDynamic) {
            SwitchDefaults.colors()
        } else {
            SwitchDefaults.colors(
                checkedThumbColor = current.onAccent,
                checkedTrackColor = current.accent,
                checkedBorderColor = if (current.hasLowSurfaceContrast) current.accentOutline else Color.Transparent,
                uncheckedThumbColor = if (isLight) Color(0xFF747775) else Color(0xFFC4C7C5),
                uncheckedTrackColor = if (isLight) Color(0xFFE1E3DE) else Color(0xFF353535),
                uncheckedBorderColor = if (isLight) Color(0xFF747775) else Color(0xFF8E918F)
            )
        }
    }

    @Composable
    fun outlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedTextColor = current.textPrimary,
        unfocusedTextColor = current.textPrimary,
        focusedBorderColor = current.accentContent,
        unfocusedBorderColor = current.outlineGhost,
        focusedLabelColor = current.accentContent,
        unfocusedLabelColor = current.textMuted,
        focusedPlaceholderColor = current.textMuted,
        unfocusedPlaceholderColor = current.textMuted,
        cursorColor = current.accentContent
    )
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

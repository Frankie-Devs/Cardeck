// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.model

import android.content.Context
import androidx.compose.ui.graphics.Color

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppearanceSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val pureBlackBackground: Boolean = false,
    val dynamicColors: Boolean = false,
    val accentHex: String = "#14B8A6",
    val adaptiveAccentContrast: Boolean = true,
    val recentColors: List<String> = emptyList()
) {
    val accentColor: Color
        get() = runCatching { Color(android.graphics.Color.parseColor(accentHex)) }
            .getOrDefault(Color(0xFF14B8A6))
}

class AppearancePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("cardeck_appearance_prefs", Context.MODE_PRIVATE)

    fun load(): AppearanceSettings {
        val modeName = prefs.getString("theme_mode", AppThemeMode.DARK.name) ?: AppThemeMode.DARK.name
        val mode = runCatching { AppThemeMode.valueOf(modeName) }.getOrDefault(AppThemeMode.DARK)
        val recentsRaw = prefs.getString("recent_colors", "") ?: ""
        val recents = recentsRaw.split(",").map { it.trim() }.filter { it.startsWith("#") && it.length == 7 }
        return AppearanceSettings(
            themeMode = mode,
            pureBlackBackground = prefs.getBoolean("pure_black_bg", false),
            dynamicColors = prefs.getBoolean("dynamic_colors", false),
            accentHex = prefs.getString("accent_hex", "#14B8A6") ?: "#14B8A6",
            adaptiveAccentContrast = prefs.getBoolean("adaptive_contrast", true),
            recentColors = recents
        )
    }

    fun save(settings: AppearanceSettings) {
        prefs.edit()
            .putString("theme_mode", settings.themeMode.name)
            .putBoolean("pure_black_bg", settings.pureBlackBackground)
            .putBoolean("dynamic_colors", settings.dynamicColors)
            .putString("accent_hex", settings.accentHex)
            .putBoolean("adaptive_contrast", settings.adaptiveAccentContrast)
            .putString("recent_colors", settings.recentColors.take(5).joinToString(","))
            .apply()
    }
}

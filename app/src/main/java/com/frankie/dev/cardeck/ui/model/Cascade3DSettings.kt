// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.model

import android.content.Context

enum class CardViewMode {
    CASCADE,
    VERTICAL_CAROUSEL,
    CAROUSEL
}

/**
 * Parámetros ajustables de la vista y perspectiva 3D de las tarjetas.
 */
data class Cascade3DSettings(
    val viewMode: CardViewMode = CardViewMode.CASCADE,
    val baseTiltDeg: Float = 6f,        // Inclinación 3D base (0°..24°)
    val depthTiltStepDeg: Float = 3.5f, // Inclinación adicional por cada tarjeta hacia atrás (0°..8°)
    val cardSpacingDp: Float = 58f,     // Separación visible entre tarjetas (34dp..92dp)
    val depthScaleStep: Float = 0.03f,  // Reducción de escala por profundidad (0.00..0.06)
    val cameraDistance: Float = 14f     // Distancia de cámara 3D (menor = perspectiva más pronunciada, 6..24)
) {
    companion object {
        val PRESET_FLAT = Cascade3DSettings(
            baseTiltDeg = 0f,
            depthTiltStepDeg = 0f,
            cardSpacingDp = 56f,
            depthScaleStep = 0.015f,
            cameraDistance = 22f
        )

        val PRESET_SOFT_3D = Cascade3DSettings(
            baseTiltDeg = 6f,
            depthTiltStepDeg = 3.5f,
            cardSpacingDp = 58f,
            depthScaleStep = 0.03f,
            cameraDistance = 14f
        )

        val PRESET_DEEP_3D = Cascade3DSettings(
            baseTiltDeg = 14f,
            depthTiltStepDeg = 5.0f,
            cardSpacingDp = 66f,
            depthScaleStep = 0.045f,
            cameraDistance = 10f
        )

        val PRESET_DRAMATIC_3D = Cascade3DSettings(
            baseTiltDeg = 20f,
            depthTiltStepDeg = 6.5f,
            cardSpacingDp = 74f,
            depthScaleStep = 0.055f,
            cameraDistance = 7.5f
        )
    }
}

class Cascade3DPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("cardeck_3d_prefs", Context.MODE_PRIVATE)

    fun load(): Cascade3DSettings {
        val modeName = prefs.getString("view_mode", CardViewMode.CASCADE.name) ?: CardViewMode.CASCADE.name
        val viewMode = runCatching { CardViewMode.valueOf(modeName) }.getOrDefault(CardViewMode.CASCADE)
        return Cascade3DSettings(
            viewMode = viewMode,
            baseTiltDeg = prefs.getFloat("base_tilt", 6f),
            depthTiltStepDeg = prefs.getFloat("depth_tilt_step", 3.5f),
            cardSpacingDp = prefs.getFloat("card_spacing_dp", 58f),
            depthScaleStep = prefs.getFloat("depth_scale_step", 0.03f),
            cameraDistance = prefs.getFloat("camera_distance", 14f)
        )
    }

    fun save(settings: Cascade3DSettings) {
        prefs.edit()
            .putString("view_mode", settings.viewMode.name)
            .putFloat("base_tilt", settings.baseTiltDeg)
            .putFloat("depth_tilt_step", settings.depthTiltStepDeg)
            .putFloat("card_spacing_dp", settings.cardSpacingDp)
            .putFloat("depth_scale_step", settings.depthScaleStep)
            .putFloat("camera_distance", settings.cameraDistance)
            .apply()
    }
}

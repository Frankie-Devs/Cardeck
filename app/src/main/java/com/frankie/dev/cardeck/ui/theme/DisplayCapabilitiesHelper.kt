// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.theme

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display

/**
 * Estima si la pantalla principal del dispositivo es un panel OLED/AMOLED.
 * Android no expone una API oficial directa del tipo de panel físico, por lo que
 * se evalúa la combinación de capacidades HDR reales (HDR10/HDR10+/Dolby Vision/HLG)
 * y gama de color amplia (Wide Color Gamut) reportadas por el Display.
 */
object DisplayCapabilitiesHelper {

    fun isOledDisplayLikely(context: Context): Boolean {
        return runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                ?: return false
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY) ?: return false
            val hasWideColor = display.isWideColorGamut
            val hdrTypes = display.hdrCapabilities?.supportedHdrTypes ?: IntArray(0)
            val hasHdr = display.isHdr && hdrTypes.isNotEmpty()
            hasHdr && hasWideColor
        }.getOrDefault(false)
    }
}

// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.transfer

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class NearbyRadioStatus(
    val bluetoothOff: Boolean,
    val wifiOff: Boolean,
    val locationOff: Boolean
) {
    val hasBlockingIssue: Boolean
        get() = bluetoothOff || locationOff
}

/**
 * Comprueba permisos por versión de Android y estado de radios (Bluetooth / Wi-Fi / Ubicación)
 * sin activar hardware a ciegas ni lanzar SecurityException.
 */
object NearbyPermissionsHelper {

    fun requiredPermissions(): List<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.NEARBY_WIFI_DEVICES
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> listOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            else -> listOf(
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    fun missingPermissions(context: Context): List<String> {
        return requiredPermissions().filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }
    }

    fun checkRadioStatus(context: Context): NearbyRadioStatus {
        val bluetoothOff = runCatching {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = manager?.adapter
            adapter != null && !adapter.isEnabled
        }.getOrDefault(false)

        val wifiOff = runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wifi != null && !wifi.isWifiEnabled
        }.getOrDefault(false)

        // En Android 12 o inferior, Google Nearby necesita los servicios de ubicación activos para descubrir por BLE
        val locationOff = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                if (lm == null) {
                    false
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    !lm.isLocationEnabled
                } else {
                    @Suppress("DEPRECATION")
                    !lm.isProviderEnabled(LocationManager.GPS_PROVIDER) &&
                        !lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                }
            }.getOrDefault(false)
        } else {
            false
        }

        return NearbyRadioStatus(
            bluetoothOff = bluetoothOff,
            wifiOff = wifiOff,
            locationOff = locationOff
        )
    }

    fun buildEnableBluetoothIntent(): Intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)

    fun buildWifiSettingsIntent(): Intent = Intent(Settings.ACTION_WIFI_SETTINGS)

    fun buildLocationSettingsIntent(): Intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
}

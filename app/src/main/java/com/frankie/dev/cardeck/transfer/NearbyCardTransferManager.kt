// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.transfer

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Transporte P2P sin internet basado en Google Nearby Connections (BLE para descubrimiento +
 * Wi-Fi Direct / P2P para transferir el archivo .cardeck con fotos y QRs).
 */
class NearbyCardTransferManager(
    private val context: Context
) : CardTransferTransport {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectionsClient: ConnectionsClient by lazy {
        Nearby.getConnectionsClient(context.applicationContext)
    }

    private val _state = MutableStateFlow<CardTransferState>(CardTransferState.Idle)
    override val state: StateFlow<CardTransferState> = _state.asStateFlow()

    private var isSenderMode = false
    private var activeCardFile: File? = null
    private var activeCardTitle: String = ""
    private var activeKind: CardTransferKind = CardTransferKind.CARD
    private var expectedEndpointName: String? = null
    private var connectedEndpointId: String? = null
    private var outgoingPayloadId: Long? = null
    private val incomingFilePayloads = mutableMapOf<Long, Payload>()

    private val receivedDir: File
        get() = File(context.cacheDir, "received_cards").apply { if (!exists()) mkdirs() }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (!isSenderMode && payload.type == Payload.Type.FILE) {
                incomingFilePayloads[payload.id] = payload
                _state.value = CardTransferState.Transferring(
                    progress = 0.05f,
                    isSending = false,
                    kind = activeKind
                )
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val fraction = if (update.totalBytes > 0L) {
                (update.bytesTransferred.toFloat() / update.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            when (update.status) {
                PayloadTransferUpdate.Status.IN_PROGRESS -> {
                    _state.value = CardTransferState.Transferring(
                        progress = fraction,
                        isSending = isSenderMode,
                        kind = activeKind
                    )
                }
                PayloadTransferUpdate.Status.SUCCESS -> {
                    if (isSenderMode && update.payloadId == outgoingPayloadId) {
                        val title = activeCardTitle
                        val kind = activeKind
                        _state.value = CardTransferState.SentSuccess(title, kind)
                        scope.launch {
                            // Dar un margen breve para que el receptor cierre el flujo del archivo
                            delay(900L)
                            stopNearbyOnly()
                        }
                    } else if (!isSenderMode) {
                        val receivedPayload = incomingFilePayloads.remove(update.payloadId)
                        if (receivedPayload != null) {
                            val kind = activeKind
                            scope.launch {
                                val savedUri = persistReceivedPayload(receivedPayload)
                                stopNearbyOnly()
                                if (savedUri != null) {
                                    _state.value = CardTransferState.ReceivedSuccess(savedUri, kind)
                                } else {
                                    _state.value = CardTransferState.Error(
                                        message = "Se recibió el paquete pero no se pudo leer el archivo .cardeck.",
                                        canFallbackToFile = false
                                    )
                                }
                            }
                        }
                    }
                }
                PayloadTransferUpdate.Status.FAILURE,
                PayloadTransferUpdate.Status.CANCELED -> {
                    incomingFilePayloads.remove(update.payloadId)
                    stopNearbyOnly()
                    _state.value = CardTransferState.Error(
                        message = "La transferencia se interrumpió. Acerca ambos teléfonos e inténtalo de nuevo.",
                        canFallbackToFile = isSenderMode
                    )
                }
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            _state.value = CardTransferState.Connecting(
                peerLabel = if (isSenderMode) "Dispositivo receptor" else "Dispositivo emisor",
                kind = activeKind
            )
            connectionsClient.acceptConnection(endpointId, payloadCallback)
                .addOnFailureListener { e ->
                    stopNearbyOnly()
                    _state.value = CardTransferState.Error(
                        message = "No se pudo aceptar la conexión: ${e.localizedMessage ?: "error desconocido"}",
                        canFallbackToFile = isSenderMode
                    )
                }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    connectedEndpointId = endpointId
                    if (isSenderMode) {
                        connectionsClient.stopAdvertising()
                        val file = activeCardFile
                        if (file == null || !file.exists()) {
                            stopNearbyOnly()
                            _state.value = CardTransferState.Error(
                                message = "El archivo .cardeck ya no está disponible.",
                                canFallbackToFile = true
                            )
                            return
                        }
                        try {
                            val payload = Payload.fromFile(file)
                            outgoingPayloadId = payload.id
                            _state.value = CardTransferState.Transferring(
                                progress = 0.05f,
                                isSending = true,
                                kind = activeKind
                            )
                            connectionsClient.sendPayload(endpointId, payload)
                                .addOnFailureListener { e ->
                                    stopNearbyOnly()
                                    _state.value = CardTransferState.Error(
                                        message = "Error al enviar el paquete: ${e.localizedMessage ?: "intenta de nuevo"}",
                                        canFallbackToFile = true
                                    )
                                }
                        } catch (e: Exception) {
                            stopNearbyOnly()
                            _state.value = CardTransferState.Error(
                                message = "No se pudo preparar el archivo para envío: ${e.localizedMessage ?: ""}".trim(),
                                canFallbackToFile = true
                            )
                        }
                    } else {
                        connectionsClient.stopDiscovery()
                        _state.value = CardTransferState.Transferring(
                            progress = 0.02f,
                            isSending = false,
                            kind = activeKind
                        )
                    }
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    stopNearbyOnly()
                    _state.value = CardTransferState.Error(
                        message = "La conexión fue rechazada por el otro dispositivo.",
                        canFallbackToFile = isSenderMode
                    )
                }
                else -> {
                    stopNearbyOnly()
                    _state.value = CardTransferState.Error(
                        message = "No se pudo establecer conexión cercana (código ${result.status.statusCode}).",
                        canFallbackToFile = isSenderMode
                    )
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (connectedEndpointId == endpointId) {
                connectedEndpointId = null
            }
            val current = _state.value
            if (current is CardTransferState.Connecting || current is CardTransferState.Transferring) {
                _state.value = CardTransferState.Error(
                    message = "Se perdió la conexión con el otro dispositivo.",
                    canFallbackToFile = isSenderMode
                )
            }
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val expected = expectedEndpointName ?: return
            if (!info.endpointName.equals(expected, ignoreCase = true)) return

            connectionsClient.stopDiscovery()
            _state.value = CardTransferState.Connecting("Dispositivo emisor", activeKind)
            connectionsClient.requestConnection(
                "CARDECK_RX",
                endpointId,
                connectionLifecycleCallback
            ).addOnFailureListener { e ->
                stopNearbyOnly()
                _state.value = CardTransferState.Error(
                    message = "No se pudo conectar al emisor: ${e.localizedMessage ?: "intenta de nuevo"}",
                    canFallbackToFile = false
                )
            }
        }

        override fun onEndpointLost(endpointId: String) = Unit
    }

    fun startSending(
        cardFile: File,
        cardTitle: String,
        kind: CardTransferKind = CardTransferKind.CARD
    ) {
        stopNearbyOnly()
        isSenderMode = true
        activeCardFile = cardFile
        activeCardTitle = cardTitle
        activeKind = kind
        expectedEndpointName = null

        val missing = NearbyPermissionsHelper.missingPermissions(context)
        if (missing.isNotEmpty()) {
            _state.value = CardTransferState.MissingPermissions(missing)
            return
        }

        val radios = NearbyPermissionsHelper.checkRadioStatus(context)
        if (radios.hasBlockingIssue) {
            _state.value = CardTransferState.RadiosDisabled(
                bluetoothOff = radios.bluetoothOff,
                wifiOff = radios.wifiOff,
                locationOff = radios.locationOff
            )
            return
        }

        val token = CardTransferProtocol.generateSessionToken()
        val endpointName = "$ENDPOINT_PREFIX$token"
        val qrPayload = CardTransferProtocol.buildNearbyUri(token, kind)

        _state.value = CardTransferState.Preparing(kind)
        val options = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_POINT_TO_POINT)
            .build()

        connectionsClient.startAdvertising(
            endpointName,
            SERVICE_ID,
            connectionLifecycleCallback,
            options
        ).addOnSuccessListener {
            _state.value = CardTransferState.Advertising(
                sessionToken = token,
                qrPayload = qrPayload,
                cardTitle = cardTitle,
                kind = kind
            )
        }.addOnFailureListener { e ->
            _state.value = CardTransferState.Error(
                message = mapNearbyError(e, isSending = true),
                canFallbackToFile = true
            )
        }
    }

    fun startReceiving(
        sessionToken: String,
        kind: CardTransferKind = CardTransferKind.CARD
    ) {
        stopNearbyOnly()
        isSenderMode = false
        activeCardFile = null
        activeCardTitle = ""
        activeKind = kind

        val cleanToken = sessionToken.trim().uppercase()
        expectedEndpointName = "$ENDPOINT_PREFIX$cleanToken"

        val missing = NearbyPermissionsHelper.missingPermissions(context)
        if (missing.isNotEmpty()) {
            _state.value = CardTransferState.MissingPermissions(missing)
            return
        }

        val radios = NearbyPermissionsHelper.checkRadioStatus(context)
        if (radios.hasBlockingIssue) {
            _state.value = CardTransferState.RadiosDisabled(
                bluetoothOff = radios.bluetoothOff,
                wifiOff = radios.wifiOff,
                locationOff = radios.locationOff
            )
            return
        }

        _state.value = CardTransferState.Preparing(kind)
        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_POINT_TO_POINT)
            .build()

        connectionsClient.startDiscovery(
            SERVICE_ID,
            endpointDiscoveryCallback,
            options
        ).addOnSuccessListener {
            _state.value = CardTransferState.Discovering(sessionToken = cleanToken, kind = kind)
        }.addOnFailureListener { e ->
            _state.value = CardTransferState.Error(
                message = mapNearbyError(e, isSending = false),
                canFallbackToFile = false
            )
        }
    }

    override fun cancel() {
        stopNearbyOnly()
        activeCardFile = null
        expectedEndpointName = null
        _state.value = CardTransferState.Idle
    }

    private fun stopNearbyOnly() {
        runCatching { connectionsClient.stopAdvertising() }
        runCatching { connectionsClient.stopDiscovery() }
        runCatching { connectionsClient.stopAllEndpoints() }
        connectedEndpointId = null
        outgoingPayloadId = null
        incomingFilePayloads.clear()
    }

    private suspend fun persistReceivedPayload(payload: Payload): Uri? = withContext(Dispatchers.IO) {
        val payloadFile = payload.asFile() ?: return@withContext null
        val destFile = File(receivedDir, "received_${UUID.randomUUID()}.cardeck")

        val copied = runCatching {
            val payloadUri = payloadFile.asUri()
            if (payloadUri != null) {
                context.contentResolver.openInputStream(payloadUri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                }
                destFile.exists() && destFile.length() > 0L
            } else {
                false
            }
        }.getOrDefault(false)

        if (copied) {
            return@withContext Uri.fromFile(destFile)
        }

        val copiedFromPfd = runCatching {
            val pfd = payloadFile.asParcelFileDescriptor() ?: return@runCatching false
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            }
            destFile.exists() && destFile.length() > 0L
        }.getOrDefault(false)

        if (copiedFromPfd) Uri.fromFile(destFile) else null
    }

    private fun mapNearbyError(e: Exception, isSending: Boolean): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            raw.contains("8001") || raw.contains("8002") ->
                "Ya hay una sesión cercana activa. Cierra y vuelve a intentarlo."
            raw.contains("8030") || raw.contains("PERMISSION", ignoreCase = true) ->
                "Faltan permisos de dispositivos cercanos o Bluetooth."
            raw.contains("BLUETOOTH", ignoreCase = true) ->
                "Activa Bluetooth en ambos teléfonos para conectar por cercanía."
            else -> if (isSending) {
                "No se pudo iniciar el envío cercano. Puedes usar \"Compartir archivo .cardeck\"."
            } else {
                "No se pudo iniciar la búsqueda cercana. Verifica que Bluetooth y Wi-Fi estén activos."
            }
        }
    }

    companion object {
        private const val SERVICE_ID = "com.frankie.dev.cardeck.nearby.v1"
        private const val ENDPOINT_PREFIX = "CARDECK:"
    }
}

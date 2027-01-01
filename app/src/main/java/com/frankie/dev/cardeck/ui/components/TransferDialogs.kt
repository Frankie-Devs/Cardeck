// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.frankie.dev.cardeck.ocr.CardQrProcessor
import com.frankie.dev.cardeck.transfer.CardTransferKind
import com.frankie.dev.cardeck.transfer.CardTransferState
import com.frankie.dev.cardeck.ui.theme.CardeckColors

private fun CardTransferKind.nounSingular(): String = when (this) {
    CardTransferKind.CARD -> "tarjeta"
    CardTransferKind.FOLDER -> "carpeta"
    CardTransferKind.DECK -> "tarjetero"
}

private fun CardTransferKind.sentLabel(): String = when (this) {
    CardTransferKind.CARD -> "Tarjeta enviada"
    CardTransferKind.FOLDER -> "Carpeta enviada"
    CardTransferKind.DECK -> "Tarjetero enviado"
}

@Composable
fun CardTransferDialog(
    state: CardTransferState,
    onRequestPermissions: (List<String>) -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onRetry: () -> Unit,
    onFallbackShareFile: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    if (state is CardTransferState.Idle || state is CardTransferState.ReceivedSuccess) return

    val colors = CardeckColors.current
    var autoPromptedPermissions by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state is CardTransferState.MissingPermissions && !autoPromptedPermissions) {
            autoPromptedPermissions = true
            onRequestPermissions(state.permissions)
        } else if (state !is CardTransferState.MissingPermissions) {
            autoPromptedPermissions = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            val titleText = when (state) {
                is CardTransferState.Advertising -> "Enviar ${state.kind.nounSingular()} por cercanía"
                is CardTransferState.Discovering -> "Buscando ${state.kind.nounSingular()}..."
                is CardTransferState.Connecting -> "Conectando..."
                is CardTransferState.Transferring -> if (state.isSending) {
                    "Enviando ${state.kind.nounSingular()}..."
                } else {
                    "Recibiendo ${state.kind.nounSingular()}..."
                }
                is CardTransferState.SentSuccess -> state.kind.sentLabel()
                is CardTransferState.MissingPermissions -> "Permisos de cercanía"
                is CardTransferState.RadiosDisabled -> "Activar conexión cercana"
                is CardTransferState.Error -> "No se pudo transferir"
                else -> "Preparando conexión..."
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state) {
                    is CardTransferState.Preparing -> {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(36.dp))
                        Text(
                            text = "Preparando paquete .cardeck y conexión P2P...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    is CardTransferState.MissingPermissions -> {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = colors.accentContent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "Cardeck necesita permisos de Dispositivos cercanos / Bluetooth para enviar o recibir tarjetas sin internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { onRequestPermissions(state.permissions) },
                            colors = CardeckColors.filledButtonColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Conceder permisos")
                        }
                    }

                    is CardTransferState.RadiosDisabled -> {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.bluetoothOff) Icons.Rounded.Bluetooth else Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = colors.accentContent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        val reason = buildList {
                            if (state.bluetoothOff) add("Bluetooth")
                            if (state.locationOff) add("Ubicación (requerida por Android para escaneo BLE)")
                        }.joinToString(" y ")
                        Text(
                            text = "Activa $reason para conectar por cercanía sin internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        if (state.bluetoothOff) {
                            Button(
                                onClick = onRequestEnableBluetooth,
                                colors = CardeckColors.filledButtonColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Activar Bluetooth")
                            }
                        }
                        if (state.locationOff) {
                            FilledTonalButton(
                                onClick = onOpenLocationSettings,
                                colors = CardeckColors.tonalButtonColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Activar Ubicación")
                            }
                        }
                        if (state.wifiOff) {
                            OutlinedButton(
                                onClick = onOpenWifiSettings,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.outlineGhost),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ajustes de Wi-Fi (opcional, más rápido)", color = colors.textPrimary)
                            }
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.outlineGhost),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ya lo activé, reintentar", color = colors.textPrimary)
                        }
                    }

                    is CardTransferState.Advertising -> {
                        val qrBitmap = remember(state.qrPayload) {
                            CardQrProcessor.generateQrBitmap(state.qrPayload, sizePx = 520)
                        }
                        Text(
                            text = "Escanea este QR desde otro teléfono con Cardeck para recibir ${if (state.kind == CardTransferKind.DECK) "el tarjetero" else "la ${state.kind.nounSingular()}"} (sin internet).",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, colors.outlineGhost),
                            modifier = Modifier.size(220.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (qrBitmap != null) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Código QR para recibir tarjeta",
                                        contentScale = ContentScale.Fit,
                                        filterQuality = FilterQuality.None,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = Color(0xFF111827),
                                        modifier = Modifier.size(72.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.outlineGhost)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Sesión ${state.sessionToken} · Esperando...",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (onFallbackShareFile != null) {
                            TextButton(onClick = onFallbackShareFile) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accentContent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enviar como archivo .cardeck", color = colors.accentContent)
                            }
                        }
                    }

                    is CardTransferState.Discovering -> {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(40.dp))
                        val targetDesc = when (state.kind) {
                            CardTransferKind.CARD -> "tarjeta cercana"
                            CardTransferKind.FOLDER -> "carpeta cercana"
                            CardTransferKind.DECK -> "tarjetero cercano"
                        }
                        Text(
                            text = "Buscando $targetDesc (sesión ${state.sessionToken})...\nMantén ambos teléfonos cerca.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    is CardTransferState.Connecting -> {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(40.dp))
                        Text(
                            text = "Estableciendo enlace directo con ${state.peerLabel}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    is CardTransferState.Transferring -> {
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0.05f, 1f) },
                            color = colors.accent,
                            trackColor = colors.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        val detail = when (state.kind) {
                            CardTransferKind.CARD -> "tarjeta completa (fotos y QRs)"
                            CardTransferKind.FOLDER -> "carpeta completa con sus tarjetas y fotos"
                            CardTransferKind.DECK -> "tarjetero completo con carpetas, tarjetas y fotos"
                        }
                        Text(
                            text = "${(state.progress * 100).toInt()}% · Transfiriendo $detail",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    is CardTransferState.SentSuccess -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.ledGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "\"${state.cardTitle}\" se envió correctamente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }

                    is CardTransferState.Error -> {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colors.redError,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRetry,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.outlineGhost),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reintentar", color = colors.textPrimary)
                            }
                            if (state.canFallbackToFile && onFallbackShareFile != null) {
                                FilledTonalButton(
                                    onClick = onFallbackShareFile,
                                    colors = CardeckColors.tonalButtonColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Archivo")
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            if (state is CardTransferState.SentSuccess) {
                Button(
                    onClick = onDismiss,
                    colors = CardeckColors.filledButtonColors(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Listo")
                }
            }
        },
        dismissButton = {
            if (state !is CardTransferState.SentSuccess) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = colors.textMuted)
                }
            }
        }
    )
}

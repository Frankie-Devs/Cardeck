// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.frankie.dev.cardeck.data.BusinessCardEntity
import com.frankie.dev.cardeck.ui.model.GroupIconCatalog
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import java.io.File

const val BUSINESS_CARD_ASPECT_RATIO = 1.62f

internal fun readImageAspectRatio(path: String?): Float {
    if (path.isNullOrBlank()) return BUSINESS_CARD_ASPECT_RATIO
    val file = File(path)
    if (!file.exists()) return BUSINESS_CARD_ASPECT_RATIO
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var width = opts.outWidth
        var height = opts.outHeight
        if (width > 0 && height > 0) {
            val orientation = runCatching {
                ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE
            ) {
                val tmp = width
                width = height
                height = tmp
            }
            (width.toFloat() / height.toFloat()).coerceIn(0.55f, 2.5f)
        } else {
            BUSINESS_CARD_ASPECT_RATIO
        }
    }.getOrDefault(BUSINESS_CARD_ASPECT_RATIO)
}

@Composable
fun BusinessCardFace(
    card: BusinessCardEntity,
    isBackSide: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    showOverlayHeader: Boolean = false,
    adaptiveAspectRatio: Boolean = true,
    onAddMissingBack: (() -> Unit)? = null,
    onRetakePhoto: (() -> Unit)? = null
) {
    val imagePath = if (isBackSide) card.backImagePath else card.frontImagePath
    val otherSidePath = if (isBackSide) card.frontImagePath else card.backImagePath
    val hasImage = !imagePath.isNullOrBlank() && File(imagePath).exists()
    val hasOtherImage = !otherSidePath.isNullOrBlank() && File(otherSidePath).exists()
    val accent = GroupIconCatalog.parseColor(card.accentColorHex, Color(0xFF0F766E))
    val shape = RoundedCornerShape(cornerRadius)

    val aspectRatio = remember(imagePath, otherSidePath, adaptiveAspectRatio, hasImage, hasOtherImage) {
        if (adaptiveAspectRatio) {
            when {
                hasImage -> readImageAspectRatio(imagePath)
                hasOtherImage -> readImageAspectRatio(otherSidePath)
                else -> BUSINESS_CARD_ASPECT_RATIO
            }
        } else {
            BUSINESS_CARD_ASPECT_RATIO
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio),
        shape = shape,
        color = if (hasImage) Color.Transparent else accent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.32f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Black.copy(alpha = 0.25f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasImage) {
                AsyncImage(
                    model = File(imagePath!!),
                    contentDescription = if (isBackSide) "Reverso de ${card.displayTitle}" else "Anverso de ${card.displayTitle}",
                    contentScale = if (adaptiveAspectRatio) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )

                // Brillo sutil 3D superior
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.14f),
                                0.18f to Color.Transparent,
                                0.82f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.22f)
                            )
                        )
                )

                // Banda sutil superior cuando está en cascada para identificar rápido la tarjeta
                if (showOverlayHeader) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.62f),
                                        Color.Black.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (card.displaySubtitle.isNotBlank()) {
                                    Text(
                                        text = card.displaySubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (card.isFavorite) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Favorita",
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Botón en la misma tarjeta para volver a tomar foto / reemplazar imagen
                if (onRetakePhoto != null) {
                    Surface(
                        onClick = onRetakePhoto,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        IconButton(
                            onClick = onRetakePhoto,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = if (isBackSide) "Cambiar foto de reverso" else "Cambiar foto de anverso",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            } else if (isBackSide) {
                // Reverso sin imagen aún
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF1E293B),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Sin foto de reverso",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                        if (onAddMissingBack != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FilledTonalButton(
                                onClick = onAddMissingBack,
                                colors = CardeckColors.tonalButtonColors()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Agregar reverso")
                            }
                        }
                    }
                }
            } else {
                // Fallback elegante si el anverso no tiene imagen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent,
                                    accent.copy(alpha = 0.72f),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = card.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.displaySubtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = card.displaySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

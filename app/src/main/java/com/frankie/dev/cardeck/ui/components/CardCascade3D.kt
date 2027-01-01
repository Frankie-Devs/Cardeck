// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.frankie.dev.cardeck.data.BusinessCardEntity
import com.frankie.dev.cardeck.ui.model.CardViewMode
import com.frankie.dev.cardeck.ui.model.Cascade3DSettings
import com.frankie.dev.cardeck.ui.theme.CardeckColors
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Cascada 3D circular tipo mazo interactivo:
 * - Al hacer scroll vertical, la tarjeta delantera baja, se achica ligeramente y
 *   pasa por DETRÁS de la tarjeta que entra en foco hasta acomodarse al fondo de la cascada
 *   (siempre sólida, sin quedarse semitransparente).
 * - Tocar una tarjeta trasera la trae al foco con animación; tocar la tarjeta enfocada
 *   abre su vista completa.
 */
@Composable
fun CardCascade3D(
    cards: List<BusinessCardEntity>,
    groupName: String,
    settings: Cascade3DSettings,
    onCardClick: (BusinessCardEntity) -> Unit,
    onAddCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) {
        EmptyGroupState(
            groupName = groupName,
            onAddCardClick = onAddCardClick,
            modifier = modifier
        )
        return
    }

    when (settings.viewMode) {
        CardViewMode.CAROUSEL -> {
            CardCarousel3D(
                cards = cards,
                groupName = groupName,
                settings = settings,
                onCardClick = onCardClick,
                modifier = modifier
            )
            return
        }
        CardViewMode.VERTICAL_CAROUSEL -> {
            CardVerticalCarousel3D(
                cards = cards,
                groupName = groupName,
                settings = settings,
                onCardClick = onCardClick,
                modifier = modifier
            )
            return
        }
        CardViewMode.CASCADE -> Unit
    }

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val colors = CardeckColors.current

    val n = cards.size
    // Progreso continuo circular: 0f = cards[0] en foco, 1f = cards[1] en foco, etc.
    val focusProgress = remember(groupName) { Animatable(0f) }

    LaunchedEffect(n) {
        if (n <= 1) {
            focusProgress.snapTo(0f)
        } else {
            val normalized = ((focusProgress.value % n) + n) % n
            focusProgress.snapTo(normalized.roundToInt().toFloat() % n)
        }
    }

    val activeIndex = if (n == 0) 0 else ((focusProgress.value.roundToInt() % n) + n) % n

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(n, settings.cardSpacingDp) {
                if (n <= 1) return@pointerInput
                val dragPerCardPx = max(130f, with(density) { (settings.cardSpacingDp * 2.4f).dp.toPx() })
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            // Deslizar hacia abajo mueve la tarjeta delantera hacia abajo y la pasa atrás (+progress)
                            val next = focusProgress.value + (dragAmount / dragPerCardPx)
                            focusProgress.snapTo(next)
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            val target = focusProgress.value.roundToInt().toFloat()
                            focusProgress.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            val target = focusProgress.value.roundToInt().toFloat()
                            focusProgress.animateTo(target)
                        }
                    }
                )
            }
    ) {
        val horizontalPadding = 20.dp
        val availableWidthDp = (maxWidth - horizontalPadding * 2).coerceAtLeast(120.dp)
        val maxCardHeightDp = (maxHeight * 0.48f).coerceAtLeast(200.dp)
        val cardWidthPx = with(density) { availableWidthDp.toPx() }
        val cardHeightPx = cardWidthPx / BUSINESS_CARD_ASPECT_RATIO
        val stepPx = with(density) { settings.cardSpacingDp.dp.toPx() }
        val topPaddingPx = with(density) { 18.dp.toPx() }

        val maxBackSlots = min(n - 1, 5)
        val anchorYPx = topPaddingPx + maxBackSlots * stepPx
        val dropDistancePx = cardHeightPx * 0.56f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding)
        ) {
            cards.forEachIndexed { index, card ->
                val cardAspect = remember(card.frontImagePath, card.backImagePath) {
                    val resolved = card.frontImagePath?.takeIf { File(it).exists() }
                        ?: card.backImagePath?.takeIf { File(it).exists() }
                    readImageAspectRatio(resolved)
                }
                val fittedCardWidthDp = minOf(availableWidthDp, maxCardHeightDp * cardAspect)

                if (n == 1) {
                    // Una sola tarjeta: centrada en la parte superior con la inclinación base
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(fittedCardWidthDp)
                            .zIndex(1f)
                            .graphicsLayer {
                                translationY = topPaddingPx
                                rotationX = -settings.baseTiltDeg
                                cameraDistance = settings.cameraDistance * density.density
                                transformOrigin = TransformOrigin(0.5f, 0.22f)
                                shadowElevation = with(density) { 20.dp.toPx() }
                                shape = RoundedCornerShape(20.dp)
                                clip = true
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onCardClick(card)
                            }
                    ) {
                        BusinessCardFace(
                            card = card,
                            isBackSide = false,
                            showOverlayHeader = card.frontImagePath.isNullOrBlank(),
                            adaptiveAspectRatio = true
                        )
                    }
                    return@forEachIndexed
                }

                // rawOffset en [0, n):
                // 0 = tarjeta al frente (en foco)
                // 1..(n-1) = tarjetas apiladas detrás hacia arriba en cascada
                // (n-1, n) = tarjeta saliendo del frente -> baja, se achica y pasa por detrás hacia el fondo
                val rawOffset = ((index - focusProgress.value) % n + n) % n
                val isPassingBehind = rawOffset > (n - 1).toFloat()

                val backSlotDepth = min((n - 1).toFloat(), 5f)
                val backSlotY = anchorYPx - backSlotDepth * stepPx
                val backSlotScale = (1f - backSlotDepth * settings.depthScaleStep).coerceAtLeast(0.74f)
                val backSlotRotX = -(settings.baseTiltDeg + backSlotDepth * settings.depthTiltStepDeg).coerceIn(0f, 48f)

                val yOffsetPx: Float
                val scale: Float
                val rotationX3d: Float
                val zOrder: Float
                val alphaValue: Float
                val elevationDp: Float

                if (isPassingBehind) {
                    // u va de 0f (frente) -> 0.5f (punto más bajo, cambia zIndex a atrás) -> 1f (fondo de la cascada)
                    val u = (n.toFloat() - rawOffset).coerceIn(0f, 1f)
                    val midScale = min(0.88f, (1f + backSlotScale) * 0.5f)

                    if (u <= 0.5f) {
                        // Fase 1: la tarjeta delantera baja y empieza a achicarse (aún delante)
                        val p = sin((u / 0.5f) * (PI / 2.0)).toFloat()
                        yOffsetPx = anchorYPx + p * dropDistancePx
                        scale = lerp(1f, midScale, p)
                        rotationX3d = lerp(-settings.baseTiltDeg, 6f, p)
                        zOrder = n.toFloat() + 10f
                        elevationDp = lerp(22f, 14f, p)
                    } else {
                        // Fase 2: cambia zIndex detrás del mazo, sigue achicándose y sube detrás hasta el fondo
                        val p = ((u - 0.5f) / 0.5f).coerceIn(0f, 1f)
                        val easedP = p * p * (3f - 2f * p) // smoothstep
                        yOffsetPx = lerp(anchorYPx + dropDistancePx, backSlotY, easedP)
                        scale = lerp(midScale, backSlotScale, easedP)
                        rotationX3d = lerp(6f, backSlotRotX, easedP)
                        zOrder = -10f + easedP * 0.5f
                        elevationDp = lerp(8f, 3f, easedP)
                    }
                    alphaValue = 1f
                } else {
                    // Tarjeta en reposo o avanzando suavemente hacia el frente
                    val depth = min(rawOffset, 5f)
                    yOffsetPx = anchorYPx - depth * stepPx
                    scale = (1f - depth * settings.depthScaleStep).coerceAtLeast(0.74f)
                    rotationX3d = -(settings.baseTiltDeg + depth * settings.depthTiltStepDeg).coerceIn(0f, 48f)
                    zOrder = (n.toFloat() - rawOffset)
                    alphaValue = if (rawOffset > 5.2f) (1f - (rawOffset - 5.2f) * 0.45f).coerceIn(0f, 1f) else 1f
                    elevationDp = if (rawOffset < 0.35f) 22f else (16f - depth * 2.2f).coerceAtLeast(3f)
                }

                if (alphaValue <= 0.02f) return@forEachIndexed

                val isFocusedCard = index == activeIndex && !isPassingBehind && abs(rawOffset) < 0.25f

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(fittedCardWidthDp)
                        .zIndex(zOrder)
                        .graphicsLayer {
                            translationY = yOffsetPx
                            scaleX = scale
                            scaleY = scale
                            rotationX = rotationX3d
                            cameraDistance = settings.cameraDistance * density.density
                            transformOrigin = TransformOrigin(0.5f, 0.22f)
                            shadowElevation = with(density) { elevationDp.dp.toPx() }
                            shape = RoundedCornerShape(20.dp)
                            clip = true
                            alpha = alphaValue
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isFocusedCard) {
                                onCardClick(card)
                            } else {
                                scope.launch {
                                    // Calcular el camino más corto en el mazo circular hacia esta tarjeta
                                    val currentRounded = focusProgress.value.roundToInt()
                                    val currentMod = ((currentRounded % n) + n) % n
                                    var delta = index - currentMod
                                    if (delta > n / 2) delta -= n
                                    if (delta < -n / 2) delta += n
                                    val target = (currentRounded + delta).toFloat()
                                    focusProgress.animateTo(
                                        targetValue = target,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        }
                ) {
                    BusinessCardFace(
                        card = card,
                        isBackSide = false,
                        showOverlayHeader = !isFocusedCard || card.frontImagePath.isNullOrBlank(),
                        adaptiveAspectRatio = true
                    )
                }
            }

            if (n > 1) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceCard.copy(alpha = 0.92f),
                    contentColor = colors.textPrimary,
                    border = BorderStroke(1.dp, colors.outlineGhost),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${activeIndex + 1} / $n · Desliza para rotar mazo",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

private fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

/**
 * Carrusel vertical 3D:
 * - La tarjeta enfocada permanece centrada con foco completo.
 * - Las tarjetas vecinas se desplazan suavemente arriba y abajo con inclinación 3D en X y escala de profundidad.
 * - Permite seguir deslizando horizontalmente para cambiar de carpeta.
 */
@Composable
private fun CardVerticalCarousel3D(
    cards: List<BusinessCardEntity>,
    groupName: String,
    settings: Cascade3DSettings,
    onCardClick: (BusinessCardEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val colors = CardeckColors.current

    val n = cards.size
    val focusProgress = remember(groupName) { Animatable(0f) }

    LaunchedEffect(n) {
        val clamped = focusProgress.value.coerceIn(0f, (n - 1).coerceAtLeast(0).toFloat())
        focusProgress.snapTo(clamped.roundToInt().toFloat())
    }

    val activeIndex = focusProgress.value.roundToInt().coerceIn(0, (n - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(n, settings.cardSpacingDp) {
                if (n <= 1) return@pointerInput
                val dragPerCardPx = max(160f, size.height * 0.34f)
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            // Deslizar hacia arriba avanza a la siguiente tarjeta; hacia abajo retrocede
                            val next = (focusProgress.value - dragAmount / dragPerCardPx)
                                .coerceIn(0f, (n - 1).toFloat())
                            focusProgress.snapTo(next)
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            val target = focusProgress.value.roundToInt()
                                .coerceIn(0, n - 1)
                                .toFloat()
                            focusProgress.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            val target = focusProgress.value.roundToInt()
                                .coerceIn(0, n - 1)
                                .toFloat()
                            focusProgress.animateTo(target)
                        }
                    }
                )
            }
    ) {
        val horizontalPadding = 22.dp
        val availableWidthDp = (maxWidth - horizontalPadding * 2).coerceAtLeast(140.dp)
        val maxCardHeightDp = (maxHeight * 0.44f).coerceAtLeast(190.dp)
        val baseCardHeightDp = minOf(maxCardHeightDp, availableWidthDp / BUSINESS_CARD_ASPECT_RATIO)
        val spacingFactor = (settings.cardSpacingDp / 58f).coerceIn(0.60f, 1.45f)
        val stepYPx = with(density) { (baseCardHeightDp * 0.80f * spacingFactor).toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 44.dp)
        ) {
            cards.forEachIndexed { index, card ->
                val rel = index - focusProgress.value
                val absRel = abs(rel)
                if (absRel > 2.4f) return@forEachIndexed

                val cardAspect = remember(card.frontImagePath, card.backImagePath) {
                    val resolved = card.frontImagePath?.takeIf { File(it).exists() }
                        ?: card.backImagePath?.takeIf { File(it).exists() }
                    readImageAspectRatio(resolved)
                }
                val fittedCardWidthDp = minOf(availableWidthDp, maxCardHeightDp * cardAspect)

                val depthScaleDrop = (settings.depthScaleStep * 3.8f).coerceIn(0.06f, 0.24f)
                val scale = (1f - absRel * depthScaleDrop).coerceIn(0.72f, 1f)
                // Curvatura tipo rueda vertical: la tarjeta superior inclina hacia atrás arriba, la inferior hacia atrás abajo
                val wheelTilt = (-rel * (settings.depthTiltStepDeg * 3.2f + 10f)).coerceIn(-38f, 38f)
                val baseTilt = -(settings.baseTiltDeg * 0.25f)
                val rotationX3d = (wheelTilt + baseTilt).coerceIn(-42f, 42f)
                val translationYPx = rel * stepYPx
                val alphaValue = (1f - max(0f, absRel - 1.15f) * 0.72f).coerceIn(0.18f, 1f)
                val elevationDp = (22f - absRel * 9f).coerceAtLeast(3f)
                val isFocusedCard = index == activeIndex && absRel < 0.25f

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(fittedCardWidthDp)
                        .zIndex(10f - absRel)
                        .graphicsLayer {
                            translationY = translationYPx
                            scaleX = scale
                            scaleY = scale
                            rotationX = rotationX3d
                            cameraDistance = settings.cameraDistance * density.density
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            shadowElevation = with(density) { elevationDp.dp.toPx() }
                            shape = RoundedCornerShape(20.dp)
                            clip = true
                            alpha = alphaValue
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isFocusedCard) {
                                onCardClick(card)
                            } else {
                                scope.launch {
                                    focusProgress.animateTo(
                                        targetValue = index.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        }
                ) {
                    BusinessCardFace(
                        card = card,
                        isBackSide = false,
                        showOverlayHeader = !isFocusedCard || card.frontImagePath.isNullOrBlank(),
                        adaptiveAspectRatio = true
                    )
                }
            }

            if (n > 1) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceCard.copy(alpha = 0.92f),
                    contentColor = colors.textPrimary,
                    border = BorderStroke(1.dp, colors.outlineGhost),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${activeIndex + 1} / $n · Desliza verticalmente",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Carrusel horizontal 3D con la misma estética de tarjetas:
 * - La tarjeta enfocada permanece en la zona inferior/central con foco completo (sin irse hacia arriba).
 * - Las tarjetas vecinas se desplazan suavemente a izquierda y derecha con perspectiva 3D y escala de profundidad.
 * - Tocar una tarjeta lateral la trae al foco; tocar la enfocada abre su vista detallada.
 */
@Composable
private fun CardCarousel3D(
    cards: List<BusinessCardEntity>,
    groupName: String,
    settings: Cascade3DSettings,
    onCardClick: (BusinessCardEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val colors = CardeckColors.current

    val n = cards.size
    val focusProgress = remember(groupName) { Animatable(0f) }

    LaunchedEffect(n) {
        val clamped = focusProgress.value.coerceIn(0f, (n - 1).coerceAtLeast(0).toFloat())
        focusProgress.snapTo(clamped.roundToInt().toFloat())
    }

    val activeIndex = focusProgress.value.roundToInt().coerceIn(0, (n - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(n) {
                if (n <= 1) return@pointerInput
                val dragPerCardPx = max(180f, size.width * 0.62f)
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            val next = (focusProgress.value - dragAmount / dragPerCardPx)
                                .coerceIn(0f, (n - 1).toFloat())
                            focusProgress.snapTo(next)
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            val target = focusProgress.value.roundToInt()
                                .coerceIn(0, n - 1)
                                .toFloat()
                            focusProgress.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            val target = focusProgress.value.roundToInt()
                                .coerceIn(0, n - 1)
                                .toFloat()
                            focusProgress.animateTo(target)
                        }
                    }
                )
            }
    ) {
        val horizontalPadding = 26.dp
        val availableWidthDp = (maxWidth - horizontalPadding * 2).coerceAtLeast(140.dp)
        val maxCardHeightDp = (maxHeight * 0.56f).coerceAtLeast(210.dp)
        val spacingFactor = (settings.cardSpacingDp / 58f).coerceIn(0.65f, 1.45f)
        val stepXPx = with(density) { (availableWidthDp * 0.86f * spacingFactor).toPx() }
        // Posición vertical baja/equilibrada (no sube hacia arriba)
        val verticalBiasDp = 36.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = verticalBiasDp)
        ) {
            cards.forEachIndexed { index, card ->
                val rel = index - focusProgress.value
                val absRel = abs(rel)
                if (absRel > 2.4f) return@forEachIndexed

                val cardAspect = remember(card.frontImagePath, card.backImagePath) {
                    val resolved = card.frontImagePath?.takeIf { File(it).exists() }
                        ?: card.backImagePath?.takeIf { File(it).exists() }
                    readImageAspectRatio(resolved)
                }
                val fittedCardWidthDp = minOf(availableWidthDp, maxCardHeightDp * cardAspect)

                val depthScaleDrop = (settings.depthScaleStep * 3.8f).coerceIn(0.06f, 0.24f)
                val scale = (1f - absRel * depthScaleDrop).coerceIn(0.72f, 1f)
                val rotationY3d = (-rel * (settings.depthTiltStepDeg * 3.2f + 10f)).coerceIn(-36f, 36f)
                val rotationX3d = -(settings.baseTiltDeg * 0.45f).coerceIn(0f, 12f)
                val translationXPx = rel * stepXPx
                // Ligero desplazamiento hacia abajo para las laterales manteniendo la enfocada firme al frente
                val translationYPx = with(density) { (absRel * 14f).dp.toPx() }
                val alphaValue = (1f - max(0f, absRel - 1.15f) * 0.72f).coerceIn(0.18f, 1f)
                val elevationDp = (22f - absRel * 9f).coerceAtLeast(3f)
                val isFocusedCard = index == activeIndex && absRel < 0.25f

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(fittedCardWidthDp)
                        .zIndex(10f - absRel)
                        .graphicsLayer {
                            translationX = translationXPx
                            translationY = translationYPx
                            scaleX = scale
                            scaleY = scale
                            rotationY = rotationY3d
                            rotationX = rotationX3d
                            cameraDistance = settings.cameraDistance * density.density
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            shadowElevation = with(density) { elevationDp.dp.toPx() }
                            shape = RoundedCornerShape(20.dp)
                            clip = true
                            alpha = alphaValue
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isFocusedCard) {
                                onCardClick(card)
                            } else {
                                scope.launch {
                                    focusProgress.animateTo(
                                        targetValue = index.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        }
                ) {
                    BusinessCardFace(
                        card = card,
                        isBackSide = false,
                        showOverlayHeader = !isFocusedCard || card.frontImagePath.isNullOrBlank(),
                        adaptiveAspectRatio = true
                    )
                }
            }

            if (n > 1) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceCard.copy(alpha = 0.92f),
                    contentColor = colors.textPrimary,
                    border = BorderStroke(1.dp, colors.outlineGhost),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = colors.accentContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${activeIndex + 1} / $n · Desliza horizontalmente",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGroupState(
    groupName: String,
    onAddCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CardeckColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Style,
            contentDescription = null,
            tint = colors.accentContent.copy(alpha = 0.78f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Sin tarjetas en \"$groupName\"",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Toma foto a ambas caras con recorte automático o sube imágenes desde tu galería para extraer el contacto con OCR.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAddCardClick,
            colors = CardeckColors.filledButtonColors(),
            border = CardeckColors.filledButtonBorder(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AddAPhoto,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Agregar tarjeta")
        }
    }
}

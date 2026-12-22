package io.github.omerinero.aleakeys

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.omerinero.aleakeys.internal.ui.PinIndicatorAppearance

/**
 * One dot for each character of an input, filled when the character is entered.
 *
 * It is not connected to the keyboard: give it the length of [AleaEvent.InputChanged]. It never receives
 * the characters.
 *
 * @param length The number of filled dots. Values out of range become 0 or [capacity].
 * @param capacity The number of dots. It must be positive.
 * @param isError Whether the input was rejected. The dots become red, and shake once when it turns true,
 * unless the system disables animations.
 * @param theme The dots have the color of the key labels. The rest of the theme is not used.
 */
@Composable
public fun AleaPinIndicator(
    length: Int,
    capacity: Int,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    theme: AleaTheme = AleaTheme(),
) {
    require(capacity > 0) { "The capacity must be positive" }
    val filled = length.coerceIn(0, capacity)
    val color = Color(PinIndicatorAppearance.dotColor(theme, isError, isSystemInDarkTheme()))
    val label = PinIndicatorAppearance.accessibilityLabel(LocalResources.current, filled, capacity, isError)
    val shake = remember { Animatable(0f) }
    var wasError by remember { mutableStateOf(isError) }
    LaunchedEffect(isError) {
        val isNew = isError && !wasError
        wasError = isError
        if (isNew && ValueAnimator.areAnimatorsEnabled()) shake.shake() else shake.snapTo(0f)
    }
    Canvas(
        modifier
            .graphicsLayer { translationX = shake.value.dp.toPx() }
            .size(PinIndicatorAppearance.width(capacity).dp, PinIndicatorAppearance.DOT_SIZE.dp)
            .semantics { contentDescription = label },
    ) {
        val outline = PinIndicatorAppearance.OUTLINE_WIDTH.dp.toPx()
        val radius = PinIndicatorAppearance.DOT_SIZE.dp.toPx() / 2
        val step = (PinIndicatorAppearance.DOT_SIZE + PinIndicatorAppearance.DOT_GAP).dp.toPx()
        // Centered, in case that the app gives it more space.
        val firstX = (size.width - step * (capacity - 1)) / 2
        for (index in 0 until capacity) {
            val isFilled = index < filled
            val position = if (layoutDirection == LayoutDirection.Rtl) capacity - 1 - index else index
            drawCircle(
                color = color,
                radius = if (isFilled) radius else radius - outline / 2,
                center = Offset(firstX + step * position, size.height / 2),
                style = if (isFilled) Fill else Stroke(outline),
            )
        }
    }
}

private suspend fun Animatable<Float, AnimationVector1D>.shake() {
    val offsets = PinIndicatorAppearance.shakeOffsets
    animateTo(
        targetValue = offsets.last(),
        animationSpec = keyframes {
            durationMillis = PinIndicatorAppearance.SHAKE_DURATION
            offsets.forEachIndexed { index, offset ->
                offset at durationMillis * index / offsets.lastIndex using LinearEasing
            }
        },
    )
}

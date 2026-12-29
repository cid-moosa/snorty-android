package com.example.snorty.ui.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.snorty.ui.theme.LocalSnortyThemeState

object SnortyMotion {
    const val DAMPING_RATIO = 0.78f
    const val STIFFNESS = 420f

    fun <T> standardSpring(reducedMotion: Boolean): FiniteAnimationSpec<T> {
        return if (reducedMotion) snap()
        else spring(dampingRatio = DAMPING_RATIO, stiffness = STIFFNESS)
    }
}

enum class ButtonState { Pressed, Idle }

/**
 * Spring-based subtle tactile press feedback honoring reducedMotion.
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.96f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val reducedMotion = LocalSnortyThemeState.current.preferences.reducedMotion
    var buttonState by remember { mutableStateOf(ButtonState.Idle) }
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && buttonState == ButtonState.Pressed) scaleDown else 1f,
        animationSpec = SnortyMotion.standardSpring(reducedMotion),
        label = "bounceScale"
    )
    val haptic = LocalHapticFeedback.current

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(buttonState, reducedMotion) {
            awaitPointerEventScope {
                buttonState = if (buttonState == ButtonState.Pressed) {
                    waitForUpOrCancellation()
                    ButtonState.Idle
                } else {
                    awaitFirstDown(false)
                    if (!reducedMotion) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    ButtonState.Pressed
                }
            }
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onClick() }
            } else {
                Modifier
            }
        )
}

/**
 * Liquid Glass Shimmer gradient brush matching Web `.snorty-shimmer`.
 */
@Composable
fun shimmerBrush(): Brush {
    val state = LocalSnortyThemeState.current
    val baseColor = if (state.isDark) Color.White else Color(0xFF94A3B8)
    val shimmerColors = if (state.isDark) {
        listOf(
            baseColor.copy(alpha = 0.04f),
            baseColor.copy(alpha = 0.12f),
            baseColor.copy(alpha = 0.04f)
        )
    } else {
        listOf(
            baseColor.copy(alpha = 0.08f),
            baseColor.copy(alpha = 0.22f),
            baseColor.copy(alpha = 0.08f)
        )
    }

    if (state.preferences.reducedMotion) {
        return Brush.linearGradient(colors = shimmerColors)
    }

    val transition = rememberInfiniteTransition(label = "snortyShimmer")
    val translate by transition.animateFloat(
        initialValue = -200f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(x = translate, y = 0f),
        end = Offset(x = translate + 320f, y = 120f)
    )
}

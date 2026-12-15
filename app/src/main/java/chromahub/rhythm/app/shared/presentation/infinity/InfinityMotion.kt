/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Calibrated motion constants & spring curves ported from `infinity-ui/src/motion/tokens.ts`.
 */
object InfinityMotion {
    const val DUR_INSTANT = 90
    const val DUR_FAST = 180
    const val DUR_BASE = 280
    const val DUR_SLOW = 360
    const val DUR_TRAVEL = 380
    const val DUR_CHROME = 340
    const val PRESS_SCALE = 0.972f

    val EaseStandard = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseExit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val EaseSpringCurve = CubicBezierEasing(0.32f, 1.18f, 0.56f, 1f)
    val EasePhysical = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseChrome = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    fun <T> fastTween(): TweenSpec<T> = tween(durationMillis = DUR_FAST, easing = EaseStandard)
    fun <T> baseTween(): TweenSpec<T> = tween(durationMillis = DUR_BASE, easing = EaseStandard)
    fun <T> slowTween(): TweenSpec<T> = tween(durationMillis = DUR_SLOW, easing = EasePhysical)
    fun <T> travelTween(): TweenSpec<T> = tween(durationMillis = DUR_TRAVEL, easing = EasePhysical)

    fun <T> tactileSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> lensSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.82f,
        stiffness = 520f,
    )

    fun <T> pressSpring(): TweenSpec<T> = fastTween()
    fun <T> springSpec(): SpringSpec<T> = tactileSpring()
}

/**
 * Applies Infinity UI's calibrated active press compression (`scale(0.972f)`).
 */
fun Modifier.infinityPress(
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    pressedScale: Float = InfinityMotion.PRESS_SCALE,
): Modifier = composed {
    if (!enabled) return@composed this
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = InfinityMotion.fastTween(),
        label = "infinity_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

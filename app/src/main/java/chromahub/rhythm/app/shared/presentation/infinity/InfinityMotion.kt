/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

enum class InfinityHapticKind {
    TICK,
    SEGMENT,
    GESTURE_START,
    CONFIRM,
    LONG_PRESS,
}

/**
 * Triggers crisp system haptics tuned for X-axis linear vibration motors (e.g. HyperOS/Xiaomi)
 * while gracefully falling back on older Android APIs.
 */
fun performInfinityHaptic(view: View?, kind: InfinityHapticKind = InfinityHapticKind.TICK) {
    if (view == null) return
    val constant = when (kind) {
        InfinityHapticKind.TICK -> HapticFeedbackConstants.CLOCK_TICK
        InfinityHapticKind.SEGMENT -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        }
        InfinityHapticKind.GESTURE_START -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_START
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
        }
        InfinityHapticKind.CONFIRM -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
        }
        InfinityHapticKind.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
    }
    runCatching { view.performHapticFeedback(constant) }
}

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
    const val SCRUB_LIFT_SCALE = 1.045f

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
        dampingRatio = 0.80f,
        stiffness = 500f,
    )

    fun <T> scrubLiftSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 460f,
    )

    fun <T> elasticReturnSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.62f,
        stiffness = 380f,
    )

    fun <T> switchSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.76f,
        stiffness = 540f,
    )

    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.75f,
        stiffness = 620f,
    )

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
        animationSpec = InfinityMotion.pressSpring(),
        label = "infinity_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Unified app-wide glide/scale/fade motion matching Oxytocin's signature track transition.
 */
object OxytocinNavMotion {
    private const val ENTER_MS = 240
    private const val EXIT_MS = 150
    private const val DELAY_MS = 40

    fun screenEnter(): EnterTransition =
        fadeIn(tween(ENTER_MS, delayMillis = DELAY_MS, easing = InfinityMotion.EasePhysical)) +
            slideInVertically(tween(ENTER_MS + 20, delayMillis = DELAY_MS, easing = InfinityMotion.EasePhysical)) { h ->
                (h * 0.045f).toInt()
            } +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(ENTER_MS + 20, delayMillis = DELAY_MS, easing = InfinityMotion.EasePhysical),
            )

    fun screenExit(): ExitTransition =
        fadeOut(tween(EXIT_MS, easing = InfinityMotion.EaseExit)) +
            scaleOut(targetScale = 0.985f, animationSpec = tween(EXIT_MS, easing = InfinityMotion.EaseExit))

    fun horizontalEnter(fromLeft: Boolean): EnterTransition {
        val sign = if (fromLeft) -1 else 1
        return fadeIn(tween(ENTER_MS, delayMillis = 35, easing = InfinityMotion.EasePhysical)) +
            slideInHorizontally(tween(ENTER_MS + 20, delayMillis = 35, easing = InfinityMotion.EasePhysical)) { w ->
                (w * 0.14f * sign).toInt()
            } +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(ENTER_MS + 20, delayMillis = 35, easing = InfinityMotion.EasePhysical),
            )
    }

    fun horizontalExit(toRight: Boolean): ExitTransition {
        val sign = if (toRight) 1 else -1
        return fadeOut(tween(EXIT_MS, easing = InfinityMotion.EaseExit)) +
            slideOutHorizontally(tween(EXIT_MS + 10, easing = InfinityMotion.EaseExit)) { w ->
                (w * 0.10f * sign).toInt()
            }
    }
}

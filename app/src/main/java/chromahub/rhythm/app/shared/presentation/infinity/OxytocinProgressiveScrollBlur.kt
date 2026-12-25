/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Soft progressive edge blur overlay for scrollable screens (Home, Library, Settings).
 *
 * Driven by the user's OFF-by-default "Progressive Scroll Blur" setting. Uses live Haze
 * backdrop blur masked through a smooth multi-stop vertical alpha ramp so content softly
 * melts under the top and bottom edges while scrolling without any hard horizontal seam.
 */
@Composable
fun OxytocinProgressiveScrollBlurEdge(
    hazeState: HazeState?,
    enabled: Boolean,
    visible: Boolean,
    fromTop: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 20.dp,
    tintStrength: Float = 0.38f,
    tintColor: Color? = null,
) {
    val visibilityAlpha by animateFloatAsState(
        targetValue = if (enabled && visible) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = InfinityMotion.EasePhysical),
        label = if (fromTop) "oxy_prog_blur_top" else "oxy_prog_blur_bot",
    )
    if (!enabled && visibilityAlpha <= 0.01f) return

    val palette = InfinityTokens.palette()
    val blurEnabled = LocalInfinityBlurEnabled.current
    val resolvedTint = (tintColor ?: palette.background)
    val styleTint = resolvedTint.copy(alpha = (tintStrength * 0.65f).coerceIn(0f, 0.55f))
    val style = remember(styleTint, blurRadius) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(blurRadius)
            noiseFactor(0.020f)
            backgroundColor(Color.Transparent)
            colorEffects(listOf(HazeColorEffect.tint(styleTint)))
            fallbackColorEffect(HazeColorEffect.tint(resolvedTint.copy(alpha = tintStrength.coerceIn(0f, 0.72f))))
        }
    }

    val maskBrush = remember(fromTop) {
        if (fromTop) {
            Brush.verticalGradient(
                0.00f to Color.Black,
                0.38f to Color.Black.copy(alpha = 0.90f),
                0.68f to Color.Black.copy(alpha = 0.42f),
                0.88f to Color.Black.copy(alpha = 0.12f),
                1.00f to Color.Black.copy(alpha = 0f),
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.Black.copy(alpha = 0f),
                0.14f to Color.Black.copy(alpha = 0.14f),
                0.36f to Color.Black.copy(alpha = 0.48f),
                0.68f to Color.Black.copy(alpha = 0.90f),
                1.00f to Color.Black,
            )
        }
    }

    val tintScrim = remember(fromTop, resolvedTint, tintStrength) {
        val peak = tintStrength.coerceIn(0f, 0.70f)
        val clear = resolvedTint.copy(alpha = 0f)
        if (fromTop) {
            Brush.verticalGradient(
                0.00f to resolvedTint.copy(alpha = peak),
                0.48f to resolvedTint.copy(alpha = peak * 0.55f),
                0.82f to resolvedTint.copy(alpha = peak * 0.14f),
                1.00f to clear,
            )
        } else {
            Brush.verticalGradient(
                0.00f to clear,
                0.24f to resolvedTint.copy(alpha = peak * 0.14f),
                0.56f to resolvedTint.copy(alpha = peak * 0.55f),
                1.00f to resolvedTint.copy(alpha = peak),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                alpha = visibilityAlpha
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
            }
            .then(
                if (hazeState != null && blurEnabled) {
                    Modifier.hazeBlur(
                        input = HazeInput.Sources(state = hazeState),
                        style = style,
                    )
                } else {
                    Modifier.background(tintScrim)
                }
            )
            .background(tintScrim),
    )
}

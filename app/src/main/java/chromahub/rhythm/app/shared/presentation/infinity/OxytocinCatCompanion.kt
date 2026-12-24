/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings

/**
 * Pull-to-refresh indicator replacing the old Rhythm / Material spinner everywhere.
 * - When `cuteCatsEnabled` is ON: peeks our anime-inspired `^w^` cat upward with spring bounce.
 * - When `cuteCatsEnabled` is OFF (default): renders a sleek minimal breathing pill indicator.
 */
@Composable
fun OxytocinPullToRefreshIndicator(
    isRefreshing: Boolean,
    state: PullToRefreshState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    val palette = InfinityTokens.palette()

    val fraction = state.distanceFraction.coerceIn(0f, 1.4f)
    val visible = isRefreshing || fraction > 0.04f
    if (!visible) return

    val targetScale = if (isRefreshing) 1f else (0.55f + 0.45f * fraction.coerceIn(0f, 1f))
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "oxy_ptr_scale",
    )

    val bobTransition = rememberInfiniteTransition(label = "oxy_ptr_bob")
    val bob by bobTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(560, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "oxy_ptr_bob_val",
    )

    val pullOffsetPx = (fraction.coerceIn(0f, 1.15f) * 44f)

    Box(
        modifier = modifier
            .padding(top = 12.dp)
            .graphicsLayer {
                translationY = if (isRefreshing) 36f + bob * 4f else pullOffsetPx - 12f
                scaleX = animatedScale
                scaleY = animatedScale
                alpha = if (isRefreshing) 1f else (fraction * 1.6f).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        if (catsEnabled) {
            Image(
                painter = painterResource(
                    if (isRefreshing) R.drawable.oxytocin_cat_vibe else R.drawable.oxytocin_cat_peek,
                ),
                contentDescription = "Refreshing",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(58.dp)
                    .graphicsLayer {
                        rotationZ = if (isRefreshing) bob * 6f else (fraction - 0.5f) * 8f
                    },
            )
        } else {
            val shimmerWidth = if (isRefreshing) 22.dp + (8.dp * (bob * 0.5f + 0.5f)) else (16.dp + 24.dp * fraction.coerceIn(0f, 1f))
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.fillBar, RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(shimmerWidth)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent.copy(alpha = if (isRefreshing) 0.92f else 0.72f)),
                )
            }
        }
    }
}

/**
 * Optional cute sleeping cat illustration shown in empty library/search states
 * when the user enables "Cute Cats" in Settings.
 */
@Composable
fun OxytocinCatEmptyBadge(
    message: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
) {
    val context = LocalContext.current
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    val palette = InfinityTokens.palette()
    if (!catsEnabled) return

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.oxytocin_cat_sleep),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = palette.mutedForeground,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun OxytocinCatVibeBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val context = LocalContext.current
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    if (!catsEnabled) return

    val transition = rememberInfiniteTransition(label = "oxy_cat_vibe")
    val tilt by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(640, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "oxy_cat_vibe_tilt",
    )

    Image(
        painter = painterResource(R.drawable.oxytocin_cat_vibe),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = tilt },
    )
}

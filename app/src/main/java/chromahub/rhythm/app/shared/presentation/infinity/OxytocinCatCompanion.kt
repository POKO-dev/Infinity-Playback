/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import kotlin.math.abs

/**
 * Unique anime-inspired cat mascot moods so every scenario has its own illustration (zero repeats).
 */
enum class OxytocinCatMood(@DrawableRes val drawableRes: Int) {
    SLEEP(R.drawable.oxytocin_cat_sleep),
    DETECTIVE(R.drawable.oxytocin_cat_detective),
    BOX(R.drawable.oxytocin_cat_box),
    SPARKLE(R.drawable.oxytocin_cat_sparkle),
    COZY(R.drawable.oxytocin_cat_cozy),
    VIBE(R.drawable.oxytocin_cat_vibe),
}

/**
 * Pull-to-refresh indicator replacing the old Rhythm / Material spinner everywhere.
 * - When `cuteCatsEnabled` is ON: elastic spring pop-up cat with squash-and-stretch bounce,
 *   floating animated `♪ ♫` notes while refreshing, and a frosted `"Scanning..."` pill.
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

    val fraction = state.distanceFraction.coerceIn(0f, 1.45f)
    val visible = isRefreshing || fraction > 0.04f
    if (!visible) return

    val targetScale = if (isRefreshing) 1f else (0.50f + 0.55f * fraction.coerceIn(0f, 1f))
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 360f),
        label = "oxy_ptr_scale",
    )
    val animatedTranslateY by animateFloatAsState(
        targetValue = if (isRefreshing) 30f else (fraction.coerceIn(0f, 1.15f) * 48f - 16f),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f),
        label = "oxy_ptr_ty",
    )

    val bobTransition = rememberInfiniteTransition(label = "oxy_ptr_bob")
    val bob by bobTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "oxy_ptr_bob_val",
    )
    val noteFloat by bobTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "oxy_ptr_note_float",
    )

    val squashStretch = if (isRefreshing) (0.06f * (1f - abs(bob))) else (fraction - 0.85f).coerceIn(0f, 0.35f) * 0.22f

    Column(
        modifier = modifier
            .padding(top = 10.dp)
            .graphicsLayer {
                translationY = animatedTranslateY + if (isRefreshing) bob * 5f else 0f
                scaleX = (animatedScale * (1f + squashStretch)).coerceAtLeast(0.1f)
                scaleY = (animatedScale * (1f - squashStretch * 0.85f)).coerceAtLeast(0.1f)
                alpha = if (isRefreshing) 1f else (fraction * 1.65f).coerceIn(0f, 1f)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (catsEnabled) {
            Box(contentAlignment = Alignment.Center) {
                if (isRefreshing) {
                    Text(
                        text = "♪",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (-10).dp, y = (-4).dp)
                            .graphicsLayer {
                                translationY = -noteFloat * 16f
                                translationX = -noteFloat * 6f
                                alpha = (1f - noteFloat).coerceIn(0f, 1f)
                            },
                    )
                    Text(
                        text = "♫",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.foreground.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = 2.dp)
                            .graphicsLayer {
                                val phase = (noteFloat + 0.45f) % 1f
                                translationY = -phase * 18f
                                translationX = phase * 5f
                                alpha = (1f - phase).coerceIn(0f, 1f)
                            },
                    )
                }
                Image(
                    painter = painterResource(
                        if (isRefreshing) R.drawable.oxytocin_cat_vibe else R.drawable.oxytocin_cat_peek,
                    ),
                    contentDescription = "Refreshing",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            rotationZ = if (isRefreshing) bob * 7f else (fraction - 0.5f) * 9f
                        },
                )
            }
            if (isRefreshing) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.fillBar, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "Scanning...",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.foreground.copy(alpha = 0.88f),
                    )
                }
            }
        } else {
            val shimmerWidth = if (isRefreshing) {
                22.dp + (10.dp * (bob * 0.5f + 0.5f))
            } else {
                16.dp + 24.dp * fraction.coerceIn(0f, 1f)
            }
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
 * Optional cute anime-inspired cat illustration shown in empty/status states
 * when the user enables "Cute Cats" in Settings. Each scenario uses its own [OxytocinCatMood].
 */
@Composable
fun OxytocinCatEmptyBadge(
    message: String = "",
    modifier: Modifier = Modifier,
    mood: OxytocinCatMood = OxytocinCatMood.SLEEP,
    size: Dp = 112.dp,
    alwaysShow: Boolean = false,
) {
    val context = LocalContext.current
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    val palette = InfinityTokens.palette()
    if (!alwaysShow && !catsEnabled) return

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(mood.drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
        )
        if (message.isNotBlank()) {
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

/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
import chromahub.rhythm.app.util.AudioQualityDetector
import java.util.Locale

/**
 * Custom softly-rounded geometric icons crafted specifically for Oxytocin
 * so transport controls, thumbs-up Like, and 3-bar menu never look like sharp
 * legacy Android vector drawables.
 */
object OxytocinIcons {

    @Composable
    fun Play(
        modifier: Modifier = Modifier.size(28.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                // Soft rounded organic play triangle shifted slightly right for optical center
                moveTo(w * 0.28f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.50f)
                lineTo(w * 0.28f, h * 0.84f)
                close()
            }
            val radius = minOf(w, h) * 0.13f
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = radius * 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(path = path, color = tint)
        }
    }

    @Composable
    fun Pause(
        modifier: Modifier = Modifier.size(28.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val barW = w * 0.22f
            val barH = h * 0.66f
            val top = (h - barH) / 2f
            val cr = CornerRadius(barW * 0.48f, barW * 0.48f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.21f, top),
                size = Size(barW, barH),
                cornerRadius = cr,
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.57f, top),
                size = Size(barW, barH),
                cornerRadius = cr,
            )
        }
    }

    @Composable
    fun PlayPauseMorph(
        isPlaying: Boolean,
        modifier: Modifier = Modifier.size(30.dp),
        tint: Color = LocalContentColor.current,
    ) {
        val progress by animateFloatAsState(
            targetValue = if (isPlaying) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
            label = "oxytocin_play_pause_morph",
        )
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            if (progress < 0.5f) {
                val p = 1f - progress * 2f
                val path = Path().apply {
                    moveTo(w * (0.28f + (1f - p) * 0.05f), h * 0.17f)
                    lineTo(w * (0.83f - (1f - p) * 0.2f), h * 0.50f)
                    lineTo(w * (0.28f + (1f - p) * 0.05f), h * 0.83f)
                    close()
                }
                val r = minOf(w, h) * 0.12f
                drawPath(
                    path = path,
                    color = tint.copy(alpha = (0.3f + 0.7f * p).coerceIn(0f, 1f)),
                    style = Stroke(width = r * 1.35f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(path = path, color = tint.copy(alpha = p.coerceIn(0f, 1f)))
            } else {
                val p = (progress - 0.5f) * 2f
                val barW = w * 0.21f
                val barH = h * (0.42f + 0.24f * p)
                val top = (h - barH) / 2f
                val spread = (1f - p) * w * 0.08f
                val cr = CornerRadius(barW * 0.5f, barW * 0.5f)
                drawRoundRect(
                    color = tint.copy(alpha = p.coerceIn(0f, 1f)),
                    topLeft = Offset(w * 0.21f + spread, top),
                    size = Size(barW, barH),
                    cornerRadius = cr,
                )
                drawRoundRect(
                    color = tint.copy(alpha = p.coerceIn(0f, 1f)),
                    topLeft = Offset(w * 0.58f - spread, top),
                    size = Size(barW, barH),
                    cornerRadius = cr,
                )
            }
        }
    }

    @Composable
    fun SkipNext(
        modifier: Modifier = Modifier.size(26.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val tri = Path().apply {
                moveTo(w * 0.18f, h * 0.24f)
                lineTo(w * 0.62f, h * 0.50f)
                lineTo(w * 0.18f, h * 0.76f)
                close()
            }
            val r = minOf(w, h) * 0.10f
            drawPath(
                path = tri,
                color = tint,
                style = Stroke(width = r * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(path = tri, color = tint)

            val barW = w * 0.125f
            val barH = h * 0.56f
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.72f, (h - barH) / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
            )
        }
    }

    @Composable
    fun SkipPrevious(
        modifier: Modifier = Modifier.size(26.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val barW = w * 0.125f
            val barH = h * 0.56f
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.155f, (h - barH) / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
            )
            val tri = Path().apply {
                moveTo(w * 0.82f, h * 0.24f)
                lineTo(w * 0.38f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.76f)
                close()
            }
            val r = minOf(w, h) * 0.10f
            drawPath(
                path = tri,
                color = tint,
                style = Stroke(width = r * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(path = tri, color = tint)
        }
    }

    @Composable
    fun Menu3Bars(
        modifier: Modifier = Modifier.size(22.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val stroke = h * 0.105f
            // Subtle asymmetric 3-bar capsule rhythm feels far more modern than rigid bars
            val ys = floatArrayOf(0.27f, 0.50f, 0.73f)
            val lefts = floatArrayOf(0.14f, 0.14f, 0.28f)
            val rights = floatArrayOf(0.86f, 0.86f, 0.86f)
            for (i in 0..2) {
                drawLine(
                    color = tint,
                    start = Offset(w * lefts[i], h * ys[i]),
                    end = Offset(w * rights[i], h * ys[i]),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    /**
     * Softly-rounded Thumbs-Up "Like" icon (explicitly replaces Heart icon).
     */
    @Composable
    fun Like(
        liked: Boolean,
        modifier: Modifier = Modifier.size(22.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val cuffPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = Rect(w * 0.12f, h * 0.44f, w * 0.30f, h * 0.84f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    )
                )
            }
            val handPath = Path().apply {
                moveTo(w * 0.38f, h * 0.45f)
                lineTo(w * 0.52f, h * 0.18f)
                cubicTo(w * 0.55f, h * 0.12f, w * 0.66f, h * 0.15f, w * 0.63f, h * 0.28f)
                lineTo(w * 0.60f, h * 0.40f)
                lineTo(w * 0.80f, h * 0.40f)
                cubicTo(w * 0.90f, h * 0.40f, w * 0.91f, h * 0.50f, w * 0.88f, h * 0.57f)
                lineTo(w * 0.81f, h * 0.77f)
                cubicTo(w * 0.78f, h * 0.83f, w * 0.73f, h * 0.85f, w * 0.65f, h * 0.85f)
                lineTo(w * 0.41f, h * 0.85f)
                cubicTo(w * 0.37f, h * 0.85f, w * 0.35f, h * 0.82f, w * 0.35f, h * 0.78f)
                lineTo(w * 0.35f, h * 0.51f)
                cubicTo(w * 0.35f, h * 0.48f, w * 0.36f, h * 0.46f, w * 0.38f, h * 0.45f)
                close()
            }
            val stroke = Stroke(width = minOf(w, h) * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (liked) {
                drawPath(cuffPath, color = tint)
                drawPath(handPath, color = tint)
            } else {
                drawPath(cuffPath, color = tint, style = stroke)
                drawPath(handPath, color = tint, style = stroke)
            }
        }
    }

    @Composable
    fun DolbyDoubleD(
        modifier: Modifier = Modifier.size(width = 20.dp, height = 13.dp),
        tint: Color = Color.White,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val gap = w * 0.06f
            val halfW = (w - gap) / 2f

            // Left D (flat outer left, curved inner right)
            val leftD = Path().apply {
                fillType = PathFillType.NonZero
                moveTo(0f, 0f)
                lineTo(halfW * 0.40f, 0f)
                cubicTo(halfW * 1.08f, 0f, halfW * 1.08f, h, halfW * 0.40f, h)
                lineTo(0f, h)
                close()
            }
            // Right mirrored D (curved inner left, flat outer right)
            val rightX = halfW + gap
            val rightD = Path().apply {
                fillType = PathFillType.NonZero
                moveTo(w, 0f)
                lineTo(rightX + halfW * 0.60f, 0f)
                cubicTo(rightX - halfW * 0.08f, 0f, rightX - halfW * 0.08f, h, rightX + halfW * 0.60f, h)
                lineTo(w, h)
                close()
            }
            drawPath(leftD, color = tint)
            drawPath(rightD, color = tint)
        }
    }

    /**
     * Softly-rounded staggered horizontal lyrics lines glyph
     * (replaces bundled Material "lyrics" symbol which renders as a flag).
     */
    @Composable
    fun Lyrics(
        modifier: Modifier = Modifier.size(20.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val barH = h * 0.135f
            val cr = CornerRadius(barH * 0.5f, barH * 0.5f)
            val left = w * 0.12f
            val specs = arrayOf(
                Triple(0.24f, 0.76f, 0.96f),
                Triple(0.50f, 0.54f, 1.00f),
                Triple(0.76f, 0.66f, 0.78f),
            )
            for ((cyFrac, widthFrac, alphaFrac) in specs) {
                drawRoundRect(
                    color = tint.copy(alpha = tint.alpha * alphaFrac),
                    topLeft = Offset(left, h * cyFrac - barH * 0.5f),
                    size = Size(w * widthFrac, barH),
                    cornerRadius = cr,
                )
            }
        }
    }

    /**
     * Softly-rounded Oxytocin Home dock icon (symmetric sculpted roof + grounded pill doorway).
     * Uses true vector [PathOperation.Difference] — never BlendMode.Clear — so it stays razor-sharp
     * over Haze blurred glass and translucent surfaces on every GPU.
     */
    @Composable
    fun DockHome(
        filled: Boolean,
        modifier: Modifier = Modifier.size(22.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val sw = minOf(w, h) * 0.082f
            val house = Path().apply {
                moveTo(w * 0.15f, h * 0.45f)
                quadraticTo(w * 0.15f, h * 0.39f, w * 0.21f, h * 0.34f)
                lineTo(w * 0.44f, h * 0.165f)
                quadraticTo(w * 0.50f, h * 0.12f, w * 0.56f, h * 0.165f)
                lineTo(w * 0.79f, h * 0.34f)
                quadraticTo(w * 0.85f, h * 0.39f, w * 0.85f, h * 0.45f)
                lineTo(w * 0.85f, h * 0.72f)
                quadraticTo(w * 0.85f, h * 0.86f, w * 0.71f, h * 0.86f)
                lineTo(w * 0.29f, h * 0.86f)
                quadraticTo(w * 0.15f, h * 0.86f, w * 0.15f, h * 0.72f)
                close()
            }
            if (filled) {
                val door = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = w * 0.405f,
                            top = h * 0.56f,
                            right = w * 0.595f,
                            bottom = h * 0.88f,
                            topLeftCornerRadius = CornerRadius(w * 0.095f, w * 0.095f),
                            topRightCornerRadius = CornerRadius(w * 0.095f, w * 0.095f),
                            bottomLeftCornerRadius = CornerRadius.Zero,
                            bottomRightCornerRadius = CornerRadius.Zero,
                        )
                    )
                }
                val combined = Path().apply {
                    op(house, door, PathOperation.Difference)
                }
                drawPath(path = combined, color = tint)
            } else {
                drawPath(
                    path = house,
                    color = tint,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                val doorArch = Path().apply {
                    moveTo(w * 0.415f, h * 0.855f)
                    lineTo(w * 0.415f, h * 0.65f)
                    quadraticTo(w * 0.415f, h * 0.565f, w * 0.50f, h * 0.565f)
                    quadraticTo(w * 0.585f, h * 0.565f, w * 0.585f, h * 0.65f)
                    lineTo(w * 0.585f, h * 0.855f)
                }
                drawPath(
                    path = doorArch,
                    color = tint,
                    style = Stroke(width = sw * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }

    /**
     * Softly-rounded Oxytocin Library dock icon (layered rounded vinyl sleeves with true vector
     * compound cutout — zero BlendMode.Clear holes over glass/blur backgrounds).
     */
    @Composable
    fun DockLibrary(
        filled: Boolean,
        modifier: Modifier = Modifier.size(22.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val sw = minOf(w, h) * 0.082f
            val frontRect = androidx.compose.ui.geometry.RoundRect(
                left = w * 0.14f,
                top = h * 0.27f,
                right = w * 0.75f,
                bottom = h * 0.86f,
                cornerRadius = CornerRadius(w * 0.145f, w * 0.145f),
            )
            // Harmonious peeking back sleeve curve
            val backPath = Path().apply {
                moveTo(w * 0.28f, h * 0.17f)
                lineTo(w * 0.72f, h * 0.17f)
                cubicTo(w * 0.82f, h * 0.17f, w * 0.86f, h * 0.21f, w * 0.86f, h * 0.31f)
                lineTo(w * 0.86f, h * 0.72f)
            }
            drawPath(
                path = backPath,
                color = tint.copy(alpha = if (filled) tint.alpha * 0.72f else tint.alpha * 0.76f),
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val frontPath = Path().apply { addRoundRect(frontRect) }
            if (filled) {
                // Subtract clean centered notehead + vertical bar + angled flag using PathOperation.Difference
                val noteCut = Path().apply {
                    addOval(Rect(w * 0.305f, h * 0.595f, w * 0.455f, h * 0.735f))
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = w * 0.425f,
                            top = h * 0.42f,
                            right = w * 0.495f,
                            bottom = h * 0.68f,
                            cornerRadius = CornerRadius(w * 0.035f, w * 0.035f),
                        )
                    )
                    addPath(
                        Path().apply {
                            moveTo(w * 0.435f, h * 0.425f)
                            lineTo(w * 0.575f, h * 0.465f)
                            quadraticTo(w * 0.605f, h * 0.475f, w * 0.59f, h * 0.51f)
                            quadraticTo(w * 0.58f, h * 0.535f, w * 0.55f, h * 0.525f)
                            lineTo(w * 0.435f, h * 0.495f)
                            close()
                        }
                    )
                }
                val combined = Path().apply { op(frontPath, noteCut, PathOperation.Difference) }
                drawPath(path = combined, color = tint)
            } else {
                drawPath(
                    path = frontPath,
                    color = tint,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.315f, h * 0.60f),
                    size = Size(w * 0.14f, h * 0.13f),
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.438f, h * 0.66f),
                    end = Offset(w * 0.438f, h * 0.45f),
                    strokeWidth = sw * 0.86f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.438f, h * 0.45f),
                    end = Offset(w * 0.56f, h * 0.485f),
                    strokeWidth = sw * 0.86f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    /**
     * Softly-rounded Oxytocin Search dock icon (sculpted lens + rounded handle).
     */
    @Composable
    fun DockSearch(
        filled: Boolean,
        modifier: Modifier = Modifier.size(22.dp),
        tint: Color = LocalContentColor.current,
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val sw = minOf(w, h) * (if (filled) 0.108f else 0.084f)
            val center = Offset(w * 0.445f, h * 0.445f)
            val radius = w * 0.275f
            if (filled) {
                drawCircle(color = tint.copy(alpha = tint.alpha * 0.16f), radius = radius, center = center)
                drawCircle(color = tint.copy(alpha = tint.alpha * 0.22f), radius = radius * 0.56f, center = center, style = Stroke(width = sw * 0.45f))
            }
            drawCircle(
                color = tint,
                radius = radius,
                center = center,
                style = Stroke(width = sw),
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.66f, h * 0.66f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Tactile spring-animated wrapper for rounded transport/action buttons.
 */
@Composable
fun OxytocinSpringIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressedScale: Float = 0.88f,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 620f),
        label = "oxytocin_btn_scale",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Mochy-style blur-fade directional animated text switcher for track titles,
 * artists, and subtitles. Uses hardware RenderEffect blur on API 31+ and falls
 * back gracefully to silky scale + alpha + slide on older devices.
 */
@Composable
fun OxytocinBlurAnimatedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onBackground,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Center,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    direction: Int = 1,
    durationMs: Int = 240,
) {
    val blurProgress = remember { Animatable(0f) }
    LaunchedEffect(text) {
        blurProgress.snapTo(1f)
        blurProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 220, easing = InfinityMotion.EasePhysical),
        )
    }

    val align = when (textAlign) {
        TextAlign.Center -> Alignment.Center
        TextAlign.End -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    AnimatedContent(
        targetState = text,
        contentAlignment = align,
        transitionSpec = {
            val slideSign = if (direction >= 0) 1 else -1
            val enterDur = durationMs.coerceAtLeast(180)
            val exitDur = 120
            val transform: ContentTransform = (
                fadeIn(tween(enterDur, delayMillis = 0, easing = InfinityMotion.EasePhysical)) +
                    slideInVertically(tween(enterDur, delayMillis = 0, easing = InfinityMotion.EasePhysical)) { h ->
                        (h * 0.18f * slideSign).toInt()
                    } +
                    scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(enterDur, delayMillis = 0, easing = InfinityMotion.EasePhysical),
                    )
                ) togetherWith (
                fadeOut(tween(exitDur, easing = InfinityMotion.EaseExit)) +
                    slideOutVertically(tween(exitDur, easing = InfinityMotion.EaseExit)) { h ->
                        (-h * 0.14f * slideSign).toInt()
                    }
                )
            transform
        },
        modifier = modifier.graphicsLayer {
            val bp = blurProgress.value
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bp > 0.08f) {
                val radiusPx = (bp * 2.0f * density).coerceAtLeast(0.1f)
                renderEffect = RenderEffect.createBlurEffect(
                    radiusPx,
                    radiusPx * 0.4f,
                    Shader.TileMode.DECAL,
                ).asComposeRenderEffect()
            } else {
                renderEffect = null
            }
        },
        label = "oxytocin_blur_text",
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
        )
    }
}

private enum class OxytocinQualityTier {
    DOLBY_ATMOS,
    DOLBY_TRUEHD,
    DOLBY_DIGITAL_PLUS,
    DOLBY_AC4,
    DOLBY_DIGITAL,
    HI_RES_GOLD,
    LOSSLESS_TEAL,
    DTS,
    MPEG_H_3D,
    LOSSY,
}

private data class ResolvedQualityPresentation(
    val tier: OxytocinQualityTier,
    val primaryLabel: String,
    val dolbySubLabel: String? = null,
    val accent: Color,
    val bgTint: Color,
    val isDolby: Boolean = false,
)

private val QualityGold = Color(0xFFE8C66D)
private val QualityTeal = Color(0xFF5CE0D2)
private val QualityDolbyLight = Color(0xFFF4F6FA)
private val QualityLossyNeutral = Color(0xFFB5BAC8)

private fun resolveQualityPresentation(info: PlaybackQualityInfo): ResolvedQualityPresentation {
    val codecUpper = "${info.sourceCodec} ${info.decodedMimeType} ${info.qualityLabel}".uppercase(Locale.ROOT)
    val bitDepth = when {
        info.sourceBitDepth > 0 -> info.sourceBitDepth
        info.decodedBitDepth > 0 -> info.decodedBitDepth
        info.isHiRes -> 24
        info.isLossless -> 16
        else -> 0
    }
    val sampleRateHz = when {
        info.sourceSampleRateHz > 0 -> info.sourceSampleRateHz
        info.decodedSampleRateHz > 0 -> info.decodedSampleRateHz
        else -> 0
    }
    val rateStr = if (sampleRateHz > 0) {
        if (sampleRateHz % 1000 == 0) "${sampleRateHz / 1000} kHz"
        else String.format(Locale.US, "%.1f kHz", sampleRateHz / 1000.0)
    } else ""

    return when {
        info.qualityType == AudioQualityDetector.QualityType.DOLBY_ATMOS ||
            codecUpper.contains("ATMOS") || codecUpper.contains("JOC") -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.DOLBY_ATMOS,
                primaryLabel = "Dolby",
                dolbySubLabel = "ATMOS",
                accent = QualityDolbyLight,
                bgTint = Color.White.copy(alpha = 0.11f),
                isDolby = true,
            )
        }
        info.qualityType == AudioQualityDetector.QualityType.DOLBY_LOSSLESS ||
            codecUpper.contains("TRUEHD") || codecUpper.contains("MLP") -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.DOLBY_TRUEHD,
                primaryLabel = "Dolby",
                dolbySubLabel = "TrueHD",
                accent = QualityGold,
                bgTint = QualityGold.copy(alpha = 0.13f),
                isDolby = true,
            )
        }
        codecUpper.contains("AC-4") || codecUpper.contains("AC4") -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.DOLBY_AC4,
                primaryLabel = "Dolby",
                dolbySubLabel = "AC-4",
                accent = QualityDolbyLight,
                bgTint = Color.White.copy(alpha = 0.10f),
                isDolby = true,
            )
        }
        info.isDolby || info.qualityType == AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND -> {
            val isPlus = codecUpper.contains("EAC3") || codecUpper.contains("E-AC-3") ||
                codecUpper.contains("EC-3") || codecUpper.contains("PLUS") || codecUpper.contains("DD+")
            ResolvedQualityPresentation(
                tier = if (isPlus) OxytocinQualityTier.DOLBY_DIGITAL_PLUS else OxytocinQualityTier.DOLBY_DIGITAL,
                primaryLabel = "Dolby",
                dolbySubLabel = if (isPlus) "Digital+" else "Digital",
                accent = QualityDolbyLight,
                bgTint = Color.White.copy(alpha = 0.10f),
                isDolby = true,
            )
        }
        info.isDTS || info.qualityType == AudioQualityDetector.QualityType.DTS_SURROUND -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.DTS,
                primaryLabel = "DTS",
                accent = QualityTeal,
                bgTint = QualityTeal.copy(alpha = 0.12f),
            )
        }
        info.qualityType == AudioQualityDetector.QualityType.MPEG_H_3D -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.MPEG_H_3D,
                primaryLabel = "3D Audio",
                accent = QualityTeal,
                bgTint = QualityTeal.copy(alpha = 0.12f),
            )
        }
        info.qualityType == AudioQualityDetector.QualityType.DSD_HIGH_RES || codecUpper.contains("DSD") -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.HI_RES_GOLD,
                primaryLabel = if (rateStr.isNotEmpty()) "DSD · $rateStr" else "DSD",
                accent = QualityGold,
                bgTint = QualityGold.copy(alpha = 0.14f),
            )
        }
        info.isHiRes || bitDepth >= 24 || sampleRateHz > 48_000 -> {
            val label = when {
                bitDepth > 0 && rateStr.isNotEmpty() -> "$bitDepth-bit · $rateStr"
                rateStr.isNotEmpty() -> rateStr
                bitDepth > 0 -> "$bitDepth-bit"
                else -> "Hi-Res"
            }
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.HI_RES_GOLD,
                primaryLabel = label,
                accent = QualityGold,
                bgTint = QualityGold.copy(alpha = 0.14f),
            )
        }
        info.isLossless || info.qualityType == AudioQualityDetector.QualityType.CD_QUALITY_LOSSLESS -> {
            val label = when {
                bitDepth > 0 && rateStr.isNotEmpty() -> "$bitDepth-bit · $rateStr"
                rateStr.isNotEmpty() -> rateStr
                else -> "16-bit · 44.1 kHz"
            }
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.LOSSLESS_TEAL,
                primaryLabel = label,
                accent = QualityTeal,
                bgTint = QualityTeal.copy(alpha = 0.13f),
            )
        }
        else -> {
            ResolvedQualityPresentation(
                tier = OxytocinQualityTier.LOSSY,
                primaryLabel = "Lossy",
                accent = QualityLossyNeutral,
                bgTint = Color.White.copy(alpha = 0.08f),
            )
        }
    }
}

/**
 * Tidal-inspired audio quality badge:
 * - Never prints "FLAC" or "MP3"
 * - Gold `24-bit · 96 kHz` for Hi-Res / studio masters
 * - Teal `16-bit · 44.1 kHz` for CD-tier lossless
 * - Muted neutral `Lossy` for compressed files
 * - Authentic Dolby double-D trademark emblem + type (`ATMOS`, `TrueHD`, `Digital+`, `AC-4`, `Digital`)
 */
@Composable
fun OxytocinAudioQualityBadge(
    qualityInfo: PlaybackQualityInfo?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    heightPadVertical: Dp = 5.dp,
    heightPadHorizontal: Dp = 11.dp,
    backdropTint: Color? = null,
    borderColor: Color? = null,
) {
    if (qualityInfo == null) return
    val resolved = remember(qualityInfo) { resolveQualityPresentation(qualityInfo) }
    val shape = RoundedCornerShape(999.dp)
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    val resolvedBg = backdropTint ?: resolved.bgTint
    val resolvedBorder = borderColor
    val hdr = LocalOxytocinHdrConfig.current
    val resolvedAccent = if (hdr.uiHdrActive && hdr.hdrLyricsAndBadges) {
        resolved.accent.toOxytocinHdrColor(gain = 1.25f + 0.35f * hdr.glowIntensity, config = hdr)
    } else resolved.accent

    Row(
        modifier = modifier
            .clip(shape)
            .background(resolvedBg, shape)
            .oxytocinGlassSheen(shape = shape, subtle = true)
            .then(
                if (resolvedBorder != null && resolvedBorder.alpha > 0f) {
                    Modifier.border(BorderStroke(0.5.dp, resolvedBorder), shape)
                } else {
                    Modifier
                }
            )
            .then(clickableModifier)
            .padding(horizontal = heightPadHorizontal, vertical = heightPadVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (resolved.isDolby) {
            OxytocinIcons.DolbyDoubleD(
                modifier = Modifier.size(width = 18.dp, height = 11.dp),
                tint = resolvedAccent,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = resolved.dolbySubLabel ?: "DOLBY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    fontSize = 10.5.sp,
                ),
                color = resolvedAccent,
                maxLines = 1,
            )
        } else {
            Text(
                text = resolved.primaryLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.35.sp,
                    fontSize = 10.5.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = resolvedAccent,
                maxLines = 1,
            )
        }
    }
}

fun PlaybackQualityInfo.isDolbyAtmosOrSpatial(): Boolean {
    val combined = "$sourceCodec $decodedMimeType $qualityLabel".uppercase(Locale.ROOT)
    return isDolby || isDTS ||
        qualityType == AudioQualityDetector.QualityType.DOLBY_ATMOS ||
        qualityType == AudioQualityDetector.QualityType.DOLBY_LOSSLESS ||
        qualityType == AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND ||
        qualityType == AudioQualityDetector.QualityType.MPEG_H_3D ||
        combined.contains("ATMOS") || combined.contains("JOC") ||
        sourceChannels > 2 || decodedChannels > 2
}

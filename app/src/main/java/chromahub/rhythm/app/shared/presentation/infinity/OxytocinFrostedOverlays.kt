/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState

/**
 * Enables native Android 12–17 window backdrop blur behind a Compose [Dialog] or [ModalBottomSheet].
 * Gracefully no-ops on older Android versions or OEM builds that disable cross-window blur.
 */
@Composable
fun ApplyOxytocinDialogWindowBlur(
    blurBehindRadius: Dp = 28.dp,
    backgroundBlurRadius: Dp = 32.dp,
    dimAmount: Float = 0.42f,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
                val behindPx = with(density) { blurBehindRadius.roundToPx() }.coerceAtLeast(0)
                val bgPx = with(density) { backgroundBlurRadius.roundToPx() }.coerceAtLeast(0)
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                dialogWindow.setDimAmount(dimAmount.coerceIn(0f, 1f))
                val attrs = dialogWindow.attributes
                attrs.blurBehindRadius = behindPx
                dialogWindow.attributes = attrs
                dialogWindow.setBackgroundBlurRadius(bgPx)
            }
        }
    }
}

/**
 * True in-window live-blurred popover menu.
 *
 * Unlike Material's `DropdownMenu` (which opens a separate Android popup window where Haze
 * cannot blur the screen behind it), this overlay lives inside the same Compose window as
 * [hazeState], delivering real frosted live blur and smooth spring animations.
 */
@Composable
fun OxytocinFrostedPopover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopEnd,
    topPadding: Dp = 0.dp,
    endPadding: Dp = 16.dp,
    startPadding: Dp = 16.dp,
    minWidth: Dp = 236.dp,
    maxWidth: Dp = 288.dp,
    transformOrigin: TransformOrigin = TransformOrigin(0.92f, 0.04f),
    scrimAlpha: Float = 0.16f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = InfinityTokens.palette()
    val effectiveHaze = hazeState ?: LocalInfinityHazeState.current
    BackHandler(enabled = expanded, onBack = onDismissRequest)

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(if (expanded) 50f else 0f),
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(160, easing = InfinityMotion.EasePhysical)),
            exit = fadeOut(tween(140)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest,
                    ),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(170, easing = InfinityMotion.EasePhysical)) +
                scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = transformOrigin,
                    animationSpec = InfinityMotion.tactileSpring(),
                ),
            exit = fadeOut(tween(130)) +
                scaleOut(
                    targetScale = 0.90f,
                    transformOrigin = transformOrigin,
                    animationSpec = tween(130, easing = InfinityMotion.EasePhysical),
                ),
            modifier = Modifier
                .align(alignment)
                .padding(top = topPadding, start = startPadding, end = endPadding),
        ) {
            val shape = RoundedCornerShape(26.dp)
            InfinitySurface(
                variant = InfinitySurfaceVariant.SHEET,
                shape = shape,
                hazeState = effectiveHaze,
                blurEnabled = true,
                customTint = palette.fillSheet.copy(alpha = if (palette.isDark) 0.72f else 0.84f),
                borderWidth = 0.dp,
                modifier = Modifier
                    .widthIn(min = minWidth, max = maxWidth)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    content = content,
                )
            }
        }
    }
}

/**
 * Unified borderless translucent Oxytocin dialog with native Android 12–17 window backdrop blur.
 * Replaces flat Material `AlertDialog` popups with cohesive frosted styling.
 */
@Composable
fun OxytocinFrostedDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    confirmButton: (@Composable () -> Unit)? = null,
    maxWidth: Dp = 360.dp,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = InfinityTokens.palette()
    val dialogFill = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        palette.fillSheet.copy(alpha = if (palette.isDark) 0.80f else 0.88f)
    } else {
        palette.fallbackSheet
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        ApplyOxytocinDialogWindowBlur(blurBehindRadius = 26.dp, backgroundBlurRadius = 30.dp, dimAmount = 0.44f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                )
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            InfinitySurface(
                variant = InfinitySurfaceVariant.SHEET,
                shape = RoundedCornerShape(28.dp),
                blurEnabled = false,
                customTint = dialogFill,
                borderWidth = 0.dp,
                modifier = modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) { icon() }
                    }
                    if (title != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            title()
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    content()
                    if (dismissButton != null || confirmButton != null) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dismissButton?.invoke()
                            confirmButton?.invoke()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Convenience text dialog header for [OxytocinFrostedDialog].
 */
@Composable
fun OxytocinDialogTitle(text: String) {
    val palette = InfinityTokens.palette()
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = palette.foreground,
    )
}

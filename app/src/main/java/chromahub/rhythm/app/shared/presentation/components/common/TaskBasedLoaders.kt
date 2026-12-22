/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Task-specific loader aliases backed strictly by sleek Infinity UI capsule bars and spinners.
 */
@Composable
fun MediaScanningLoader(
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2.5f,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        strokeWidth = strokeWidth.coerceIn(1.5f, 4f).dp,
    )
}

@Composable
fun DataProcessingLoader(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    InfinityLinearProgressBar(
        modifier = modifier,
        progress = progress,
        color = color,
    )
}

@Composable
fun ActionProgressLoader(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = strokeWidth,
    )
}

@Composable
fun ContentLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    strokeWidth: Float = 2.5f,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        color = color,
        strokeWidth = strokeWidth.coerceIn(1.5f, 4f).dp,
    )
}

@Composable
fun PlaybackBufferingLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        color = color,
        strokeWidth = 2.5.dp,
    )
}

@Composable
fun InitializationLoader(
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2.5f,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        strokeWidth = strokeWidth.coerceIn(1.5f, 4f).dp,
    )
}

@Composable
fun FileOperationLoader(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    InfinityLinearProgressBar(
        modifier = modifier,
        progress = progress,
        color = color,
    )
}

@Composable
fun NetworkOperationLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    strokeWidth: Float = 2.5f,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        color = color,
        strokeWidth = strokeWidth.coerceIn(1.5f, 4f).dp,
    )
}

@Composable
fun ImageLoadingPlaceholder(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        color = color,
        strokeWidth = 2.dp,
    )
}

@Composable
fun SearchingLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    InfinityLinearProgressBar(
        modifier = modifier,
        color = color,
    )
}

@Composable
fun MultiStageOperationLoader(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    isExpressive: Boolean = false,
) {
    InfinityLinearProgressBar(
        modifier = modifier,
        progress = progress,
    )
}

@Composable
fun CacheOperationLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    strokeWidth: Float = 2.5f,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        color = color,
        strokeWidth = strokeWidth.coerceIn(1.5f, 4f).dp,
    )
}

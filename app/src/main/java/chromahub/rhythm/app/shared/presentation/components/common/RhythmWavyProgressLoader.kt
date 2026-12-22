/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Clean Infinity UI circular progress ring (replaces wavy Material ring).
 */
@Composable
fun RhythmWavyProgressLoader(
    progress: Float?,
    modifier: Modifier = Modifier,
    indicatorColor: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = indicatorColor.copy(alpha = 0.16f),
    centerContent: @Composable BoxScope.() -> Unit = {},
) {
    val progressValue = progress?.coerceIn(0f, 1f)
    val currentProgress by rememberUpdatedState(progressValue)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        InfinitySpinner(
            progress = currentProgress,
            modifier = Modifier.fillMaxSize(),
            color = indicatorColor,
            trackColor = trackColor,
            strokeWidth = 3.dp,
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = centerContent,
        )
    }
}

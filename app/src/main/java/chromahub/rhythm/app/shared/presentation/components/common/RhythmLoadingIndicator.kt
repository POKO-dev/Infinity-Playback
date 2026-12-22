/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Minimal Infinity UI spinner replacing Material's morphing LoadingIndicator.
 */
@Composable
fun RhythmLoadingIndicator(
    modifier: Modifier = Modifier,
) {
    InfinitySpinner(
        modifier = modifier,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

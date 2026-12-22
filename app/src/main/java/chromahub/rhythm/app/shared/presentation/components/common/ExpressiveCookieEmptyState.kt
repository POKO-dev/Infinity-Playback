/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens

/**
 * Clean Infinity Rebound frosted glass empty state card (zero cookie/clover shapes).
 */
@Composable
fun ExpressiveCookieEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    mainIcon: MaterialSymbolIcon = RhythmIcons.MusicNote,
    accentIcon: MaterialSymbolIcon = mainIcon,
    cornerIcon: MaterialSymbolIcon = mainIcon,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
) {
    val palette = InfinityTokens.palette()
    val iconTint = if (contentColor != Color.Unspecified && palette.isDark) {
        palette.foreground.copy(alpha = 0.90f)
    } else {
        palette.foreground.copy(alpha = 0.88f)
    }

    InfinitySurface(
        variant = InfinitySurfaceVariant.CARD,
        shape = RoundedCornerShape(InfinityTokens.RadiusCard),
        strongBorder = true,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val tileShape = RoundedCornerShape(InfinityTokens.RadiusControl)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(tileShape)
                    .background(
                        if (palette.isDark) Color.White.copy(alpha = 0.08f)
                        else Color.Black.copy(alpha = 0.05f),
                        tileShape,
                    )
                    .border(
                        BorderStroke(0.75.dp, palette.borderSubtle),
                        tileShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = mainIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(30.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.foreground,
                textAlign = TextAlign.Center,
            )

            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedForeground,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

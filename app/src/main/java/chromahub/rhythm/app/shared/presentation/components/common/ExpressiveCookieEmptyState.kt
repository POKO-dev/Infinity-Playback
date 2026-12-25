/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.foundation.background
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood

/**
 * Clean borderless minimal empty state (zero cookie/clover shapes, zero outlines).
 * Optionally shows a unique cute anime cat when [catMood] is specified and Cute Cats is ON.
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
    catMood: OxytocinCatMood? = null,
) {
    val palette = InfinityTokens.palette()
    val context = LocalContext.current
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    val iconTint = if (contentColor != Color.Unspecified && palette.isDark) {
        palette.foreground.copy(alpha = 0.88f)
    } else {
        palette.foreground.copy(alpha = 0.86f)
    }

    InfinitySurface(
        variant = InfinitySurfaceVariant.CARD,
        shape = RoundedCornerShape(InfinityTokens.RadiusCard),
        borderWidth = 0.dp,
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
            if (catMood != null && catsEnabled) {
                OxytocinCatEmptyBadge(
                    message = "",
                    mood = catMood,
                    size = 96.dp,
                )
            } else {
                val tileShape = RoundedCornerShape(InfinityTokens.RadiusControl)
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(tileShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.07f)
                            else Color.Black.copy(alpha = 0.045f),
                            tileShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = mainIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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

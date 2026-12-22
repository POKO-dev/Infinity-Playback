/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import chromahub.rhythm.app.BuildConfig
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySectionCard
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import coil.compose.AsyncImage
import coil.request.ImageRequest

private const val POKO_PROFILE_URL = "https://github.com/POKO-dev"
private const val POKO_AVATAR_URL = "https://github.com/POKO-dev.png"
private const val INFINITY_REPO_URL = "https://github.com/POKO-dev/Infinity-Playback"
private const val INFINITY_ISSUES_URL = "https://github.com/POKO-dev/Infinity-Playback/issues"
private const val RHYTHM_REPO_URL = "https://github.com/cromaguy/Rhythm"
private const val MOCHY_REPO_URL = "https://github.com/realidkroo/Mochy-Music"

/**
 * Pure Infinity UI About screen showcasing Infinity Playback, main developer POKO-dev
 * with GitHub avatar, and clean GPL-3.0 credits for original Rhythm & Mochy Music.
 */
@Composable
fun AboutScreen(
    onBackClick: () -> Unit,
    onNavigateToUpdates: (() -> Unit)? = null,
    onNavigateTo: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = InfinityTokens.palette()

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            depth = 240.dp,
            peakAlpha = 0.22f,
        )

        CollapsibleHeaderScreen(
            title = "About",
            showBackButton = true,
            onBackClick = onBackClick,
        ) { modifier ->
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 32.dp + LocalMiniPlayerPadding.current.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Brand Card
                item {
                    InfinitySurface(
                        variant = InfinitySurfaceVariant.CARD,
                        shape = RoundedCornerShape(24.dp),
                        strongBorder = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(RoundedCornerShape(InfinityTokens.RadiusCard))
                                    .background(Color.White)
                                    .border(BorderStroke(1.dp, palette.borderStrong), RoundedCornerShape(InfinityTokens.RadiusCard)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_launcher_foreground),
                                    contentDescription = "Infinity Playback",
                                    modifier = Modifier.size(68.dp),
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Infinity Playback",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.foreground,
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.14f), CircleShape)
                                    .border(BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.35f)), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent,
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Obsidian glass music player crafted for local libraries & hi-res audio",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedForeground,
                                textAlign = TextAlign.Center,
                            )

                            if (onNavigateToUpdates != null) {
                                Spacer(modifier = Modifier.height(18.dp))
                                InfinityPillButton(
                                    onClick = {
                                        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                        onNavigateToUpdates()
                                    },
                                    tone = InfinityButtonTone.ACCENT,
                                    size = InfinityButtonSize.MD,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("system_update", filled = true),
                                        contentDescription = null,
                                        tint = palette.onPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Check for Updates",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Developer Card
                item {
                    InfinitySectionCard(
                        title = "Developer",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
                                .clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    openUrl(POKO_PROFILE_URL)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(POKO_AVATAR_URL)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "POKO-dev avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(palette.fillControl)
                                    .border(BorderStroke(1.dp, palette.borderStrong), CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "POKO-dev",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = "Lead Developer & Creator of Infinity Playback",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                            Icon(
                                imageVector = MaterialSymbolIcon("open_in_new"),
                                contentDescription = null,
                                tint = palette.mutedForeground,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InfinityPillButton(
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    openUrl(INFINITY_REPO_URL)
                                },
                                tone = InfinityButtonTone.SURFACE,
                                size = InfinityButtonSize.SM,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "Source Code",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                            }
                            InfinityPillButton(
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    openUrl(INFINITY_ISSUES_URL)
                                },
                                tone = InfinityButtonTone.SURFACE,
                                size = InfinityButtonSize.SM,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "Report Issue",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                            }
                        }
                    }
                }

                // Original Project & GPL-3.0 Credits
                item {
                    InfinitySectionCard(
                        title = "Credits & License",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        AboutLinkRow(
                            icon = MaterialSymbolIcon("music_note", filled = true),
                            title = "Rhythm",
                            subtitle = "Original codebase by Anjishnu Nandi (cromaguy)",
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                openUrl(RHYTHM_REPO_URL)
                            },
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(palette.borderSubtle),
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        AboutLinkRow(
                            icon = MaterialSymbolIcon("graphic_eq", filled = true),
                            title = "Mochy Music",
                            subtitle = "Lyrics depth blur & Freeverb DSP reference by realidkroo",
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                openUrl(MOCHY_REPO_URL)
                            },
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(palette.borderSubtle),
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        AboutLinkRow(
                            icon = MaterialSymbolIcon("gavel", filled = true),
                            title = "GNU General Public License v3.0",
                            subtitle = "Free and open-source software under GPL-3.0-or-later",
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                openUrl("https://www.gnu.org/licenses/gpl-3.0.en.html")
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: MaterialSymbolIcon,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = InfinityTokens.palette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InfinityIconBadge(
            icon = icon,
            size = 36.dp,
            iconSize = 18.dp,
            tint = palette.foreground,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.foreground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedForeground,
            )
        }
        Icon(
            imageVector = MaterialSymbolIcon("open_in_new"),
            contentDescription = null,
            tint = palette.mutedForeground,
            modifier = Modifier.size(16.dp),
        )
    }
}

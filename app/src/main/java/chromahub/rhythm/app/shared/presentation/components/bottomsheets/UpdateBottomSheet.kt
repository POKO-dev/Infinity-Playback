/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.bottomsheets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.ApplyOxytocinDialogWindowBlur
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.screens.settings.ChangelogHighlightCard
import chromahub.rhythm.app.shared.presentation.screens.settings.parseOxytocinChangelog
import chromahub.rhythm.app.shared.presentation.viewmodel.AppUpdaterViewModel

/**
 * Pure Oxytocin flagship update popup (zero Rhythm logo/buttons, zero eyebrow pills, zero release date).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateBottomSheet(
    updaterViewModel: AppUpdaterViewModel,
    onDismiss: () -> Unit,
    onUpdateClick: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val palette = InfinityTokens.palette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val latestVersion by updaterViewModel.latestVersion.collectAsState()
    val downloadProgress by updaterViewModel.downloadProgress.collectAsState()
    val isDownloading by updaterViewModel.isDownloading.collectAsState()
    val downloadedFile by updaterViewModel.downloadedFile.collectAsState()
    val error by updaterViewModel.error.collectAsState()
    var showBuild by remember { mutableStateOf(false) }

    val animatedProgress by animateFloatAsState(
        targetValue = (downloadProgress / 100f).coerceIn(0f, 1f),
        animationSpec = InfinityMotion.tactileSpring(),
        label = "update_sheet_progress",
    )

    val highlights = remember(latestVersion?.whatsNew) {
        parseOxytocinChangelog(latestVersion?.whatsNew.orEmpty())
    }

    val useWindowBlur = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (useWindowBlur) {
            palette.fillSheet.copy(alpha = if (palette.isDark) 0.78f else 0.88f)
        } else {
            palette.fallbackSheet
        },
        scrimColor = Color.Black.copy(alpha = if (useWindowBlur) 0.36f else 0.56f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            ApplyOxytocinDialogWindowBlur(blurBehindRadius = 28.dp, backgroundBlurRadius = 32.dp, dimAmount = 0.36f)
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(palette.foreground.copy(alpha = 0.22f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
        ) {
            // Open flagship header (NO eyebrow pill, NO release date, NO rhythm_logo)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OxytocinCatEmptyBadge(
                    mood = when {
                        isDownloading -> OxytocinCatMood.BOX
                        downloadedFile != null -> OxytocinCatMood.SPARKLE
                        else -> OxytocinCatMood.SPARKLE
                    },
                    size = 96.dp,
                    alwaysShow = true,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (downloadedFile != null) "Ready to update" else "New Oxytocin update",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = palette.foreground,
                    textAlign = TextAlign.Center,
                )

                latestVersion?.let { version ->
                    val verSrc = remember { MutableInteractionSource() }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(interactionSource = verSrc, indication = null) {
                                showBuild = !showBuild
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                            }
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                    ) {
                        OxytocinBlurAnimatedText(
                            text = if (showBuild && version.versionCode > 0) {
                                "Build ${version.versionCode}"
                            } else {
                                "Version ${version.versionName}"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.mutedForeground,
                        )
                    }
                    if (version.apkSize > 0) {
                        Text(
                            text = updaterViewModel.getReadableFileSize(version.apkSize),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.mutedForeground.copy(alpha = 0.72f),
                        )
                    }
                }

                if (!error.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (highlights.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = highlights,
                        key = { "${it.title}_${it.iconName}" },
                    ) { entry ->
                        ChangelogHighlightCard(entry = entry)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (isDownloading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.foreground.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfinityPillButton(
                    onClick = {
                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                        onDismiss()
                    },
                    tone = InfinityButtonTone.SURFACE,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.weight(0.85f),
                ) {
                    Text(
                        text = "Later",
                        fontWeight = FontWeight.SemiBold,
                        color = palette.foreground,
                    )
                }

                InfinityPillButton(
                    onClick = {
                        when {
                            downloadedFile != null -> {
                                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                updaterViewModel.installDownloadedApk()
                            }
                            !isDownloading -> {
                                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                updaterViewModel.downloadUpdate()
                                onUpdateClick(false)
                            }
                        }
                    },
                    enabled = !isDownloading || downloadedFile != null,
                    tone = InfinityButtonTone.ACCENT,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.weight(1.35f),
                ) {
                    if (!isDownloading) {
                        Icon(
                            imageVector = MaterialSymbolIcon(
                                if (downloadedFile != null) "install_mobile" else "download",
                                filled = true,
                            ),
                            contentDescription = null,
                            tint = palette.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when {
                            downloadedFile != null -> "Install Update"
                            isDownloading -> "Downloading ${downloadProgress.toInt()}%"
                            else -> "Update Now"
                        },
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onPrimary,
                    )
                }
            }
        }
    }
}

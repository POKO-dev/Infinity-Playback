/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.MediaScanMode
import chromahub.rhythm.app.features.local.presentation.screens.onboarding.PermissionScreenState
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySectionCard
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.util.StoragePathUtils

/**
 * Minimal single-screen first-launch setup for Oxytocin.
 * Shows only music folder selection, audio filters, permission check, "Start Listening",
 * and a quiet link to the optional extended setup wizard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OxytocinQuickSetupScreen(
    appSettings: AppSettings,
    musicViewModel: MusicViewModel,
    permissionScreenState: PermissionScreenState,
    onExtendedSetup: () -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = InfinityTokens.palette()

    val whitelistedFolders by appSettings.whitelistedFolders.collectAsState()
    val filterNonMusicAudio by appSettings.filterNonMusicAudio.collectAsState()
    val filterLossyAudio by appSettings.filterLossyAudio.collectAsState()

    val commonFolders = remember(context) {
        StoragePathUtils.getCommonMediaFolders(context)
    }
    val allDisplayedFolders = remember(commonFolders, whitelistedFolders) {
        (commonFolders + whitelistedFolders).distinct().sorted()
    }

    val scope = rememberCoroutineScope()

    fun hasAudioPermissionNow(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    var localAudioGranted by remember(permissionScreenState) {
        mutableStateOf(
            permissionScreenState == PermissionScreenState.PermissionsGranted || hasAudioPermissionNow()
        )
    }
    var finishAfterPermission by remember { mutableStateOf(false) }
    val permissionsGranted = localAudioGranted

    val audioPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            results[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            results[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        } || hasAudioPermissionNow()
        localAudioGranted = audioGranted
        if (audioGranted) {
            if (finishAfterPermission) {
                finishAfterPermission = false
                appSettings.requestFullMediaRescanOnNextLaunch(reason = "quick_setup_permission_granted")
                musicViewModel.refreshLibrary(showMediaScanLoader = false)
                onFinish()
            }
        } else {
            finishAfterPermission = false
            Toast.makeText(context, "Audio access is needed to find your music.", Toast.LENGTH_SHORT).show()
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val resolvedPath = runCatching {
                StoragePathUtils.getPathFromTreeUri(context, treeUri)
            }.getOrNull() ?: treeUri.path?.substringAfter("primary:", "")
                ?.takeIf { it.isNotBlank() }
                ?.let { "/storage/emulated/0/$it" }

            if (!resolvedPath.isNullOrBlank()) {
                appSettings.addFolderToWhitelist(resolvedPath)
                appSettings.setMediaScanMode(MediaScanMode.WHITELIST)
                appSettings.requestFullMediaRescanOnNextLaunch(reason = "quick_setup_folder_added")
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        val dir = File(resolvedPath)
                        if (dir.exists() && dir.isDirectory) {
                            val paths = dir.walkTopDown()
                                .filter { it.isFile }
                                .map { it.absolutePath }
                                .take(250)
                                .toList()
                                .toTypedArray()
                            if (paths.isNotEmpty()) {
                                MediaScannerConnection.scanFile(context, paths, null, null)
                            }
                        }
                    }
                }
                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            depth = 280.dp,
            peakAlpha = 0.26f,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "Oxytocin",
                    modifier = Modifier.size(62.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Welcome to Oxytocin",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                color = palette.foreground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pick your music folders and start listening.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedForeground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Permission quick card (shown until audio access is granted)
            if (!permissionsGranted) {
                InfinitySectionCard(
                    title = "Music Access",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("folder_open", filled = true),
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Allow access so Oxytocin can scan and play songs stored on your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedForeground,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    InfinityPillButton(
                        onClick = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            finishAfterPermission = false
                            permissionLauncher.launch(audioPermissions)
                        },
                        tone = InfinityButtonTone.SURFACE,
                        size = InfinityButtonSize.SM,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Grant Audio Access",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.foreground,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Music Folders card
            InfinitySectionCard(
                title = "Music Folders",
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (whitelistedFolders.isEmpty()) {
                        "Scanning all music folders by default, or tap folders below to pick only what you want."
                    } else {
                        "Scanning ${whitelistedFolders.size} selected folder${if (whitelistedFolders.size == 1) "" else "s"}."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedForeground,
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    allDisplayedFolders.forEach { folder ->
                        val selected = whitelistedFolders.contains(folder)
                        val label = folder.substringAfterLast('/').ifBlank { folder }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) palette.accent.copy(alpha = 0.22f) else palette.fillControl,
                                    CircleShape,
                                )
                                .clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    val willBeEmpty = selected && whitelistedFolders.size <= 1
                                    if (selected) {
                                        appSettings.removeFolderFromWhitelist(folder)
                                    } else {
                                        appSettings.addFolderToWhitelist(folder)
                                    }
                                    appSettings.setMediaScanMode(
                                        if (willBeEmpty) MediaScanMode.BLACKLIST else MediaScanMode.WHITELIST,
                                    )
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon(if (selected) "check" else "folder", filled = selected),
                                contentDescription = null,
                                tint = if (selected) palette.accent else palette.mutedForeground,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) palette.accent else palette.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.fillControl, CircleShape)
                            .clickable {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                runCatching { folderPickerLauncher.launch(null) }
                            }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("create_new_folder"),
                            contentDescription = null,
                            tint = palette.foreground,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add Folder",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.foreground,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Smart Audio Filters card
            InfinitySectionCard(
                title = "Audio Filters",
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Filter Non-Music Audio",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.foreground,
                        )
                        Text(
                            text = "Auto-hide WhatsApp audio, voice notes, call recordings, and short clips",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedForeground,
                        )
                    }
                    InfinitySwitch(
                        checked = filterNonMusicAudio,
                        onCheckedChange = {
                            appSettings.setFilterNonMusicAudio(it)
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(palette.dividerHairline),
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lossless Only (Hide Lossy)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.foreground,
                        )
                        Text(
                            text = "Skip MP3, AAC, Ogg, and Opus files in favor of FLAC, ALAC, WAV, DSD, and Atmos",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedForeground,
                        )
                    }
                    InfinitySwitch(
                        checked = filterLossyAudio,
                        onCheckedChange = {
                            appSettings.setFilterLossyAudio(it)
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            InfinityPillButton(
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                    if (hasAudioPermissionNow()) {
                        localAudioGranted = true
                        appSettings.requestFullMediaRescanOnNextLaunch(reason = "quick_setup_start_listening")
                        musicViewModel.refreshLibrary(showMediaScanLoader = false)
                        onFinish()
                    } else {
                        finishAfterPermission = true
                        permissionLauncher.launch(audioPermissions)
                    }
                },
                tone = InfinityButtonTone.ACCENT,
                size = InfinityButtonSize.LG,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Start Listening",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.onPrimary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Extended Setup",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = palette.mutedForeground,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                        onExtendedSetup()
                    }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityDialogContainer
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton

@Composable
fun CustomizePlaylistImageDialog(
    playlistName: String,
    onDismiss: () -> Unit,
    onSelectImage: () -> Unit,
    onResetImage: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        InfinityDialogContainer {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = RhythmIcons.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = stringResource(R.string.customizeplaylistimage_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.customizeplaylistimage_body_format, playlistName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityPillButton(
                    onClick = {
                        onSelectImage()
                        onDismiss()
                    },
                    tone = InfinityButtonTone.ACCENT,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = RhythmIcons.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(stringResource(R.string.customizeartistimage_choose_image))
                }
                InfinityPillButton(
                    onClick = {
                        onResetImage()
                        onDismiss()
                    },
                    tone = InfinityButtonTone.DANGER,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = RhythmIcons.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(stringResource(R.string.customizeartistimage_reset_to_default))
                }
                InfinityPillButton(
                    onClick = onDismiss,
                    tone = InfinityButtonTone.SURFACE,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        }
    }
}

/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.dialogs

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityDialogContainer
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import chromahub.rhythm.app.R
import androidx.compose.ui.res.stringResource

@Composable
fun SwitchModeDialog(
    targetMode: String, // "LOCAL" or "STREAMING"
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = if (targetMode == "STREAMING") {
        stringResource(R.string.dialog_switch_to_go)
    } else {
        stringResource(R.string.dialog_switch_to_local)
    }
    val text = if (targetMode == "STREAMING") {
        stringResource(R.string.dialog_switch_to_go_desc)
    } else {
        stringResource(R.string.dialog_switch_to_local_desc)
    }

    Dialog(onDismissRequest = onDismissRequest) {
        InfinityDialogContainer(modifier = modifier) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (targetMode == "STREAMING") MaterialSymbolIcon("cloud", filled = true) else RhythmIcons.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityPillButton(
                    onClick = onConfirm,
                    tone = InfinityButtonTone.ACCENT,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (targetMode == "STREAMING") MaterialSymbolIcon("cloud", filled = true) else RhythmIcons.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(stringResource(R.string.switchmodedialog_switch_play))
                }
                InfinityPillButton(
                    onClick = onDismissRequest,
                    tone = InfinityButtonTone.SURFACE,
                    size = InfinityButtonSize.LG,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = RhythmIcons.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(stringResource(R.string.ui_cancel))
                }
            }
        }
    }
}

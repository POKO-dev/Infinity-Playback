/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package chromahub.rhythm.app.shared.presentation.components.bottomsheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.infrastructure.audio.InfinityReverbConfig
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityColors
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySectionCard
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySlider
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class SpacePreset(
    val id: String,
    val label: String,
    val speed: Float,
    val pitch: Float,
    val tapeLink: Boolean,
    val reverb: InfinityReverbConfig,
)

private val SPACE_PRESETS = listOf(
    SpacePreset(
        id = "normal",
        label = "Normal",
        speed = 1.0f,
        pitch = 1.0f,
        tapeLink = false,
        reverb = InfinityReverbConfig(enabled = false, lowPassCutoffHz = 20000f),
    ),
    SpacePreset(
        id = "slowed_reverb",
        label = "Slowed + Reverb",
        speed = 0.85f,
        pitch = 0.85f,
        tapeLink = true,
        reverb = InfinityReverbConfig(
            enabled = true,
            mix = 0.42f,
            roomSize = 0.72f,
            decay = 0.68f,
            damping = 0.45f,
            stereoWidth = 0.90f,
            preDelayMs = 16f,
            lowPassCutoffHz = 14000f,
        ),
    ),
    SpacePreset(
        id = "late_night_hall",
        label = "Late Night Hall",
        speed = 0.90f,
        pitch = 0.90f,
        tapeLink = true,
        reverb = InfinityReverbConfig(
            enabled = true,
            mix = 0.36f,
            roomSize = 0.80f,
            decay = 0.74f,
            damping = 0.58f,
            stereoWidth = 0.95f,
            preDelayMs = 22f,
            lowPassCutoffHz = 11000f,
        ),
    ),
    SpacePreset(
        id = "dreamy_tape",
        label = "Dreamy Tape",
        speed = 0.82f,
        pitch = 0.80f,
        tapeLink = false,
        reverb = InfinityReverbConfig(
            enabled = true,
            mix = 0.48f,
            roomSize = 0.68f,
            decay = 0.72f,
            damping = 0.65f,
            stereoWidth = 0.85f,
            preDelayMs = 18f,
            lowPassCutoffHz = 7500f,
        ),
    ),
    SpacePreset(
        id = "cathedral",
        label = "Cathedral",
        speed = 0.88f,
        pitch = 0.88f,
        tapeLink = true,
        reverb = InfinityReverbConfig(
            enabled = true,
            mix = 0.54f,
            roomSize = 0.92f,
            decay = 0.88f,
            damping = 0.35f,
            stereoWidth = 1.00f,
            preDelayMs = 32f,
            lowPassCutoffHz = 16000f,
        ),
    ),
    SpacePreset(
        id = "muffled",
        label = "Muffled / Underwater",
        speed = 0.86f,
        pitch = 0.86f,
        tapeLink = true,
        reverb = InfinityReverbConfig(
            enabled = true,
            mix = 0.38f,
            roomSize = 0.62f,
            decay = 0.60f,
            damping = 0.82f,
            stereoWidth = 0.70f,
            preDelayMs = 10f,
            lowPassCutoffHz = 1600f,
        ),
    ),
    SpacePreset(
        id = "nightcore",
        label = "Nightcore",
        speed = 1.25f,
        pitch = 1.25f,
        tapeLink = true,
        reverb = InfinityReverbConfig(
            enabled = true,
            mix = 0.12f,
            roomSize = 0.35f,
            decay = 0.30f,
            damping = 0.40f,
            stereoWidth = 0.80f,
            preDelayMs = 8f,
            lowPassCutoffHz = 20000f,
        ),
    ),
)

private const val LPF_MIN_HZ = 600f
private const val LPF_MAX_HZ = 20_000f

private fun hzToLogPos(hz: Float): Float {
    val clamped = hz.coerceIn(LPF_MIN_HZ, LPF_MAX_HZ)
    return (ln(clamped / LPF_MIN_HZ) / ln(LPF_MAX_HZ / LPF_MIN_HZ)).coerceIn(0f, 1f)
}

private fun logPosToHz(pos: Float): Float {
    val clamped = pos.coerceIn(0f, 1f)
    return (LPF_MIN_HZ * exp(clamped * ln(LPF_MAX_HZ / LPF_MIN_HZ))).coerceIn(LPF_MIN_HZ, LPF_MAX_HZ)
}

private fun formatCutoffLabel(hz: Float): String {
    if (hz >= 19_500f) return "Off"
    return if (hz >= 1000f) {
        String.format(Locale.US, "%.1f kHz", hz / 1000f)
    } else {
        "${hz.roundToInt()} Hz"
    }
}

private fun formatCleanMultiplier(value: Float): String {
    val formatted = String.format(Locale.US, "%.3f", value)
    return "${formatted.dropLastWhile { it == '0' }.dropLastWhile { it == '.' }}x"
}

private fun formatPercent(value: Float): String = "${(value.coerceIn(0f, 1f) * 100f).roundToInt()}%"

/**
 * Pure Infinity UI "Speed, Pitch & Space" sheet pairing vinyl/tape-linked tempo controls
 * with live stereo Freeverb + lo-fi low-pass tuning and one-tap slowed+reverb presets.
 */
@Composable
fun PlaybackSpeedAndPitchBottomSheet(
    currentSpeed: Float,
    currentPitch: Float,
    syncEnabled: Boolean = false,
    onSyncChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (speed: Float, pitch: Float) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val palette = InfinityTokens.palette()
    val appSettings = remember(context) { AppSettings.getInstance(context) }

    val reverbConfig by appSettings.infinityReverbConfig.collectAsState()
    val activePresetId by appSettings.infinityReverbPresetId.collectAsState()

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    val minVal = 0.25f
    val maxVal = 3.0f

    var selectedSpeed by remember { mutableFloatStateOf(currentSpeed.coerceIn(minVal, maxVal)) }
    var selectedPitch by remember { mutableFloatStateOf(currentPitch.coerceIn(minVal, maxVal)) }
    var tapeLink by remember(syncEnabled) { mutableStateOf(syncEnabled) }

    fun roundThree(v: Float): Float = (Math.round(v.toDouble() * 1000.0) / 1000.0).toFloat()

    fun adjustSpeed(delta: Float) {
        val next = roundThree((selectedSpeed + delta).coerceIn(minVal, maxVal))
        selectedSpeed = next
        if (tapeLink) selectedPitch = next
    }

    fun adjustPitch(delta: Float) {
        val next = roundThree((selectedPitch + delta).coerceIn(minVal, maxVal))
        selectedPitch = next
        if (tapeLink) selectedSpeed = next
    }

    fun updateReverbLive(transform: (InfinityReverbConfig) -> InfinityReverbConfig) {
        appSettings.setInfinityReverbConfig(transform(reverbConfig), presetId = "custom")
    }

    fun applyPreset(preset: SpacePreset) {
        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
        selectedSpeed = preset.speed
        selectedPitch = preset.pitch
        tapeLink = preset.tapeLink
        onSyncChange(preset.tapeLink)
        appSettings.setInfinityReverbConfig(preset.reverb, presetId = preset.id)
    }

    fun dismissAndSave(speed: Float, pitch: Float) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onSave(speed, pitch)
            onDismiss()
        }
    }

    val isSpeedModified = abs(selectedSpeed - 1.0f) > 0.001f
    val isPitchModified = abs(selectedPitch - 1.0f) > 0.001f

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.WIDE_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(palette.foreground.copy(alpha = 0.22f)),
            )
        },
        shape = RoundedCornerShape(
            topStart = InfinityTokens.RadiusSheet,
            topEnd = InfinityTokens.RadiusSheet,
        ),
        containerColor = if (palette.isDark) InfinityColors.ObsidianSurface else InfinityColors.FrostSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val scrollState = rememberScrollState()

        Column(modifier = Modifier.fillMaxWidth()) {
            // Sheet Title Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InfinityIconBadge(
                    icon = MaterialSymbolIcon("graphic_eq", filled = true),
                    size = 38.dp,
                    iconSize = 20.dp,
                    tint = if (reverbConfig.enabled || isSpeedModified || isPitchModified) {
                        palette.accent
                    } else {
                        palette.foreground
                    },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Speed, Pitch & Space",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.foreground,
                    )
                    Text(
                        text = if (reverbConfig.enabled) {
                            "${formatCleanMultiplier(selectedSpeed)}  Reverb ${formatPercent(reverbConfig.mix)}"
                        } else {
                            "${formatCleanMultiplier(selectedSpeed)} speed  ${formatCleanMultiplier(selectedPitch)} pitch"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AdaptiveSheetScrollContainer(
                scrollState = scrollState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) { endPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(start = 16.dp, end = 16.dp + endPadding, top = 6.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 1. One-Tap Slowed & Space Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SPACE_PRESETS.forEach { preset ->
                            val isSelected = activePresetId == preset.id
                            SpacePresetChip(
                                label = preset.label,
                                selected = isSelected,
                                onClick = { applyPreset(preset) },
                            )
                        }
                    }

                    // 2. Speed & Pitch Card
                    InfinitySectionCard(
                        title = "Tempo & Pitch",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        // Tape Link row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
                                .clickable {
                                    val next = !tapeLink
                                    tapeLink = next
                                    onSyncChange(next)
                                    if (next) selectedPitch = selectedSpeed
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfinityIconBadge(
                                icon = MaterialSymbolIcon("sync_alt", filled = true),
                                size = 34.dp,
                                iconSize = 18.dp,
                                tint = if (tapeLink) palette.accent else palette.foreground,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tape Link",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = "Lock pitch with speed like vinyl slowdown",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                            InfinitySwitch(
                                checked = tapeLink,
                                onCheckedChange = { enabled ->
                                    tapeLink = enabled
                                    onSyncChange(enabled)
                                    if (enabled) selectedPitch = selectedSpeed
                                },
                            )
                        }

                        InfinitySubtleDivider()

                        // Speed Control
                        SpaceSliderBlock(
                            label = stringResource(R.string.player_speed_label),
                            valueText = formatCleanMultiplier(selectedSpeed),
                            isModified = isSpeedModified,
                            value = selectedSpeed,
                            valueRange = minVal..maxVal,
                            onValueChange = { raw ->
                                val r = roundThree(raw)
                                selectedSpeed = r
                                if (tapeLink) selectedPitch = r
                            },
                            nudgeValues = listOf(-0.05f, -0.01f, 0f, +0.01f, +0.05f),
                            onNudge = { step ->
                                if (step == 0f) {
                                    selectedSpeed = 1.0f
                                    if (tapeLink) selectedPitch = 1.0f
                                } else {
                                    adjustSpeed(step)
                                }
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                            },
                        )

                        InfinitySubtleDivider()

                        // Pitch Control
                        SpaceSliderBlock(
                            label = stringResource(R.string.player_pitch_label),
                            valueText = formatCleanMultiplier(selectedPitch),
                            isModified = isPitchModified,
                            value = selectedPitch,
                            valueRange = minVal..maxVal,
                            onValueChange = { raw ->
                                val r = roundThree(raw)
                                selectedPitch = r
                                if (tapeLink) selectedSpeed = r
                            },
                            nudgeValues = listOf(-0.05f, -0.01f, 0f, +0.01f, +0.05f),
                            onNudge = { step ->
                                if (step == 0f) {
                                    selectedPitch = 1.0f
                                    if (tapeLink) selectedSpeed = 1.0f
                                } else {
                                    adjustPitch(step)
                                }
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                            },
                        )
                    }

                    // 3. Studio Reverb & Space Card
                    InfinitySectionCard(
                        title = "Studio Reverb & Space",
                        subtitle = "Real-time stereo Freeverb room & tape filter",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
                                .clickable {
                                    updateReverbLive { it.copy(enabled = !it.enabled) }
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfinityIconBadge(
                                icon = MaterialSymbolIcon("spatial_audio_off", filled = reverbConfig.enabled),
                                size = 34.dp,
                                iconSize = 18.dp,
                                tint = if (reverbConfig.enabled) palette.accent else palette.foreground,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Reverb",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = if (reverbConfig.enabled) {
                                        "Live on PCM playback (hardware offload bypassed)"
                                    } else {
                                        "Bypassed for pure dry output"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                            InfinitySwitch(
                                checked = reverbConfig.enabled,
                                onCheckedChange = { on ->
                                    updateReverbLive { it.copy(enabled = on) }
                                },
                            )
                        }

                        AnimatedVisibility(
                            visible = reverbConfig.enabled,
                            enter = expandVertically(InfinityMotion.springSpec()) + fadeIn(InfinityMotion.baseTween()),
                            exit = shrinkVertically(InfinityMotion.springSpec()) + fadeOut(InfinityMotion.fastTween()),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                InfinitySubtleDivider()

                                ParameterSliderRow(
                                    label = "Reverb Mix",
                                    valueText = formatPercent(reverbConfig.mix),
                                    value = reverbConfig.mix,
                                    onValueChange = { v -> updateReverbLive { it.copy(mix = v) } },
                                )
                                ParameterSliderRow(
                                    label = "Room Size",
                                    valueText = formatPercent(reverbConfig.roomSize),
                                    value = reverbConfig.roomSize,
                                    onValueChange = { v -> updateReverbLive { it.copy(roomSize = v) } },
                                )
                                ParameterSliderRow(
                                    label = "Decay Tail",
                                    valueText = formatPercent(reverbConfig.decay),
                                    value = reverbConfig.decay,
                                    onValueChange = { v -> updateReverbLive { it.copy(decay = v) } },
                                )
                                ParameterSliderRow(
                                    label = "High Damping",
                                    valueText = formatPercent(reverbConfig.damping),
                                    value = reverbConfig.damping,
                                    onValueChange = { v -> updateReverbLive { it.copy(damping = v) } },
                                )
                                ParameterSliderRow(
                                    label = "Stereo Width",
                                    valueText = formatPercent(reverbConfig.stereoWidth),
                                    value = reverbConfig.stereoWidth,
                                    onValueChange = { v -> updateReverbLive { it.copy(stereoWidth = v) } },
                                )
                                ParameterSliderRow(
                                    label = "Lo-Fi Low-Pass",
                                    valueText = formatCutoffLabel(reverbConfig.lowPassCutoffHz),
                                    value = hzToLogPos(reverbConfig.lowPassCutoffHz),
                                    onValueChange = { pos ->
                                        val hz = if (pos >= 0.985f) LPF_MAX_HZ else logPosToHz(pos)
                                        updateReverbLive { it.copy(lowPassCutoffHz = hz) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isDark) InfinityColors.ObsidianSurface else InfinityColors.FrostSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InfinityPillButton(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.MEDIUM)
                            selectedSpeed = 1.0f
                            selectedPitch = 1.0f
                            tapeLink = false
                            onSyncChange(false)
                            appSettings.setInfinityReverbConfig(
                                InfinityReverbConfig(enabled = false, lowPassCutoffHz = 20000f),
                                presetId = "normal",
                            )
                        },
                        tone = InfinityButtonTone.SURFACE,
                        size = InfinityButtonSize.MD,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("restart_alt", filled = true),
                            contentDescription = null,
                            tint = palette.foreground,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset All",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.foreground,
                        )
                    }

                    InfinityPillButton(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            dismissAndSave(selectedSpeed, selectedPitch)
                        },
                        tone = InfinityButtonTone.ACCENT,
                        size = InfinityButtonSize.MD,
                        modifier = Modifier.weight(1.25f),
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Check,
                            contentDescription = null,
                            tint = palette.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = context.getString(R.string.ui_apply),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpacePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = InfinityTokens.palette()
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.fillControl,
        animationSpec = InfinityMotion.fastTween(),
        label = "space_preset_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) palette.onPrimary else palette.foreground,
        animationSpec = InfinityMotion.fastTween(),
        label = "space_preset_fg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.borderSubtle,
        animationSpec = InfinityMotion.fastTween(),
        label = "space_preset_border",
    )

    Box(
        modifier = Modifier
            .height(36.dp)
            .infinityPress(src)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(BorderStroke(1.dp, border), CircleShape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun SpaceSliderBlock(
    label: String,
    valueText: String,
    isModified: Boolean,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    nudgeValues: List<Float>,
    onNudge: (Float) -> Unit,
) {
    val palette = InfinityTokens.palette()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.foreground,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = if (isModified) palette.accent else palette.mutedForeground,
            )
        }

        InfinitySlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            nudgeValues.forEach { step ->
                val isCenter = step == 0f
                val chipLabel = when {
                    isCenter -> "1.0x"
                    step > 0f -> "+${String.format(Locale.US, "%.2f", step)}"
                    else -> String.format(Locale.US, "%.2f", step)
                }
                val src = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .infinityPress(src)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isCenter && isModified) palette.accent.copy(alpha = 0.16f)
                            else palette.foreground.copy(alpha = 0.06f),
                            RoundedCornerShape(10.dp),
                        )
                        .border(
                            BorderStroke(
                                0.75.dp,
                                if (isCenter && isModified) palette.accent.copy(alpha = 0.4f)
                                else palette.borderSubtle,
                            ),
                            RoundedCornerShape(10.dp),
                        )
                        .clickable(interactionSource = src, indication = null) { onNudge(step) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        fontWeight = if (isCenter) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isCenter && isModified) palette.accent else palette.foreground.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ParameterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val palette = InfinityTokens.palette()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.foreground,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
            )
        }
        InfinitySlider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun InfinitySubtleDivider() {
    val palette = InfinityTokens.palette()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .height(0.75.dp)
            .background(palette.borderSubtle),
    )
}

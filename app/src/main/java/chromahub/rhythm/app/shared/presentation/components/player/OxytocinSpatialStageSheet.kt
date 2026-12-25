/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Interactive OpenGL ES 3.0 3D Spatial Stage, Live 3D Acoustic Drum Kit & 3D Grand Piano Keybed.
 * Driven in real time by OxytocinAudioTelemetry (AGC raw-FFT drum transients + Constant-Q Goertzel piano).
 */

package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import chromahub.rhythm.app.infrastructure.audio.ListenerPovConfig
import chromahub.rhythm.app.infrastructure.audio.OxytocinAudioTelemetry
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.ApplyOxytocinDialogWindowBlur
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySegmentItem
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySegmentedRail
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySlider
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinAudioQualityBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.isDolbyAtmosOrSpatial
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val NOTE_NAMES_UI = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private val STUDIO_BG_COLOR = Color(0xFF0B0C11)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OxytocinSpatialStageSheet(
    qualityInfo: PlaybackQualityInfo?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = InfinityTokens.palette()
    val telemetry by OxytocinAudioTelemetry.state.collectAsState()
    val pov by OxytocinAudioTelemetry.listenerPov.collectAsState()
    val isSpatialTrack = qualityInfo?.isDolbyAtmosOrSpatial() == true || telemetry.isMultichannel

    // 0 = Signal (default technical chain), 1 = 3D Stage, 2 = Drums, 3 = Piano
    var modeIndex by rememberSaveable { mutableIntStateOf(0) }
    var camYaw by rememberSaveable { mutableFloatStateOf(-0.34f) }
    var camPitch by rememberSaveable { mutableFloatStateOf(0.46f) }
    var draggingListener by remember { mutableStateOf(false) }
    var hudProjection by remember { mutableStateOf(StageHudProjection()) }
    val glMode = (modeIndex - 1).coerceIn(0, 2)

    val modeTitle = when (modeIndex) {
        0 -> "Signal Path"
        1 -> if (isSpatialTrack) "3D Spatial Room" else "3D Soundstage"
        2 -> "Live Drum Kit"
        else -> "Live Piano"
    }
    val modeSubtitle = when (modeIndex) {
        0 -> qualityInfo?.outputDeviceName?.takeIf { it.isNotBlank() } ?: "End-to-end audio pipeline & output"
        1 -> if (isSpatialTrack) {
            "Drag studio to orbit · Drag head to move POV"
        } else {
            "Drag studio to orbit · Top active instruments only"
        }
        2 -> "3D acoustic kit · Drag to orbit"
        else -> if (telemetry.detectedChord.isNotEmpty()) {
            "C3–B5 grand keybed · Chord ${telemetry.detectedChord}"
        } else {
            "C3–B5 grand keybed · Constant-Q live tracking"
        }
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
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (qualityInfo?.isDolby == true) {
                            OxytocinIcons.DolbyDoubleD(
                                modifier = Modifier.size(width = 20.dp, height = 13.dp),
                                tint = palette.foreground,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        OxytocinBlurAnimatedText(
                            text = modeTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.foreground,
                            textAlign = TextAlign.Start,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    OxytocinBlurAnimatedText(
                        text = modeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedForeground,
                        textAlign = TextAlign.Start,
                    )
                }
                OxytocinAudioQualityBadge(qualityInfo = qualityInfo)
            }

            Spacer(modifier = Modifier.height(14.dp))

            InfinitySegmentedRail(
                items = listOf(
                    InfinitySegmentItem(0, "Signal"),
                    InfinitySegmentItem(1, "Stage"),
                    InfinitySegmentItem(2, "Drums"),
                    InfinitySegmentItem(3, "Piano"),
                ),
                selected = modeIndex,
                onSelect = {
                    modeIndex = it
                    when (it) {
                        2 -> { camYaw = -0.34f; camPitch = 0.48f }
                        3 -> { camYaw = 0f; camPitch = 0.56f }
                        else -> { camYaw = -0.34f; camPitch = 0.46f }
                    }
                    performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                },
                compact = true,
                fullWidth = true,
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (modeIndex == 0) {
                OxytocinSignalPathTab(
                    qualityInfo = qualityInfo,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val renderer = remember {
                    OxytocinGlStageRenderer { proj ->
                        view.post { hudProjection = proj }
                    }
                }
                renderer.mode = glMode
                renderer.camYaw = camYaw
                renderer.camPitch = camPitch
                renderer.isSpatialTrack = isSpatialTrack
                renderer.listenerPov = pov
                renderer.telemetry = telemetry
                renderer.draggingListener = draggingListener
                renderer.accentRgb = floatArrayOf(palette.accent.red, palette.accent.green, palette.accent.blue)

                val cornerPx = with(density) { 24.dp.toPx() }
                val glView = remember(context) {
                    OxytocinGlStageView(context, renderer, cornerPx)
                }

                DisposableEffect(lifecycleOwner, glView) {
                    OxytocinAudioTelemetry.acquireObserver()
                    val obs = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> glView.onResume()
                            Lifecycle.Event.ON_PAUSE -> glView.onPause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(obs)
                    glView.onResume()
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(obs)
                        glView.onPause()
                        OxytocinAudioTelemetry.releaseObserver()
                    }
                }

                val currentMode by rememberUpdatedState(glMode)
                val currentPov by rememberUpdatedState(pov)
                val currentHud by rememberUpdatedState(hudProjection)
                val currentYaw by rememberUpdatedState(camYaw)

                val activeDrumSummary = remember(telemetry.drumHits) {
                    val d = telemetry.drumHits
                    buildList {
                        if (d.kick > 0.30f) add("Kick")
                        if (d.snare > 0.30f) add("Snare")
                        if (d.hiHat > 0.28f) add("Hi-Hat")
                        if (d.highTom > 0.32f) add("Hi Tom")
                        if (d.midTom > 0.32f) add("Mid Tom")
                        if (d.floorTom > 0.32f) add("Floor Tom")
                        if (d.crash > 0.30f) add("Crash")
                        if (d.ride > 0.30f) add("Ride")
                    }.take(3).joinToString(" · ")
                }

                val activeNotesText = remember(telemetry.pianoKeys) {
                    val keys = telemetry.pianoKeys
                    keys.indices
                        .filter { keys[it] > 0.24f }
                        .sortedByDescending { keys[it] }
                        .take(4)
                        .sorted()
                        .joinToString(" · ") { idx ->
                            val oct = 3 + idx / 12
                            "${NOTE_NAMES_UI[idx % 12]}$oct"
                        }
                }

            // Hardware-accelerated OpenGL ES 3.0 viewport (matte obsidian studio, zero wireframe cage!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(STUDIO_BG_COLOR),
            ) {
                AndroidView(
                    factory = { glView },
                    modifier = Modifier.fillMaxSize(),
                )

                // Gesture overlay: orbit studio OR drag listener head directly in Room mode
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            var lastTap = 0L
                            val hitRadiusPx = 46.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val hud = currentHud
                                val hitHead = currentMode == 0 &&
                                    hypot(down.position.x - hud.headX, down.position.y - hud.headY) <= hitRadiusPx
                                if (hitHead) {
                                    draggingListener = true
                                    performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                                }
                                var moved = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.pressed } ?: break
                                    val delta = ch.positionChange()
                                    if (!moved && (ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                        moved = true
                                    }
                                    if (!moved) continue
                                    if (hitHead) {
                                        val c = cos(currentYaw)
                                        val s = sin(currentYaw)
                                        val scale = 0.0068f
                                        val dWorldX = (delta.x * c - delta.y * s) * scale
                                        val dWorldZ = (delta.x * s + delta.y * c) * scale
                                        val cur = currentPov
                                        OxytocinAudioTelemetry.setListenerPov(
                                            cur.copy(
                                                enabled = true,
                                                x = (cur.x + dWorldX).coerceIn(-0.92f, 0.92f),
                                                z = (cur.z + dWorldZ).coerceIn(-0.92f, 0.92f),
                                            ),
                                        )
                                    } else {
                                        camYaw -= delta.x * 0.0075f
                                        camPitch = (camPitch + delta.y * 0.0065f).coerceIn(0.16f, 1.15f)
                                    }
                                    ch.consume()
                                }
                                draggingListener = false
                                if (!moved && !hitHead) {
                                    if (down.uptimeMillis - lastTap < 300L) {
                                        camYaw = if (currentMode == 2) 0f else -0.34f
                                        camPitch = if (currentMode == 2) 0.56f else 0.46f
                                        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    }
                                    lastTap = down.uptimeMillis
                                }
                            }
                        },
                )

                // Collision-avoided minimal overlay HUD per mode
                AnimatedContent(
                    targetState = glMode,
                    transitionSpec = { fadeIn(InfinityMotion.fastTween()) togetherWith fadeOut(InfinityMotion.fastTween()) },
                    label = "stage_hud_mode",
                    modifier = Modifier.fillMaxSize(),
                ) { activeMode ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (activeMode) {
                            0 -> {
                                // Place at most 5 collision-avoided minimal instrument labels
                                val placed = remember(hudProjection.labels) {
                                    val result = ArrayList<StageScreenLabel>(5)
                                    val minDx = with(density) { 74.dp.toPx() }
                                    val minDy = with(density) { 24.dp.toPx() }
                                    for (cand in hudProjection.labels.sortedByDescending { it.energy }) {
                                        if (result.size >= 5) break
                                        val collides = result.any { other ->
                                            abs(cand.x - other.x) < minDx && abs(cand.y - other.y) < minDy
                                        }
                                        if (!collides) result.add(cand)
                                    }
                                    result
                                }
                                placed.forEach { lbl ->
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    (lbl.x - with(density) { 38.dp.toPx() }).roundToInt(),
                                                    (lbl.y - with(density) { 9.dp.toPx() }).roundToInt(),
                                                )
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xB30D0E14), CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(lbl.r, lbl.g, lbl.b)),
                                            )
                                            Text(
                                                text = lbl.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = Color.White.copy(alpha = 0.88f),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            1 -> {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 12.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x990D0E14), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    OxytocinBlurAnimatedText(
                                        text = if (activeDrumSummary.isNotEmpty()) activeDrumSummary else "Listening for drum hits…",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = Color.White.copy(alpha = 0.82f),
                                        durationMs = 150,
                                    )
                                }
                            }

                            2 -> {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp),
                                ) {
                                    OxytocinBlurAnimatedText(
                                        text = if (telemetry.detectedChord.isNotEmpty()) telemetry.detectedChord else "—",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.5).sp,
                                        ),
                                        color = if (telemetry.detectedChord.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.32f),
                                        textAlign = TextAlign.Start,
                                    )
                                    Text(
                                        text = if (activeNotesText.isNotEmpty()) activeNotesText else "Waiting for harmonic notes…",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = Color.White.copy(alpha = 0.56f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Minimal corner BPM & camera reset
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val bpmText = if (telemetry.estimatedBpm >= 58f) {
                        "${telemetry.estimatedBpm.roundToInt()} BPM"
                    } else {
                        "Analyzing…"
                    }
                    val dotColor = when {
                        telemetry.bpmConfidence >= 0.40f -> Color(0xFF4ADE80)
                        telemetry.estimatedBpm >= 58f -> Color(0xFFFBBF24)
                        else -> Color.White.copy(alpha = 0.40f)
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x9912131B), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        OxytocinBlurAnimatedText(
                            text = bpmText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0x9912131B), CircleShape)
                            .clickable {
                                camYaw = if (glMode == 2) 0f else -0.34f
                                camPitch = if (glMode == 2) 0.56f else 0.46f
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("refresh"),
                            contentDescription = "Reset view",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Head rotation & live POV shift controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Head Facing",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.foreground,
                )
                Text(
                    text = "${pov.yawDeg.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = palette.accent,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            InfinitySlider(
                value = pov.yawDeg,
                onValueChange = { deg ->
                    OxytocinAudioTelemetry.setListenerPov(pov.copy(enabled = true, yawDeg = deg))
                },
                valueRange = -90f..90f,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live POV Acoustic Shift",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.foreground,
                    )
                    Text(
                        text = if (isSpatialTrack) {
                            "Real-time multichannel head-shadow & depth perspective"
                        } else {
                            "Real-time balance, crossfeed, distance warmth & width"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedForeground,
                        textAlign = TextAlign.Start,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                InfinitySwitch(
                    checked = pov.enabled,
                    onCheckedChange = { on ->
                        OxytocinAudioTelemetry.setListenerPov(pov.copy(enabled = on))
                        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                    },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            InfinityPillButton(
                onClick = {
                    camYaw = if (glMode == 2) 0f else -0.34f
                    camPitch = if (glMode == 2) 0.56f else 0.46f
                    OxytocinAudioTelemetry.setListenerPov(ListenerPovConfig(enabled = false))
                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                },
                tone = InfinityButtonTone.SURFACE,
                size = InfinityButtonSize.SM,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Reset to Center",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.foreground,
                )
            }
            }
        }
    }
}

@Composable
private fun OxytocinSignalPathTab(
    qualityInfo: PlaybackQualityInfo?,
    palette: chromahub.rhythm.app.shared.presentation.infinity.InfinityMaterialPalette,
    modifier: Modifier = Modifier,
) {
    if (qualityInfo == null) {
        InfinitySurface(
            variant = InfinitySurfaceVariant.CARD,
            shape = RoundedCornerShape(22.dp),
            modifier = modifier.padding(vertical = 12.dp),
        ) {
            Text(
                text = "Start playing a track to inspect its live signal path and output specs.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedForeground,
                modifier = Modifier.padding(20.dp),
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val srcBitrate = when {
        qualityInfo.sourceBitrateKbps >= 1000 -> String.format(java.util.Locale.US, "%.2f Mb/s", qualityInfo.sourceBitrateKbps / 1000.0)
        qualityInfo.sourceBitrateKbps > 0 -> "${qualityInfo.sourceBitrateKbps} kb/s"
        else -> "Variable"
    }
    val hwOutRate = PlaybackQualityInfo.formatSampleRate(
        qualityInfo.hardwareSampleRateHz.takeIf { it > 0 } ?: qualityInfo.decodedSampleRateHz,
    )
    val hwOutBits = "${(qualityInfo.hardwareBitDepth.takeIf { it > 0 } ?: qualityInfo.decodedBitDepth).coerceAtLeast(16)}-bit"
    val hwChannels = PlaybackQualityInfo.formatChannels(
        qualityInfo.hardwareChannelCount.takeIf { it > 0 } ?: qualityInfo.decodedChannels,
    )
    val linkTitle = when {
        qualityInfo.isBluetoothLeAudio -> "Bluetooth LE Audio"
        qualityInfo.isBluetooth -> "Bluetooth A2DP"
        qualityInfo.isBitPerfect -> "USB Direct (Bit-Perfect)"
        qualityInfo.outputDeviceType.contains("USB", ignoreCase = true) -> "USB Audio"
        qualityInfo.outputDeviceType.contains("Wired", ignoreCase = true) -> "Analog 3.5mm"
        else -> "Internal Audio Bus"
    }
    val linkCodec = when {
        qualityInfo.isBluetooth -> qualityInfo.bluetoothCodec?.takeIf { it.isNotBlank() } ?: if (qualityInfo.isBluetoothLeAudio) "LC3" else "A2DP"
        else -> "Uncompressed PCM"
    }
    val transferRate = qualityInfo.transferRateLabel.ifBlank {
        if (qualityInfo.isBluetooth) "Adaptive" else "Direct PCM"
    }
    val statusAccent = when {
        qualityInfo.isBitPerfect -> Color(0xFF4ADE80)
        qualityInfo.isResampled -> Color(0xFFFBBF24)
        qualityInfo.isBluetoothLeAudio -> palette.accent
        else -> Color(0xFF60A5FA)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Source File Card
        SignalStageCard(
            stage = "Source File",
            icon = "audio_file",
            palette = palette,
            badgeText = qualityInfo.sourceCodec.ifBlank { "PCM" },
            badgeTint = palette.accent,
        ) {
            SignalMetricGrid(
                palette = palette,
                items = listOf(
                    "Bitrate" to srcBitrate,
                    "Depth" to PlaybackQualityInfo.formatBitDepth(qualityInfo.sourceBitDepth),
                    "Rate" to PlaybackQualityInfo.formatSampleRate(qualityInfo.sourceSampleRateHz),
                    "Channels" to PlaybackQualityInfo.formatChannels(qualityInfo.sourceChannels),
                ),
            )
        }

        // 2. Processing & Engine Card
        SignalStageCard(
            stage = "Processing & Engine",
            icon = "tune",
            palette = palette,
            badgeText = if (qualityInfo.isResampled) "Resampled" else "Native",
            badgeTint = if (qualityInfo.isResampled) Color(0xFFFBBF24) else Color(0xFF4ADE80),
        ) {
            Text(
                text = qualityInfo.activeDspSummary.ifBlank { "Direct 32-bit Float Pipeline" },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.foreground,
            )
            val detail = qualityInfo.resamplingDescription
                ?: qualityInfo.decoderName.substringAfterLast('.').takeIf { it.isNotBlank() }?.let { "Decoder · $it" }
                ?: "Matching source sample rate cleanly"
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedForeground,
            )
        }

        // 3. Transport Link & Transfer Rate Card (Classic BT / BT LE Audio LC3 / USB / Wired / Speaker)
        SignalStageCard(
            stage = "Link & Transfer",
            icon = if (qualityInfo.isBluetooth) "bluetooth" else "cable",
            palette = palette,
            badgeText = linkCodec,
            badgeTint = statusAccent,
        ) {
            SignalMetricGrid(
                palette = palette,
                items = listOf(
                    "Transport" to linkTitle,
                    "Rate" to transferRate,
                    "Output" to "$hwOutBits · $hwOutRate",
                    "Layout" to hwChannels,
                ),
            )
            if (qualityInfo.isBluetoothLeAudio) {
                Text(
                    text = "Bluetooth LE Audio (LC3) compatible — lower power consumption and tighter sync latency.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedForeground,
                )
            }
        }

        // 4. Output Device & Speaker / Driver Card
        SignalStageCard(
            stage = "Output & Driver",
            icon = if (qualityInfo.isBluetooth) "headphones" else "speaker",
            palette = palette,
            badgeText = if (qualityInfo.isBitPerfect) "Bit-Perfect" else "Active",
            badgeTint = statusAccent,
        ) {
            Text(
                text = qualityInfo.outputDeviceName.ifBlank { "Device Speaker" },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.foreground,
            )
            Text(
                text = qualityInfo.deviceRoleDescription.ifBlank {
                    "Receives decoded PCM audio and drives the transducer directly."
                },
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = palette.mutedForeground,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.fillControl)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "At Speaker / Driver",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedForeground,
                )
                Text(
                    text = "$hwOutBits · $hwOutRate · $transferRate",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = statusAccent,
                )
            }
        }
    }
}

@Composable
private fun SignalStageCard(
    stage: String,
    icon: String,
    palette: chromahub.rhythm.app.shared.presentation.infinity.InfinityMaterialPalette,
    badgeText: String,
    badgeTint: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.fillControl.copy(alpha = if (palette.isDark) 0.42f else 0.65f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = MaterialSymbolIcon(icon, filled = true),
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stage,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.foreground,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeTint.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = badgeTint,
                    maxLines = 1,
                )
            }
        }
        content()
    }
}

@Composable
private fun SignalMetricGrid(
    palette: chromahub.rhythm.app.shared.presentation.infinity.InfinityMaterialPalette,
    items: List<Pair<String, String>>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { (label, value) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedForeground,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.foreground,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.infrastructure.audio.ListenerPovConfig
import chromahub.rhythm.app.infrastructure.audio.OxytocinAudioTelemetry
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinAudioQualityBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.isDolbyAtmosOrSpatial
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
private data class StageZone(
    val label: String,
    val x: Float,
    val z: Float,
    val energyIndex: Int,
    val color: Color,
    val isOverhead: Boolean = false,
)

private val STEREO_ZONES = listOf(
    StageZone("Vocals", 0f, 0.72f, 0, Color(0xFFF5F7FF)),
    StageZone("Bass", -0.18f, 0.48f, 1, Color(0xFFFF8F70)),
    StageZone("Drums", 0.22f, 0.44f, 2, Color(0xFFE8C66D)),
    StageZone("Left", -0.76f, 0.34f, 3, Color(0xFF5CE0D2)),
    StageZone("Right", 0.76f, 0.34f, 4, Color(0xFF8AA2FF)),
    StageZone("Air L", -0.66f, -0.46f, 5, Color(0xFF9F86FF)),
    StageZone("Air R", 0.66f, -0.46f, 6, Color(0xFF6CD6FF)),
)

private val ATMOS_ZONES = listOf(
    StageZone("Center", 0f, 0.80f, 0, Color(0xFFF5F7FF)),
    StageZone("LFE", 0f, 0.48f, 1, Color(0xFFFF8F70)),
    StageZone("FL", -0.72f, 0.56f, 3, Color(0xFF5CE0D2)),
    StageZone("FR", 0.72f, 0.56f, 4, Color(0xFF8AA2FF)),
    StageZone("SL", -0.84f, -0.12f, 5, Color(0xFF9F86FF)),
    StageZone("SR", 0.84f, -0.12f, 6, Color(0xFF6CD6FF)),
    StageZone("Height L", -0.46f, 0.14f, 5, Color(0xFFE8C66D), isOverhead = true),
    StageZone("Height R", 0.46f, 0.14f, 6, Color(0xFFE8C66D), isOverhead = true),
)

/**
 * Interactive 3D perspective soundstage sheet.
 * Instruments/channels remain anchored where the mix placed them; the listener
 * drags their own POV avatar and adjusts head rotation with real-time spatial DSP.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OxytocinSpatialStageSheet(
    qualityInfo: PlaybackQualityInfo?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val palette = InfinityTokens.palette()
    val telemetry by OxytocinAudioTelemetry.state.collectAsState()
    val pov by OxytocinAudioTelemetry.listenerPov.collectAsState()
    val isSpatialTrack = qualityInfo?.isDolbyAtmosOrSpatial() == true || telemetry.isMultichannel

    DisposableEffect(Unit) {
        OxytocinAudioTelemetry.acquireObserver()
        onDispose {
            OxytocinAudioTelemetry.releaseObserver()
        }
    }

    var lastTickMs by remember { mutableLongStateOf(0L) }
    val zones = if (isSpatialTrack) ATMOS_ZONES else STEREO_ZONES

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.fallbackSheet,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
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
                .padding(bottom = 28.dp),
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
                        Text(
                            text = if (isSpatialTrack) "3D Spatial Stage" else "Stereo Stage",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.foreground,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isSpatialTrack) {
                            "Channel-driven stage · Drag yourself to shift perspective"
                        } else {
                            "Live stereo energy map · Drag yourself to move your POV"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedForeground,
                    )
                }
                OxytocinAudioQualityBadge(qualityInfo = qualityInfo)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Interactive 3D perspective stage canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF141826),
                                Color(0xFF0C0F17),
                            )
                        )
                    )
                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(26.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val (nx, nz) = screenToStage(pos, size.width.toFloat(), size.height.toFloat())
                            OxytocinAudioTelemetry.setListenerPov(
                                pov.copy(enabled = true, x = nx, z = nz),
                            )
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val (nx, nz) = screenToStage(change.position, size.width.toFloat(), size.height.toFloat())
                                val current = OxytocinAudioTelemetry.currentPov
                                OxytocinAudioTelemetry.setListenerPov(
                                    current.copy(enabled = true, x = nx, z = nz),
                                )
                                val now = System.currentTimeMillis()
                                if (now - lastTickMs > 90L) {
                                    lastTickMs = now
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                }
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerX = w * 0.5f
                    val floorCenterY = h * 0.58f
                    val rx = w * 0.43f
                    val ry = h * 0.34f

                    // Overhead height ring for Dolby Atmos / Surround tracks
                    if (isSpatialTrack) {
                        val heightY = h * 0.25f
                        drawOval(
                            color = Color(0xFFE8C66D).copy(alpha = 0.12f),
                            topLeft = Offset(centerX - rx * 0.72f, heightY - ry * 0.42f),
                            size = androidx.compose.ui.geometry.Size(rx * 1.44f, ry * 0.84f),
                            style = Stroke(
                                width = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                            ),
                        )
                    }

                    // Concentric acoustic floor rings
                    for (ring in listOf(1.0f, 0.70f, 0.40f)) {
                        drawOval(
                            color = Color.White.copy(alpha = if (ring == 1f) 0.14f else 0.06f),
                            topLeft = Offset(centerX - rx * ring, floorCenterY - ry * ring),
                            size = androidx.compose.ui.geometry.Size(rx * 2f * ring, ry * 2f * ring),
                            style = Stroke(width = if (ring == 1f) 1.5f else 1f),
                        )
                    }

                    // Subtle crosshairs
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(centerX, floorCenterY - ry),
                        end = Offset(centerX, floorCenterY + ry),
                        strokeWidth = 1f,
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(centerX - rx, floorCenterY),
                        end = Offset(centerX + rx, floorCenterY),
                        strokeWidth = 1f,
                    )

                    // Draw pulsing fixed instrument/channel orbs
                    zones.forEach { zone ->
                        val basePoint = stageToScreen(zone.x, zone.z, w, h)
                        val pt = if (zone.isOverhead) {
                            Offset(basePoint.x, basePoint.y - h * 0.25f)
                        } else basePoint
                        val energy = telemetry.zoneEnergies.getOrElse(zone.energyIndex) { 0f }
                        val glowRadius = (16.dp.toPx() + energy * 24.dp.toPx())
                        val coreRadius = (6.dp.toPx() + energy * 5.dp.toPx())

                        // Vertical projection tether for overhead Atmos orbs
                        if (zone.isOverhead) {
                            drawLine(
                                color = zone.color.copy(alpha = 0.18f + energy * 0.25f),
                                start = pt,
                                end = basePoint,
                                strokeWidth = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
                            )
                        }

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    zone.color.copy(alpha = 0.28f + energy * 0.35f),
                                    Color.Transparent,
                                ),
                                center = pt,
                                radius = glowRadius,
                            ),
                            radius = glowRadius,
                            center = pt,
                        )
                        drawCircle(
                            color = zone.color.copy(alpha = 0.85f + energy * 0.15f),
                            radius = coreRadius,
                            center = pt,
                        )
                    }

                    // Draw draggable Listener POV avatar & directional hearing cone
                    val listenerPt = stageToScreen(pov.x, pov.z, w, h)
                    val yawRad = ((pov.yawDeg - 90f) * PI / 180.0)
                    val coneLen = 48.dp.toPx()
                    val coneSpread = 0.44
                    val conePath = Path().apply {
                        moveTo(listenerPt.x, listenerPt.y)
                        lineTo(
                            listenerPt.x + (cos(yawRad - coneSpread) * coneLen).toFloat(),
                            listenerPt.y + (sin(yawRad - coneSpread) * coneLen).toFloat(),
                        )
                        lineTo(
                            listenerPt.x + (cos(yawRad + coneSpread) * coneLen).toFloat(),
                            listenerPt.y + (sin(yawRad + coneSpread) * coneLen).toFloat(),
                        )
                        close()
                    }
                    drawPath(
                        path = conePath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (pov.enabled) palette.accent else Color.White).copy(alpha = 0.34f),
                                Color.Transparent,
                            ),
                            center = listenerPt,
                            radius = coneLen,
                        ),
                    )
                    drawCircle(
                        color = if (pov.enabled) palette.accent else Color.White.copy(alpha = 0.72f),
                        radius = 12.dp.toPx(),
                        center = listenerPt,
                    )
                    drawCircle(
                        color = Color(0xFF0C0F17),
                        radius = 7.dp.toPx(),
                        center = listenerPt,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.6.dp.toPx(),
                        center = Offset(
                            listenerPt.x + (cos(yawRad) * 6.dp.toPx()).toFloat(),
                            listenerPt.y + (sin(yawRad) * 6.dp.toPx()).toFloat(),
                        ),
                    )
                }

                // Minimal corner legend + BPM pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "STAGE FRONT",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${telemetry.estimatedBpm.roundToInt()} BPM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact zone labels strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                zones.take(5).forEach { z ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(z.color),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = z.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.mutedForeground,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Head rotation control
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
            Slider(
                value = pov.yawDeg,
                onValueChange = { deg ->
                    OxytocinAudioTelemetry.setListenerPov(pov.copy(enabled = true, yawDeg = deg))
                },
                valueRange = -90f..90f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.foreground.copy(alpha = 0.14f),
                ),
            )

            Spacer(modifier = Modifier.height(6.dp))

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
                            "Stereo downmix/head-shadow shift (proprietary object XYZ is locked by Android Dolby decoders)"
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

            Spacer(modifier = Modifier.height(16.dp))

            InfinityPillButton(
                onClick = {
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

private fun stageToScreen(x: Float, z: Float, w: Float, h: Float): Offset {
    val cx = w * 0.5f
    val cy = h * 0.58f
    val rx = w * 0.40f
    val ry = h * 0.30f
    // Slight perspective foreshortening toward top/front of stage
    val perspScale = 1f - z * 0.14f
    return Offset(cx + x * rx * perspScale, cy - z * ry)
}

private fun screenToStage(pos: Offset, w: Float, h: Float): Pair<Float, Float> {
    val cx = w * 0.5f
    val cy = h * 0.58f
    val rx = (w * 0.40f).coerceAtLeast(1f)
    val ry = (h * 0.30f).coerceAtLeast(1f)
    var nz = ((cy - pos.y) / ry).coerceIn(-1f, 1f)
    val perspScale = (1f - nz * 0.14f).coerceAtLeast(0.6f)
    var nx = ((pos.x - cx) / (rx * perspScale)).coerceIn(-1f, 1f)
    val mag = hypot(nx, nz)
    if (mag > 0.96f) {
        nx = nx / mag * 0.96f
        nz = nz / mag * 0.96f
    }
    return nx to nz
}

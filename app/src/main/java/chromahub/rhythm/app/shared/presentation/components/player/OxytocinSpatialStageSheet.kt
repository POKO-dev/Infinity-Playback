/*
 * SPDX-FileCopyrightText: 2025-2026 realidkroo (Mochy Music)
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * 3D wireframe studio room, camera projection, and sculpted listener head adapted from
 * Mochy Music's Audio Lab Stage (`StageRoom`, `StageDrawing`, `StageScene`).
 * Instruments remain strictly locked where the song's mix places them; only the
 * listener head can be moved across the room.
 */

package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.infrastructure.audio.ListenerPovConfig
import chromahub.rhythm.app.infrastructure.audio.OxytocinAudioTelemetry
import chromahub.rhythm.app.infrastructure.audio.StageSourceVector
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySlider
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinAudioQualityBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.isDolbyAtmosOrSpatial
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val DEFAULT_CAM_YAW = -28f
private const val DEFAULT_CAM_PITCH = 24f
private const val CAMERA_DISTANCE = 3.4f
private const val HEAD_SIZE = 0.095f
private const val DEFAULT_LISTENER_Y = 0.24f

private val ROOM_EDGES = arrayOf(
    intArrayOf(0, 1), intArrayOf(1, 3), intArrayOf(3, 2), intArrayOf(2, 0),
    intArrayOf(4, 5), intArrayOf(5, 7), intArrayOf(7, 6), intArrayOf(6, 4),
    intArrayOf(0, 4), intArrayOf(1, 5), intArrayOf(2, 6), intArrayOf(3, 7),
)

private class StageProjected(val point: Offset, val depth: Float, val scale: Float)

private class StageRoomBox(val width: Float = 8f, val depth: Float = 7f, val height: Float = 4f)

private class StageMark(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val label: TextLayoutResult?,
    val level: Float,
    val color: Color,
    val isSubBox: Boolean,
    val spread: Float,
)

private class HeadPart(
    val point: Offset,
    val depth: Float,
    val radius: Float,
    val color: Color,
)

private class LastStageFrame {
    var view: StageRoomView? = null
}

private class StageRoomView(
    size: Size,
    box: StageRoomBox,
    yawDegrees: Float,
    pitchDegrees: Float,
) {
    private val unit = 1f / max(box.width, max(box.depth, box.height)) * 2f
    val halfX = box.width / 2f * unit
    val halfY = box.height / 2f * unit
    val halfZ = box.depth / 2f * unit

    private val yawCos = cos(Math.toRadians(yawDegrees.toDouble())).toFloat()
    private val yawSin = sin(Math.toRadians(yawDegrees.toDouble())).toFloat()
    private val pitchCos = cos(Math.toRadians(pitchDegrees.toDouble())).toFloat()
    private val pitchSin = sin(Math.toRadians(pitchDegrees.toDouble())).toFloat()
    private val center = Offset(size.width / 2f, size.height / 2f)

    private val focal: Float = run {
        val radius = sqrt(halfX * halfX + halfY * halfY + halfZ * halfZ)
        min(size.width, size.height) / 2f * 1.06f *
            sqrt((CAMERA_DISTANCE * CAMERA_DISTANCE - radius * radius).coerceAtLeast(0.5f)) / radius
    }

    val floorSquash = abs(pitchSin)

    fun pixels(at: StageProjected, worldSize: Float): Float = focal * worldSize / at.depth
    fun worldX(x: Float): Float = x * halfX
    fun worldY(y: Float): Float = (y - 0.5f) * 2f * halfY
    fun worldZ(z: Float): Float = z * halfZ

    fun project(x: Float, y: Float, z: Float): StageProjected =
        projectWorld(worldX(x), worldY(y), worldZ(z))

    fun projectWorld(wx: Float, wy: Float, wz: Float): StageProjected {
        val x1 = wx * yawCos + wz * yawSin
        val z1 = -wx * yawSin + wz * yawCos
        val y2 = wy * pitchCos + z1 * pitchSin
        val z2 = -wy * pitchSin + z1 * pitchCos
        val depth = (z2 + CAMERA_DISTANCE).coerceAtLeast(0.6f)
        val k = focal / depth
        return StageProjected(Offset(center.x + x1 * k, center.y - y2 * k), depth, CAMERA_DISTANCE / depth)
    }

    fun onLevel(point: Offset, y: Float): Pair<Float, Float>? {
        val planeY = worldY(y)
        val eye = toWorld(0f, 0f, -CAMERA_DISTANCE)
        val dir = toWorld((point.x - center.x) / focal, -(point.y - center.y) / focal, 1f)
        if (abs(dir[1]) < 1e-4f) return null
        val t = (planeY - eye[1]) / dir[1]
        if (t <= 0f) return null
        return (eye[0] + dir[0] * t) / halfX to (eye[2] + dir[2] * t) / halfZ
    }

    fun heightPixels(x: Float, y: Float, z: Float): Float {
        val a = project(x, y, z).point
        val b = project(x, y + 0.5f, z).point
        return max(1f, (a - b).getDistance() * 2f)
    }

    private fun toWorld(cx: Float, cy: Float, cz: Float): FloatArray {
        val y1 = cy * pitchCos - cz * pitchSin
        val z1 = cy * pitchSin + cz * pitchCos
        val wx = cx * yawCos - z1 * yawSin
        val wz = cx * yawSin + z1 * yawCos
        return floatArrayOf(wx, y1, wz)
    }
}

private fun stageSourceColor(id: String): Color = when (id) {
    "vocals", "fc" -> Color(0xFFF2D46B)
    "drums" -> Color(0xFFF2A46B)
    "instr_l", "fl" -> Color(0xFF6BBAF2)
    "instr_r", "fr" -> Color(0xFFF28BA8)
    "air", "sl", "sr", "hl", "hr" -> Color(0xFF6BD9C4)
    "sub", "lfe" -> Color(0xFFB98CF2)
    else -> Color(0xFFE5E5EA)
}

/**
 * Interactive 3D wireframe room soundstage adapted from Mochy Music's Audio Lab Stage.
 * Instruments/channels remain strictly locked where the song's mix places them.
 * Drag empty room space to orbit 360°; drag the listener head to shift your POV.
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

    var camYaw by rememberSaveable { mutableFloatStateOf(DEFAULT_CAM_YAW) }
    var camPitch by rememberSaveable { mutableFloatStateOf(DEFAULT_CAM_PITCH) }
    var listenerY by remember { mutableFloatStateOf(DEFAULT_LISTENER_Y) }
    var draggingListener by remember { mutableStateOf(false) }

    val frame = remember { LastStageFrame() }
    val roomBox = remember(isSpatialTrack) {
        if (isSpatialTrack) StageRoomBox(width = 9f, depth = 8f, height = 5f)
        else StageRoomBox(width = 8f, depth = 7f, height = 4f)
    }

    DisposableEffect(Unit) {
        OxytocinAudioTelemetry.acquireObserver()
        onDispose {
            OxytocinAudioTelemetry.releaseObserver()
        }
    }

    val liveSources = remember(telemetry.sources, isSpatialTrack) {
        if (telemetry.sources.isNotEmpty()) {
            telemetry.sources
        } else if (isSpatialTrack) {
            listOf(
                StageSourceVector("fc", "Center", 0f, 0.36f, 0.78f, 0f, 0f),
                StageSourceVector("lfe", "LFE", 0f, 0.14f, 0.48f, 0f, 0f),
                StageSourceVector("fl", "FL", -0.68f, 0.28f, 0.62f, 0f, 0f),
                StageSourceVector("fr", "FR", 0.68f, 0.28f, 0.62f, 0f, 0f),
                StageSourceVector("sl", "SL", -0.82f, 0.32f, -0.14f, 0f, 0f),
                StageSourceVector("sr", "SR", 0.82f, 0.32f, -0.14f, 0f, 0f),
                StageSourceVector("hl", "Height L", -0.44f, 0.78f, 0.12f, 0f, 0f),
                StageSourceVector("hr", "Height R", 0.44f, 0.78f, 0.12f, 0f, 0f),
            )
        } else {
            listOf(
                StageSourceVector("sub", "Sub", 0f, 0.14f, 0.42f, 0f, 0f),
                StageSourceVector("drums", "Drums", 0.10f, 0.26f, 0.48f, 0f, 0f),
                StageSourceVector("vocals", "Vocals", 0f, 0.42f, 0.66f, 0f, 0f),
                StageSourceVector("instr_l", "Left", -0.62f, 0.30f, 0.22f, 0f, 0f),
                StageSourceVector("instr_r", "Right", 0.62f, 0.30f, 0.22f, 0f, 0f),
                StageSourceVector("air", "Air", 0f, 0.66f, -0.34f, 0f, 0.36f),
            )
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember {
        TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = Color.White,
        )
    }
    val measuredLabels = remember(liveSources.map { it.id to it.label }) {
        liveSources.associate { src ->
            src.id to textMeasurer.measure(src.label, labelStyle)
        }
    }

    val currentPovState by rememberUpdatedState(pov)
    val currentListenerY by rememberUpdatedState(listenerY)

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
                        Text(
                            text = if (isSpatialTrack) "3D Spatial Room" else "3D Soundstage",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.foreground,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isSpatialTrack) {
                            "Orbit room · Drag your head only (channels locked)"
                        } else {
                            "Orbit room · Drag your head only (mix locked)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedForeground,
                    )
                }
                OxytocinAudioQualityBadge(qualityInfo = qualityInfo)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Minimalist Mochy-style 3D Wireframe Room
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(332.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF0A0A0C))
                    .border(
                        BorderStroke(0.5.dp, Color.White.copy(alpha = 0.09f)),
                        RoundedCornerShape(26.dp),
                    ),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            var lastTap = 0L
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val roomView = frame.view ?: return@awaitEachGesture
                                val curPov = currentPovState
                                val curY = currentListenerY
                                // STRICT INSTRUMENT LOCK: only the listener head is draggable.
                                val headScreen = roomView.project(curPov.x, curY, curPov.z).point
                                val hitListener = (headScreen - down.position).getDistance() <= 34.dp.toPx()
                                if (hitListener) {
                                    draggingListener = true
                                    performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                                }

                                var dragging = false
                                var lifting = false
                                var grab: Pair<Float, Float>? = null
                                var lastCentroid = Offset.Zero
                                var liftStartY = curY
                                var liftX = curPov.x
                                var liftZ = curPov.z

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break

                                    if (pressed.size >= 2 && hitListener) {
                                        val centroid = pressed.fold(Offset.Zero) { sum, c -> sum + c.position } /
                                            pressed.size.toFloat()
                                        if (!lifting) {
                                            lifting = true
                                            lastCentroid = centroid
                                            liftStartY = listenerY
                                            liftX = currentPovState.x
                                            liftZ = currentPovState.z
                                        }
                                        val pxPerUnit = roomView.heightPixels(liftX, liftStartY, liftZ)
                                        liftStartY = (liftStartY - (centroid.y - lastCentroid.y) / pxPerUnit)
                                            .coerceIn(0.08f, 0.88f)
                                        listenerY = liftStartY
                                        lastCentroid = centroid
                                        event.changes.forEach { it.consume() }
                                        continue
                                    }

                                    if (lifting) {
                                        event.changes.forEach { it.consume() }
                                        continue
                                    }

                                    val change = pressed.first()
                                    if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                        dragging = true
                                    }
                                    if (!dragging) continue

                                    if (hitListener) {
                                        val now = roomView.onLevel(change.position, listenerY)
                                        if (now != null) {
                                            val offset = grab ?: (
                                                roomView.onLevel(down.position, listenerY)?.let {
                                                    (currentPovState.x - it.first) to (currentPovState.z - it.second)
                                                } ?: (0f to 0f)
                                                ).also { grab = it }
                                            val nx = (now.first + offset.first).coerceIn(-0.95f, 0.95f)
                                            val nz = (now.second + offset.second).coerceIn(-0.95f, 0.95f)
                                            OxytocinAudioTelemetry.setListenerPov(
                                                currentPovState.copy(enabled = true, x = nx, z = nz),
                                            )
                                        }
                                    } else {
                                        val delta = change.positionChange()
                                        camYaw = (camYaw - delta.x * 0.35f).let {
                                            if (it > 180f) it - 360f else if (it < -180f) it + 360f else it
                                        }
                                        camPitch = (camPitch + delta.y * 0.30f).coerceIn(4f, 88f)
                                    }
                                    change.consume()
                                }

                                draggingListener = false
                                if (!dragging && !lifting && !hitListener) {
                                    if (down.uptimeMillis - lastTap < 320L) {
                                        camYaw = DEFAULT_CAM_YAW
                                        camPitch = DEFAULT_CAM_PITCH
                                        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    }
                                    lastTap = down.uptimeMillis
                                }
                            }
                        },
                ) {
                    val roomView = StageRoomView(size, roomBox, camYaw, camPitch)
                    frame.view = roomView

                    val marks = liveSources.map { src ->
                        StageMark(
                            id = src.id,
                            x = src.x.coerceIn(-1f, 1f),
                            y = src.y.coerceIn(0f, 1f),
                            z = src.z.coerceIn(-1f, 1f),
                            label = measuredLabels[src.id],
                            level = sqrt(src.energy.coerceIn(0f, 1f)),
                            color = stageSourceColor(src.id),
                            isSubBox = src.id == "sub" || src.id == "lfe",
                            spread = if (src.id == "air") src.spread.coerceIn(0f, 0.55f) else 0f,
                        )
                    }
                    drawMochyStage(
                        view = roomView,
                        marks = marks,
                        listener = pov,
                        listenerY = listenerY,
                        selectedListener = draggingListener || pov.enabled,
                    )
                }

                // Minimal corner badge + BPM pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isSpatialTrack) "3D ROOM · ATMOS" else "3D ROOM · LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val bpmText = if (telemetry.estimatedBpm >= 58f) {
                        "${telemetry.estimatedBpm.roundToInt()} BPM"
                    } else {
                        "Analyzing…"
                    }
                    val dotColor = when {
                        telemetry.bpmConfidence >= 0.40f -> Color(0xFF4ADE80)
                        telemetry.estimatedBpm >= 58f -> Color(0xFFFBBF24)
                        else -> Color.White.copy(alpha = 0.42f)
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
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
                        Text(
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
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                            .clickable {
                                camYaw = DEFAULT_CAM_YAW
                                camPitch = DEFAULT_CAM_PITCH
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

                Text(
                    text = "Drag room to orbit · Drag head to move POV · 2 fingers to lift",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color.White.copy(alpha = 0.42f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Head rotation control using pure Oxytocin InfinitySlider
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
                            "Head-shadow perspective shift (object XYZ stays locked by decoder)"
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
                    listenerY = DEFAULT_LISTENER_Y
                    camYaw = DEFAULT_CAM_YAW
                    camPitch = DEFAULT_CAM_PITCH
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

private fun DrawScope.drawMochyStage(
    view: StageRoomView,
    marks: List<StageMark>,
    listener: ListenerPovConfig,
    listenerY: Float,
    selectedListener: Boolean,
) {
    drawRoomBox(view)
    if (selectedListener) {
        drawFloorGuides(view, listener.x, listener.z, Color.White)
    }
    drawHeadFacingCone(view, listener)

    val headDepth = view.project(listener.x, listenerY, listener.z).depth
    val ordered = marks.sortedByDescending { view.project(it.x, it.y, it.z).depth }
    var headDrawn = false
    for (mark in ordered) {
        if (!headDrawn && view.project(mark.x, mark.y, mark.z).depth < headDepth) {
            drawListenerHead(view, listener, listenerY, selectedListener)
            headDrawn = true
        }
        drawSourceMark(view, mark)
    }
    if (!headDrawn) {
        drawListenerHead(view, listener, listenerY, selectedListener)
    }
}

private fun DrawScope.drawRoomBox(view: StageRoomView) {
    val gridColor = Color.White.copy(alpha = 0.06f)
    for (i in 0..4) {
        val t = -1f + i * 0.5f
        drawLine(gridColor, view.project(t, 0f, -1f).point, view.project(t, 0f, 1f).point, 1.dp.toPx())
        drawLine(gridColor, view.project(-1f, 0f, t).point, view.project(1f, 0f, t).point, 1.dp.toPx())
    }
    val corners = Array(8) { i ->
        view.project(
            if (i and 1 == 0) -1f else 1f,
            if (i and 4 == 0) 0f else 1f,
            if (i and 2 == 0) -1f else 1f,
        )
    }
    val farthest = corners.maxOf { it.depth }
    for ((a, b) in ROOM_EDGES) {
        val isBack = corners[a].depth == farthest || corners[b].depth == farthest
        val alpha = if (isBack) 0.16f else 0.34f
        drawLine(Color.White.copy(alpha = alpha), corners[a].point, corners[b].point, 1.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawFloorGuides(view: StageRoomView, x: Float, z: Float, color: Color) {
    val lineColor = color.copy(alpha = 0.22f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
    drawLine(lineColor, view.project(-1f, 0f, z).point, view.project(1f, 0f, z).point, 1.dp.toPx(), pathEffect = dash)
    drawLine(lineColor, view.project(x, 0f, -1f).point, view.project(x, 0f, 1f).point, 1.dp.toPx(), pathEffect = dash)
}

private fun DrawScope.drawHeadFacingCone(view: StageRoomView, listener: ListenerPovConfig) {
    val base = Math.toRadians(listener.yawDeg.toDouble())
    val reach = 0.56f
    val path = Path()
    val start = view.projectWorld(view.worldX(listener.x), view.worldY(0f), view.worldZ(listener.z)).point
    path.moveTo(start.x, start.y)
    for (step in -4..4) {
        val angle = base + Math.toRadians(step * 6.0)
        val wx = view.worldX(listener.x) + sin(angle).toFloat() * reach
        val wz = view.worldZ(listener.z) + cos(angle).toFloat() * reach
        val p = view.projectWorld(wx, view.worldY(0f), wz).point
        path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = if (listener.enabled) 0.16f else 0.08f), Color.Transparent),
            center = start,
            radius = view.pixels(view.project(listener.x, 0f, listener.z), reach) + 1f,
        ),
    )
}

private fun DrawScope.drawSourceStem(
    view: StageRoomView,
    x: Float,
    y: Float,
    z: Float,
    color: Color,
    alpha: Float,
) {
    val top = view.project(x, y, z)
    val floor = view.project(x, 0f, z)
    val rx = 8.dp.toPx() * floor.scale
    val ry = rx * (0.2f + 0.7f * view.floorSquash)
    drawOval(
        color = color.copy(alpha = 0.22f * alpha),
        topLeft = Offset(floor.point.x - rx, floor.point.y - ry),
        size = Size(rx * 2f, ry * 2f),
    )
    drawLine(
        color = color.copy(alpha = 0.34f * alpha),
        start = floor.point,
        end = top.point,
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
    )
}

private fun DrawScope.drawSourceMark(view: StageRoomView, mark: StageMark) {
    val p = view.project(mark.x, mark.y, mark.z)
    drawSourceStem(view, mark.x, mark.y, mark.z, mark.color, 1f)

    if (mark.spread > 0f) {
        val left = view.project((mark.x - mark.spread).coerceIn(-1f, 1f), mark.y, mark.z).point
        val right = view.project((mark.x + mark.spread).coerceIn(-1f, 1f), mark.y, mark.z).point
        drawLine(mark.color.copy(alpha = 0.30f), left, right, 1.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(mark.color.copy(alpha = 0.55f), 2.5.dp.toPx() * p.scale, left)
        drawCircle(mark.color.copy(alpha = 0.55f), 2.5.dp.toPx() * p.scale, right)
    }

    val base = 6.dp.toPx() * p.scale
    val r = base * (1f + 0.6f * mark.level)
    val glow = r * (2.2f + 1.4f * mark.level)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(mark.color.copy(alpha = 0.42f), Color.Transparent),
            center = p.point,
            radius = glow,
        ),
        radius = glow,
        center = p.point,
    )
    if (mark.isSubBox) {
        drawRoundRect(
            color = mark.color,
            topLeft = Offset(p.point.x - r, p.point.y - r),
            size = Size(r * 2f, r * 2f),
            cornerRadius = CornerRadius(r * 0.38f),
        )
    } else {
        drawCircle(mark.color, r, p.point)
    }
    drawCircle(Color.White.copy(alpha = 0.55f), r * 0.30f, p.point + Offset(-r * 0.28f, -r * 0.28f))

    mark.label?.let { label ->
        drawText(
            textLayoutResult = label,
            color = Color.White.copy(alpha = 0.86f),
            topLeft = Offset(p.point.x - label.size.width / 2f, p.point.y + r + 4.dp.toPx()),
        )
    }
}

private fun DrawScope.drawListenerHead(
    view: StageRoomView,
    listener: ListenerPovConfig,
    listenerY: Float,
    selected: Boolean,
) {
    drawSourceStem(view, listener.x, listenerY, listener.z, Color.White, 1f)
    val cx = view.worldX(listener.x)
    val cy = view.worldY(listenerY)
    val cz = view.worldZ(listener.z)
    val center = view.projectWorld(cx, cy, cz)
    val radius = max(view.pixels(center, HEAD_SIZE), 10.dp.toPx())
    val yaw = Math.toRadians(listener.yawDeg.toDouble())
    val fx = sin(yaw).toFloat()
    val fz = cos(yaw).toFloat()
    val rx = fz
    val rz = -fx

    fun part(forward: Float, right: Float, up: Float, partRadius: Float, color: Color): HeadPart {
        val p = view.projectWorld(
            cx + (fx * forward + rx * right) * HEAD_SIZE,
            cy + up * HEAD_SIZE,
            cz + (fz * forward + rz * right) * HEAD_SIZE,
        )
        return HeadPart(p.point, p.depth, radius * partRadius, color)
    }

    val cup = Color(0xFFE5E5EA)
    val parts = listOf(
        part(0f, -1.02f, 0f, 0.36f, cup),
        part(0f, 1.02f, 0f, 0.36f, cup),
        part(1.02f, 0f, -0.05f, 0.20f, Color(0xFFF2C6B4)),
        part(0.86f, -0.36f, 0.22f, 0.09f, Color(0xFF1C1C1E)),
        part(0.86f, 0.36f, 0.22f, 0.09f, Color(0xFF1C1C1E)),
    )
    val (behind, front) = parts.partition { it.depth > center.depth }
    behind.forEach { drawCircle(it.color, it.radius, it.point) }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF7F7F9), Color(0xFF8E8E96)),
            center = center.point + Offset(-radius * 0.35f, -radius * 0.4f),
            radius = radius * 1.7f,
        ),
        radius = radius,
        center = center.point,
    )
    front.forEach { drawCircle(it.color, it.radius, it.point) }

    // Headphone band arching over the top from earcup to earcup
    val leftCup = part(0f, -1.02f, 0.25f, 0f, cup).point
    val rightCup = part(0f, 1.02f, 0.25f, 0f, cup).point
    val topArc = part(0f, 0f, 1.25f, 0f, cup).point
    val control = topArc * 2f - (leftCup + rightCup) / 2f
    drawPath(
        path = Path().apply {
            moveTo(leftCup.x, leftCup.y)
            quadraticTo(control.x, control.y, rightCup.x, rightCup.y)
        },
        color = Color.White.copy(alpha = 0.92f),
        style = Stroke(max(1.5.dp.toPx(), radius * 0.16f), cap = StrokeCap.Round),
    )
    if (selected) {
        drawCircle(Color.White.copy(alpha = 0.90f), radius + 5.dp.toPx(), center.point, style = Stroke(1.4.dp.toPx()))
    }
}

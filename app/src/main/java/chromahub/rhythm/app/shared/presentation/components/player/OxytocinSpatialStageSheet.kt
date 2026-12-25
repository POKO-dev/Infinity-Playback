/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.infrastructure.audio.ListenerPovConfig
import chromahub.rhythm.app.infrastructure.audio.OxytocinAudioTelemetry
import chromahub.rhythm.app.infrastructure.audio.StageSourceVector
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class StageCameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
) {
    STUDIO("Studio 3D", -22f, 29f),
    OVERHEAD("Overhead", 0f, 74f),
    FRONT("Stage Front", 0f, 12f),
}

@Immutable
private data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val scale: Float,
)

private data class StageRenderItem(
    val depth: Float,
    val draw: () -> Unit,
)

private fun sourceAccentColor(id: String): Color = when (id) {
    "vocals", "fc" -> Color(0xFFF8FAFC)
    "sub", "lfe" -> Color(0xFFFF7B5F)
    "drums" -> Color(0xFFFFD166)
    "instr_l", "fl" -> Color(0xFF5EEAD4)
    "instr_r", "fr" -> Color(0xFF818CF8)
    "sl" -> Color(0xFFA78BFA)
    "sr" -> Color(0xFF38BDF8)
    "hl", "hr", "air" -> Color(0xFFE9C46A)
    else -> Color(0xFFA5B4FC)
}

/**
 * True perspective 3D acoustic dome renderer for every track:
 * - World coordinates come directly from live PCM analysis (`OxytocinAudioTelemetry.sources`)
 * - Back-to-front Z-sorted orbs with floor shadows, height stems, and beat ripples
 * - Camera presets (Studio 3D, Overhead, Stage Front) with smooth spring transitions
 * - Drag anywhere on the stage floor to shift the Listener POV avatar in real time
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

    var cameraPreset by remember { mutableStateOf(StageCameraPreset.STUDIO) }
    val camYawDeg by animateFloatAsState(
        targetValue = cameraPreset.yawDeg,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 220f),
        label = "stage_cam_yaw",
    )
    val camPitchDeg by animateFloatAsState(
        targetValue = cameraPreset.pitchDeg,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 220f),
        label = "stage_cam_pitch",
    )

    DisposableEffect(Unit) {
        OxytocinAudioTelemetry.acquireObserver()
        onDispose {
            OxytocinAudioTelemetry.releaseObserver()
        }
    }

    var lastTickMs by remember { mutableLongStateOf(0L) }
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 240, 244, 255)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val liveSources = remember(telemetry.sources, isSpatialTrack) {
        if (telemetry.sources.isNotEmpty()) {
            telemetry.sources
        } else if (isSpatialTrack) {
            listOf(
                StageSourceVector("fc", "Center", 0f, 0.34f, 0.78f, 0f, 0.25f),
                StageSourceVector("lfe", "LFE", 0f, 0.10f, 0.45f, 0f, 0.55f),
                StageSourceVector("fl", "FL", -0.68f, 0.24f, 0.62f, 0f, 0.35f),
                StageSourceVector("fr", "FR", 0.68f, 0.24f, 0.62f, 0f, 0.35f),
                StageSourceVector("sl", "SL", -0.82f, 0.28f, -0.14f, 0f, 0.48f),
                StageSourceVector("sr", "SR", 0.82f, 0.28f, -0.14f, 0f, 0.48f),
                StageSourceVector("hl", "Height L", -0.42f, 0.78f, 0.10f, 0f, 0.55f),
                StageSourceVector("hr", "Height R", 0.42f, 0.78f, 0.10f, 0f, 0.55f),
            )
        } else {
            listOf(
                StageSourceVector("sub", "Sub", 0f, 0.08f, 0.42f, 0f, 0.6f),
                StageSourceVector("drums", "Drums", 0.08f, 0.22f, 0.48f, 0f, 0.32f),
                StageSourceVector("vocals", "Vocals", 0f, 0.40f, 0.66f, 0f, 0.26f),
                StageSourceVector("instr_l", "Inst L", -0.62f, 0.30f, 0.22f, 0f, 0.42f),
                StageSourceVector("instr_r", "Inst R", 0.62f, 0.30f, 0.22f, 0f, 0.42f),
                StageSourceVector("air", "Air", 0f, 0.68f, -0.34f, 0f, 0.56f),
            )
        }
    }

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
                            text = if (isSpatialTrack) "3D Spatial Stage" else "3D Live Stage",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.foreground,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isSpatialTrack) {
                            "Discrete surround dome · Drag floor to shift perspective"
                        } else {
                            "Live PCM pan & width map · Drag floor to move POV"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedForeground,
                    )
                }
                OxytocinAudioQualityBadge(qualityInfo = qualityInfo)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Camera angle preset pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StageCameraPreset.entries.forEach { preset ->
                    val selected = cameraPreset == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                if (selected) palette.accent.copy(alpha = 0.22f) else palette.fillCard,
                                CircleShape,
                            )
                            .border(
                                width = if (selected) 1.dp else 0.5.dp,
                                color = if (selected) palette.accent.copy(alpha = 0.55f) else palette.borderSubtle,
                                shape = CircleShape,
                            )
                            .clickable {
                                cameraPreset = preset
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                            ),
                            color = if (selected) palette.foreground else palette.mutedForeground,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // True 3D perspective stage canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(308.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1A2136),
                                Color(0xFF0D101B),
                                Color(0xFF080A11),
                            ),
                            radius = 700f,
                        )
                    )
                    .border(
                        BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                        RoundedCornerShape(26.dp),
                    )
                    .pointerInput(camYawDeg, camPitchDeg) {
                        detectTapGestures { pos ->
                            val (nx, nz) = unprojectToFloor(
                                pos.x, pos.y,
                                size.width.toFloat(), size.height.toFloat(),
                                camYawDeg, camPitchDeg,
                            )
                            OxytocinAudioTelemetry.setListenerPov(
                                pov.copy(enabled = true, x = nx, z = nz),
                            )
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                        }
                    }
                    .pointerInput(camYawDeg, camPitchDeg) {
                        detectDragGestures(
                            onDragStart = {
                                performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val (nx, nz) = unprojectToFloor(
                                    change.position.x, change.position.y,
                                    size.width.toFloat(), size.height.toFloat(),
                                    camYawDeg, camPitchDeg,
                                )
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

                    fun proj(x: Float, y: Float, z: Float): ProjectedPoint =
                        project3D(x, y, z, camYawDeg, camPitchDeg, w, h)

                    // Draw 3D acoustic floor concentric rings (y = 0)
                    for (r in listOf(1.0f, 0.68f, 0.36f)) {
                        val ringPath = Path()
                        val segs = 48
                        for (i in 0..segs) {
                            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
                            val pt = proj(cos(a) * r, 0f, sin(a) * r)
                            if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            path = ringPath,
                            color = Color.White.copy(alpha = if (r == 1f) 0.16f else 0.065f),
                            style = Stroke(width = if (r == 1f) 1.5f else 1f),
                        )
                    }

                    // Draw radial floor meridians (front, back, left, right, diagonals)
                    for (k in 0..7) {
                        val a = k * (PI.toFloat() / 4f)
                        val p0 = proj(0f, 0f, 0f)
                        val p1 = proj(cos(a), 0f, sin(a))
                        drawLine(
                            color = Color.White.copy(alpha = if (k % 2 == 0) 0.09f else 0.04f),
                            start = Offset(p0.x, p0.y),
                            end = Offset(p1.x, p1.y),
                            strokeWidth = 1f,
                        )
                    }

                    // Curved 3D acoustic dome arcs rising from the horizon
                    for (meridianDeg in listOf(0f, 45f, 90f, 135f)) {
                        val mRad = meridianDeg * (PI.toFloat() / 180f)
                        val arcPath = Path()
                        val steps = 28
                        for (s in 0..steps) {
                            val theta = (s.toFloat() / steps) * PI.toFloat()
                            val horiz = cos(theta)
                            val vy = sin(theta) * 0.90f
                            val vx = horiz * cos(mRad)
                            val vz = horiz * sin(mRad)
                            val pt = proj(vx, vy, vz)
                            if (s == 0) arcPath.moveTo(pt.x, pt.y) else arcPath.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            path = arcPath,
                            color = Color.White.copy(alpha = 0.055f),
                            style = Stroke(width = 1f),
                        )
                    }

                    // Dashed overhead Atmos / height canopy ring
                    if (isSpatialTrack || liveSources.any { it.y > 0.56f }) {
                        val canopyPath = Path()
                        val segs = 40
                        val r = if (isSpatialTrack) 0.72f else 0.54f
                        val cy = if (isSpatialTrack) 0.78f else 0.68f
                        for (i in 0..segs) {
                            val a = (i.toFloat() / segs) * (2f * PI.toFloat())
                            val pt = proj(cos(a) * r, cy, sin(a) * r)
                            if (i == 0) canopyPath.moveTo(pt.x, pt.y) else canopyPath.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            path = canopyPath,
                            color = Color(0xFFFFD166).copy(alpha = if (isSpatialTrack) 0.24f else 0.12f),
                            style = Stroke(
                                width = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f)),
                            ),
                        )
                    }

                    // Beat ripple ring expanding on the floor plane from bass pulse
                    val beat = telemetry.beatPulse
                    if (beat > 0.05f) {
                        val rippleR = (0.28f + (1f - beat) * 0.78f).coerceIn(0.1f, 1.05f)
                        val ripplePath = Path()
                        for (i in 0..36) {
                            val a = (i.toFloat() / 36f) * (2f * PI.toFloat())
                            val pt = proj(cos(a) * rippleR, 0.005f, sin(a) * rippleR)
                            if (i == 0) ripplePath.moveTo(pt.x, pt.y) else ripplePath.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            path = ripplePath,
                            color = palette.accent.copy(alpha = (beat * 0.42f).coerceIn(0f, 0.42f)),
                            style = Stroke(width = 2.2f),
                        )
                    }

                    // Floor stage front marker glow arc
                    val frontMarker = proj(0f, 0f, 1.0f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                            center = Offset(frontMarker.x, frontMarker.y),
                            radius = 18.dp.toPx() * frontMarker.scale,
                        ),
                        radius = 18.dp.toPx() * frontMarker.scale,
                        center = Offset(frontMarker.x, frontMarker.y),
                    )

                    // Project listener + all sound sources, then render strictly back-to-front by depth!
                    val listenerGround = proj(pov.x, 0f, pov.z)
                    val listenerHead = proj(pov.x, 0.14f, pov.z)

                    // Draw Listener directional hearing cone on the floor first
                    val yawRad = ((pov.yawDeg) * PI / 180.0).toFloat()
                    val coneLen = 0.44f
                    val coneSpread = 0.48f
                    val pTip = proj(pov.x, 0.01f, pov.z)
                    val pLeft = proj(
                        pov.x + sin(yawRad - coneSpread) * coneLen,
                        0.01f,
                        pov.z + cos(yawRad - coneSpread) * coneLen,
                    )
                    val pRight = proj(
                        pov.x + sin(yawRad + coneSpread) * coneLen,
                        0.01f,
                        pov.z + cos(yawRad + coneSpread) * coneLen,
                    )
                    val conePath = Path().apply {
                        moveTo(pTip.x, pTip.y)
                        lineTo(pLeft.x, pLeft.y)
                        lineTo(pRight.x, pRight.y)
                        close()
                    }
                    drawPath(
                        path = conePath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (pov.enabled) palette.accent else Color.White).copy(alpha = 0.34f),
                                Color.Transparent,
                            ),
                            center = Offset(pTip.x, pTip.y),
                            radius = maxOf(24f, hypot(pLeft.x - pTip.x, pLeft.y - pTip.y) * 1.1f),
                        ),
                    )

                    val items = ArrayList<StageRenderItem>(liveSources.size + 1)

                    liveSources.forEach { src ->
                        val ground = proj(src.x, 0f, src.z)
                        val orb = proj(src.x, src.y, src.z)
                        val accent = sourceAccentColor(src.id)
                        items.add(
                            StageRenderItem(depth = orb.depth) {
                                val e = src.energy.coerceIn(0f, 1f)
                                val sc = orb.scale.coerceIn(0.62f, 1.35f)
                                val shadowR = (9.dp.toPx() + e * 8.dp.toPx()) * ground.scale.coerceIn(0.6f, 1.3f)

                                // Soft floor shadow
                                drawOval(
                                    color = accent.copy(alpha = 0.14f + e * 0.18f),
                                    topLeft = Offset(ground.x - shadowR, ground.y - shadowR * 0.48f),
                                    size = Size(shadowR * 2f, shadowR * 0.96f),
                                )

                                // Vertical elevation stem
                                drawLine(
                                    color = accent.copy(alpha = 0.22f + e * 0.28f),
                                    start = Offset(ground.x, ground.y),
                                    end = Offset(orb.x, orb.y),
                                    strokeWidth = 1.4f * sc,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)),
                                )

                                // Luminous radial aura
                                val glowR = (15.dp.toPx() + e * 22.dp.toPx() + src.spread * 6.dp.toPx()) * sc
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.30f + e * 0.40f),
                                            accent.copy(alpha = 0.08f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(orb.x, orb.y),
                                        radius = glowR,
                                    ),
                                    radius = glowR,
                                    center = Offset(orb.x, orb.y),
                                )

                                // Specular 3D sphere orb
                                val coreR = (6.5.dp.toPx() + e * 5.dp.toPx()) * sc
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.95f),
                                            accent.copy(alpha = 0.92f),
                                            accent.copy(alpha = 0.45f),
                                        ),
                                        center = Offset(orb.x - coreR * 0.28f, orb.y - coreR * 0.32f),
                                        radius = coreR * 1.4f,
                                    ),
                                    radius = coreR,
                                    center = Offset(orb.x, orb.y),
                                )

                                // Crisp floating source label
                                labelPaint.textSize = (9.5.sp.toPx() * sc).coerceIn(18f, 34f)
                                labelPaint.alpha = (165 + (e * 85).roundToInt()).coerceIn(165, 250)
                                drawContext.canvas.nativeCanvas.drawText(
                                    src.label,
                                    orb.x,
                                    orb.y - coreR - 6.dp.toPx(),
                                    labelPaint,
                                )
                            }
                        )
                    }

                    // Listener POV Avatar
                    items.add(
                        StageRenderItem(depth = listenerHead.depth) {
                            val sc = listenerHead.scale.coerceIn(0.68f, 1.38f)
                            val accent = if (pov.enabled) palette.accent else Color.White.copy(alpha = 0.85f)
                            drawLine(
                                color = accent.copy(alpha = 0.45f),
                                start = Offset(listenerGround.x, listenerGround.y),
                                end = Offset(listenerHead.x, listenerHead.y),
                                strokeWidth = 2f * sc,
                            )
                            val headR = 11.dp.toPx() * sc
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                                    center = Offset(listenerHead.x, listenerHead.y),
                                    radius = headR * 2.2f,
                                ),
                                radius = headR * 2.2f,
                                center = Offset(listenerHead.x, listenerHead.y),
                            )
                            drawCircle(
                                color = accent,
                                radius = headR,
                                center = Offset(listenerHead.x, listenerHead.y),
                            )
                            drawCircle(
                                color = Color(0xFF0B0E17),
                                radius = headR * 0.62f,
                                center = Offset(listenerHead.x, listenerHead.y),
                            )
                            val noseTip = proj(
                                pov.x + sin(yawRad) * 0.08f,
                                0.14f,
                                pov.z + cos(yawRad) * 0.08f,
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 2.8.dp.toPx() * sc,
                                center = Offset(noseTip.x, noseTip.y),
                            )
                        }
                    )

                    items.sortByDescending { it.depth }
                    items.forEach { it.draw() }
                }

                // Minimal corner stage badge + real autocorrelation BPM pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.40f), CircleShape)
                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isSpatialTrack) "3D DOME · ATMOS" else "3D STAGE · LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }

                val bpmText = if (telemetry.estimatedBpm >= 58f) {
                    "${telemetry.estimatedBpm.roundToInt()} BPM"
                } else {
                    "Analyzing…"
                }
                val dotColor = when {
                    telemetry.bpmConfidence >= 0.45f -> Color(0xFF4ADE80)
                    telemetry.estimatedBpm >= 58f -> Color(0xFFFBBF24)
                    else -> Color.White.copy(alpha = 0.42f)
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.40f), CircleShape)
                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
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
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                            "Stereo downmix/head-shadow shift (object XYZ is locked inside Dolby decoders)"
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

private fun project3D(
    x: Float,
    y: Float,
    z: Float,
    yawDeg: Float,
    pitchDeg: Float,
    w: Float,
    h: Float,
): ProjectedPoint {
    val yaw = (yawDeg * PI / 180.0).toFloat()
    val pitch = (pitchDeg * PI / 180.0).toFloat()
    val cy = cos(yaw); val sy = sin(yaw)
    val cp = cos(pitch); val sp = sin(pitch)

    // Rotate around Y axis (yaw)
    val rx = x * cy - z * sy
    val rz0 = x * sy + z * cy
    // Invert Z so positive Z points toward front of stage (away from viewer at -Z)
    val wz = rz0
    // Rotate around X axis (pitch)
    val ry = y * cp - wz * sp
    val depth = y * sp + wz * cp

    val camDist = 3.15f
    val fov = 2.65f
    val denom = (camDist + depth).coerceAtLeast(0.65f)
    val persp = fov / denom
    val scale = minOf(w * 0.43f, h * 0.56f)

    return ProjectedPoint(
        x = w * 0.5f + rx * persp * scale,
        y = h * 0.62f - ry * persp * scale,
        depth = depth,
        scale = persp,
    )
}

/**
 * Finds the (x, z) floor point (y = 0) whose projected screen coordinate best matches (sx, sy)
 * via damped Gauss-Newton steps so dragging feels exact under every camera angle.
 */
private fun unprojectToFloor(
    sx: Float,
    sy: Float,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
): Pair<Float, Float> {
    var gx = 0f
    var gz = 0f
    val eps = 0.02f
    repeat(8) {
        val p = project3D(gx, 0f, gz, yawDeg, pitchDeg, w, h)
        val px = project3D(gx + eps, 0f, gz, yawDeg, pitchDeg, w, h)
        val pz = project3D(gx, 0f, gz + eps, yawDeg, pitchDeg, w, h)
        val j00 = (px.x - p.x) / eps
        val j10 = (px.y - p.y) / eps
        val j01 = (pz.x - p.x) / eps
        val j11 = (pz.y - p.y) / eps
        val det = j00 * j11 - j01 * j10
        if (kotlin.math.abs(det) < 1e-3f) return@repeat
        val dx = sx - p.x
        val dy = sy - p.y
        gx += (j11 * dx - j01 * dy) / det * 0.85f
        gz += (-j10 * dx + j00 * dy) / det * 0.85f
    }
    val mag = hypot(gx, gz)
    if (mag > 0.96f) {
        gx = gx / mag * 0.96f
        gz = gz / mag * 0.96f
    }
    return gx.coerceIn(-1f, 1f) to gz.coerceIn(-1f, 1f)
}

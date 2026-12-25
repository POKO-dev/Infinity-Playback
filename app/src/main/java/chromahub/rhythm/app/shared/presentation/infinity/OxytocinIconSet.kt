/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Unified softly-rounded geometric vector icon system for Oxytocin.
 * Dispatched centrally from RhythmIcon.kt so every screen (Library, Settings,
 * Artist/Album details, Player, Search, Software Update, and bottom sheets)
 * shares one cohesive visual language — including on HyperOS/Xiaomi devices.
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private fun DrawScope.strokeStyle(factor: Float = 0.082f): Stroke {
    val sw = min(size.width, size.height) * factor
    return Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

/**
 * Builds a rounded-end capsule polygon connecting (ax, ay) to (bx, by) with half-width [r].
 * Used for crisp compound-path cutouts via [PathOperation.Difference] (zero BlendMode.Clear holes!).
 */
private fun capsuleSegment(ax: Float, ay: Float, bx: Float, by: Float, r: Float): Path {
    val dx = bx - ax
    val dy = by - ay
    val len = hypot(dx, dy).coerceAtLeast(1e-4f)
    val nx = (-dy / len) * r
    val ny = (dx / len) * r
    return Path().apply {
        moveTo(ax + nx, ay + ny)
        lineTo(bx + nx, by + ny)
        lineTo(bx - nx, by - ny)
        lineTo(ax - nx, ay - ny)
        close()
        addOval(Rect(ax - r, ay - r, ax + r, ay + r))
        addOval(Rect(bx - r, by - r, bx + r, by + r))
    }
}

private val SUPPORTED_OXY_ICONS = setOf(
    "home", "library_music", "search", "settings",
    "arrow_back", "arrow_back_ios", "arrow_back_ios_new", "arrow_forward", "arrow_forward_ios",
    "chevron_right", "chevron_left", "keyboard_arrow_down", "keyboard_arrow_up",
    "expand_more", "expand_less", "arrow_upward", "arrow_downward",
    "close", "clear", "check", "check_circle", "add", "remove",
    "refresh", "autorenew", "sync", "restart_alt", "restore",
    "more_vert", "more_horiz", "menu", "drag_handle", "reorder",
    "music_note", "audiotrack", "audio_file", "headphones",
    "favorite", "favorite_border", "thumb_up",
    "queue_music", "playlist_play", "playlist_add", "album",
    "person", "group", "artist",
    "folder", "folder_open", "create_new_folder", "folder_off",
    "calendar_month", "schedule", "history", "timer", "bedtime",
    "sort", "swap_vert", "filter_list", "grid_view", "view_list", "view_agenda", "list", "apps",
    "edit", "delete", "delete_sweep", "share", "info", "warning", "block", "open_in_new",
    "play_arrow", "play_circle", "play_circle_filled", "pause", "stop",
    "skip_next", "skip_previous", "shuffle", "repeat", "repeat_one",
    "lyrics", "subtitles", "equalizer", "graphic_eq", "tune", "speed",
    "spatial_audio", "surround_sound", "volume_up", "volume_down", "volume_off", "volume_mute",
    "speaker", "bluetooth", "auto_awesome", "bolt", "vibration", "high_quality",
    "palette", "blur_on", "dark_mode", "light_mode", "text_fields", "rounded_corner",
    "cloud_download", "download", "download_for_offline", "cloud_upload", "file_upload",
    "cloud", "cloud_queue", "system_update", "install_mobile", "update", "smartphone",
    "notifications", "notifications_off", "security", "backup", "storage", "save",
    "science", "bug_report", "language", "widgets", "touch_app",
    "visibility", "visibility_off", "lock", "star", "lightbulb", "pets", "select_all",
)

fun hasOxytocinIcon(name: String): Boolean = name in SUPPORTED_OXY_ICONS

/**
 * Renders a custom softly-rounded Oxytocin vector glyph matching [name].
 * Returns `true` if handled, `false` to let caller fall back cleanly.
 */
@Composable
fun renderOxytocinSymbol(
    name: String,
    filled: Boolean,
    tint: Color,
    modifier: Modifier,
): Boolean {
    if (!hasOxytocinIcon(name)) return false
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = min(w, h) * 0.082f
        val st = strokeStyle(0.082f)
        val thin = strokeStyle(0.074f)
        val thick = strokeStyle(0.102f)

        when (name) {
            // === NAVIGATION / DOCK ===
            "home" -> {
                val house = Path().apply {
                    moveTo(w * 0.15f, h * 0.45f)
                    quadraticTo(w * 0.15f, h * 0.39f, w * 0.21f, h * 0.34f)
                    lineTo(w * 0.44f, h * 0.165f)
                    quadraticTo(w * 0.50f, h * 0.12f, w * 0.56f, h * 0.165f)
                    lineTo(w * 0.79f, h * 0.34f)
                    quadraticTo(w * 0.85f, h * 0.39f, w * 0.85f, h * 0.45f)
                    lineTo(w * 0.85f, h * 0.72f)
                    quadraticTo(w * 0.85f, h * 0.86f, w * 0.71f, h * 0.86f)
                    lineTo(w * 0.29f, h * 0.86f)
                    quadraticTo(w * 0.15f, h * 0.86f, w * 0.15f, h * 0.72f)
                    close()
                }
                if (filled) {
                    val door = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = w * 0.405f,
                                top = h * 0.56f,
                                right = w * 0.595f,
                                bottom = h * 0.88f,
                                topLeftCornerRadius = CornerRadius(w * 0.095f),
                                topRightCornerRadius = CornerRadius(w * 0.095f),
                                bottomLeftCornerRadius = CornerRadius.Zero,
                                bottomRightCornerRadius = CornerRadius.Zero,
                            )
                        )
                    }
                    drawPath(Path().apply { op(house, door, PathOperation.Difference) }, color = tint)
                } else {
                    drawPath(house, color = tint, style = st)
                    val doorArch = Path().apply {
                        moveTo(w * 0.415f, h * 0.855f)
                        lineTo(w * 0.415f, h * 0.65f)
                        quadraticTo(w * 0.415f, h * 0.565f, w * 0.50f, h * 0.565f)
                        quadraticTo(w * 0.585f, h * 0.565f, w * 0.585f, h * 0.65f)
                        lineTo(w * 0.585f, h * 0.855f)
                    }
                    drawPath(doorArch, color = tint, style = thin)
                }
            }

            "library_music" -> {
                val backPath = Path().apply {
                    moveTo(w * 0.28f, h * 0.17f)
                    lineTo(w * 0.72f, h * 0.17f)
                    quadraticTo(w * 0.86f, h * 0.17f, w * 0.86f, h * 0.31f)
                    lineTo(w * 0.86f, h * 0.72f)
                }
                drawPath(backPath, color = tint.copy(alpha = tint.alpha * 0.72f), style = thin)
                val front = Path().apply {
                    addRoundRect(RoundRect(Rect(w * 0.14f, h * 0.27f, w * 0.75f, h * 0.86f), CornerRadius(w * 0.145f)))
                }
                if (filled) {
                    val noteCut = Path().apply {
                        addOval(Rect(w * 0.305f, h * 0.595f, w * 0.455f, h * 0.735f))
                        addRoundRect(RoundRect(Rect(w * 0.425f, h * 0.42f, w * 0.495f, h * 0.68f), CornerRadius(w * 0.035f)))
                        addPath(
                            Path().apply {
                                moveTo(w * 0.435f, h * 0.425f)
                                lineTo(w * 0.575f, h * 0.465f)
                                quadraticTo(w * 0.605f, h * 0.475f, w * 0.59f, h * 0.51f)
                                quadraticTo(w * 0.58f, h * 0.535f, w * 0.55f, h * 0.525f)
                                lineTo(w * 0.435f, h * 0.495f)
                                close()
                            }
                        )
                    }
                    drawPath(Path().apply { op(front, noteCut, PathOperation.Difference) }, color = tint)
                } else {
                    drawPath(front, color = tint, style = st)
                    drawOval(tint, Offset(w * 0.315f, h * 0.60f), Size(w * 0.14f, h * 0.13f))
                    drawLine(tint, Offset(w * 0.438f, h * 0.66f), Offset(w * 0.438f, h * 0.45f), sw * 0.86f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.438f, h * 0.45f), Offset(w * 0.56f, h * 0.485f), sw * 0.86f, StrokeCap.Round)
                }
            }

            "search" -> {
                val c = Offset(w * 0.44f, h * 0.44f)
                val r = w * 0.27f
                if (filled) drawCircle(tint.copy(alpha = tint.alpha * 0.18f), r, c)
                drawCircle(tint, r, c, style = if (filled) thick else st)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.84f, h * 0.84f), if (filled) sw * 1.15f else sw, StrokeCap.Round)
            }

            "settings" -> {
                // Sculpted soft-scalloped rounded 8-petal gear (zero sharp Android spikes)
                val cx = w * 0.5f; val cy = h * 0.5f
                val petals = 8
                val outerR = min(w, h) * 0.40f
                val innerR = min(w, h) * 0.305f
                val gear = Path()
                val steps = 64
                for (i in 0..steps) {
                    val ang = (i.toFloat() / steps) * 2f * PI.toFloat()
                    val wave = 0.5f + 0.5f * cos(ang * petals)
                    val rr = innerR + (outerR - innerR) * (wave * wave * (3f - 2f * wave))
                    val px = cx + cos(ang) * rr
                    val py = cy + sin(ang) * rr
                    if (i == 0) gear.moveTo(px, py) else gear.lineTo(px, py)
                }
                gear.close()
                if (filled) {
                    val hole = Path().apply {
                        val hr = min(w, h) * 0.14f
                        addOval(Rect(cx - hr, cy - hr, cx + hr, cy + hr))
                    }
                    drawPath(Path().apply { op(gear, hole, PathOperation.Difference) }, color = tint)
                } else {
                    drawPath(gear, color = tint, style = thin)
                    drawCircle(tint, min(w, h) * 0.125f, Offset(cx, cy), style = thin)
                }
            }

            // === ARROWS / CHEVRONS / CHROME ===
            "arrow_back", "arrow_back_ios", "arrow_back_ios_new" -> {
                val p = Path().apply {
                    moveTo(w * 0.58f, h * 0.22f)
                    lineTo(w * 0.28f, h * 0.50f)
                    lineTo(w * 0.58f, h * 0.78f)
                }
                drawPath(p, color = tint, style = thick)
                if (name == "arrow_back") {
                    drawLine(tint, Offset(w * 0.31f, h * 0.50f), Offset(w * 0.79f, h * 0.50f), sw, StrokeCap.Round)
                }
            }

            "arrow_forward" -> {
                val p = Path().apply {
                    moveTo(w * 0.42f, h * 0.22f)
                    lineTo(w * 0.72f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.78f)
                }
                drawPath(p, color = tint, style = thick)
                drawLine(tint, Offset(w * 0.21f, h * 0.50f), Offset(w * 0.69f, h * 0.50f), sw, StrokeCap.Round)
            }

            "chevron_right", "arrow_forward_ios" -> {
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.24f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.38f, h * 0.76f)
                }
                drawPath(p, color = tint, style = thick)
            }

            "chevron_left" -> {
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.24f)
                    lineTo(w * 0.36f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.76f)
                }
                drawPath(p, color = tint, style = thick)
            }

            "keyboard_arrow_down", "expand_more" -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.38f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.76f, h * 0.38f)
                }
                drawPath(p, color = tint, style = thick)
            }

            "keyboard_arrow_up", "expand_less" -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.62f)
                    lineTo(w * 0.50f, h * 0.36f)
                    lineTo(w * 0.76f, h * 0.62f)
                }
                drawPath(p, color = tint, style = thick)
            }

            "arrow_upward" -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.78f), Offset(w * 0.50f, h * 0.24f), sw, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.46f); lineTo(w * 0.50f, h * 0.22f); lineTo(w * 0.74f, h * 0.46f)
                }
                drawPath(p, color = tint, style = st)
            }

            "arrow_downward" -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.76f), sw, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.54f); lineTo(w * 0.50f, h * 0.78f); lineTo(w * 0.74f, h * 0.54f)
                }
                drawPath(p, color = tint, style = st)
            }

            "close", "clear" -> {
                drawLine(tint, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), sw * 1.08f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.26f, h * 0.74f), sw * 1.08f, StrokeCap.Round)
            }

            "check" -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.72f)
                    lineTo(w * 0.78f, h * 0.30f)
                }
                drawPath(p, color = tint, style = thick)
            }

            "check_circle" -> {
                val c = Offset(w * 0.5f, h * 0.5f)
                val r = min(w, h) * 0.38f
                val tick = Path().apply {
                    moveTo(w * 0.32f, h * 0.51f); lineTo(w * 0.45f, h * 0.64f); lineTo(w * 0.70f, h * 0.37f)
                }
                if (filled) {
                    val outer = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
                    val hr = min(w, h) * 0.052f
                    val tickCut = Path().apply {
                        addPath(capsuleSegment(w * 0.33f, h * 0.51f, w * 0.45f, h * 0.63f, hr))
                        addPath(capsuleSegment(w * 0.45f, h * 0.63f, w * 0.69f, h * 0.38f, hr))
                    }
                    drawPath(Path().apply { op(outer, tickCut, PathOperation.Difference) }, color = tint)
                } else {
                    drawCircle(tint, r, c, style = st)
                    drawPath(tick, color = tint, style = st)
                }
            }

            "add" -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), sw * 1.05f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), sw * 1.05f, StrokeCap.Round)
            }

            "remove" -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), sw * 1.05f, StrokeCap.Round)
            }

            "more_vert" -> {
                val r = min(w, h) * 0.08f
                drawCircle(tint, r, Offset(w * 0.5f, h * 0.24f))
                drawCircle(tint, r, Offset(w * 0.5f, h * 0.50f))
                drawCircle(tint, r, Offset(w * 0.5f, h * 0.76f))
            }

            "more_horiz" -> {
                val r = min(w, h) * 0.08f
                drawCircle(tint, r, Offset(w * 0.24f, h * 0.5f))
                drawCircle(tint, r, Offset(w * 0.50f, h * 0.5f))
                drawCircle(tint, r, Offset(w * 0.76f, h * 0.5f))
            }

            "menu" -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.27f), Offset(w * 0.84f, h * 0.27f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.73f), Offset(w * 0.84f, h * 0.73f), sw, StrokeCap.Round)
            }

            "drag_handle", "reorder" -> {
                val ys = if (name == "drag_handle") floatArrayOf(0.40f, 0.60f) else floatArrayOf(0.28f, 0.50f, 0.72f)
                ys.forEach { yf ->
                    drawLine(tint, Offset(w * 0.20f, h * yf), Offset(w * 0.80f, h * yf), sw, StrokeCap.Round)
                }
            }

            // === TRANSPORT / PLAYBACK ===
            "play_arrow" -> {
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.82f)
                    close()
                }
                drawPath(path, color = tint, style = Stroke(min(w, h) * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color = tint)
            }

            "play_circle", "play_circle_filled" -> {
                val c = Offset(w * 0.5f, h * 0.5f); val r = min(w, h) * 0.39f
                val tri = Path().apply {
                    moveTo(w * 0.42f, h * 0.34f); lineTo(w * 0.68f, h * 0.50f); lineTo(w * 0.42f, h * 0.66f); close()
                }
                if (filled || name == "play_circle_filled") {
                    val outer = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
                    drawPath(Path().apply { op(outer, tri, PathOperation.Difference) }, color = tint)
                } else {
                    drawCircle(tint, r, c, style = st)
                    drawPath(tri, color = tint)
                }
            }

            "pause" -> {
                val bw = w * 0.21f; val bh = h * 0.64f; val top = (h - bh) / 2f; val cr = CornerRadius(bw * 0.5f)
                drawRoundRect(tint, Offset(w * 0.22f, top), Size(bw, bh), cr)
                drawRoundRect(tint, Offset(w * 0.57f, top), Size(bw, bh), cr)
            }

            "stop" -> {
                drawRoundRect(tint, Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.52f), CornerRadius(w * 0.13f))
            }

            "skip_next" -> {
                val tri = Path().apply {
                    moveTo(w * 0.19f, h * 0.24f); lineTo(w * 0.62f, h * 0.50f); lineTo(w * 0.19f, h * 0.76f); close()
                }
                drawPath(tri, color = tint, style = Stroke(sw * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(tri, color = tint)
                drawRoundRect(tint, Offset(w * 0.71f, h * 0.22f), Size(w * 0.13f, h * 0.56f), CornerRadius(w * 0.065f))
            }

            "skip_previous" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.22f), Size(w * 0.13f, h * 0.56f), CornerRadius(w * 0.065f))
                val tri = Path().apply {
                    moveTo(w * 0.81f, h * 0.24f); lineTo(w * 0.38f, h * 0.50f); lineTo(w * 0.81f, h * 0.76f); close()
                }
                drawPath(tri, color = tint, style = Stroke(sw * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(tri, color = tint)
            }

            "shuffle" -> {
                val p1 = Path().apply {
                    moveTo(w * 0.16f, h * 0.32f)
                    cubicTo(w * 0.44f, h * 0.32f, w * 0.52f, h * 0.68f, w * 0.80f, h * 0.68f)
                }
                val p2 = Path().apply {
                    moveTo(w * 0.16f, h * 0.68f)
                    cubicTo(w * 0.44f, h * 0.68f, w * 0.52f, h * 0.32f, w * 0.80f, h * 0.32f)
                }
                drawPath(p1, color = tint, style = st)
                drawPath(p2, color = tint, style = st)
                val h1 = Path().apply { moveTo(w * 0.69f, h * 0.22f); lineTo(w * 0.83f, h * 0.32f); lineTo(w * 0.69f, h * 0.42f) }
                val h2 = Path().apply { moveTo(w * 0.69f, h * 0.58f); lineTo(w * 0.83f, h * 0.68f); lineTo(w * 0.69f, h * 0.78f) }
                drawPath(h1, color = tint, style = st)
                drawPath(h2, color = tint, style = st)
            }

            "repeat", "repeat_one" -> {
                val p = Path().apply {
                    addRoundRect(RoundRect(Rect(w * 0.16f, h * 0.28f, w * 0.84f, h * 0.72f), CornerRadius(w * 0.18f)))
                }
                drawPath(p, color = tint, style = thin)
                val arrow = Path().apply { moveTo(w * 0.62f, h * 0.18f); lineTo(w * 0.75f, h * 0.28f); lineTo(w * 0.62f, h * 0.38f) }
                drawPath(arrow, color = tint, style = thin)
                if (name == "repeat_one") {
                    drawLine(tint, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.61f), sw, StrokeCap.Round)
                }
            }

            "lyrics", "subtitles" -> {
                val bh = h * 0.125f; val cr = CornerRadius(bh * 0.5f)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, bh), cr)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.45f), Size(w * 0.52f, bh), cr)
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.78f), Offset(w * 0.14f, h * 0.68f), Size(w * 0.62f, bh), cr)
            }

            "equalizer", "graphic_eq" -> {
                val bars = if (name == "graphic_eq") floatArrayOf(0.28f, 0.56f, 0.82f, 0.46f, 0.66f) else floatArrayOf(0.45f, 0.82f, 0.58f)
                val xs = if (name == "graphic_eq") floatArrayOf(0.18f, 0.34f, 0.50f, 0.66f, 0.82f) else floatArrayOf(0.24f, 0.50f, 0.76f)
                bars.indices.forEach { i ->
                    val half = bars[i] * h * 0.36f
                    drawLine(tint, Offset(w * xs[i], h * 0.5f - half), Offset(w * xs[i], h * 0.5f + half), sw * 1.15f, StrokeCap.Round)
                }
            }

            "tune" -> {
                val ys = floatArrayOf(0.28f, 0.50f, 0.72f)
                val knobs = floatArrayOf(0.36f, 0.66f, 0.44f)
                for (i in 0..2) {
                    drawLine(tint.copy(alpha = tint.alpha * 0.70f), Offset(w * 0.16f, h * ys[i]), Offset(w * 0.84f, h * ys[i]), sw * 0.9f, StrokeCap.Round)
                    drawCircle(tint, w * 0.088f, Offset(w * knobs[i], h * ys[i]))
                }
            }

            // === LIBRARY / MEDIA ===
            "music_note", "audiotrack", "audio_file" -> {
                drawCircle(tint, w * 0.145f, Offset(w * 0.36f, h * 0.70f))
                drawLine(tint, Offset(w * 0.48f, h * 0.68f), Offset(w * 0.48f, h * 0.22f), sw * 1.05f, StrokeCap.Round)
                val flag = Path().apply {
                    moveTo(w * 0.48f, h * 0.22f)
                    cubicTo(w * 0.66f, h * 0.26f, w * 0.76f, h * 0.34f, w * 0.72f, h * 0.48f)
                }
                drawPath(flag, color = tint, style = thick)
            }

            "album" -> {
                val c = Offset(w * 0.5f, h * 0.5f); val r = min(w, h) * 0.38f
                if (filled) {
                    val outer = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
                    val holeR = r * 0.34f
                    val hole = Path().apply { addOval(Rect(c.x - holeR, c.y - holeR, c.x + holeR, c.y + holeR)) }
                    drawPath(Path().apply { op(outer, hole, PathOperation.Difference) }, color = tint)
                } else {
                    drawCircle(tint, r, c, style = st)
                    drawCircle(tint, r * 0.28f, c, style = thin)
                }
                drawCircle(tint, r * 0.10f, c)
            }

            "person", "artist" -> {
                if (filled) {
                    drawCircle(tint, w * 0.17f, Offset(w * 0.50f, h * 0.32f))
                    val body = Path().apply {
                        moveTo(w * 0.20f, h * 0.80f)
                        cubicTo(w * 0.20f, h * 0.56f, w * 0.80f, h * 0.56f, w * 0.80f, h * 0.80f)
                        close()
                    }
                    drawPath(body, color = tint)
                } else {
                    drawCircle(tint, w * 0.16f, Offset(w * 0.50f, h * 0.32f), style = st)
                    val body = Path().apply {
                        moveTo(w * 0.21f, h * 0.80f)
                        cubicTo(w * 0.21f, h * 0.57f, w * 0.79f, h * 0.57f, w * 0.79f, h * 0.80f)
                    }
                    drawPath(body, color = tint, style = st)
                }
            }

            "group" -> {
                drawCircle(tint, w * 0.13f, Offset(w * 0.36f, h * 0.35f), style = thin)
                drawCircle(tint.copy(alpha = tint.alpha * 0.72f), w * 0.11f, Offset(w * 0.66f, h * 0.39f), style = thin)
                val b1 = Path().apply { moveTo(w * 0.14f, h * 0.76f); cubicTo(w * 0.14f, h * 0.56f, w * 0.58f, h * 0.56f, w * 0.58f, h * 0.76f) }
                val b2 = Path().apply { moveTo(w * 0.58f, h * 0.76f); cubicTo(w * 0.62f, h * 0.60f, w * 0.86f, h * 0.60f, w * 0.86f, h * 0.76f) }
                drawPath(b1, color = tint, style = thin)
                drawPath(b2, color = tint.copy(alpha = tint.alpha * 0.72f), style = thin)
            }

            "favorite", "favorite_border" -> {
                val heart = Path().apply {
                    moveTo(w * 0.50f, h * 0.80f)
                    cubicTo(w * 0.14f, h * 0.56f, w * 0.14f, h * 0.24f, w * 0.35f, h * 0.24f)
                    cubicTo(w * 0.44f, h * 0.24f, w * 0.48f, h * 0.30f, w * 0.50f, h * 0.35f)
                    cubicTo(w * 0.52f, h * 0.30f, w * 0.56f, h * 0.24f, w * 0.65f, h * 0.24f)
                    cubicTo(w * 0.86f, h * 0.24f, w * 0.86f, h * 0.56f, w * 0.50f, h * 0.80f)
                    close()
                }
                if (filled && name != "favorite_border") drawPath(heart, color = tint) else drawPath(heart, color = tint, style = st)
            }

            "thumb_up" -> {
                val cuff = Path().apply { addRoundRect(RoundRect(Rect(w * 0.13f, h * 0.45f, w * 0.29f, h * 0.84f), CornerRadius(w * 0.055f))) }
                val hand = Path().apply {
                    moveTo(w * 0.37f, h * 0.45f)
                    lineTo(w * 0.51f, h * 0.18f)
                    cubicTo(w * 0.55f, h * 0.12f, w * 0.65f, h * 0.16f, w * 0.62f, h * 0.29f)
                    lineTo(w * 0.59f, h * 0.40f)
                    lineTo(w * 0.79f, h * 0.40f)
                    cubicTo(w * 0.89f, h * 0.40f, w * 0.90f, h * 0.50f, w * 0.87f, h * 0.57f)
                    lineTo(w * 0.80f, h * 0.77f)
                    cubicTo(w * 0.77f, h * 0.83f, w * 0.72f, h * 0.85f, w * 0.64f, h * 0.85f)
                    lineTo(w * 0.41f, h * 0.85f)
                    cubicTo(w * 0.36f, h * 0.85f, w * 0.35f, h * 0.82f, w * 0.35f, h * 0.77f)
                    lineTo(w * 0.35f, h * 0.51f)
                    cubicTo(w * 0.35f, h * 0.48f, w * 0.36f, h * 0.46f, w * 0.37f, h * 0.45f)
                    close()
                }
                if (filled) { drawPath(cuff, tint); drawPath(hand, tint) }
                else { drawPath(cuff, tint, style = thin); drawPath(hand, tint, style = thin) }
            }

            "playlist_play", "queue_music", "playlist_add" -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.64f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.50f, h * 0.72f), sw, StrokeCap.Round)
                if (name == "playlist_add") {
                    drawLine(tint, Offset(w * 0.74f, h * 0.58f), Offset(w * 0.74f, h * 0.82f), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.62f, h * 0.70f), Offset(w * 0.86f, h * 0.70f), sw, StrokeCap.Round)
                } else {
                    val tri = Path().apply { moveTo(w * 0.66f, h * 0.56f); lineTo(w * 0.85f, h * 0.68f); lineTo(w * 0.66f, h * 0.80f); close() }
                    drawPath(tri, color = tint, style = Stroke(sw * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(tri, color = tint)
                }
            }

            "folder", "folder_open", "create_new_folder", "folder_off" -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.30f)
                    quadraticTo(w * 0.14f, h * 0.21f, w * 0.23f, h * 0.21f)
                    lineTo(w * 0.40f, h * 0.21f)
                    lineTo(w * 0.49f, h * 0.31f)
                    lineTo(w * 0.77f, h * 0.31f)
                    quadraticTo(w * 0.86f, h * 0.31f, w * 0.86f, h * 0.40f)
                    lineTo(w * 0.86f, h * 0.71f)
                    quadraticTo(w * 0.86f, h * 0.80f, w * 0.77f, h * 0.80f)
                    lineTo(w * 0.23f, h * 0.80f)
                    quadraticTo(w * 0.14f, h * 0.80f, w * 0.14f, h * 0.71f)
                    close()
                }
                if (filled && name == "folder") drawPath(p, color = tint) else drawPath(p, color = tint, style = thin)
                if (name == "create_new_folder") {
                    drawLine(tint, Offset(w * 0.50f, h * 0.45f), Offset(w * 0.50f, h * 0.67f), sw * 0.88f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.39f, h * 0.56f), Offset(w * 0.61f, h * 0.56f), sw * 0.88f, StrokeCap.Round)
                } else if (name == "folder_off") {
                    drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw, StrokeCap.Round)
                }
            }

            "sort", "filter_list" -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.76f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.70f), Offset(w * 0.66f, h * 0.70f), sw, StrokeCap.Round)
            }

            "swap_vert" -> {
                drawLine(tint, Offset(w * 0.36f, h * 0.76f), Offset(w * 0.36f, h * 0.26f), sw * 0.9f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.22f, h * 0.40f); lineTo(w * 0.36f, h * 0.25f); lineTo(w * 0.50f, h * 0.40f) }, tint, style = thin)
                drawLine(tint, Offset(w * 0.64f, h * 0.24f), Offset(w * 0.64f, h * 0.74f), sw * 0.9f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.50f, h * 0.60f); lineTo(w * 0.64f, h * 0.75f); lineTo(w * 0.78f, h * 0.60f) }, tint, style = thin)
            }

            "grid_view", "apps" -> {
                val s = w * 0.28f; val cr = CornerRadius(w * 0.08f)
                val offs = arrayOf(Offset(w * 0.17f, h * 0.17f), Offset(w * 0.55f, h * 0.17f), Offset(w * 0.17f, h * 0.55f), Offset(w * 0.55f, h * 0.55f))
                offs.forEach { o ->
                    if (filled) drawRoundRect(tint, o, Size(s, s), cr)
                    else drawRoundRect(tint, o, Size(s, s), cr, style = thin)
                }
            }

            "view_list", "view_agenda", "list" -> {
                val cr = CornerRadius(w * 0.08f)
                if (name == "view_agenda") {
                    if (filled) {
                        drawRoundRect(tint, Offset(w * 0.18f, h * 0.20f), Size(w * 0.64f, h * 0.24f), cr)
                        drawRoundRect(tint, Offset(w * 0.18f, h * 0.56f), Size(w * 0.64f, h * 0.24f), cr)
                    } else {
                        drawRoundRect(tint, Offset(w * 0.18f, h * 0.20f), Size(w * 0.64f, h * 0.24f), cr, style = thin)
                        drawRoundRect(tint, Offset(w * 0.18f, h * 0.56f), Size(w * 0.64f, h * 0.24f), cr, style = thin)
                    }
                } else {
                    floatArrayOf(0.28f, 0.50f, 0.72f).forEach { yf ->
                        drawCircle(tint, w * 0.055f, Offset(w * 0.20f, h * yf))
                        drawLine(tint, Offset(w * 0.34f, h * yf), Offset(w * 0.82f, h * yf), sw * 0.9f, StrokeCap.Round)
                    }
                }
            }

            "edit" -> {
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.78f); lineTo(w * 0.26f, h * 0.58f)
                    lineTo(w * 0.66f, h * 0.18f); quadraticTo(w * 0.74f, h * 0.11f, w * 0.82f, h * 0.18f)
                    quadraticTo(w * 0.89f, h * 0.26f, w * 0.82f, h * 0.34f)
                    lineTo(w * 0.42f, h * 0.74f); close()
                }
                if (filled) drawPath(body, color = tint) else drawPath(body, color = tint, style = thin)
            }

            "delete", "delete_sweep" -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.26f), Offset(w * 0.78f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.39f, h * 0.17f), Offset(w * 0.61f, h * 0.17f), sw, StrokeCap.Round)
                val bin = Path().apply {
                    addRoundRect(RoundRect(left = w * 0.26f, top = h * 0.32f, right = w * 0.74f, bottom = h * 0.84f, bottomLeftCornerRadius = CornerRadius(w * 0.10f), bottomRightCornerRadius = CornerRadius(w * 0.10f)))
                }
                drawPath(bin, color = tint, style = thin)
                drawLine(tint, Offset(w * 0.42f, h * 0.46f), Offset(w * 0.42f, h * 0.70f), sw * 0.78f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.58f, h * 0.46f), Offset(w * 0.58f, h * 0.70f), sw * 0.78f, StrokeCap.Round)
            }

            "share" -> {
                val p1 = Offset(w * 0.26f, h * 0.50f); val p2 = Offset(w * 0.72f, h * 0.24f); val p3 = Offset(w * 0.72f, h * 0.76f)
                drawLine(tint, p1, p2, sw * 0.85f, StrokeCap.Round)
                drawLine(tint, p1, p3, sw * 0.85f, StrokeCap.Round)
                drawCircle(tint, w * 0.105f, p1); drawCircle(tint, w * 0.105f, p2); drawCircle(tint, w * 0.105f, p3)
            }

            "info" -> {
                drawCircle(tint, min(w, h) * 0.38f, Offset(w * 0.5f, h * 0.5f), style = thin)
                drawCircle(tint, w * 0.055f, Offset(w * 0.5f, h * 0.33f))
                drawLine(tint, Offset(w * 0.5f, h * 0.47f), Offset(w * 0.5f, h * 0.70f), sw * 0.95f, StrokeCap.Round)
            }

            "warning" -> {
                val tri = Path().apply {
                    moveTo(w * 0.50f, h * 0.17f); lineTo(w * 0.85f, h * 0.80f); lineTo(w * 0.15f, h * 0.80f); close()
                }
                drawPath(tri, color = tint, style = thin)
                drawLine(tint, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.58f), sw * 0.9f, StrokeCap.Round)
                drawCircle(tint, w * 0.048f, Offset(w * 0.50f, h * 0.69f))
            }

            "block" -> {
                drawCircle(tint, min(w, h) * 0.36f, Offset(w * 0.5f, h * 0.5f), style = thin)
                drawLine(tint, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.75f, h * 0.75f), sw * 0.9f, StrokeCap.Round)
            }

            "refresh", "autorenew", "sync", "restart_alt", "restore" -> {
                val r = min(w, h) * 0.33f
                drawArc(tint, startAngle = -35f, sweepAngle = 290f, useCenter = false, topLeft = Offset(w * 0.5f - r, h * 0.5f - r), size = Size(r * 2f, r * 2f), style = st)
                val ah = Path().apply { moveTo(w * 0.66f, h * 0.16f); lineTo(w * 0.78f, h * 0.31f); lineTo(w * 0.60f, h * 0.34f) }
                drawPath(ah, color = tint, style = thin)
            }

            "open_in_new" -> {
                val box = Path().apply {
                    moveTo(w * 0.48f, h * 0.24f); lineTo(w * 0.24f, h * 0.24f)
                    quadraticTo(w * 0.18f, h * 0.24f, w * 0.18f, h * 0.30f); lineTo(w * 0.18f, h * 0.76f)
                    quadraticTo(w * 0.18f, h * 0.82f, w * 0.24f, h * 0.82f); lineTo(w * 0.70f, h * 0.82f)
                    quadraticTo(w * 0.76f, h * 0.82f, w * 0.76f, h * 0.76f); lineTo(w * 0.76f, h * 0.52f)
                }
                drawPath(box, tint, style = thin)
                drawLine(tint, Offset(w * 0.46f, h * 0.54f), Offset(w * 0.80f, h * 0.20f), sw * 0.88f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.60f, h * 0.20f); lineTo(w * 0.80f, h * 0.20f); lineTo(w * 0.80f, h * 0.40f) }, tint, style = thin)
            }

            // === AUDIO / DEVICES / SYSTEM / UPDATES ===
            "headphones" -> {
                drawArc(tint, 180f, 180f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = st)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.50f), Size(w * 0.18f, h * 0.32f), CornerRadius(w * 0.08f))
                drawRoundRect(tint, Offset(w * 0.68f, h * 0.50f), Size(w * 0.18f, h * 0.32f), CornerRadius(w * 0.08f))
            }

            "speaker" -> {
                drawRoundRect(tint, Offset(w * 0.24f, h * 0.14f), Size(w * 0.52f, h * 0.72f), CornerRadius(w * 0.10f), style = thin)
                drawCircle(tint, w * 0.07f, Offset(w * 0.5f, h * 0.33f))
                drawCircle(tint, w * 0.14f, Offset(w * 0.5f, h * 0.63f), style = thin)
            }

            "bluetooth" -> {
                val p = Path().apply {
                    moveTo(w * 0.30f, h * 0.34f); lineTo(w * 0.70f, h * 0.66f); lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.16f); lineTo(w * 0.70f, h * 0.34f); lineTo(w * 0.30f, h * 0.66f)
                }
                drawPath(p, tint, style = thin)
            }

            "volume_up", "volume_down", "volume_off", "volume_mute" -> {
                val body = Path().apply {
                    moveTo(w * 0.16f, h * 0.40f); lineTo(w * 0.32f, h * 0.40f); lineTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.76f); lineTo(w * 0.32f, h * 0.60f); lineTo(w * 0.16f, h * 0.60f); close()
                }
                drawPath(body, tint)
                if (name == "volume_up" || name == "volume_down") {
                    drawArc(tint, -48f, 96f, false, Offset(w * 0.46f, h * 0.34f), Size(w * 0.22f, h * 0.32f), style = thin)
                }
                if (name == "volume_up") {
                    drawArc(tint, -48f, 96f, false, Offset(w * 0.50f, h * 0.22f), Size(w * 0.36f, h * 0.56f), style = thin)
                }
                if (name == "volume_off") {
                    drawLine(tint, Offset(w * 0.62f, h * 0.40f), Offset(w * 0.82f, h * 0.60f), sw * 0.9f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.82f, h * 0.40f), Offset(w * 0.62f, h * 0.60f), sw * 0.9f, StrokeCap.Round)
                }
            }

            "spatial_audio", "surround_sound" -> {
                drawCircle(tint, w * 0.12f, Offset(w * 0.5f, h * 0.5f))
                drawArc(tint, -60f, 120f, false, Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.52f), style = thin)
                drawArc(tint, 120f, 120f, false, Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.52f), style = thin)
                drawArc(tint, -60f, 120f, false, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), style = thin)
                drawArc(tint, 120f, 120f, false, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), style = thin)
            }

            "schedule", "timer", "history" -> {
                drawCircle(tint, min(w, h) * 0.36f, Offset(w * 0.5f, h * 0.52f), style = thin)
                drawLine(tint, Offset(w * 0.5f, h * 0.34f), Offset(w * 0.5f, h * 0.52f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.52f), Offset(w * 0.64f, h * 0.60f), sw * 0.85f, StrokeCap.Round)
                if (name == "timer") drawLine(tint, Offset(w * 0.38f, h * 0.10f), Offset(w * 0.62f, h * 0.10f), sw * 0.9f, StrokeCap.Round)
            }

            "bedtime", "dark_mode" -> {
                val moon = Path().apply {
                    moveTo(w * 0.62f, h * 0.18f)
                    cubicTo(w * 0.26f, h * 0.20f, w * 0.20f, h * 0.72f, w * 0.58f, h * 0.82f)
                    cubicTo(w * 0.72f, h * 0.84f, w * 0.82f, h * 0.76f, w * 0.80f, h * 0.68f)
                    cubicTo(w * 0.54f, h * 0.72f, w * 0.42f, h * 0.42f, w * 0.62f, h * 0.18f)
                    close()
                }
                if (filled) drawPath(moon, tint) else drawPath(moon, tint, style = thin)
            }

            "light_mode" -> {
                if (filled) drawCircle(tint, w * 0.19f, Offset(w * 0.5f, h * 0.5f))
                else drawCircle(tint, w * 0.19f, Offset(w * 0.5f, h * 0.5f), style = thin)
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    drawLine(tint, Offset(w * 0.5f + cos(a).toFloat() * w * 0.29f, h * 0.5f + sin(a).toFloat() * w * 0.29f),
                        Offset(w * 0.5f + cos(a).toFloat() * w * 0.39f, h * 0.5f + sin(a).toFloat() * w * 0.39f), sw * 0.85f, StrokeCap.Round)
                }
            }

            "calendar_month" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.24f), Size(w * 0.68f, h * 0.60f), CornerRadius(w * 0.12f), style = thin)
                drawLine(tint, Offset(w * 0.18f, h * 0.42f), Offset(w * 0.82f, h * 0.42f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.16f), Offset(w * 0.34f, h * 0.30f), sw * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.66f, h * 0.30f), sw * 0.9f, StrokeCap.Round)
            }

            "download", "download_for_offline", "cloud_download", "save", "file_upload", "cloud_upload" -> {
                val up = name == "file_upload" || name == "cloud_upload"
                drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.66f), sw * 0.95f, StrokeCap.Round)
                val head = if (up) {
                    Path().apply { moveTo(w * 0.32f, h * 0.38f); lineTo(w * 0.50f, h * 0.20f); lineTo(w * 0.68f, h * 0.38f) }
                } else {
                    Path().apply { moveTo(w * 0.32f, h * 0.48f); lineTo(w * 0.50f, h * 0.66f); lineTo(w * 0.68f, h * 0.48f) }
                }
                drawPath(head, tint, style = st)
                drawLine(tint, Offset(w * 0.22f, h * 0.80f), Offset(w * 0.78f, h * 0.80f), sw, StrokeCap.Round)
            }

            "cloud", "cloud_queue", "backup" -> {
                val cloud = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    cubicTo(w * 0.12f, h * 0.72f, w * 0.12f, h * 0.48f, w * 0.30f, h * 0.46f)
                    cubicTo(w * 0.34f, h * 0.24f, w * 0.66f, h * 0.24f, w * 0.70f, h * 0.44f)
                    cubicTo(w * 0.88f, h * 0.46f, w * 0.88f, h * 0.72f, w * 0.72f, h * 0.72f)
                    close()
                }
                if (filled && name == "cloud") drawPath(cloud, tint) else drawPath(cloud, tint, style = thin)
            }

            "system_update", "install_mobile", "smartphone", "update" -> {
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.14f), Size(w * 0.48f, h * 0.72f), CornerRadius(w * 0.10f), style = thin)
                drawLine(tint, Offset(w * 0.42f, h * 0.76f), Offset(w * 0.58f, h * 0.76f), sw * 0.75f, StrokeCap.Round)
                if (name != "smartphone") {
                    drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.58f), sw * 0.8f, StrokeCap.Round)
                    drawPath(Path().apply { moveTo(w * 0.39f, h * 0.48f); lineTo(w * 0.50f, h * 0.59f); lineTo(w * 0.61f, h * 0.48f) }, tint, style = thin)
                }
            }

            "auto_awesome", "star" -> {
                val star = Path().apply {
                    moveTo(w * 0.50f, h * 0.15f)
                    quadraticTo(w * 0.54f, h * 0.46f, w * 0.85f, h * 0.50f)
                    quadraticTo(w * 0.54f, h * 0.54f, w * 0.50f, h * 0.85f)
                    quadraticTo(w * 0.46f, h * 0.54f, w * 0.15f, h * 0.50f)
                    quadraticTo(w * 0.46f, h * 0.46f, w * 0.50f, h * 0.15f)
                    close()
                }
                if (filled) drawPath(star, tint) else drawPath(star, tint, style = thin)
            }

            "bolt" -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.14f); lineTo(w * 0.24f, h * 0.54f); lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.86f); lineTo(w * 0.76f, h * 0.46f); lineTo(w * 0.50f, h * 0.46f); close()
                }
                if (filled) drawPath(bolt, tint) else drawPath(bolt, tint, style = thin)
            }

            "palette" -> {
                drawCircle(tint, min(w, h) * 0.36f, Offset(w * 0.5f, h * 0.5f), style = thin)
                drawCircle(tint, w * 0.065f, Offset(w * 0.36f, h * 0.38f))
                drawCircle(tint, w * 0.065f, Offset(w * 0.58f, h * 0.34f))
                drawCircle(tint, w * 0.065f, Offset(w * 0.66f, h * 0.54f))
                drawCircle(tint, w * 0.065f, Offset(w * 0.40f, h * 0.64f))
            }

            "blur_on" -> {
                val pts = arrayOf(
                    Offset(0.32f, 0.32f), Offset(0.50f, 0.24f), Offset(0.68f, 0.32f),
                    Offset(0.24f, 0.50f), Offset(0.50f, 0.50f), Offset(0.76f, 0.50f),
                    Offset(0.32f, 0.68f), Offset(0.50f, 0.76f), Offset(0.68f, 0.68f),
                )
                pts.forEachIndexed { idx, p ->
                    val r = if (idx == 4) w * 0.08f else w * 0.052f
                    drawCircle(tint.copy(alpha = tint.alpha * (if (idx == 4) 1f else 0.72f)), r, Offset(w * p.x, h * p.y))
                }
            }

            "text_fields" -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.66f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.26f), Offset(w * 0.42f, h * 0.78f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.60f, h * 0.52f), Offset(w * 0.84f, h * 0.52f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.52f), Offset(w * 0.72f, h * 0.78f), sw * 0.85f, StrokeCap.Round)
            }

            "rounded_corner" -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.22f); lineTo(w * 0.50f, h * 0.22f)
                    quadraticTo(w * 0.78f, h * 0.22f, w * 0.78f, h * 0.50f)
                    lineTo(w * 0.78f, h * 0.78f)
                }
                drawPath(p, tint, style = st)
            }

            "notifications", "notifications_off" -> {
                val bell = Path().apply {
                    moveTo(w * 0.24f, h * 0.66f)
                    lineTo(w * 0.28f, h * 0.42f)
                    cubicTo(w * 0.28f, h * 0.18f, w * 0.72f, h * 0.18f, w * 0.72f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.66f); close()
                }
                drawPath(bell, tint, style = thin)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.41f, h * 0.66f), Size(w * 0.18f, h * 0.16f), style = thin)
                if (name == "notifications_off") drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.9f, StrokeCap.Round)
            }

            "security" -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.82f, h * 0.26f)
                    cubicTo(w * 0.82f, h * 0.56f, w * 0.68f, h * 0.76f, w * 0.50f, h * 0.86f)
                    cubicTo(w * 0.32f, h * 0.76f, w * 0.18f, h * 0.56f, w * 0.18f, h * 0.26f); close()
                }
                if (filled) drawPath(shield, tint) else drawPath(shield, tint, style = thin)
            }

            "storage" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.20f), CornerRadius(w * 0.08f), style = thin)
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.58f), Size(w * 0.68f, h * 0.20f), CornerRadius(w * 0.08f), style = thin)
                drawCircle(tint, w * 0.045f, Offset(w * 0.30f, h * 0.32f))
                drawCircle(tint, w * 0.045f, Offset(w * 0.30f, h * 0.68f))
            }

            "speed" -> {
                drawArc(tint, 150f, 240f, false, Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.72f), style = thin)
                drawLine(tint, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.68f, h * 0.38f), sw * 0.95f, StrokeCap.Round)
                drawCircle(tint, w * 0.06f, Offset(w * 0.50f, h * 0.56f))
            }

            "vibration" -> {
                drawRoundRect(tint, Offset(w * 0.34f, h * 0.22f), Size(w * 0.32f, h * 0.56f), CornerRadius(w * 0.08f), style = thin)
                drawLine(tint, Offset(w * 0.18f, h * 0.36f), Offset(w * 0.18f, h * 0.64f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.82f, h * 0.36f), Offset(w * 0.82f, h * 0.64f), sw * 0.8f, StrokeCap.Round)
            }

            "visibility", "visibility_off" -> {
                val eye = Path().apply {
                    moveTo(w * 0.12f, h * 0.50f)
                    cubicTo(w * 0.28f, h * 0.24f, w * 0.72f, h * 0.24f, w * 0.88f, h * 0.50f)
                    cubicTo(w * 0.72f, h * 0.76f, w * 0.28f, h * 0.76f, w * 0.12f, h * 0.50f); close()
                }
                drawPath(eye, tint, style = thin)
                drawCircle(tint, w * 0.11f, Offset(w * 0.50f, h * 0.50f))
                if (name == "visibility_off") drawLine(tint, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), sw * 0.9f, StrokeCap.Round)
            }

            "lock" -> {
                drawArc(tint, 180f, 180f, false, Offset(w * 0.30f, h * 0.18f), Size(w * 0.40f, h * 0.38f), style = thin)
                val body = RoundRect(Rect(w * 0.22f, h * 0.42f, w * 0.78f, h * 0.84f), CornerRadius(w * 0.12f))
                if (filled) {
                    val outer = Path().apply { addRoundRect(body) }
                    val hr = w * 0.068f
                    val hole = Path().apply { addOval(Rect(w * 0.50f - hr, h * 0.62f - hr, w * 0.50f + hr, h * 0.62f + hr)) }
                    drawPath(Path().apply { op(outer, hole, PathOperation.Difference) }, tint)
                } else {
                    drawPath(Path().apply { addRoundRect(body) }, tint, style = thin)
                    drawCircle(tint, w * 0.06f, Offset(w * 0.50f, h * 0.62f))
                }
            }

            "language" -> {
                val c = Offset(w * 0.5f, h * 0.5f); val r = min(w, h) * 0.36f
                drawCircle(tint, r, c, style = thin)
                drawOval(tint, Offset(w * 0.34f, h * 0.14f), Size(w * 0.32f, h * 0.72f), style = thin)
                drawLine(tint, Offset(w * 0.15f, h * 0.50f), Offset(w * 0.85f, h * 0.50f), sw * 0.72f, StrokeCap.Round)
            }

            "pets" -> {
                drawCircle(tint, w * 0.135f, Offset(w * 0.50f, h * 0.63f))
                drawCircle(tint, w * 0.07f, Offset(w * 0.26f, h * 0.44f))
                drawCircle(tint, w * 0.075f, Offset(w * 0.39f, h * 0.28f))
                drawCircle(tint, w * 0.075f, Offset(w * 0.61f, h * 0.28f))
                drawCircle(tint, w * 0.07f, Offset(w * 0.74f, h * 0.44f))
            }

            "lightbulb" -> {
                val bulb = Path().apply {
                    addOval(Rect(w * 0.26f, h * 0.16f, w * 0.74f, h * 0.64f))
                }
                drawPath(bulb, tint, style = thin)
                drawLine(tint, Offset(w * 0.38f, h * 0.74f), Offset(w * 0.62f, h * 0.74f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.84f), Offset(w * 0.58f, h * 0.84f), sw * 0.85f, StrokeCap.Round)
            }

            "science" -> {
                val flask = Path().apply {
                    moveTo(w * 0.40f, h * 0.18f); lineTo(w * 0.60f, h * 0.18f)
                    lineTo(w * 0.58f, h * 0.44f); lineTo(w * 0.80f, h * 0.78f)
                    quadraticTo(w * 0.82f, h * 0.84f, w * 0.74f, h * 0.84f)
                    lineTo(w * 0.26f, h * 0.84f)
                    quadraticTo(w * 0.18f, h * 0.84f, w * 0.20f, h * 0.78f)
                    lineTo(w * 0.42f, h * 0.44f); close()
                }
                drawPath(flask, tint, style = thin)
            }

            "widgets" -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.18f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.08f), style = thin)
                drawRoundRect(tint, Offset(w * 0.54f, h * 0.54f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.08f), style = thin)
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.54f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.08f), style = thin)
                drawCircle(tint, w * 0.135f, Offset(w * 0.68f, h * 0.32f), style = thin)
            }

            "touch_app", "high_quality", "bug_report", "select_all" -> {
                // Clean soft rounded geometric fallback matching Oxytocin aesthetic
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.20f), Size(w * 0.64f, h * 0.60f), CornerRadius(w * 0.16f), style = thin)
                if (name == "high_quality") {
                    drawLine(tint, Offset(w * 0.34f, h * 0.38f), Offset(w * 0.34f, h * 0.62f), sw * 0.85f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.46f, h * 0.38f), Offset(w * 0.46f, h * 0.62f), sw * 0.85f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.46f, h * 0.50f), sw * 0.85f, StrokeCap.Round)
                    drawCircle(tint, w * 0.09f, Offset(w * 0.64f, h * 0.50f), style = thin)
                } else {
                    drawCircle(tint, w * 0.11f, Offset(w * 0.50f, h * 0.50f))
                }
            }

            else -> {
                // Any remaining icon falls through cleanly
            }
        }
    }
    return true
}

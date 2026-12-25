/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Unified softly-rounded geometric vector icon system for Oxytocin.
 * Dispatched centrally from RhythmIcon.kt so every screen (Home, Library, Settings,
 * Artist/Album details, Player, Signal Path, Search, Labs, Updates, and sheets)
 * shares one cohesive visual language with zero native Material font leakage.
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

private fun DrawScope.strokeStyle(factor: Float = 0.080f): Stroke {
    val sw = min(size.width, size.height) * factor
    return Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

/**
 * Builds a rounded-end capsule polygon connecting (ax, ay) to (bx, by) with half-width [r].
 * Used for crisp compound-path cutouts via [PathOperation.Difference] (zero alpha-clearing hacks).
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

/**
 * Constructs a closed polygon with true quadratic-bezier rounded vertices clamped safely
 * to each adjacent edge length, eliminating thick-stroke triangle bloat.
 */
internal fun roundedPolygonPath(points: List<Offset>, cornerRadius: Float): Path {
    val path = Path()
    val count = points.size
    if (count < 3) return path
    for (i in 0 until count) {
        val prev = points[(i - 1 + count) % count]
        val curr = points[i]
        val next = points[(i + 1) % count]
        val v1x = prev.x - curr.x
        val v1y = prev.y - curr.y
        val v2x = next.x - curr.x
        val v2y = next.y - curr.y
        val l1 = hypot(v1x, v1y).coerceAtLeast(1e-4f)
        val l2 = hypot(v2x, v2y).coerceAtLeast(1e-4f)
        val r = min(cornerRadius, min(l1, l2) * 0.44f)
        val p1 = Offset(curr.x + (v1x / l1) * r, curr.y + (v1y / l1) * r)
        val p2 = Offset(curr.x + (v2x / l2) * r, curr.y + (v2y / l2) * r)
        if (i == 0) path.moveTo(p1.x, p1.y) else path.lineTo(p1.x, p1.y)
        path.quadraticTo(curr.x, curr.y, p2.x, p2.y)
    }
    path.close()
    return path
}

/**
 * Constructs a precision symmetric multi-tooth gear using smooth angular lobe ramps.
 */
private fun precisionGearPath(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    teeth: Int = 8,
): Path {
    val path = Path()
    val step = (2.0 * PI) / teeth
    for (i in 0 until teeth) {
        val base = i * step
        val a0 = base - step * 0.24
        val a1 = base - step * 0.14
        val a2 = base + step * 0.14
        val a3 = base + step * 0.24
        val a4 = base + step * 0.50
        val p0 = Offset(cx + (cos(a0) * innerR).toFloat(), cy + (sin(a0) * innerR).toFloat())
        val p1 = Offset(cx + (cos(a1) * outerR).toFloat(), cy + (sin(a1) * outerR).toFloat())
        val p2 = Offset(cx + (cos(a2) * outerR).toFloat(), cy + (sin(a2) * outerR).toFloat())
        val p3 = Offset(cx + (cos(a3) * innerR).toFloat(), cy + (sin(a3) * innerR).toFloat())
        val p4 = Offset(cx + (cos(a4) * innerR).toFloat(), cy + (sin(a4) * innerR).toFloat())
        if (i == 0) path.moveTo(p0.x, p0.y) else path.lineTo(p0.x, p0.y)
        path.quadraticTo(
            cx + (cos((a0 + a1) * 0.5) * (innerR + (outerR - innerR) * 0.45f)).toFloat(),
            cy + (sin((a0 + a1) * 0.5) * (innerR + (outerR - innerR) * 0.45f)).toFloat(),
            p1.x, p1.y,
        )
        path.lineTo(p2.x, p2.y)
        path.quadraticTo(
            cx + (cos((a2 + a3) * 0.5) * (innerR + (outerR - innerR) * 0.45f)).toFloat(),
            cy + (sin((a2 + a3) * 0.5) * (innerR + (outerR - innerR) * 0.45f)).toFloat(),
            p3.x, p3.y,
        )
        path.lineTo(p4.x, p4.y)
    }
    path.close()
    return path
}

private fun DrawScope.drawMiniGlyphA(x: Float, y: Float, size: Float, tint: Color, sw: Float) {
    val p = Path().apply {
        moveTo(x, y + size)
        lineTo(x + size * 0.45f, y)
        lineTo(x + size * 0.9f, y + size)
    }
    drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(tint, Offset(x + size * 0.2f, y + size * 0.66f), Offset(x + size * 0.7f, y + size * 0.66f), sw, StrokeCap.Round)
}

private val SUPPORTED_OXY_ICONS = setOf(
    // Core Navigation & Chrome
    "home", "library_music", "search", "settings",
    "arrow_back", "arrow_back_ios", "arrow_back_ios_new", "arrow_forward", "arrow_forward_ios",
    "chevron_right", "chevron_left", "keyboard_arrow_down", "keyboard_arrow_up",
    "expand_more", "expand_less", "arrow_upward", "arrow_downward", "arrow_drop_down",
    "close", "clear", "check", "check_circle", "add", "add_circle", "remove", "remove_circle_outline",
    "refresh", "autorenew", "sync", "sync_alt", "sync_disabled", "restart_alt", "restore",
    "restore_from_trash", "compare_arrows", "swap_horiz", "rotate_right",
    "more_vert", "more_horiz", "menu", "drag_handle", "reorder", "unfold_less", "unfold_more", "library_actions",
    // Dock, Layout & View Controls
    "dock_to_bottom", "dock_to_left", "dock_to_right", "fullscreen", "zoom_out_map",
    "tab", "view_carousel", "view_column", "grid_on", "grid_view", "view_list", "view_agenda", "list", "apps",
    "vertical_align_top", "center_focus_weak", "align_horizontal_left", "align_horizontal_right",
    "format_align_center", "format_bold", "format_size", "format_quote", "format_list_numbered",
    "sort", "sort_by_alpha", "swap_vert", "filter_list", "linear_scale", "select_all",
    "check_box", "check_box_outline_blank", "radio_button_checked", "radio_button_unchecked",
    "toggle_off", "toggle_on", "checklist", "deselect",
    // Media, Library & Content
    "music_note", "audiotrack", "audio_file", "music_off", "music_video", "album", "person", "group", "artist",
    "people", "person_pin", "perm_contact_calendar", "favorite", "favorite_border", "thumb_up",
    "queue_music", "playlist_play", "playlist_add", "playlist_add_check_circle", "playlist_remove",
    "queue_play_next", "add_to_queue", "library_add", "bookmark", "bookmark_add",
    "folder", "folder_open", "create_new_folder", "folder_off", "folder_special", "folder_zip",
    "image", "wallpaper", "font_download", "portrait", "photo_size_select_large",
    "auto_stories", "description", "lyrics", "subtitles", "translate", "label", "label_off",
    // Transport & Playback
    "play_arrow", "play_circle", "play_circle_filled", "pause", "stop", "stop_circle",
    "skip_next", "skip_previous", "fast_forward", "forward_10", "replay_10", "replay",
    "shuffle", "shuffle_on", "repeat", "repeat_one",
    "equalizer", "graphic_eq", "tune", "speed", "pace", "timelapse", "piano", "waves",
    "bass_boost", "compress", "settings_input_component", "record_voice_over",
    "spatial_audio", "spatial_audio_off", "surround_sound", "hearing", "mic_off",
    "volume_up", "volume_down", "volume_off", "volume_mute", "fiber_manual_record",
    "motion_photos_on", "motion_photos_off", "video_settings", "slideshow", "animation",
    // Editing & File Operations
    "edit", "edit_note", "drive_file_rename_outline", "delete", "delete_sweep", "delete_forever", "delete_outline",
    "auto_delete", "content_copy", "content_cut", "content_paste", "file_open",
    "share", "info", "warning", "error", "help", "help_outline", "block", "not_interested", "open_in_new",
    "download", "download_for_offline", "download_done", "cloud_download", "save",
    "upload", "upload_file", "file_upload", "cloud_upload", "system_update_alt",
    "cloud", "cloud_queue", "cloud_sync", "cloud_off", "cloud_circle", "backup",
    "push_pin", "pin", "link", "link_off", "start", "exit_to_app", "login",
    // Devices, Signal & Connectivity
    "headphones", "headset_mic", "earbuds", "speaker", "speaker_group", "directions_car",
    "bluetooth", "bluetooth_connected", "usb", "cast", "cast_connected",
    "wifi", "wifi_off", "wifi_find", "signal_cellular_alt", "radar", "radio",
    "route", "hub", "device_hub", "memory", "developer_board", "dns", "sensors", "monitor_heart",
    "smartphone", "phone_android", "tablet", "battery_saver", "mobile_friendly",
    "perm_device_information", "dynamic_feed", "storage", "sd_storage", "database", "data_usage", "table_chart",
    "system_update", "install_mobile", "update", "power_settings_new",
    // Visual, HDR, Themes & Shapes
    "hdr_on", "palette", "color_lens", "colorize", "gradient", "tonality", "opacity",
    "layers", "blur_on", "lens_blur", "style", "flare", "text_fields", "rounded_corner",
    "dark_mode", "light_mode", "wb_sunny", "wb_twilight", "nightlight_round", "nights_stay", "bedtime",
    "water_drop", "spa", "thermostat", "local_florist", "eco", "park",
    "circle", "crop_square", "pentagon", "diamond", "change_history", "interests",
    // Charts, Time & Calendar
    "bar_chart", "show_chart", "trending_up", "insert_chart", "insights", "candlestick_chart", "auto_graph",
    "schedule", "timer", "history", "hourglass_empty",
    "calendar_month", "calendar_today", "today", "date_range", "edit_calendar",
    "event", "event_available", "event_repeat", "local_fire_department", "whatshot",
    // System, Security, Gestures & Extras
    "notifications", "notifications_off", "security", "verified", "verified_user", "lock",
    "key", "gavel", "code", "public", "language", "place", "build", "extension", "extension_off",
    "science", "bug_report", "running_with_errors", "high_quality", "auto_awesome", "stars", "star",
    "bolt", "vibration", "touch_app", "visibility", "visibility_off", "widgets", "pets", "lightbulb",
    "tips_and_updates", "new_releases", "recommend", "explore", "category", "chat", "message",
    "psychology", "theater_comedy", "waving_hand", "gamepad", "cookie", "cake", "coffee", "local_cafe",
    "celebration", "workspace_premium", "all_inclusive", "flight_takeoff", "merge_type", "call_split",
    "ads_click", "swipe", "swipe_down", "swipe_left", "swipe_right", "swipe_up", "swipe_vertical", "gesture",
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
        val m = min(w, h)
        val sw = m * 0.080f
        val st = strokeStyle(0.080f)
        val thin = strokeStyle(0.073f)
        val bold = strokeStyle(0.092f)
        val cx = w * 0.5f
        val cy = h * 0.5f

        drawOxytocinNavAndChrome(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy) ||
            drawOxytocinTransport(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy) ||
            drawOxytocinLibrary(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy) ||
            drawOxytocinEditing(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy) ||
            drawOxytocinDevices(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy) ||
            drawOxytocinVisualAndTime(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy) ||
            drawOxytocinSystemMisc(name, filled, tint, w, h, m, sw, st, thin, bold, cx, cy)
    }
    return true
}

private fun DrawScope.drawOxytocinNavAndChrome(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === FLAGSHIP NAVIGATION / DOCK ===
            "home" -> {
                val house = Path().apply {
                    moveTo(w * 0.16f, h * 0.44f)
                    quadraticTo(w * 0.16f, h * 0.385f, w * 0.215f, h * 0.34f)
                    lineTo(w * 0.445f, h * 0.165f)
                    quadraticTo(w * 0.50f, h * 0.125f, w * 0.555f, h * 0.165f)
                    lineTo(w * 0.785f, h * 0.34f)
                    quadraticTo(w * 0.84f, h * 0.385f, w * 0.84f, h * 0.44f)
                    lineTo(w * 0.84f, h * 0.725f)
                    quadraticTo(w * 0.84f, h * 0.855f, w * 0.71f, h * 0.855f)
                    lineTo(w * 0.29f, h * 0.855f)
                    quadraticTo(w * 0.16f, h * 0.855f, w * 0.16f, h * 0.725f)
                    close()
                }
                if (filled) {
                    val door = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = w * 0.415f,
                                top = h * 0.565f,
                                right = w * 0.585f,
                                bottom = h * 0.88f,
                                topLeftCornerRadius = CornerRadius(w * 0.085f),
                                topRightCornerRadius = CornerRadius(w * 0.085f),
                                bottomLeftCornerRadius = CornerRadius.Zero,
                                bottomRightCornerRadius = CornerRadius.Zero,
                            )
                        )
                    }
                    drawPath(Path().apply { op(house, door, PathOperation.Difference) }, color = tint)
                } else {
                    drawPath(house, color = tint, style = st)
                    val doorArch = Path().apply {
                        moveTo(w * 0.42f, h * 0.85f)
                        lineTo(w * 0.42f, h * 0.655f)
                        quadraticTo(w * 0.42f, h * 0.575f, w * 0.50f, h * 0.575f)
                        quadraticTo(w * 0.58f, h * 0.575f, w * 0.58f, h * 0.655f)
                        lineTo(w * 0.58f, h * 0.85f)
                    }
                    drawPath(doorArch, color = tint, style = thin)
                }
            }

            "library_music" -> {
                val cap = Path().apply {
                    moveTo(w * 0.26f, h * 0.175f)
                    lineTo(w * 0.74f, h * 0.175f)
                }
                drawPath(cap, color = tint.copy(alpha = tint.alpha * 0.68f), style = st)
                val front = Path().apply {
                    addRoundRect(RoundRect(Rect(w * 0.15f, h * 0.29f, w * 0.85f, h * 0.86f), CornerRadius(w * 0.15f)))
                }
                if (filled) {
                    val noteCut = Path().apply {
                        addOval(Rect(w * 0.355f, h * 0.60f, w * 0.515f, h * 0.74f))
                        addRoundRect(RoundRect(Rect(w * 0.485f, h * 0.41f, w * 0.55f, h * 0.68f), CornerRadius(w * 0.032f)))
                        addPath(
                            Path().apply {
                                moveTo(w * 0.49f, h * 0.41f)
                                lineTo(w * 0.635f, h * 0.45f)
                                quadraticTo(w * 0.665f, h * 0.46f, w * 0.65f, h * 0.495f)
                                quadraticTo(w * 0.64f, h * 0.52f, w * 0.61f, h * 0.51f)
                                lineTo(w * 0.49f, h * 0.478f)
                                close()
                            }
                        )
                    }
                    drawPath(Path().apply { op(front, noteCut, PathOperation.Difference) }, color = tint)
                } else {
                    drawPath(front, color = tint, style = st)
                    drawOval(tint, Offset(w * 0.36f, h * 0.605f), Size(w * 0.15f, h * 0.13f))
                    drawLine(tint, Offset(w * 0.49f, h * 0.665f), Offset(w * 0.49f, h * 0.445f), sw * 0.88f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.49f, h * 0.445f), Offset(w * 0.62f, h * 0.485f), sw * 0.88f, StrokeCap.Round)
                }
            }

            "search" -> {
                val c = Offset(w * 0.435f, h * 0.435f)
                val r = m * 0.275f
                drawCircle(tint, r, c, style = if (filled) bold else st)
                drawLine(
                    tint,
                    Offset(c.x + r * 0.707f, c.y + r * 0.707f),
                    Offset(w * 0.835f, h * 0.835f),
                    if (filled) m * 0.095f else sw,
                    StrokeCap.Round,
                )
            }

            "settings" -> {
                val gear = precisionGearPath(cx, cy, m * 0.415f, m * 0.315f, teeth = 8)
                if (filled) {
                    val hole = Path().apply {
                        val hr = m * 0.145f
                        addOval(Rect(cx - hr, cy - hr, cx + hr, cy + hr))
                    }
                    drawPath(Path().apply { op(gear, hole, PathOperation.Difference) }, color = tint)
                } else {
                    drawPath(gear, color = tint, style = thin)
                    drawCircle(tint, m * 0.14f, Offset(cx, cy), style = thin)
                }
            }

            // === ARROWS / CHEVRONS / CHROME ===
            "arrow_back", "arrow_back_ios", "arrow_back_ios_new" -> {
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.24f)
                    lineTo(w * 0.28f, h * 0.50f)
                    lineTo(w * 0.56f, h * 0.76f)
                }
                drawPath(p, color = tint, style = if (name == "arrow_back") st else bold)
                if (name == "arrow_back") {
                    drawLine(tint, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), sw, StrokeCap.Round)
                }
            }

            "arrow_forward" -> {
                val p = Path().apply {
                    moveTo(w * 0.44f, h * 0.24f)
                    lineTo(w * 0.72f, h * 0.50f)
                    lineTo(w * 0.44f, h * 0.76f)
                }
                drawPath(p, color = tint, style = st)
                drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.70f, h * 0.50f), sw, StrokeCap.Round)
            }

            "chevron_right", "arrow_forward_ios" -> {
                drawPath(
                    Path().apply { moveTo(w * 0.39f, h * 0.24f); lineTo(w * 0.65f, h * 0.50f); lineTo(w * 0.39f, h * 0.76f) },
                    tint,
                    style = bold,
                )
            }

            "chevron_left" -> {
                drawPath(
                    Path().apply { moveTo(w * 0.61f, h * 0.24f); lineTo(w * 0.35f, h * 0.50f); lineTo(w * 0.61f, h * 0.76f) },
                    tint,
                    style = bold,
                )
            }

            "keyboard_arrow_down", "expand_more" -> {
                drawPath(
                    Path().apply { moveTo(w * 0.25f, h * 0.38f); lineTo(w * 0.50f, h * 0.63f); lineTo(w * 0.75f, h * 0.38f) },
                    tint,
                    style = bold,
                )
            }

            "keyboard_arrow_up", "expand_less" -> {
                drawPath(
                    Path().apply { moveTo(w * 0.25f, h * 0.62f); lineTo(w * 0.50f, h * 0.37f); lineTo(w * 0.75f, h * 0.62f) },
                    tint,
                    style = bold,
                )
            }

            "arrow_drop_down" -> {
                val tri = roundedPolygonPath(
                    listOf(Offset(w * 0.30f, h * 0.42f), Offset(w * 0.70f, h * 0.42f), Offset(w * 0.50f, h * 0.65f)),
                    m * 0.045f,
                )
                drawPath(tri, tint)
            }

            "arrow_upward" -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.78f), Offset(w * 0.50f, h * 0.25f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.27f, h * 0.47f); lineTo(w * 0.50f, h * 0.23f); lineTo(w * 0.73f, h * 0.47f) }, tint, style = st)
            }

            "arrow_downward" -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.75f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.27f, h * 0.53f); lineTo(w * 0.50f, h * 0.77f); lineTo(w * 0.73f, h * 0.53f) }, tint, style = st)
            }

            "close", "clear" -> {
                drawLine(tint, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), m * 0.088f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.26f, h * 0.74f), m * 0.088f, StrokeCap.Round)
            }

            "check" -> {
                drawPath(
                    Path().apply { moveTo(w * 0.22f, h * 0.52f); lineTo(w * 0.42f, h * 0.72f); lineTo(w * 0.78f, h * 0.30f) },
                    tint,
                    style = bold,
                )
            }

            "check_circle" -> {
                val r = m * 0.38f
                if (filled) {
                    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
                    val hr = m * 0.048f
                    val tickCut = Path().apply {
                        addPath(capsuleSegment(w * 0.33f, h * 0.51f, w * 0.45f, h * 0.63f, hr))
                        addPath(capsuleSegment(w * 0.45f, h * 0.63f, w * 0.69f, h * 0.38f, hr))
                    }
                    drawPath(Path().apply { op(outer, tickCut, PathOperation.Difference) }, color = tint)
                } else {
                    drawCircle(tint, r, Offset(cx, cy), style = st)
                    drawPath(Path().apply { moveTo(w * 0.32f, h * 0.51f); lineTo(w * 0.45f, h * 0.64f); lineTo(w * 0.70f, h * 0.37f) }, tint, style = st)
                }
            }

            "add" -> {
                drawLine(tint, Offset(cx, h * 0.22f), Offset(cx, h * 0.78f), m * 0.088f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), m * 0.088f, StrokeCap.Round)
            }

            "add_circle" -> {
                val r = m * 0.37f
                if (filled) {
                    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
                    val cut = Path().apply {
                        addPath(capsuleSegment(cx, h * 0.32f, cx, h * 0.68f, m * 0.046f))
                        addPath(capsuleSegment(w * 0.32f, cy, w * 0.68f, cy, m * 0.046f))
                    }
                    drawPath(Path().apply { op(outer, cut, PathOperation.Difference) }, tint)
                } else {
                    drawCircle(tint, r, Offset(cx, cy), style = st)
                    drawLine(tint, Offset(cx, h * 0.33f), Offset(cx, h * 0.67f), sw * 0.92f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.33f, cy), Offset(w * 0.67f, cy), sw * 0.92f, StrokeCap.Round)
                }
            }

            "remove" -> {
                drawLine(tint, Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), m * 0.088f, StrokeCap.Round)
            }

            "remove_circle_outline" -> {
                drawCircle(tint, m * 0.37f, Offset(cx, cy), style = st)
                drawLine(tint, Offset(w * 0.33f, cy), Offset(w * 0.67f, cy), sw * 0.92f, StrokeCap.Round)
            }

            "more_vert" -> {
                val r = m * 0.075f
                drawCircle(tint, r, Offset(cx, h * 0.24f))
                drawCircle(tint, r, Offset(cx, cy))
                drawCircle(tint, r, Offset(cx, h * 0.76f))
            }

            "more_horiz" -> {
                val r = m * 0.075f
                drawCircle(tint, r, Offset(w * 0.24f, cy))
                drawCircle(tint, r, Offset(cx, cy))
                drawCircle(tint, r, Offset(w * 0.76f, cy))
            }

            "library_actions" -> {
                // Sleek dual-slider tune icon with crisp balanced circular knobs
                val sw = m * 0.088f
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val yTop = h * 0.34f
                val yBot = h * 0.66f
                drawLine(tint, Offset(w * 0.20f, yTop), Offset(w * 0.56f, yTop), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, yTop), Offset(w * 0.82f, yTop), sw, StrokeCap.Round)
                drawCircle(tint, m * 0.095f, Offset(w * 0.65f, yTop), style = stroke)
                drawLine(tint, Offset(w * 0.20f, yBot), Offset(w * 0.28f, yBot), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.46f, yBot), Offset(w * 0.82f, yBot), sw, StrokeCap.Round)
                drawCircle(tint, m * 0.095f, Offset(w * 0.37f, yBot), style = stroke)
            }

            "menu" -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.28f), Offset(w * 0.82f, h * 0.28f), m * 0.078f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, cy), Offset(w * 0.82f, cy), m * 0.078f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.72f), Offset(w * 0.82f, h * 0.72f), m * 0.078f, StrokeCap.Round)
            }

            "drag_handle", "reorder" -> {
                val ys = if (name == "drag_handle") floatArrayOf(0.41f, 0.59f) else floatArrayOf(0.28f, 0.50f, 0.72f)
                ys.forEach { yf ->
                    drawLine(tint, Offset(w * 0.20f, h * yf), Offset(w * 0.80f, h * yf), sw, StrokeCap.Round)
                }
            }

            "unfold_more", "unfold_less" -> {
                if (name == "unfold_more") {
                    drawPath(Path().apply { moveTo(w * 0.32f, h * 0.40f); lineTo(cx, h * 0.20f); lineTo(w * 0.68f, h * 0.40f) }, tint, style = st)
                    drawPath(Path().apply { moveTo(w * 0.32f, h * 0.60f); lineTo(cx, h * 0.80f); lineTo(w * 0.68f, h * 0.60f) }, tint, style = st)
                } else {
                    drawPath(Path().apply { moveTo(w * 0.32f, h * 0.22f); lineTo(cx, h * 0.42f); lineTo(w * 0.68f, h * 0.22f) }, tint, style = st)
                    drawPath(Path().apply { moveTo(w * 0.32f, h * 0.78f); lineTo(cx, h * 0.58f); lineTo(w * 0.68f, h * 0.78f) }, tint, style = st)
                }
            }

        else -> return false
    }
    return true
}

private fun DrawScope.drawOxytocinTransport(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === TRANSPORT / PLAYBACK ===
            "play_arrow" -> {
                val tri = roundedPolygonPath(
                    listOf(Offset(w * 0.28f, h * 0.19f), Offset(w * 0.82f, cy), Offset(w * 0.28f, h * 0.81f)),
                    m * 0.085f,
                )
                drawPath(tri, color = tint)
            }

            "play_circle", "play_circle_filled" -> {
                val r = m * 0.39f
                val tri = roundedPolygonPath(
                    listOf(Offset(w * 0.42f, h * 0.34f), Offset(w * 0.69f, cy), Offset(w * 0.42f, h * 0.66f)),
                    m * 0.055f,
                )
                if (filled || name == "play_circle_filled") {
                    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
                    drawPath(Path().apply { op(outer, tri, PathOperation.Difference) }, color = tint)
                } else {
                    drawCircle(tint, r, Offset(cx, cy), style = st)
                    drawPath(tri, color = tint)
                }
            }

            "pause" -> {
                val bw = w * 0.19f; val bh = h * 0.60f; val top = (h - bh) * 0.5f; val cr = CornerRadius(bw * 0.5f)
                drawRoundRect(tint, Offset(w * 0.25f, top), Size(bw, bh), cr)
                drawRoundRect(tint, Offset(w * 0.56f, top), Size(bw, bh), cr)
            }

            "stop" -> {
                drawRoundRect(tint, Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.52f), CornerRadius(w * 0.14f))
            }

            "stop_circle" -> {
                val r = m * 0.38f
                if (filled) {
                    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
                    val sq = Path().apply { addRoundRect(RoundRect(Rect(w * 0.36f, h * 0.36f, w * 0.64f, h * 0.64f), CornerRadius(w * 0.06f))) }
                    drawPath(Path().apply { op(outer, sq, PathOperation.Difference) }, tint)
                } else {
                    drawCircle(tint, r, Offset(cx, cy), style = st)
                    drawRoundRect(tint, Offset(w * 0.36f, h * 0.36f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f))
                }
            }

            "skip_next" -> {
                val tri = roundedPolygonPath(
                    listOf(Offset(w * 0.20f, h * 0.23f), Offset(w * 0.64f, cy), Offset(w * 0.20f, h * 0.77f)),
                    m * 0.065f,
                )
                drawPath(tri, color = tint)
                drawRoundRect(tint, Offset(w * 0.70f, h * 0.23f), Size(w * 0.12f, h * 0.54f), CornerRadius(w * 0.06f))
            }

            "skip_previous" -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.23f), Size(w * 0.12f, h * 0.54f), CornerRadius(w * 0.06f))
                val tri = roundedPolygonPath(
                    listOf(Offset(w * 0.80f, h * 0.23f), Offset(w * 0.36f, cy), Offset(w * 0.80f, h * 0.77f)),
                    m * 0.065f,
                )
                drawPath(tri, color = tint)
            }

            "fast_forward" -> {
                val t1 = roundedPolygonPath(
                    listOf(Offset(w * 0.16f, h * 0.28f), Offset(w * 0.49f, cy), Offset(w * 0.16f, h * 0.72f)),
                    m * 0.055f,
                )
                val t2 = roundedPolygonPath(
                    listOf(Offset(w * 0.50f, h * 0.28f), Offset(w * 0.84f, cy), Offset(w * 0.50f, h * 0.72f)),
                    m * 0.055f,
                )
                drawPath(t1, tint); drawPath(t2, tint)
            }

            "shuffle", "shuffle_on" -> {
                val p1 = Path().apply {
                    moveTo(w * 0.17f, h * 0.32f)
                    cubicTo(w * 0.43f, h * 0.32f, w * 0.51f, h * 0.68f, w * 0.79f, h * 0.68f)
                }
                val p2 = Path().apply {
                    moveTo(w * 0.17f, h * 0.68f)
                    cubicTo(w * 0.43f, h * 0.68f, w * 0.51f, h * 0.32f, w * 0.79f, h * 0.32f)
                }
                drawPath(p1, color = tint, style = st)
                drawPath(p2, color = tint, style = st)
                drawPath(Path().apply { moveTo(w * 0.68f, h * 0.22f); lineTo(w * 0.81f, h * 0.32f); lineTo(w * 0.68f, h * 0.42f) }, tint, style = st)
                drawPath(Path().apply { moveTo(w * 0.68f, h * 0.58f); lineTo(w * 0.81f, h * 0.68f); lineTo(w * 0.68f, h * 0.78f) }, tint, style = st)
                if (name == "shuffle_on") {
                    drawCircle(tint, m * 0.05f, Offset(cx, h * 0.88f))
                }
            }

            "repeat", "repeat_one" -> {
                val topLoop = Path().apply {
                    moveTo(w * 0.18f, h * 0.48f)
                    lineTo(w * 0.18f, h * 0.39f)
                    quadraticTo(w * 0.18f, h * 0.28f, w * 0.30f, h * 0.28f)
                    lineTo(w * 0.77f, h * 0.28f)
                }
                val bottomLoop = Path().apply {
                    moveTo(w * 0.82f, h * 0.52f)
                    lineTo(w * 0.82f, h * 0.61f)
                    quadraticTo(w * 0.82f, h * 0.72f, w * 0.70f, h * 0.72f)
                    lineTo(w * 0.23f, h * 0.72f)
                }
                drawPath(topLoop, tint, style = thin)
                drawPath(bottomLoop, tint, style = thin)
                drawPath(Path().apply { moveTo(w * 0.66f, h * 0.18f); lineTo(w * 0.79f, h * 0.28f); lineTo(w * 0.66f, h * 0.38f) }, tint, style = thin)
                drawPath(Path().apply { moveTo(w * 0.34f, h * 0.62f); lineTo(w * 0.21f, h * 0.72f); lineTo(w * 0.34f, h * 0.82f) }, tint, style = thin)
                if (name == "repeat_one") {
                    drawLine(tint, Offset(cx + w * 0.01f, h * 0.40f), Offset(cx + w * 0.01f, h * 0.60f), sw * 0.92f, StrokeCap.Round)
                    drawLine(tint, Offset(cx - w * 0.06f, h * 0.45f), Offset(cx + w * 0.01f, h * 0.40f), sw * 0.82f, StrokeCap.Round)
                }
            }

            "replay", "replay_10", "forward_10" -> {
                val r = m * 0.32f
                val fwd = name == "forward_10"
                drawArc(
                    tint,
                    startAngle = if (fwd) 215f else -35f,
                    sweepAngle = if (fwd) 275f else 275f,
                    useCenter = false,
                    topLeft = Offset(cx - r, h * 0.54f - r),
                    size = Size(r * 2f, r * 2f),
                    style = thin,
                )
                if (fwd) {
                    drawPath(Path().apply { moveTo(w * 0.35f, h * 0.16f); lineTo(w * 0.22f, h * 0.29f); lineTo(w * 0.40f, h * 0.33f) }, tint, style = thin)
                } else {
                    drawPath(Path().apply { moveTo(w * 0.65f, h * 0.16f); lineTo(w * 0.78f, h * 0.29f); lineTo(w * 0.60f, h * 0.33f) }, tint, style = thin)
                }
                if (name == "replay_10" || name == "forward_10") {
                    drawLine(tint, Offset(w * 0.41f, h * 0.45f), Offset(w * 0.41f, h * 0.64f), sw * 0.80f, StrokeCap.Round)
                    drawOval(tint, Offset(w * 0.50f, h * 0.45f), Size(w * 0.14f, h * 0.19f), style = Stroke(sw * 0.76f))
                }
            }

            "lyrics", "subtitles" -> {
                // Distinct rounded quote/speech bubble with two horizontal lyric bars inside
                val bubble = Path().apply {
                    moveTo(w * 0.26f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.18f)
                    quadraticTo(w * 0.86f, h * 0.18f, w * 0.86f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.59f)
                    quadraticTo(w * 0.86f, h * 0.71f, w * 0.74f, h * 0.71f)
                    lineTo(w * 0.38f, h * 0.71f)
                    lineTo(w * 0.23f, h * 0.83f)
                    quadraticTo(w * 0.18f, h * 0.86f, w * 0.18f, h * 0.80f)
                    lineTo(w * 0.18f, h * 0.69f)
                    quadraticTo(w * 0.14f, h * 0.66f, w * 0.14f, h * 0.59f)
                    lineTo(w * 0.14f, h * 0.30f)
                    quadraticTo(w * 0.14f, h * 0.18f, w * 0.26f, h * 0.18f)
                    close()
                }
                if (filled) {
                    val barsCut = Path().apply {
                        addPath(capsuleSegment(w * 0.30f, h * 0.38f, w * 0.70f, h * 0.38f, m * 0.042f))
                        addPath(capsuleSegment(w * 0.30f, h * 0.53f, w * 0.58f, h * 0.53f, m * 0.042f))
                    }
                    drawPath(Path().apply { op(bubble, barsCut, PathOperation.Difference) }, tint)
                } else {
                    drawPath(bubble, tint, style = thin)
                    drawLine(tint, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.70f, h * 0.38f), sw * 0.84f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.30f, h * 0.53f), Offset(w * 0.58f, h * 0.53f), sw * 0.84f, StrokeCap.Round)
                }
            }

            "equalizer", "graphic_eq", "bar_chart" -> {
                val bars = when (name) {
                    "graphic_eq" -> floatArrayOf(0.28f, 0.56f, 0.82f, 0.46f, 0.64f)
                    "bar_chart" -> floatArrayOf(0.38f, 0.78f, 0.58f)
                    else -> floatArrayOf(0.46f, 0.82f, 0.58f)
                }
                val xs = if (name == "graphic_eq") floatArrayOf(0.18f, 0.34f, 0.50f, 0.66f, 0.82f) else floatArrayOf(0.24f, 0.50f, 0.76f)
                if (name == "bar_chart") {
                    bars.indices.forEach { i ->
                        drawLine(tint, Offset(w * xs[i], h * 0.80f), Offset(w * xs[i], h * (0.80f - bars[i] * 0.62f)), sw * 1.25f, StrokeCap.Round)
                    }
                } else {
                    bars.indices.forEach { i ->
                        val half = bars[i] * h * 0.35f
                        drawLine(tint, Offset(w * xs[i], cy - half), Offset(w * xs[i], cy + half), sw * (if (name == "graphic_eq") 0.95f else 1.2f), StrokeCap.Round)
                    }
                }
            }

            "tune", "settings_input_component" -> {
                val ys = floatArrayOf(0.28f, 0.50f, 0.72f)
                val knobs = floatArrayOf(0.36f, 0.66f, 0.44f)
                for (i in 0..2) {
                    drawLine(tint.copy(alpha = tint.alpha * 0.65f), Offset(w * 0.16f, h * ys[i]), Offset(w * 0.84f, h * ys[i]), sw * 0.86f, StrokeCap.Round)
                    drawCircle(tint, m * 0.088f, Offset(w * knobs[i], h * ys[i]))
                }
            }

        else -> return false
    }
    return true
}

private fun DrawScope.drawOxytocinLibrary(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === LIBRARY / MEDIA ===
            "music_note", "audiotrack", "audio_file", "music_video" -> {
                drawCircle(tint, m * 0.145f, Offset(w * 0.36f, h * 0.70f))
                drawLine(tint, Offset(w * 0.48f, h * 0.68f), Offset(w * 0.48f, h * 0.22f), sw * 1.04f, StrokeCap.Round)
                drawPath(
                    Path().apply {
                        moveTo(w * 0.48f, h * 0.22f)
                        cubicTo(w * 0.66f, h * 0.26f, w * 0.76f, h * 0.34f, w * 0.72f, h * 0.48f)
                    },
                    tint,
                    style = bold,
                )
                if (name == "music_video") {
                    drawRoundRect(tint, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.64f), CornerRadius(w * 0.14f), style = thin)
                }
            }

            "music_off" -> {
                drawCircle(tint, m * 0.125f, Offset(w * 0.38f, h * 0.70f))
                drawLine(tint, Offset(w * 0.48f, h * 0.68f), Offset(w * 0.48f, h * 0.24f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.48f, h * 0.24f), Offset(w * 0.69f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.96f, StrokeCap.Round)
            }

            "album" -> {
                val r = m * 0.38f
                if (filled) {
                    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
                    val holeR = r * 0.34f
                    val hole = Path().apply { addOval(Rect(cx - holeR, cy - holeR, cx + holeR, cy + holeR)) }
                    drawPath(Path().apply { op(outer, hole, PathOperation.Difference) }, tint)
                } else {
                    drawCircle(tint, r, Offset(cx, cy), style = st)
                    drawCircle(tint, r * 0.30f, Offset(cx, cy), style = thin)
                }
                drawCircle(tint, r * 0.10f, Offset(cx, cy))
            }

            "person", "artist", "person_pin", "perm_contact_calendar" -> {
                if (filled) {
                    drawCircle(tint, m * 0.165f, Offset(cx, h * 0.32f))
                    val body = Path().apply {
                        moveTo(w * 0.20f, h * 0.80f)
                        cubicTo(w * 0.20f, h * 0.56f, w * 0.80f, h * 0.56f, w * 0.80f, h * 0.80f)
                        close()
                    }
                    drawPath(body, tint)
                } else {
                    drawCircle(tint, m * 0.16f, Offset(cx, h * 0.32f), style = st)
                    val body = Path().apply {
                        moveTo(w * 0.21f, h * 0.80f)
                        cubicTo(w * 0.21f, h * 0.57f, w * 0.79f, h * 0.57f, w * 0.79f, h * 0.80f)
                    }
                    drawPath(body, tint, style = st)
                }
                if (name == "person_pin" || name == "perm_contact_calendar") {
                    drawRoundRect(tint, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), CornerRadius(w * 0.18f), style = thin)
                }
            }

            "group", "people" -> {
                drawCircle(tint, m * 0.125f, Offset(w * 0.36f, h * 0.35f), style = thin)
                drawCircle(tint.copy(alpha = tint.alpha * 0.72f), m * 0.105f, Offset(w * 0.67f, h * 0.39f), style = thin)
                drawPath(Path().apply { moveTo(w * 0.15f, h * 0.76f); cubicTo(w * 0.15f, h * 0.56f, w * 0.57f, h * 0.56f, w * 0.57f, h * 0.76f) }, tint, style = thin)
                drawPath(Path().apply { moveTo(w * 0.58f, h * 0.76f); cubicTo(w * 0.62f, h * 0.60f, w * 0.86f, h * 0.60f, w * 0.86f, h * 0.76f) }, tint.copy(alpha = tint.alpha * 0.72f), style = thin)
            }

            "favorite", "favorite_border" -> {
                val heart = Path().apply {
                    moveTo(cx, h * 0.80f)
                    cubicTo(w * 0.14f, h * 0.56f, w * 0.14f, h * 0.24f, w * 0.35f, h * 0.24f)
                    cubicTo(w * 0.44f, h * 0.24f, w * 0.48f, h * 0.30f, cx, h * 0.35f)
                    cubicTo(w * 0.52f, h * 0.30f, w * 0.56f, h * 0.24f, w * 0.65f, h * 0.24f)
                    cubicTo(w * 0.86f, h * 0.24f, w * 0.86f, h * 0.56f, cx, h * 0.80f)
                    close()
                }
                if (filled && name != "favorite_border") drawPath(heart, tint) else drawPath(heart, tint, style = st)
            }

            "thumb_up" -> {
                val cuff = Path().apply { addRoundRect(RoundRect(Rect(w * 0.14f, h * 0.45f, w * 0.29f, h * 0.83f), CornerRadius(w * 0.055f))) }
                val hand = Path().apply {
                    moveTo(w * 0.37f, h * 0.45f)
                    lineTo(w * 0.51f, h * 0.19f)
                    cubicTo(w * 0.55f, h * 0.13f, w * 0.65f, h * 0.17f, w * 0.62f, h * 0.29f)
                    lineTo(w * 0.59f, h * 0.40f)
                    lineTo(w * 0.78f, h * 0.40f)
                    cubicTo(w * 0.87f, h * 0.40f, w * 0.88f, h * 0.50f, w * 0.85f, h * 0.57f)
                    lineTo(w * 0.79f, h * 0.76f)
                    cubicTo(w * 0.76f, h * 0.82f, w * 0.71f, h * 0.84f, w * 0.64f, h * 0.84f)
                    lineTo(w * 0.41f, h * 0.84f)
                    cubicTo(w * 0.36f, h * 0.84f, w * 0.35f, h * 0.81f, w * 0.35f, h * 0.76f)
                    lineTo(w * 0.35f, h * 0.51f)
                    cubicTo(w * 0.35f, h * 0.48f, w * 0.36f, h * 0.46f, w * 0.37f, h * 0.45f)
                    close()
                }
                if (filled) { drawPath(cuff, tint); drawPath(hand, tint) }
                else { drawPath(cuff, tint, style = thin); drawPath(hand, tint, style = thin) }
            }

            "playlist_play", "queue_music", "playlist_add", "playlist_remove",
            "queue_play_next", "add_to_queue", "playlist_add_check_circle", "library_add" -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.48f, h * 0.72f), sw, StrokeCap.Round)
                when (name) {
                    "playlist_add", "add_to_queue", "library_add", "queue_play_next" -> {
                        drawLine(tint, Offset(w * 0.73f, h * 0.57f), Offset(w * 0.73f, h * 0.83f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.60f, h * 0.70f), Offset(w * 0.86f, h * 0.70f), sw, StrokeCap.Round)
                    }
                    "playlist_remove" -> {
                        drawLine(tint, Offset(w * 0.61f, h * 0.70f), Offset(w * 0.85f, h * 0.70f), sw, StrokeCap.Round)
                    }
                    "playlist_add_check_circle" -> {
                        drawPath(Path().apply { moveTo(w * 0.58f, h * 0.71f); lineTo(w * 0.68f, h * 0.81f); lineTo(w * 0.86f, h * 0.60f) }, tint, style = st)
                    }
                    else -> {
                        val tri = roundedPolygonPath(
                            listOf(Offset(w * 0.64f, h * 0.56f), Offset(w * 0.85f, h * 0.68f), Offset(w * 0.64f, h * 0.80f)),
                            m * 0.036f,
                        )
                        drawPath(tri, color = tint)
                    }
                }
            }

            "bookmark", "bookmark_add" -> {
                val bm = Path().apply {
                    moveTo(w * 0.26f, h * 0.22f)
                    quadraticTo(w * 0.26f, h * 0.14f, w * 0.34f, h * 0.14f)
                    lineTo(w * 0.66f, h * 0.14f)
                    quadraticTo(w * 0.74f, h * 0.14f, w * 0.74f, h * 0.22f)
                    lineTo(w * 0.74f, h * 0.84f)
                    lineTo(cx, h * 0.68f)
                    lineTo(w * 0.26f, h * 0.84f)
                    close()
                }
                if (filled && name == "bookmark") drawPath(bm, tint) else drawPath(bm, tint, style = thin)
                if (name == "bookmark_add") {
                    drawLine(tint, Offset(cx, h * 0.32f), Offset(cx, h * 0.52f), sw * 0.82f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.40f, h * 0.42f), Offset(w * 0.60f, h * 0.42f), sw * 0.82f, StrokeCap.Round)
                }
            }

            "folder", "folder_open", "create_new_folder", "folder_off", "folder_special", "folder_zip" -> {
                val p = Path().apply {
                    moveTo(w * 0.15f, h * 0.30f)
                    quadraticTo(w * 0.15f, h * 0.21f, w * 0.24f, h * 0.21f)
                    lineTo(w * 0.40f, h * 0.21f)
                    lineTo(w * 0.48f, h * 0.31f)
                    lineTo(w * 0.76f, h * 0.31f)
                    quadraticTo(w * 0.85f, h * 0.31f, w * 0.85f, h * 0.40f)
                    lineTo(w * 0.85f, h * 0.71f)
                    quadraticTo(w * 0.85f, h * 0.80f, w * 0.76f, h * 0.80f)
                    lineTo(w * 0.24f, h * 0.80f)
                    quadraticTo(w * 0.15f, h * 0.80f, w * 0.15f, h * 0.71f)
                    close()
                }
                if (filled && name == "folder") drawPath(p, tint) else drawPath(p, tint, style = thin)
                when (name) {
                    "create_new_folder" -> {
                        drawLine(tint, Offset(cx, h * 0.46f), Offset(cx, h * 0.66f), sw * 0.86f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.40f, h * 0.56f), Offset(w * 0.60f, h * 0.56f), sw * 0.86f, StrokeCap.Round)
                    }
                    "folder_off" -> drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw, StrokeCap.Round)
                    "folder_special" -> drawCircle(tint, m * 0.08f, Offset(cx, h * 0.56f))
                    "folder_zip" -> {
                        drawLine(tint, Offset(w * 0.56f, h * 0.36f), Offset(w * 0.56f, h * 0.72f), sw * 0.82f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.48f, h * 0.48f), Offset(w * 0.64f, h * 0.48f), sw * 0.72f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.48f, h * 0.60f), Offset(w * 0.64f, h * 0.60f), sw * 0.72f, StrokeCap.Round)
                    }
                }
            }

            "sort" -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, cy), Offset(w * 0.64f, cy), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.70f), Offset(w * 0.44f, h * 0.70f), sw, StrokeCap.Round)
            }

            "filter_list" -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.27f, cy), Offset(w * 0.73f, cy), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.39f, h * 0.70f), Offset(w * 0.61f, h * 0.70f), sw, StrokeCap.Round)
            }

            "sort_by_alpha" -> {
                drawMiniGlyphA(w * 0.16f, h * 0.34f, m * 0.30f, tint, sw * 0.85f)
                drawLine(tint, Offset(w * 0.56f, h * 0.36f), Offset(w * 0.82f, h * 0.36f), sw * 0.86f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.82f, h * 0.36f), Offset(w * 0.56f, h * 0.64f), sw * 0.86f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.56f, h * 0.64f), Offset(w * 0.82f, h * 0.64f), sw * 0.86f, StrokeCap.Round)
            }

            "format_list_numbered" -> {
                floatArrayOf(0.28f, 0.50f, 0.72f).forEachIndexed { idx, yf ->
                    drawCircle(tint, m * 0.048f, Offset(w * 0.21f, h * yf))
                    drawLine(tint, Offset(w * 0.36f, h * yf), Offset(w * (0.82f - idx * 0.03f), h * yf), sw * 0.9f, StrokeCap.Round)
                }
            }

            "swap_vert" -> {
                drawLine(tint, Offset(w * 0.36f, h * 0.76f), Offset(w * 0.36f, h * 0.26f), sw * 0.9f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.22f, h * 0.40f); lineTo(w * 0.36f, h * 0.25f); lineTo(w * 0.50f, h * 0.40f) }, tint, style = thin)
                drawLine(tint, Offset(w * 0.64f, h * 0.24f), Offset(w * 0.64f, h * 0.74f), sw * 0.9f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.50f, h * 0.60f); lineTo(w * 0.64f, h * 0.75f); lineTo(w * 0.78f, h * 0.60f) }, tint, style = thin)
            }

            "swap_horiz", "compare_arrows", "sync_alt" -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.36f), Offset(w * 0.78f, h * 0.36f), sw * 0.88f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.64f, h * 0.24f); lineTo(w * 0.79f, h * 0.36f); lineTo(w * 0.64f, h * 0.48f) }, tint, style = thin)
                drawLine(tint, Offset(w * 0.80f, h * 0.64f), Offset(w * 0.22f, h * 0.64f), sw * 0.88f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.36f, h * 0.52f); lineTo(w * 0.21f, h * 0.64f); lineTo(w * 0.36f, h * 0.76f) }, tint, style = thin)
            }

            "grid_view", "apps", "grid_on" -> {
                if (name == "grid_on") {
                    drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(w * 0.12f), style = thin)
                    drawLine(tint, Offset(w * 0.39f, h * 0.16f), Offset(w * 0.39f, h * 0.84f), sw * 0.7f)
                    drawLine(tint, Offset(w * 0.61f, h * 0.16f), Offset(w * 0.61f, h * 0.84f), sw * 0.7f)
                    drawLine(tint, Offset(w * 0.16f, h * 0.39f), Offset(w * 0.84f, h * 0.39f), sw * 0.7f)
                    drawLine(tint, Offset(w * 0.16f, h * 0.61f), Offset(w * 0.84f, h * 0.61f), sw * 0.7f)
                } else {
                    val s = w * 0.28f; val cr = CornerRadius(w * 0.085f)
                    arrayOf(Offset(w * 0.17f, h * 0.17f), Offset(w * 0.55f, h * 0.17f), Offset(w * 0.17f, h * 0.55f), Offset(w * 0.55f, h * 0.55f)).forEach { o ->
                        if (filled) drawRoundRect(tint, o, Size(s, s), cr) else drawRoundRect(tint, o, Size(s, s), cr, style = thin)
                    }
                }
            }

            "view_list", "view_agenda", "list", "checklist" -> {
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
                        if (name == "checklist") {
                            drawPath(Path().apply { moveTo(w * 0.15f, h * yf); lineTo(w * 0.21f, h * (yf + 0.06f)); lineTo(w * 0.30f, h * (yf - 0.06f)) }, tint, style = thin)
                        } else {
                            drawCircle(tint, m * 0.052f, Offset(w * 0.21f, h * yf))
                        }
                        drawLine(tint, Offset(w * 0.37f, h * yf), Offset(w * 0.82f, h * yf), sw * 0.88f, StrokeCap.Round)
                    }
                }
            }

            "dock_to_bottom", "dock_to_left", "dock_to_right", "tab", "view_carousel", "view_column" -> {
                drawRoundRect(tint, Offset(w * 0.15f, h * 0.19f), Size(w * 0.70f, h * 0.62f), CornerRadius(w * 0.13f), style = thin)
                when (name) {
                    "dock_to_bottom" -> drawRoundRect(tint, Offset(w * 0.25f, h * 0.61f), Size(w * 0.50f, h * 0.11f), CornerRadius(w * 0.055f))
                    "dock_to_left" -> drawRoundRect(tint, Offset(w * 0.24f, h * 0.28f), Size(w * 0.16f, h * 0.44f), CornerRadius(w * 0.06f))
                    "dock_to_right" -> drawRoundRect(tint, Offset(w * 0.60f, h * 0.28f), Size(w * 0.16f, h * 0.44f), CornerRadius(w * 0.06f))
                    "tab" -> drawLine(tint, Offset(w * 0.48f, h * 0.20f), Offset(w * 0.48f, h * 0.37f), sw * 0.82f)
                    "view_carousel" -> {
                        drawRoundRect(tint, Offset(w * 0.36f, h * 0.28f), Size(w * 0.28f, h * 0.44f), CornerRadius(w * 0.06f))
                    }
                    "view_column" -> {
                        drawLine(tint, Offset(w * 0.39f, h * 0.21f), Offset(w * 0.39f, h * 0.79f), sw * 0.78f)
                        drawLine(tint, Offset(w * 0.61f, h * 0.21f), Offset(w * 0.61f, h * 0.79f), sw * 0.78f)
                    }
                }
            }

            "fullscreen", "zoom_out_map" -> {
                drawPath(Path().apply { moveTo(w * 0.20f, h * 0.40f); lineTo(w * 0.20f, h * 0.20f); lineTo(w * 0.40f, h * 0.20f) }, tint, style = st)
                drawPath(Path().apply { moveTo(w * 0.60f, h * 0.20f); lineTo(w * 0.80f, h * 0.20f); lineTo(w * 0.80f, h * 0.40f) }, tint, style = st)
                drawPath(Path().apply { moveTo(w * 0.80f, h * 0.60f); lineTo(w * 0.80f, h * 0.80f); lineTo(w * 0.60f, h * 0.80f) }, tint, style = st)
                drawPath(Path().apply { moveTo(w * 0.40f, h * 0.80f); lineTo(w * 0.20f, h * 0.80f); lineTo(w * 0.20f, h * 0.60f) }, tint, style = st)
                if (name == "zoom_out_map") {
                    drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.38f, h * 0.38f), sw * 0.8f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.62f, h * 0.38f), sw * 0.8f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.38f, h * 0.62f), sw * 0.8f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.78f, h * 0.78f), Offset(w * 0.62f, h * 0.62f), sw * 0.8f, StrokeCap.Round)
                }
            }

        else -> return false
    }
    return true
}

private fun DrawScope.drawOxytocinEditing(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === EDITING / ACTIONS / STATUS ===
            "edit", "edit_note", "drive_file_rename_outline" -> {
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.78f); lineTo(w * 0.26f, h * 0.58f)
                    lineTo(w * 0.65f, h * 0.19f); quadraticTo(w * 0.73f, h * 0.12f, w * 0.81f, h * 0.19f)
                    quadraticTo(w * 0.88f, h * 0.27f, w * 0.81f, h * 0.35f)
                    lineTo(w * 0.42f, h * 0.74f); close()
                }
                if (filled && name == "edit") drawPath(body, tint) else drawPath(body, tint, style = thin)
                if (name == "drive_file_rename_outline" || name == "edit_note") {
                    drawLine(tint, Offset(w * 0.20f, h * 0.84f), Offset(w * 0.80f, h * 0.84f), sw * 0.85f, StrokeCap.Round)
                }
            }

            "delete", "delete_sweep", "delete_forever", "delete_outline", "auto_delete", "restore_from_trash" -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.26f), Offset(w * 0.78f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.39f, h * 0.17f), Offset(w * 0.61f, h * 0.17f), sw, StrokeCap.Round)
                val bin = Path().apply {
                    addRoundRect(RoundRect(left = w * 0.26f, top = h * 0.32f, right = w * 0.74f, bottom = h * 0.84f, bottomLeftCornerRadius = CornerRadius(w * 0.11f), bottomRightCornerRadius = CornerRadius(w * 0.11f)))
                }
                drawPath(bin, color = tint, style = thin)
                when (name) {
                    "delete_forever" -> {
                        drawLine(tint, Offset(w * 0.41f, h * 0.49f), Offset(w * 0.59f, h * 0.67f), sw * 0.8f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.59f, h * 0.49f), Offset(w * 0.41f, h * 0.67f), sw * 0.8f, StrokeCap.Round)
                    }
                    "restore_from_trash" -> {
                        drawLine(tint, Offset(cx, h * 0.69f), Offset(cx, h * 0.45f), sw * 0.82f, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.40f, h * 0.55f); lineTo(cx, h * 0.45f); lineTo(w * 0.60f, h * 0.55f) }, tint, style = thin)
                    }
                    else -> {
                        drawLine(tint, Offset(w * 0.42f, h * 0.46f), Offset(w * 0.42f, h * 0.70f), sw * 0.78f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.58f, h * 0.46f), Offset(w * 0.58f, h * 0.70f), sw * 0.78f, StrokeCap.Round)
                    }
                }
            }

            "content_copy", "content_paste", "file_open", "description" -> {
                drawRoundRect(tint, Offset(w * 0.28f, h * 0.24f), Size(w * 0.52f, h * 0.62f), CornerRadius(w * 0.10f), style = thin)
                if (name == "content_copy") {
                    val back = Path().apply {
                        moveTo(w * 0.20f, h * 0.70f); lineTo(w * 0.20f, h * 0.22f)
                        quadraticTo(w * 0.20f, h * 0.14f, w * 0.28f, h * 0.14f); lineTo(w * 0.64f, h * 0.14f)
                    }
                    drawPath(back, tint.copy(alpha = tint.alpha * 0.72f), style = thin)
                } else if (name == "content_paste") {
                    drawRoundRect(tint, Offset(w * 0.42f, h * 0.14f), Size(w * 0.24f, h * 0.14f), CornerRadius(w * 0.05f))
                } else {
                    drawLine(tint, Offset(w * 0.40f, h * 0.44f), Offset(w * 0.68f, h * 0.44f), sw * 0.76f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.40f, h * 0.60f), Offset(w * 0.62f, h * 0.60f), sw * 0.76f, StrokeCap.Round)
                }
            }

            "content_cut" -> {
                drawCircle(tint, m * 0.11f, Offset(w * 0.30f, h * 0.68f), style = thin)
                drawCircle(tint, m * 0.11f, Offset(w * 0.70f, h * 0.68f), style = thin)
                drawLine(tint, Offset(w * 0.37f, h * 0.60f), Offset(w * 0.70f, h * 0.22f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.63f, h * 0.60f), Offset(w * 0.30f, h * 0.22f), sw * 0.85f, StrokeCap.Round)
            }

            "share" -> {
                val p1 = Offset(w * 0.26f, cy); val p2 = Offset(w * 0.72f, h * 0.24f); val p3 = Offset(w * 0.72f, h * 0.76f)
                drawLine(tint, p1, p2, sw * 0.84f, StrokeCap.Round)
                drawLine(tint, p1, p3, sw * 0.84f, StrokeCap.Round)
                drawCircle(tint, m * 0.105f, p1); drawCircle(tint, m * 0.105f, p2); drawCircle(tint, m * 0.105f, p3)
            }

            "info", "error", "help", "help_outline" -> {
                drawCircle(tint, m * 0.38f, Offset(cx, cy), style = thin)
                when (name) {
                    "info" -> {
                        drawCircle(tint, m * 0.052f, Offset(cx, h * 0.33f))
                        drawLine(tint, Offset(cx, h * 0.47f), Offset(cx, h * 0.70f), sw * 0.92f, StrokeCap.Round)
                    }
                    "error" -> {
                        drawLine(tint, Offset(cx, h * 0.31f), Offset(cx, h * 0.54f), sw * 0.92f, StrokeCap.Round)
                        drawCircle(tint, m * 0.050f, Offset(cx, h * 0.67f))
                    }
                    else -> {
                        val q = Path().apply {
                            moveTo(w * 0.40f, h * 0.39f)
                            cubicTo(w * 0.40f, h * 0.26f, w * 0.62f, h * 0.26f, w * 0.62f, h * 0.39f)
                            cubicTo(w * 0.62f, h * 0.49f, cx, h * 0.50f, cx, h * 0.57f)
                        }
                        drawPath(q, tint, style = thin)
                        drawCircle(tint, m * 0.048f, Offset(cx, h * 0.69f))
                    }
                }
            }

            "warning" -> {
                val tri = roundedPolygonPath(
                    listOf(Offset(cx, h * 0.17f), Offset(w * 0.85f, h * 0.80f), Offset(w * 0.15f, h * 0.80f)),
                    m * 0.075f,
                )
                drawPath(tri, tint, style = thin)
                drawLine(tint, Offset(cx, h * 0.40f), Offset(cx, h * 0.58f), sw * 0.9f, StrokeCap.Round)
                drawCircle(tint, m * 0.048f, Offset(cx, h * 0.69f))
            }

            "block", "not_interested" -> {
                drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                drawLine(tint, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.75f, h * 0.75f), sw * 0.88f, StrokeCap.Round)
            }

            "refresh", "autorenew", "sync", "restart_alt", "restore", "rotate_right", "sync_disabled" -> {
                val r = m * 0.32f
                drawArc(tint, startAngle = -35f, sweepAngle = 288f, useCenter = false, topLeft = Offset(cx - r, cy - r), size = Size(r * 2f, r * 2f), style = st)
                drawPath(Path().apply { moveTo(w * 0.66f, h * 0.16f); lineTo(w * 0.78f, h * 0.31f); lineTo(w * 0.60f, h * 0.34f) }, tint, style = thin)
                if (name == "sync_disabled") {
                    drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.95f, StrokeCap.Round)
                }
            }

            "open_in_new", "exit_to_app", "login" -> {
                val box = Path().apply {
                    moveTo(w * 0.48f, h * 0.24f); lineTo(w * 0.24f, h * 0.24f)
                    quadraticTo(w * 0.18f, h * 0.24f, w * 0.18f, h * 0.30f); lineTo(w * 0.18f, h * 0.76f)
                    quadraticTo(w * 0.18f, h * 0.82f, w * 0.24f, h * 0.82f); lineTo(w * 0.70f, h * 0.82f)
                    quadraticTo(w * 0.76f, h * 0.82f, w * 0.76f, h * 0.76f); lineTo(w * 0.76f, h * 0.52f)
                }
                drawPath(box, tint, style = thin)
                if (name == "open_in_new") {
                    drawLine(tint, Offset(w * 0.46f, h * 0.54f), Offset(w * 0.80f, h * 0.20f), sw * 0.86f, StrokeCap.Round)
                    drawPath(Path().apply { moveTo(w * 0.60f, h * 0.20f); lineTo(w * 0.80f, h * 0.20f); lineTo(w * 0.80f, h * 0.40f) }, tint, style = thin)
                } else if (name == "login") {
                    drawLine(tint, Offset(w * 0.16f, cy), Offset(w * 0.60f, cy), sw * 0.86f, StrokeCap.Round)
                    drawPath(Path().apply { moveTo(w * 0.45f, h * 0.36f); lineTo(w * 0.61f, cy); lineTo(w * 0.45f, h * 0.64f) }, tint, style = thin)
                } else {
                    drawLine(tint, Offset(w * 0.40f, cy), Offset(w * 0.84f, cy), sw * 0.86f, StrokeCap.Round)
                    drawPath(Path().apply { moveTo(w * 0.68f, h * 0.36f); lineTo(w * 0.84f, cy); lineTo(w * 0.68f, h * 0.64f) }, tint, style = thin)
                }
            }

            "check_box", "check_box_outline_blank", "deselect", "select_all" -> {
                val rect = RoundRect(Rect(w * 0.18f, h * 0.18f, w * 0.82f, h * 0.82f), CornerRadius(w * 0.15f))
                if (name == "check_box") {
                    val outer = Path().apply { addRoundRect(rect) }
                    val hr = m * 0.048f
                    val tickCut = Path().apply {
                        addPath(capsuleSegment(w * 0.33f, h * 0.51f, w * 0.45f, h * 0.63f, hr))
                        addPath(capsuleSegment(w * 0.45f, h * 0.63f, w * 0.68f, h * 0.37f, hr))
                    }
                    drawPath(Path().apply { op(outer, tickCut, PathOperation.Difference) }, tint)
                } else if (name == "select_all") {
                    drawPath(Path().apply { addRoundRect(rect) }, tint, style = thin)
                    drawRoundRect(tint, Offset(w * 0.34f, h * 0.34f), Size(w * 0.32f, h * 0.32f), CornerRadius(w * 0.07f))
                } else {
                    drawPath(Path().apply { addRoundRect(rect) }, tint, style = st)
                    if (name == "deselect") {
                        drawLine(tint, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.84f, h * 0.84f), sw * 0.85f, StrokeCap.Round)
                    }
                }
            }

            "radio_button_checked", "radio_button_unchecked" -> {
                drawCircle(tint, m * 0.37f, Offset(cx, cy), style = st)
                if (name == "radio_button_checked") drawCircle(tint, m * 0.18f, Offset(cx, cy))
            }

            "toggle_on", "toggle_off" -> {
                if (name == "toggle_on") {
                    val outer = Path().apply { addRoundRect(RoundRect(Rect(w * 0.12f, h * 0.28f, w * 0.88f, h * 0.72f), CornerRadius(h * 0.22f))) }
                    val hole = Path().apply { addOval(Rect(w * 0.52f, h * 0.35f, w * 0.82f, h * 0.65f)) }
                    drawPath(Path().apply { op(outer, hole, PathOperation.Difference) }, tint)
                } else {
                    drawRoundRect(tint, Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.44f), CornerRadius(h * 0.22f), style = st)
                    drawCircle(tint, m * 0.12f, Offset(w * 0.34f, cy))
                }
            }

        else -> return false
    }
    return true
}

private fun DrawScope.drawOxytocinDevices(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === AUDIO / DEVICES / CONNECTIVITY ===
            "headphones", "headset_mic" -> {
                drawArc(tint, 180f, 180f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = st)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.50f), Size(w * 0.18f, h * 0.31f), CornerRadius(w * 0.09f))
                drawRoundRect(tint, Offset(w * 0.68f, h * 0.50f), Size(w * 0.18f, h * 0.31f), CornerRadius(w * 0.09f))
                if (name == "headset_mic") {
                    drawArc(tint, 0f, 95f, false, Offset(w * 0.48f, h * 0.62f), Size(w * 0.34f, h * 0.24f), style = thin)
                }
            }

            "earbuds" -> {
                drawOval(tint, Offset(w * 0.17f, h * 0.26f), Size(w * 0.24f, h * 0.28f), style = thin)
                drawLine(tint, Offset(w * 0.35f, h * 0.50f), Offset(w * 0.35f, h * 0.78f), sw, StrokeCap.Round)
                drawOval(tint, Offset(w * 0.59f, h * 0.26f), Size(w * 0.24f, h * 0.28f), style = thin)
                drawLine(tint, Offset(w * 0.65f, h * 0.50f), Offset(w * 0.65f, h * 0.78f), sw, StrokeCap.Round)
            }

            "speaker", "speaker_group" -> {
                val left = if (name == "speaker_group") w * 0.18f else w * 0.24f
                val bw = if (name == "speaker_group") w * 0.46f else w * 0.52f
                drawRoundRect(tint, Offset(left, h * 0.15f), Size(bw, h * 0.70f), CornerRadius(w * 0.11f), style = thin)
                drawCircle(tint, m * 0.068f, Offset(left + bw * 0.5f, h * 0.34f))
                drawCircle(tint, m * 0.135f, Offset(left + bw * 0.5f, h * 0.62f), style = thin)
                if (name == "speaker_group") {
                    drawRoundRect(tint.copy(alpha = tint.alpha * 0.68f), Offset(w * 0.70f, h * 0.28f), Size(w * 0.14f, h * 0.48f), CornerRadius(w * 0.06f), style = thin)
                }
            }

            "directions_car" -> {
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.50f); lineTo(w * 0.29f, h * 0.28f)
                    lineTo(w * 0.71f, h * 0.28f); lineTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.84f, h * 0.56f); lineTo(w * 0.84f, h * 0.74f)
                    lineTo(w * 0.16f, h * 0.74f); lineTo(w * 0.16f, h * 0.56f); close()
                }
                drawPath(body, tint, style = thin)
                drawCircle(tint, m * 0.06f, Offset(w * 0.30f, h * 0.62f))
                drawCircle(tint, m * 0.06f, Offset(w * 0.70f, h * 0.62f))
            }

            "bluetooth", "bluetooth_connected" -> {
                drawPath(
                    Path().apply {
                        moveTo(w * 0.30f, h * 0.34f); lineTo(w * 0.70f, h * 0.66f); lineTo(cx, h * 0.84f)
                        lineTo(cx, h * 0.16f); lineTo(w * 0.70f, h * 0.34f); lineTo(w * 0.30f, h * 0.66f)
                    },
                    tint,
                    style = thin,
                )
                if (name == "bluetooth_connected") {
                    drawCircle(tint, m * 0.055f, Offset(w * 0.18f, cy))
                    drawCircle(tint, m * 0.055f, Offset(w * 0.82f, cy))
                }
            }

            "usb" -> {
                drawLine(tint, Offset(cx, h * 0.80f), Offset(cx, h * 0.20f), sw * 0.9f, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.40f, h * 0.30f); lineTo(cx, h * 0.16f); lineTo(w * 0.60f, h * 0.30f) }, tint, style = thin)
                drawPath(Path().apply { moveTo(cx, h * 0.62f); lineTo(w * 0.28f, h * 0.46f); lineTo(w * 0.28f, h * 0.36f) }, tint, style = thin)
                drawCircle(tint, m * 0.06f, Offset(w * 0.28f, h * 0.34f))
                drawPath(Path().apply { moveTo(cx, h * 0.54f); lineTo(w * 0.72f, h * 0.40f); lineTo(w * 0.72f, h * 0.32f) }, tint, style = thin)
                drawRoundRect(tint, Offset(w * 0.66f, h * 0.25f), Size(w * 0.12f, h * 0.12f), CornerRadius(w * 0.03f))
                drawCircle(tint, m * 0.075f, Offset(cx, h * 0.82f))
            }

            "cast", "cast_connected" -> {
                drawArc(tint, -90f, 90f, false, Offset(w * 0.02f, h * 0.66f), Size(w * 0.34f, h * 0.34f), style = thin)
                drawArc(tint, -90f, 90f, false, Offset(-w * 0.10f, h * 0.52f), Size(w * 0.62f, h * 0.62f), style = thin)
                drawCircle(tint, m * 0.055f, Offset(w * 0.19f, h * 0.81f))
                val frame = Path().apply {
                    moveTo(w * 0.16f, h * 0.34f); lineTo(w * 0.16f, h * 0.22f); lineTo(w * 0.84f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.78f); lineTo(w * 0.56f, h * 0.78f)
                }
                drawPath(frame, tint, style = thin)
                if (name == "cast_connected") {
                    drawRoundRect(tint.copy(alpha = tint.alpha * 0.36f), Offset(w * 0.32f, h * 0.34f), Size(w * 0.40f, h * 0.32f), CornerRadius(w * 0.06f))
                }
            }

            "wifi", "wifi_off" -> {
                drawArc(tint, 222f, 96f, false, Offset(w * 0.10f, h * 0.24f), Size(w * 0.80f, h * 0.80f), style = st)
                drawArc(tint, 224f, 92f, false, Offset(w * 0.24f, h * 0.40f), Size(w * 0.52f, h * 0.52f), style = st)
                drawCircle(tint, m * 0.07f, Offset(cx, h * 0.73f))
                if (name == "wifi_off") {
                    drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.96f, StrokeCap.Round)
                }
            }

            "signal_cellular_alt" -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.78f), Offset(w * 0.24f, h * 0.58f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(cx, h * 0.78f), Offset(cx, h * 0.40f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.78f), Offset(w * 0.76f, h * 0.22f), sw * 1.15f, StrokeCap.Round)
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

            "spatial_audio", "spatial_audio_off", "surround_sound", "radar", "sensors" -> {
                drawCircle(tint, m * 0.105f, Offset(cx, cy))
                drawArc(tint, -58f, 116f, false, Offset(w * 0.25f, h * 0.25f), Size(w * 0.50f, h * 0.50f), style = thin)
                drawArc(tint, 122f, 116f, false, Offset(w * 0.25f, h * 0.25f), Size(w * 0.50f, h * 0.50f), style = thin)
                drawArc(tint, -58f, 116f, false, Offset(w * 0.13f, h * 0.13f), Size(w * 0.74f, h * 0.74f), style = thin)
                drawArc(tint, 122f, 116f, false, Offset(w * 0.13f, h * 0.13f), Size(w * 0.74f, h * 0.74f), style = thin)
                if (name == "spatial_audio_off") {
                    drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.95f, StrokeCap.Round)
                }
            }

            "route", "hub", "device_hub", "merge_type", "call_split" -> {
                val pTop = Offset(w * 0.26f, h * 0.26f)
                val pMid = Offset(cx, cy)
                val pRight = Offset(w * 0.76f, h * 0.30f)
                val pBot = Offset(w * 0.70f, h * 0.76f)
                drawLine(tint, pTop, pMid, sw * 0.82f, StrokeCap.Round)
                drawLine(tint, pMid, pRight, sw * 0.82f, StrokeCap.Round)
                drawLine(tint, pMid, pBot, sw * 0.82f, StrokeCap.Round)
                drawCircle(tint, m * 0.10f, pMid)
                drawCircle(tint, m * 0.085f, pTop, style = thin)
                drawCircle(tint, m * 0.085f, pRight, style = thin)
                drawCircle(tint, m * 0.085f, pBot, style = thin)
            }

            "memory", "developer_board" -> {
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.48f), CornerRadius(w * 0.09f), style = thin)
                drawRoundRect(tint, Offset(w * 0.38f, h * 0.38f), Size(w * 0.24f, h * 0.24f), CornerRadius(w * 0.04f))
                floatArrayOf(0.38f, 0.62f).forEach { f ->
                    drawLine(tint, Offset(w * f, h * 0.16f), Offset(w * f, h * 0.26f), sw * 0.78f, StrokeCap.Round)
                    drawLine(tint, Offset(w * f, h * 0.74f), Offset(w * f, h * 0.84f), sw * 0.78f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.16f, h * f), Offset(w * 0.26f, h * f), sw * 0.78f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.74f, h * f), Offset(w * 0.84f, h * f), sw * 0.78f, StrokeCap.Round)
                }
            }

            "radio" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.36f), Size(w * 0.68f, h * 0.46f), CornerRadius(w * 0.11f), style = thin)
                drawLine(tint, Offset(w * 0.26f, h * 0.36f), Offset(w * 0.66f, h * 0.16f), sw * 0.85f, StrokeCap.Round)
                drawCircle(tint, m * 0.11f, Offset(w * 0.36f, h * 0.59f), style = thin)
                drawLine(tint, Offset(w * 0.56f, h * 0.54f), Offset(w * 0.74f, h * 0.54f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.56f, h * 0.65f), Offset(w * 0.74f, h * 0.65f), sw * 0.8f, StrokeCap.Round)
            }

            "hearing", "mic_off", "record_voice_over" -> {
                if (name == "mic_off") {
                    drawRoundRect(tint, Offset(w * 0.38f, h * 0.18f), Size(w * 0.24f, h * 0.38f), CornerRadius(w * 0.12f), style = thin)
                    drawArc(tint, 0f, 180f, false, Offset(w * 0.26f, h * 0.36f), Size(w * 0.48f, h * 0.32f), style = thin)
                    drawLine(tint, Offset(cx, h * 0.68f), Offset(cx, h * 0.82f), sw * 0.85f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.94f, StrokeCap.Round)
                } else {
                    drawArc(tint, 180f, 200f, false, Offset(w * 0.24f, h * 0.20f), Size(w * 0.52f, h * 0.52f), style = st)
                    drawArc(tint, -40f, 110f, false, Offset(w * 0.34f, h * 0.32f), Size(w * 0.30f, h * 0.44f), style = thin)
                    drawCircle(tint, m * 0.06f, Offset(w * 0.42f, h * 0.78f))
                }
            }

            "waves", "bass_boost", "compress", "motion_photos_on", "motion_photos_off" -> {
                if (name == "motion_photos_on" || name == "motion_photos_off") {
                    drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                    drawCircle(tint, m * 0.14f, Offset(cx, cy))
                    if (name == "motion_photos_off") {
                        drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.94f, StrokeCap.Round)
                    }
                } else {
                    val p = Path().apply {
                        moveTo(w * 0.14f, h * 0.54f)
                        cubicTo(w * 0.26f, h * 0.24f, w * 0.38f, h * 0.24f, cx, h * 0.54f)
                        cubicTo(w * 0.62f, h * 0.82f, w * 0.74f, h * 0.82f, w * 0.86f, h * 0.54f)
                    }
                    drawPath(p, tint, style = st)
                }
            }

            "piano" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.24f), Size(w * 0.68f, h * 0.54f), CornerRadius(w * 0.09f), style = thin)
                drawLine(tint, Offset(w * 0.39f, h * 0.54f), Offset(w * 0.39f, h * 0.78f), sw * 0.7f)
                drawLine(tint, Offset(w * 0.61f, h * 0.54f), Offset(w * 0.61f, h * 0.78f), sw * 0.7f)
                drawRect(tint, Offset(w * 0.32f, h * 0.25f), Size(w * 0.13f, h * 0.31f))
                drawRect(tint, Offset(w * 0.55f, h * 0.25f), Size(w * 0.13f, h * 0.31f))
            }

        else -> return false
    }
    return true
}

private fun DrawScope.drawOxytocinVisualAndTime(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === HDR / VISUAL / THEME / COLOR ===
            "hdr_on" -> {
                drawRoundRect(tint, Offset(w * 0.10f, h * 0.26f), Size(w * 0.80f, h * 0.48f), CornerRadius(w * 0.16f), style = thin)
                // Crisp minimal H - D - R monoline marks
                val s = sw * 0.68f
                drawLine(tint, Offset(w * 0.24f, h * 0.39f), Offset(w * 0.24f, h * 0.61f), s, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.39f), Offset(w * 0.36f, h * 0.61f), s, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.24f, cy), Offset(w * 0.36f, cy), s, StrokeCap.Round)
                val d = Path().apply {
                    moveTo(w * 0.46f, h * 0.39f); lineTo(w * 0.46f, h * 0.61f)
                    lineTo(w * 0.52f, h * 0.61f)
                    cubicTo(w * 0.61f, h * 0.61f, w * 0.61f, h * 0.39f, w * 0.52f, h * 0.39f)
                    close()
                }
                drawPath(d, tint, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.68f, h * 0.39f), Offset(w * 0.68f, h * 0.61f), s, StrokeCap.Round)
                drawPath(Path().apply {
                    moveTo(w * 0.68f, h * 0.39f); lineTo(w * 0.75f, h * 0.39f)
                    cubicTo(w * 0.81f, h * 0.39f, w * 0.81f, h * 0.51f, w * 0.74f, h * 0.51f); lineTo(w * 0.68f, h * 0.51f)
                }, tint, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.73f, h * 0.51f), Offset(w * 0.80f, h * 0.61f), s, StrokeCap.Round)
            }

            "palette", "color_lens" -> {
                drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                drawCircle(tint, m * 0.065f, Offset(w * 0.36f, h * 0.38f))
                drawCircle(tint, m * 0.065f, Offset(w * 0.58f, h * 0.34f))
                drawCircle(tint, m * 0.065f, Offset(w * 0.66f, h * 0.54f))
                drawCircle(tint, m * 0.065f, Offset(w * 0.40f, h * 0.64f))
            }

            "colorize" -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.70f, h * 0.30f), sw * 1.15f, StrokeCap.Round)
                drawCircle(tint, m * 0.11f, Offset(w * 0.74f, h * 0.26f))
                drawLine(tint, Offset(w * 0.48f, h * 0.34f), Offset(w * 0.66f, h * 0.52f), sw * 0.9f, StrokeCap.Round)
            }

            "gradient", "tonality" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(w * 0.15f), style = thin)
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.30f), Offset(w * 0.18f, h * 0.48f), Size(w * 0.64f, h * 0.34f), CornerRadius(w * 0.11f))
                drawRoundRect(tint.copy(alpha = tint.alpha * 0.65f), Offset(w * 0.18f, h * 0.66f), Size(w * 0.64f, h * 0.16f), CornerRadius(w * 0.08f))
            }

            "opacity", "water_drop" -> {
                val drop = Path().apply {
                    moveTo(cx, h * 0.15f)
                    cubicTo(w * 0.24f, h * 0.45f, w * 0.22f, h * 0.84f, cx, h * 0.84f)
                    cubicTo(w * 0.78f, h * 0.84f, w * 0.76f, h * 0.45f, cx, h * 0.15f)
                    close()
                }
                if (filled && name == "water_drop") drawPath(drop, tint) else drawPath(drop, tint, style = thin)
                if (name == "opacity") {
                    drawArc(tint, 0f, 180f, true, Offset(w * 0.26f, h * 0.44f), Size(w * 0.48f, h * 0.38f))
                }
            }

            "layers" -> {
                val top = roundedPolygonPath(
                    listOf(Offset(cx, h * 0.18f), Offset(w * 0.84f, h * 0.38f), Offset(cx, h * 0.58f), Offset(w * 0.16f, h * 0.38f)),
                    m * 0.045f,
                )
                drawPath(top, tint, style = thin)
                drawPath(Path().apply { moveTo(w * 0.18f, h * 0.55f); lineTo(cx, h * 0.73f); lineTo(w * 0.82f, h * 0.55f) }, tint, style = thin)
                drawPath(Path().apply { moveTo(w * 0.18f, h * 0.68f); lineTo(cx, h * 0.85f); lineTo(w * 0.82f, h * 0.68f) }, tint, style = thin)
            }

            "blur_on", "lens_blur" -> {
                val pts = arrayOf(
                    Offset(0.32f, 0.32f), Offset(0.50f, 0.24f), Offset(0.68f, 0.32f),
                    Offset(0.24f, 0.50f), Offset(0.50f, 0.50f), Offset(0.76f, 0.50f),
                    Offset(0.32f, 0.68f), Offset(0.50f, 0.76f), Offset(0.68f, 0.68f),
                )
                pts.forEachIndexed { idx, p ->
                    val r = if (idx == 4) m * 0.085f else m * 0.052f
                    drawCircle(tint.copy(alpha = tint.alpha * (if (idx == 4) 1f else 0.72f)), r, Offset(w * p.x, h * p.y))
                }
            }

            "style", "flare" -> {
                drawCircle(tint, m * 0.12f, Offset(cx, cy))
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    val inner = if (i % 2 == 0) 0.22f else 0.25f
                    val outer = if (i % 2 == 0) 0.41f else 0.33f
                    drawLine(
                        tint,
                        Offset(cx + cos(a).toFloat() * w * inner, cy + sin(a).toFloat() * h * inner),
                        Offset(cx + cos(a).toFloat() * w * outer, cy + sin(a).toFloat() * h * outer),
                        sw * 0.84f,
                        StrokeCap.Round,
                    )
                }
            }

            "text_fields", "font_download", "format_size", "format_bold" -> {
                if (name == "format_bold") {
                    drawLine(tint, Offset(w * 0.34f, h * 0.22f), Offset(w * 0.34f, h * 0.78f), sw * 1.35f, StrokeCap.Round)
                    val b = Path().apply {
                        moveTo(w * 0.34f, h * 0.24f); lineTo(w * 0.56f, h * 0.24f)
                        cubicTo(w * 0.70f, h * 0.24f, w * 0.70f, h * 0.49f, w * 0.56f, h * 0.49f); lineTo(w * 0.34f, h * 0.49f)
                        moveTo(w * 0.34f, h * 0.49f); lineTo(w * 0.58f, h * 0.49f)
                        cubicTo(w * 0.74f, h * 0.49f, w * 0.74f, h * 0.76f, w * 0.58f, h * 0.76f); lineTo(w * 0.34f, h * 0.76f)
                    }
                    drawPath(b, tint, style = bold)
                } else {
                    drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.66f, h * 0.26f), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.42f, h * 0.26f), Offset(w * 0.42f, h * 0.78f), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.60f, h * 0.52f), Offset(w * 0.84f, h * 0.52f), sw * 0.85f, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.72f, h * 0.52f), Offset(w * 0.72f, h * 0.78f), sw * 0.85f, StrokeCap.Round)
                }
            }

            "format_align_center", "align_horizontal_left", "align_horizontal_right" -> {
                val ys = floatArrayOf(0.28f, 0.50f, 0.72f)
                ys.forEachIndexed { i, yf ->
                    val len = if (i == 1) 0.40f else 0.64f
                    val startX = when (name) {
                        "align_horizontal_left" -> 0.18f
                        "align_horizontal_right" -> 0.82f - len
                        else -> (1f - len) * 0.5f
                    }
                    drawLine(tint, Offset(w * startX, h * yf), Offset(w * (startX + len), h * yf), sw, StrokeCap.Round)
                }
            }

            "format_quote" -> {
                drawCircle(tint, m * 0.11f, Offset(w * 0.33f, h * 0.44f))
                drawArc(tint, 0f, 100f, false, Offset(w * 0.22f, h * 0.38f), Size(w * 0.22f, h * 0.30f), style = st)
                drawCircle(tint, m * 0.11f, Offset(w * 0.67f, h * 0.44f))
                drawArc(tint, 0f, 100f, false, Offset(w * 0.56f, h * 0.38f), Size(w * 0.22f, h * 0.30f), style = st)
            }

            "rounded_corner" -> {
                drawPath(
                    Path().apply {
                        moveTo(w * 0.22f, h * 0.22f); lineTo(w * 0.50f, h * 0.22f)
                        quadraticTo(w * 0.78f, h * 0.22f, w * 0.78f, h * 0.50f); lineTo(w * 0.78f, h * 0.78f)
                    },
                    tint,
                    style = st,
                )
            }

            // === TIME / CALENDAR / SUN / MOON ===
            "schedule", "timer", "history", "pace", "timelapse", "hourglass_empty" -> {
                if (name == "hourglass_empty") {
                    drawLine(tint, Offset(w * 0.26f, h * 0.18f), Offset(w * 0.74f, h * 0.18f), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.26f, h * 0.82f), Offset(w * 0.74f, h * 0.82f), sw, StrokeCap.Round)
                    drawPath(Path().apply {
                        moveTo(w * 0.30f, h * 0.18f); lineTo(w * 0.70f, h * 0.82f)
                        moveTo(w * 0.70f, h * 0.18f); lineTo(w * 0.30f, h * 0.82f)
                    }, tint, style = thin)
                } else {
                    drawCircle(tint, m * 0.36f, Offset(cx, h * 0.52f), style = thin)
                    drawLine(tint, Offset(cx, h * 0.34f), Offset(cx, h * 0.52f), sw * 0.85f, StrokeCap.Round)
                    drawLine(tint, Offset(cx, h * 0.52f), Offset(w * 0.64f, h * 0.60f), sw * 0.85f, StrokeCap.Round)
                    if (name == "timer") drawLine(tint, Offset(w * 0.38f, h * 0.11f), Offset(w * 0.62f, h * 0.11f), sw * 0.9f, StrokeCap.Round)
                }
            }

            "bedtime", "dark_mode", "nightlight_round", "nights_stay" -> {
                val moon = Path().apply {
                    moveTo(w * 0.62f, h * 0.18f)
                    cubicTo(w * 0.26f, h * 0.20f, w * 0.20f, h * 0.72f, w * 0.58f, h * 0.82f)
                    cubicTo(w * 0.72f, h * 0.84f, w * 0.82f, h * 0.76f, w * 0.80f, h * 0.68f)
                    cubicTo(w * 0.54f, h * 0.72f, w * 0.42f, h * 0.42f, w * 0.62f, h * 0.18f)
                    close()
                }
                if (filled) drawPath(moon, tint) else drawPath(moon, tint, style = thin)
            }

            "light_mode", "wb_sunny", "wb_twilight" -> {
                val cyOff = if (name == "wb_twilight") h * 0.60f else cy
                if (filled) drawCircle(tint, m * 0.19f, Offset(cx, cyOff))
                else drawCircle(tint, m * 0.19f, Offset(cx, cyOff), style = thin)
                val rays = if (name == "wb_twilight") 5 else 8
                for (i in 0 until rays) {
                    val a = if (name == "wb_twilight") PI + (i * PI / 4.0) else i * (PI / 4.0)
                    drawLine(
                        tint,
                        Offset(cx + cos(a).toFloat() * w * 0.29f, cyOff + sin(a).toFloat() * h * 0.29f),
                        Offset(cx + cos(a).toFloat() * w * 0.40f, cyOff + sin(a).toFloat() * h * 0.40f),
                        sw * 0.84f,
                        StrokeCap.Round,
                    )
                }
                if (name == "wb_twilight") {
                    drawLine(tint, Offset(w * 0.16f, h * 0.74f), Offset(w * 0.84f, h * 0.74f), sw, StrokeCap.Round)
                }
            }

            "calendar_month", "calendar_today", "today", "date_range", "edit_calendar",
            "event", "event_available", "event_repeat" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.24f), Size(w * 0.68f, h * 0.60f), CornerRadius(w * 0.12f), style = thin)
                drawLine(tint, Offset(w * 0.18f, h * 0.42f), Offset(w * 0.82f, h * 0.42f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.16f), Offset(w * 0.34f, h * 0.30f), sw * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.66f, h * 0.30f), sw * 0.9f, StrokeCap.Round)
                if (name == "event_available") {
                    drawPath(Path().apply { moveTo(w * 0.36f, h * 0.62f); lineTo(w * 0.46f, h * 0.72f); lineTo(w * 0.66f, h * 0.52f) }, tint, style = thin)
                } else if (name == "today" || name == "event") {
                    drawRoundRect(tint, Offset(w * 0.36f, h * 0.54f), Size(w * 0.20f, h * 0.18f), CornerRadius(w * 0.04f))
                }
            }

            // === DOWNLOAD / CLOUD / UPDATE ===
            "download", "download_for_offline", "download_done", "cloud_download", "save",
            "file_upload", "cloud_upload", "upload", "upload_file", "system_update_alt" -> {
                val up = name == "file_upload" || name == "cloud_upload" || name == "upload" || name == "upload_file"
                if (name == "download_done") {
                    drawPath(Path().apply { moveTo(w * 0.24f, h * 0.46f); lineTo(w * 0.42f, h * 0.64f); lineTo(w * 0.76f, h * 0.28f) }, tint, style = bold)
                } else {
                    drawLine(tint, Offset(cx, h * 0.20f), Offset(cx, h * 0.64f), sw * 0.94f, StrokeCap.Round)
                    val head = if (up) {
                        Path().apply { moveTo(w * 0.32f, h * 0.38f); lineTo(cx, h * 0.20f); lineTo(w * 0.68f, h * 0.38f) }
                    } else {
                        Path().apply { moveTo(w * 0.32f, h * 0.46f); lineTo(cx, h * 0.64f); lineTo(w * 0.68f, h * 0.46f) }
                    }
                    drawPath(head, tint, style = st)
                }
                drawLine(tint, Offset(w * 0.22f, h * 0.80f), Offset(w * 0.78f, h * 0.80f), sw, StrokeCap.Round)
            }

            "cloud", "cloud_queue", "cloud_sync", "cloud_off", "cloud_circle", "backup" -> {
                val cloud = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    cubicTo(w * 0.12f, h * 0.72f, w * 0.12f, h * 0.48f, w * 0.30f, h * 0.46f)
                    cubicTo(w * 0.34f, h * 0.24f, w * 0.66f, h * 0.24f, w * 0.70f, h * 0.44f)
                    cubicTo(w * 0.88f, h * 0.46f, w * 0.88f, h * 0.72f, w * 0.72f, h * 0.72f)
                    close()
                }
                if (filled && name == "cloud") drawPath(cloud, tint) else drawPath(cloud, tint, style = thin)
                if (name == "cloud_off") drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.94f, StrokeCap.Round)
                if (name == "cloud_circle") drawCircle(tint, m * 0.42f, Offset(cx, cy), style = thin)
            }

            "system_update", "install_mobile", "smartphone", "phone_android", "tablet", "update", "mobile_friendly" -> {
                val bw = if (name == "tablet") w * 0.66f else w * 0.48f
                val left = (w - bw) * 0.5f
                drawRoundRect(tint, Offset(left, h * 0.14f), Size(bw, h * 0.72f), CornerRadius(w * 0.11f), style = thin)
                drawLine(tint, Offset(w * 0.42f, h * 0.76f), Offset(w * 0.58f, h * 0.76f), sw * 0.75f, StrokeCap.Round)
                if (name == "system_update" || name == "install_mobile" || name == "update") {
                    drawLine(tint, Offset(cx, h * 0.32f), Offset(cx, h * 0.58f), sw * 0.8f, StrokeCap.Round)
                    drawPath(Path().apply { moveTo(w * 0.39f, h * 0.48f); lineTo(cx, h * 0.59f); lineTo(w * 0.61f, h * 0.48f) }, tint, style = thin)
                } else if (name == "mobile_friendly") {
                    drawPath(Path().apply { moveTo(w * 0.38f, h * 0.48f); lineTo(w * 0.47f, h * 0.58f); lineTo(w * 0.64f, h * 0.38f) }, tint, style = thin)
                }
            }

            // === STARS / CHARTS / INSIGHTS ===
            "auto_awesome", "star", "stars" -> {
                val star = Path().apply {
                    moveTo(cx, h * 0.15f)
                    quadraticTo(w * 0.54f, h * 0.46f, w * 0.85f, cy)
                    quadraticTo(w * 0.54f, h * 0.54f, cx, h * 0.85f)
                    quadraticTo(w * 0.46f, h * 0.54f, w * 0.15f, cy)
                    quadraticTo(w * 0.46f, h * 0.46f, cx, h * 0.15f)
                    close()
                }
                if (filled) drawPath(star, tint) else drawPath(star, tint, style = thin)
                if (name == "stars") drawCircle(tint, m * 0.41f, Offset(cx, cy), style = thin)
            }

            "show_chart", "trending_up", "auto_graph", "insert_chart", "insights", "candlestick_chart" -> {
                val line = Path().apply {
                    moveTo(w * 0.16f, h * 0.70f)
                    lineTo(w * 0.38f, h * 0.48f)
                    lineTo(w * 0.56f, h * 0.60f)
                    lineTo(w * 0.82f, h * 0.28f)
                }
                drawPath(line, tint, style = st)
                if (name == "trending_up" || name == "auto_graph") {
                    drawPath(Path().apply { moveTo(w * 0.64f, h * 0.28f); lineTo(w * 0.82f, h * 0.28f); lineTo(w * 0.82f, h * 0.46f) }, tint, style = thin)
                }
            }

            "bolt" -> {
                val bolt = roundedPolygonPath(
                    listOf(
                        Offset(w * 0.56f, h * 0.14f), Offset(w * 0.24f, h * 0.54f), Offset(w * 0.49f, h * 0.54f),
                        Offset(w * 0.44f, h * 0.86f), Offset(w * 0.76f, h * 0.46f), Offset(w * 0.51f, h * 0.46f),
                    ),
                    m * 0.03f,
                )
                if (filled) drawPath(bolt, tint) else drawPath(bolt, tint, style = thin)
            }

        else -> return false
    }
    return true
}

private fun DrawScope.drawOxytocinSystemMisc(
    name: String,
    filled: Boolean,
    tint: Color,
    w: Float,
    h: Float,
    m: Float,
    sw: Float,
    st: Stroke,
    thin: Stroke,
    bold: Stroke,
    cx: Float,
    cy: Float,
): Boolean {
    when (name) {
            // === SYSTEM / SECURITY / MISC ===
            "notifications", "notifications_off" -> {
                val bell = Path().apply {
                    moveTo(w * 0.24f, h * 0.66f); lineTo(w * 0.28f, h * 0.42f)
                    cubicTo(w * 0.28f, h * 0.18f, w * 0.72f, h * 0.18f, w * 0.72f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.66f); close()
                }
                drawPath(bell, tint, style = thin)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.41f, h * 0.66f), Size(w * 0.18f, h * 0.15f), style = thin)
                if (name == "notifications_off") drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.9f, StrokeCap.Round)
            }

            "security", "verified", "verified_user" -> {
                val shield = Path().apply {
                    moveTo(cx, h * 0.14f); lineTo(w * 0.82f, h * 0.26f)
                    cubicTo(w * 0.82f, h * 0.56f, w * 0.68f, h * 0.76f, cx, h * 0.86f)
                    cubicTo(w * 0.32f, h * 0.76f, w * 0.18f, h * 0.56f, w * 0.18f, h * 0.26f); close()
                }
                if (filled && name == "security") {
                    drawPath(shield, tint)
                } else {
                    drawPath(shield, tint, style = thin)
                    if (name == "verified" || name == "verified_user") {
                        drawPath(Path().apply { moveTo(w * 0.36f, h * 0.50f); lineTo(w * 0.46f, h * 0.60f); lineTo(w * 0.66f, h * 0.39f) }, tint, style = thin)
                    }
                }
            }

            "storage", "sd_storage", "database", "dns", "table_chart" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.20f), Size(w * 0.68f, h * 0.22f), CornerRadius(w * 0.08f), style = thin)
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.58f), Size(w * 0.68f, h * 0.22f), CornerRadius(w * 0.08f), style = thin)
                drawCircle(tint, m * 0.045f, Offset(w * 0.30f, h * 0.31f))
                drawCircle(tint, m * 0.045f, Offset(w * 0.30f, h * 0.69f))
            }

            "data_usage" -> {
                drawArc(tint, -90f, 225f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = st)
                drawArc(tint.copy(alpha = tint.alpha * 0.35f), 145f, 115f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = st)
            }

            "speed", "monitor_heart" -> {
                if (name == "monitor_heart") {
                    drawRoundRect(tint, Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, h * 0.56f), CornerRadius(w * 0.12f), style = thin)
                    drawPath(Path().apply {
                        moveTo(w * 0.20f, cy); lineTo(w * 0.34f, cy); lineTo(w * 0.43f, h * 0.34f)
                        lineTo(w * 0.54f, h * 0.66f); lineTo(w * 0.62f, cy); lineTo(w * 0.80f, cy)
                    }, tint, style = thin)
                } else {
                    drawArc(tint, 150f, 240f, false, Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.72f), style = thin)
                    drawLine(tint, Offset(cx, h * 0.56f), Offset(w * 0.68f, h * 0.38f), sw * 0.94f, StrokeCap.Round)
                    drawCircle(tint, m * 0.06f, Offset(cx, h * 0.56f))
                }
            }

            "vibration" -> {
                drawRoundRect(tint, Offset(w * 0.34f, h * 0.22f), Size(w * 0.32f, h * 0.56f), CornerRadius(w * 0.09f), style = thin)
                drawLine(tint, Offset(w * 0.18f, h * 0.36f), Offset(w * 0.18f, h * 0.64f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.82f, h * 0.36f), Offset(w * 0.82f, h * 0.64f), sw * 0.8f, StrokeCap.Round)
            }

            "visibility", "visibility_off" -> {
                val eye = Path().apply {
                    moveTo(w * 0.13f, cy)
                    cubicTo(w * 0.28f, h * 0.24f, w * 0.72f, h * 0.24f, w * 0.87f, cy)
                    cubicTo(w * 0.72f, h * 0.76f, w * 0.28f, h * 0.76f, w * 0.13f, cy); close()
                }
                drawPath(eye, tint, style = thin)
                drawCircle(tint, m * 0.11f, Offset(cx, cy))
                if (name == "visibility_off") drawLine(tint, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), sw * 0.9f, StrokeCap.Round)
            }

            "lock", "key" -> {
                if (name == "key") {
                    drawCircle(tint, m * 0.17f, Offset(w * 0.33f, cy), style = thin)
                    drawLine(tint, Offset(w * 0.50f, cy), Offset(w * 0.84f, cy), sw, StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.72f, cy), Offset(w * 0.72f, h * 0.66f), sw * 0.9f, StrokeCap.Round)
                } else {
                    drawArc(tint, 180f, 180f, false, Offset(w * 0.30f, h * 0.18f), Size(w * 0.40f, h * 0.38f), style = thin)
                    val body = RoundRect(Rect(w * 0.22f, h * 0.42f, w * 0.78f, h * 0.84f), CornerRadius(w * 0.12f))
                    if (filled) {
                        val outer = Path().apply { addRoundRect(body) }
                        val hr = m * 0.068f
                        val hole = Path().apply { addOval(Rect(cx - hr, h * 0.62f - hr, cx + hr, h * 0.62f + hr)) }
                        drawPath(Path().apply { op(outer, hole, PathOperation.Difference) }, tint)
                    } else {
                        drawPath(Path().apply { addRoundRect(body) }, tint, style = thin)
                        drawCircle(tint, m * 0.06f, Offset(cx, h * 0.62f))
                    }
                }
            }

            "language", "public" -> {
                drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                drawOval(tint, Offset(w * 0.34f, h * 0.14f), Size(w * 0.32f, h * 0.72f), style = thin)
                drawLine(tint, Offset(w * 0.15f, cy), Offset(w * 0.85f, cy), sw * 0.72f, StrokeCap.Round)
            }

            "link", "link_off" -> {
                drawArc(tint, 90f, 180f, false, Offset(w * 0.15f, h * 0.34f), Size(w * 0.32f, h * 0.32f), style = st)
                drawArc(tint, -90f, 180f, false, Offset(w * 0.53f, h * 0.34f), Size(w * 0.32f, h * 0.32f), style = st)
                if (name == "link") drawLine(tint, Offset(w * 0.36f, cy), Offset(w * 0.64f, cy), sw * 0.85f, StrokeCap.Round)
                else drawLine(tint, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), sw * 0.9f, StrokeCap.Round)
            }

            "code" -> {
                drawPath(Path().apply { moveTo(w * 0.34f, h * 0.30f); lineTo(w * 0.14f, cy); lineTo(w * 0.34f, h * 0.70f) }, tint, style = st)
                drawPath(Path().apply { moveTo(w * 0.66f, h * 0.30f); lineTo(w * 0.86f, cy); lineTo(w * 0.66f, h * 0.70f) }, tint, style = st)
                drawLine(tint, Offset(w * 0.55f, h * 0.24f), Offset(w * 0.45f, h * 0.76f), sw * 0.82f, StrokeCap.Round)
            }

            "pets" -> {
                drawCircle(tint, m * 0.135f, Offset(cx, h * 0.63f))
                drawCircle(tint, m * 0.07f, Offset(w * 0.26f, h * 0.44f))
                drawCircle(tint, m * 0.075f, Offset(w * 0.39f, h * 0.28f))
                drawCircle(tint, m * 0.075f, Offset(w * 0.61f, h * 0.28f))
                drawCircle(tint, m * 0.07f, Offset(w * 0.74f, h * 0.44f))
            }

            "lightbulb", "tips_and_updates" -> {
                drawPath(Path().apply { addOval(Rect(w * 0.26f, h * 0.16f, w * 0.74f, h * 0.64f)) }, tint, style = thin)
                drawLine(tint, Offset(w * 0.38f, h * 0.74f), Offset(w * 0.62f, h * 0.74f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.84f), Offset(w * 0.58f, h * 0.84f), sw * 0.85f, StrokeCap.Round)
            }

            "science", "build", "extension", "extension_off" -> {
                if (name == "science") {
                    val flask = Path().apply {
                        moveTo(w * 0.40f, h * 0.18f); lineTo(w * 0.60f, h * 0.18f)
                        lineTo(w * 0.58f, h * 0.44f); lineTo(w * 0.80f, h * 0.78f)
                        quadraticTo(w * 0.82f, h * 0.84f, w * 0.74f, h * 0.84f)
                        lineTo(w * 0.26f, h * 0.84f)
                        quadraticTo(w * 0.18f, h * 0.84f, w * 0.20f, h * 0.78f)
                        lineTo(w * 0.42f, h * 0.44f); close()
                    }
                    drawPath(flask, tint, style = thin)
                } else {
                    drawRoundRect(tint, Offset(w * 0.22f, h * 0.28f), Size(w * 0.52f, h * 0.52f), CornerRadius(w * 0.10f), style = thin)
                    drawCircle(tint, m * 0.085f, Offset(w * 0.48f, h * 0.26f))
                    drawCircle(tint, m * 0.085f, Offset(w * 0.76f, h * 0.54f))
                    if (name == "extension_off") drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.94f, StrokeCap.Round)
                }
            }

            "widgets", "category", "interests" -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.18f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.08f), style = thin)
                drawRoundRect(tint, Offset(w * 0.54f, h * 0.54f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.08f), style = thin)
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.54f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.08f), style = thin)
                drawCircle(tint, m * 0.135f, Offset(w * 0.68f, h * 0.32f), style = thin)
            }

            "image", "wallpaper", "photo_size_select_large", "portrait" -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.64f), CornerRadius(w * 0.13f), style = thin)
                drawCircle(tint, m * 0.07f, Offset(w * 0.35f, h * 0.38f))
                drawPath(Path().apply { moveTo(w * 0.24f, h * 0.74f); lineTo(w * 0.44f, h * 0.52f); lineTo(w * 0.58f, h * 0.66f); lineTo(w * 0.70f, h * 0.54f); lineTo(w * 0.80f, h * 0.74f) }, tint, style = thin)
            }

            "chat", "message" -> {
                val msg = Path().apply {
                    moveTo(w * 0.24f, h * 0.20f); lineTo(w * 0.76f, h * 0.20f)
                    quadraticTo(w * 0.86f, h * 0.20f, w * 0.86f, h * 0.30f); lineTo(w * 0.86f, h * 0.58f)
                    quadraticTo(w * 0.86f, h * 0.68f, w * 0.76f, h * 0.68f); lineTo(w * 0.36f, h * 0.68f)
                    lineTo(w * 0.20f, h * 0.82f); lineTo(w * 0.20f, h * 0.68f)
                    quadraticTo(w * 0.14f, h * 0.66f, w * 0.14f, h * 0.58f); lineTo(w * 0.14f, h * 0.30f)
                    quadraticTo(w * 0.14f, h * 0.20f, w * 0.24f, h * 0.20f); close()
                }
                drawPath(msg, tint, style = thin)
                drawLine(tint, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.70f, h * 0.38f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.52f), Offset(w * 0.56f, h * 0.52f), sw * 0.8f, StrokeCap.Round)
            }

            "push_pin", "pin", "place" -> {
                val pin = Path().apply {
                    moveTo(cx, h * 0.84f)
                    cubicTo(w * 0.24f, h * 0.58f, w * 0.22f, h * 0.18f, cx, h * 0.18f)
                    cubicTo(w * 0.78f, h * 0.18f, w * 0.76f, h * 0.58f, cx, h * 0.84f)
                    close()
                }
                if (filled) {
                    val hole = Path().apply { addOval(Rect(cx - m * 0.10f, h * 0.40f - m * 0.10f, cx + m * 0.10f, h * 0.40f + m * 0.10f)) }
                    drawPath(Path().apply { op(pin, hole, PathOperation.Difference) }, tint)
                } else {
                    drawPath(pin, tint, style = thin)
                    drawCircle(tint, m * 0.095f, Offset(cx, h * 0.40f), style = thin)
                }
            }

            "swipe", "swipe_down", "swipe_left", "swipe_right", "swipe_up", "swipe_vertical", "gesture", "touch_app", "ads_click" -> {
                drawCircle(tint, m * 0.12f, Offset(cx, cy))
                when (name) {
                    "swipe_up" -> {
                        drawLine(tint, Offset(cx, cy), Offset(cx, h * 0.20f), sw, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.36f, h * 0.33f); lineTo(cx, h * 0.19f); lineTo(w * 0.64f, h * 0.33f) }, tint, style = st)
                    }
                    "swipe_down" -> {
                        drawLine(tint, Offset(cx, cy), Offset(cx, h * 0.80f), sw, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.36f, h * 0.67f); lineTo(cx, h * 0.81f); lineTo(w * 0.64f, h * 0.67f) }, tint, style = st)
                    }
                    "swipe_left" -> {
                        drawLine(tint, Offset(cx, cy), Offset(w * 0.20f, cy), sw, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.33f, h * 0.36f); lineTo(w * 0.19f, cy); lineTo(w * 0.33f, h * 0.64f) }, tint, style = st)
                    }
                    "swipe_right", "swipe" -> {
                        drawLine(tint, Offset(cx, cy), Offset(w * 0.80f, cy), sw, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.67f, h * 0.36f); lineTo(w * 0.81f, cy); lineTo(w * 0.67f, h * 0.64f) }, tint, style = st)
                    }
                    "gesture" -> {
                        val curve = Path().apply {
                            moveTo(w * 0.18f, h * 0.68f)
                            cubicTo(w * 0.34f, h * 0.20f, w * 0.66f, h * 0.80f, w * 0.82f, h * 0.30f)
                        }
                        drawPath(curve, tint, style = st)
                    }
                    else -> {
                        drawCircle(tint.copy(alpha = tint.alpha * 0.5f), m * 0.28f, Offset(cx, cy), style = thin)
                    }
                }
            }

            "circle", "fiber_manual_record" -> {
                if (filled || name == "fiber_manual_record") drawCircle(tint, m * 0.30f, Offset(cx, cy))
                else drawCircle(tint, m * 0.34f, Offset(cx, cy), style = st)
            }

            "crop_square" -> {
                drawRoundRect(tint, Offset(w * 0.20f, h * 0.20f), Size(w * 0.60f, h * 0.60f), CornerRadius(w * 0.10f), style = st)
            }

            "diamond" -> {
                val d = roundedPolygonPath(
                    listOf(Offset(cx, h * 0.15f), Offset(w * 0.85f, cy), Offset(cx, h * 0.85f), Offset(w * 0.15f, cy)),
                    m * 0.065f,
                )
                if (filled) drawPath(d, tint) else drawPath(d, tint, style = thin)
            }

            "pentagon" -> {
                val pts = (0 until 5).map { i ->
                    val a = -PI / 2.0 + i * (2.0 * PI / 5.0)
                    Offset(cx + (cos(a) * m * 0.38f).toFloat(), cy + (sin(a) * m * 0.38f).toFloat())
                }
                val p = roundedPolygonPath(pts, m * 0.06f)
                if (filled) drawPath(p, tint) else drawPath(p, tint, style = thin)
            }

            "change_history" -> {
                val t = roundedPolygonPath(
                    listOf(Offset(cx, h * 0.18f), Offset(w * 0.84f, h * 0.80f), Offset(w * 0.16f, h * 0.80f)),
                    m * 0.07f,
                )
                drawPath(t, tint, style = thin)
            }

            "power_settings_new" -> {
                drawArc(tint, -50f, 280f, false, Offset(w * 0.18f, h * 0.22f), Size(w * 0.64f, h * 0.64f), style = st)
                drawLine(tint, Offset(cx, h * 0.16f), Offset(cx, h * 0.46f), sw, StrokeCap.Round)
            }

            "battery_saver" -> {
                drawRoundRect(tint, Offset(w * 0.28f, h * 0.22f), Size(w * 0.44f, h * 0.62f), CornerRadius(w * 0.09f), style = thin)
                drawRoundRect(tint, Offset(w * 0.40f, h * 0.13f), Size(w * 0.20f, h * 0.09f), CornerRadius(w * 0.03f))
                drawLine(tint, Offset(cx, h * 0.40f), Offset(cx, h * 0.66f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.37f, h * 0.53f), Offset(w * 0.63f, h * 0.53f), sw * 0.85f, StrokeCap.Round)
            }

            "high_quality" -> {
                drawRoundRect(tint, Offset(w * 0.15f, h * 0.22f), Size(w * 0.70f, h * 0.56f), CornerRadius(w * 0.15f), style = thin)
                drawLine(tint, Offset(w * 0.33f, h * 0.39f), Offset(w * 0.33f, h * 0.61f), sw * 0.82f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.45f, h * 0.39f), Offset(w * 0.45f, h * 0.61f), sw * 0.82f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.33f, cy), Offset(w * 0.45f, cy), sw * 0.82f, StrokeCap.Round)
                drawCircle(tint, m * 0.088f, Offset(w * 0.64f, cy), style = thin)
            }

            "bug_report", "running_with_errors", "perm_device_information", "dynamic_feed",
            "auto_stories", "translate", "label", "label_off", "center_focus_weak",
            "vertical_align_top", "video_settings", "slideshow", "animation", "linear_scale",
            "gavel", "explore", "new_releases", "recommend",
            "psychology", "theater_comedy", "waving_hand", "gamepad", "cookie", "cake",
            "coffee", "local_cafe", "celebration", "workspace_premium", "all_inclusive",
            "flight_takeoff", "local_fire_department", "whatshot", "eco", "local_florist",
            "park", "spa", "thermostat", "start", "wifi_find" -> {
                // Crisp distinct geometric emblems grouped cleanly by visual metaphor
                when (name) {
                    "all_inclusive" -> {
                        drawCircle(tint, m * 0.19f, Offset(w * 0.32f, cy), style = st)
                        drawCircle(tint, m * 0.19f, Offset(w * 0.68f, cy), style = st)
                    }
                    "local_fire_department", "whatshot" -> {
                        val flame = Path().apply {
                            moveTo(cx, h * 0.14f)
                            cubicTo(w * 0.82f, h * 0.36f, w * 0.84f, h * 0.82f, cx, h * 0.84f)
                            cubicTo(w * 0.16f, h * 0.82f, w * 0.18f, h * 0.44f, cx, h * 0.14f); close()
                        }
                        if (filled) drawPath(flame, tint) else drawPath(flame, tint, style = thin)
                    }
                    "eco", "local_florist", "park", "spa" -> {
                        val leaf = Path().apply {
                            moveTo(w * 0.22f, h * 0.78f)
                            cubicTo(w * 0.22f, h * 0.28f, w * 0.56f, h * 0.18f, w * 0.82f, h * 0.18f)
                            cubicTo(w * 0.82f, h * 0.56f, w * 0.60f, h * 0.80f, w * 0.22f, h * 0.78f); close()
                        }
                        drawPath(leaf, tint, style = thin)
                        drawLine(tint, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.60f, h * 0.40f), sw * 0.78f, StrokeCap.Round)
                    }
                    "coffee", "local_cafe" -> {
                        drawRoundRect(tint, Offset(w * 0.22f, h * 0.36f), Size(w * 0.46f, h * 0.38f), CornerRadius(w * 0.10f), style = thin)
                        drawArc(tint, -90f, 180f, false, Offset(w * 0.60f, h * 0.42f), Size(w * 0.22f, h * 0.22f), style = thin)
                        drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.74f, h * 0.82f), sw * 0.85f, StrokeCap.Round)
                    }
                    "celebration", "workspace_premium", "new_releases", "recommend" -> {
                        drawCircle(tint, m * 0.28f, Offset(cx, h * 0.44f), style = thin)
                        drawPath(Path().apply { moveTo(w * 0.34f, h * 0.66f); lineTo(w * 0.28f, h * 0.86f); lineTo(cx, h * 0.78f); lineTo(w * 0.72f, h * 0.86f); lineTo(w * 0.66f, h * 0.66f) }, tint, style = thin)
                        drawCircle(tint, m * 0.08f, Offset(cx, h * 0.44f))
                    }
                    "linear_scale" -> {
                        drawLine(tint, Offset(w * 0.20f, cy), Offset(w * 0.80f, cy), sw * 0.82f, StrokeCap.Round)
                        drawCircle(tint, m * 0.09f, Offset(w * 0.24f, cy))
                        drawCircle(tint, m * 0.09f, Offset(cx, cy))
                        drawCircle(tint, m * 0.09f, Offset(w * 0.76f, cy))
                    }
                    "vertical_align_top" -> {
                        drawLine(tint, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.78f, h * 0.20f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(cx, h * 0.80f), Offset(cx, h * 0.36f), sw, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.32f, h * 0.50f); lineTo(cx, h * 0.34f); lineTo(w * 0.68f, h * 0.50f) }, tint, style = st)
                    }
                    "start" -> {
                        drawLine(tint, Offset(w * 0.20f, h * 0.24f), Offset(w * 0.20f, h * 0.76f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.38f, cy), Offset(w * 0.80f, cy), sw, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.64f, h * 0.34f); lineTo(w * 0.80f, cy); lineTo(w * 0.64f, h * 0.66f) }, tint, style = st)
                    }
                    "translate" -> {
                        drawLine(tint, Offset(w * 0.18f, h * 0.32f), Offset(w * 0.54f, h * 0.32f), sw * 0.84f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.36f, h * 0.20f), Offset(w * 0.36f, h * 0.32f), sw * 0.84f, StrokeCap.Round)
                        drawPath(Path().apply { moveTo(w * 0.46f, h * 0.32f); cubicTo(w * 0.42f, h * 0.52f, w * 0.28f, h * 0.62f, w * 0.20f, h * 0.66f) }, tint, style = thin)
                        drawMiniGlyphA(w * 0.50f, h * 0.46f, m * 0.30f, tint, sw * 0.82f)
                    }
                    "explore" -> {
                        drawCircle(tint, m * 0.37f, Offset(cx, cy), style = thin)
                        val needle = roundedPolygonPath(
                            listOf(Offset(w * 0.66f, h * 0.34f), Offset(w * 0.54f, h * 0.56f), Offset(w * 0.34f, h * 0.66f), Offset(w * 0.46f, h * 0.44f)),
                            m * 0.03f,
                        )
                        drawPath(needle, tint)
                    }
                    "label", "label_off" -> {
                        val tag = Path().apply {
                            moveTo(w * 0.18f, h * 0.28f); lineTo(w * 0.62f, h * 0.28f)
                            lineTo(w * 0.84f, cy); lineTo(w * 0.62f, h * 0.72f)
                            lineTo(w * 0.18f, h * 0.72f); close()
                        }
                        drawPath(tag, tint, style = thin)
                        if (name == "label_off") drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), sw * 0.94f, StrokeCap.Round)
                    }
                    "auto_stories" -> {
                        drawPath(Path().apply {
                            moveTo(w * 0.14f, h * 0.26f); quadraticTo(w * 0.32f, h * 0.20f, cx, h * 0.30f)
                            quadraticTo(w * 0.68f, h * 0.20f, w * 0.86f, h * 0.26f); lineTo(w * 0.86f, h * 0.76f)
                            quadraticTo(w * 0.68f, h * 0.70f, cx, h * 0.80f); quadraticTo(w * 0.32f, h * 0.70f, w * 0.14f, h * 0.76f); close()
                        }, tint, style = thin)
                        drawLine(tint, Offset(cx, h * 0.30f), Offset(cx, h * 0.80f), sw * 0.76f, StrokeCap.Round)
                    }
                    "slideshow", "video_settings", "animation" -> {
                        drawRoundRect(tint, Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.56f), CornerRadius(w * 0.12f), style = thin)
                        drawPath(roundedPolygonPath(listOf(Offset(w * 0.43f, h * 0.38f), Offset(w * 0.63f, cy), Offset(w * 0.43f, h * 0.62f)), m * 0.04f), tint)
                    }
                    "center_focus_weak" -> {
                        drawPath(Path().apply { moveTo(w * 0.20f, h * 0.38f); lineTo(w * 0.20f, h * 0.20f); lineTo(w * 0.38f, h * 0.20f) }, tint, style = thin)
                        drawPath(Path().apply { moveTo(w * 0.62f, h * 0.20f); lineTo(w * 0.80f, h * 0.20f); lineTo(w * 0.80f, h * 0.38f) }, tint, style = thin)
                        drawPath(Path().apply { moveTo(w * 0.80f, h * 0.62f); lineTo(w * 0.80f, h * 0.80f); lineTo(w * 0.62f, h * 0.80f) }, tint, style = thin)
                        drawPath(Path().apply { moveTo(w * 0.38f, h * 0.80f); lineTo(w * 0.20f, h * 0.80f); lineTo(w * 0.20f, h * 0.62f) }, tint, style = thin)
                        drawCircle(tint, m * 0.12f, Offset(cx, cy), style = thin)
                    }
                    "flight_takeoff" -> {
                        drawLine(tint, Offset(w * 0.16f, h * 0.78f), Offset(w * 0.84f, h * 0.78f), sw * 0.86f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.18f, h * 0.54f), Offset(w * 0.82f, h * 0.30f), sw * 1.15f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.42f, h * 0.22f), Offset(w * 0.58f, h * 0.39f), sw * 0.92f, StrokeCap.Round)
                    }
                    "thermostat" -> {
                        drawRoundRect(tint, Offset(w * 0.40f, h * 0.16f), Size(w * 0.20f, h * 0.44f), CornerRadius(w * 0.10f), style = thin)
                        drawCircle(tint, m * 0.15f, Offset(cx, h * 0.68f))
                    }
                    "cookie" -> {
                        drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                        drawCircle(tint, m * 0.055f, Offset(w * 0.40f, h * 0.38f))
                        drawCircle(tint, m * 0.055f, Offset(w * 0.62f, h * 0.44f))
                        drawCircle(tint, m * 0.055f, Offset(w * 0.44f, h * 0.64f))
                    }
                    "gamepad" -> {
                        drawRoundRect(tint, Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.42f), CornerRadius(h * 0.21f), style = thin)
                        drawLine(tint, Offset(w * 0.30f, cy), Offset(w * 0.44f, cy), sw * 0.8f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.37f, h * 0.43f), Offset(w * 0.37f, h * 0.57f), sw * 0.8f, StrokeCap.Round)
                        drawCircle(tint, m * 0.048f, Offset(w * 0.62f, h * 0.46f))
                        drawCircle(tint, m * 0.048f, Offset(w * 0.70f, h * 0.56f))
                    }
                    "cake" -> {
                        drawRoundRect(tint, Offset(w * 0.18f, h * 0.46f), Size(w * 0.64f, h * 0.36f), CornerRadius(w * 0.09f), style = thin)
                        drawLine(tint, Offset(cx, h * 0.26f), Offset(cx, h * 0.46f), sw * 0.9f, StrokeCap.Round)
                        drawCircle(tint, m * 0.06f, Offset(cx, h * 0.20f))
                    }
                    "bug_report" -> {
                        drawOval(tint, Offset(w * 0.30f, h * 0.28f), Size(w * 0.40f, h * 0.52f), style = thin)
                        drawLine(tint, Offset(w * 0.16f, h * 0.44f), Offset(w * 0.30f, h * 0.48f), sw * 0.78f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.70f, h * 0.48f), Offset(w * 0.84f, h * 0.44f), sw * 0.78f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.16f, h * 0.64f), Offset(w * 0.30f, h * 0.60f), sw * 0.78f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.70f, h * 0.60f), Offset(w * 0.84f, h * 0.64f), sw * 0.78f, StrokeCap.Round)
                    }
                    "running_with_errors", "perm_device_information" -> {
                        drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                        drawLine(tint, Offset(cx, h * 0.30f), Offset(cx, h * 0.54f), sw * 0.9f, StrokeCap.Round)
                        drawCircle(tint, m * 0.048f, Offset(cx, h * 0.68f))
                    }
                    "dynamic_feed" -> {
                        drawRoundRect(tint, Offset(w * 0.28f, h * 0.20f), Size(w * 0.56f, h * 0.44f), CornerRadius(w * 0.09f), style = thin)
                        drawPath(Path().apply { moveTo(w * 0.16f, h * 0.40f); lineTo(w * 0.16f, h * 0.74f); lineTo(w * 0.62f, h * 0.74f) }, tint, style = thin)
                    }
                    "gavel" -> {
                        drawLine(tint, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.56f, h * 0.44f), sw, StrokeCap.Round)
                        drawRoundRect(tint, Offset(w * 0.42f, h * 0.18f), Size(w * 0.38f, h * 0.22f), CornerRadius(w * 0.06f), style = thin)
                    }
                    "psychology" -> {
                        drawCircle(tint, m * 0.30f, Offset(cx, h * 0.46f), style = thin)
                        drawPath(Path().apply { moveTo(w * 0.34f, h * 0.72f); lineTo(w * 0.34f, h * 0.84f); lineTo(w * 0.66f, h * 0.84f); lineTo(w * 0.66f, h * 0.72f) }, tint, style = thin)
                        drawCircle(tint, m * 0.08f, Offset(cx, h * 0.46f))
                    }
                    "theater_comedy" -> {
                        drawCircle(tint, m * 0.36f, Offset(cx, cy), style = thin)
                        drawCircle(tint, m * 0.055f, Offset(w * 0.38f, h * 0.42f))
                        drawCircle(tint, m * 0.055f, Offset(w * 0.62f, h * 0.42f))
                        drawArc(tint, 15f, 150f, false, Offset(w * 0.34f, h * 0.48f), Size(w * 0.32f, h * 0.22f), style = thin)
                    }
                    "waving_hand" -> {
                        drawRoundRect(tint, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.52f), CornerRadius(w * 0.18f), style = thin)
                        drawLine(tint, Offset(w * 0.42f, h * 0.16f), Offset(w * 0.42f, h * 0.32f), sw * 0.82f, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.58f, h * 0.18f), Offset(w * 0.58f, h * 0.32f), sw * 0.82f, StrokeCap.Round)
                    }
                    "wifi_find" -> {
                        drawArc(tint, 222f, 96f, false, Offset(w * 0.10f, h * 0.22f), Size(w * 0.74f, h * 0.74f), style = st)
                        drawCircle(tint, m * 0.14f, Offset(w * 0.60f, h * 0.64f), style = thin)
                        drawLine(tint, Offset(w * 0.70f, h * 0.74f), Offset(w * 0.84f, h * 0.86f), sw * 0.88f, StrokeCap.Round)
                    }
                    else -> {
                        drawCircle(tint, m * 0.32f, Offset(cx, cy), style = thin)
                        drawCircle(tint, m * 0.10f, Offset(cx, cy))
                    }
                }
            }

        else -> return false
    }
    return true
}

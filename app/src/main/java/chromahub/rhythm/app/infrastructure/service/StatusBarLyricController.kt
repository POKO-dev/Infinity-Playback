/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import chromahub.rhythm.app.R

/**
 * Live synced lyrics ticker bridge supporting:
 * - Native Android 16/17 `PromotedOngoing` + `shortCriticalText` Live Updates (bridges natively to HyperOS Super Island)
 * - Optional Xiaomi HyperOS Focus (`miui.focus.param`) metadata extras
 * - Legacy Flyme / Super Status Bar ticker flags (`FLAG_ALWAYS_SHOW_TICKER` / `FLAG_ONLY_UPDATE_TICKER`)
 *
 * Uses rate limiting and string deduplication so Android NotificationManager rate shedding is never triggered.
 */
class StatusBarLyricController(
    private val context: Context,
    private val channelId: String
) {
    companion object {
        private const val TAG = "StatusBarLyric"
        const val NOTIFICATION_ID = 1003
        const val FLAG_ALWAYS_SHOW_TICKER = 0x01000000
        const val FLAG_ONLY_UPDATE_TICKER = 0x02000000
        private const val MIN_UPDATE_INTERVAL_MS = 350L

        internal fun applyTickerFlags(baseFlags: Int): Int =
            baseFlags or FLAG_ALWAYS_SHOW_TICKER or FLAG_ONLY_UPDATE_TICKER

        internal fun shouldEmitUpdate(
            newLine: String?,
            lastLine: String?,
            nowMs: Long,
            lastEmitMs: Long
        ): Boolean {
            val clean = newLine?.trim().orEmpty()
            if (clean.isEmpty() || clean == lastLine) return false
            return (nowMs - lastEmitMs) >= MIN_UPDATE_INTERVAL_MS
        }
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private var lastEmittedLine: String? = null
    private var lastEmitTimeMs: Long = 0L

    fun updateLyric(
        line: String?,
        enabled: Boolean,
        isPlaying: Boolean,
        hyperOsFocusEnabled: Boolean = false,
        trackSubtitle: String? = null,
        artwork: Bitmap? = null,
    ) {
        if (!enabled || !isPlaying || line.isNullOrBlank()) {
            clear()
            return
        }
        val clean = line.trim()
        val now = SystemClock.elapsedRealtime()
        if (!shouldEmitUpdate(clean, lastEmittedLine, now, lastEmitTimeMs)) return

        lastEmittedLine = clean
        lastEmitTimeMs = now

        runCatching {
            val builder = Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(clean)
                .setContentText(trackSubtitle?.takeIf { it.isNotBlank() } ?: "Now Playing")
                .setTicker(clean)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false)
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(OxytocinLiveUpdateController.buildOpenPlayerPendingIntent(context, 2005))

            if (artwork != null && !artwork.isRecycled) {
                builder.setLargeIcon(artwork)
            }

            // Apply Android 16/17 PromotedOngoing & shortCriticalText directly on the real builder!
            OxytocinLiveUpdateController.applyPromotedOngoing(
                builder = builder,
                shortText = clean.take(28),
            )

            // Opt-in Xiaomi HyperOS Focus metadata bridge
            if (hyperOsFocusEnabled) {
                OxytocinLiveUpdateController.applyHyperOsFocusExtras(
                    builder = builder,
                    ticker = clean,
                    title = clean,
                    business = "music",
                )
            }

            val notification: Notification = builder.build()
            notification.flags = applyTickerFlags(notification.flags)

            notificationManager?.notify(NOTIFICATION_ID, notification)
        }.onFailure { e ->
            Log.v(TAG, "Unable to post live status-bar lyric pill", e)
        }
    }

    fun clear() {
        if (lastEmittedLine == null) return
        lastEmittedLine = null
        lastEmitTimeMs = 0L
        try {
            notificationManager?.cancel(NOTIFICATION_ID)
        } catch (e: Exception) {
            Log.v(TAG, "Unable to cancel live status-bar lyric pill", e)
        }
    }
}

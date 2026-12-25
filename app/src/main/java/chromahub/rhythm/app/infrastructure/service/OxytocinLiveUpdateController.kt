/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import chromahub.rhythm.app.R
import chromahub.rhythm.app.activities.MainActivity
import java.util.Locale

/**
 * Unified Android 16/17 (API 36+) Live Updates & HyperOS Super Island bridge.
 *
 * Uses safe reflection for API 36+ `PromotedOngoing`, `shortCriticalText`, and
 * `Notification.ProgressStyle` so builds remain backwards-compatible down to API 26
 * while natively promoting ongoing pills into Android Live Updates and HyperOS Super Island.
 */
object OxytocinLiveUpdateController {
    private const val TAG = "OxytocinLiveUpdate"
    const val LIVE_UPDATES_CHANNEL_ID = "OxytocinLiveUpdates"
    const val SLEEP_TIMER_LIVE_ID = 1002
    const val OFFLINE_DOWNLOAD_LIVE_ID = 1004

    private const val ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS =
        "android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"

    fun isPromotionSupported(): Boolean = Build.VERSION.SDK_INT >= 36

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return runCatching {
            val method = NotificationManager::class.java.getMethod("canPostPromotedNotifications")
            (method.invoke(nm) as? Boolean) == true
        }.getOrDefault(false)
    }

    fun createPromotedPermissionIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= 36) {
            val promo = Intent(ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (promo.resolveActivity(context.packageManager) != null) {
                return promo
            }
        }
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun ensureLiveUpdatesChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(LIVE_UPDATES_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            LIVE_UPDATES_CHANNEL_ID,
            "Oxytocin Live Updates",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Live pills for synced lyrics, sleep timer, and offline downloads"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    /**
     * Applies Android 16/17 `PromotedOngoing` + `shortCriticalText` directly on the real
     * [Notification.Builder] instance that will be built and posted.
     */
    fun applyPromotedOngoing(
        builder: Notification.Builder,
        shortText: String?,
    ) {
        if (Build.VERSION.SDK_INT < 36) return
        runCatching {
            Notification.Builder::class.java
                .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                .invoke(builder, true)
        }.onFailure { e ->
            Log.v(TAG, "setRequestPromotedOngoing unavailable", e)
        }
        if (!shortText.isNullOrBlank()) {
            runCatching {
                Notification.Builder::class.java
                    .getMethod("setShortCriticalText", String::class.java)
                    .invoke(builder, shortText.take(28))
            }.onFailure { e ->
                Log.v(TAG, "setShortCriticalText unavailable", e)
            }
        }
    }

    /**
     * Applies Android 16/17 `Notification.ProgressStyle` when available; falls back to classic
     * `setProgress` on Android 15 and older.
     */
    fun applyProgressStyle(
        builder: Notification.Builder,
        progress: Int,
        max: Int,
        indeterminate: Boolean = false,
    ) {
        val safeMax = max.coerceAtLeast(1)
        val safeProgress = progress.coerceIn(0, safeMax)
        val scaled = ((safeProgress.toLong() * 1000L) / safeMax.toLong()).toInt().coerceIn(0, 1000)

        if (Build.VERSION.SDK_INT >= 36) {
            val applied = runCatching {
                val styleCls = Class.forName("android.app.Notification\$ProgressStyle")
                val style = styleCls.getDeclaredConstructor().newInstance()
                if (indeterminate) {
                    styleCls.getMethod("setProgressIndeterminate", Boolean::class.javaPrimitiveType)
                        .invoke(style, true)
                } else {
                    styleCls.getMethod("setProgress", Int::class.javaPrimitiveType)
                        .invoke(style, scaled)
                }
                builder.style = style as Notification.Style
                true
            }.getOrDefault(false)
            if (applied) return
        }
        builder.setProgress(safeMax, safeProgress, indeterminate)
    }

    fun applyHyperOsFocusExtras(
        builder: Notification.Builder,
        ticker: String,
        title: String,
        business: String = "music",
    ) {
        val safeTicker = escapeJson(ticker)
        val safeTitle = escapeJson(title)
        val extras = Bundle().apply {
            putString(
                "miui.focus.param",
                """{"param_v2":{"protocol":1,"business":"$business","ticker":"$safeTicker","baseInfo":{"title":"$safeTitle","type":2}}}"""
            )
            putBoolean("miui.focus.enable", true)
        }
        builder.addExtras(extras)
    }

    fun buildOpenPlayerPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_PLAYER, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun postSleepTimerLiveUpdate(
        context: Context,
        channelId: String,
        remainingMs: Long,
        totalMs: Long,
        pauseOnly: Boolean,
        hyperOsFocusEnabled: Boolean,
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val safeTotalSec = (totalMs / 1000L).coerceAtLeast(1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val remainingSec = (remainingMs / 1000L).coerceIn(0L, safeTotalSec.toLong()).toInt()
        val completedSec = (safeTotalSec - remainingSec).coerceIn(0, safeTotalSec)
        val formattedTime = formatRemaining(remainingMs)
        val title = context.getString(R.string.notification_sleep_timer_title)
        val content = if (pauseOnly) {
            context.getString(R.string.notification_sleep_timer_pause_in, formattedTime)
        } else {
            context.getString(R.string.notification_sleep_timer_stop_in, formattedTime)
        }

        val extendIntent = Intent(context, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_EXTEND_SLEEP_TIMER
        }
        val extendPending = PendingIntent.getService(
            context,
            2002,
            extendIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cancelIntent = Intent(context, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_STOP_SLEEP_TIMER
        }
        val cancelPending = PendingIntent.getService(
            context,
            2003,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_timer)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setTimeoutAfter(90_000L)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(buildOpenPlayerPendingIntent(context, 2001))
            .addAction(
                Notification.Action.Builder(null, "+10 min", extendPending).build()
            )
            .addAction(
                Notification.Action.Builder(null, "Cancel", cancelPending).build()
            )

        applyProgressStyle(builder, completedSec, safeTotalSec, indeterminate = false)
        applyPromotedOngoing(builder, shortText = formattedTime)
        if (hyperOsFocusEnabled) {
            applyHyperOsFocusExtras(builder, ticker = formattedTime, title = content, business = "music")
        }

        runCatching {
            nm.notify(SLEEP_TIMER_LIVE_ID, builder.build())
        }.onFailure { e ->
            Log.v(TAG, "Unable to post sleep timer live update", e)
        }
    }

    fun postOfflineDownloadLiveUpdate(
        context: Context,
        completed: Int,
        total: Int,
        statusMessage: String,
        hyperOsFocusEnabled: Boolean,
    ) {
        ensureLiveUpdatesChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val safeTotal = total.coerceAtLeast(1)
        val safeCompleted = completed.coerceIn(0, safeTotal)
        val pct = if (total > 0) ((safeCompleted * 100L) / safeTotal).toInt().coerceIn(0, 100) else 0
        val pillText = if (total > 0) "$pct%" else "Syncing"
        val title = if (total > 0) "Saving offline · $pct%" else "Saving offline…"
        val detail = statusMessage.trim().ifBlank { "Covers & lyrics" }
        val body = if (total > 0) {
            "$safeCompleted of $safeTotal · $detail"
        } else {
            detail
        }

        val stopIntent = Intent(context, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_CANCEL_OFFLINE_DOWNLOAD
        }
        val stopPending = PendingIntent.getService(
            context,
            2006,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = Notification.Builder(context, LIVE_UPDATES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_download)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText(if (total > 0) "$safeCompleted/$safeTotal" else null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setTimeoutAfter(90_000L)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(buildOpenPlayerPendingIntent(context, 2004))
            .addAction(
                Notification.Action.Builder(null, "Stop", stopPending).build()
            )

        applyProgressStyle(
            builder = builder,
            progress = safeCompleted,
            max = safeTotal,
            indeterminate = total <= 0,
        )
        applyPromotedOngoing(builder, shortText = pillText)
        if (hyperOsFocusEnabled) {
            applyHyperOsFocusExtras(builder, ticker = pillText, title = title, business = "music")
        }

        runCatching {
            nm.notify(OFFLINE_DOWNLOAD_LIVE_ID, builder.build())
        }.onFailure { e ->
            Log.v(TAG, "Unable to post offline download live update", e)
        }
    }

    fun cancelSleepTimerLiveUpdate(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(SLEEP_TIMER_LIVE_ID) }
    }

    fun cancelLyricLiveUpdate(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(StatusBarLyricController.NOTIFICATION_ID) }
    }

    fun cancelOfflineDownloadLiveUpdate(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(OFFLINE_DOWNLOAD_LIVE_ID) }
    }

    fun cancelAllLiveUpdates(context: Context) {
        cancelLyricLiveUpdate(context)
        cancelSleepTimerLiveUpdate(context)
        cancelOfflineDownloadLiveUpdate(context)
    }

    private fun formatRemaining(milliseconds: Long): String {
        val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}

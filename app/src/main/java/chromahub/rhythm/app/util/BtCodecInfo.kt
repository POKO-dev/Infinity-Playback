/*
 * Copyright (C) 2025 nift4 (Gramophone)
 * Modified for Rhythm by Anjishnu Nandi (cromaguy)
 *
 * SPDX-FileCopyrightText: 2025 nift4 <https://github.com/FoedusProgramme/Gramophone>
 * SPDX-FileCopyrightText: 2025-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothCodecConfig
import android.bluetooth.BluetoothCodecStatus
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.os.Build
import android.os.Parcelable
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import android.util.Log
import kotlinx.parcelize.Parcelize

@Parcelize
data class BtCodecInfo(
    val codec: String?,
    val sampleRateHz: Int?,
    val channelConfig: Int?,
    val bitsPerSample: Int?,
    val quality: String?,
    val isLeAudio: Boolean = false,
    val bitrateKbps: Int? = null,
) : Parcelable {
    companion object {
        private const val TAG = "BtCodecInfo"

        /**
         * Returns a crisp transfer-rate label (`kb/s` or `Mb/s`) for Classic A2DP and LE Audio codecs.
         */
        fun estimateTransferRate(
            codec: String?,
            sampleRateHz: Int?,
            quality: String?,
            bitrateKbps: Int? = null,
            isLeAudio: Boolean = false,
        ): String {
            if (bitrateKbps != null && bitrateKbps > 0) {
                return if (bitrateKbps >= 1000) {
                    String.format(java.util.Locale.US, "%.2f Mb/s", bitrateKbps / 1000.0)
                } else {
                    "$bitrateKbps kb/s"
                }
            }
            val q = quality.orEmpty().lowercase(java.util.Locale.US)
            val rateMatch = Regex("(\\d{3,4})\\s*kbps").find(q)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (rateMatch != null && rateMatch > 0) {
                return "$rateMatch kb/s"
            }
            val norm = codec.orEmpty().trim().uppercase(java.util.Locale.US)
            val is44k = (sampleRateHz ?: 48000) % 44100 == 0
            return when {
                isLeAudio || norm.contains("LC3") -> "160–320 kb/s"
                norm.contains("APTX LOSSLESS") -> "1.1–1.2 Mb/s"
                norm.contains("LHDC V5") -> "Up to 1.0 Mb/s"
                norm.contains("LHDC") -> "900 kb/s"
                norm.contains("LDAC") -> if (is44k) "303–909 kb/s (Auto)" else "330–990 kb/s (Auto)"
                norm.contains("APTX ADAPTIVE") -> "279–860 kb/s"
                norm.contains("APTX HD") -> "576 kb/s"
                norm.contains("APTX") -> if (is44k) "352 kb/s" else "384 kb/s"
                norm.contains("OPUS") -> "256–510 kb/s"
                norm.contains("AAC") -> "256 kb/s"
                norm.contains("SBC") -> if (is44k) "328 kb/s" else "345 kb/s"
                else -> "Adaptive"
            }
        }

        /**
         * Fallback LE Audio telemetry when OEM permissions hide `getCodecStatus(groupId)`.
         */
        fun fromLeAudioFallback(sampleRateHz: Int? = 48000, channels: Int = 2): BtCodecInfo {
            val chCfg = if (channels <= 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
            return BtCodecInfo(
                codec = "LC3",
                sampleRateHz = sampleRateHz ?: 48000,
                channelConfig = chCfg,
                bitsPerSample = 16,
                quality = "160–320 kb/s",
                isLeAudio = true,
                bitrateKbps = null,
            )
        }

        /**
         * Parses an Android 13+ `BluetoothLeAudioCodecConfig` via safe reflection so it compiles
         * and runs cleanly across API 26–37 and OEM SDK variants.
         */
        fun fromLeAudioCodecConfig(codecConfig: Any?): BtCodecInfo? {
            if (codecConfig == null) return null
            return try {
                val cls = codecConfig.javaClass
                val codecName = runCatching {
                    cls.getMethod("getCodecName").invoke(codecConfig) as? String
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "LC3"
                val srFlag = runCatching {
                    cls.getMethod("getSampleRate").invoke(codecConfig) as? Int
                }.getOrNull() ?: 0
                val sr = when (srFlag) {
                    1 -> 8000
                    2 -> 16000
                    4 -> 24000
                    8 -> 32000
                    16 -> 44100
                    32 -> 48000
                    else -> if (srFlag in 8000..192000) srFlag else 48000
                }
                val bitsFlag = runCatching {
                    cls.getMethod("getBitsPerSample").invoke(codecConfig) as? Int
                }.getOrNull() ?: 0
                val bits = when (bitsFlag) {
                    1 -> 16
                    2 -> 24
                    4 -> 32
                    else -> if (bitsFlag in 16..32) bitsFlag else 16
                }
                val chFlag = runCatching {
                    cls.getMethod("getChannelCount").invoke(codecConfig) as? Int
                }.getOrNull() ?: 0
                val chCount = when {
                    chFlag and 2 != 0 -> 2
                    chFlag == 1 -> 1
                    else -> 2
                }
                val octets = runCatching {
                    cls.getMethod("getOctetsPerCodecFrame").invoke(codecConfig) as? Int
                }.getOrNull() ?: 0
                val frameDurFlag = runCatching {
                    cls.getMethod("getFrameDuration").invoke(codecConfig) as? Int
                }.getOrNull() ?: 0
                val frameMs = when (frameDurFlag) {
                    1 -> 7.5
                    2 -> 10.0
                    else -> 10.0
                }
                val computedKbps = if (octets > 0 && frameMs > 0.0) {
                    ((octets * 8.0 * chCount) / frameMs).toInt().coerceIn(16, 1200)
                } else null
                val qualityStr = estimateTransferRate(
                    codec = codecName,
                    sampleRateHz = sr,
                    quality = null,
                    bitrateKbps = computedKbps,
                    isLeAudio = true,
                )
                BtCodecInfo(
                    codec = codecName,
                    sampleRateHz = sr,
                    channelConfig = if (chCount == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO,
                    bitsPerSample = bits,
                    quality = qualityStr,
                    isLeAudio = true,
                    bitrateKbps = computedKbps,
                )
            } catch (t: Throwable) {
                Log.d(TAG, "Failed fromLeAudioCodecConfig: ${t.message}")
                null
            }
        }

        fun fromCodecConfig(codecConfig: BluetoothCodecConfig?): BtCodecInfo? {
            if (codecConfig == null) return null
            try {
                val codec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM)
                    codecConfig.extendedCodecType?.codecName
                else {
                    val ct = @Suppress("deprecation") @SuppressLint("NewApi") codecConfig.codecType
                    val name = getCodecNameReflection(codecConfig)?.trim() ?: when {
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC -> "SBC"
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC -> "AAC"
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX -> "aptX"
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX_HD -> "aptX HD"
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC -> "LDAC"
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_LC3 -> "LC3"
                        ct == @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_OPUS -> "OPUS"
                        @Suppress("deprecation") @SuppressLint("NewApi") codecConfig.codecType ==
                                @Suppress("deprecation") BluetoothCodecConfig.SOURCE_CODEC_TYPE_INVALID -> "INVALID CODEC"

                        else -> "UNKNOWN CODEC(${@Suppress("deprecation") @SuppressLint("NewApi") codecConfig.codecType})"
                    }
                    when (name) {
                        // P returns without space, some newer versions added space
                        "LHDCV2" -> "LHDC V2"
                        "LHDCV3" -> "LHDC V3"
                        "LHDCV5" -> "LHDC V5"
                        // other known ones: aptX Adaptive, aptX TWS+
                        else -> name
                    }
                }
                val sr = when ((@SuppressLint("NewApi") codecConfig.sampleRate)) {
                    BluetoothCodecConfig.SAMPLE_RATE_44100 -> 44100
                    BluetoothCodecConfig.SAMPLE_RATE_48000 -> 48000
                    BluetoothCodecConfig.SAMPLE_RATE_88200 -> 88200
                    BluetoothCodecConfig.SAMPLE_RATE_96000 -> 96000
                    BluetoothCodecConfig.SAMPLE_RATE_176400 -> 176400
                    BluetoothCodecConfig.SAMPLE_RATE_192000 -> 192000
                    else -> {
                        Log.e(
                            TAG, "unknown sample rate flag " +
                                    (@SuppressLint("NewApi") codecConfig.sampleRate)
                        ); null
                    }
                }
                return BtCodecInfo(
                    codec, sr, when ((@SuppressLint("NewApi")
                    codecConfig.channelMode)) {
                        BluetoothCodecConfig.CHANNEL_MODE_NONE -> AudioFormat.CHANNEL_INVALID
                        BluetoothCodecConfig.CHANNEL_MODE_MONO -> AudioFormat.CHANNEL_OUT_MONO
                        BluetoothCodecConfig.CHANNEL_MODE_STEREO -> AudioFormat.CHANNEL_OUT_STEREO
                        else -> {
                            Log.e(
                                TAG, "unknown channel mode flag " +
                                        (@SuppressLint("NewApi") codecConfig.channelMode)
                            ); null
                        }
                    }, when ((@SuppressLint("NewApi") codecConfig.bitsPerSample)) {
                        BluetoothCodecConfig.BITS_PER_SAMPLE_16 -> 16
                        BluetoothCodecConfig.BITS_PER_SAMPLE_24 -> 24
                        BluetoothCodecConfig.BITS_PER_SAMPLE_32 -> 32
                        else -> {
                            Log.e(
                                TAG, "unknown bit per sample flag " +
                                        (@SuppressLint("NewApi") codecConfig.bitsPerSample)
                            ); null
                        }
                    }, (@SuppressLint("NewApi") if (codec == "LDAC") when {
                        codecConfig.codecSpecific1 == 1003L || codecConfig.codecSpecific1 == 0L -> "Auto"
                        codecConfig.codecSpecific1 == 1002L && ((sr ?: 1) % 48000) == 0 -> "330kbps"
                        codecConfig.codecSpecific1 == 1001L && ((sr ?: 1) % 48000) == 0 -> "660kbps"
                        codecConfig.codecSpecific1 == 1000L && ((sr ?: 1) % 48000) == 0 -> "990kbps"
                        codecConfig.codecSpecific1 == 1002L && ((sr ?: 1) % 44100) == 0 -> "303kbps"
                        codecConfig.codecSpecific1 == 1001L && ((sr ?: 1) % 44100) == 0 -> "606kbps"
                        codecConfig.codecSpecific1 == 1000L && ((sr ?: 1) % 44100) == 0 -> "909kbps"
                        else -> "ERROR (${codecConfig.codecSpecific1}; sr)"
                    } else null),
                    isLeAudio = false,
                    bitrateKbps = if (codec == "LDAC") {
                        @SuppressLint("NewApi")
                        when (codecConfig.codecSpecific1) {
                            1002L -> if (((sr ?: 1) % 48000) == 0) 330 else 303
                            1001L -> if (((sr ?: 1) % 48000) == 0) 660 else 606
                            1000L -> if (((sr ?: 1) % 48000) == 0) 990 else 909
                            else -> null
                        }
                    } else null,
                )
            } catch (t: Throwable) {
                Log.e(TAG, "Failed fromCodecConfig", t)
                return null
            }
        }

        private fun getCodecNameReflection(codecConfig: BluetoothCodecConfig): String? {
            return try {
                @SuppressLint("NewApi")
                BluetoothCodecConfig::class.java.getMethod("getCodecName")
                    .invoke(codecConfig) as String
            } catch (_: Throwable) {
                try {
                    @SuppressLint("NewApi")
                    BluetoothCodecConfig::class.java.getMethod("getCodecName", Int::class.java)
                        .invoke(
                            null,
                            @Suppress("deprecation") codecConfig.codecType
                        ) as String
                } catch (t: Throwable) {
                    Log.d(TAG, "reflection failed: ${t.message}")
                    return null
                }
            }.takeIf { !it.startsWith("UNKNOWN CODEC") }
        }

        fun getCodec(context: Context, callback: (BtCodecInfo?) -> Unit): Proxy? {
            val appContext = context.applicationContext ?: context
            val adapter =
                ContextCompat.getSystemService(appContext, BluetoothManager::class.java)?.adapter
                    ?: return null
            val sl = Proxy(adapter, callback, appContext)
            if (!adapter.getProfileProxy(appContext, sl, BluetoothProfile.A2DP)) {
                Log.e(TAG, "getProfileProxy error")
                sl.close()
                callback(null)
                return null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    // BluetoothProfile.LE_AUDIO = 22
                    adapter.getProfileProxy(appContext, sl, 22)
                }
            }
            return sl
        }

        class Proxy(
            val adapter: BluetoothAdapter,
            callback: (BtCodecInfo?) -> Unit,
            context: Context
        ) : BluetoothProfile.ServiceListener {
            private val appContext: Context = context.applicationContext ?: context
            private var callback: ((BtCodecInfo?) -> Unit)? = callback
            var a2dp: BluetoothA2dp? = null
            var leAudio: BluetoothProfile? = null

            fun close() {
                a2dp?.let { proxy ->
                    try {
                        adapter.closeProfileProxy(BluetoothProfile.A2DP, proxy)
                    } catch (e: Exception) {
                        Log.d(TAG, "Failed to close A2DP profile proxy", e)
                    }
                }
                leAudio?.let { proxy ->
                    try {
                        adapter.closeProfileProxy(22, proxy)
                    } catch (e: Exception) {
                        Log.d(TAG, "Failed to close LE Audio profile proxy", e)
                    }
                }
                a2dp = null
                leAudio = null
                callback = null
            }

            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                val currentCallback = callback
                if (currentCallback == null) {
                    try {
                        adapter.closeProfileProxy(profile, proxy)
                    } catch (_: Exception) {}
                    return
                }
                if (profile == 22 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    leAudio = proxy
                    if (ContextCompat.checkSelfPermission(
                            appContext,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        return
                    }
                    runCatching {
                        val connected = proxy.connectedDevices
                        val dev = connected.firstOrNull() ?: return@runCatching
                        val groupId = proxy.javaClass
                            .getMethod("getGroupId", BluetoothDevice::class.java)
                            .invoke(proxy, dev) as? Int ?: return@runCatching
                        val codecStatus = proxy.javaClass
                            .getMethod("getCodecStatus", Int::class.javaPrimitiveType)
                            .invoke(proxy, groupId)
                        val outCfg = codecStatus?.javaClass
                            ?.getMethod("getOutputCodecConfig")
                            ?.invoke(codecStatus)
                        val parsed = fromLeAudioCodecConfig(outCfg) ?: fromLeAudioFallback()
                        currentCallback(parsed)
                    }.onFailure {
                        Log.d(TAG, "LE Audio codec query unavailable: ${it.message}")
                    }
                    return
                }
                if (profile != BluetoothProfile.A2DP) {
                    Log.e(TAG, "wrong profile $profile connected")
                    return
                }
                a2dp = proxy as BluetoothA2dp
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    Log.w(TAG, "missing bluetooth permission")
                    currentCallback(null)
                    return
                }
                val cd = a2dp!!.connectedDevices
                val device = if (cd.size <= 1) cd.firstOrNull() else try {
                    BluetoothA2dp::class.java.getMethod("getActiveDevice")
                        .invoke(a2dp) as BluetoothDevice?
                } catch (t: Throwable) {
                    val cause = (t as? java.lang.reflect.InvocationTargetException)?.targetException ?: t
                    if (cause is SecurityException) {
                        Log.d(TAG, "getActiveDevice not permitted by system: ${cause.message}")
                    } else {
                        Log.w(TAG, "getActiveDevice failed: ${cause.message}")
                    }
                    currentCallback(null)
                    return
                }
                if (device == null) return
                @SuppressLint("NewApi")
                val codec = try {
                    BluetoothA2dp::class.java.getMethod(
                        "getCodecStatus",
                        BluetoothDevice::class.java
                    )
                        .invoke(a2dp, device) as BluetoothCodecStatus?
                } catch (t: Throwable) {
                    val cause = (t as? java.lang.reflect.InvocationTargetException)?.targetException ?: t
                    if (cause is SecurityException) {
                        Log.d(
                            TAG,
                            "getCodecStatus not permitted by system (requires CDM association or privileged permission): ${cause.message}"
                        )
                    } else if (cause is NoSuchMethodException) {
                        Log.d(TAG, "getCodecStatus method not found on this device")
                    } else {
                        Log.w(TAG, "getCodecStatus failed: ${cause.message}")
                    }
                    null
                }?.codecConfig
                currentCallback(fromCodecConfig(codec))
            }

            override fun onServiceDisconnected(profile: Int) {
                when (profile) {
                    BluetoothProfile.A2DP -> a2dp = null
                    22 -> leAudio = null
                    else -> Log.e(TAG, "wrong profile $profile disconnected")
                }
            }
        }
    }
}

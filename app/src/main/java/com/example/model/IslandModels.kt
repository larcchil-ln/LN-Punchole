package com.example.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import android.graphics.drawable.Drawable

/**
 * Tiga ukuran tampilan LN Island.
 */
enum class IslandSizeMode {
    IDLE,      // Diam: lingkaran hitam membungkus kamera saja
    COMPACT,   // Ringkas: pil menutupi jam sepenuhnya + jam sistem + indikator ringkas
    EXPANDED,  // Penuh: kartu di bawah status bar
}

data class IslandAction(
    val id: String,
    val label: String,
    val actionIntent: PendingIntent? = null,
    val remoteInputs: List<RemoteInput> = emptyList(),
    val isDestructive: Boolean = false,
) {
    val supportsInlineReply: Boolean get() = remoteInputs.isNotEmpty()
}

/**
 * Representasi sealed class untuk setiap jenis konten di LN Island.
 */
sealed class IslandItem {
    abstract val id: String
    abstract val packageName: String
    abstract val priority: Int
    abstract val timestampMs: Long
    open val contentIntent: PendingIntent? = null

    data class NotificationItem(
        override val id: String,
        override val packageName: String,
        val appName: String,
        val title: String,
        val text: String,
        val appIcon: Bitmap? = null,
        val senderAvatar: Bitmap? = null,
        val dominantColorArgb: Long? = null,
        val actions: List<IslandAction> = emptyList(),
        val isFromSystemListener: Boolean = true,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val priority: Int = 80,
    ) : IslandItem()

    data class CallItem(
        override val id: String,
        override val packageName: String,
        val callerName: String,
        val statusText: String,
        val appIcon: Bitmap? = null,
        val dominantColorArgb: Long? = null,
        val actions: List<IslandAction> = emptyList(),
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val priority: Int = 100,
    ) : IslandItem()

    data class MediaItem(
        override val id: String,
        override val packageName: String,
        val title: String,
        val artist: String,
        val albumArt: Bitmap? = null,
        val dominantColorArgb: Long? = null,
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val priority: Int = 40,
    ) : IslandItem()

    data class BatteryItem(
        override val id: String = "system_battery",
        override val packageName: String = "android",
        val level: Int,
        val isCharging: Boolean,
        val isLowWarning: Boolean,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val priority: Int = if (isLowWarning) 85 else 75,
    ) : IslandItem()

    data class TorchItem(
        override val id: String = "system_torch",
        override val packageName: String = "android",
        val isOn: Boolean,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val priority: Int = 55,
    ) : IslandItem()

    data class TimerItem(
        override val id: String,
        override val packageName: String,
        val label: String,
        val endTimeElapsedMs: Long,
        val initialDurationMs: Long = 180_000L,
        val isRunning: Boolean,
        val actions: List<IslandAction> = emptyList(),
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val priority: Int = 65,
    ) : IslandItem()
}

data class OverlayState(
    val activeItem: IslandItem? = null,
    val queue: List<IslandItem.NotificationItem> = emptyList(),
    val queueIndex: Int = 0,
    val sizeMode: IslandSizeMode = IslandSizeMode.IDLE,
    val isReplyInputFocused: Boolean = false,
    val isReplyModeOpen: Boolean = false,
    val isFullscreenOrLandscape: Boolean = false,
    val isServiceConnected: Boolean = false,
    val isScreenOn: Boolean = true,
    val audioBeatLevel: Float = 0f,
    val isUsingRealAudio: Boolean = false,
    val liquidDropNonce: Long = 0L,
    val effectBurstUntilElapsedMs: Long = 0L,
    val hapticNonce: Long = 0L,
    val lastHapticPattern: com.example.data.HapticPattern = com.example.data.HapticPattern.SHORT,
    val mediaChangePopupNonce: Long = 0L,
    val batteryLevel: Int = -1,
    val isCharging: Boolean = false,
    val batteryPopupNonce: Long = 0L,
    val activeMedia: IslandItem.MediaItem? = null,
)

data class PermissionStatus(
    val accessibilityEnabled: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val recordAudioGranted: Boolean = false,
)

data class AppInfoEntry(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
)

package com.example.service

import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.LnIslandApp
import com.example.data.IslandActionBridge
import com.example.model.IslandAction
import com.example.model.IslandItem

/**
 * NotificationListenerService lokal yang meneruskan:
 * - notifikasi masuk (ikon, pengirim, isi, tombol aksi & balas langsung)
 * - telepon masuk (pendamping layar telepon bawaan)
 * - timer dari notifikasi aplikasi jam
 * - sesi media aktif melalui MediaSessionManager
 */
class IslandNotificationListenerService : NotificationListenerService() {

    private val app: LnIslandApp get() = application as LnIslandApp
    private var mediaMonitor: MediaMonitor? = null

    private val actionBridge = object : IslandActionBridge {
        override fun onOpenApp(item: IslandItem) {
            val pi = item.contentIntent
            if (pi != null) {
                try {
                    pi.send()
                    return
                } catch (_: Throwable) {
                }
            }
            if (item.packageName.isNotBlank() && item.packageName != "android") {
                try {
                    val launch = packageManager.getLaunchIntentForPackage(item.packageName)
                    launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (launch != null) startActivity(launch)
                } catch (_: Throwable) {
                }
            }
        }

        override fun onTriggerAction(item: IslandItem, action: IslandAction) {
            try {
                action.actionIntent?.send()
            } catch (_: Throwable) {
            }
        }

        override fun onSendInlineReply(
            item: IslandItem,
            action: IslandAction,
            replyText: String,
        ): Boolean {
            val pi = action.actionIntent ?: return false
            val inputs = action.remoteInputs.toTypedArray()
            if (inputs.isEmpty() || replyText.isBlank()) return false
            return try {
                val intent = Intent()
                val bundle = Bundle()
                for (ri in inputs) {
                    bundle.putCharSequence(ri.resultKey, replyText)
                }
                RemoteInput.addResultsToIntent(inputs, intent, bundle)
                pi.send(this@IslandNotificationListenerService, 0, intent)
                true
            } catch (_: Throwable) {
                false
            }
        }

        override fun onDismissSystemNotification(notificationKey: String) {
            try {
                cancelNotification(notificationKey)
            } catch (_: Throwable) {
            }
        }

        override fun onMediaPlayPause() {
            mediaMonitor?.togglePlayPause()
        }

        override fun onMediaNext() {
            mediaMonitor?.skipNext()
        }

        override fun onMediaPrevious() {
            mediaMonitor?.skipPrevious()
        }

        override fun onMediaSeekTo(positionMs: Long) {
            mediaMonitor?.seekTo(positionMs)
        }

        override fun onToggleTorchOff() {
            // Di-handle oleh AccessibilityService jika aktif
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        app.eventBus.setNotificationListenerConnected(true)
        app.eventBus.actionBridge = actionBridge
        val component = ComponentName(this, IslandNotificationListenerService::class.java)
        mediaMonitor = MediaMonitor(this, component, app.eventBus).also { it.start() }

        // Periksa notifikasi telepon / timer aktif saat baru terhubung
        try {
            activeNotifications?.forEach { sbn ->
                if (isCallNotification(sbn.notification) || isTimerNotification(sbn)) {
                    handleNotificationPosted(sbn)
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        mediaMonitor?.stop()
        mediaMonitor = null
        app.eventBus.setNotificationListenerConnected(false)
    }

    override fun onDestroy() {
        mediaMonitor?.stop()
        mediaMonitor = null
        app.eventBus.setNotificationListenerConnected(false)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        handleNotificationPosted(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val key = sbn.key
        app.eventBus.removeNotification(key)
        if (isCallNotification(sbn.notification)) {
            app.eventBus.updateIncomingCall(null)
        }
        if (isTimerNotification(sbn)) {
            app.eventBus.updateTimer(null)
        }
    }

    private fun handleNotificationPosted(sbn: StatusBarNotification) {
        // Abaikan notifikasi diri sendiri agar tidak loop (kecuali channel uji dari tombol demo)
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return
        // Abaikan ringkasan grup agar tidak duplikat
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: Bundle.EMPTY

        // 1. Telepon masuk (pendamping layar telepon bawaan)
        if (isCallNotification(notification)) {
            val caller = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                ?.takeIf { it.isNotBlank() } ?: "Panggilan Masuk"
            val sub = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?.takeIf { it.isNotBlank() } ?: "Telepon berdering..."
            val callActions = extractActions(notification)
            val icon = loadAppIcon(sbn.packageName)
            val dominant = ColorExtractor.extractVibrantArgb(icon)
            app.eventBus.updateIncomingCall(
                IslandItem.CallItem(
                    id = sbn.key,
                    packageName = sbn.packageName,
                    callerName = caller,
                    statusText = sub,
                    appIcon = icon,
                    dominantColorArgb = dominant,
                    actions = callActions,
                    contentIntent = notification.contentIntent,
                )
            )
            return
        }

        // 2. Timer dari notifikasi aplikasi Jam
        if (isTimerNotification(sbn)) {
            val label = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                ?.takeIf { it.isNotBlank() } ?: "Timer"
            val whenMs = notification.`when`
            val nowWall = System.currentTimeMillis()
            val remainingMs = (whenMs - nowWall).coerceAtLeast(0L)
            val endElapsed = SystemClock.elapsedRealtime() + remainingMs
            val isCountdown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
            if (isCountdown || remainingMs > 0L) {
                app.eventBus.updateTimer(
                    IslandItem.TimerItem(
                        id = sbn.key,
                        packageName = sbn.packageName,
                        label = label,
                        endTimeElapsedMs = endElapsed,
                        initialDurationMs = remainingMs.coerceAtLeast(1_000L),
                        isRunning = true,
                        actions = extractActions(notification),
                        contentIntent = notification.contentIntent,
                    )
                )
                return
            }
        }

        // Abaikan notifikasi media bawaan karena ditangani MediaSessionManager
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            mediaMonitor?.refresh()
            return
        }

        // Abaikan notifikasi ongoing/foreground layanan diam-diam
        val isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        if (isOngoing && notification.actions.isNullOrEmpty()) return

        val appName = loadAppName(sbn.packageName)
        val extractedMessage = extractChatMessage(notification, extras)
        val title = extractedMessage?.senderName
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: appName
        val text = extractedMessage?.text
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            ?: ""

        if (title.isBlank() && text.isBlank()) return

        val actions = extractActions(notification)
        val icon = loadAppIcon(sbn.packageName)
        val senderAvatar = extractedMessage?.avatar ?: loadLargeIconAvatar(notification)
        val dominant = ColorExtractor.extractVibrantArgb(icon)

        app.eventBus.postNotification(
            IslandItem.NotificationItem(
                id = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title,
                text = text,
                appIcon = icon,
                senderAvatar = senderAvatar,
                dominantColorArgb = dominant,
                actions = actions,
                isFromSystemListener = true,
                contentIntent = notification.contentIntent,
            )
        )
    }

    private data class ChatMessageExtract(
        val senderName: String?,
        val text: String?,
        val avatar: android.graphics.Bitmap?,
    )

    private fun extractChatMessage(notification: Notification, extras: Bundle): ChatMessageExtract? {
        return try {
            val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES, android.os.Parcelable::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            }
            val lastBundle = rawMessages?.lastOrNull() as? Bundle ?: return null
            val msgText = lastBundle.getCharSequence("text")?.toString()?.takeIf { it.isNotBlank() }
            val senderPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lastBundle.getParcelable("sender_person", android.app.Person::class.java)
            } else {
                @Suppress("DEPRECATION")
                lastBundle.getParcelable("sender_person")
            }
            val senderName = senderPerson?.name?.toString()?.takeIf { it.isNotBlank() }
                ?: lastBundle.getCharSequence("sender")?.toString()?.takeIf { it.isNotBlank() }
            val avatar = senderPerson?.icon?.let { icon ->
                BitmapUtils.drawableToSmallBitmap(icon.loadDrawable(this), maxSizePx = 96)
            }
            if (senderName == null && msgText == null && avatar == null) null
            else ChatMessageExtract(senderName, msgText, avatar)
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadLargeIconAvatar(notification: Notification) = try {
        val largeIcon = notification.getLargeIcon()
        largeIcon?.let { BitmapUtils.drawableToSmallBitmap(it.loadDrawable(this), maxSizePx = 96) }
    } catch (_: Throwable) {
        null
    }

    private fun isCallNotification(notification: Notification?): Boolean {
        notification ?: return false
        if (notification.category == Notification.CATEGORY_CALL) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val template = notification.extras?.getString(Notification.EXTRA_TEMPLATE)
            if (template == Notification.CallStyle::class.java.name) return true
        }
        return false
    }

    private fun isTimerNotification(sbn: StatusBarNotification): Boolean {
        val pkg = sbn.packageName.lowercase()
        val isClockPkg = pkg.contains("clock") || pkg.contains("deskclock") || pkg.contains("timer")
        val notif = sbn.notification ?: return false
        val extras = notif.extras ?: return false
        val usesChrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val isCountDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        val text = (extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "").lowercase()
        return (isClockPkg && (usesChrono || isCountDown || text.contains("timer") || text.contains("pewaktu"))) ||
            (isCountDown && usesChrono)
    }

    private fun extractActions(notification: Notification): List<IslandAction> {
        val raw = notification.actions ?: return emptyList()
        return raw.take(3).mapIndexed { index, action ->
            val label = action.title?.toString()?.takeIf { it.isNotBlank() } ?: "Aksi"
            val remoteInputs = action.remoteInputs?.toList().orEmpty()
            val lower = label.lowercase()
            val destructive = lower.contains("tolak") || lower.contains("decline") ||
                lower.contains("tutup") || lower.contains("end") || lower.contains("hang")
            IslandAction(
                id = "act_$index",
                label = label,
                actionIntent = action.actionIntent,
                remoteInputs = remoteInputs,
                isDestructive = destructive,
            )
        }
    }

    private fun loadAppName(pkg: String): String {
        return try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg.substringAfterLast('.')
        } catch (_: Throwable) {
            "Aplikasi"
        }
    }

    private fun loadAppIcon(pkg: String) = try {
        val drawable = packageManager.getApplicationIcon(pkg)
        BitmapUtils.drawableToSmallBitmap(drawable, maxSizePx = 72)
    } catch (_: Throwable) {
        null
    }
}

package com.example.data

import com.example.model.IslandAction
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.model.OverlayState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Callback jembatan agar UI overlay dapat mengeksekusi aksi sistem (balas pesan, kontrol media, buka app).
 */
interface IslandActionBridge {
    fun onOpenApp(item: IslandItem)
    fun onTriggerAction(item: IslandItem, action: IslandAction)
    fun onSendInlineReply(item: IslandItem, action: IslandAction, replyText: String): Boolean
    fun onDismissSystemNotification(notificationKey: String)
    fun onMediaPlayPause()
    fun onMediaNext()
    fun onMediaPrevious()
    fun onMediaSeekTo(positionMs: Long)
    fun onToggleTorchOff()
}

/**
 * Sumber kebenaran tunggal (in-memory, 100% lokal) untuk state LN Island.
 */
class IslandEventBus(private val settingsRepo: SettingsRepository) {

    private val _state = MutableStateFlow(OverlayState())
    val state: StateFlow<OverlayState> = _state.asStateFlow()

    private val _notificationListenerConnected = MutableStateFlow(false)
    val notificationListenerConnected: StateFlow<Boolean> = _notificationListenerConnected.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    // Penyimpanan state latar belakang untuk sumber persisten
    private var currentCall: IslandItem.CallItem? = null
    private var notificationQueue: MutableList<IslandItem.NotificationItem> = mutableListOf()
    private var currentQueueIndex: Int = 0
    private var currentMedia: IslandItem.MediaItem? = null
    private var currentTimer: IslandItem.TimerItem? = null
    private var transientBattery: IslandItem.BatteryItem? = null
    private var currentTorchOn: Boolean = false
    private var lastLowBatteryWarnedLevel: Int = -1
    private var dismissedBatteryDuringCharge: Boolean = false
    private var lastMediaTrackKey: String? = null

    @Volatile
    var actionBridge: IslandActionBridge? = null

    @Volatile
    var onFocusRequestChanged: ((Boolean) -> Unit)? = null

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
        _state.update { it.copy(isServiceConnected = connected) }
    }

    fun setNotificationListenerConnected(connected: Boolean) {
        _notificationListenerConnected.value = connected
        if (!connected) {
            currentCall = null
            currentMedia = null
            currentTimer = null
            lastMediaTrackKey = null
            recomputeActive(autoExpandToCompact = false)
        }
    }

    fun setScreenOn(screenOn: Boolean) {
        _state.update {
            it.copy(
                isScreenOn = screenOn,
                audioBeatLevel = if (!screenOn) 0f else it.audioBeatLevel,
            )
        }
    }

    fun updateAudioBeat(level: Float, isRealAudio: Boolean) {
        _state.update {
            it.copy(
                audioBeatLevel = level.coerceIn(0f, 1f),
                isUsingRealAudio = isRealAudio,
            )
        }
    }

    fun setFullscreenOrLandscape(hidden: Boolean) {
        _state.update {
            it.copy(
                isFullscreenOrLandscape = hidden,
                sizeMode = if (hidden) IslandSizeMode.IDLE else it.sizeMode,
                isReplyInputFocused = if (hidden) false else it.isReplyInputFocused,
            )
        }
        if (hidden) onFocusRequestChanged?.invoke(false)
    }

    fun setSizeMode(mode: IslandSizeMode) {
        if (mode != IslandSizeMode.EXPANDED) {
            onFocusRequestChanged?.invoke(false)
        }
        _state.update {
            it.copy(
                sizeMode = if (it.activeItem == null) IslandSizeMode.IDLE else mode,
                isReplyInputFocused = if (mode != IslandSizeMode.EXPANDED) false else it.isReplyInputFocused,
            )
        }
    }

    fun setReplyInputFocused(focused: Boolean) {
        _state.update { it.copy(isReplyInputFocused = focused) }
        onFocusRequestChanged?.invoke(focused)
    }

    fun postNotification(item: IslandItem.NotificationItem, forceShow: Boolean = false) {
        val settings = settingsRepo.settings.value
        if (!forceShow) {
            if (!settings.featureNotifications) return
            if (!settings.isPackageAllowed(item.packageName)) return
        }
        val existingIdx = notificationQueue.indexOfFirst { it.id == item.id }
        if (existingIdx >= 0) {
            notificationQueue[existingIdx] = item
            currentQueueIndex = existingIdx
        } else {
            notificationQueue.add(0, item)
            if (notificationQueue.size > MAX_QUEUE_SIZE) {
                notificationQueue.removeAt(notificationQueue.lastIndex)
            }
            currentQueueIndex = 0
        }
        val burstMs = (settings.effectDurationSec * 1000f).toLong().coerceIn(2000L, 15000L)
        val appHaptic = settings.getAppOverride(item.packageName)?.hapticPattern ?: HapticPattern.SHORT
        _state.update {
            it.copy(
                liquidDropNonce = it.liquidDropNonce + 1L,
                effectBurstUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + burstMs,
                hapticNonce = it.hapticNonce + 1L,
                lastHapticPattern = appHaptic,
            )
        }
        // Morphing kartu keluar otomatis dari bentuk aktif (Bulatan atau Pil)
        recomputeActive(autoExpandToCompact = true)
    }

    fun removeNotification(id: String) {
        val removed = notificationQueue.removeAll { it.id == id }
        if (removed) {
            if (currentQueueIndex >= notificationQueue.size) {
                currentQueueIndex = (notificationQueue.size - 1).coerceAtLeast(0)
            }
            recomputeActive(autoExpandToCompact = false)
        }
    }

    fun nextNotificationInQueue() {
        if (notificationQueue.isEmpty()) return
        currentQueueIndex = (currentQueueIndex + 1) % notificationQueue.size
        recomputeActive(autoExpandToCompact = false)
    }

    fun prevNotificationInQueue() {
        if (notificationQueue.isEmpty()) return
        currentQueueIndex = if (currentQueueIndex <= 0) notificationQueue.lastIndex else currentQueueIndex - 1
        recomputeActive(autoExpandToCompact = false)
    }

    fun updateIncomingCall(call: IslandItem.CallItem?, forceShow: Boolean = false) {
        if (!forceShow && call != null && !settingsRepo.settings.value.featureCalls) return
        currentCall = call
        if (call != null) {
            val appHaptic = settingsRepo.settings.value.getAppOverride(call.packageName)?.hapticPattern
                ?: HapticPattern.PULSE
            _state.update {
                it.copy(
                    hapticNonce = it.hapticNonce + 1L,
                    lastHapticPattern = appHaptic,
                )
            }
        }
        recomputeActive(autoExpandToCompact = call != null)
    }

    fun updateMedia(media: IslandItem.MediaItem?, forceShow: Boolean = false) {
        val settings = settingsRepo.settings.value
        if (!forceShow && !settings.featureMedia) {
            currentMedia = null
            lastMediaTrackKey = null
            recomputeActive(autoExpandToCompact = false)
            return
        }
        val newTrackKey = media?.let { "${it.packageName}|${it.title}|${it.artist}" }
        val trackChanged = newTrackKey != null && newTrackKey != lastMediaTrackKey
        lastMediaTrackKey = newTrackKey
        val wasPlaying = currentMedia?.isPlaying == true
        currentMedia = media
        val shouldBump = media != null && ((media.isPlaying && !wasPlaying) || trackChanged)
        if (trackChanged && media?.isPlaying == true) {
            val burstMs = (settings.effectDurationSec * 1000f).toLong().coerceIn(2000L, 12000L)
            _state.update {
                it.copy(
                    mediaChangePopupNonce = it.mediaChangePopupNonce + 1L,
                    effectBurstUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + burstMs,
                )
            }
        }
        recomputeActive(autoExpandToCompact = shouldBump)
    }

    fun updateTimer(timer: IslandItem.TimerItem?, forceShow: Boolean = false) {
        if (!forceShow && timer != null && !settingsRepo.settings.value.featureTimer) return
        val existing = currentTimer
        val finalTimer = if (timer != null && existing?.id == timer.id) {
            timer.copy(initialDurationMs = maxOf(existing.initialDurationMs, timer.initialDurationMs))
        } else {
            timer
        }
        val isNew = existing?.id != finalTimer?.id && finalTimer != null
        currentTimer = finalTimer
        recomputeActive(autoExpandToCompact = isNew)
    }

    fun updateBattery(level: Int, isCharging: Boolean, forceTransient: Boolean = false) {
        val settings = settingsRepo.settings.value
        if (!settings.featureBattery && !forceTransient) return

        val threshold = settings.lowBatteryThreshold
        val isLow = !isCharging && level <= threshold && settings.featureLowBatteryWarning

        if (!isCharging) {
            dismissedBatteryDuringCharge = false
        }
        if (level > threshold + 2) {
            lastLowBatteryWarnedLevel = -1
        }

        val shouldNotifyLow = isLow && (lastLowBatteryWarnedLevel == -1 || level < lastLowBatteryWarnedLevel - 4)
        val shouldShow = forceTransient || (isCharging && !dismissedBatteryDuringCharge) || shouldNotifyLow

        if (shouldNotifyLow) lastLowBatteryWarnedLevel = level

        if (shouldShow) {
            transientBattery = IslandItem.BatteryItem(
                level = level,
                isCharging = isCharging,
                isLowWarning = isLow,
            )
            recomputeActive(autoExpandToCompact = true)
        } else if (!isCharging && transientBattery?.isCharging == true) {
            transientBattery = null
            recomputeActive(autoExpandToCompact = false)
        }
    }

    fun clearTransientBattery() {
        if (transientBattery?.isCharging == true) {
            dismissedBatteryDuringCharge = true
        }
        transientBattery = null
        recomputeActive(autoExpandToCompact = false)
    }

    fun updateTorch(isOn: Boolean, forceShow: Boolean = false) {
        if (!forceShow && !settingsRepo.settings.value.featureTorch) {
            currentTorchOn = false
            recomputeActive(autoExpandToCompact = false)
            return
        }
        val changed = currentTorchOn != isOn
        currentTorchOn = isOn
        recomputeActive(autoExpandToCompact = changed && isOn)
    }

    /**
     * Dipanggil saat user menggeser ke atas (tutup) atau saat durasi tampil habis.
     */
    fun dismissCurrent(fromTimeout: Boolean = false) {
        val active = _state.value.activeItem ?: return
        val settings = settingsRepo.settings.value

        when (active) {
            is IslandItem.NotificationItem -> {
                if (fromTimeout && active.actions.isNotEmpty() && _state.value.sizeMode == IslandSizeMode.EXPANDED) {
                    setSizeMode(IslandSizeMode.COMPACT)
                    return
                }
                notificationQueue.removeAll { it.id == active.id }
                if (currentQueueIndex >= notificationQueue.size) {
                    currentQueueIndex = (notificationQueue.size - 1).coerceAtLeast(0)
                }
                if (settings.dismissAfterShown && active.isFromSystemListener) {
                    actionBridge?.onDismissSystemNotification(active.id)
                }
            }
            is IslandItem.BatteryItem -> {
                if (!fromTimeout && active.isCharging) {
                    dismissedBatteryDuringCharge = true
                }
                transientBattery = null
            }
            is IslandItem.TorchItem -> {
                if (fromTimeout) {
                    setSizeMode(IslandSizeMode.COMPACT)
                    return
                }
                currentTorchOn = false
            }
            is IslandItem.CallItem -> {
                if (fromTimeout) return
                currentCall = null
            }
            is IslandItem.TimerItem -> {
                if (fromTimeout) {
                    setSizeMode(IslandSizeMode.COMPACT)
                    return
                }
                currentTimer = null
            }
            is IslandItem.MediaItem -> {
                if (fromTimeout) {
                    setSizeMode(IslandSizeMode.COMPACT)
                    return
                }
                currentMedia = null
            }
        }

        onFocusRequestChanged?.invoke(false)
        recomputeActive(autoExpandToCompact = false)
    }

    fun triggerTestItem(item: IslandItem) {
        when (item) {
            is IslandItem.NotificationItem -> postNotification(item, forceShow = true)
            is IslandItem.CallItem -> updateIncomingCall(item, forceShow = true)
            is IslandItem.MediaItem -> updateMedia(item, forceShow = true)
            is IslandItem.BatteryItem -> {
                transientBattery = item
                recomputeActive(autoExpandToCompact = true)
            }
            is IslandItem.TorchItem -> {
                currentTorchOn = item.isOn
                recomputeActive(autoExpandToCompact = true)
            }
            is IslandItem.TimerItem -> updateTimer(item, forceShow = true)
        }
    }

    private fun recomputeActive(autoExpandToCompact: Boolean) {
        val nextNotif = notificationQueue.getOrNull(currentQueueIndex)
        val candidates = listOfNotNull(
            currentCall,
            nextNotif,
            transientBattery,
            currentTimer,
            if (currentTorchOn) IslandItem.TorchItem(isOn = true) else null,
            currentMedia,
        )
        val best = candidates.maxByOrNull { it.priority }

        _state.update { prev ->
            val targetMode = when {
                best == null -> IslandSizeMode.IDLE
                prev.isFullscreenOrLandscape -> IslandSizeMode.IDLE
                autoExpandToCompact && prev.sizeMode == IslandSizeMode.IDLE -> IslandSizeMode.COMPACT
                prev.sizeMode == IslandSizeMode.IDLE -> IslandSizeMode.COMPACT
                else -> prev.sizeMode
            }
            prev.copy(
                activeItem = best,
                queue = notificationQueue.toList(),
                queueIndex = currentQueueIndex,
                sizeMode = targetMode,
                isReplyInputFocused = if (targetMode != IslandSizeMode.EXPANDED) false else prev.isReplyInputFocused,
            )
        }
    }

    companion object {
        private const val MAX_QUEUE_SIZE = 10
    }
}

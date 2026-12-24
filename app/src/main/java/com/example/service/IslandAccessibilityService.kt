package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.LnIslandApp
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.ui.overlay.DynamicIslandOverlay
import com.example.ui.overlay.ISLAND_GLOW_PAD_DP
import com.example.ui.theme.LnIslandTheme
import kotlinx.coroutines.delay

/**
 * AccessibilityService yang merender LN Island melalui TYPE_ACCESSIBILITY_OVERLAY.
 *
 * Keamanan & efisiensi:
 * - Pasang LifecycleOwner, SavedStateRegistryOwner, dan ViewModelStoreOwner ke root ComposeView.
 * - Offset jendela sebesar -ISLAND_GLOW_PAD_DP agar glow/orbit/liquid drop tidak terpotong.
 * - Seluruh animasi & Visualizer API berhenti otomatis saat layar mati (ACTION_SCREEN_OFF).
 * - Area di luar kapsul tetap bisa disentuh.
 */
class IslandAccessibilityService : AccessibilityService() {

    private val app: LnIslandApp get() = application as LnIslandApp
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var batteryMonitor: BatteryMonitor? = null
    private var torchMonitor: TorchMonitor? = null
    private var audioReactiveMonitor: AudioReactiveMonitor? = null
    private var isWindowAttached = false
    private var screenReceiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    app.eventBus.setScreenOn(false)
                    audioReactiveMonitor?.stop()
                }
                Intent.ACTION_SCREEN_ON -> {
                    app.eventBus.setScreenOn(true)
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        app.eventBus.setAccessibilityConnected(true)

        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        app.eventBus.setScreenOn(pm?.isInteractive != false)

        app.eventBus.onFocusRequestChanged = { wantsFocus ->
            updateWindowFocusable(wantsFocus)
        }

        batteryMonitor = BatteryMonitor(this, app.eventBus).also { it.start() }
        torchMonitor = TorchMonitor(this, app.eventBus).also { it.start() }
        audioReactiveMonitor = AudioReactiveMonitor(this, app.eventBus)

        registerScreenReceiver()
        updateOrientationHidden(resources.configuration)
        attachOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (!app.settingsRepository.settings.value.autoHideFullscreen) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            checkFullscreenWindow()
        }
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateOrientationHidden(newConfig)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            registerReceiver(screenReceiver, filter)
            screenReceiverRegistered = true
        } catch (_: Throwable) {
            screenReceiverRegistered = false
        }
    }

    private fun unregisterScreenReceiver() {
        if (!screenReceiverRegistered) return
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Throwable) {
        } finally {
            screenReceiverRegistered = false
        }
    }

    private fun updateOrientationHidden(config: Configuration) {
        val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
        app.eventBus.setFullscreenOrLandscape(isLandscape)
    }

    private fun checkFullscreenWindow() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (isLandscape) {
            app.eventBus.setFullscreenOrLandscape(true)
            return
        }
        try {
            val activeRoot = windows
            val hasStatusBar = activeRoot.any { win ->
                val title = win.title?.toString()?.lowercase() ?: ""
                win.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM &&
                    (title.contains("status") || title.contains("bar"))
            }
            val topSystemBar = activeRoot.any { win ->
                win.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM && run {
                    val rect = android.graphics.Rect()
                    win.getBoundsInScreen(rect)
                    rect.top == 0 && rect.height() in 24..140
                }
            }
            val visible = hasStatusBar || topSystemBar
            if (activeRoot.isNotEmpty()) {
                app.eventBus.setFullscreenOrLandscape(!visible)
            }
        } catch (_: Throwable) {
        }
    }

    private fun attachOverlay() {
        if (isWindowAttached || windowManager == null) return

        val owner = OverlayLifecycleOwner()
        owner.onCreate()
        lifecycleOwner = owner

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            BASE_WINDOW_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            owner.attachToView(this)
            setContent {
                val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
                val overlayState by app.eventBus.state.collectAsStateWithLifecycle()

                // Kelola Visualizer API: jalan saat musik play (baik fokus utama maupun bersamaan dengan cas), layar hidup, non-hemat
                LaunchedEffect(
                    overlayState.isScreenOn,
                    overlayState.activeMedia,
                    overlayState.activeItem,
                    settings.audioReactiveEnabled,
                    settings.powerSaverMode,
                ) {
                    val mediaPlaying = overlayState.activeMedia?.isPlaying == true ||
                        (overlayState.activeItem as? IslandItem.MediaItem)?.isPlaying == true
                    val shouldRunAudio = overlayState.isScreenOn &&
                        mediaPlaying &&
                        settings.audioReactiveEnabled &&
                        !settings.powerSaverMode
                    if (shouldRunAudio) {
                        audioReactiveMonitor?.start()
                    } else {
                        audioReactiveMonitor?.stop()
                    }
                }

                // Jalankan pola getar per aplikasi ketika notifikasi / panggilan masuk
                LaunchedEffect(overlayState.hapticNonce) {
                    if (overlayState.hapticNonce > 0L) {
                        performHapticPattern(overlayState.lastHapticPattern)
                    }
                }

                // Kartu kecil persen baterai muncul beberapa detik saat charger dicolok atau bulatan di-tap
                LaunchedEffect(overlayState.batteryPopupNonce, overlayState.isScreenOn) {
                    if (overlayState.batteryPopupNonce > 0L && overlayState.isScreenOn) {
                        delay(3200L)
                        val cur = app.eventBus.state.value
                        if (cur.activeItem is IslandItem.BatteryItem && !cur.isReplyModeOpen) {
                            app.eventBus.clearTransientBattery()
                        }
                    }
                }

                // Musik: kartu muncul sebentar saat lagu berganti, lalu kembali ke bentuk diam/ringkas
                LaunchedEffect(overlayState.mediaChangePopupNonce, overlayState.isScreenOn) {
                    if (overlayState.mediaChangePopupNonce > 0L && overlayState.isScreenOn) {
                        if (overlayState.activeItem is IslandItem.MediaItem) {
                            app.eventBus.setSizeMode(IslandSizeMode.EXPANDED)
                            val ms = (settings.effectDurationSec * 1000f).toLong().coerceIn(2200L, 6000L)
                            delay(ms)
                            if (app.eventBus.state.value.activeItem is IslandItem.MediaItem &&
                                app.eventBus.state.value.sizeMode == IslandSizeMode.EXPANDED
                            ) {
                                app.eventBus.setSizeMode(IslandSizeMode.COMPACT)
                            }
                        }
                    }
                }

                // Auto-dismiss / ciutkan setelah durasi tampil habis (TIDAK menutup saat mengetik balasan)
                LaunchedEffect(
                    overlayState.activeItem?.id,
                    overlayState.sizeMode,
                    overlayState.isReplyInputFocused,
                    overlayState.isReplyModeOpen,
                    settings.displayDurationSec,
                    overlayState.isScreenOn,
                ) {
                    if (!overlayState.isScreenOn) return@LaunchedEffect
                    val item = overlayState.activeItem ?: return@LaunchedEffect
                    if (overlayState.isReplyInputFocused || overlayState.isReplyModeOpen) return@LaunchedEffect
                    if (item is IslandItem.BatteryItem && item.isCharging) return@LaunchedEffect // dikelola batteryPopupNonce
                    if (overlayState.sizeMode == IslandSizeMode.COMPACT ||
                        overlayState.sizeMode == IslandSizeMode.EXPANDED
                    ) {
                        val ms = (settings.displayDurationSec * 1000f).toLong().coerceIn(2000L, 15000L)
                        delay(ms)
                        app.eventBus.dismissCurrent(fromTimeout = true)
                    }
                }

                // Terapkan posisi & ukuran aktif secara langsung tanpa restart
                val activeX = settings.activePosXDp()
                val activeY = settings.activePosYDp()
                LaunchedEffect(activeX, activeY, settings.idleShapeMode, overlayState.sizeMode) {
                    updateOverlayPosition(activeX, activeY)
                }

                LnIslandTheme(accentColor = settings.accentColor) {
                    if (!overlayState.isFullscreenOrLandscape && overlayState.isScreenOn) {
                        DynamicIslandOverlay(
                            settings = settings,
                            state = overlayState,
                            isPreview = false,
                            onTap = {
                                performHapticIfEnabled()
                                if (overlayState.sizeMode == IslandSizeMode.IDLE && overlayState.isCharging) {
                                    app.eventBus.showBatteryPopupBriefly()
                                } else {
                                    val next = when (overlayState.sizeMode) {
                                        IslandSizeMode.IDLE -> {
                                            if (overlayState.activeItem != null) IslandSizeMode.EXPANDED
                                            else IslandSizeMode.IDLE
                                        }
                                        IslandSizeMode.COMPACT -> IslandSizeMode.EXPANDED
                                        IslandSizeMode.EXPANDED -> IslandSizeMode.COMPACT
                                    }
                                    app.eventBus.setSizeMode(next)
                                }
                            },
                            onLongPress = {
                                performHapticIfEnabled()
                                overlayState.activeItem?.let { item ->
                                    app.eventBus.actionBridge?.onOpenApp(item)
                                }
                            },
                            onSwipeUp = {
                                performHapticIfEnabled()
                                app.eventBus.dismissCurrent(fromTimeout = false)
                            },
                            onPrevQueue = { app.eventBus.prevNotificationInQueue() },
                            onNextQueue = { app.eventBus.nextNotificationInQueue() },
                            onTriggerAction = { item, action ->
                                performHapticIfEnabled()
                                app.eventBus.actionBridge?.onTriggerAction(item, action)
                            },
                            onSendReply = { item, action, text ->
                                val ok = app.eventBus.actionBridge?.onSendInlineReply(item, action, text) ?: false
                                if (ok) {
                                    performHapticIfEnabled()
                                }
                                ok
                            },
                            onReplyFocusChange = { focused ->
                                app.eventBus.setReplyInputFocused(focused)
                            },
                            onReplyModeChange = { open ->
                                app.eventBus.setReplyModeOpen(open)
                            },
                            onReplyComplete = {
                                app.eventBus.setReplyModeOpen(false)
                                app.eventBus.dismissCurrent(fromTimeout = false)
                            },
                            onMediaPlayPause = {
                                performHapticIfEnabled()
                                app.eventBus.actionBridge?.onMediaPlayPause()
                            },
                            onMediaNext = {
                                performHapticIfEnabled()
                                app.eventBus.actionBridge?.onMediaNext()
                            },
                            onMediaPrev = {
                                performHapticIfEnabled()
                                app.eventBus.actionBridge?.onMediaPrevious()
                            },
                            onTurnOffTorch = {
                                performHapticIfEnabled()
                                torchMonitor?.turnOff()
                            },
                        )
                    }
                }
            }
        }

        try {
            windowManager?.addView(composeView, params)
            overlayView = composeView
            owner.onStart()
            isWindowAttached = true
        } catch (_: Throwable) {
            owner.onDestroy()
            lifecycleOwner = null
            overlayView = null
            isWindowAttached = false
        }
    }

    private fun updateOverlayPosition(xDp: Float, yDp: Float) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        if (!isWindowAttached) return
        val density = resources.displayMetrics.density
        val pad = ISLAND_GLOW_PAD_DP.value
        // Geser jendela mundur sebesar halo padding agar posisi lubang kamera tetap presisi
        params.x = ((xDp - pad) * density).toInt()
        params.y = ((yDp - pad) * density).toInt()
        try {
            windowManager?.updateViewLayout(view, params)
        } catch (_: Throwable) {
        }
    }

    private fun updateWindowFocusable(focusable: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        if (!isWindowAttached) return
        params.flags = if (focusable) {
            BASE_WINDOW_FLAGS and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            BASE_WINDOW_FLAGS
        }
        params.softInputMode = if (focusable) {
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }
        try {
            windowManager?.updateViewLayout(view, params)
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            if (focusable) {
                view.requestFocus()
                view.postDelayed({
                    try {
                        imm?.showSoftInput(view.findFocus() ?: view, InputMethodManager.SHOW_IMPLICIT)
                    } catch (_: Throwable) {
                    }
                }, 120L)
            } else {
                imm?.hideSoftInputFromWindow(view.windowToken, 0)
            }
        } catch (_: Throwable) {
        }
    }

    private fun performHapticIfEnabled() {
        performHapticPattern(com.example.data.HapticPattern.SHORT)
    }

    private fun performHapticPattern(pattern: com.example.data.HapticPattern) {
        if (!app.settingsRepository.settings.value.hapticEnabled) return
        val effect = pattern.toVibrationEffect() ?: return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(effect)
        } catch (_: Throwable) {
        }
    }

    private fun teardown() {
        unregisterScreenReceiver()
        audioReactiveMonitor?.stop()
        audioReactiveMonitor = null
        batteryMonitor?.stop()
        batteryMonitor = null
        torchMonitor?.stop()
        torchMonitor = null
        app.eventBus.onFocusRequestChanged = null
        app.eventBus.setAccessibilityConnected(false)

        val view = overlayView
        if (view != null && isWindowAttached) {
            try {
                windowManager?.removeViewImmediate(view)
            } catch (_: Throwable) {
                try {
                    windowManager?.removeView(view)
                } catch (_: Throwable) {
                }
            }
        }
        overlayView = null
        isWindowAttached = false
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        layoutParams = null
    }

    companion object {
        private const val BASE_WINDOW_FLAGS =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
    }
}

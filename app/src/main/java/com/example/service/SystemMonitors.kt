package com.example.service

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.data.IslandEventBus
import com.example.model.IslandItem

/**
 * Helper hemat RAM untuk mengubah Drawable / Bitmap besar menjadi ukuran kecil.
 */
object BitmapUtils {
    fun drawableToSmallBitmap(drawable: Drawable?, maxSizePx: Int = 72): Bitmap? {
        if (drawable == null) return null
        return try {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                return scaleDown(drawable.bitmap, maxSizePx)
            }
            val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
            val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
            val scale = minOf(maxSizePx.toFloat() / w, maxSizePx.toFloat() / h, 1f)
            val tw = (w * scale).toInt().coerceAtLeast(1)
            val th = (h * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun scaleDown(source: Bitmap?, maxSizePx: Int = 144): Bitmap? {
        if (source == null || source.isRecycled) return null
        return try {
            val w = source.width
            val h = source.height
            if (w <= maxSizePx && h <= maxSizePx) return source
            val scale = minOf(maxSizePx.toFloat() / w, maxSizePx.toFloat() / h)
            val tw = (w * scale).toInt().coerceAtLeast(1)
            val th = (h * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, tw, th, true)
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Memantau pengisian daya & baterai lemah tanpa polling.
 */
class BatteryMonitor(
    private val context: Context,
    private val eventBus: IslandEventBus,
) {
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> readAndPush(intent, forceShow = true)
                Intent.ACTION_POWER_DISCONNECTED -> {
                    val lvl = readLevel(intent)
                    eventBus.updateBattery(level = lvl, isCharging = false, forceTransient = false)
                }
                Intent.ACTION_BATTERY_CHANGED -> readAndPush(intent, forceShow = false)
            }
        }
    }

    fun start() {
        if (registered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            context.registerReceiver(receiver, filter)
            registered = true
        } catch (_: Throwable) {
            registered = false
        }
    }

    fun stop() {
        if (!registered) return
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Throwable) {
        } finally {
            registered = false
        }
    }

    private fun readAndPush(intent: Intent?, forceShow: Boolean) {
        val batteryIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) intent
        else context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (batteryIntent == null) return

        val level = readLevel(batteryIntent)
        val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged > 0

        eventBus.updateBattery(level = level, isCharging = isCharging, forceTransient = forceShow)
    }

    private fun readLevel(intent: Intent?): Int {
        if (intent == null) return 0
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level >= 0 && scale > 0) (level * 100) / scale else 0
    }
}

/**
 * Memantau indikator senter melalui CameraManager.TorchCallback (tidak perlu izin CAMERA).
 */
class TorchMonitor(
    context: Context,
    private val eventBus: IslandEventBus,
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private var backCameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (backCameraId == null || cameraId == backCameraId) {
                eventBus.updateTorch(isOn = enabled)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (backCameraId == null || cameraId == backCameraId) {
                eventBus.updateTorch(isOn = false)
            }
        }
    }

    fun start() {
        if (registered || cameraManager == null) return
        try {
            backCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            }
            cameraManager.registerTorchCallback(torchCallback, handler)
            registered = true
        } catch (_: Throwable) {
            registered = false
        }
    }

    fun stop() {
        if (!registered || cameraManager == null) return
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (_: Throwable) {
        } finally {
            registered = false
        }
    }

    fun turnOff() {
        val id = backCameraId ?: return
        try {
            cameraManager?.setTorchMode(id, false)
        } catch (_: Throwable) {
        }
    }
}

/**
 * Memantau MediaSessionManager secara aman dan hemat baterai.
 * Progres hanya diperbarui saat pemutaran aktif.
 */
class MediaMonitor(
    private val context: Context,
    private val componentName: ComponentName,
    private val eventBus: IslandEventBus,
) {
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private var activeController: MediaController? = null

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachController(pickBestController(controllers.orEmpty()))
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentState()
        }

        override fun onSessionDestroyed() {
            attachController(null)
        }
    }

    private val progressTicker = object : Runnable {
        override fun run() {
            val ctrl = activeController ?: return
            val state = ctrl.playbackState
            if (state?.state == PlaybackState.STATE_PLAYING) {
                pushCurrentState()
                handler.postDelayed(this, 1000L)
            }
        }
    }

    fun start() {
        if (registered || mediaSessionManager == null) return
        try {
            mediaSessionManager.addOnActiveSessionsChangedListener(sessionsListener, componentName, handler)
            registered = true
            val initial = mediaSessionManager.getActiveSessions(componentName)
            attachController(pickBestController(initial))
        } catch (_: SecurityException) {
            registered = false
        } catch (_: Throwable) {
            registered = false
        }
    }

    fun stop() {
        handler.removeCallbacks(progressTicker)
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        if (registered && mediaSessionManager != null) {
            try {
                mediaSessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
            } catch (_: Throwable) {
            }
        }
        registered = false
    }

    fun refresh() {
        if (!registered || mediaSessionManager == null) return
        try {
            val list = mediaSessionManager.getActiveSessions(componentName)
            attachController(pickBestController(list))
        } catch (_: SecurityException) {
            stop()
        } catch (_: Throwable) {
        }
    }

    fun togglePlayPause() {
        val ctrl = activeController ?: return
        try {
            val isPlaying = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
            if (isPlaying) ctrl.transportControls.pause() else ctrl.transportControls.play()
        } catch (_: Throwable) {
        }
    }

    fun skipNext() {
        try {
            activeController?.transportControls?.skipToNext()
        } catch (_: Throwable) {
        }
    }

    fun skipPrevious() {
        try {
            activeController?.transportControls?.skipToPrevious()
        } catch (_: Throwable) {
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            activeController?.transportControls?.seekTo(positionMs)
        } catch (_: Throwable) {
        }
    }

    private fun pickBestController(controllers: List<MediaController>): MediaController? {
        if (controllers.isEmpty()) return null
        return controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.metadata != null }
            ?: controllers.firstOrNull()
    }

    private fun attachController(newController: MediaController?) {
        if (activeController?.sessionToken == newController?.sessionToken) {
            pushCurrentState()
            return
        }
        handler.removeCallbacks(progressTicker)
        activeController?.unregisterCallback(controllerCallback)
        activeController = newController
        activeController?.registerCallback(controllerCallback, handler)
        pushCurrentState()
    }

    private fun pushCurrentState() {
        handler.removeCallbacks(progressTicker)
        val ctrl = activeController
        if (ctrl == null) {
            eventBus.updateMedia(null)
            return
        }
        val state = ctrl.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        val isPaused = state?.state == PlaybackState.STATE_PAUSED ||
            state?.state == PlaybackState.STATE_BUFFERING
        if (!isPlaying && !isPaused) {
            eventBus.updateMedia(null)
            return
        }

        val metadata = ctrl.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Media sedang diputar"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: ""
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val smallArt = BitmapUtils.scaleDown(rawArt, 144)
        val dominantColor = ColorExtractor.extractVibrantArgb(smallArt)

        val basePos = state?.position?.coerceAtLeast(0L) ?: 0L
        val lastUpdate = state?.lastPositionUpdateTime ?: 0L
        val computedPos = if (isPlaying && lastUpdate > 0L) {
            val delta = (SystemClock.elapsedRealtime() - lastUpdate).coerceAtLeast(0L)
            (basePos + delta).let { if (duration > 0L) it.coerceAtMost(duration) else it }
        } else {
            basePos
        }

        val item = IslandItem.MediaItem(
            id = "media_${ctrl.packageName}",
            packageName = ctrl.packageName,
            title = title,
            artist = artist,
            albumArt = smallArt,
            dominantColorArgb = dominantColor,
            isPlaying = isPlaying,
            positionMs = computedPos,
            durationMs = duration,
            contentIntent = ctrl.sessionActivity,
        )
        eventBus.updateMedia(item)

        if (isPlaying) {
            handler.postDelayed(progressTicker, 1000L)
        }
    }
}

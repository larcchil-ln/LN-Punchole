package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.IslandEventBus
import kotlin.math.abs

/**
 * Monitor denyut audio opsional berbasis Android Visualizer API.
 * - Hanya aktif saat opsi "ikuti audio asli" menyala, izin RECORD_AUDIO diberikan,
 *   musik sedang berputar, layar menyala, dan mode hemat nonaktif.
 * - Otomatis kembali ke denyut simulasi jika gagal/ditolak tanpa crash.
 */
class AudioReactiveMonitor(
    private val context: Context,
    private val eventBus: IslandEventBus,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var visualizer: Visualizer? = null
    private var smoothedLevel = 0f
    private var lastUpdateMs = 0L

    val isRunning: Boolean get() = visualizer != null

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    fun start(): Boolean {
        if (visualizer != null) return true
        if (!hasPermission()) {
            eventBus.updateAudioBeat(0f, isRealAudio = false)
            return false
        }
        return try {
            val v = Visualizer(0) // Output mix global
            val range = Visualizer.getCaptureSizeRange()
            v.captureSize = range[0].coerceAtLeast(128).coerceAtMost(range[1])
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        vis: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (waveform == null || waveform.isEmpty()) return
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (now - lastUpdateMs < 55L) return // ~18 fps agar hemat baterai
                        lastUpdateMs = now

                        var sum = 0f
                        val stride = (waveform.size / 32).coerceAtLeast(1)
                        var n = 0
                        var i = 0
                        while (i < waveform.size) {
                            val sample = (waveform[i].toInt() and 0xFF) - 128
                            sum += abs(sample) / 128f
                            n++
                            i += stride
                        }
                        val raw = if (n > 0) (sum / n) * 2.6f else 0f
                        val clamped = raw.coerceIn(0f, 1f)
                        smoothedLevel = smoothedLevel * 0.55f + clamped * 0.45f
                        val output = smoothedLevel
                        mainHandler.post {
                            eventBus.updateAudioBeat(output, isRealAudio = true)
                        }
                    }

                    override fun onFftDataCapture(
                        vis: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        // Tidak diperlukan untuk menjaga beban CPU tetap rendah
                    }
                },
                (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(1000),
                true,
                false,
            )
            v.enabled = true
            visualizer = v
            true
        } catch (_: Throwable) {
            stop()
            eventBus.updateAudioBeat(0f, isRealAudio = false)
            false
        }
    }

    fun stop() {
        val v = visualizer ?: return
        visualizer = null
        try {
            v.enabled = false
            v.release()
        } catch (_: Throwable) {
        }
        smoothedLevel = 0f
        eventBus.updateAudioBeat(0f, isRealAudio = false)
    }
}

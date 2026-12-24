package com.example.ui.overlay

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AuraPattern
import com.example.data.IslandSettings
import com.example.data.IslandThemePreset
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusDanger
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Menentukan warna efektif cincin cahaya kamera berdasarkan item aktif,
 * aturan "Aura Prioritas", warna dominan ikon/cover album, dan tema terpilih.
 */
fun resolveCameraRingColor(
    item: IslandItem?,
    settings: IslandSettings,
): Color {
    val theme = settings.themePreset
    return when (item) {
        is IslandItem.NotificationItem -> {
            val priority = settings.findPriorityRule(item.packageName, item.title, item.appName)
            when {
                priority != null -> Color(priority.colorArgb)
                item.dominantColorArgb != null -> Color(item.dominantColorArgb)
                else -> theme.primary
            }
        }
        is IslandItem.CallItem -> {
            val priority = settings.findPriorityRule(item.packageName, item.callerName, "")
            when {
                priority != null -> Color(priority.colorArgb)
                else -> StatusActive
            }
        }
        is IslandItem.MediaItem -> {
            item.dominantColorArgb?.let { Color(it) } ?: theme.primary
        }
        is IslandItem.BatteryItem -> if (item.isLowWarning) StatusDanger else StatusActive
        is IslandItem.TorchItem -> AccentAmber
        is IslandItem.TimerItem -> theme.primary
        null -> theme.primary
    }
}

fun resolvePriorityPattern(
    item: IslandItem?,
    settings: IslandSettings,
): AuraPattern? {
    return when (item) {
        is IslandItem.NotificationItem ->
            settings.findPriorityRule(item.packageName, item.title, item.appName)?.pattern
        is IslandItem.CallItem ->
            settings.findPriorityRule(item.packageName, item.callerName, "")?.pattern
        else -> null
    }
}

/**
 * Cincin cahaya lembut mengelilingi lubang kamera punch-hole kiri atas.
 * Lubang kamera di bagian dalam tetap hitam pekat dan bersih.
 */
@Composable
fun CameraGlowRingCanvas(
    item: IslandItem?,
    settings: IslandSettings,
    sizeMode: IslandSizeMode,
    queueCount: Int,
    audioBeatLevel: Float,
    isUsingRealAudio: Boolean,
    isScreenOn: Boolean,
    cameraWidthDp: Dp,
    cameraHeightDp: Dp,
    ringPaddingDp: Dp,
    modifier: Modifier = Modifier,
) {
    if (!isScreenOn) return
    val theme = settings.themePreset
    val hasActiveItem = item != null
    val hasUnreadOrbit = settings.orbitEnabled && queueCount > 0 && !settings.powerSaverMode
    val showRing = settings.cameraGlowEnabled && hasActiveItem
    if (!showRing && !hasUnreadOrbit) return

    val intensity = settings.glowIntensity.coerceIn(0.1f, 1.0f) *
        if (settings.powerSaverMode) 0.65f else 1.0f
    val ringColor = resolveCameraRingColor(item, settings)
    val secondaryColor = when (theme) {
        IslandThemePreset.AURORA -> theme.secondary
        IslandThemePreset.NEON -> theme.secondary
        IslandThemePreset.OBSIDIAN_GOLD -> theme.tertiary
        IslandThemePreset.GLASS -> Color.White
        IslandThemePreset.MINIMAL -> ringColor
    }
    val priorityPattern = resolvePriorityPattern(item, settings)

    // 1. Notifikasi: sapuan memutar 2 kali setiap notifikasi baru masuk
    val sweepAnim = remember { Animatable(0f) }
    val notifKey = (item as? IslandItem.NotificationItem)?.id
    val notifTs = (item as? IslandItem.NotificationItem)?.timestampMs
    LaunchedEffect(notifKey, notifTs, showRing) {
        if (showRing && item is IslandItem.NotificationItem) {
            sweepAnim.snapTo(0f)
            val dur = (1700f / settings.animationSpeed.coerceIn(0.6f, 1.6f)).toInt()
            sweepAnim.animateTo(
                targetValue = 720f, // tepat 2 putaran penuh
                animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing),
            )
        }
    }

    // 2. Timer sisa waktu real-time
    var timerRemainingFraction by remember((item as? IslandItem.TimerItem)?.id) {
        val t = item as? IslandItem.TimerItem
        val init = if (t != null && t.initialDurationMs > 0L) {
            val rem = (t.endTimeElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            (rem.toFloat() / t.initialDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 1f
        androidx.compose.runtime.mutableFloatStateOf(init)
    }
    LaunchedEffect((item as? IslandItem.TimerItem)?.id, (item as? IslandItem.TimerItem)?.isRunning) {
        val t = item as? IslandItem.TimerItem ?: return@LaunchedEffect
        while (t.isRunning && isScreenOn) {
            val rem = (t.endTimeElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            timerRemainingFraction = (rem.toFloat() / t.initialDurationMs.coerceAtLeast(1L).toFloat())
                .coerceIn(0f, 1f)
            delay(500L)
        }
    }

    // 3. Hanya jalankan infinite transition ketika benar-benar ada animasi berkelanjutan
    val needsContinuousAnim = when {
        hasUnreadOrbit && sizeMode != IslandSizeMode.EXPANDED -> true
        !showRing -> false
        item is IslandItem.MediaItem && item.isPlaying && !isUsingRealAudio -> true
        item is IslandItem.CallItem -> true
        item is IslandItem.BatteryItem && item.isLowWarning -> true
        item is IslandItem.NotificationItem && priorityPattern == AuraPattern.PULSE -> true
        item is IslandItem.NotificationItem && priorityPattern == AuraPattern.WAVE -> true
        else -> false
    }

    val phase = if (needsContinuousAnim) {
        val inf = rememberInfiniteTransition(label = "camRingLoop")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        item is IslandItem.BatteryItem && item.isLowWarning -> 2200
                        item is IslandItem.CallItem -> 1300
                        item is IslandItem.MediaItem -> 950
                        else -> 2600
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringPhase",
        )
        p
    } else 0f

    // Orbit terpisah agar selalu halus saat ada notifikasi belum dibaca
    val orbitAngle = if (hasUnreadOrbit && sizeMode != IslandSizeMode.EXPANDED) {
        val orbitInf = rememberInfiniteTransition(label = "orbitLoop")
        val a by orbitInf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbitDeg",
        )
        a
    } else 0f

    // Beat musik simulasi vs audio asli
    val simulatedBeat = if (item is IslandItem.MediaItem && item.isPlaying && !isUsingRealAudio) {
        val wave = sin(phase * 2.0 * PI).toFloat() * 0.5f + 0.5f
        val kick = sin(phase * 4.0 * PI).toFloat().coerceAtLeast(0f)
        (wave * 0.55f + kick * 0.45f).coerceIn(0f, 1f)
    } else 0f
    val activeBeat = if (isUsingRealAudio) audioBeatLevel else simulatedBeat

    Canvas(modifier = modifier.fillMaxSize()) {
        val padPx = ringPaddingDp.toPx()
        val camW = cameraWidthDp.toPx()
        val camH = cameraHeightDp.toPx()
        val cx = padPx + camW / 2f
        val cy = padPx + camH / 2f
        val baseRadius = (minOf(camW, camH) / 2f) + 2.dp.toPx()
        val softLayers = !settings.powerSaverMode

        if (showRing) {
            when (item) {
                is IslandItem.MediaItem -> {
                    val beat = if (item.isPlaying) activeBeat else 0f
                    val glowR = baseRadius + (if (item.isPlaying) 3.5.dp.toPx() * beat else 0f)
                    if (softLayers) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ringColor.copy(alpha = (0.36f + 0.34f * beat) * intensity),
                                    secondaryColor.copy(alpha = 0.14f * intensity),
                                    Color.Transparent,
                                ),
                                center = Offset(cx, cy),
                                radius = glowR + 9.dp.toPx(),
                            ),
                            radius = glowR + 9.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                    drawCircle(
                        color = ringColor.copy(alpha = (if (item.isPlaying) 0.55f + 0.45f * beat else 0.45f) * intensity),
                        radius = baseRadius + 1.5.dp.toPx() + (1.8.dp.toPx() * beat),
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.8f + 1.4f * beat).dp.toPx()),
                    )
                }

                is IslandItem.NotificationItem -> {
                    val sweepAngle = sweepAnim.value
                    val isSweeping = sweepAngle < 719f
                    val usePulse = priorityPattern == AuraPattern.PULSE
                    val useWave = priorityPattern == AuraPattern.WAVE
                    val pulseAlpha = if (usePulse) 0.5f + 0.5f * (sin(phase * 2.0 * PI).toFloat() * 0.5f + 0.5f) else 1f

                    if (useWave) {
                        drawSonarWaves(cx, cy, baseRadius, phase, ringColor, intensity, softLayers)
                    }

                    if (softLayers) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ringColor.copy(alpha = 0.42f * intensity * pulseAlpha),
                                    secondaryColor.copy(alpha = 0.12f * intensity),
                                    Color.Transparent,
                                ),
                                center = Offset(cx, cy),
                                radius = baseRadius + 11.dp.toPx(),
                            ),
                            radius = baseRadius + 11.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }

                    if (isSweeping && !useWave) {
                        val arcTopLeft = Offset(cx - baseRadius - 1.dp.toPx(), cy - baseRadius - 1.dp.toPx())
                        val arcDiameter = (baseRadius + 1.dp.toPx()) * 2f
                        drawArc(
                            color = ringColor.copy(alpha = 0.95f * intensity),
                            startAngle = -90f + sweepAngle,
                            sweepAngle = 115f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = Size(arcDiameter, arcDiameter),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    } else {
                        drawCircle(
                            color = ringColor.copy(alpha = 0.72f * intensity * pulseAlpha),
                            radius = baseRadius + 1.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                is IslandItem.CallItem -> {
                    drawSonarWaves(cx, cy, baseRadius, phase, ringColor, intensity, softLayers)
                }

                is IslandItem.BatteryItem -> {
                    if (item.isLowWarning) {
                        // Napas merah pelan
                        val breath = sin(phase * 2.0 * PI).toFloat() * 0.5f + 0.5f
                        if (softLayers) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        StatusDanger.copy(alpha = (0.18f + 0.42f * breath) * intensity),
                                        Color.Transparent,
                                    ),
                                    center = Offset(cx, cy),
                                    radius = baseRadius + 12.dp.toPx(),
                                ),
                                radius = baseRadius + 12.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        }
                        drawCircle(
                            color = StatusDanger.copy(alpha = (0.3f + 0.65f * breath) * intensity),
                            radius = baseRadius + 1.5.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.2.dp.toPx()),
                        )
                    } else {
                        // Cas: cincin terisi akurat sesuai persentase baterai
                        val r = baseRadius + 1.6.dp.toPx()
                        drawCircle(
                            color = ringColor.copy(alpha = 0.2f * intensity),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                        val sweep = (item.level.coerceIn(0, 100) / 100f) * 360f
                        drawArc(
                            color = ringColor.copy(alpha = 0.95f * intensity),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                is IslandItem.TorchItem -> {
                    if (softLayers) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AccentAmber.copy(alpha = 0.45f * intensity),
                                    Color.Transparent,
                                ),
                                center = Offset(cx, cy),
                                radius = baseRadius + 11.dp.toPx(),
                            ),
                            radius = baseRadius + 11.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                    drawCircle(
                        color = AccentAmber.copy(alpha = 0.85f * intensity),
                        radius = baseRadius + 1.5.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                is IslandItem.TimerItem -> {
                    val r = baseRadius + 1.6.dp.toPx()
                    drawCircle(
                        color = ringColor.copy(alpha = 0.18f * intensity),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2.dp.toPx()),
                    )
                    drawArc(
                        color = ringColor.copy(alpha = 0.95f * intensity),
                        startAngle = -90f,
                        sweepAngle = 360f * timerRemainingFraction,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                null -> Unit
            }
        }

        // Orbit: titik-titik kecil notifikasi belum dibaca mengitari lubang kamera
        if (hasUnreadOrbit && sizeMode != IslandSizeMode.EXPANDED) {
            val dots = queueCount.coerceAtMost(6)
            val orbitR = baseRadius + 5.dp.toPx()
            for (i in 0 until dots) {
                val deg = orbitAngle + (360f / dots) * i
                val rad = deg * (PI / 180.0)
                val dx = cx + (orbitR * cos(rad)).toFloat()
                val dy = cy + (orbitR * sin(rad)).toFloat()
                drawCircle(
                    color = ringColor.copy(alpha = 0.92f * intensity),
                    radius = 2.dp.toPx(),
                    center = Offset(dx, dy),
                )
            }
        }

        // Pastikan lubang kamera bagian dalam selalu bersih & hitam pekat
        val lensR = (minOf(camW, camH) / 2f) - 1.dp.toPx()
        if (lensR > 1f) {
            drawCircle(
                color = IslandPureBlack,
                radius = lensR,
                center = Offset(cx, cy),
            )
        }
    }
}

private fun DrawScope.drawSonarWaves(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    phase: Float,
    color: Color,
    intensity: Float,
    softLayers: Boolean,
) {
    val waves = if (softLayers) listOf(phase, (phase + 0.5f) % 1f) else listOf(phase)
    waves.forEach { p ->
        val r = baseRadius + 1.dp.toPx() + p * 11.dp.toPx()
        val alpha = (1f - p).coerceIn(0f, 1f) * 0.85f * intensity
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (2.2f - 1.0f * p).dp.toPx()),
        )
    }
}

/**
 * Efek khas "Liquid Drop": saat notifikasi tiba, tetesan cairan keluar ke bawah
 * dari island lalu tertarik menyatu kembali dengan halus.
 */
@Composable
fun LiquidDropEffect(
    triggerNonce: Long,
    accentColor: Color,
    enabled: Boolean,
    isScreenOn: Boolean,
    anchorX: Dp,
    anchorY: Dp,
    modifier: Modifier = Modifier,
) {
    if (!enabled || !isScreenOn || triggerNonce <= 0L) return
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerNonce) {
        progress.snapTo(0f)
        // Fase turun (menetes)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        )
        // Fase naik (menyatu kembali)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        )
    }

    val t = progress.value
    if (t <= 0.01f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = anchorX.toPx()
        val topY = anchorY.toPx()
        val dropDist = 18.dp.toPx() * t
        val dropR = (5.5.dp.toPx() * (0.4f + 0.6f * t))
        val neckW = 4.5.dp.toPx() * (1f - 0.5f * t)

        // Jembatan leher cairan dari tepi bawah island menuju tetesan
        val path = Path().apply {
            moveTo(cx - neckW * 1.4f, topY - 2.dp.toPx())
            quadraticTo(cx - neckW * 0.4f, topY + dropDist * 0.55f, cx - dropR * 0.85f, topY + dropDist)
            lineTo(cx + dropR * 0.85f, topY + dropDist)
            quadraticTo(cx + neckW * 0.4f, topY + dropDist * 0.55f, cx + neckW * 1.4f, topY - 2.dp.toPx())
            close()
        }
        drawPath(path, color = IslandPureBlack)
        drawCircle(color = IslandPureBlack, radius = dropR, center = Offset(cx, topY + dropDist))
        drawCircle(
            color = accentColor.copy(alpha = 0.85f * t),
            radius = dropR,
            center = Offset(cx, topY + dropDist),
            style = Stroke(width = 1.4.dp.toPx()),
        )
    }
}

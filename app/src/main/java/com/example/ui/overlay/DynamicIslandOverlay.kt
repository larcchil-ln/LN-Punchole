package com.example.ui.overlay

import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IdleShapeMode
import com.example.data.IslandSettings
import com.example.data.IslandThemePreset
import com.example.data.LiveMode
import com.example.data.RingAnimationStyle
import com.example.model.IslandAction
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.model.OverlayState
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Ruang transparan di sekitar kapsul/bulatan agar efek partikel, cincin cas,
 * ekualiser melingkar luar, titik Orbit, dan tetesan Liquid Drop tidak terpotong batas jendela overlay.
 */
val ISLAND_GLOW_PAD_DP: Dp = 20.dp

/**
 * Resolusi gaya, warna utama & warna kedua berdasarkan:
 * 1) Ciri khas per aplikasi (AppStyleOverride)
 * 2) Aura Prioritas (kontak/app favorit)
 * 3) Gaya terpisah per kejadian (Notifikasi / Telepon / Musik / Cas)
 * 4) Warna dominan ikon / cover album atau tema aktif
 */
data class ResolvedEffectVisual(
    val style: RingAnimationStyle,
    val primary: Color,
    val secondary: Color,
)

fun resolveEffectVisual(
    item: IslandItem?,
    settings: IslandSettings,
): ResolvedEffectVisual {
    val theme = settings.themePreset
    if (item != null) {
        val override = settings.getAppOverride(item.packageName)
        if (override != null) {
            return ResolvedEffectVisual(
                style = override.style,
                primary = Color(override.primaryColorArgb),
                secondary = Color(override.secondaryColorArgb),
            )
        }
    }
    return when (item) {
        is IslandItem.NotificationItem -> {
            val priority = settings.findPriorityRule(item.packageName, item.title, item.appName)
            val style = settings.notifAnimStyle
            val c1 = when {
                priority != null -> Color(priority.colorArgb)
                item.dominantColorArgb != null -> Color(item.dominantColorArgb)
                else -> style.defaultPrimary
            }
            val c2 = if (item.dominantColorArgb != null) theme.secondary else style.defaultSecondary
            ResolvedEffectVisual(style, c1, c2)
        }
        is IslandItem.CallItem -> {
            val priority = settings.findPriorityRule(item.packageName, item.callerName, "")
            val style = settings.callAnimStyle
            val c1 = priority?.let { Color(it.colorArgb) } ?: StatusActive
            ResolvedEffectVisual(style, c1, style.defaultSecondary)
        }
        is IslandItem.MediaItem -> {
            val style = settings.musicAnimStyle
            val c1 = item.dominantColorArgb?.let { Color(it) } ?: style.defaultPrimary
            val c2 = style.defaultSecondary
            ResolvedEffectVisual(style, c1, c2)
        }
        is IslandItem.BatteryItem -> {
            if (item.isLowWarning) {
                ResolvedEffectVisual(RingAnimationStyle.HEARTBEAT, StatusDanger, Color(0xFFFF99AC))
            } else {
                val style = settings.chargingAnimStyle
                ResolvedEffectVisual(
                    style,
                    chargingColorForLevel(item.level),
                    chargingSecondaryColorForLevel(item.level),
                )
            }
        }
        is IslandItem.TorchItem -> ResolvedEffectVisual(RingAnimationStyle.SUN, AccentAmber, Color(0xFFFFE57F))
        is IslandItem.TimerItem -> ResolvedEffectVisual(RingAnimationStyle.COMET, theme.primary, theme.secondary)
        null -> ResolvedEffectVisual(settings.notifAnimStyle, theme.primary, theme.secondary)
    }
}

/**
 * Evaluasi Mode Hidup animasi agar ringan dan hemat baterai.
 * Khusus CAS: selama dicas, animasi SELALU AKTIF apa pun mode hidupnya (berhenti saat layar mati).
 */
fun isRingAnimationAllowed(
    settings: IslandSettings,
    state: OverlayState,
    isBurstActive: Boolean,
    isPreview: Boolean,
): Boolean {
    if (!state.isScreenOn) return false
    if (state.isCharging) return true
    if (!settings.cameraGlowEnabled) return false
    if (isPreview) return true
    val item = state.activeItem
    return when (settings.liveMode) {
        LiveMode.ALWAYS_ON -> true
        LiveMode.WHILE_UNREAD -> state.queue.isNotEmpty() || item is IslandItem.CallItem || isBurstActive
        LiveMode.ONLY_NOTIFICATION -> when (item) {
            is IslandItem.CallItem -> true
            is IslandItem.NotificationItem -> isBurstActive
            is IslandItem.MediaItem -> settings.liveMusicInNotifMode && item.isPlaying
            is IslandItem.BatteryItem -> if (item.isLowWarning) true else item.isCharging || settings.liveChargingInNotifMode
            is IslandItem.TimerItem -> settings.liveTimerInNotifMode && item.isRunning
            is IslandItem.TorchItem -> isBurstActive
            null -> isBurstActive
        }
    }
}

/**
 * Komponen utama LN Island yang dipakai baik oleh WindowManager AccessibilityService
 * maupun Pratinjau Langsung di dalam aplikasi.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandOverlay(
    settings: IslandSettings,
    state: OverlayState,
    isPreview: Boolean = false,
    maxAvailableWidthDp: Float = 360f,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeUp: () -> Unit,
    onPrevQueue: () -> Unit = {},
    onNextQueue: () -> Unit = {},
    onTriggerAction: (IslandItem, IslandAction) -> Unit = { _, _ -> },
    onSendReply: (IslandItem, IslandAction, String) -> Boolean = { _, _, _ -> false },
    onReplyFocusChange: (Boolean) -> Unit = {},
    onReplyModeChange: (Boolean) -> Unit = {},
    onReplyComplete: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onMediaPrev: () -> Unit = {},
    onTurnOffTorch: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isCircleMode = settings.idleShapeMode == IdleShapeMode.CIRCLE
    val effectiveMode = if (state.activeItem == null) IslandSizeMode.IDLE else state.sizeMode
    val theme = settings.themePreset
    val visual = resolveEffectVisual(state.activeItem, settings)
    val activeAccent = visual.primary

    // Pantau masa burst untuk Mode Hidup "Hanya saat ada notifikasi"
    var isBurstActive by remember { mutableStateOf(false) }
    LaunchedEffect(state.effectBurstUntilElapsedMs, state.isScreenOn) {
        val until = state.effectBurstUntilElapsedMs
        val rem = until - SystemClock.elapsedRealtime()
        if (state.isScreenOn && rem > 0L) {
            isBurstActive = true
            delay(rem)
            isBurstActive = false
        } else {
            isBurstActive = false
        }
    }

    val ringAnimActive = isRingAnimationAllowed(settings, state, isBurstActive, isPreview)

    // Spring kenyal khas Dynamic Island
    val stiffnessValue = (Spring.StiffnessMediumLow * settings.animationSpeed.coerceIn(0.6f, 1.6f))
        .coerceIn(200f, 880f)
    val dpSpring = spring<Dp>(
        dampingRatio = 0.68f,
        stiffness = stiffnessValue,
    )

    val screenWidthDp = remember(maxAvailableWidthDp, context.resources.configuration.screenWidthDp, isPreview) {
        if (isPreview) maxAvailableWidthDp
        else context.resources.configuration.screenWidthDp.toFloat().coerceAtLeast(300f)
    }
    val activePosX = settings.activePosXDp()
    val safeMaxExpandedWidth = (screenWidthDp - activePosX - 14f).coerceIn(220f, 380f)

    // Dimensi bentuk diam & aktif
    val idleW = settings.activeCameraWidthDp()
    val idleH = settings.activeCameraHeightDp()
    val idleRadius = if (isCircleMode) idleW / 2f else settings.heightDp / 2f

    // Pada mode Bulatan + COMPACT: tetap kecil di kamera agar jam & ikon status bar bebas!
    // Saat EXPANDED: kartu hitam mengalir turun ke BAWAH status bar dan melebar.
    val targetWidth = when (effectiveMode) {
        IslandSizeMode.IDLE -> idleW.dp
        IslandSizeMode.COMPACT -> if (isCircleMode) {
            idleW.dp
        } else {
            val minCoverClock = settings.clockAreaWidthDp + 52f
            val preferred = when (state.activeItem) {
                is IslandItem.CallItem -> minCoverClock + 36f
                is IslandItem.NotificationItem -> minCoverClock + 26f
                is IslandItem.MediaItem -> minCoverClock + 24f
                is IslandItem.TimerItem -> minCoverClock + 32f
                is IslandItem.BatteryItem -> minCoverClock + 22f
                is IslandItem.TorchItem -> minCoverClock + 16f
                null -> idleW
            }
            preferred.coerceAtMost(screenWidthDp - activePosX - 8f).dp
        }
        IslandSizeMode.EXPANDED -> safeMaxExpandedWidth.dp
    }

    val targetHeight = when (effectiveMode) {
        IslandSizeMode.IDLE -> idleH.dp
        IslandSizeMode.COMPACT -> idleH.dp
        IslandSizeMode.EXPANDED -> {
            when (state.activeItem) {
                is IslandItem.NotificationItem -> {
                    val hasReply = state.activeItem.actions.any { it.supportsInlineReply }
                    when {
                        hasReply && state.isReplyModeOpen -> 188.dp
                        hasReply -> 164.dp
                        else -> 150.dp
                    }
                }
                is IslandItem.CallItem -> 132.dp
                is IslandItem.MediaItem -> 150.dp
                is IslandItem.BatteryItem -> 72.dp
                is IslandItem.TorchItem -> 96.dp
                is IslandItem.TimerItem -> 124.dp
                null -> idleH.dp
            }
        }
    }

    val targetRadius = when (effectiveMode) {
        IslandSizeMode.IDLE -> idleRadius.dp
        IslandSizeMode.COMPACT -> idleRadius.dp
        IslandSizeMode.EXPANDED -> settings.cornerRadiusDp.dp
    }

    // Offset vertikal morphing: saat kartu penuh pada mode Bulatan/Pil, mengalir turun di BAWAH status bar
    val cardTopOffsetTarget = when (effectiveMode) {
        IslandSizeMode.EXPANDED -> (idleH + 8f).dp
        else -> 0.dp
    }

    val animatedWidth by animateDpAsState(targetValue = if (effectiveMode == IslandSizeMode.EXPANDED && state.activeItem is IslandItem.BatteryItem) 228.dp else targetWidth, animationSpec = dpSpring, label = "islandW")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = dpSpring, label = "islandH")
    val animatedRadius by animateDpAsState(targetValue = targetRadius, animationSpec = dpSpring, label = "islandR")
    val animatedCardTop by animateDpAsState(targetValue = cardTopOffsetTarget, animationSpec = dpSpring, label = "islandDrop")

    // Isi kartu muncul bertahap (staggered fade, scale & spring) saat morphing dari bulatan
    val contentReveal = remember { Animatable(0f) }
    val cardScale = remember { Animatable(1f) }
    LaunchedEffect(effectiveMode, state.activeItem?.id) {
        if (effectiveMode == IslandSizeMode.EXPANDED) {
            contentReveal.snapTo(0f)
            cardScale.snapTo(0.84f)
            launch {
                cardScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = stiffnessValue))
            }
            contentReveal.animateTo(1f, animationSpec = tween(durationMillis = 300, delayMillis = 70))
        } else {
            cardScale.snapTo(1f)
            contentReveal.snapTo(1f)
        }
    }

    val shape = RoundedCornerShape(animatedRadius)
    val borderBrush = when {
        effectiveMode == IslandSizeMode.IDLE -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        theme == IslandThemePreset.AURORA -> Brush.linearGradient(
            listOf(activeAccent.copy(alpha = 0.7f), visual.secondary.copy(alpha = 0.55f))
        )
        theme == IslandThemePreset.NEON -> Brush.linearGradient(
            listOf(activeAccent.copy(alpha = 0.9f), visual.secondary.copy(alpha = 0.85f))
        )
        theme == IslandThemePreset.OBSIDIAN_GOLD -> Brush.linearGradient(
            listOf(theme.primary.copy(alpha = 0.8f), theme.secondary.copy(alpha = 0.5f))
        )
        theme == IslandThemePreset.GLASS -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.55f), theme.secondary.copy(alpha = 0.25f))
        )
        else -> Brush.linearGradient(
            listOf(activeAccent.copy(alpha = 0.4f), activeAccent.copy(alpha = 0.22f))
        )
    }

    val islandBgColor = IslandPureBlack.copy(alpha = theme.islandBgAlpha)
    val hasAmbientVisual = state.activeItem != null ||
        state.isCharging ||
        state.activeMedia != null ||
        ringAnimActive ||
        (settings.orbitEnabled && state.queue.isNotEmpty())
    if (effectiveMode == IslandSizeMode.IDLE && !settings.showIdleCutout && !hasAmbientVisual && !isPreview) {
        Box(modifier = Modifier.size(1.dp))
        return
    }

    var accumulatedDragY by remember { mutableFloatStateOf(0f) }
    val swipeOffsetX = remember { Animatable(0f) }

    var clockText by remember { mutableStateOf(formatSystemClock(context)) }
    LaunchedEffect(effectiveMode == IslandSizeMode.COMPACT && !isCircleMode, state.isScreenOn) {
        while (effectiveMode == IslandSizeMode.COMPACT && !isCircleMode && state.isScreenOn) {
            clockText = formatSystemClock(context)
            delay(5000L)
        }
    }

    val isMediaSwipeActive = settings.swipeRingMediaEnabled &&
        state.activeItem is IslandItem.MediaItem &&
        effectiveMode != IslandSizeMode.IDLE

    // Ukuran jendela persis mengikuti bentuk aktif (+ ruang halo) agar sentuhan di luar tembus
    val activeBoxW = animatedWidth
    val activeBoxH = animatedCardTop + animatedHeight
    val outerWidth = activeBoxW + ISLAND_GLOW_PAD_DP * 2
    val outerHeight = activeBoxH + ISLAND_GLOW_PAD_DP + if (settings.liquidDropEnabled && !settings.powerSaverMode) 22.dp else ISLAND_GLOW_PAD_DP

    val showChargingRing = state.isCharging && state.isScreenOn && state.batteryLevel >= 0
    val mediaForEq = state.activeMedia ?: (state.activeItem as? IslandItem.MediaItem)
    val showCircularEq = mediaForEq != null && state.isScreenOn &&
        (showChargingRing || settings.cameraGlowEnabled || isPreview) &&
        (state.activeItem == null || state.activeItem is IslandItem.MediaItem || state.activeItem is IslandItem.BatteryItem || isPreview)

    Box(
        modifier = Modifier
            .width(outerWidth)
            .height(outerHeight)
            .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) },
    ) {
        // 1. Efek "Liquid Drop" menetes keluar dari tepi bawah bentuk aktif
        LiquidDropEffect(
            triggerNonce = state.liquidDropNonce,
            accentColor = activeAccent,
            enabled = settings.liquidDropEnabled && !settings.powerSaverMode && ringAnimActive,
            isScreenOn = state.isScreenOn,
            anchorX = ISLAND_GLOW_PAD_DP + (if (effectiveMode == IslandSizeMode.EXPANDED) animatedWidth * 0.5f else (idleW.dp * 0.5f)),
            anchorY = ISLAND_GLOW_PAD_DP + activeBoxH,
        )

        // 2. Cincin kamera:
        //    - Saat dicas + musik bersama: cincin baterai di DALAM, ekualiser melingkar di LUAR.
        //    - Saat dicas saja: cincin baterai selalu aktif (warna dinamis + titik cahaya + kilau saat penuh).
        //    - Saat musik saja: ekualiser melingkar modern (diam tenang saat pause).
        //    - Saat notifikasi/telepon/timer: gunakan 13 gaya Compose Canvas.
        val useCircleRing = isCircleMode || effectiveMode == IslandSizeMode.IDLE
        val showEventRing = when (state.activeItem) {
            is IslandItem.NotificationItem,
            is IslandItem.CallItem,
            is IslandItem.TimerItem,
            is IslandItem.TorchItem,
            -> true
            is IslandItem.BatteryItem -> state.activeItem.isLowWarning
            else -> !showChargingRing && !showCircularEq
        }

        if (showEventRing) {
            if (effectiveMode != IslandSizeMode.EXPANDED) {
                RingEffectCanvas(
                    style = visual.style,
                    primaryColor = visual.primary,
                    secondaryColor = visual.secondary,
                    isActive = ringAnimActive,
                    isScreenOn = state.isScreenOn,
                    isCircleMode = useCircleRing,
                    speed = settings.effectSpeed,
                    intensity = settings.glowIntensity,
                    effectSize = settings.effectSize,
                    strokeWidthDp = if (isCircleMode) settings.circleStrokeWidthDp.dp else 2.4.dp,
                    padDp = ISLAND_GLOW_PAD_DP,
                    shapeWidthDp = if (useCircleRing) idleW.dp else animatedWidth,
                    shapeHeightDp = if (useCircleRing) idleH.dp else animatedHeight,
                    shapeRadiusDp = animatedRadius,
                    audioBeatLevel = state.audioBeatLevel,
                    powerSaver = settings.powerSaverMode,
                )
            } else {
                RingEffectCanvas(
                    style = visual.style,
                    primaryColor = visual.primary,
                    secondaryColor = visual.secondary,
                    isActive = ringAnimActive,
                    isScreenOn = state.isScreenOn,
                    isCircleMode = true,
                    speed = settings.effectSpeed,
                    intensity = settings.glowIntensity * 0.85f,
                    effectSize = settings.effectSize * 0.85f,
                    strokeWidthDp = settings.circleStrokeWidthDp.dp,
                    padDp = ISLAND_GLOW_PAD_DP,
                    shapeWidthDp = idleW.dp,
                    shapeHeightDp = idleH.dp,
                    shapeRadiusDp = (idleW / 2f).dp,
                    audioBeatLevel = state.audioBeatLevel,
                    powerSaver = settings.powerSaverMode,
                )
            }
        }

        if (showChargingRing) {
            ChargingRingCanvas(
                batteryLevel = state.batteryLevel,
                isScreenOn = state.isScreenOn,
                intensity = settings.glowIntensity.coerceAtLeast(0.75f),
                strokeWidthDp = settings.circleStrokeWidthDp.dp,
                padDp = ISLAND_GLOW_PAD_DP,
                cameraWidthDp = idleW.dp,
                cameraHeightDp = idleH.dp,
            )
        }

        if (showCircularEq && mediaForEq != null) {
            val albumColor = mediaForEq.dominantColorArgb?.let { Color(it) } ?: theme.primary
            CircularEqualizerCanvas(
                albumColor = albumColor,
                isPlaying = mediaForEq.isPlaying,
                isScreenOn = state.isScreenOn,
                intensity = settings.glowIntensity.coerceAtLeast(0.7f),
                speed = settings.effectSpeed,
                padDp = ISLAND_GLOW_PAD_DP,
                cameraWidthDp = idleW.dp,
                cameraHeightDp = idleH.dp,
                outerOffsetDp = if (showChargingRing) (settings.circleStrokeWidthDp + 2.8f).dp else 0.dp,
                audioBeatLevel = state.audioBeatLevel,
                powerSaver = settings.powerSaverMode,
                drawInnerCutout = !showChargingRing,
            )
        }

        // 3. Kapsul / kartu utama yang dapat disentuh (morphing spring + scale + fade dari kamera ke bawah status bar)
        Box(
            modifier = Modifier
                .padding(start = ISLAND_GLOW_PAD_DP, top = ISLAND_GLOW_PAD_DP + animatedCardTop)
                .graphicsLayer {
                    if (effectiveMode == IslandSizeMode.EXPANDED) {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        transformOrigin = TransformOrigin(0.08f, 0f)
                    }
                }
                .semantics {
                    contentDescription = when (effectiveMode) {
                        IslandSizeMode.IDLE -> if (isCircleMode) "LN Island bulatan kamera" else "LN Island pil diam"
                        IslandSizeMode.COMPACT -> "LN Island ringkas, ketuk untuk memperluas"
                        IslandSizeMode.EXPANDED -> "LN Island diperluas, geser atas untuk menutup"
                    }
                }
                .width(animatedWidth)
                .height(animatedHeight)
                .then(
                    if (effectiveMode == IslandSizeMode.COMPACT && !settings.powerSaverMode) {
                        Modifier.shadow(
                            elevation = if (effectiveMode == IslandSizeMode.EXPANDED) 16.dp else 7.dp,
                            shape = shape,
                            ambientColor = activeAccent.copy(alpha = 0.28f * settings.glowIntensity),
                            spotColor = activeAccent.copy(alpha = 0.36f * settings.glowIntensity),
                        )
                    } else Modifier
                )
                .clip(shape)
                .background(if (effectiveMode == IslandSizeMode.EXPANDED || (effectiveMode == IslandSizeMode.IDLE && isCircleMode && !settings.showIdleCutout)) Color.Transparent else islandBgColor)
                .then(
                    if (effectiveMode == IslandSizeMode.EXPANDED) Modifier.islandFlow(state.activeItem, activeAccent) else Modifier
                )
                .then(
                    if (theme == IslandThemePreset.GLASS && effectiveMode == IslandSizeMode.COMPACT) {
                        Modifier.background(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent))
                        )
                    } else Modifier
                )
                .then(
                    if (effectiveMode == IslandSizeMode.COMPACT) Modifier.border(1.15.dp, borderBrush, shape) else Modifier
                )
                .pointerInput(effectiveMode, state.activeItem?.id) {
                    if (effectiveMode == IslandSizeMode.IDLE) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { accumulatedDragY = 0f },
                        onDragEnd = {
                            if (accumulatedDragY < -36f) onSwipeUp()
                            accumulatedDragY = 0f
                        },
                        onDragCancel = { accumulatedDragY = 0f },
                        onVerticalDrag = { _, dragAmount -> accumulatedDragY += dragAmount },
                    )
                }
                .pointerInput(isMediaSwipeActive, state.activeItem?.id) {
                    if (!isMediaSwipeActive) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val finalX = swipeOffsetX.value
                            if (finalX > 44f) onMediaNext()
                            else if (finalX < -44f) onMediaPrev()
                            scope.launch {
                                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 420f))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 420f))
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                swipeOffsetX.snapTo((swipeOffsetX.value + dragAmount * 0.55f).coerceIn(-68f, 68f))
                            }
                        },
                    )
                }
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongPress,
                ),
        ) {
            AnimatedContent(
                targetState = effectiveMode,
                transitionSpec = {
                    fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(100))
                },
                label = "islandContent",
            ) { mode ->
                when (mode) {
                    IslandSizeMode.IDLE -> Box(modifier = Modifier.fillMaxSize())

                    IslandSizeMode.COMPACT -> {
                        if (isCircleMode) {
                            // Mode Bulatan: tetap lubang hitam bersih saat ringkas — jam & ikon status bar 100% bebas
                            Box(modifier = Modifier.fillMaxSize())
                        } else {
                            CompactIslandRow(
                                item = state.activeItem,
                                queueCount = state.queue.size,
                                cameraReserveDp = settings.idleWidthDp.dp,
                                clockAreaWidthDp = settings.clockAreaWidthDp.dp,
                                clockText = clockText,
                                accent = activeAccent,
                                animate = state.isScreenOn && !settings.powerSaverMode && ringAnimActive,
                            )
                        }
                    }

                    IslandSizeMode.EXPANDED -> {
                        val item = state.activeItem
                        if (item != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = contentReveal.value
                                        translationY = (1f - contentReveal.value) * 14f
                                    },
                            ) {
                                ExpandedIslandCard(
                                    item = item,
                                    queueCount = state.queue.size,
                                    queueIndex = state.queueIndex,
                                    accent = activeAccent,
                                    onPrevQueue = onPrevQueue,
                                    onNextQueue = onNextQueue,
                                    onCollapse = onTap,
                                    onDismiss = onSwipeUp,
                                    onOpenApp = onLongPress,
                                    onTriggerAction = onTriggerAction,
                                    onSendReply = onSendReply,
                                    onReplyFocusChange = onReplyFocusChange,
                                    onReplyModeChange = onReplyModeChange,
                                    onReplyComplete = onReplyComplete,
                                    onMediaPlayPause = onMediaPlayPause,
                                    onMediaNext = onMediaNext,
                                    onMediaPrev = onMediaPrev,
                                    onTurnOffTorch = onTurnOffTorch,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Orbit: titik-titik kecil notifikasi belum dibaca mengitari lubang kamera
        if (settings.orbitEnabled && state.queue.isNotEmpty() && !settings.powerSaverMode && state.isScreenOn) {
            OrbitDotsOverlay(
                queueCount = state.queue.size,
                accentColor = activeAccent,
                intensity = settings.glowIntensity,
                padDp = ISLAND_GLOW_PAD_DP,
                cameraWidthDp = idleW.dp,
                cameraHeightDp = idleH.dp,
            )
        }
    }
}

@Composable
private fun OrbitDotsOverlay(
    queueCount: Int,
    accentColor: Color,
    intensity: Float,
    padDp: Dp,
    cameraWidthDp: Dp,
    cameraHeightDp: Dp,
) {
    val orbitAngle by rememberInfiniteTransition(label = "orbitLoop").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "orbitDeg",
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val padPx = padDp.toPx()
        val cx = padPx + cameraWidthDp.toPx() / 2f
        val cy = padPx + cameraHeightDp.toPx() / 2f
        val orbitR = (minOf(cameraWidthDp.toPx(), cameraHeightDp.toPx()) / 2f) + 6.dp.toPx()
        val dots = queueCount.coerceAtMost(6)
        for (i in 0 until dots) {
            val rad = (orbitAngle + (360f / dots) * i) * (kotlin.math.PI / 180.0)
            val dx = cx + (orbitR * kotlin.math.cos(rad)).toFloat()
            val dy = cy + (orbitR * kotlin.math.sin(rad)).toFloat()
            drawCircle(
                color = accentColor.copy(alpha = 0.92f * intensity.coerceIn(0.2f, 1f)),
                radius = 2.dp.toPx(),
                center = Offset(dx, dy),
            )
        }
    }
}

@Composable
private fun CompactIslandRow(
    item: IslandItem?,
    queueCount: Int,
    cameraReserveDp: Dp,
    clockAreaWidthDp: Dp,
    clockText: String,
    accent: Color,
    animate: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.width(cameraReserveDp))
        Box(
            modifier = Modifier
                .width((clockAreaWidthDp - cameraReserveDp).coerceAtLeast(38.dp))
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = clockText,
                color = TextPrimary,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        when (item) {
            is IslandItem.NotificationItem -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (item.appIcon != null) {
                        Image(
                            bitmap = item.appIcon.asImageBitmap(),
                            contentDescription = item.appName,
                            modifier = Modifier.size(15.dp).clip(CircleShape),
                        )
                    } else {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifikasi", tint = accent, modifier = Modifier.size(14.dp))
                    }
                    if (queueCount > 1) {
                        Text(queueCount.toString(), color = accent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    } else {
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(accent))
                    }
                }
            }
            is IslandItem.CallItem -> {
                val pulse = if (animate) {
                    val v by rememberInfiniteTransition(label = "callPulse").animateFloat(
                        0.55f, 1f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "callAlpha",
                    )
                    v
                } else 1f
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Call, contentDescription = "Telepon masuk", tint = accent.copy(alpha = pulse), modifier = Modifier.size(14.dp))
                    Text(item.callerName.take(6), color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Clip)
                }
            }
            is IslandItem.MediaItem -> {
                if (item.isPlaying && animate) {
                    MiniEqualizerBars(color = accent)
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = "Musik", tint = accent.copy(alpha = if (item.isPlaying) 1f else 0.65f), modifier = Modifier.size(13.dp))
                }
            }
            is IslandItem.BatteryItem -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(
                        if (item.isLowWarning) Icons.Rounded.BatteryAlert else Icons.Rounded.BatteryChargingFull,
                        contentDescription = "Status baterai",
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text("${item.level}%", color = accent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                }
            }
            is IslandItem.TorchItem -> {
                Icon(Icons.Rounded.FlashlightOn, contentDescription = "Senter aktif", tint = AccentAmber, modifier = Modifier.size(14.dp))
            }
            is IslandItem.TimerItem -> {
                var remainingSec by remember(item.id, item.endTimeElapsedMs) {
                    mutableLongStateOf(((item.endTimeElapsedMs - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L))
                }
                LaunchedEffect(item.id, item.isRunning, item.endTimeElapsedMs) {
                    while (item.isRunning && remainingSec > 0L) {
                        delay(1000L)
                        remainingSec = ((item.endTimeElapsedMs - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = accent, modifier = Modifier.size(13.dp))
                    Text(formatShortTimer(remainingSec), color = accent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                }
            }
            null -> Unit
        }
    }
}

@Composable
fun MiniEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier.size(width = 16.dp, height = 12.dp),
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(0.3f, 1.0f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.85f, 0.25f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.4f, 0.95f, infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
    Canvas(modifier = modifier) {
        val barWidth = size.width / 5f
        val gap = barWidth
        listOf(bar1, bar2, bar3).forEachIndexed { idx, frac ->
            val bh = (size.height * frac).coerceAtLeast(2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barWidth + gap), (size.height - bh) / 2f),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private fun formatSystemClock(context: android.content.Context): String {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
    return DateFormat.format(pattern, Date()).toString()
}

internal fun formatShortTimer(totalSeconds: Long): String {
    val min = totalSeconds / 60
    val sec = totalSeconds % 60
    return if (min >= 60) {
        String.format(Locale.US, "%d:%02d", min / 60, min % 60)
    } else {
        String.format(Locale.US, "%02d:%02d", min, sec)
    }
}

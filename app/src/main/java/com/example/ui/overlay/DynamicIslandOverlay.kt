package com.example.ui.overlay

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
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.data.IslandSettings
import com.example.data.IslandThemePreset
import com.example.model.IslandAction
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.model.OverlayState
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Ruang transparan di sekitar kapsul agar cincin glow, gelombang telepon,
 * titik Orbit, dan tetesan Liquid Drop tidak terpotong batas jendela overlay.
 */
val ISLAND_GLOW_PAD_DP: Dp = 12.dp

/**
 * Komponen utama LN Island yang dipakai baik oleh WindowManager AccessibilityService
 * maupun Pratinjau Langsung di halaman Tata Letak.
 *
 * - Mengembang ke KANAN lalu ke BAWAH dengan animasi spring yang halus.
 * - Diam: lingkaran hitam membungkus kamera saja (+ cincin glow & Orbit bila aktif).
 * - Ringkas: pil menutupi area jam sepenuhnya + menampilkan jam sistem di posisi yang sama.
 * - Penuh: kartu elegan di bawah status bar.
 * - Gestur: Tap = buka penuh, Tahan = buka app, Geser Atas = tutup, Geser Kiri/Kanan = ganti lagu.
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
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onMediaPrev: () -> Unit = {},
    onTurnOffTorch: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val effectiveMode = if (state.activeItem == null) IslandSizeMode.IDLE else state.sizeMode
    val theme = settings.themePreset
    val activeAccent = resolveCameraRingColor(state.activeItem, settings)

    // Kecepatan animasi spring berdasarkan slider (0.6x – 1.6x)
    val stiffnessValue = (Spring.StiffnessMediumLow * settings.animationSpeed.coerceIn(0.6f, 1.6f))
        .coerceIn(180f, 900f)
    val dpSpring = spring<Dp>(
        dampingRatio = 0.78f,
        stiffness = stiffnessValue,
    )

    // Lebar maksimum yang aman agar tidak keluar layar kanan
    val screenWidthDp = remember(maxAvailableWidthDp, context.resources.configuration.screenWidthDp, isPreview) {
        if (isPreview) maxAvailableWidthDp
        else context.resources.configuration.screenWidthDp.toFloat().coerceAtLeast(300f)
    }
    val safeMaxExpandedWidth = (screenWidthDp - settings.posXDp - 12f).coerceIn(220f, 380f)

    val targetWidth = when (effectiveMode) {
        IslandSizeMode.IDLE -> settings.idleWidthDp.dp
        IslandSizeMode.COMPACT -> {
            // Wajib menutupi area jam sepenuhnya + ruang indikator di kanan
            val minCoverClock = settings.clockAreaWidthDp + 52f
            val preferred = when (state.activeItem) {
                is IslandItem.CallItem -> minCoverClock + 36f
                is IslandItem.NotificationItem -> minCoverClock + 26f
                is IslandItem.MediaItem -> minCoverClock + 24f
                is IslandItem.TimerItem -> minCoverClock + 32f
                is IslandItem.BatteryItem -> minCoverClock + 22f
                is IslandItem.TorchItem -> minCoverClock + 16f
                null -> settings.idleWidthDp
            }
            preferred.coerceAtMost(screenWidthDp - settings.posXDp - 8f).dp
        }
        IslandSizeMode.EXPANDED -> safeMaxExpandedWidth.dp
    }

    val targetHeight = when (effectiveMode) {
        IslandSizeMode.IDLE -> settings.heightDp.dp
        IslandSizeMode.COMPACT -> settings.heightDp.dp
        IslandSizeMode.EXPANDED -> {
            when (state.activeItem) {
                is IslandItem.NotificationItem -> {
                    val hasReply = state.activeItem.actions.any { it.supportsInlineReply }
                    if (hasReply) 172.dp else 132.dp
                }
                is IslandItem.CallItem -> 132.dp
                is IslandItem.MediaItem -> 150.dp
                is IslandItem.BatteryItem -> 106.dp
                is IslandItem.TorchItem -> 96.dp
                is IslandItem.TimerItem -> 124.dp
                null -> settings.heightDp.dp
            }
        }
    }

    val targetRadius = when (effectiveMode) {
        IslandSizeMode.IDLE -> (settings.heightDp / 2f).dp
        IslandSizeMode.COMPACT -> (settings.heightDp / 2f).dp
        IslandSizeMode.EXPANDED -> settings.cornerRadiusDp.dp
    }

    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = dpSpring, label = "islandW")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = dpSpring, label = "islandH")
    val animatedRadius by animateDpAsState(targetValue = targetRadius, animationSpec = dpSpring, label = "islandR")

    val shape = RoundedCornerShape(animatedRadius)

    // Gaya tepi & isi sesuai 5 tema premium
    val borderBrush = when {
        effectiveMode == IslandSizeMode.IDLE -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        theme == IslandThemePreset.AURORA -> Brush.linearGradient(
            listOf(activeAccent.copy(alpha = 0.65f), theme.secondary.copy(alpha = 0.5f), theme.tertiary.copy(alpha = 0.45f))
        )
        theme == IslandThemePreset.NEON -> Brush.linearGradient(
            listOf(activeAccent.copy(alpha = 0.85f), theme.secondary.copy(alpha = 0.78f))
        )
        theme == IslandThemePreset.OBSIDIAN_GOLD -> Brush.linearGradient(
            listOf(theme.primary.copy(alpha = 0.75f), theme.secondary.copy(alpha = 0.45f))
        )
        theme == IslandThemePreset.GLASS -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.52f), theme.secondary.copy(alpha = 0.25f))
        )
        else -> Brush.linearGradient(
            listOf(activeAccent.copy(alpha = 0.35f), activeAccent.copy(alpha = 0.22f))
        )
    }

    val islandBgColor = IslandPureBlack.copy(alpha = theme.islandBgAlpha)

    // Jika sedang diam tanpa aktivitas & cutout disembunyikan
    val hasAmbientVisual = state.activeItem != null || (settings.orbitEnabled && state.queue.isNotEmpty())
    if (effectiveMode == IslandSizeMode.IDLE && !settings.showIdleCutout && !hasAmbientVisual && !isPreview) {
        Box(modifier = Modifier.size(1.dp))
        return
    }

    // Geser atas untuk tutup & Geser Cincin (kiri/kanan) untuk ganti lagu
    var accumulatedDragY by remember { mutableFloatStateOf(0f) }
    val swipeOffsetX = remember { Animatable(0f) }

    // Jam sistem real-time untuk pil ringkas
    var clockText by remember { mutableStateOf(formatSystemClock(context)) }
    LaunchedEffect(effectiveMode == IslandSizeMode.COMPACT, state.isScreenOn) {
        while (effectiveMode == IslandSizeMode.COMPACT && state.isScreenOn) {
            clockText = formatSystemClock(context)
            delay(5000L)
        }
    }

    val isMediaSwipeActive = settings.swipeRingMediaEnabled &&
        state.activeItem is IslandItem.MediaItem &&
        effectiveMode != IslandSizeMode.IDLE

    val outerWidth = animatedWidth + ISLAND_GLOW_PAD_DP * 2
    val outerHeight = animatedHeight + ISLAND_GLOW_PAD_DP + if (settings.liquidDropEnabled && !settings.powerSaverMode) 22.dp else ISLAND_GLOW_PAD_DP

    Box(
        modifier = Modifier
            .width(outerWidth)
            .height(outerHeight)
            .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) },
    ) {
        // 1. Efek "Liquid Drop" di bawah kapsul saat notifikasi masuk
        LiquidDropEffect(
            triggerNonce = state.liquidDropNonce,
            accentColor = activeAccent,
            enabled = settings.liquidDropEnabled && !settings.powerSaverMode,
            isScreenOn = state.isScreenOn,
            anchorX = ISLAND_GLOW_PAD_DP + animatedWidth * 0.5f,
            anchorY = ISLAND_GLOW_PAD_DP + animatedHeight,
        )

        // 2. Kapsul utama LN Island
        Box(
            modifier = Modifier
                .padding(start = ISLAND_GLOW_PAD_DP, top = ISLAND_GLOW_PAD_DP)
                .semantics {
                    contentDescription = when (effectiveMode) {
                        IslandSizeMode.IDLE -> "LN Island diam di sekitar kamera"
                        IslandSizeMode.COMPACT -> "LN Island ringkas, ketuk untuk memperluas"
                        IslandSizeMode.EXPANDED -> "LN Island diperluas, geser atas untuk menutup"
                    }
                }
                .width(animatedWidth)
                .height(animatedHeight)
                .then(
                    if (effectiveMode != IslandSizeMode.IDLE && !settings.powerSaverMode) {
                        Modifier.shadow(
                            elevation = if (effectiveMode == IslandSizeMode.EXPANDED) 14.dp else 7.dp,
                            shape = shape,
                            ambientColor = activeAccent.copy(alpha = 0.28f * settings.glowIntensity),
                            spotColor = activeAccent.copy(alpha = 0.34f * settings.glowIntensity),
                        )
                    } else Modifier
                )
                .clip(shape)
                .background(islandBgColor)
                .then(
                    if (theme == IslandThemePreset.GLASS && effectiveMode != IslandSizeMode.IDLE) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                    } else Modifier
                )
                .border(
                    width = if (effectiveMode == IslandSizeMode.IDLE) 0.dp else 1.1.dp,
                    brush = borderBrush,
                    shape = shape,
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
                        onVerticalDrag = { _, dragAmount ->
                            accumulatedDragY += dragAmount
                        },
                    )
                }
                .pointerInput(isMediaSwipeActive, state.activeItem?.id) {
                    if (!isMediaSwipeActive) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val finalX = swipeOffsetX.value
                            if (finalX > 44f) {
                                onMediaNext()
                            } else if (finalX < -44f) {
                                onMediaPrev()
                            }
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
                    fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(110))
                },
                label = "islandContent",
            ) { mode ->
                when (mode) {
                    IslandSizeMode.IDLE -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }

                    IslandSizeMode.COMPACT -> {
                        CompactIslandRow(
                            item = state.activeItem,
                            queueCount = state.queue.size,
                            cameraReserveDp = settings.idleWidthDp.dp,
                            clockAreaWidthDp = settings.clockAreaWidthDp.dp,
                            clockText = clockText,
                            accent = activeAccent,
                            animate = state.isScreenOn && !settings.powerSaverMode,
                        )
                    }

                    IslandSizeMode.EXPANDED -> {
                        val item = state.activeItem
                        if (item != null) {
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

        // 3. Cincin Cahaya Kamera & Orbit di sekeliling lubang kamera (kamera tetap bersih hitam)
        CameraGlowRingCanvas(
            item = state.activeItem,
            settings = settings,
            sizeMode = effectiveMode,
            queueCount = state.queue.size,
            audioBeatLevel = state.audioBeatLevel,
            isUsingRealAudio = state.isUsingRealAudio,
            isScreenOn = state.isScreenOn,
            cameraWidthDp = settings.idleWidthDp.dp,
            cameraHeightDp = settings.heightDp.dp,
            ringPaddingDp = ISLAND_GLOW_PAD_DP,
        )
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
        // Ruang kosong tepat di atas kamera punch-hole kiri atas
        Spacer(modifier = Modifier.width(cameraReserveDp))

        // Area jam sistem yang tertutup penuh oleh pil & digambar ulang pada posisi yang sama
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.appIcon != null) {
                        Image(
                            bitmap = item.appIcon.asImageBitmap(),
                            contentDescription = item.appName,
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifikasi",
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (queueCount > 1) {
                        Text(
                            text = queueCount.toString(),
                            color = accent,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                }
            }

            is IslandItem.CallItem -> {
                val pulse = if (animate) {
                    val v by rememberInfiniteTransition(label = "callPulse").animateFloat(
                        initialValue = 0.55f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
                        label = "callAlpha",
                    )
                    v
                } else 1f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Telepon masuk",
                        tint = accent.copy(alpha = pulse),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = item.callerName.take(6),
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }

            is IslandItem.MediaItem -> {
                if (item.isPlaying && animate) {
                    MiniEqualizerBars(color = accent)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = if (item.isPlaying) "Musik diputar" else "Musik dijeda",
                        tint = accent.copy(alpha = if (item.isPlaying) 1f else 0.65f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            is IslandItem.BatteryItem -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = if (item.isLowWarning) Icons.Rounded.BatteryAlert
                        else Icons.Rounded.BatteryChargingFull,
                        contentDescription = "Status baterai",
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${item.level}%",
                        color = accent,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }

            is IslandItem.TorchItem -> {
                Icon(
                    imageVector = Icons.Rounded.FlashlightOn,
                    contentDescription = "Senter aktif",
                    tint = AccentAmber,
                    modifier = Modifier.size(14.dp),
                )
            }

            is IslandItem.TimerItem -> {
                var remainingSec by remember(item.id, item.endTimeElapsedMs) {
                    mutableLongStateOf(
                        ((item.endTimeElapsedMs - android.os.SystemClock.elapsedRealtime()) / 1000L)
                            .coerceAtLeast(0L)
                    )
                }
                LaunchedEffect(item.id, item.isRunning, item.endTimeElapsedMs) {
                    while (item.isRunning && remainingSec > 0L) {
                        delay(1000L)
                        remainingSec =
                            ((item.endTimeElapsedMs - android.os.SystemClock.elapsedRealtime()) / 1000L)
                                .coerceAtLeast(0L)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Timer",
                        tint = accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = formatShortTimer(remainingSec),
                        color = accent,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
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
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Canvas(modifier = modifier) {
        val barWidth = size.width / 5f
        val gap = barWidth
        val heights = listOf(bar1, bar2, bar3)
        heights.forEachIndexed { idx, frac ->
            val bh = (size.height * frac).coerceAtLeast(2f)
            val left = idx * (barWidth + gap)
            val top = (size.height - bh) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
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
        val h = min / 60
        String.format(Locale.US, "%d:%02d", h, min % 60)
    } else {
        String.format(Locale.US, "%02d:%02d", min, sec)
    }
}

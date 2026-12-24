package com.example.ui.overlay

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslandAction
import com.example.model.IslandItem
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExpandedIslandCard(
    item: IslandItem,
    queueCount: Int,
    queueIndex: Int,
    accent: Color,
    onPrevQueue: () -> Unit,
    onNextQueue: () -> Unit,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onTriggerAction: (IslandItem, IslandAction) -> Unit,
    onSendReply: (IslandItem, IslandAction, String) -> Boolean,
    onReplyFocusChange: (Boolean) -> Unit,
    onReplyModeChange: (Boolean) -> Unit = {},
    onReplyComplete: () -> Unit = onDismiss,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onTurnOffTorch: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        when (item) {
            is IslandItem.NotificationItem -> ExpandedNotificationContent(
                item = item,
                queueCount = queueCount,
                queueIndex = queueIndex,
                accent = accent,
                onPrevQueue = onPrevQueue,
                onNextQueue = onNextQueue,
                onDismiss = onDismiss,
                onOpenApp = onOpenApp,
                onTriggerAction = onTriggerAction,
                onSendReply = onSendReply,
                onReplyFocusChange = onReplyFocusChange,
                onReplyModeChange = onReplyModeChange,
                onReplyComplete = onReplyComplete,
            )

            is IslandItem.CallItem -> ExpandedCallContent(
                item = item,
                accent = StatusActive,
                onTriggerAction = onTriggerAction,
                onOpenApp = onOpenApp,
            )

            is IslandItem.MediaItem -> ExpandedMediaContent(
                item = item,
                accent = accent,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrev = onMediaPrev,
                onCollapse = onCollapse,
            )

            is IslandItem.BatteryItem -> ExpandedBatteryContent(
                item = item,
                accent = if (item.isLowWarning) StatusDanger else chargingColorForLevel(item.level),
                onDismiss = onDismiss,
            )

            is IslandItem.TorchItem -> ExpandedTorchContent(
                onTurnOffTorch = onTurnOffTorch,
                onDismiss = onDismiss,
            )

            is IslandItem.TimerItem -> ExpandedTimerContent(
                item = item,
                accent = accent,
                onTriggerAction = onTriggerAction,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun ExpandedNotificationContent(
    item: IslandItem.NotificationItem,
    queueCount: Int,
    queueIndex: Int,
    accent: Color,
    onPrevQueue: () -> Unit,
    onNextQueue: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onTriggerAction: (IslandItem, IslandAction) -> Unit,
    onSendReply: (IslandItem, IslandAction, String) -> Boolean,
    onReplyFocusChange: (Boolean) -> Unit,
    onReplyModeChange: (Boolean) -> Unit,
    onReplyComplete: () -> Unit,
) {
    val replyAction = item.actions.firstOrNull { it.supportsInlineReply }
    var replyText by remember(item.id) { mutableStateOf("") }
    var isReplyOpen by remember(item.id) { mutableStateOf(false) }
    var isSentSuccess by remember(item.id) { mutableStateOf(false) }
    val focusRequester = remember(item.id) { FocusRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isReplyOpen) {
        onReplyModeChange(isReplyOpen)
        if (isReplyOpen) {
            delay(140L)
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        }
    }

    val sendScale by animateFloatAsState(
        targetValue = if (replyText.isNotBlank()) 1.0f else 0.86f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "sendBtnScale",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Avatar pengirim chat (fallback ke ikon aplikasi) + badge ikon app kecil
            val mainAvatar = item.senderAvatar ?: item.appIcon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onOpenApp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (mainAvatar != null) {
                        Image(
                            bitmap = mainAvatar.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = item.appName,
                            tint = accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (item.senderAvatar != null && item.appIcon != null) {
                    Image(
                        bitmap = item.appIcon.asImageBitmap(),
                        contentDescription = item.appName,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(15.dp)
                            .clip(CircleShape)
                            .border(1.dp, IslandPureBlack, CircleShape),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName.uppercase(),
                    color = accent,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (queueCount > 1 && !isReplyOpen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPrevQueue,
                        modifier = Modifier.testTag("island_queue_prev"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Notifikasi sebelumnya",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${queueIndex + 1}/$queueCount",
                        color = TextSecondary,
                        fontFamily = SpaceGrotesk,
                        fontSize = 10.sp,
                    )
                    IconButton(
                        onClick = onNextQueue,
                        modifier = Modifier.testTag("island_queue_next"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Notifikasi berikutnya",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = {
                        if (isReplyOpen) {
                            onReplyModeChange(false)
                            isReplyOpen = false
                        }
                        onDismiss()
                    },
                    modifier = Modifier.testTag("island_dismiss_button"),
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (item.text.isNotBlank()) {
            // Gelembung pesan singkat bergaya chat
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 14.dp))
                    .background(Color(0xFF141822))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = item.text,
                    color = TextPrimary.copy(alpha = 0.88f),
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AnimatedContent(
            targetState = when {
                isSentSuccess -> 2
                replyAction != null && isReplyOpen -> 1
                else -> 0
            },
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.92f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.94f))
            },
            label = "replyAreaState",
        ) { stage ->
            when (stage) {
                2 -> {
                    // Tanda terkirim beranimasi
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(StatusActive.copy(alpha = 0.18f))
                            .border(1.dp, StatusActive.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Balasan terkirim",
                            tint = StatusActive,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Terkirim",
                            color = StatusActive,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
                1 -> {
                    // Kolom balas bergaya gelembung chat + tombol kirim beranimasi
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(Color(0xFF1A202E))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(21.dp))
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (replyText.isEmpty()) {
                                Text(
                                    text = "Ketik balasan...",
                                    color = TextSecondary.copy(alpha = 0.7f),
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                )
                            }
                            BasicTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = TextPrimary,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                ),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("island_reply_input")
                                    .onFocusChanged { onReplyFocusChange(it.isFocused) },
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .scale(sendScale)
                                .clip(CircleShape)
                                .background(if (replyText.isNotBlank()) accent else Color(0xFF283044))
                                .clickable(enabled = replyText.isNotBlank()) {
                                    val trimmed = replyText.trim()
                                    if (trimmed.isNotEmpty() && replyAction != null) {
                                        val ok = onSendReply(item, replyAction, trimmed)
                                        if (ok) {
                                            replyText = ""
                                            isSentSuccess = true
                                            scope.launch {
                                                delay(1050L)
                                                onReplyModeChange(false)
                                                onReplyComplete()
                                            }
                                        }
                                    }
                                }
                                .testTag("island_reply_send"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim balasan",
                                tint = if (replyText.isNotBlank()) IslandPureBlack else TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (replyAction != null) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(accent.copy(alpha = 0.22f))
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        isReplyOpen = true
                                    }
                                    .testTag("island_reply_toggle"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = "Balas pesan",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Balas",
                                    color = accent,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                            TextButton(
                                onClick = onOpenApp,
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = Color(0xFF1C2230),
                                    contentColor = TextPrimary,
                                ),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("island_open_button"),
                            ) {
                                Text("Buka", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        } else {
                            // Notifikasi tidak mendukung balas langsung → tombol "Buka" jelas
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(accent.copy(alpha = 0.2f))
                                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                    .clickable(onClick = onOpenApp)
                                    .testTag("island_open_button"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Buka aplikasi",
                                    tint = accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Buka",
                                    color = accent,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                            item.actions.firstOrNull()?.let { act ->
                                TextButton(
                                    onClick = { onTriggerAction(item, act) },
                                    colors = ButtonDefaults.textButtonColors(
                                        containerColor = Color(0xFF1C2230),
                                        contentColor = TextPrimary,
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp),
                                ) {
                                    Text(act.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedCallContent(
    item: IslandItem.CallItem,
    accent: Color,
    onTriggerAction: (IslandItem, IslandAction) -> Unit,
    onOpenApp: () -> Unit,
) {
    val pulse by rememberInfiniteTransition(label = "callRing").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "ringAlpha",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenApp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f * pulse)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Telepon masuk",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.statusText,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = item.callerName,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (item.actions.isNotEmpty()) {
                item.actions.take(2).forEach { act ->
                    val btnColor = if (act.isDestructive) StatusDanger else accent
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(btnColor.copy(alpha = 0.22f))
                            .clickable { onTriggerAction(item, act) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = act.label,
                            color = btnColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .clickable(onClick = onOpenApp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Buka layar telepon",
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedMediaContent(
    item: IslandItem.MediaItem,
    accent: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onCollapse: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCollapse),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                if (item.albumArt != null) {
                    Image(
                        bitmap = item.albumArt.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Cover musik",
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.artist.isNotBlank()) {
                    Text(
                        text = item.artist,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.isPlaying) {
                MiniEqualizerBars(
                    color = accent,
                    modifier = Modifier.size(width = 18.dp, height = 14.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = formatShortTimer(item.positionMs / 1000L),
                    color = TextSecondary,
                    fontFamily = SpaceGrotesk,
                    fontSize = 9.sp,
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = accent,
                    trackColor = Color(0xFF232938),
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
                Text(
                    text = if (item.durationMs > 0L) formatShortTimer(item.durationMs / 1000L) else "--:--",
                    color = TextSecondary,
                    fontFamily = SpaceGrotesk,
                    fontSize = 9.sp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrev, modifier = Modifier.testTag("media_prev_button")) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = "Sebelumnya",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .clickable(onClick = onPlayPause)
                        .testTag("media_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (item.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (item.isPlaying) "Jeda" else "Putar",
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onNext, modifier = Modifier.testTag("media_next_button")) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedBatteryContent(
    item: IslandItem.BatteryItem,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val isFull = item.isCharging && item.level >= 99
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (item.isLowWarning) Icons.Rounded.BatteryAlert
                    else Icons.Rounded.BatteryChargingFull,
                    contentDescription = "Baterai",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        item.isLowWarning -> "Baterai Lemah"
                        isFull -> "Baterai Penuh"
                        item.isCharging -> "Sedang Mengisi Daya"
                        else -> "Status Baterai"
                    },
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Text(
                    text = when {
                        item.isLowWarning -> "Segera sambungkan pengisi daya"
                        isFull -> "Pengisian selesai • 100% berkilau"
                        item.level < 20 && item.isCharging -> "Daya sangat rendah, terus mengisi"
                        else -> "Daya tersimpan saat ini"
                    },
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
            }
            Text(
                text = "${item.level}%",
                color = accent,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
        }

        LinearProgressIndicator(
            progress = { (item.level / 100f).coerceIn(0f, 1f) },
            color = accent,
            trackColor = Color(0xFF232938),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
private fun ExpandedTorchContent(
    onTurnOffTorch: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AccentAmber.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.FlashlightOn,
                contentDescription = "Senter aktif",
                tint = AccentAmber,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Senter Menyala",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Text(
                text = "Terdeteksi dari lampu kilat belakang",
                color = TextSecondary,
                fontSize = 11.sp,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(AccentAmber.copy(alpha = 0.2f))
                .clickable(onClick = onTurnOffTorch)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FlashlightOff,
                    contentDescription = "Matikan senter",
                    tint = AccentAmber,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Matikan", color = AccentAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ExpandedTimerContent(
    item: IslandItem.TimerItem,
    accent: Color,
    onTriggerAction: (IslandItem, IslandAction) -> Unit,
    onDismiss: () -> Unit,
) {
    var remainingSec by remember(item.id, item.endTimeElapsedMs) {
        mutableLongStateOf(
            ((item.endTimeElapsedMs - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
        )
    }
    LaunchedEffect(item.id, item.isRunning, item.endTimeElapsedMs) {
        while (item.isRunning && remainingSec > 0L) {
            delay(1000L)
            remainingSec =
                ((item.endTimeElapsedMs - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "Timer",
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = item.label,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatShortTimer(remainingSec),
                color = accent,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (item.actions.isNotEmpty()) {
                item.actions.take(2).forEach { act ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(Color(0xFF1E2433))
                            .clickable { onTriggerAction(item, act) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(act.label, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color(0xFF1E2433))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Tutup tampilan timer", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

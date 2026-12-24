package com.example.ui.overlay

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslandItem
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/** Latar tanpa kotak: bayangan lembut + garis cahaya yang mengalir dari arah kamera. */
@Composable
fun Modifier.islandFlow(item: IslandItem?, accent: Color): Modifier {
    val enter = remember(item?.id) { Animatable(0f) }
    LaunchedEffect(item?.id) { enter.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    val phase by rememberInfiniteTransition(label = "flow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "flowPhase",
    )
    return drawWithContent {
        // Bayangan bertepi halus agar teks terbaca di wallpaper terang
        for (i in 0..7) {
            val inset = i * 2.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f * enter.value),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(34.dp.toPx()),
            )
        }
        drawContent()
        val x = 9.dp.toPx()
        when (item) {
            is IslandItem.BatteryItem -> {
                strand(x, size.height * 0.36f, accent, enter.value, phase)
                strand(x, size.height * 0.78f, accent, enter.value, (phase + 0.5f) % 1f)
            }
            is IslandItem.CallItem -> for (i in 0..2) {
                val p = (phase + i / 3f) % 1f
                drawCircle(accent.copy(alpha = (1f - p) * 0.55f), 70.dp.toPx() * p, Offset(x, 0f), style = Stroke(1.5.dp.toPx()))
            }
            is IslandItem.MediaItem -> {
                val wave = Path().apply {
                    moveTo(x, 0f)
                    var y = 0f
                    while (y < size.height * 0.85f) {
                        y += 3f
                        lineTo(x + kotlin.math.sin(y / 14f - phase * 6.283f) * 3.dp.toPx(), y)
                    }
                }
                drawPath(wave, accent.copy(alpha = 0.8f * enter.value), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
            }
            else -> strand(x, size.height * 0.34f, accent, enter.value, phase)
        }
    }
}

/** Satu cabang: turun dari kamera lalu berbelok ke isi, dengan titik cahaya berjalan. */
private fun DrawScope.strand(x: Float, endY: Float, color: Color, enter: Float, phase: Float) {
    val bend = 10.dp.toPx()
    val path = Path().apply {
        moveTo(x, 0f)
        lineTo(x, endY - bend)
        quadraticTo(x, endY, x + bend, endY)
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val shown = Path()
    measure.getSegment(0f, measure.length * enter, shown, true)
    drawPath(shown, color.copy(alpha = 0.55f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    if (enter >= 1f) {
        val dot = measure.getPosition(measure.length * phase)
        drawCircle(color.copy(alpha = 0.25f), 5.dp.toPx(), dot)
        drawCircle(color, 2.dp.toPx(), dot)
    }
}

/** Perkiraan daya masuk ke baterai dalam watt; null bila sensor tidak memberi angka wajar. */
private fun readChargeWatt(context: Context): Float? {
    val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
    val status = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val milliVolt = status?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
    val raw = kotlin.math.abs(manager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW).toDouble())
    // Sebagian HP Samsung melapor dalam mA, lainnya µA
    val milliAmp = if (raw < 20_000) raw else raw / 1000
    val watt = (milliAmp * milliVolt / 1_000_000).toFloat()
    return watt.takeIf { it in 0.5f..40f }
}

@Composable
fun FlowBatteryContent(item: IslandItem.BatteryItem, accent: Color, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var watt by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(item.isCharging) {
        while (item.isCharging) {
            watt = readChargeWatt(context)
            delay(2000L)
        }
    }
    val count = remember { Animatable(0f) }
    LaunchedEffect(item.level) { count.animateTo(item.level.toFloat(), tween(800, easing = FastOutSlowInEasing)) }

    val status = when {
        !item.isCharging -> "Baterai lemah"
        item.level >= 99 -> "Baterai penuh"
        watt == null -> "Mengisi daya"
        watt!! >= 10f -> "Isi daya cepat"
        else -> "Isi daya biasa"
    }
    Column(
        modifier = Modifier.fillMaxSize().clickable(onClick = onDismiss).padding(start = 14.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${count.value.toInt()}", color = accent, fontSize = 38.sp, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
            Text("%", color = accent, fontSize = 18.sp, fontFamily = SpaceGrotesk, modifier = Modifier.padding(start = 2.dp, bottom = 7.dp))
        }
        Row {
            Text(status, color = TextPrimary, fontSize = 13.sp, fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold)
            val w = watt
            if (item.isCharging && w != null) {
                Text("  ±${String.format("%.1f", w)} W", color = TextSecondary, fontSize = 13.sp, fontFamily = SpaceGrotesk)
            }
        }
    }
}

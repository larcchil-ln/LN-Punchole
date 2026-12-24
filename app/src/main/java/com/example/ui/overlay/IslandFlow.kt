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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontFamily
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
import com.example.ui.theme.TextPrimary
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
        // Kabut gelap tanpa tepi, memudar sebelum batas jendela
        val half = size.width / 2f
        if (half > 1f && size.height > 1f) scale(1f, size.height / size.width, center) {
            drawCircle(
                Brush.radialGradient(
                    0f to Color.Black.copy(alpha = 0.9f * enter.value),
                    0.65f to Color.Black.copy(alpha = 0.75f * enter.value),
                    1f to Color.Transparent,
                    center = center,
                    radius = half,
                ),
                radius = half,
            )
        }
        // Garis pindai HUD
        val scanX = size.width * phase
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.9f), Color.Transparent), scanX - 40.dp.toPx(), scanX + 40.dp.toPx()),
            Offset(0f, size.height - 3.dp.toPx()),
            Offset(size.width, size.height - 3.dp.toPx()),
            1.dp.toPx(),
        )
        drawContent()
        val x = 9.dp.toPx()
        when (item) {
            is IslandItem.BatteryItem -> strand(x, size.height * 0.5f, accent, enter.value, phase)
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
    val bend = 8.dp.toPx()
    val path = Path().apply {
        moveTo(x, 0f)
        lineTo(x, endY - bend)
        lineTo(x + bend * 0.7f, endY)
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

/** Ikut penilaian sistem: penanda Samsung, atau kemampuan maksimum charger. */
private fun isFastCharger(context: Context): Boolean {
    val status = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
    if (status.getBooleanExtra("hv_charger", false)) return true
    val microAmp = status.getIntExtra("max_charging_current", 0).toDouble()
    val microVolt = status.getIntExtra("max_charging_voltage", 0).toDouble()
    return microAmp * microVolt / 1e12 >= 12.0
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
    var fast by remember { mutableStateOf(false) }
    LaunchedEffect(item.isCharging) {
        while (item.isCharging) {
            watt = readChargeWatt(context)
            fast = isFastCharger(context)
            delay(2000L)
        }
    }
    val count = remember { Animatable(0f) }
    LaunchedEffect(item.level) { count.animateTo(item.level.toFloat(), tween(800, easing = FastOutSlowInEasing)) }

    val status = when {
        !item.isCharging -> "Baterai lemah"
        item.level >= 99 -> "Baterai penuh"
        fast -> "Isi daya cepat"
        else -> "Mengisi daya"
    }
    Row(
        modifier = Modifier.fillMaxSize().clickable(onClick = onDismiss).padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            val w = watt
            val power = if (item.isCharging && w != null) " · ${String.format("%.1f", w)}W" else ""
            Text(status.uppercase() + power, color = TextPrimary, fontSize = 9.sp, letterSpacing = 1.2.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            val pulse by rememberInfiniteTransition(label = "cell").animateFloat(
                0.25f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "cellAlpha",
            )
            val goo by rememberInfiniteTransition(label = "goo").animateFloat(
                0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "gooPhase",
            )
            // Angka persen menumpang di ujung isian bar
            BoxWithConstraints(Modifier.fillMaxWidth().height(17.dp)) {
                val labelWidth = 42.dp
                val x = (maxWidth * (count.value / 100f) - labelWidth / 2).coerceIn(0.dp, (maxWidth - labelWidth).coerceAtLeast(0.dp))
                Text(
                    "${count.value.toInt()}%",
                    color = accent,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.offset(x = x).width(labelWidth),
                )
            }
            Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                val barTop = 3.dp.toPx()
                val barHeight = 8.dp.toPx()
                val cells = 18
                val gap = 2.dp.toPx()
                val cell = (size.width - gap * (cells - 1)) / cells
                val filled = (count.value / 100f * cells).toInt()
                for (i in 0 until cells) {
                    val alpha = when {
                        i < filled -> 1f
                        i == filled && item.isCharging -> pulse
                        else -> 0.15f
                    }
                    drawRect(accent.copy(alpha = alpha), Offset(i * (cell + gap), barTop), Size(cell, barHeight))
                }
                // Gumpalan lengket: lepas dari ujung isi, meregang, lalu tertarik kembali
                if (item.isCharging && goo < 0.7f && size.width > 20.dp.toPx()) {
                    val t = kotlin.math.sin(goo / 0.7f * Math.PI).toFloat()
                    val cy = barTop + barHeight / 2f
                    val r = 5.dp.toPx()
                    val start = (size.width * count.value / 100f).coerceIn(r, size.width - r)
                    val end = (start + 30.dp.toPx() * t).coerceAtMost(size.width - r)
                    val dropRadius = r * (1f - 0.3f * t)
                    val mid = (start + end) / 2f
                    val waist = r * (1f - 0.85f * t)
                    val neck = Path().apply {
                        moveTo(start, cy - r)
                        quadraticTo(mid, cy - waist, end, cy - dropRadius)
                        lineTo(end, cy + dropRadius)
                        quadraticTo(mid, cy + waist, start, cy + r)
                        close()
                    }
                    drawPath(neck, accent)
                    drawCircle(accent, r, Offset(start, cy))
                    drawCircle(accent, dropRadius, Offset(end, cy))
                }
            }
        }
    }
}

package com.example.ui.overlay

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.RingAnimationStyle
import com.example.ui.theme.IslandPureBlack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Menggambar seluruh 13 gaya animasi Compose Canvas (partikel & gradasi, tanpa video/GIF)
 * untuk bentuk Bulatan (mengelilingi punch-hole kamera) maupun Pil (mengelilingi kapsul).
 * Lubang kamera di bagian dalam SELALU bersih & hitam pekat.
 */
@Composable
fun RingEffectCanvas(
    style: RingAnimationStyle,
    primaryColor: Color,
    secondaryColor: Color,
    isActive: Boolean,
    isScreenOn: Boolean,
    isCircleMode: Boolean,
    speed: Float,
    intensity: Float,
    effectSize: Float,
    strokeWidthDp: Dp,
    padDp: Dp,
    shapeWidthDp: Dp,
    shapeHeightDp: Dp,
    shapeRadiusDp: Dp,
    audioBeatLevel: Float = 0f,
    powerSaver: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // Berhenti total saat layar mati atau tidak aktif
    if (!isScreenOn || !isActive) return

    val durationMs = (2400f / speed.coerceIn(0.4f, 2.2f)).toInt().coerceIn(700, 6000)
    val phase = rememberInfiniteTransition(label = "ringStyle_${style.id}").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringPhase",
    ).value

    val clampedIntensity = intensity.coerceIn(0.1f, 1.0f) * if (powerSaver) 0.72f else 1.0f
    val clampedSize = effectSize.coerceIn(0.6f, 1.5f)
    val beat = audioBeatLevel.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val padPx = padDp.toPx()
        val w = shapeWidthDp.toPx()
        val h = shapeHeightDp.toPx()
        val cx = padPx + w / 2f
        val cy = padPx + h / 2f
        val strokePx = strokeWidthDp.toPx().coerceAtLeast(1.2f)
        val baseR = (minOf(w, h) / 2f) + (strokePx * 0.5f)
        val scale = clampedSize

        if (isCircleMode) {
            drawStyleCircle(
                style = style,
                cx = cx,
                cy = cy,
                baseR = baseR,
                strokePx = strokePx,
                scale = scale,
                phase = phase,
                beat = beat,
                primary = primaryColor,
                secondary = secondaryColor,
                intensity = clampedIntensity,
                softLayers = !powerSaver,
            )
            // Pastikan lubang kamera selalu bersih & hitam pekat
            val lensR = (minOf(w, h) / 2f) - 0.8.dp.toPx()
            if (lensR > 1f) {
                drawCircle(color = IslandPureBlack, radius = lensR, center = Offset(cx, cy))
            }
        } else {
            val topLeft = Offset(padPx - strokePx * 0.35f, padPx - strokePx * 0.35f)
            val rectSize = Size(w + strokePx * 0.7f, h + strokePx * 0.7f)
            val cr = CornerRadius(shapeRadiusDp.toPx() + strokePx * 0.35f)
            drawStylePill(
                style = style,
                topLeft = topLeft,
                rectSize = rectSize,
                cornerRadius = cr,
                strokePx = strokePx,
                scale = scale,
                phase = phase,
                beat = beat,
                primary = primaryColor,
                secondary = secondaryColor,
                intensity = clampedIntensity,
                softLayers = !powerSaver,
            )
        }
    }
}

private fun DrawScope.drawStyleCircle(
    style: RingAnimationStyle,
    cx: Float,
    cy: Float,
    baseR: Float,
    strokePx: Float,
    scale: Float,
    phase: Float,
    beat: Float,
    primary: Color,
    secondary: Color,
    intensity: Float,
    softLayers: Boolean,
) {
    val rad = phase * 2.0 * PI
    val glowR = baseR + 10.dp.toPx() * scale
    if (softLayers) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.32f * intensity),
                    secondary.copy(alpha = 0.12f * intensity),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = glowR,
            ),
            radius = glowR,
            center = Offset(cx, cy),
        )
    }

    when (style) {
        RingAnimationStyle.FIRE -> {
            // Lidah api menyala & bara api mengelilingi kamera
            val tongues = if (softLayers) 14 else 8
            drawCircle(
                color = primary.copy(alpha = 0.85f * intensity),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx),
            )
            for (i in 0 until tongues) {
                val a = (i * (2.0 * PI / tongues)) + rad * 0.65
                val flick = (sin(rad * 3.0 + i * 1.9).toFloat() * 0.5f + 0.5f)
                val len = (3.5f + flick * 6.5f).dp.toPx() * scale
                val sx = cx + ((baseR + 0.5f) * cos(a)).toFloat()
                val sy = cy + ((baseR + 0.5f) * sin(a)).toFloat()
                val ex = cx + ((baseR + len) * cos(a)).toFloat()
                val ey = cy + ((baseR + len) * sin(a)).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(secondary.copy(alpha = 0.95f * intensity), primary.copy(alpha = 0.0f)),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                    ),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = (2.4f + flick * 1.2f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // Percikan bara
            for (j in 0 until 6) {
                val drift = (phase + j / 6f) % 1f
                val ang = j * 1.05 + drift * 0.9
                val dist = baseR + (2f + drift * 10f).dp.toPx() * scale
                drawCircle(
                    color = secondary.copy(alpha = (1f - drift) * 0.85f * intensity),
                    radius = (1.3f * (1f - drift * 0.5f)).dp.toPx(),
                    center = Offset(cx + (dist * cos(ang)).toFloat(), cy + (dist * sin(ang)).toFloat()),
                )
            }
        }

        RingAnimationStyle.OCEAN -> {
            // Gelombang lautan berlapis & buih halus
            val r1 = baseR + sin(rad).toFloat() * 1.4.dp.toPx() * scale
            val r2 = baseR + 2.4.dp.toPx() * scale + cos(rad * 1.5).toFloat() * 1.6.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(listOf(primary, secondary, primary), Offset(cx, cy)),
                startAngle = phase * 360f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(cx - r1, cy - r1),
                size = Size(r1 * 2f, r1 * 2f),
                style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round),
                alpha = 0.92f * intensity,
            )
            drawArc(
                color = secondary.copy(alpha = 0.55f * intensity),
                startAngle = -phase * 240f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(cx - r2, cy - r2),
                size = Size(r2 * 2f, r2 * 2f),
                style = Stroke(width = strokePx * 0.65f, cap = StrokeCap.Round),
            )
            for (i in 0 until 5) {
                val a = rad + i * (2.0 * PI / 5.0)
                val pr = r2 + 1.5.dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f * intensity),
                    radius = 1.1.dp.toPx(),
                    center = Offset(cx + (pr * cos(a)).toFloat(), cy + (pr * sin(a)).toFloat()),
                )
            }
        }

        RingAnimationStyle.SUN -> {
            // Korona matahari & sinar berputar hangat
            drawCircle(
                brush = Brush.sweepGradient(listOf(primary, secondary, primary), Offset(cx, cy)),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 1.2f),
                alpha = intensity,
            )
            val rays = if (softLayers) 12 else 8
            for (i in 0 until rays) {
                val a = rad * 0.5 + i * (2.0 * PI / rays)
                val pulse = sin(rad * 2.0 + i).toFloat() * 0.35f + 0.65f
                val rIn = baseR + 1.dp.toPx()
                val rOut = baseR + (4.5f + 4.5f * pulse).dp.toPx() * scale
                drawLine(
                    color = secondary.copy(alpha = 0.78f * pulse * intensity),
                    start = Offset(cx + (rIn * cos(a)).toFloat(), cy + (rIn * sin(a)).toFloat()),
                    end = Offset(cx + (rOut * cos(a)).toFloat(), cy + (rOut * sin(a)).toFloat()),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        RingAnimationStyle.WAVE -> {
            // Riak gelombang sonar ganda mulus
            val waves = if (softLayers) listOf(phase, (phase + 0.5f) % 1f) else listOf(phase)
            waves.forEach { wPhase ->
                val r = baseR + wPhase * 11.dp.toPx() * scale
                val alpha = (1f - wPhase).coerceIn(0f, 1f) * 0.9f * intensity
                drawCircle(
                    color = (if (wPhase < 0.5f) primary else secondary).copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = (strokePx * (1.1f - 0.5f * wPhase)).coerceAtLeast(1f)),
                )
            }
            drawCircle(
                color = primary.copy(alpha = 0.8f * intensity),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 0.8f),
            )
        }

        RingAnimationStyle.LIGHTNING -> {
            // Busur petir listrik patah-patah di sekeliling kamera
            val segments = 16
            val path = Path()
            val jitterPhase = (phase * 14f).toInt()
            for (i in 0..segments) {
                val a = i * (2.0 * PI / segments) + rad * 0.25
                val pseudo = sin((i * 12.9898 + jitterPhase * 78.233)).toFloat()
                val jag = (abs(pseudo) * 4.5f).dp.toPx() * scale
                val r = baseR + jag
                val px = cx + (r * cos(a)).toFloat()
                val py = cy + (r * sin(a)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, color = secondary.copy(alpha = 0.55f * intensity), style = Stroke(width = strokePx * 1.6f))
            drawPath(path, color = Color.White.copy(alpha = 0.92f * intensity), style = Stroke(width = strokePx * 0.7f))
        }

        RingAnimationStyle.GALAXY -> {
            // Galaksi spiral & debu bintang
            rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(primary, secondary, Color.Transparent, primary), Offset(cx, cy)),
                    startAngle = 0f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR, cy - baseR),
                    size = Size(baseR * 2f, baseR * 2f),
                    style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round),
                    alpha = 0.9f * intensity,
                )
            }
            val stars = if (softLayers) 10 else 6
            for (i in 0 until stars) {
                val a = rad * (if (i % 2 == 0) 0.9 else -0.6) + i * (2.0 * PI / stars)
                val dist = baseR + (2.5f + (i % 3) * 2.8f).dp.toPx() * scale
                val twinkle = sin(rad * 3.0 + i * 2.1).toFloat() * 0.45f + 0.55f
                drawCircle(
                    color = (if (i % 2 == 0) Color.White else secondary).copy(alpha = twinkle * intensity),
                    radius = (1.1f + 0.8f * twinkle).dp.toPx(),
                    center = Offset(cx + (dist * cos(a)).toFloat(), cy + (dist * sin(a)).toFloat()),
                )
            }
        }

        RingAnimationStyle.SNOW -> {
            // Butiran salju lembut mengitari & melayang
            drawCircle(
                color = secondary.copy(alpha = 0.55f * intensity),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 0.8f),
            )
            val flakes = if (softLayers) 10 else 6
            for (i in 0 until flakes) {
                val a = rad * 0.45 + i * (2.0 * PI / flakes)
                val drift = sin(rad * 2.0 + i * 1.3).toFloat() * 2.8.dp.toPx()
                val dist = baseR + 4.dp.toPx() * scale + drift
                val fx = cx + (dist * cos(a)).toFloat()
                val fy = cy + (dist * sin(a)).toFloat()
                drawCircle(
                    color = primary.copy(alpha = 0.9f * intensity),
                    radius = (1.3f + (i % 2) * 0.6f).dp.toPx(),
                    center = Offset(fx, fy),
                )
            }
        }

        RingAnimationStyle.SAKURA -> {
            // Kelopak sakura lembut merah muda berputar perlahan
            drawCircle(
                color = secondary.copy(alpha = 0.6f * intensity),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 0.9f),
            )
            val petals = if (softLayers) 8 else 5
            for (i in 0 until petals) {
                val a = rad * 0.55 + i * (2.0 * PI / petals)
                val dist = baseR + 4.5.dp.toPx() * scale + sin(rad * 2.0 + i).toFloat() * 2.dp.toPx()
                val px = cx + (dist * cos(a)).toFloat()
                val py = cy + (dist * sin(a)).toFloat()
                rotate(degrees = (phase * 180f + i * 45f), pivot = Offset(px, py)) {
                    drawOval(
                        color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.9f * intensity),
                        topLeft = Offset(px - 2.6.dp.toPx(), py - 1.4.dp.toPx()),
                        size = Size(5.2.dp.toPx(), 2.8.dp.toPx()),
                    )
                }
            }
        }

        RingAnimationStyle.AURORA -> {
            // Pita aurora gradasi lembut berputar
            val sweep = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.0f to primary,
                    0.35f to secondary,
                    0.7f to primary.copy(alpha = 0.45f),
                    1.0f to primary,
                ),
                center = Offset(cx, cy),
            )
            rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = sweep,
                    radius = baseR,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokePx * 1.25f),
                    alpha = intensity,
                )
            }
        }

        RingAnimationStyle.PLASMA -> {
            // Cincin plasma neon kontras ganda + titik simpul listrik
            rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = primary.copy(alpha = 0.95f * intensity),
                    startAngle = 0f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR, cy - baseR),
                    size = Size(baseR * 2f, baseR * 2f),
                    style = Stroke(width = strokePx * 1.25f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = secondary.copy(alpha = 0.95f * intensity),
                    startAngle = 180f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR, cy - baseR),
                    size = Size(baseR * 2f, baseR * 2f),
                    style = Stroke(width = strokePx * 1.25f, cap = StrokeCap.Round),
                )
            }
            for (i in 0 until 4) {
                val a = -rad * 1.2 + i * (PI / 2.0)
                val r = baseR + 2.5.dp.toPx() * scale
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f * intensity),
                    radius = 1.4.dp.toPx(),
                    center = Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat()),
                )
            }
        }

        RingAnimationStyle.COMET -> {
            // Komet terang menyapu dengan ekor memudar
            drawCircle(
                color = secondary.copy(alpha = 0.2f * intensity),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 0.7f),
            )
            val startDeg = phase * 360f
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, secondary.copy(alpha = 0.35f), primary),
                    center = Offset(cx, cy),
                ),
                startAngle = startDeg,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(cx - baseR, cy - baseR),
                size = Size(baseR * 2f, baseR * 2f),
                style = Stroke(width = strokePx * 1.35f, cap = StrokeCap.Round),
                alpha = intensity,
            )
            val headRad = (startDeg + 120f) * (PI / 180.0)
            drawCircle(
                color = Color.White.copy(alpha = 0.95f * intensity),
                radius = (strokePx * 0.85f).coerceAtLeast(2.dp.toPx()),
                center = Offset(cx + (baseR * cos(headRad)).toFloat(), cy + (baseR * sin(headRad)).toFloat()),
            )
        }

        RingAnimationStyle.EQUALIZER -> {
            // Bar spektrum radial menari mengikuti audio / simulasi irama
            val bars = if (softLayers) 16 else 10
            for (i in 0 until bars) {
                val a = i * (2.0 * PI / bars)
                val sim = abs(sin(rad * 2.5 + i * 0.8)).toFloat()
                val amp = if (beat > 0.05f) (beat * 0.75f + sim * 0.25f) else sim
                val len = (2.2f + amp * 7.5f).dp.toPx() * scale
                val sx = cx + ((baseR + 0.5f) * cos(a)).toFloat()
                val sy = cy + ((baseR + 0.5f) * sin(a)).toFloat()
                val ex = cx + ((baseR + len) * cos(a)).toFloat()
                val ey = cy + ((baseR + len) * sin(a)).toFloat()
                drawLine(
                    color = (if (i % 2 == 0) primary else secondary).copy(alpha = (0.65f + 0.35f * amp) * intensity),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        RingAnimationStyle.HEARTBEAT -> {
            // Detak jantung ritmis (lub-dub ganda)
            val doubleBeat = when {
                phase < 0.14f -> sin((phase / 0.14f) * PI).toFloat()
                phase in 0.22f..0.34f -> sin(((phase - 0.22f) / 0.12f) * PI).toFloat() * 0.72f
                else -> 0f
            }
            val r = baseR + doubleBeat * 3.8.dp.toPx() * scale
            drawCircle(
                color = primary.copy(alpha = (0.45f + 0.55f * doubleBeat) * intensity),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = (strokePx + doubleBeat * 1.6.dp.toPx())),
            )
            if (doubleBeat > 0.2f && softLayers) {
                drawCircle(
                    color = secondary.copy(alpha = doubleBeat * 0.5f * intensity),
                    radius = r + 3.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
        }
    }
}

private fun DrawScope.drawStylePill(
    style: RingAnimationStyle,
    topLeft: Offset,
    rectSize: Size,
    cornerRadius: CornerRadius,
    strokePx: Float,
    scale: Float,
    phase: Float,
    beat: Float,
    primary: Color,
    secondary: Color,
    intensity: Float,
    softLayers: Boolean,
) {
    val cx = topLeft.x + rectSize.width / 2f
    val cy = topLeft.y + rectSize.height / 2f
    val pulse = sin(phase * 2.0 * PI).toFloat() * 0.5f + 0.5f
    val amp = if (beat > 0.05f) beat else pulse

    val brush = when (style) {
        RingAnimationStyle.FIRE -> Brush.horizontalGradient(
            listOf(primary, secondary, primary),
            startX = topLeft.x + (phase * rectSize.width * 0.4f),
            endX = topLeft.x + rectSize.width,
        )
        RingAnimationStyle.COMET, RingAnimationStyle.PLASMA, RingAnimationStyle.GALAXY ->
            Brush.sweepGradient(listOf(primary, secondary, Color.Transparent, primary), Offset(cx, cy))
        else -> Brush.linearGradient(
            colors = listOf(primary, secondary, primary),
            start = Offset(topLeft.x + rectSize.width * phase * 0.5f, topLeft.y),
            end = Offset(topLeft.x + rectSize.width, topLeft.y + rectSize.height),
        )
    }

    if (softLayers) {
        val expand = (2.5f + amp * 3.5f).dp.toPx() * scale
        drawRoundRect(
            brush = brush,
            topLeft = Offset(topLeft.x - expand / 2f, topLeft.y - expand / 2f),
            size = Size(rectSize.width + expand, rectSize.height + expand),
            cornerRadius = CornerRadius(cornerRadius.x + expand / 2f),
            alpha = (0.28f + 0.25f * amp) * intensity,
            style = Stroke(width = strokePx * 2.0f),
        )
    }

    drawRoundRect(
        brush = brush,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = cornerRadius,
        alpha = (0.7f + 0.3f * amp) * intensity,
        style = Stroke(width = strokePx * 1.1f),
    )

    // Aksen partikel halus untuk gaya tertentu pada mode Pil
    if (style in listOf(RingAnimationStyle.SNOW, RingAnimationStyle.SAKURA, RingAnimationStyle.GALAXY, RingAnimationStyle.FIRE)) {
        val count = if (softLayers) 6 else 4
        for (i in 0 until count) {
            val t = (phase + i.toFloat() / count) % 1f
            val px = topLeft.x + rectSize.width * t
            val py = if (i % 2 == 0) topLeft.y - 1.5.dp.toPx() else topLeft.y + rectSize.height + 1.5.dp.toPx()
            drawCircle(
                color = (if (i % 2 == 0) primary else secondary).copy(alpha = (0.5f + 0.5f * amp) * intensity),
                radius = (1.3f * scale).dp.toPx(),
                center = Offset(px, py),
            )
        }
    }
}

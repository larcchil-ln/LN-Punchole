package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IdleShapeMode
import com.example.data.IslandSettings
import com.example.data.LiveMode
import com.example.data.RingAnimationStyle
import com.example.ui.PreviewSampleType
import com.example.ui.components.FeatureSwitchRow
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionTitle
import com.example.ui.overlay.RingEffectCanvas
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

private enum class StyleEventTarget(
    val label: String,
    val sample: PreviewSampleType,
) {
    NOTIFICATION("Notifikasi", PreviewSampleType.NOTIFICATION),
    CALL("Telepon", PreviewSampleType.CALL),
    MUSIC("Musik", PreviewSampleType.MEDIA),
    CHARGING("Cas", PreviewSampleType.BATTERY),
}

/**
 * Kartu Mode Hidup + 3 sakelar opsional pada mode default "Hanya saat ada notifikasi".
 */
@Composable
fun LiveModeCard(
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val accent = settings.accentColor
    ObsidianCard {
        SectionTitle(
            title = "Mode Hidup Animasi",
            subtitle = "Animasi selalu berhenti total saat layar mati.",
        )
        Spacer(modifier = Modifier.height(8.dp))

        LiveMode.entries.forEach { mode ->
            val selected = mode == settings.liveMode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { onUpdateSettings { it.copy(liveMode = mode) } }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("live_mode_${mode.id}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { onUpdateSettings { it.copy(liveMode = mode) } },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = accent,
                        unselectedColor = TextSecondary,
                    ),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) accent else TextPrimary,
                    )
                    Text(
                        text = mode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        AnimatedVisibility(visible = settings.liveMode == LiveMode.ONLY_NOTIFICATION) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f), modifier = Modifier.padding(bottom = 6.dp))
                Text(
                    text = "Sakelar Tambahan (default mati):",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Hidup saat Musik diputar",
                    subtitle = "Animasi aktif terus selama lagu berjalan.",
                    checked = settings.liveMusicInNotifMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(liveMusicInNotifMode = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Hidup saat Mengisi Daya",
                    subtitle = "Animasi aktif selama charger terpasang.",
                    checked = settings.liveChargingInNotifMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(liveChargingInNotifMode = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.Timer,
                    title = "Hidup saat Timer berjalan",
                    subtitle = "Animasi aktif mengikuti hitung mundur timer.",
                    checked = settings.liveTimerInNotifMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(liveTimerInNotifMode = v) } },
                    accent = accent,
                )
            }
        }
    }
}

/**
 * Kartu pemilih 13 Gaya Animasi Canvas + gaya terpisah untuk Notifikasi, Telepon, Musik & Cas
 * + slider kecepatan, intensitas, ukuran efek, durasi + pratinjau langsung & tombol uji.
 */
@Composable
fun CanvasAnimationStudioCard(
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onTestSample: (PreviewSampleType) -> Unit,
) {
    val accent = settings.accentColor
    var target by remember { mutableStateOf(StyleEventTarget.NOTIFICATION) }
    val activeStyle = when (target) {
        StyleEventTarget.NOTIFICATION -> settings.notifAnimStyle
        StyleEventTarget.CALL -> settings.callAnimStyle
        StyleEventTarget.MUSIC -> settings.musicAnimStyle
        StyleEventTarget.CHARGING -> settings.chargingAnimStyle
    }
    val isCircle = settings.idleShapeMode == IdleShapeMode.CIRCLE

    ObsidianCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Animasi Bulatan & Pil (13 Gaya)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Digambar langsung dengan Compose Canvas, tanpa video/GIF.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Button(
                onClick = { onTestSample(target.sample) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF090B10)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("test_style_effect_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Uji", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab kejadian terpisah: Notifikasi, Telepon, Musik, Cas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StyleEventTarget.entries.forEach { t ->
                val sel = t == target
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) accent else SurfaceElevated)
                        .clickable { target = t }
                        .testTag("style_event_${t.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = t.label,
                        color = if (sel) Color(0xFF090B10) else TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Carousel 13 gaya animasi dengan pratinjau hidup
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(RingAnimationStyle.entries, key = { it.id }) { style ->
                val selected = style == activeStyle
                Column(
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) style.defaultPrimary.copy(alpha = 0.14f) else SurfaceElevated)
                        .border(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) style.defaultPrimary else OutlineSubtle,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clickable {
                            onUpdateSettings { s ->
                                when (target) {
                                    StyleEventTarget.NOTIFICATION -> s.copy(notifAnimStyle = style)
                                    StyleEventTarget.CALL -> s.copy(callAnimStyle = style)
                                    StyleEventTarget.MUSIC -> s.copy(musicAnimStyle = style)
                                    StyleEventTarget.CHARGING -> s.copy(chargingAnimStyle = style)
                                }
                            }
                        }
                        .padding(8.dp)
                        .testTag("anim_style_${style.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF06080E)),
                        contentAlignment = Alignment.Center,
                    ) {
                        RingEffectCanvas(
                            style = style,
                            primaryColor = style.defaultPrimary,
                            secondaryColor = style.defaultSecondary,
                            isActive = true,
                            isScreenOn = true,
                            isCircleMode = isCircle,
                            speed = settings.effectSpeed,
                            intensity = settings.glowIntensity,
                            effectSize = settings.effectSize.coerceAtMost(1.1f),
                            strokeWidthDp = 2.2.dp,
                            padDp = if (isCircle) 16.dp else 6.dp,
                            shapeWidthDp = if (isCircle) 24.dp else 44.dp,
                            shapeHeightDp = if (isCircle) 24.dp else 20.dp,
                            shapeRadiusDp = 12.dp,
                            powerSaver = false,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = style.label,
                        color = if (selected) style.defaultPrimary else TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 12.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 4.dp))

        // Slider Kecepatan, Intensitas, Ukuran Efek, dan Durasi
        LabeledSlider(
            label = "Kecepatan Efek",
            value = settings.effectSpeed,
            valueRange = 0.5f..2.0f,
            unit = "x",
            accent = accent,
            testTag = "slider_effect_speed",
            formatValue = { String.format(Locale.US, "%.1fx", it) },
            onValueChange = { v -> onUpdateSettings { it.copy(effectSpeed = v) } },
        )
        LabeledSlider(
            label = "Intensitas Cahaya",
            value = settings.glowIntensity,
            valueRange = 0.1f..1.0f,
            unit = "%",
            accent = accent,
            testTag = "slider_glow_intensity",
            formatValue = { "${(it * 100).roundToInt()}%" },
            onValueChange = { v -> onUpdateSettings { it.copy(glowIntensity = v) } },
        )
        LabeledSlider(
            label = "Ukuran Efek",
            value = settings.effectSize,
            valueRange = 0.6f..1.5f,
            unit = "x",
            accent = accent,
            testTag = "slider_effect_size",
            formatValue = { String.format(Locale.US, "%.1fx", it) },
            onValueChange = { v -> onUpdateSettings { it.copy(effectSize = v) } },
        )
        LabeledSlider(
            label = "Durasi Efek & Kartu",
            value = settings.effectDurationSec,
            valueRange = 2.0f..12.0f,
            unit = "dtk",
            accent = accent,
            testTag = "slider_effect_duration",
            formatValue = { String.format(Locale.US, "%.1f dtk", it) },
            onValueChange = { v -> onUpdateSettings { it.copy(effectDurationSec = v) } },
        )
    }
}

package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IdleShapeMode
import com.example.data.IslandSettings
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.ui.PreviewSampleType
import com.example.ui.components.GalaxyM11LivePreview
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionTitle
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LayoutStudioScreen(
    settings: IslandSettings,
    previewMode: IslandSizeMode,
    previewSample: PreviewSampleType,
    sampleItem: IslandItem,
    onModeChange: (IslandSizeMode) -> Unit,
    onSampleChange: (PreviewSampleType) -> Unit,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onResetM11: () -> Unit,
) {
    val accent = settings.accentColor
    val isCircle = settings.idleShapeMode == IdleShapeMode.CIRCLE

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kalibrasi Tata Letak",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Diterapkan langsung tanpa restart di kamera kiri atas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                OutlinedButton(
                    onClick = onResetM11,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("reset_m11_button"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("M11", fontSize = 11.sp, color = TextPrimary)
                }
            }
        }

        // Pratinjau langsung
        item {
            GalaxyM11LivePreview(
                settings = settings,
                previewMode = previewMode,
                sampleItem = sampleItem,
                onModeToggle = {
                    val next = when (previewMode) {
                        IslandSizeMode.IDLE -> IslandSizeMode.COMPACT
                        IslandSizeMode.COMPACT -> IslandSizeMode.EXPANDED
                        IslandSizeMode.EXPANDED -> IslandSizeMode.IDLE
                    }
                    onModeChange(next)
                },
            )
        }

        // Pemilih Bentuk Kondisi Diam: Bulatan (default) vs Pil
        item {
            ObsidianCard {
                SectionTitle(
                    title = "Bentuk Kondisi Diam",
                    subtitle = "Pilih Bulatan agar jam & ikon status bar tetap bebas.",
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IdleShapeMode.entries.forEach { shapeMode ->
                        val selected = shapeMode == settings.idleShapeMode
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) accent.copy(alpha = 0.16f) else SurfaceElevated)
                                .border(
                                    width = if (selected) 1.6.dp else 1.dp,
                                    color = if (selected) accent else OutlineSubtle,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable { onUpdateSettings { it.copy(idleShapeMode = shapeMode) } }
                                .padding(12.dp)
                                .testTag("idle_shape_${shapeMode.id}"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (shapeMode == IdleShapeMode.CIRCLE)
                                        Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.RoundedCorner,
                                    contentDescription = null,
                                    tint = if (selected) accent else TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = shapeMode.label,
                                    color = if (selected) accent else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = shapeMode.subtitle,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                            )
                        }
                    }
                }
            }
        }

        // Pemilih ukuran (Diam, Ringkas, Penuh)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    IslandSizeMode.IDLE to "Diam",
                    IslandSizeMode.COMPACT to "Ringkas",
                    IslandSizeMode.EXPANDED to "Penuh",
                ).forEach { (mode, label) ->
                    val selected = mode == previewMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent else SurfaceElevated)
                            .border(1.dp, if (selected) accent else OutlineSubtle, RoundedCornerShape(14.dp))
                            .clickable { onModeChange(mode) }
                            .testTag("preview_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color(0xFF090B10) else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        // Pemilih contoh konten
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PreviewSampleType.entries) { sample ->
                    val selected = sample == previewSample
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.2f) else SurfaceElevated)
                            .border(1.dp, if (selected) accent else OutlineSubtle, RoundedCornerShape(14.dp))
                            .clickable { onSampleChange(sample) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = sample.label,
                            color = if (selected) accent else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Slider terpisah sesuai bentuk aktif (Bulatan atau Pil)
        item {
            ObsidianCard {
                if (isCircle) {
                    SectionTitle(
                        title = "Slider Bulatan Kamera",
                        subtitle = "Atur cincin hanya membungkus punch-hole tanpa menyentuh jam.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Posisi X (Bulatan)",
                        value = settings.circlePosXDp,
                        valueRange = 0f..40f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_circle_x",
                        onValueChange = { v -> onUpdateSettings { it.copy(circlePosXDp = v) } },
                    )
                    LabeledSlider(
                        label = "Posisi Y (Bulatan)",
                        value = settings.circlePosYDp,
                        valueRange = 0f..28f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_circle_y",
                        onValueChange = { v -> onUpdateSettings { it.copy(circlePosYDp = v) } },
                    )
                    LabeledSlider(
                        label = "Diameter Bulatan",
                        value = settings.circleDiameterDp,
                        valueRange = 18f..44f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_circle_diameter",
                        onValueChange = { v -> onUpdateSettings { it.copy(circleDiameterDp = v) } },
                    )
                    LabeledSlider(
                        label = "Tebal Cincin",
                        value = settings.circleStrokeWidthDp,
                        valueRange = 1.2f..5.5f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_circle_stroke",
                        formatValue = { String.format(Locale.US, "%.1f dp", it) },
                        onValueChange = { v -> onUpdateSettings { it.copy(circleStrokeWidthDp = v) } },
                    )
                } else {
                    SectionTitle(
                        title = "Slider Mode Pil",
                        subtitle = "Pastikan tepi kanan pil menutupi seluruh angka jam sistem.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Posisi X (Pil)",
                        value = settings.posXDp,
                        valueRange = 0f..40f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_pos_x",
                        onValueChange = { v -> onUpdateSettings { it.copy(posXDp = v) } },
                    )
                    LabeledSlider(
                        label = "Posisi Y (Pil)",
                        value = settings.posYDp,
                        valueRange = 0f..28f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_pos_y",
                        onValueChange = { v -> onUpdateSettings { it.copy(posYDp = v) } },
                    )
                    LabeledSlider(
                        label = "Lebar Diam (area kamera)",
                        value = settings.idleWidthDp,
                        valueRange = 18f..48f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_idle_width",
                        onValueChange = { v -> onUpdateSettings { it.copy(idleWidthDp = v) } },
                    )
                    LabeledSlider(
                        label = "Tinggi Pil / Status Bar",
                        value = settings.heightDp,
                        valueRange = 20f..40f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_height",
                        onValueChange = { v -> onUpdateSettings { it.copy(heightDp = v) } },
                    )
                    LabeledSlider(
                        label = "Radius Sudut (kartu penuh)",
                        value = settings.cornerRadiusDp,
                        valueRange = 10f..32f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_radius",
                        onValueChange = { v -> onUpdateSettings { it.copy(cornerRadiusDp = v) } },
                    )
                    LabeledSlider(
                        label = "Lebar Area Jam",
                        value = settings.clockAreaWidthDp,
                        valueRange = 64f..140f,
                        unit = "dp",
                        accent = accent,
                        testTag = "slider_clock_width",
                        onValueChange = { v -> onUpdateSettings { it.copy(clockAreaWidthDp = v) } },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
internal fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    unit: String,
    accent: Color,
    testTag: String,
    formatValue: ((Float) -> String)? = null,
    onValueChange: (Float) -> Unit,
) {
    val display = formatValue?.invoke(value) ?: "${value.roundToInt()} $unit"
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = display,
                    color = accent,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SurfaceElevated,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

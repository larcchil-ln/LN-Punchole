package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuraPattern
import com.example.data.IslandSettings
import com.example.data.IslandThemePreset
import com.example.data.PriorityAuraRule
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionTitle
import com.example.ui.theme.IslandPureBlack
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pemilih 5 Tema Premium dengan pratinjau langsung cincin cahaya & kapsul pada tiap kartu.
 */
@Composable
fun ThemePresetCarousel(
    settings: IslandSettings,
    onSelectTheme: (IslandThemePreset) -> Unit,
) {
    ObsidianCard {
        SectionTitle(
            title = "Tema Premium",
            subtitle = "Aktif: ${settings.themePreset.label} — ${settings.themePreset.subtitle}",
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(IslandThemePreset.entries, key = { it.id }) { preset ->
                val selected = preset.id == settings.themeId
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(preset.surfaceTint, Color(0xFF0A0D14))
                            )
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            brush = Brush.linearGradient(
                                if (selected) listOf(preset.primary, preset.secondary)
                                else listOf(OutlineSubtle, OutlineSubtle.copy(alpha = 0.4f))
                            ),
                            shape = cardShape,
                        )
                        .clickable { onSelectTheme(preset) }
                        .padding(12.dp)
                        .testTag("theme_card_${preset.id}"),
                ) {
                    // Pratinjau mini cincin kamera & pil untuk tiap tema
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF06080E)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val cx = 20.dp.toPx()
                            val cy = size.height / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(preset.primary.copy(alpha = 0.55f), Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = 18.dp.toPx(),
                                ),
                                radius = 18.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .width(78.dp)
                                .height(20.dp)
                                .clip(CircleShape)
                                .background(IslandPureBlack.copy(alpha = preset.islandBgAlpha))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(preset.primary, preset.secondary)),
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF05070B))
                                    .border(1.dp, preset.primary.copy(alpha = 0.9f), CircleShape),
                            )
                            Text(
                                text = "09:41",
                                color = TextPrimary,
                                fontFamily = SpaceGrotesk,
                                fontSize = 8.sp,
                                modifier = Modifier.padding(start = 20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = preset.label,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(preset.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Aktif",
                                    tint = Color(0xFF090B10),
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = preset.subtitle,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Kartu editor "Aura Prioritas" untuk memberi warna & pola cincin khusus bagi kontak atau aplikasi favorit.
 */
@Composable
fun PriorityAuraCard(
    settings: IslandSettings,
    onAddRule: (PriorityAuraRule) -> Unit,
    onRemoveRule: (String) -> Unit,
) {
    val accent = settings.accentColor
    var showAddDialog by remember { mutableStateOf(false) }

    ObsidianCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aura Prioritas",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Warna & pola khusus untuk kontak atau aplikasi favorit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF090B10)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("add_priority_aura_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Tambah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (settings.priorityRules.isEmpty()) {
            Text(
                text = "Belum ada aturan Aura Prioritas. Ketuk Tambah untuk menandai kontak atau aplikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.priorityRules.forEach { rule ->
                    val ruleColor = Color(rule.colorArgb)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, ruleColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Canvas(modifier = Modifier.size(26.dp)) {
                            drawCircle(
                                color = ruleColor.copy(alpha = 0.25f),
                                radius = size.minDimension / 2f,
                            )
                            drawCircle(
                                color = ruleColor,
                                radius = size.minDimension / 2f - 2.dp.toPx(),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                            drawCircle(
                                color = IslandPureBlack,
                                radius = size.minDimension / 4f,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = "Cocok: \"${rule.matchKeyword}\" • Pola ${rule.pattern.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onRemoveRule(rule.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus aturan",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddPriorityAuraDialog(
            accent = accent,
            onDismiss = { showAddDialog = false },
            onSave = { rule ->
                onAddRule(rule)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddPriorityAuraDialog(
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (PriorityAuraRule) -> Unit,
) {
    val swatches = listOf(
        0xFFFF6B9DL,
        0xFF2CE59BL,
        0xFF29D4FFL,
        0xFFF5C469L,
        0xFFA07BFFL,
        0xFFFF6B6BL,
    )
    var label by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(swatches.first()) }
    var selectedPattern by remember { mutableStateOf(AuraPattern.PULSE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tambah Aura Prioritas", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (misal: Ayah / Kerja)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Kata kunci nama / aplikasi") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    swatches.forEach { argb ->
                        val c = Color(argb)
                        val isSel = argb == selectedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (isSel) 2.5.dp else 0.dp, TextPrimary, CircleShape)
                                .clickable { selectedColor = argb },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AuraPattern.entries.forEach { pat ->
                        val isSel = pat == selectedPattern
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) accent else SurfaceElevated)
                                .clickable { selectedPattern = pat },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = pat.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color(0xFF090B10) else TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val kw = keyword.trim()
                    if (kw.isNotEmpty()) {
                        onSave(
                            PriorityAuraRule(
                                id = "aura_${System.currentTimeMillis()}",
                                label = label.trim().ifBlank { kw },
                                matchKeyword = kw,
                                colorArgb = selectedColor,
                                pattern = selectedPattern,
                            )
                        )
                    }
                },
            ) {
                Text("Simpan", color = accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextSecondary)
            }
        },
    )
}

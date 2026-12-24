package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppFilterMode
import com.example.data.AppStyleOverride
import com.example.data.HapticPattern
import com.example.data.IslandSettings
import com.example.data.RingAnimationStyle
import com.example.model.AppInfoEntry
import com.example.service.BitmapUtils
import com.example.ui.components.ObsidianCard
import com.example.ui.overlay.RingEffectCanvas
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AppsAndPopupScreen(
    settings: IslandSettings,
    installedApps: List<AppInfoEntry>,
    isLoadingApps: Boolean,
    onTogglePackage: (String) -> Unit,
    onFilterModeChange: (AppFilterMode) -> Unit,
    onOpenAppNotificationSettings: (String) -> Unit,
    onSaveAppOverride: (AppStyleOverride) -> Unit,
    onRemoveAppOverride: (String) -> Unit,
    onTestHaptic: (HapticPattern) -> Unit,
) {
    val accent = settings.accentColor
    var query by remember { mutableStateOf("") }
    var guideExpanded by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<AppInfoEntry?>(null) }

    val filteredApps by remember(installedApps, query) {
        derivedStateOf {
            val q = query.trim().lowercase()
            if (q.isEmpty()) installedApps
            else installedApps.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Aplikasi & Ciri Khas",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
            Text(
                text = "Atur izin tampil, pop-up bawaan, serta gaya, warna & pola getar per aplikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // Panduan mematikan pop-up bawaan per aplikasi tanpa mematikan notifikasinya
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { guideExpanded = !guideExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Matikan Pop-Up Bawaan (Bukan Notifikasi)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Cegah notifikasi melayang ganda di layar Samsung.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Icon(
                        imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary,
                    )
                }

                AnimatedVisibility(visible = guideExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GuideBullet("1. Ketuk 'Pop-Up' pada aplikasi di bawah.")
                        GuideBullet("2. Pilih kategori notifikasi (misal: Notifikasi Pesan / Chat).")
                        GuideBullet("3. Biarkan 'Izinkan notifikasi' tetap AKTIF agar LN Island tetap membaca.")
                        GuideBullet("4. Matikan opsi 'Tampilkan sebagai pop-up' (Pop up on screen).")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceElevated)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Notifikasi asli tidak dihapus dari panel sistem kecuali diaktifkan di tab Setelan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Mode filter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppFilterMode.entries.forEach { mode ->
                    val selected = mode == settings.appFilterMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent else SurfaceElevated)
                            .border(1.dp, if (selected) accent else OutlineSubtle, RoundedCornerShape(14.dp))
                            .clickable { onFilterModeChange(mode) }
                            .testTag("filter_mode_${mode.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) Color(0xFF090B10) else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Pencarian
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari aplikasi...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = OutlineSubtle,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_apps_input"),
            )
        }

        if (isLoadingApps) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = accent)
                }
            }
        } else if (filteredApps.isEmpty()) {
            item {
                ObsidianCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Tidak ada aplikasi yang cocok.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { entry ->
                val allowed = settings.isPackageAllowed(entry.packageName)
                val override = settings.getAppOverride(entry.packageName)
                AppFilterRow(
                    entry = entry,
                    allowed = allowed,
                    override = override,
                    accent = accent,
                    onToggle = { onTogglePackage(entry.packageName) },
                    onEditStyle = { editingApp = entry },
                    onOpenNotifSettings = { onOpenAppNotificationSettings(entry.packageName) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    editingApp?.let { appEntry ->
        AppStyleOverrideDialog(
            appEntry = appEntry,
            existing = settings.getAppOverride(appEntry.packageName),
            accent = accent,
            onTestHaptic = onTestHaptic,
            onDismiss = { editingApp = null },
            onSave = {
                onSaveAppOverride(it)
                editingApp = null
            },
            onReset = {
                onRemoveAppOverride(appEntry.packageName)
                editingApp = null
            },
        )
    }
}

@Composable
private fun GuideBullet(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = TextPrimary.copy(alpha = 0.9f),
    )
}

@Composable
private fun AppFilterRow(
    entry: AppInfoEntry,
    allowed: Boolean,
    override: AppStyleOverride?,
    accent: Color,
    onToggle: () -> Unit,
    onEditStyle: () -> Unit,
    onOpenNotifSettings: () -> Unit,
) {
    val iconBitmap = remember(entry.packageName) {
        BitmapUtils.drawableToSmallBitmap(entry.icon, maxSizePx = 72)?.asImageBitmap()
    }
    val badgeColor = override?.let { Color(it.primaryColorArgb) } ?: accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceCard)
            .border(
                width = 1.dp,
                color = if (override != null) badgeColor.copy(alpha = 0.48f) else OutlineSubtle.copy(alpha = 0.6f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = entry.appName,
                    modifier = Modifier.size(34.dp).clip(CircleShape),
                )
            } else {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.appName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onOpenNotifSettings,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(28.dp),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Pop-Up", fontSize = 11.sp, color = accent)
                }
                TextButton(
                    onClick = onEditStyle,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(28.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = badgeColor, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = override?.style?.label ?: "Ciri Khas",
                        fontSize = 11.sp,
                        color = badgeColor,
                        maxLines = 1,
                    )
                }
            }
        }
        Switch(
            checked = allowed,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF090B10),
                checkedTrackColor = accent,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedThumbColor = TextSecondary,
            ),
        )
    }
}

@Composable
private fun AppStyleOverrideDialog(
    appEntry: AppInfoEntry,
    existing: AppStyleOverride?,
    accent: Color,
    onTestHaptic: (HapticPattern) -> Unit,
    onDismiss: () -> Unit,
    onSave: (AppStyleOverride) -> Unit,
    onReset: () -> Unit,
) {
    val swatches = listOf(
        0xFF2CE59BL, 0xFF29D4FFL, 0xFFFF6A00L, 0xFFFF3DA5L,
        0xFFF5C469L, 0xFF7B6CFFL, 0xFFFF4D6DL, 0xFFEAF4FFL,
    )
    var style by remember { mutableStateOf(existing?.style ?: RingAnimationStyle.AURORA) }
    var primaryArgb by remember { mutableLongStateOf(existing?.primaryColorArgb ?: style.defaultPrimaryArgb) }
    var secondaryArgb by remember { mutableLongStateOf(existing?.secondaryColorArgb ?: style.defaultSecondaryArgb) }
    var haptic by remember { mutableStateOf(existing?.hapticPattern ?: HapticPattern.SHORT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text("Ciri Khas: ${appEntry.appName}", color = TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Pratinjau hidup cincin untuk aplikasi ini
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF06080E)),
                    contentAlignment = Alignment.Center,
                ) {
                    RingEffectCanvas(
                        style = style,
                        primaryColor = Color(primaryArgb),
                        secondaryColor = Color(secondaryArgb),
                        isActive = true,
                        isScreenOn = true,
                        isCircleMode = true,
                        speed = 1.0f,
                        intensity = 0.9f,
                        effectSize = 1.0f,
                        strokeWidthDp = 2.6.dp,
                        padDp = 22.dp,
                        shapeWidthDp = 24.dp,
                        shapeHeightDp = 24.dp,
                        shapeRadiusDp = 12.dp,
                    )
                }

                Text("Gaya Animasi", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RingAnimationStyle.entries) { s ->
                        val sel = s == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) s.defaultPrimary else SurfaceElevated)
                                .clickable {
                                    style = s
                                    primaryArgb = s.defaultPrimaryArgb
                                    secondaryArgb = s.defaultSecondaryArgb
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = s.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color(0xFF090B10) else TextPrimary,
                            )
                        }
                    }
                }

                Text("Warna Utama", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    swatches.forEach { argb ->
                        val sel = argb == primaryArgb
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(if (sel) 2.5.dp else 0.dp, TextPrimary, CircleShape)
                                .clickable { primaryArgb = argb },
                        )
                    }
                }

                Text("Warna Kedua", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    swatches.forEach { argb ->
                        val sel = argb == secondaryArgb
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(if (sel) 2.5.dp else 0.dp, TextPrimary, CircleShape)
                                .clickable { secondaryArgb = argb },
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("Pola Getar", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HapticPattern.entries.forEach { pat ->
                        val sel = pat == haptic
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) accent else SurfaceElevated)
                                .clickable {
                                    haptic = pat
                                    onTestHaptic(pat)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = pat.label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color(0xFF090B10) else TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = onReset) {
                        Text("Reset", color = TextSecondary)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal", color = TextSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        AppStyleOverride(
                            packageName = appEntry.packageName,
                            style = style,
                            primaryColorArgb = primaryArgb,
                            secondaryColorArgb = secondaryArgb,
                            hapticPattern = haptic,
                        )
                    )
                },
            ) {
                Text("Simpan", color = accent, fontWeight = FontWeight.Bold)
            }
        },
    )
}

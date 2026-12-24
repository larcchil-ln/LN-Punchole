package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EnergySavingsLeaf
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Lens
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.AccentPreset
import com.example.data.IslandSettings
import com.example.data.PriorityAuraRule
import com.example.model.PermissionStatus
import com.example.ui.components.FeatureSwitchRow
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionTitle
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PreferencesScreen(
    settings: IslandSettings,
    permissions: PermissionStatus,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onAddPriorityRule: (PriorityAuraRule) -> Unit,
    onRemovePriorityRule: (String) -> Unit,
    onRefreshPermissions: () -> Unit,
    onTestSample: (com.example.ui.PreviewSampleType) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    val accent = settings.accentColor

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onRefreshPermissions()
        onUpdateSettings { it.copy(audioReactiveEnabled = granted) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Setelan & Tema",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )
            Text(
                text = "Tema premium, 13 animasi Canvas, mode hidup, dan optimasi baterai.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // Mode Hidup (default: Hanya saat ada notifikasi)
        item {
            LiveModeCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
            )
        }

        // 13 Gaya Animasi Bulatan & Pil (Notifikasi, Telepon, Musik, Cas)
        item {
            CanvasAnimationStudioCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onTestSample = onTestSample,
            )
        }

        // 5 Tema Premium dengan pratinjau langsung
        item {
            ThemePresetCarousel(
                settings = settings,
                onSelectTheme = { preset ->
                    onUpdateSettings {
                        it.copy(
                            themeId = preset.id,
                            useCustomAccent = false,
                        )
                    }
                },
            )
        }

        // Warna aksen kustom (opsional menimpa warna utama tema)
        item {
            ObsidianCard {
                SectionTitle(
                    title = "Warna Aksen Kustom",
                    subtitle = if (settings.useCustomAccent) "Aktif: ${settings.accentPreset.label}"
                    else "Mengikuti warna tema ${settings.themePreset.label}.",
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.useCustomAccent && preset.id == settings.accentId
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) TextPrimary else OutlineSubtle,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    onUpdateSettings {
                                        it.copy(accentId = preset.id, useCustomAccent = true)
                                    }
                                }
                                .testTag("accent_${preset.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(preset.color),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = preset.label,
                                        tint = Color(0xFF090B10),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cincin Cahaya Kamera & Konsep Khas
        item {
            ObsidianCard {
                SectionTitle(
                    title = "Cincin Cahaya & Konsep Khas",
                    subtitle = "Animasi hanya berjalan saat ada aktivitas dan otomatis mati saat layar mati.",
                )
                Spacer(modifier = Modifier.height(6.dp))
                FeatureSwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Cincin Cahaya Kamera",
                    subtitle = "Glow lembut di sekitar punch-hole dengan lubang kamera tetap bersih.",
                    checked = settings.cameraGlowEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(cameraGlowEnabled = v) } },
                    accent = accent,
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
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 6.dp))
                FeatureSwitchRow(
                    icon = Icons.Rounded.WaterDrop,
                    title = "Liquid Drop",
                    subtitle = "Notifikasi menetes keluar dari island lalu menyatu kembali.",
                    checked = settings.liquidDropEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(liquidDropEnabled = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.RadioButtonChecked,
                    title = "Orbit",
                    subtitle = "Notifikasi belum dibaca menjadi titik kecil mengitari kamera.",
                    checked = settings.orbitEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(orbitEnabled = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.Swipe,
                    title = "Geser Cincin",
                    subtitle = "Geser island ke kiri/kanan saat musik aktif untuk ganti lagu.",
                    checked = settings.swipeRingMediaEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(swipeRingMediaEnabled = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Ikuti Audio Asli (Visualizer API)",
                    subtitle = if (settings.audioReactiveEnabled && permissions.recordAudioGranted) {
                        "Aktif. Otomatis kembali ke simulasi jika perangkat menolak sesi audio."
                    } else {
                        "Opsional: default memakai simulasi irama. Mengaktifkan fitur ini meminta izin RECORD_AUDIO hanya untuk membaca energi gelombang suara lokal."
                    },
                    checked = settings.audioReactiveEnabled && permissions.recordAudioGranted,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            if (permissions.recordAudioGranted) {
                                onUpdateSettings { it.copy(audioReactiveEnabled = true) }
                            } else {
                                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            onUpdateSettings { it.copy(audioReactiveEnabled = false) }
                        }
                    },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.EnergySavingsLeaf,
                    title = "Mode Hemat Daya",
                    subtitle = "Kurangi lapisan glow, matikan Liquid Drop, Orbit & Visualizer untuk RAM/baterai ekstra hemat.",
                    checked = settings.powerSaverMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(powerSaverMode = v) } },
                    accent = accent,
                )
            }
        }

        // Aura Prioritas
        item {
            PriorityAuraCard(
                settings = settings,
                onAddRule = onAddPriorityRule,
                onRemoveRule = onRemovePriorityRule,
            )
        }

        // Durasi & animasi
        item {
            ObsidianCard {
                SectionTitle(
                    title = "Perilaku & Animasi",
                    subtitle = "Sesuaikan kecepatan pegas spring dan durasi tampil.",
                )
                Spacer(modifier = Modifier.height(8.dp))
                LabeledSlider(
                    label = "Durasi Tampil",
                    value = settings.displayDurationSec,
                    valueRange = 2.0f..10.0f,
                    unit = "dtk",
                    accent = accent,
                    testTag = "slider_duration",
                    formatValue = { String.format(Locale.US, "%.1f dtk", it) },
                    onValueChange = { v -> onUpdateSettings { it.copy(displayDurationSec = v) } },
                )
                LabeledSlider(
                    label = "Kecepatan Animasi",
                    value = settings.animationSpeed,
                    valueRange = 0.6f..1.6f,
                    unit = "x",
                    accent = accent,
                    testTag = "slider_anim_speed",
                    formatValue = { String.format(Locale.US, "%.1fx", it) },
                    onValueChange = { v -> onUpdateSettings { it.copy(animationSpeed = v) } },
                )
                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp))
                FeatureSwitchRow(
                    icon = Icons.Rounded.Lens,
                    title = "Lingkaran Kamera saat Diam",
                    subtitle = "Bungkus punch-hole dengan hitam pekat tanpa menutupi jam.",
                    checked = settings.showIdleCutout,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showIdleCutout = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = "Otomatis Sembunyi Layar Penuh",
                    subtitle = "Sembunyikan island saat video fullscreen atau mode landscape.",
                    checked = settings.autoHideFullscreen,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideFullscreen = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Umpan Balik Getar Halus",
                    subtitle = "Getar ringan saat ketuk, tahan, geser lagu, atau tutup.",
                    checked = settings.hapticEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticEnabled = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Hapus Setelah Ditampilkan",
                    subtitle = "Default NONAKTIF. Jika aktif, notifikasi ikut dihapus dari panel sistem saat ditutup.",
                    checked = settings.dismissAfterShown,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(dismissAfterShown = v) } },
                    accent = accent,
                )
            }
        }

        // Sakelar per fitur
        item {
            ObsidianCard {
                SectionTitle(
                    title = "Sakelar Fitur",
                    subtitle = "Matikan modul tertentu untuk menghemat baterai ekstra.",
                )
                Spacer(modifier = Modifier.height(6.dp))
                FeatureSwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifikasi & Balas Langsung",
                    subtitle = "Ikon, pengirim, isi pesan, antrean, dan balas cepat.",
                    checked = settings.featureNotifications,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureNotifications = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.Call,
                    title = "Telepon Masuk",
                    subtitle = "Pendamping layar telepon bawaan dengan aksi notifikasi.",
                    checked = settings.featureCalls,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureCalls = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Pemutar Musik",
                    subtitle = "Cover, judul, artis, play/pause/next/prev, dan progres.",
                    checked = settings.featureMedia,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureMedia = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Animasi Pengisian Baterai",
                    subtitle = "Cincin terisi sesuai persentase saat charger terpasang.",
                    checked = settings.featureBattery,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureBattery = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.BatteryAlert,
                    title = "Peringatan Baterai Lemah",
                    subtitle = "Napas merah pelan saat baterai di bawah ${settings.lowBatteryThreshold}%.",
                    checked = settings.featureLowBatteryWarning,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureLowBatteryWarning = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.FlashlightOn,
                    title = "Indikator Senter",
                    subtitle = "Otomatis muncul saat lampu kilat belakang menyala.",
                    checked = settings.featureTorch,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureTorch = v) } },
                    accent = accent,
                )
                FeatureSwitchRow(
                    icon = Icons.Rounded.Timer,
                    title = "Timer Jam",
                    subtitle = "Cincin menyusut mengikuti sisa waktu timer aplikasi Jam.",
                    checked = settings.featureTimer,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(featureTimer = v) } },
                    accent = accent,
                )
            }
        }

        // Panduan baterai Samsung Galaxy M11
        item {
            ObsidianCard {
                SectionTitle(
                    title = "Panduan Baterai Samsung (One UI)",
                    subtitle = "Agar LN Island tidak ditutup otomatis saat RAM padat.",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("1. Buka Info Aplikasi → Baterai → pilih 'Tidak dibatasi' (Unrestricted).", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("2. Buka Perawatan Perangkat → Baterai → Batas penggunaan latar belakang.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("3. Tambahkan LN Island ke daftar 'Aplikasi yang tidak pernah tidur'.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenAppInfo,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF090B10)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Info Aplikasi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onOpenBatterySettings,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232B3D), contentColor = TextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Optimasi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Panduan pasang APK
        item {
            ObsidianCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cara Pasang APK di Galaxy M11", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("1. Ekspor/build APK dari menu proyek (menu Build / Download APK).", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("2. Salin file APK ke HP Samsung Galaxy M11 lalu ketuk untuk memasang.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("3. Jika muncul 'Pengaturan dibatasi' (Android 13+), buka Info Aplikasi LN Island → titik tiga kanan atas → 'Izinkan pengaturan terbatas'.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("4. Aktifkan Aksesibilitas & Akses Notifikasi di tab Beranda.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

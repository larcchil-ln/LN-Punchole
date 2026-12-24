package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslandSettings
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.model.PermissionStatus
import com.example.ui.PreviewSampleType
import com.example.ui.components.GalaxyM11LivePreview
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusBadge
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeSetupScreen(
    settings: IslandSettings,
    permissions: PermissionStatus,
    previewMode: IslandSizeMode,
    sampleItem: IslandItem,
    onCyclePreviewMode: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotificationListener: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onTriggerTest: (PreviewSampleType) -> Unit,
) {
    val context = LocalContext.current
    val accent = settings.accentColor
    val readyCount = listOf(
        permissions.accessibilityEnabled,
        permissions.notificationListenerEnabled,
        permissions.batteryOptimizationIgnored,
    ).count { it }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onRefreshPermissions()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header brand
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(accent.copy(alpha = 0.25f), SurfaceElevated))
                        )
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.dp, accent, CircleShape),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LN Island",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "100% lokal • Tanpa izin internet • Ringan M11",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                StatusBadge(
                    isActive = permissions.accessibilityEnabled && permissions.notificationListenerEnabled,
                    activeLabel = "Siap",
                    inactiveLabel = "$readyCount/3",
                )
            }
        }

        // Hero pratinjau langsung
        item {
            GalaxyM11LivePreview(
                settings = settings,
                previewMode = previewMode,
                sampleItem = sampleItem,
                onModeToggle = onCyclePreviewMode,
            )
        }

        // Tombol cepat Uji Notifikasi
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Uji Notifikasi Instan",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Ketuk untuk menguji animasi island & setiap fitur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Button(
                        onClick = { onTriggerTest(PreviewSampleType.NOTIFICATION) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF090B10)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("test_notification_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Uji", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                val samples = listOf(
                    PreviewSampleType.NOTIFICATION to Icons.Rounded.Notifications,
                    PreviewSampleType.CALL to Icons.Rounded.Call,
                    PreviewSampleType.MEDIA to Icons.Rounded.MusicNote,
                    PreviewSampleType.BATTERY to Icons.Rounded.BatteryChargingFull,
                    PreviewSampleType.TORCH to Icons.Rounded.FlashlightOn,
                    PreviewSampleType.TIMER to Icons.Rounded.Timer,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    samples.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { (sample, icon) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceElevated)
                                        .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                                        .clickable { onTriggerTest(sample) }
                                        .testTag("demo_chip_${sample.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = sample.label,
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Panduan izin satu per satu
        item {
            SectionTitle(
                title = "Panduan Izin Langkah demi Langkah",
                subtitle = "Aktifkan izin berikut agar LN Island berjalan mulus di Samsung Galaxy M11.",
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "1",
                icon = Icons.Rounded.AccessibilityNew,
                title = "Layanan Aksesibilitas (Overlay)",
                description = "Wajib untuk menggambar kapsul hitam di sekitar kamera punch-hole melalui TYPE_ACCESSIBILITY_OVERLAY.",
                isGranted = permissions.accessibilityEnabled,
                buttonText = if (permissions.accessibilityEnabled) "Kelola" else "Aktifkan",
                accent = accent,
                testTag = "perm_accessibility_button",
                onClick = onOpenAccessibility,
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "2",
                icon = Icons.Rounded.NotificationsActive,
                title = "Akses Pendengar Notifikasi",
                description = "Membaca notifikasi masuk, tombol balas langsung, telepon masuk, musik aktif, dan timer jam secara lokal.",
                isGranted = permissions.notificationListenerEnabled,
                buttonText = if (permissions.notificationListenerEnabled) "Kelola" else "Aktifkan",
                accent = accent,
                testTag = "perm_notification_listener_button",
                onClick = onOpenNotificationListener,
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "3",
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Optimasi Baterai Samsung",
                description = "Atur baterai LN Island ke 'Tidak Terbatas' agar sistem One UI tidak mematikan layanan di latar belakang.",
                isGranted = permissions.batteryOptimizationIgnored,
                buttonText = if (permissions.batteryOptimizationIgnored) "Atur" else "Buka",
                accent = accent,
                testTag = "perm_battery_button",
                onClick = onOpenBatterySettings,
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionStepCard(
                    stepNumber = "4",
                    icon = Icons.Rounded.Security,
                    title = "Izin Notifikasi Uji (Opsional)",
                    description = "Diperlukan hanya agar tombol Uji bisa mengirim notifikasi lokal contoh ke panel sistem.",
                    isGranted = permissions.postNotificationsGranted,
                    buttonText = if (permissions.postNotificationsGranted) "Aktif" else "Izinkan",
                    accent = accent,
                    testTag = "perm_post_notif_button",
                    onClick = {
                        if (!permissions.postNotificationsGranted) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }
        }

        // Info privasi
        item {
            ObsidianCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = StatusActive,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Privasi Terjamin & Hemat RAM",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Aplikasi tidak memiliki izin internet. Semua notifikasi hanya diproses di memori perangkat dan tidak disimpan atau dikirim ke mana pun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    buttonText: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    ObsidianCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isGranted) StatusActive.copy(alpha = 0.16f) else StatusWarning.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isGranted) StatusActive else StatusWarning,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$stepNumber. $title",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusBadge(isActive = isGranted)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (isGranted) {
                    OutlinedButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag(testTag),
                    ) {
                        Text(buttonText, fontSize = 12.sp, color = TextPrimary)
                    }
                } else {
                    Button(
                        onClick = onClick,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF090B10)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag(testTag),
                    ) {
                        Text(buttonText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

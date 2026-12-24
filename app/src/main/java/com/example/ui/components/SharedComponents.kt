package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslandSettings
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.model.OverlayState
import com.example.ui.overlay.DynamicIslandOverlay
import com.example.ui.overlay.ISLAND_GLOW_PAD_DP
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

/**
 * Kartu efek kaca Obsidian dengan kilau tipis di tepi atas dan gradasi lembut.
 */
@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val glassShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        accent.copy(alpha = 0.10f),
                        OutlineSubtle.copy(alpha = 0.45f),
                    )
                ),
                shape = glassShape,
            ),
        shape = glassShape,
        color = SurfaceCard.copy(alpha = 0.86f),
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.045f),
                        Color.Transparent,
                        accent.copy(alpha = 0.025f),
                    )
                )
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun StatusBadge(
    isActive: Boolean,
    activeLabel: String = "Aktif",
    inactiveLabel: String = "Belum",
) {
    val bg = if (isActive) StatusActive.copy(alpha = 0.16f) else StatusWarning.copy(alpha = 0.16f)
    val fg = if (isActive) StatusActive else StatusWarning
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = if (isActive) activeLabel else inactiveLabel,
            tint = fg,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = if (isActive) activeLabel else inactiveLabel,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun FeatureSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (checked) accent.copy(alpha = 0.16f) else SurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accent else TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF090B10),
                checkedTrackColor = accent,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedThumbColor = TextSecondary,
            ),
        )
    }
}

/**
 * Bingkai pratinjau langsung Samsung Galaxy M11 lengkap dengan efek glow cincin kamera,
 * titik Orbit, dan tetesan Liquid Drop.
 */
@Composable
fun GalaxyM11LivePreview(
    settings: IslandSettings,
    previewMode: IslandSizeMode,
    sampleItem: IslandItem,
    onModeToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val frameHeight = if (previewMode == IslandSizeMode.EXPANDED) 256.dp else 108.dp
    val theme = settings.themePreset
    var dropNonce by remember { mutableLongStateOf(0L) }

    LaunchedEffect(sampleItem.id, previewMode) {
        if (sampleItem is IslandItem.NotificationItem && previewMode != IslandSizeMode.IDLE) {
            dropNonce += 1L
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(frameHeight)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(theme.surfaceTint, Color(0xFF090C14)),
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(theme.primary.copy(alpha = 0.35f), OutlineSubtle, theme.secondary.copy(alpha = 0.2f))
                    ),
                    shape = RoundedCornerShape(24.dp),
                ),
        ) {
            val availWidthDp = maxWidth.value

            // Simulasi layar status bar Galaxy M11
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(Color(0xFF080B12).copy(alpha = 0.72f)),
            ) {
                // Kamera punch-hole fisik kiri atas
                Box(
                    modifier = Modifier
                        .offset(x = 12.dp, y = 8.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF04060A))
                        .border(1.dp, Color(0xFF28344B), CircleShape),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14213A)),
                    )
                }

                // Jam sistem tiruan di kanan kamera (tetap bersih pada mode Bulatan)
                Text(
                    text = "09:41",
                    color = TextPrimary.copy(alpha = 0.86f),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier.offset(x = 42.dp, y = 11.dp),
                )

                // Ikon status bar kanan
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 14.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                    Icon(Icons.Rounded.SignalCellular4Bar, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                    Icon(Icons.Rounded.Battery5Bar, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                }
            }

            // Label bawah pratinjau
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${settings.idleShapeMode.label} • ${theme.label} • Galaxy M11 (720×1560)",
                    color = TextSecondary.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontFamily = SpaceGrotesk,
                )
            }

            // Overlay LN Island asli dikompensasi padding halo agar presisi di atas kamera
            val fakeQueue = if (sampleItem is IslandItem.NotificationItem) {
                listOf(sampleItem, sampleItem.copy(id = "orbit_2"), sampleItem.copy(id = "orbit_3"))
            } else emptyList()

            val batterySample = sampleItem as? IslandItem.BatteryItem
            val mediaSample = sampleItem as? IslandItem.MediaItem
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(
                        x = (settings.activePosXDp() - ISLAND_GLOW_PAD_DP.value).dp,
                        y = (settings.activePosYDp() - ISLAND_GLOW_PAD_DP.value).dp,
                    ),
            ) {
                DynamicIslandOverlay(
                    settings = settings,
                    state = OverlayState(
                        activeItem = if (previewMode == IslandSizeMode.IDLE) null else sampleItem,
                        queue = if (previewMode == IslandSizeMode.IDLE) emptyList() else fakeQueue,
                        sizeMode = previewMode,
                        isServiceConnected = true,
                        isScreenOn = true,
                        liquidDropNonce = dropNonce,
                        batteryLevel = batterySample?.level ?: -1,
                        isCharging = batterySample?.isCharging == true,
                        activeMedia = mediaSample,
                    ),
                    isPreview = true,
                    maxAvailableWidthDp = availWidthDp,
                    onTap = onModeToggle,
                    onLongPress = {},
                    onSwipeUp = onModeToggle,
                )
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.IslandSizeMode
import com.example.ui.MainViewModel
import com.example.ui.screens.AppsAndPopupScreen
import com.example.ui.screens.HomeSetupScreen
import com.example.ui.screens.LayoutStudioScreen
import com.example.ui.screens.PreferencesScreen
import com.example.ui.theme.LnIslandTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class LnTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("beranda", "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    LAYOUT("tata_letak", "Tata Letak", Icons.Rounded.Tune, Icons.Outlined.Tune),
    APPS("aplikasi", "Aplikasi", Icons.Rounded.Apps, Icons.Outlined.Apps),
    SETTINGS("setelan", "Setelan", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            LnIslandRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun LnIslandRoot(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val previewMode by viewModel.previewMode.collectAsStateWithLifecycle()
    val previewSample by viewModel.previewSample.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(LnTab.HOME) }

    // Segarkan status izin setiap kali user kembali dari Pengaturan Android
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBannerMessage()
    }

    val sampleItem = remember(previewSample) {
        viewModel.buildSampleItem(previewSample)
    }

    LnIslandTheme(accentColor = settings.accentColor) {
        val themePreset = settings.themePreset
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            themePreset.primary.copy(alpha = 0.08f),
                            themePreset.secondary.copy(alpha = 0.04f),
                            ObsidianBg,
                        ),
                        center = androidx.compose.ui.geometry.Offset(180f, 160f),
                        radius = 1100f,
                    )
                ),
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = SurfaceDark.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            LnTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF090B10),
                                        selectedTextColor = settings.accentColor,
                                        indicatorColor = settings.accentColor,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = SurfaceDark.copy(alpha = 0.94f)) {
                            LnTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color(0xFF090B10),
                                        selectedTextColor = settings.accentColor,
                                        indicatorColor = settings.accentColor,
                                        unselectedIconColor = TextPrimary.copy(alpha = 0.7f),
                                        unselectedTextColor = TextSecondary,
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.route}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                },
                                label = "tabTransition",
                            ) { tab ->
                                when (tab) {
                                    LnTab.HOME -> HomeSetupScreen(
                                        settings = settings,
                                        permissions = permissions,
                                        previewMode = previewMode,
                                        sampleItem = sampleItem,
                                        onCyclePreviewMode = {
                                            val next = when (previewMode) {
                                                IslandSizeMode.IDLE -> IslandSizeMode.COMPACT
                                                IslandSizeMode.COMPACT -> IslandSizeMode.EXPANDED
                                                IslandSizeMode.EXPANDED -> IslandSizeMode.IDLE
                                            }
                                            viewModel.setPreviewMode(next)
                                        },
                                        onOpenAccessibility = { viewModel.openAccessibilitySettings(context) },
                                        onOpenNotificationListener = { viewModel.openNotificationListenerSettings(context) },
                                        onOpenBatterySettings = { viewModel.openBatteryOptimizationSettings(context) },
                                        onRefreshPermissions = { viewModel.refreshPermissions() },
                                        onTriggerTest = { sample -> viewModel.triggerTestOnIsland(sample) },
                                    )

                                    LnTab.LAYOUT -> LayoutStudioScreen(
                                        settings = settings,
                                        previewMode = previewMode,
                                        previewSample = previewSample,
                                        sampleItem = sampleItem,
                                        onModeChange = { viewModel.setPreviewMode(it) },
                                        onSampleChange = { viewModel.setPreviewSample(it) },
                                        onUpdateSettings = { viewModel.updateSettings(it) },
                                        onResetM11 = { viewModel.resetLayoutToM11() },
                                    )

                                    LnTab.APPS -> AppsAndPopupScreen(
                                        settings = settings,
                                        installedApps = installedApps,
                                        isLoadingApps = isLoadingApps,
                                        onTogglePackage = { viewModel.togglePackageAllowed(it) },
                                        onFilterModeChange = { mode ->
                                            viewModel.updateSettings { it.copy(appFilterMode = mode) }
                                        },
                                        onOpenAppNotificationSettings = { pkg ->
                                            viewModel.openAppNotificationSettings(context, pkg)
                                        },
                                        onSaveAppOverride = { viewModel.saveAppStyleOverride(it) },
                                        onRemoveAppOverride = { viewModel.removeAppStyleOverride(it) },
                                        onTestHaptic = { viewModel.testHapticPattern(it) },
                                    )

                                    LnTab.SETTINGS -> PreferencesScreen(
                                        settings = settings,
                                        permissions = permissions,
                                        onUpdateSettings = { viewModel.updateSettings(it) },
                                        onAddPriorityRule = { viewModel.addPriorityRule(it) },
                                        onRemovePriorityRule = { viewModel.removePriorityRule(it) },
                                        onRefreshPermissions = { viewModel.refreshPermissions() },
                                        onTestSample = { sample -> viewModel.triggerTestOnIsland(sample) },
                                        onOpenBatterySettings = { viewModel.openBatteryOptimizationSettings(context) },
                                        onOpenAppInfo = { viewModel.openAppDetailsSettings(context) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

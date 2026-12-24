package com.example.ui

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LnIslandApp
import com.example.MainActivity
import com.example.R
import com.example.data.IslandSettings
import com.example.model.AppInfoEntry
import com.example.model.IslandAction
import com.example.model.IslandItem
import com.example.model.IslandSizeMode
import com.example.model.PermissionStatus
import com.example.service.IslandAccessibilityService
import com.example.service.IslandNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PreviewSampleType(val label: String) {
    NOTIFICATION("Pesan"),
    CALL("Telepon"),
    MEDIA("Musik"),
    BATTERY("Baterai"),
    TORCH("Senter"),
    TIMER("Timer"),
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LnIslandApp
    val settings: StateFlow<IslandSettings> = app.settingsRepository.settings
    val overlayState = app.eventBus.state

    private val _permissions = MutableStateFlow(PermissionStatus())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<AppInfoEntry>>(emptyList())
    val installedApps: StateFlow<List<AppInfoEntry>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _previewMode = MutableStateFlow(IslandSizeMode.COMPACT)
    val previewMode: StateFlow<IslandSizeMode> = _previewMode.asStateFlow()

    private val _previewSample = MutableStateFlow(PreviewSampleType.NOTIFICATION)
    val previewSample: StateFlow<PreviewSampleType> = _previewSample.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    init {
        refreshPermissions()
        loadInstalledApps()
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        _permissions.value = PermissionStatus(
            accessibilityEnabled = isAccessibilityServiceEnabled(ctx),
            notificationListenerEnabled = isNotificationListenerEnabled(ctx),
            batteryOptimizationIgnored = isBatteryOptimizationIgnored(ctx),
            postNotificationsGranted = isPostNotificationsGranted(ctx),
            recordAudioGranted = isRecordAudioGranted(ctx),
        )
    }

    fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        app.settingsRepository.update(transform)
    }

    fun addPriorityRule(rule: com.example.data.PriorityAuraRule) {
        updateSettings { current ->
            current.copy(priorityRules = current.priorityRules + rule)
        }
        showMessage("Aura Prioritas '${rule.label}' ditambahkan.")
    }

    fun removePriorityRule(ruleId: String) {
        updateSettings { current ->
            current.copy(priorityRules = current.priorityRules.filterNot { it.id == ruleId })
        }
    }

    fun saveAppStyleOverride(override: com.example.data.AppStyleOverride) {
        app.settingsRepository.saveAppStyleOverride(override)
        showMessage("Ciri khas '${override.style.label}' disimpan.")
    }

    fun removeAppStyleOverride(packageName: String) {
        app.settingsRepository.removeAppStyleOverride(packageName)
        showMessage("Ciri khas aplikasi dikembalikan ke default.")
    }

    fun testHapticPattern(pattern: com.example.data.HapticPattern) {
        val ctx = getApplication<Application>()
        val effect = pattern.toVibrationEffect() ?: return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            vibrator?.vibrate(effect)
        } catch (_: Throwable) {
        }
    }

    fun resetLayoutToM11() {
        app.settingsRepository.resetLayoutToM11()
        showMessage("Posisi direset ke bawaan Samsung Galaxy M11.")
    }

    fun togglePackageAllowed(packageName: String) {
        app.settingsRepository.togglePackageAllowed(packageName)
    }

    fun setPreviewMode(mode: IslandSizeMode) {
        _previewMode.value = mode
    }

    fun setPreviewSample(sample: PreviewSampleType) {
        _previewSample.value = sample
    }

    fun clearBannerMessage() {
        _statusBannerMessage.value = null
    }

    private fun showMessage(msg: String) {
        _statusBannerMessage.value = msg
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val list = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val pm = ctx.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.queryIntentActivities(intent, 0)
                    }
                } catch (_: Throwable) {
                    emptyList()
                }
                resolved
                    .mapNotNull { info ->
                        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                        if (pkg == ctx.packageName) return@mapNotNull null
                        val label = try {
                            info.loadLabel(pm).toString()
                        } catch (_: Throwable) {
                            pkg.substringAfterLast('.')
                        }
                        val icon = try {
                            info.loadIcon(pm)
                        } catch (_: Throwable) {
                            null
                        }
                        AppInfoEntry(packageName = pkg, appName = label, icon = icon)
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.appName.lowercase() }
            }
            _installedApps.value = list
            _isLoadingApps.value = false
        }
    }

    fun buildSampleItem(sample: PreviewSampleType): IslandItem {
        val ctx = getApplication<Application>()
        return when (sample) {
            PreviewSampleType.NOTIFICATION -> IslandItem.NotificationItem(
                id = "demo_notif_${System.currentTimeMillis() / 1000}",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Ibu",
                text = "Jangan lupa makan siang ya. Cincin kamera tampil lembut di kiri atas!",
                dominantColorArgb = 0xFF2CE59BL,
                actions = listOf(
                    IslandAction(id = "demo_reply", label = "Balas"),
                ),
                isFromSystemListener = false,
            )
            PreviewSampleType.CALL -> IslandItem.CallItem(
                id = "demo_call",
                packageName = ctx.packageName,
                callerName = "Budi Santoso",
                statusText = "Panggilan masuk...",
                dominantColorArgb = 0xFF2CE59BL,
                actions = listOf(
                    IslandAction(id = "demo_decline", label = "Tolak", isDestructive = true),
                    IslandAction(id = "demo_accept", label = "Terima"),
                ),
            )
            PreviewSampleType.MEDIA -> IslandItem.MediaItem(
                id = "demo_media",
                packageName = ctx.packageName,
                title = "Langit Senja",
                artist = "Nusa Akustik",
                dominantColorArgb = 0xFFFF6B9DL,
                isPlaying = true,
                positionMs = 74_000L,
                durationMs = 212_000L,
            )
            PreviewSampleType.BATTERY -> IslandItem.BatteryItem(
                id = "demo_battery",
                level = 84,
                isCharging = true,
                isLowWarning = false,
            )
            PreviewSampleType.TORCH -> IslandItem.TorchItem(
                id = "demo_torch",
                isOn = true,
            )
            PreviewSampleType.TIMER -> IslandItem.TimerItem(
                id = "demo_timer",
                packageName = ctx.packageName,
                label = "Timer Seduh Kopi",
                endTimeElapsedMs = SystemClock.elapsedRealtime() + 145_000L,
                initialDurationMs = 180_000L,
                isRunning = true,
                actions = listOf(
                    IslandAction(id = "demo_pause", label = "Jeda"),
                    IslandAction(id = "demo_reset", label = "Hentikan", isDestructive = true),
                ),
            )
        }
    }

    fun triggerTestOnIsland(sample: PreviewSampleType, alsoPostSystemNotification: Boolean = true) {
        val ctx = getApplication<Application>()
        _previewSample.value = sample
        _previewMode.value = IslandSizeMode.COMPACT

        val item = buildSampleItem(sample)
        app.eventBus.triggerTestItem(item)

        if (alsoPostSystemNotification && sample == PreviewSampleType.NOTIFICATION && isPostNotificationsGranted(ctx)) {
            postLocalTestNotification(ctx)
        }

        val hint = if (_permissions.value.accessibilityEnabled) {
            "Uji ${sample.label} dikirim ke overlay LN Island."
        } else {
            "Aktifkan izin Aksesibilitas agar tampil di atas status bar."
        }
        showMessage(hint)
    }

    private fun postLocalTestNotification(ctx: Context) {
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val openIntent = PendingIntent.getActivity(
                ctx,
                100,
                Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(ctx, LnIslandApp.TEST_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Raka Pratama (Uji LN Island)")
                .setContentText("Ini contoh notifikasi lokal tanpa internet.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .build()
            nm.notify(9001, notif)
        } catch (_: Throwable) {
        }
    }

    // ---- Intent Launchers (aman jika layar pengaturan berbeda di OEM Samsung) ----

    fun openAccessibilitySettings(context: Context) {
        launchSafe(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openNotificationListenerSettings(context: Context) {
        launchSafe(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val ok = launchSafe(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        if (!ok) openAppDetailsSettings(context)
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
        }
        launchSafe(context, intent)
    }

    fun openAppNotificationSettings(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        val ok = launchSafe(context, intent)
        if (!ok) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", packageName, null)
            }
            launchSafe(context, fallback)
        }
    }

    private fun launchSafe(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, IslandAccessibilityService::class.java)
        try {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
            if (!enabledServices.isNullOrBlank()) {
                val splitter = TextUtils.SimpleStringSplitter(':')
                splitter.setString(enabledServices)
                while (splitter.hasNext()) {
                    val item = splitter.next()
                    val comp = ComponentName.unflattenFromString(item)
                    if (comp == expected) return true
                }
            }
        } catch (_: Throwable) {
        }
        return try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.any { it.resolveInfo?.serviceInfo?.name == IslandAccessibilityService::class.java.name } == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isNotificationListenerEnabled(context: Context): Boolean {
        val expected = ComponentName(context, IslandNotificationListenerService::class.java)
        return try {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            )
            if (flat.isNullOrBlank()) return false
            flat.split(':').any { ComponentName.unflattenFromString(it) == expected }
        } catch (_: Throwable) {
            false
        }
    }

    private fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isPostNotificationsGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun isRecordAudioGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }
}

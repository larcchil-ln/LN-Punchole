package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentIce
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentMint

enum class AccentPreset(
    val id: String,
    val label: String,
    val color: Color,
) {
    CYAN("cyan", "Sian Elektrik", AccentCyan),
    MINT("mint", "Hijau Sinyal", AccentMint),
    INDIGO("indigo", "Indigo Neon", AccentIndigo),
    AMBER("amber", "Amber Hangat", AccentAmber),
    CORAL("coral", "Koral Cerah", AccentCoral),
    ICE("ice", "Putih Es", AccentIce);

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: CYAN
    }
}

/**
 * 5 Tema visual premium LN Island.
 */
enum class IslandThemePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val surfaceTint: Color,
    val islandBgAlpha: Float,
) {
    AURORA(
        id = "aurora",
        label = "Aurora",
        subtitle = "Gradasi sian, indigo & mint lembut",
        primary = Color(0xFF29D4FF),
        secondary = Color(0xFF7B6CFF),
        tertiary = Color(0xFF2CE59B),
        surfaceTint = Color(0xFF141B29),
        islandBgAlpha = 1f,
    ),
    NEON(
        id = "neon",
        label = "Neon",
        subtitle = "Kontras listrik magenta & sian",
        primary = Color(0xFFFF3DA5),
        secondary = Color(0xFF00F0FF),
        tertiary = Color(0xFF9B5CFF),
        surfaceTint = Color(0xFF191224),
        islandBgAlpha = 1f,
    ),
    OBSIDIAN_GOLD(
        id = "gold",
        label = "Emas Obsidian",
        subtitle = "Hitam pekat berbalut emas hangat",
        primary = Color(0xFFF5C469),
        secondary = Color(0xFFD9933B),
        tertiary = Color(0xFFFFE4A3),
        surfaceTint = Color(0xFF1A1610),
        islandBgAlpha = 1f,
    ),
    GLASS(
        id = "glass",
        label = "Kaca",
        subtitle = "Efek es buram dengan tepi berkilau",
        primary = Color(0xFFCDE6FF),
        secondary = Color(0xFF7FB8FF),
        tertiary = Color(0xFFFFFFFF),
        surfaceTint = Color(0xFF17202E),
        islandBgAlpha = 0.88f,
    ),
    MINIMAL(
        id = "minimal",
        label = "Minimal",
        subtitle = "Monokrom bersih & presisi tenang",
        primary = Color(0xFFE6EEFF),
        secondary = Color(0xFF8C97AE),
        tertiary = Color(0xFFB8C4DB),
        surfaceTint = Color(0xFF14171F),
        islandBgAlpha = 1f,
    );

    companion object {
        fun fromId(id: String): IslandThemePreset = entries.firstOrNull { it.id == id } ?: AURORA
    }
}

enum class AuraPattern(val id: String, val label: String) {
    SWEEP("sweep", "Sapu"),
    PULSE("pulse", "Denyut"),
    WAVE("wave", "Gelombang"),
    STEADY("steady", "Stabil");

    companion object {
        fun fromId(id: String): AuraPattern = entries.firstOrNull { it.id == id } ?: SWEEP
    }
}

/**
 * Aturan "Aura Prioritas" untuk kontak atau aplikasi favorit.
 */
data class PriorityAuraRule(
    val id: String,
    val label: String,
    val matchKeyword: String,
    val colorArgb: Long,
    val pattern: AuraPattern = AuraPattern.PULSE,
)

enum class AppFilterMode(val id: String, val label: String) {
    ALL_EXCEPT_BLOCKED("all", "Semua Aplikasi"),
    ONLY_SELECTED("selected", "Hanya yang Dipilih");

    companion object {
        fun fromId(id: String): AppFilterMode =
            entries.firstOrNull { it.id == id } ?: ALL_EXCEPT_BLOCKED
    }
}

/**
 * Pengaturan geometris, tema premium, gaya animasi, mode hidup & ciri khas per aplikasi.
 * Seluruh key lama tetap dipertahankan agar tema & pengaturan pengguna aman setelah update.
 */
data class IslandSettings(
    // Bentuk kondisi diam (default: Bulatan mengelilingi kamera saja)
    val idleShapeMode: IdleShapeMode = IdleShapeMode.CIRCLE,

    // Slider terpisah: BULATAN (tidak menutupi jam / ikon status bar)
    val circlePosXDp: Float = 12f,
    val circlePosYDp: Float = 8f,
    val circleDiameterDp: Float = 24f,
    val circleStrokeWidthDp: Float = 2.6f,

    // Slider terpisah: PIL (berisi jam & indikator seperti sebelumnya)
    val posXDp: Float = 10f,
    val posYDp: Float = 6f,
    val idleWidthDp: Float = 26f,
    val heightDp: Float = 26f,
    val cornerRadiusDp: Float = 20f,
    val clockAreaWidthDp: Float = 94f,

    // Mode hidup animasi
    val liveMode: LiveMode = LiveMode.ONLY_NOTIFICATION,
    val liveMusicInNotifMode: Boolean = false,    // Default MATI
    val liveChargingInNotifMode: Boolean = false, // Default MATI
    val liveTimerInNotifMode: Boolean = false,    // Default MATI

    // Gaya animasi terpisah per kejadian
    val notifAnimStyle: RingAnimationStyle = RingAnimationStyle.AURORA,
    val callAnimStyle: RingAnimationStyle = RingAnimationStyle.WAVE,
    val musicAnimStyle: RingAnimationStyle = RingAnimationStyle.EQUALIZER,
    val chargingAnimStyle: RingAnimationStyle = RingAnimationStyle.COMET,

    // Parameter efek Canvas
    val effectSpeed: Float = 1.0f,       // 0.5x s/d 2.0x
    val effectSize: Float = 1.0f,        // 0.6x s/d 1.5x
    val effectDurationSec: Float = 4.5f, // 2.0 s/d 12.0 dtk
    val glowIntensity: Float = 0.85f,    // 0.1 s/d 1.0

    // Gaya & tema premium (dipertahankan)
    val themeId: String = IslandThemePreset.AURORA.id,
    val accentId: String = AccentPreset.CYAN.id,
    val useCustomAccent: Boolean = false,
    val displayDurationSec: Float = 4.5f,
    val animationSpeed: Float = 1.0f, // 0.6x s/d 1.6x
    val hapticEnabled: Boolean = true,
    val autoHideFullscreen: Boolean = true,
    val dismissAfterShown: Boolean = false,
    val showIdleCutout: Boolean = true,

    // Performa & konsep khas
    val powerSaverMode: Boolean = false,
    val cameraGlowEnabled: Boolean = true,
    val liquidDropEnabled: Boolean = true,
    val orbitEnabled: Boolean = true,
    val swipeRingMediaEnabled: Boolean = true,
    val audioReactiveEnabled: Boolean = false,
    val priorityAuraEnabled: Boolean = true,
    val priorityRules: List<PriorityAuraRule> = defaultPriorityRules,
    val appStyleOverrides: Map<String, AppStyleOverride> = emptyMap(),

    // Sakelar per fitur
    val featureNotifications: Boolean = true,
    val featureCalls: Boolean = true,
    val featureMedia: Boolean = true,
    val featureBattery: Boolean = true,
    val featureLowBatteryWarning: Boolean = true,
    val lowBatteryThreshold: Int = 15,
    val featureTorch: Boolean = true,
    val featureTimer: Boolean = true,

    // Filter aplikasi
    val appFilterMode: AppFilterMode = AppFilterMode.ALL_EXCEPT_BLOCKED,
    val selectedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
) {
    val themePreset: IslandThemePreset get() = IslandThemePreset.fromId(themeId)
    val accentPreset: AccentPreset get() = AccentPreset.fromId(accentId)
    val accentColor: Color
        get() = if (useCustomAccent) accentPreset.color else themePreset.primary

    fun activePosXDp(): Float = if (idleShapeMode == IdleShapeMode.CIRCLE) circlePosXDp else posXDp
    fun activePosYDp(): Float = if (idleShapeMode == IdleShapeMode.CIRCLE) circlePosYDp else posYDp
    fun activeCameraWidthDp(): Float =
        if (idleShapeMode == IdleShapeMode.CIRCLE) circleDiameterDp else idleWidthDp
    fun activeCameraHeightDp(): Float =
        if (idleShapeMode == IdleShapeMode.CIRCLE) circleDiameterDp else heightDp

    fun findPriorityRule(packageName: String, title: String, appName: String): PriorityAuraRule? {
        if (!priorityAuraEnabled || priorityRules.isEmpty()) return null
        val pkg = packageName.lowercase()
        val ttl = title.lowercase()
        val app = appName.lowercase()
        return priorityRules.firstOrNull { rule ->
            val key = rule.matchKeyword.trim().lowercase()
            key.isNotEmpty() && (pkg.contains(key) || ttl.contains(key) || app.contains(key))
        }
    }

    fun getAppOverride(packageName: String): AppStyleOverride? = appStyleOverrides[packageName]

    fun isPackageAllowed(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return when (appFilterMode) {
            AppFilterMode.ALL_EXCEPT_BLOCKED -> packageName !in blockedPackages
            AppFilterMode.ONLY_SELECTED -> packageName in selectedPackages
        }
    }

    companion object {
        val defaultPriorityRules = listOf(
            PriorityAuraRule(
                id = "aura_vip_family",
                label = "Keluarga / VIP",
                matchKeyword = "Ibu",
                colorArgb = 0xFFFF6B9DL,
                pattern = AuraPattern.PULSE,
            ),
            PriorityAuraRule(
                id = "aura_whatsapp",
                label = "WhatsApp",
                matchKeyword = "whatsapp",
                colorArgb = 0xFF2CE59BL,
                pattern = AuraPattern.SWEEP,
            ),
        )
        val GalaxyM11Default = IslandSettings()
    }
}

package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Repositori ringan berbasis SharedPreferences + StateFlow.
 * Nol dependensi eksternal, sangat hemat RAM untuk Galaxy M11, dan 100% lokal.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    private fun loadFromPrefs(): IslandSettings {
        val d = IslandSettings.GalaxyM11Default
        return IslandSettings(
            posXDp = prefs.getFloat(KEY_POS_X, d.posXDp),
            posYDp = prefs.getFloat(KEY_POS_Y, d.posYDp),
            idleWidthDp = prefs.getFloat(KEY_IDLE_W, d.idleWidthDp),
            heightDp = prefs.getFloat(KEY_HEIGHT, d.heightDp),
            cornerRadiusDp = prefs.getFloat(KEY_RADIUS, d.cornerRadiusDp),
            clockAreaWidthDp = prefs.getFloat(KEY_CLOCK_W, d.clockAreaWidthDp),
            themeId = prefs.getString(KEY_THEME, d.themeId) ?: d.themeId,
            accentId = prefs.getString(KEY_ACCENT, d.accentId) ?: d.accentId,
            useCustomAccent = prefs.getBoolean(KEY_USE_CUSTOM_ACCENT, d.useCustomAccent),
            glowIntensity = prefs.getFloat(KEY_GLOW_INTENSITY, d.glowIntensity),
            displayDurationSec = prefs.getFloat(KEY_DURATION, d.displayDurationSec),
            animationSpeed = prefs.getFloat(KEY_ANIM_SPEED, d.animationSpeed),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC, d.hapticEnabled),
            autoHideFullscreen = prefs.getBoolean(KEY_AUTO_HIDE_FS, d.autoHideFullscreen),
            dismissAfterShown = prefs.getBoolean(KEY_DISMISS_AFTER, d.dismissAfterShown),
            showIdleCutout = prefs.getBoolean(KEY_SHOW_IDLE, d.showIdleCutout),
            powerSaverMode = prefs.getBoolean(KEY_POWER_SAVER, d.powerSaverMode),
            cameraGlowEnabled = prefs.getBoolean(KEY_CAMERA_GLOW, d.cameraGlowEnabled),
            liquidDropEnabled = prefs.getBoolean(KEY_LIQUID_DROP, d.liquidDropEnabled),
            orbitEnabled = prefs.getBoolean(KEY_ORBIT, d.orbitEnabled),
            swipeRingMediaEnabled = prefs.getBoolean(KEY_SWIPE_RING, d.swipeRingMediaEnabled),
            audioReactiveEnabled = prefs.getBoolean(KEY_AUDIO_REACTIVE, d.audioReactiveEnabled),
            priorityAuraEnabled = prefs.getBoolean(KEY_PRIORITY_AURA, d.priorityAuraEnabled),
            priorityRules = loadPriorityRules(),
            featureNotifications = prefs.getBoolean(KEY_FEAT_NOTIF, d.featureNotifications),
            featureCalls = prefs.getBoolean(KEY_FEAT_CALL, d.featureCalls),
            featureMedia = prefs.getBoolean(KEY_FEAT_MEDIA, d.featureMedia),
            featureBattery = prefs.getBoolean(KEY_FEAT_BATTERY, d.featureBattery),
            featureLowBatteryWarning = prefs.getBoolean(KEY_FEAT_LOW_BAT, d.featureLowBatteryWarning),
            lowBatteryThreshold = prefs.getInt(KEY_LOW_BAT_THRESHOLD, d.lowBatteryThreshold),
            featureTorch = prefs.getBoolean(KEY_FEAT_TORCH, d.featureTorch),
            featureTimer = prefs.getBoolean(KEY_FEAT_TIMER, d.featureTimer),
            appFilterMode = AppFilterMode.fromId(
                prefs.getString(KEY_FILTER_MODE, d.appFilterMode.id) ?: d.appFilterMode.id
            ),
            selectedPackages = prefs.getStringSet(KEY_SELECTED_PKGS, emptySet())?.toSet() ?: emptySet(),
            blockedPackages = prefs.getStringSet(KEY_BLOCKED_PKGS, emptySet())?.toSet() ?: emptySet(),
        )
    }

    private fun loadPriorityRules(): List<PriorityAuraRule> {
        val raw = prefs.getString(KEY_PRIORITY_RULES, null)
            ?: return IslandSettings.defaultPriorityRules
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "aura_$i" }
                    val label = obj.optString("label").ifBlank { "Favorit" }
                    val kw = obj.optString("kw")
                    if (kw.isBlank()) continue
                    add(
                        PriorityAuraRule(
                            id = id,
                            label = label,
                            matchKeyword = kw,
                            colorArgb = obj.optLong("color", 0xFF29D4FFL),
                            pattern = AuraPattern.fromId(obj.optString("pattern", "pulse")),
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            IslandSettings.defaultPriorityRules
        }
    }

    private fun savePriorityRules(rules: List<PriorityAuraRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("label", r.label)
            obj.put("kw", r.matchKeyword)
            obj.put("color", r.colorArgb)
            obj.put("pattern", r.pattern.id)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun update(transform: (IslandSettings) -> IslandSettings) {
        var updated: IslandSettings? = null
        _settings.update { current ->
            transform(current).also { updated = it }
        }
        updated?.let(::saveToPrefs)
    }

    fun resetLayoutToM11() {
        val d = IslandSettings.GalaxyM11Default
        update { current ->
            current.copy(
                posXDp = d.posXDp,
                posYDp = d.posYDp,
                idleWidthDp = d.idleWidthDp,
                heightDp = d.heightDp,
                cornerRadiusDp = d.cornerRadiusDp,
                clockAreaWidthDp = d.clockAreaWidthDp,
            )
        }
    }

    fun togglePackageAllowed(packageName: String) {
        update { current ->
            when (current.appFilterMode) {
                AppFilterMode.ALL_EXCEPT_BLOCKED -> {
                    val next = current.blockedPackages.toMutableSet()
                    if (packageName in next) next.remove(packageName) else next.add(packageName)
                    current.copy(blockedPackages = next)
                }
                AppFilterMode.ONLY_SELECTED -> {
                    val next = current.selectedPackages.toMutableSet()
                    if (packageName in next) next.remove(packageName) else next.add(packageName)
                    current.copy(selectedPackages = next)
                }
            }
        }
    }

    private fun saveToPrefs(s: IslandSettings) {
        prefs.edit()
            .putFloat(KEY_POS_X, s.posXDp)
            .putFloat(KEY_POS_Y, s.posYDp)
            .putFloat(KEY_IDLE_W, s.idleWidthDp)
            .putFloat(KEY_HEIGHT, s.heightDp)
            .putFloat(KEY_RADIUS, s.cornerRadiusDp)
            .putFloat(KEY_CLOCK_W, s.clockAreaWidthDp)
            .putString(KEY_THEME, s.themeId)
            .putString(KEY_ACCENT, s.accentId)
            .putBoolean(KEY_USE_CUSTOM_ACCENT, s.useCustomAccent)
            .putFloat(KEY_GLOW_INTENSITY, s.glowIntensity)
            .putFloat(KEY_DURATION, s.displayDurationSec)
            .putFloat(KEY_ANIM_SPEED, s.animationSpeed)
            .putBoolean(KEY_HAPTIC, s.hapticEnabled)
            .putBoolean(KEY_AUTO_HIDE_FS, s.autoHideFullscreen)
            .putBoolean(KEY_DISMISS_AFTER, s.dismissAfterShown)
            .putBoolean(KEY_SHOW_IDLE, s.showIdleCutout)
            .putBoolean(KEY_POWER_SAVER, s.powerSaverMode)
            .putBoolean(KEY_CAMERA_GLOW, s.cameraGlowEnabled)
            .putBoolean(KEY_LIQUID_DROP, s.liquidDropEnabled)
            .putBoolean(KEY_ORBIT, s.orbitEnabled)
            .putBoolean(KEY_SWIPE_RING, s.swipeRingMediaEnabled)
            .putBoolean(KEY_AUDIO_REACTIVE, s.audioReactiveEnabled)
            .putBoolean(KEY_PRIORITY_AURA, s.priorityAuraEnabled)
            .putString(KEY_PRIORITY_RULES, savePriorityRules(s.priorityRules))
            .putBoolean(KEY_FEAT_NOTIF, s.featureNotifications)
            .putBoolean(KEY_FEAT_CALL, s.featureCalls)
            .putBoolean(KEY_FEAT_MEDIA, s.featureMedia)
            .putBoolean(KEY_FEAT_BATTERY, s.featureBattery)
            .putBoolean(KEY_FEAT_LOW_BAT, s.featureLowBatteryWarning)
            .putInt(KEY_LOW_BAT_THRESHOLD, s.lowBatteryThreshold)
            .putBoolean(KEY_FEAT_TORCH, s.featureTorch)
            .putBoolean(KEY_FEAT_TIMER, s.featureTimer)
            .putString(KEY_FILTER_MODE, s.appFilterMode.id)
            .putStringSet(KEY_SELECTED_PKGS, s.selectedPackages)
            .putStringSet(KEY_BLOCKED_PKGS, s.blockedPackages)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "ln_island_prefs"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_IDLE_W = "idle_w"
        private const val KEY_HEIGHT = "height"
        private const val KEY_RADIUS = "radius"
        private const val KEY_CLOCK_W = "clock_w"
        private const val KEY_THEME = "theme_id"
        private const val KEY_ACCENT = "accent"
        private const val KEY_USE_CUSTOM_ACCENT = "use_custom_accent"
        private const val KEY_GLOW_INTENSITY = "glow_intensity"
        private const val KEY_DURATION = "duration"
        private const val KEY_ANIM_SPEED = "anim_speed"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_AUTO_HIDE_FS = "auto_hide_fs"
        private const val KEY_DISMISS_AFTER = "dismiss_after"
        private const val KEY_SHOW_IDLE = "show_idle"
        private const val KEY_POWER_SAVER = "power_saver"
        private const val KEY_CAMERA_GLOW = "camera_glow"
        private const val KEY_LIQUID_DROP = "liquid_drop"
        private const val KEY_ORBIT = "orbit_enabled"
        private const val KEY_SWIPE_RING = "swipe_ring_media"
        private const val KEY_AUDIO_REACTIVE = "audio_reactive"
        private const val KEY_PRIORITY_AURA = "priority_aura"
        private const val KEY_PRIORITY_RULES = "priority_rules_json"
        private const val KEY_FEAT_NOTIF = "feat_notif"
        private const val KEY_FEAT_CALL = "feat_call"
        private const val KEY_FEAT_MEDIA = "feat_media"
        private const val KEY_FEAT_BATTERY = "feat_battery"
        private const val KEY_FEAT_LOW_BAT = "feat_low_bat"
        private const val KEY_LOW_BAT_THRESHOLD = "low_bat_threshold"
        private const val KEY_FEAT_TORCH = "feat_torch"
        private const val KEY_FEAT_TIMER = "feat_timer"
        private const val KEY_FILTER_MODE = "filter_mode"
        private const val KEY_SELECTED_PKGS = "selected_pkgs"
        private const val KEY_BLOCKED_PKGS = "blocked_pkgs"
    }
}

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
 * Seluruh key lama tetap dipertahankan agar pengaturan & tema lama tidak hilang saat update.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    private fun loadFromPrefs(): IslandSettings {
        val d = IslandSettings.GalaxyM11Default
        return IslandSettings(
            idleShapeMode = IdleShapeMode.fromId(
                prefs.getString(KEY_IDLE_SHAPE, d.idleShapeMode.id) ?: d.idleShapeMode.id
            ),
            circlePosXDp = prefs.getFloat(KEY_CIRCLE_X, d.circlePosXDp),
            circlePosYDp = prefs.getFloat(KEY_CIRCLE_Y, d.circlePosYDp),
            circleDiameterDp = prefs.getFloat(KEY_CIRCLE_DIAMETER, d.circleDiameterDp),
            circleStrokeWidthDp = prefs.getFloat(KEY_CIRCLE_STROKE, d.circleStrokeWidthDp),
            posXDp = prefs.getFloat(KEY_POS_X, d.posXDp),
            posYDp = prefs.getFloat(KEY_POS_Y, d.posYDp),
            idleWidthDp = prefs.getFloat(KEY_IDLE_W, d.idleWidthDp),
            heightDp = prefs.getFloat(KEY_HEIGHT, d.heightDp),
            cornerRadiusDp = prefs.getFloat(KEY_RADIUS, d.cornerRadiusDp),
            clockAreaWidthDp = prefs.getFloat(KEY_CLOCK_W, d.clockAreaWidthDp),
            liveMode = LiveMode.fromId(
                prefs.getString(KEY_LIVE_MODE, d.liveMode.id) ?: d.liveMode.id
            ),
            liveMusicInNotifMode = prefs.getBoolean(KEY_LIVE_MUSIC_NOTIF, d.liveMusicInNotifMode),
            liveChargingInNotifMode = prefs.getBoolean(KEY_LIVE_CHARGE_NOTIF, d.liveChargingInNotifMode),
            liveTimerInNotifMode = prefs.getBoolean(KEY_LIVE_TIMER_NOTIF, d.liveTimerInNotifMode),
            notifAnimStyle = RingAnimationStyle.fromId(
                prefs.getString(KEY_STYLE_NOTIF, d.notifAnimStyle.id) ?: d.notifAnimStyle.id
            ),
            callAnimStyle = RingAnimationStyle.fromId(
                prefs.getString(KEY_STYLE_CALL, d.callAnimStyle.id) ?: d.callAnimStyle.id
            ),
            musicAnimStyle = RingAnimationStyle.fromId(
                prefs.getString(KEY_STYLE_MUSIC, d.musicAnimStyle.id) ?: d.musicAnimStyle.id
            ),
            chargingAnimStyle = RingAnimationStyle.fromId(
                prefs.getString(KEY_STYLE_CHARGE, d.chargingAnimStyle.id) ?: d.chargingAnimStyle.id
            ),
            effectSpeed = prefs.getFloat(KEY_EFFECT_SPEED, d.effectSpeed),
            effectSize = prefs.getFloat(KEY_EFFECT_SIZE, d.effectSize),
            effectDurationSec = prefs.getFloat(KEY_EFFECT_DURATION, d.effectDurationSec),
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
            appStyleOverrides = loadAppStyleOverrides(),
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

    private fun loadAppStyleOverrides(): Map<String, AppStyleOverride> {
        val raw = prefs.getString(KEY_APP_OVERRIDES, null) ?: return emptyMap()
        return try {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("pkg")
                    if (pkg.isBlank()) continue
                    val style = RingAnimationStyle.fromId(obj.optString("style", "aurora"))
                    put(
                        pkg,
                        AppStyleOverride(
                            packageName = pkg,
                            style = style,
                            primaryColorArgb = obj.optLong("c1", style.defaultPrimaryArgb),
                            secondaryColorArgb = obj.optLong("c2", style.defaultSecondaryArgb),
                            hapticPattern = HapticPattern.fromId(obj.optString("hap", "short")),
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun saveAppStyleOverrides(map: Map<String, AppStyleOverride>): String {
        val arr = JSONArray()
        map.values.forEach { o ->
            val obj = JSONObject()
            obj.put("pkg", o.packageName)
            obj.put("style", o.style.id)
            obj.put("c1", o.primaryColorArgb)
            obj.put("c2", o.secondaryColorArgb)
            obj.put("hap", o.hapticPattern.id)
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

    fun saveAppStyleOverride(override: AppStyleOverride) {
        update { current ->
            current.copy(appStyleOverrides = current.appStyleOverrides + (override.packageName to override))
        }
    }

    fun removeAppStyleOverride(packageName: String) {
        update { current ->
            current.copy(appStyleOverrides = current.appStyleOverrides - packageName)
        }
    }

    fun resetLayoutToM11() {
        val d = IslandSettings.GalaxyM11Default
        update { current ->
            if (current.idleShapeMode == IdleShapeMode.CIRCLE) {
                current.copy(
                    circlePosXDp = d.circlePosXDp,
                    circlePosYDp = d.circlePosYDp,
                    circleDiameterDp = d.circleDiameterDp,
                    circleStrokeWidthDp = d.circleStrokeWidthDp,
                )
            } else {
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
            .putString(KEY_IDLE_SHAPE, s.idleShapeMode.id)
            .putFloat(KEY_CIRCLE_X, s.circlePosXDp)
            .putFloat(KEY_CIRCLE_Y, s.circlePosYDp)
            .putFloat(KEY_CIRCLE_DIAMETER, s.circleDiameterDp)
            .putFloat(KEY_CIRCLE_STROKE, s.circleStrokeWidthDp)
            .putFloat(KEY_POS_X, s.posXDp)
            .putFloat(KEY_POS_Y, s.posYDp)
            .putFloat(KEY_IDLE_W, s.idleWidthDp)
            .putFloat(KEY_HEIGHT, s.heightDp)
            .putFloat(KEY_RADIUS, s.cornerRadiusDp)
            .putFloat(KEY_CLOCK_W, s.clockAreaWidthDp)
            .putString(KEY_LIVE_MODE, s.liveMode.id)
            .putBoolean(KEY_LIVE_MUSIC_NOTIF, s.liveMusicInNotifMode)
            .putBoolean(KEY_LIVE_CHARGE_NOTIF, s.liveChargingInNotifMode)
            .putBoolean(KEY_LIVE_TIMER_NOTIF, s.liveTimerInNotifMode)
            .putString(KEY_STYLE_NOTIF, s.notifAnimStyle.id)
            .putString(KEY_STYLE_CALL, s.callAnimStyle.id)
            .putString(KEY_STYLE_MUSIC, s.musicAnimStyle.id)
            .putString(KEY_STYLE_CHARGE, s.chargingAnimStyle.id)
            .putFloat(KEY_EFFECT_SPEED, s.effectSpeed)
            .putFloat(KEY_EFFECT_SIZE, s.effectSize)
            .putFloat(KEY_EFFECT_DURATION, s.effectDurationSec)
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
            .putString(KEY_APP_OVERRIDES, saveAppStyleOverrides(s.appStyleOverrides))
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
        private const val KEY_IDLE_SHAPE = "idle_shape_mode"
        private const val KEY_CIRCLE_X = "circle_pos_x"
        private const val KEY_CIRCLE_Y = "circle_pos_y"
        private const val KEY_CIRCLE_DIAMETER = "circle_diameter"
        private const val KEY_CIRCLE_STROKE = "circle_stroke"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_IDLE_W = "idle_w"
        private const val KEY_HEIGHT = "height"
        private const val KEY_RADIUS = "radius"
        private const val KEY_CLOCK_W = "clock_w"
        private const val KEY_LIVE_MODE = "live_mode"
        private const val KEY_LIVE_MUSIC_NOTIF = "live_music_notif"
        private const val KEY_LIVE_CHARGE_NOTIF = "live_charge_notif"
        private const val KEY_LIVE_TIMER_NOTIF = "live_timer_notif"
        private const val KEY_STYLE_NOTIF = "style_notif"
        private const val KEY_STYLE_CALL = "style_call"
        private const val KEY_STYLE_MUSIC = "style_music"
        private const val KEY_STYLE_CHARGE = "style_charge"
        private const val KEY_EFFECT_SPEED = "effect_speed"
        private const val KEY_EFFECT_SIZE = "effect_size"
        private const val KEY_EFFECT_DURATION = "effect_duration"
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
        private const val KEY_APP_OVERRIDES = "app_style_overrides_json"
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

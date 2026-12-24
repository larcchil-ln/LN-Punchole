package com.example.data

import android.os.Build
import android.os.VibrationEffect
import androidx.compose.ui.graphics.Color

/**
 * Bentuk kondisi diam LN Island (bisa dipilih tanpa restart).
 */
enum class IdleShapeMode(val id: String, val label: String, val subtitle: String) {
    CIRCLE(
        id = "circle",
        label = "Bulatan",
        subtitle = "Hanya cincin mengelilingi kamera, jam & ikon tetap bebas",
    ),
    PILL(
        id = "pill",
        label = "Pil",
        subtitle = "Pil hitam berisi jam sistem dan indikator ringkas",
    );

    companion object {
        fun fromId(id: String): IdleShapeMode =
            entries.firstOrNull { it.id == id } ?: CIRCLE
    }
}

/**
 * Mode hidup animasi untuk efisiensi baterai maksimal.
 */
enum class LiveMode(val id: String, val label: String, val subtitle: String) {
    ONLY_NOTIFICATION(
        id = "only_notif",
        label = "Hanya saat ada notifikasi",
        subtitle = "Animasi hidup saat notifikasi masuk, lalu mati otomatis",
    ),
    WHILE_UNREAD(
        id = "while_unread",
        label = "Selama belum dibaca",
        subtitle = "Tetap hidup sampai notifikasi dibaca atau dibuang",
    ),
    ALWAYS_ON(
        id = "always_on",
        label = "Selalu hidup",
        subtitle = "Menyala terus saat layar hidup (berhenti total saat layar mati)",
    );

    companion object {
        fun fromId(id: String): LiveMode =
            entries.firstOrNull { it.id == id } ?: ONLY_NOTIFICATION
    }
}

/**
 * Pola getar khusus per aplikasi / kejadian.
 */
enum class HapticPattern(val id: String, val label: String) {
    OFF("off", "Mati"),
    SHORT("short", "Singkat"),
    DOUBLE("double", "Ganda"),
    PULSE("pulse", "Denyut"),
    LONG("long", "Panjang");

    fun toVibrationEffect(): VibrationEffect? {
        return when (this) {
            OFF -> null
            SHORT -> VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
            DOUBLE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createWaveform(longArrayOf(0L, 28L, 65L, 28L), intArrayOf(0, 190, 0, 220), -1)
            } else {
                VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            PULSE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createWaveform(longArrayOf(0L, 18L, 50L, 18L, 50L, 26L), intArrayOf(0, 140, 0, 190, 0, 240), -1)
            } else {
                VibrationEffect.createOneShot(55L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            LONG -> VibrationEffect.createOneShot(75L, 210)
        }
    }

    companion object {
        fun fromId(id: String): HapticPattern =
            entries.firstOrNull { it.id == id } ?: SHORT
    }
}

/**
 * 13 Gaya animasi Compose Canvas (partikel & gradasi, tanpa video/GIF).
 */
enum class RingAnimationStyle(
    val id: String,
    val label: String,
    val defaultPrimaryArgb: Long,
    val defaultSecondaryArgb: Long,
) {
    FIRE("fire", "Api Menyala", 0xFFFF6A00L, 0xFFFFD000L),
    OCEAN("ocean", "Lautan", 0xFF0099FFL, 0xFF2CE5D5L),
    SUN("sun", "Matahari", 0xFFFFB703L, 0xFFFFE57FL),
    WAVE("wave", "Wave", 0xFF29D4FFL, 0xFF5B8CFFL),
    LIGHTNING("lightning", "Petir", 0xFF7CE8FFL, 0xFF9E6BFFL),
    GALAXY("galaxy", "Galaksi", 0xFF7B6CFFL, 0xFFFF5EC4L),
    SNOW("snow", "Salju", 0xFFEAF4FFL, 0xFF8BCBFFL),
    SAKURA("sakura", "Sakura", 0xFFFF9EC4L, 0xFFFFD6E7L),
    AURORA("aurora", "Aurora", 0xFF2CE59BL, 0xFF6E8BFFL),
    PLASMA("plasma", "Plasma Neon", 0xFFFF3DA5L, 0xFF00F0FFL),
    COMET("comet", "Komet", 0xFFFFD27DL, 0xFF29D4FFL),
    EQUALIZER("equalizer", "Ekualiser", 0xFF2CE59BL, 0xFFFFD166L),
    HEARTBEAT("heartbeat", "Detak Jantung", 0xFFFF4D6DL, 0xFFFF99ACL);

    val defaultPrimary: Color get() = Color(defaultPrimaryArgb)
    val defaultSecondary: Color get() = Color(defaultSecondaryArgb)

    companion object {
        fun fromId(id: String): RingAnimationStyle =
            entries.firstOrNull { it.id == id } ?: AURORA
    }
}

/**
 * Ciri khas kustomisasi per aplikasi (gaya, warna utama & kedua, pola getar).
 */
data class AppStyleOverride(
    val packageName: String,
    val style: RingAnimationStyle = RingAnimationStyle.AURORA,
    val primaryColorArgb: Long = RingAnimationStyle.AURORA.defaultPrimaryArgb,
    val secondaryColorArgb: Long = RingAnimationStyle.AURORA.defaultSecondaryArgb,
    val hapticPattern: HapticPattern = HapticPattern.SHORT,
)

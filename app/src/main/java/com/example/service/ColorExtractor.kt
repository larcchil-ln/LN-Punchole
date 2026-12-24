package com.example.service

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Ekstraktor warna dominan ringan tanpa library tambahan (hemat RAM untuk Galaxy M11).
 * Mengambil sampel grid kecil lalu memilih piksel dengan saturasi tertinggi agar cincin cahaya tampak hidup.
 */
object ColorExtractor {

    fun extractVibrantArgb(bitmap: Bitmap?): Long? {
        if (bitmap == null || bitmap.isRecycled) return null
        return try {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= 0 || h <= 0) return null

            val stepX = (w / 10).coerceAtLeast(1)
            val stepY = (h / 10).coerceAtLeast(1)
            val hsv = FloatArray(3)

            var bestColor: Int? = null
            var bestScore = -1f
            var avgR = 0L
            var avgG = 0L
            var avgB = 0L
            var count = 0L

            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    val px = bitmap.getPixel(x, y)
                    val a = Color.alpha(px)
                    if (a > 140) {
                        val r = Color.red(px)
                        val g = Color.green(px)
                        val b = Color.blue(px)
                        avgR += r
                        avgG += g
                        avgB += b
                        count++

                        Color.colorToHSV(px, hsv)
                        val sat = hsv[1]
                        val bri = hsv[2]
                        // Hindari hitam pekat & putih polos
                        if (bri in 0.22f..0.98f && sat > 0.22f) {
                            val score = sat * 1.4f + bri * 0.5f
                            if (score > bestScore) {
                                bestScore = score
                                bestColor = px
                            }
                        }
                    }
                    x += stepX
                }
                y += stepY
            }

            val chosen = bestColor ?: if (count > 0L) {
                Color.rgb((avgR / count).toInt(), (avgG / count).toInt(), (avgB / count).toInt())
            } else {
                return null
            }

            // Sedikit naikkan kecerahan agar tetap terlihat jelas di latar hitam pekat
            Color.colorToHSV(chosen, hsv)
            hsv[1] = hsv[1].coerceAtLeast(0.42f).coerceAtMost(0.95f)
            hsv[2] = hsv[2].coerceAtLeast(0.72f).coerceAtMost(1.0f)
            (Color.HSVToColor(255, hsv).toLong() and 0xFFFFFFFFL)
        } catch (_: Throwable) {
            null
        }
    }
}

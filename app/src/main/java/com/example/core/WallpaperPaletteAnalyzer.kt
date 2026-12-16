package com.example.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File
import kotlin.math.max
import kotlin.math.min

data class WallpaperPaletteResult(
    val dominantHex: String,
    val isLight: Boolean
)

object WallpaperPaletteAnalyzer {

    fun analyzeFile(file: File): WallpaperPaletteResult {
        if (!file.exists() || !file.isFile) {
            return WallpaperPaletteResult("#38BDF8", false)
        }
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 96) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: return WallpaperPaletteResult("#38BDF8", false)
            try {
                analyzeBitmap(bmp)
            } finally {
                bmp.recycle()
            }
        }.getOrElse { WallpaperPaletteResult("#38BDF8", false) }
    }

    fun analyzeBitmap(bitmap: Bitmap): WallpaperPaletteResult {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return WallpaperPaletteResult("#38BDF8", false)

        val stepX = (w / 24).coerceAtLeast(1)
        val stepY = (h / 24).coerceAtLeast(1)

        var lumSum = 0.0
        var count = 0
        var bestAccent = Color(0xFF38BDF8)
        var bestScore = -1.0

        val hsv = FloatArray(3)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val pixel = bitmap.getPixel(x, y)
                val a = (pixel ushr 24) and 0xFF
                if (a >= 128) {
                    val r = ((pixel ushr 16) and 0xFF) / 255.0
                    val g = ((pixel ushr 8) and 0xFF) / 255.0
                    val b = (pixel and 0xFF) / 255.0
                    val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
                    lumSum += lum
                    count++

                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    // Prefer vivid, readable accent tones (avoid near-black or near-white highlights)
                    val midValScore = 1.0 - kotlin.math.abs(value - 0.65)
                    val score = sat * 1.8 + midValScore * 0.6
                    if (sat > 0.20f && value in 0.22f..0.95f && score > bestScore) {
                        bestScore = score
                        bestAccent = Color(pixel)
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (count == 0) return WallpaperPaletteResult("#38BDF8", false)
        val avgLum = lumSum / count
        val isLight = avgLum > 0.56

        // Ensure chosen accent retains good contrast
        val argb = adjustAccentForContrast(bestAccent, isLight).toArgb()
        val hex = String.format("#%06X", argb and 0xFFFFFF)
        return WallpaperPaletteResult(dominantHex = hex, isLight = isLight)
    }

    private fun adjustAccentForContrast(color: Color, isLightSurface: Boolean): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = max(hsv[1], 0.45f).coerceAtMost(0.92f)
        hsv[2] = if (isLightSurface) {
            min(hsv[2], 0.72f).coerceAtLeast(0.38f)
        } else {
            max(hsv[2], 0.74f).coerceAtMost(0.98f)
        }
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
}

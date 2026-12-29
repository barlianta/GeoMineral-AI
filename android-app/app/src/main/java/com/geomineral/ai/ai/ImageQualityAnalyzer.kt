package com.geomineral.ai.ai

import android.graphics.Bitmap
import android.graphics.Color
import com.geomineral.ai.model.ImageQualityResult
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Tahap 2 Pipeline: Image Quality Control
 * Mengukur ketajaman (Laplacian variance), pencahayaan (brightness), dan kontras foto hand specimen.
 */
object ImageQualityAnalyzer {

    fun analyze(bitmap: Bitmap): ImageQualityResult {
        val scaled = Bitmap.createScaledBitmap(bitmap, 256, 256, true)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = FloatArray(w * h)
        var sumLum = 0.0
        var sumLumSq = 0.0
        for (i in pixels.indices) {
            val c = pixels[i]
            val l = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
            gray[i] = l
            sumLum += l
            sumLumSq += l * l
        }

        val n = pixels.size.toDouble()
        val meanLum = sumLum / n
        val stdLum = sqrt((sumLumSq / n - meanLum * meanLum).coerceAtLeast(0.0))

        // Compute Laplacian variance in central ROI (20%..80%)
        val xStart = (w * 0.2f).toInt()
        val xEnd = (w * 0.8f).toInt()
        val yStart = (h * 0.2f).toInt()
        val yEnd = (h * 0.8f).toInt()

        var lapSum = 0.0
        var lapSqSum = 0.0
        var lapCount = 0
        for (y in yStart until yEnd) {
            for (x in xStart until xEnd) {
                val center = gray[y * w + x]
                val lap = 4f * center -
                    gray[(y - 1) * w + x] -
                    gray[(y + 1) * w + x] -
                    gray[y * w + (x - 1)] -
                    gray[y * w + (x + 1)]
                lapSum += lap
                lapSqSum += lap * lap
                lapCount++
            }
        }
        val lapMean = lapSum / lapCount.coerceAtLeast(1)
        val lapVar = (lapSqSum / lapCount.coerceAtLeast(1) - lapMean * lapMean).coerceAtLeast(0.0)

        // Normalize scores to 0..100
        val sharpnessScore = ((lapVar / 900.0) * 100.0).toFloat().coerceIn(5f, 100f)
        val brightnessScore = (100.0 - abs(meanLum - 128.0) / 1.28).toFloat().coerceIn(0f, 100f)
        val contrastScore = ((stdLum / 65.0) * 100.0).toFloat().coerceIn(5f, 100f)

        val warnings = mutableListOf<String>()
        if (sharpnessScore < 24f) {
            warnings.add("Foto agak buram (ketajaman ${sharpnessScore.toInt()}%). Dekatkan kamera atau aktifkan fokus makro.")
        }
        if (meanLum < 52.0) {
            warnings.add("Pencahayaan terlalu gelap. Nyalakan lampu flash/torch atau pindah ke area terang.")
        } else if (meanLum > 218.0) {
            warnings.add("Pencahayaan terlalu silau (overexposed). Kurangi pantulan langsung pada sampel.")
        }
        if (contrastScore < 22f) {
            warnings.add("Kontras tekstur rendah. Gunakan latar netral agar sampel batuan lebih menonjol.")
        }

        val isAcceptable = warnings.size <= 1 && sharpnessScore >= 16f && meanLum in 35.0..235.0
        val statusLabel = when {
            warnings.isEmpty() -> "Kualitas Baik"
            isAcceptable -> "Cukup Baik (Dengan Catatan)"
            else -> "Kualitas Kurang Optimal"
        }

        if (scaled != bitmap) scaled.recycle()

        return ImageQualityResult(
            sharpnessScore = sharpnessScore,
            brightnessScore = brightnessScore,
            contrastScore = contrastScore,
            isAcceptable = isAcceptable,
            statusLabel = statusLabel,
            warnings = warnings
        )
    }
}

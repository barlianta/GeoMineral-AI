package com.geomineral.ai.ai

import android.graphics.Bitmap
import android.graphics.Color
import com.geomineral.ai.model.VisualCharacteristics
import kotlin.math.abs
import kotlin.math.sqrt

data class ExtractedVisualFeatures(
    val meanLuminance: Float,          // 0..255 (foreground specimen only)
    val darkPixelRatio: Float,         // 0..1 (Color Index / Mafic Index)
    val lightPixelRatio: Float,        // 0..1 (Felsic / Leucocratic Index)
    val midGrayRatio: Float,           // 0..1 (Intermediate / Andesite-Slate range)
    val redRustRatio: Float,           // 0..1 (hematite / limonite / K-feldspar pink)
    val pinkFeldsparRatio: Float,      // 0..1 (pale pink/salmon K-feldspar)
    val yellowGoldRatio: Float,        // 0..1 (pyrite / chalcopyrite / sandstone ochre)
    val greenRatio: Float,             // 0..1 (chlorite / epidote / olivine)
    val specularRatio: Float,          // 0..1 (metallic / vitreous glint)
    val edgeDensity: Float,            // 0..1 (grain boundary density)
    val coarseGrainScore: Float,       // 0..1 (multi-scale variance for phaneritic/conglomerate)
    val colorHeterogeneity: Float,     // 0..1 (salt-and-pepper / speckled / bimodal)
    val foliationAnisotropy: Float,    // 0..1 (directional layering / foliation / banding)
    val vesicularScore: Float,         // 0..1 (isolated dark pits on dark/medium matrix)
    val foregroundCoverage: Float,     // 0..1 (how much of central ROI is rock vs background)
    val primaryColorName: String,
    val secondaryColorName: String,
    val visualCharacteristics: VisualCharacteristics
)

/**
 * Tahap 3 & 4 Pipeline (Versi Ditingkatkan):
 * - Segmentasi spesimen berbasis estimasi warna latar tepi (border background subtraction)
 *   agar warna meja/tangan/kertas tidak merusak analisis warna & tekstur batuan.
 * - Ekstraksi Indeks Warna Petrologi (CI% = felsik/intermediet/mafik), tekstur multi-skala,
 *   foliasi terarah, vesikuler, alterasi, dan kilap.
 */
object VisualFeatureExtractor {

    fun extract(bitmap: Bitmap): ExtractedVisualFeatures {
        val scaled = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = FloatArray(w * h)
        val rArr = IntArray(w * h)
        val gArr = IntArray(w * h)
        val bArr = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            rArr[i] = r
            gArr[i] = g
            bArr[i] = b
            gray[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }

        // 1. Estimate background RGB from the outer 8% border ring
        var bgR = 0.0
        var bgG = 0.0
        var bgB = 0.0
        var bgCount = 0
        val border = (w * 0.08f).toInt().coerceAtLeast(4)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x < border || x >= w - border || y < border || y >= h - border) {
                    val idx = y * w + x
                    bgR += rArr[idx]
                    bgG += gArr[idx]
                    bgB += bArr[idx]
                    bgCount++
                }
            }
        }
        val meanBgR = (bgR / bgCount.coerceAtLeast(1)).toFloat()
        val meanBgG = (bgG / bgCount.coerceAtLeast(1)).toFloat()
        val meanBgB = (bgB / bgCount.coerceAtLeast(1)).toFloat()

        // Central 68% ROI with border-background exclusion mask
        val x0 = (w * 0.16f).toInt()
        val x1 = (w * 0.84f).toInt()
        val y0 = (h * 0.16f).toInt()
        val y1 = (h * 0.84f).toInt()
        val mask = BooleanArray(w * h)

        var fgCount = 0
        var roiCount = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                roiCount++
                val idx = y * w + x
                val dr = rArr[idx] - meanBgR
                val dg = gArr[idx] - meanBgG
                val db = bArr[idx] - meanBgB
                val dist = sqrt((dr * dr + dg * dg + db * db).toDouble()).toFloat()
                // Center 36% is always kept (core of hand specimen); outer ROI kept if distinct from border background
                val inCore = x in (w * 0.32f).toInt()..(w * 0.68f).toInt() &&
                    y in (h * 0.32f).toInt()..(h * 0.68f).toInt()
                if (inCore || dist > 32f) {
                    mask[idx] = true
                    fgCount++
                }
            }
        }
        val fgCoverage = fgCount.toFloat() / roiCount.coerceAtLeast(1)

        // 2. Color & Petrological Color Index (CI) analysis on segmented foreground
        val hsv = FloatArray(3)
        val colorBuckets = mutableMapOf(
            "Putih / Krem Terang" to 0,
            "Abu-abu Terang" to 0,
            "Abu-abu Sedang" to 0,
            "Abu-abu Gelap" to 0,
            "Hitam Pekat" to 0,
            "Merah Muda / Salmon" to 0,
            "Merah Bata / Coklat Karat" to 0,
            "Coklat Kekuningan / Oker" to 0,
            "Kuning Keemasan" to 0,
            "Hijau Keabu-abuan / Zaitun" to 0
        )

        var sumLum = 0f
        var sumLumSq = 0f
        var darkCount = 0
        var lightCount = 0
        var midGrayCount = 0
        var redRustCount = 0
        var pinkCount = 0
        var yellowGoldCount = 0
        var greenCount = 0
        var specularCount = 0
        var darkPitCount = 0

        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val idx = y * w + x
                if (!mask[idx]) continue
                val r = rArr[idx]
                val g = gArr[idx]
                val b = bArr[idx]
                val lum = gray[idx]
                Color.RGBToHSV(r, g, b, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val value = hsv[2]

                sumLum += lum
                sumLumSq += lum * lum

                if (lum < 85f) darkCount++
                else if (lum > 168f) lightCount++
                else midGrayCount++

                if (lum < 42f) darkPitCount++
                if (value > 0.88f && sat < 0.24f) specularCount++

                val bucket = when {
                    sat < 0.13f && value > 0.78f -> "Putih / Krem Terang"
                    sat < 0.14f && value > 0.56f -> "Abu-abu Terang"
                    sat < 0.15f && value > 0.36f -> "Abu-abu Sedang"
                    sat < 0.16f && value > 0.20f -> "Abu-abu Gelap"
                    value <= 0.20f -> "Hitam Pekat"
                    (hue < 18f || hue >= 338f) && value > 0.58f && sat in 0.13f..0.48f -> {
                        pinkCount++
                        "Merah Muda / Salmon"
                    }
                    (hue < 25f || hue >= 338f) -> {
                        redRustCount++
                        "Merah Bata / Coklat Karat"
                    }
                    hue in 25f..44f -> {
                        yellowGoldCount++
                        if (sat > 0.48f && value > 0.58f) "Kuning Keemasan" else "Coklat Kekuningan / Oker"
                    }
                    hue in 44f..68f -> {
                        yellowGoldCount++
                        "Kuning Keemasan"
                    }
                    hue in 68f..170f -> {
                        greenCount++
                        "Hijau Keabu-abuan / Zaitun"
                    }
                    else -> if (value > 0.5f) "Abu-abu Sedang" else "Abu-abu Gelap"
                }
                colorBuckets[bucket] = (colorBuckets[bucket] ?: 0) + 1
            }
        }

        // 3. Multi-scale gradient & directional anisotropy on segmented foreground
        var fineGradSum = 0.0
        var coarseGradSum = 0.0
        var gxTotal = 0.0
        var gyTotal = 0.0
        var gradCount = 0
        for (y in (y0 + 3) until (y1 - 3)) {
            for (x in (x0 + 3) until (x1 - 3)) {
                val idx = y * w + x
                if (!mask[idx]) continue
                val gx1 = abs(gray[y * w + (x + 1)] - gray[y * w + (x - 1)]).toDouble()
                val gy1 = abs(gray[(y + 1) * w + x] - gray[(y - 1) * w + x]).toDouble()
                fineGradSum += sqrt(gx1 * gx1 + gy1 * gy1)
                gxTotal += gx1
                gyTotal += gy1

                val gx3 = abs(gray[y * w + (x + 3)] - gray[y * w + (x - 3)]).toDouble()
                val gy3 = abs(gray[(y + 3) * w + x] - gray[(y - 3) * w + x]).toDouble()
                coarseGradSum += sqrt(gx3 * gx3 + gy3 * gy3)
                gradCount++
            }
        }

        val safeCount = fgCount.coerceAtLeast(1).toFloat()
        val meanLum = sumLum / safeCount
        val lumStd = sqrt(((sumLumSq / safeCount) - meanLum * meanLum).coerceAtLeast(0f))
        val darkRatio = darkCount / safeCount
        val lightRatio = lightCount / safeCount
        val midGrayRatio = midGrayCount / safeCount
        val redRustRatio = redRustCount / safeCount
        val pinkRatio = pinkCount / safeCount
        val yellowGoldRatio = yellowGoldCount / safeCount
        val greenRatio = greenCount / safeCount
        val specularRatio = specularCount / safeCount
        val edgeDensity = ((fineGradSum / gradCount.coerceAtLeast(1)) / 36.0).toFloat().coerceIn(0f, 1f)
        val coarseGrainScore = ((coarseGradSum / gradCount.coerceAtLeast(1)) / 52.0).toFloat().coerceIn(0f, 1f)
        val heterogeneity = (lumStd / 62f).coerceIn(0f, 1f)
        val anisotropy = (abs(gxTotal - gyTotal) / (gxTotal + gyTotal + 1.0)).toFloat().coerceIn(0f, 1f)
        val vesicularScore = ((darkPitCount / safeCount) * edgeDensity * 2.2f).coerceIn(0f, 1f)

        val sortedColors = colorBuckets.entries.sortedByDescending { it.value }
        val primaryColor = sortedColors.firstOrNull()?.key ?: "Abu-abu Sedang"
        val secondaryColor = sortedColors.getOrNull(1)
            ?.takeIf { it.value > fgCount * 0.14f }
            ?.key ?: "Tidak dominan"

        val colorIndexLabel = when {
            darkRatio < 0.25f -> "Felsik / Leukokratik (CI ~${(darkRatio * 100).toInt()}%)"
            darkRatio < 0.60f -> "Intermediet / Mesokratik (CI ~${(darkRatio * 100).toInt()}%)"
            else -> "Mafik / Melanokratik (CI ~${(darkRatio * 100).toInt()}%)"
        }

        val rockTexture = when {
            anisotropy > 0.20f && edgeDensity > 0.32f -> "Foliasi / Berpita (Metamorfik)"
            coarseGrainScore > 0.56f && heterogeneity > 0.46f -> "Faneritik / Kristalin Kasar"
            coarseGrainScore > 0.38f && heterogeneity > 0.35f -> "Porfiritik / Granular Sedang"
            vesicularScore > 0.28f && darkRatio > 0.45f -> "Afanitik–Vesikuler (Berongga)"
            edgeDensity < 0.28f -> "Afanitik / Berbutir Sangat Halus"
            else -> "Klastik / Granular Halus–Sedang"
        }

        val grainSize = when {
            coarseGrainScore > 0.58f -> "Kasar (>2 mm, butiran/kristal tampak jelas)"
            coarseGrainScore > 0.36f -> "Sedang (0.5–2 mm)"
            edgeDensity > 0.24f -> "Halus (<0.5 mm)"
            else -> "Sangat halus / Afanitik"
        }

        val crystalHabit = when {
            specularRatio > 0.14f && edgeDensity > 0.40f -> "Subhedral–Euhedral dengan pantulan bidang belah/kristal"
            anisotropy > 0.20f -> "Berlembar / Memanjang terarah sejajar bidang foliasi"
            coarseGrainScore > 0.42f -> "Granular saling mengunci (interlocking)"
            else -> "Anhedral / Masif sangat halus"
        }

        val rockStructure = when {
            anisotropy > 0.24f && heterogeneity > 0.40f -> "Gneisik (pita terang-gelap) atau berlapis tegas"
            anisotropy > 0.18f -> "Foliasi / Skistositas atau perlapisan sedimen"
            vesicularScore > 0.28f && darkRatio > 0.42f -> "Vesikuler (berongga gas) hingga masif"
            else -> "Masif kompak"
        }

        val distribution = when {
            heterogeneity > 0.50f -> "Heterogen / Berbintik kontras antar mineral terang & gelap"
            anisotropy > 0.18f -> "Terarah / Terkonsentrasi mengikuti lapisan atau pita"
            else -> "Relatif homogen merata"
        }

        val alteration = when {
            redRustRatio > 0.22f -> "Terindikasi oksidasi besi (limonit/hematit, warna merah-karat)"
            greenRatio > 0.15f -> "Terindikasi alterasi propilitik (klorit/epidot kehijauan)"
            lightRatio > 0.65f && edgeDensity < 0.30f -> "Terindikasi alterasi argilik / pelapukan lempung (kaolinit)"
            else -> "Segar hingga alterasi ringan"
        }

        val metallic = when {
            (specularRatio > 0.15f && yellowGoldRatio > 0.16f) || (specularRatio > 0.22f && darkRatio > 0.42f) ->
                "Indikasi kilap logam / sublogam (verifikasi mineral bijih dengan uji gores & berat jenis)"
            specularRatio > 0.09f -> "Nonlogam — Kilap kaca (vitreous) hingga mutiara"
            else -> "Nonlogam — Kilap tanah (earthy) hingga kusam"
        }

        val characteristics = VisualCharacteristics(
            primarySecondaryColor = "Primer: $primaryColor | Sekunder: $secondaryColor • $colorIndexLabel",
            rockTexture = rockTexture,
            relativeGrainSize = grainSize,
            crystalHabit = crystalHabit,
            rockStructure = rockStructure,
            mineralDistribution = distribution,
            alterationFeatures = alteration,
            metallicNonMetallic = metallic
        )

        if (scaled != bitmap) scaled.recycle()

        return ExtractedVisualFeatures(
            meanLuminance = meanLum,
            darkPixelRatio = darkRatio,
            lightPixelRatio = lightRatio,
            midGrayRatio = midGrayRatio,
            redRustRatio = redRustRatio,
            pinkFeldsparRatio = pinkRatio,
            yellowGoldRatio = yellowGoldRatio,
            greenRatio = greenRatio,
            specularRatio = specularRatio,
            edgeDensity = edgeDensity,
            coarseGrainScore = coarseGrainScore,
            colorHeterogeneity = heterogeneity,
            foliationAnisotropy = anisotropy,
            vesicularScore = vesicularScore,
            foregroundCoverage = fgCoverage,
            primaryColorName = primaryColor,
            secondaryColorName = secondaryColor,
            visualCharacteristics = characteristics
        )
    }
}

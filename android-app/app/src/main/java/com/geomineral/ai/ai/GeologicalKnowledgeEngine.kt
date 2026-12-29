package com.geomineral.ai.ai

import com.geomineral.ai.data.GeologicalKnowledgeDatabase
import com.geomineral.ai.model.AnalysisStatus
import com.geomineral.ai.model.MineralCandidate
import com.geomineral.ai.model.RockPrediction
import com.geomineral.ai.model.SupplementaryFieldTests
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

data class KnowledgeInferenceOutput(
    val mineralCandidates: List<MineralCandidate>,
    val primaryRock: RockPrediction,
    val alternativeRocks: List<RockPrediction>,
    val overallConfidence: Int,
    val status: AnalysisStatus,
    val recommendedTests: List<String>,
    val consistencyNote: String
)

/**
 * Tahap 5, 6, 7 Pipeline (Versi Dikalibrasi — merujuk kriteria diagnostik lapangan
 * Simon & Schuster's Guide to Rocks and Minerals, 1978, ISBN 9780671244170):
 * - Menggunakan Indeks Warna Petrologi (CI%), tekstur multi-skala, foliasi, vesikuler, & uji tambahan.
 * - Kalibrasi keyakinan konservatif: pada mode Offline tanpa LiteRT/uji tambahan, aplikasi tidak
 *   memberikan keyakinan palsu tinggi melainkan mengarahkan ke Pengujian Tambahan atau Cloud Gemini Vision.
 */
object GeologicalKnowledgeEngine {

    fun evaluate(
        features: ExtractedVisualFeatures,
        supplementaryTests: SupplementaryFieldTests = SupplementaryFieldTests(),
        confidenceThreshold: Int = 68,
        liteRtProbs: FloatArray? = null
    ): KnowledgeInferenceOutput {

        // 1. Score candidate minerals using calibrated weights
        val rawMineralScores = mutableMapOf<String, Double>()
        for (m in GeologicalKnowledgeDatabase.minerals) {
            var score = 12.0

            when (m.id) {
                "quartz" -> {
                    score += features.lightPixelRatio * 34.0 + features.specularRatio * 18.0 +
                        features.coarseGrainScore * 10.0
                    if (features.primaryColorName.contains("Putih") || features.primaryColorName.contains("Abu-abu Terang")) score += 12.0
                }
                "orthoclase" -> {
                    score += features.pinkFeldsparRatio * 68.0 + features.redRustRatio * 22.0 +
                        features.coarseGrainScore * 14.0
                }
                "plagioclase" -> {
                    score += features.midGrayRatio * 26.0 + features.colorHeterogeneity * 24.0 +
                        features.lightPixelRatio * 16.0
                }
                "biotite" -> {
                    score += features.darkPixelRatio * 30.0 + features.colorHeterogeneity * 22.0 +
                        features.foliationAnisotropy * 24.0
                }
                "muscovite" -> {
                    score += features.lightPixelRatio * 22.0 + features.specularRatio * 34.0 +
                        features.foliationAnisotropy * 38.0
                }
                "hornblende" -> {
                    score += features.darkPixelRatio * 34.0 + features.midGrayRatio * 16.0 +
                        features.coarseGrainScore * 16.0 + features.greenRatio * 12.0
                }
                "pyroxene" -> {
                    score += features.darkPixelRatio * 42.0 + features.greenRatio * 22.0
                }
                "olivine" -> {
                    score += features.greenRatio * 68.0 + features.darkPixelRatio * 14.0
                }
                "calcite" -> {
                    score += features.lightPixelRatio * 38.0 + (1f - features.coarseGrainScore) * 10.0
                }
                "dolomite" -> {
                    score += features.lightPixelRatio * 30.0 + features.pinkFeldsparRatio * 16.0
                }
                "pyrite" -> {
                    score += features.yellowGoldRatio * 64.0 + features.specularRatio * 38.0
                }
                "chalcopyrite" -> {
                    score += features.yellowGoldRatio * 56.0 + features.specularRatio * 28.0
                }
                "galena" -> {
                    score += features.darkPixelRatio * 22.0 + features.specularRatio * 56.0
                }
                "magnetite" -> {
                    score += features.darkPixelRatio * 44.0 + features.specularRatio * 22.0
                }
                "hematite" -> {
                    score += features.redRustRatio * 58.0 + features.darkPixelRatio * 12.0
                }
                "limonite" -> {
                    score += features.redRustRatio * 34.0 + features.yellowGoldRatio * 38.0
                }
                "chlorite" -> {
                    score += features.greenRatio * 66.0 + features.foliationAnisotropy * 24.0
                }
                "kaolinite" -> {
                    score += features.lightPixelRatio * 32.0 + (1f - features.specularRatio) * 18.0 +
                        (1f - features.edgeDensity) * 18.0
                }
                "epidote" -> {
                    score += features.greenRatio * 58.0 + features.yellowGoldRatio * 22.0
                }
                "gypsum" -> {
                    score += features.lightPixelRatio * 32.0 + (1f - features.edgeDensity) * 14.0
                }
            }

            // Apply Supplementary Field Tests (high diagnostic power per Simon & Schuster key)
            if (supplementaryTests.hasAnyInput()) {
                val hcl = supplementaryTests.hclReaction.lowercase()
                val hard = supplementaryTests.hardness.lowercase()
                val mag = supplementaryTests.magnetism.lowercase()
                val streak = supplementaryTests.streak.lowercase()
                val sg = supplementaryTests.specificGravity.lowercase()

                if (hcl.contains("kuat")) {
                    if (m.id == "calcite") score += 55.0 else if (m.id == "dolomite") score += 20.0 else score -= 22.0
                } else if (hcl.contains("lemah")) {
                    if (m.id == "dolomite") score += 48.0 else if (m.id == "calcite") score += 16.0
                } else if (hcl.contains("tidak")) {
                    if (m.id == "calcite") score -= 42.0
                }

                if (hard.contains("keras") || hard.contains(">5.5")) {
                    if (m.id in listOf("quartz", "orthoclase", "plagioclase", "pyrite", "olivine", "epidote", "magnetite", "hematite")) score += 26.0
                    if (m.id in listOf("calcite", "gypsum", "kaolinite", "chlorite", "muscovite", "biotite")) score -= 28.0
                } else if (hard.contains("sangat lunak") || hard.contains("<2.5")) {
                    if (m.id in listOf("gypsum", "kaolinite", "chlorite", "muscovite")) score += 36.0
                    if (m.id in listOf("quartz", "orthoclase", "pyrite")) score -= 35.0
                } else if (hard.contains("lunak")) {
                    if (m.id in listOf("calcite", "biotite", "galena", "dolomite")) score += 24.0
                }

                if (mag.contains("kuat")) {
                    if (m.id == "magnetite") score += 65.0 else score -= 14.0
                } else if (mag.contains("lemah")) {
                    if (m.id in listOf("magnetite", "hematite", "pyroxene")) score += 18.0
                }

                if (streak.contains("merah")) {
                    if (m.id == "hematite") score += 56.0
                } else if (streak.contains("kuning")) {
                    if (m.id == "limonite") score += 48.0
                } else if (streak.contains("hitam")) {
                    if (m.id in listOf("pyrite", "chalcopyrite", "magnetite", "galena")) score += 34.0
                }

                if (sg.contains("berat")) {
                    if (m.isMetallic) score += 28.0
                }
            }

            rawMineralScores[m.id] = score.coerceIn(5.0, 98.0)
        }

        val maxMinScore = rawMineralScores.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val topMinerals = GeologicalKnowledgeDatabase.minerals
            .map { ref ->
                val raw = rawMineralScores[ref.id] ?: 10.0
                val norm = ((raw / maxMinScore) * if (supplementaryTests.hasAnyInput()) 88.0 else 72.0)
                    .roundToInt().coerceIn(12, 95)
                MineralCandidate(
                    name = ref.name,
                    formula = ref.formula,
                    category = ref.category,
                    confidence = norm,
                    luster = ref.luster,
                    crystalHabit = ref.crystalHabit,
                    visualNotes = ref.description
                )
            }
            .sortedByDescending { it.confidence }
            .take(5)

        val topMineralNames = topMinerals.take(3).map { it.name }.toSet()

        // 2. Score 15 rock classifications using petrological Color Index (CI) + texture + structure
        val rawRockScores = GeologicalKnowledgeDatabase.rocks.mapIndexed { idx, rock ->
            var score = 15.0

            when (rock.id) {
                "granit" -> {
                    // Felsic (light + pink) + coarse phaneritic + speckled + non-foliated
                    score += features.lightPixelRatio * 24.0 + features.pinkFeldsparRatio * 34.0 +
                        features.coarseGrainScore * 28.0 + features.colorHeterogeneity * 22.0
                    if (features.foliationAnisotropy > 0.22f) score -= 18.0
                    if (features.darkPixelRatio > 0.55f) score -= 24.0
                }
                "diorit" -> {
                    // Intermediate salt-and-pepper (CI ~35-55%) + coarse phaneritic + high contrast
                    val ciMatch = (1f - abs(features.darkPixelRatio - 0.44f) * 2.2f).coerceIn(0f, 1f)
                    score += ciMatch * 30.0 + features.colorHeterogeneity * 32.0 + features.coarseGrainScore * 24.0
                    if (features.pinkFeldsparRatio > 0.18f) score -= 12.0
                }
                "gabro" -> {
                    // Mafic (CI > 55%) + coarse phaneritic
                    score += features.darkPixelRatio * 42.0 + features.coarseGrainScore * 32.0
                    if (features.lightPixelRatio > 0.45f) score -= 24.0
                }
                "basalt" -> {
                    // Mafic (CI > 55%) + aphanitic fine OR vesicular
                    score += features.darkPixelRatio * 46.0 + (1f - features.coarseGrainScore) * 26.0 +
                        features.vesicularScore * 24.0
                    if (features.foliationAnisotropy > 0.22f) score -= 16.0
                    if (features.lightPixelRatio > 0.42f) score -= 24.0
                }
                "andesit" -> {
                    // Intermediate gray + porphyritic/aphanitic
                    score += features.midGrayRatio * 38.0 + (1f - features.coarseGrainScore) * 16.0 +
                        features.colorHeterogeneity * 16.0
                    if (features.yellowGoldRatio > 0.28f || features.redRustRatio > 0.30f) score -= 12.0
                }
                "riolit" -> {
                    // Felsic light/pink + aphanitic fine
                    score += features.lightPixelRatio * 28.0 + features.pinkFeldsparRatio * 28.0 +
                        (1f - features.coarseGrainScore) * 26.0
                    if (features.darkPixelRatio > 0.45f) score -= 22.0
                }
                "batupasir" -> {
                    // Clastic sandy ochre/red-brown/buff + medium-fine granular
                    score += features.yellowGoldRatio * 34.0 + features.redRustRatio * 30.0 +
                        features.edgeDensity * 18.0 + (1f - features.specularRatio) * 12.0
                    if (features.darkPixelRatio > 0.65f) score -= 18.0
                }
                "batulempung" -> {
                    // Very fine earthy dull + low edge density + low specular
                    score += (1f - features.edgeDensity) * 34.0 + (1f - features.specularRatio) * 24.0 +
                        features.midGrayRatio * 14.0 + features.yellowGoldRatio * 12.0
                    if (features.coarseGrainScore > 0.48f) score -= 22.0
                }
                "konglomerat" -> {
                    // Very heterogeneous coarse rounded clasts
                    score += features.colorHeterogeneity * 38.0 + features.coarseGrainScore * 34.0 +
                        features.yellowGoldRatio * 12.0
                }
                "batugamping" -> {
                    // Light/buff/pale gray + fine-medium dull-crystalline
                    score += features.lightPixelRatio * 32.0 + features.midGrayRatio * 16.0 +
                        (1f - features.coarseGrainScore) * 18.0 + (1f - features.specularRatio) * 10.0
                    if (features.darkPixelRatio > 0.55f) score -= 20.0
                }
                "sekis" -> {
                    // Strong foliation + micaceous sheen (specular) or chlorite green
                    score += features.foliationAnisotropy * 56.0 + features.specularRatio * 28.0 +
                        features.greenRatio * 18.0
                }
                "gneiss" -> {
                    // Banded foliation + high light/dark contrast + coarse
                    score += features.foliationAnisotropy * 50.0 + features.colorHeterogeneity * 34.0 +
                        features.coarseGrainScore * 18.0
                }
                "marmer" -> {
                    // Very light/white sugary crystalline + slight specular glint
                    score += features.lightPixelRatio * 42.0 + features.specularRatio * 18.0 +
                        (1f - features.colorHeterogeneity) * 10.0
                    if (features.darkPixelRatio > 0.40f) score -= 24.0
                }
                "kuarsit" -> {
                    // Light/pale + dense crystalline + glassy luster + non-foliated
                    score += features.lightPixelRatio * 36.0 + features.specularRatio * 16.0 +
                        (1f - features.foliationAnisotropy) * 12.0
                    if (features.darkPixelRatio > 0.45f) score -= 22.0
                }
                "sabak" -> {
                    // Dark/blue-gray + planar foliation + very fine aphanitic + dull
                    score += features.darkPixelRatio * 30.0 + features.midGrayRatio * 18.0 +
                        features.foliationAnisotropy * 38.0 + (1f - features.coarseGrainScore) * 24.0
                }
            }

            // Paragenetic mineral consistency
            val mineralOverlap = rock.keyMinerals.count { km ->
                topMineralNames.any { tm -> tm.contains(km, ignoreCase = true) || km.contains(tm, ignoreCase = true) }
            }
            score += mineralOverlap * 6.0

            // Blend with LiteRT neural network probabilities if custom .tflite model is loaded
            if (liteRtProbs != null && idx < liteRtProbs.size) {
                score = score * 0.25 + (liteRtProbs[idx] * 100.0) * 0.75
            }

            // Supplementary field test refinement (crucial for resolving visual look-alikes!)
            if (supplementaryTests.hasAnyInput()) {
                val hcl = supplementaryTests.hclReaction.lowercase()
                val hard = supplementaryTests.hardness.lowercase()
                val mag = supplementaryTests.magnetism.lowercase()

                if (hcl.contains("kuat")) {
                    if (rock.id in listOf("batugamping", "marmer")) score += 48.0 else score -= 24.0
                } else if (hcl.contains("tidak")) {
                    if (rock.id in listOf("batugamping", "marmer")) score -= 34.0
                }

                if (hard.contains("keras") || hard.contains(">5.5")) {
                    if (rock.id in listOf("kuarsit", "granit", "riolit", "basalt", "gneiss", "andesit", "diorit", "gabro")) score += 24.0
                    if (rock.id in listOf("batugamping", "marmer", "batulempung", "sabak")) score -= 28.0
                } else if (hard.contains("sangat lunak") || hard.contains("lunak")) {
                    if (rock.id in listOf("batulempung", "batugamping", "marmer", "sabak", "sekis")) score += 26.0
                    if (rock.id in listOf("kuarsit", "granit", "riolit", "basalt")) score -= 30.0
                }

                if (mag.contains("kuat") || mag.contains("lemah")) {
                    if (rock.id in listOf("basalt", "gabro", "andesit")) score += 22.0
                }
            }

            rock to score.coerceAtLeast(1.0)
        }

        // Softmax-like temperature calibration for realistic probability distribution
        val maxScore = rawRockScores.maxOf { it.second }
        val expScores = rawRockScores.map { (rock, s) -> rock to exp((s - maxScore) / 14.0) }
        val sumExp = expScores.sumOf { it.second }.coerceAtLeast(1e-6)

        val rockPredictions = expScores
            .map { (rock, e) ->
                val probPct = ((e / sumExp) * 100.0).roundToInt().coerceIn(5, 95)
                RockPrediction(
                    rockName = rock.name,
                    rockGroup = rock.group,
                    confidence = probPct,
                    petrologyDescription = rock.petrologyDescription,
                    mineralAssociation = rock.keyMinerals.joinToString(", "),
                    geologicalOrigin = rock.geologicalOrigin
                )
            }
            .sortedByDescending { it.confidence }

        val topRock = rockPredictions.first()
        val secondRock = rockPredictions.getOrNull(1)
        val margin = topRock.confidence - (secondRock?.confidence ?: 0)

        // Honest Scientific Calibration:
        // Pure offline visual heuristics without LiteRT weights or field tests are capped at 64%
        // so the app explicitly requests Supplementary Field Tests or Cloud Gemini Vision instead of guessing wrong!
        var overallConf = when {
            liteRtProbs != null -> topRock.confidence.coerceIn(30, 94)
            supplementaryTests.hasAnyInput() -> (topRock.confidence + 28).coerceIn(45, 92)
            else -> (topRock.confidence + 18).coerceIn(28, 64)
        }
        if (!supplementaryTests.hasAnyInput() && liteRtProbs == null && margin < 6) {
            overallConf = overallConf.coerceAtMost(56)
        }

        val isSufficient = overallConf >= confidenceThreshold && (margin >= 5 || supplementaryTests.hasAnyInput())
        val status = if (isSufficient) {
            AnalysisStatus.TERIDENTIFIKASI
        } else {
            AnalysisStatus.BELUM_DAPAT_DITENTUKAN
        }

        val recommendedTests = buildList {
            val rockRef = GeologicalKnowledgeDatabase.findRockByName(topRock.rockName)
            rockRef?.distinguishingTests?.forEach { add(it) }
            if (features.lightPixelRatio > 0.40f) {
                add("Uji tetes HCl 10% (kalsit/batugamping/marmer berbuih vs kuarsa/kuarsit tidak bereaksi)")
                add("Uji kekerasan Mohs (kaca >5.5 vs pisau/koin ~3)")
            }
            if (features.darkPixelRatio > 0.42f) {
                add("Uji magnetisme & bidang belah (membedakan basalt/gabro vs sabak)")
            }
            if (liteRtProbs == null) {
                add("Tip akurasi tinggi: aktifkan mode 'Hybrid — Cloud Gemini Vision' di Pengaturan atau lengkapi Uji Tambahan di bawah")
            }
        }.distinct().take(4)

        val consistencyNote = if (status == AnalysisStatus.TERIDENTIFIKASI) {
            "Asosiasi mineral (${topRock.mineralAssociation}) konsisten dengan ${topRock.rockGroup.displayName}."
        } else {
            "Mode Offline heuristik tidak dapat memastikan antara ${topRock.rockName} dan ${secondRock?.rockName ?: "kandidat lain"} dari foto saja. Lengkapi Uji Tambahan Lapangan atau aktifkan Cloud Gemini Vision di Pengaturan untuk akurasi jauh lebih tinggi."
        }

        val finalPrimary = topRock.copy(
            confidence = overallConf,
            petrologyDescription = if (status == AnalysisStatus.TERIDENTIFIKASI) {
                topRock.petrologyDescription
            } else {
                "Kandidat sementara: ${topRock.rockName} (${topRock.rockGroup.displayName}). ${topRock.petrologyDescription}"
            }
        )

        return KnowledgeInferenceOutput(
            mineralCandidates = topMinerals,
            primaryRock = finalPrimary,
            alternativeRocks = rockPredictions.drop(1).take(3),
            overallConfidence = overallConf,
            status = status,
            recommendedTests = recommendedTests,
            consistencyNote = consistencyNote
        )
    }
}

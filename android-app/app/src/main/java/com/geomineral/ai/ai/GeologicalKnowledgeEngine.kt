package com.geomineral.ai.ai

import com.geomineral.ai.data.GeologicalKnowledgeDatabase
import com.geomineral.ai.model.AnalysisStatus
import com.geomineral.ai.model.MineralCandidate
import com.geomineral.ai.model.MineralReference
import com.geomineral.ai.model.RockPrediction
import com.geomineral.ai.model.RockReference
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
 * Tahap 5, 6, 7 Pipeline (Versi Penuh — Evaluasi Terstruktur 48 Mineral & 37 Batuan):
 * Menggunakan profil petrologi & sifat fisik diagnostik kompilasi
 * Simon & Schuster's Guide to Rocks and Minerals (1978, ISBN 9780671244170).
 */
object GeologicalKnowledgeEngine {

    fun evaluate(
        features: ExtractedVisualFeatures,
        supplementaryTests: SupplementaryFieldTests = SupplementaryFieldTests(),
        confidenceThreshold: Int = 68,
        liteRtProbs: FloatArray? = null
    ): KnowledgeInferenceOutput {

        // 1. Attribute-based scoring across all 48 minerals
        val rawMineralScores = mutableMapOf<String, Double>()
        for (m in GeologicalKnowledgeDatabase.minerals) {
            rawMineralScores[m.id] = scoreMineral(m, features, supplementaryTests)
        }

        val maxMinScore = rawMineralScores.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val topMinerals = GeologicalKnowledgeDatabase.minerals
            .map { ref ->
                val raw = rawMineralScores[ref.id] ?: 10.0
                val norm = ((raw / maxMinScore) * if (supplementaryTests.hasAnyInput()) 90.0 else 72.0)
                    .roundToInt().coerceIn(12, 95)
                MineralCandidate(
                    name = ref.name,
                    formula = ref.formula,
                    category = "${ref.category} • ${ref.chemicalClass}",
                    confidence = norm,
                    luster = ref.luster,
                    crystalHabit = "${ref.crystalHabit} (${ref.crystalSystem})",
                    visualNotes = "${ref.description} [Mohs ${ref.mohsHardness}; ${ref.cleavageFracture}]"
                )
            }
            .sortedByDescending { it.confidence }
            .take(5)

        val topMineralNames = topMinerals.take(4).map { it.name }.toSet()

        // 2. Attribute-based petrological scoring across all 37 rocks
        val rawRockScores = GeologicalKnowledgeDatabase.rocks.mapIndexed { idx, rock ->
            var score = scoreRock(rock, features, topMineralNames, supplementaryTests)

            // Blend with LiteRT neural network probabilities if custom .tflite model is bundled
            if (liteRtProbs != null && idx < liteRtProbs.size) {
                score = score * 0.25 + (liteRtProbs[idx] * 100.0) * 0.75
            }

            rock to score.coerceAtLeast(1.0)
        }

        // Softmax temperature calibration
        val maxScore = rawRockScores.maxOf { it.second }
        val expScores = rawRockScores.map { (rock, s) -> rock to exp((s - maxScore) / 13.0) }
        val sumExp = expScores.sumOf { it.second }.coerceAtLeast(1e-6)

        val rockPredictions = expScores
            .map { (rock, e) ->
                val probPct = ((e / sumExp) * 100.0).roundToInt().coerceIn(4, 95)
                RockPrediction(
                    rockName = rock.name,
                    rockGroup = rock.group,
                    confidence = probPct,
                    petrologyDescription = "${rock.petrologyDescription} (${rock.bookRefSection})",
                    mineralAssociation = rock.keyMinerals.joinToString(", "),
                    geologicalOrigin = rock.geologicalOrigin
                )
            }
            .sortedByDescending { it.confidence }

        val topRock = rockPredictions.first()
        val secondRock = rockPredictions.getOrNull(1)
        val margin = topRock.confidence - (secondRock?.confidence ?: 0)

        // Conservative calibration when offline without LiteRT neural weights
        var overallConf = when {
            liteRtProbs != null -> topRock.confidence.coerceIn(30, 94)
            supplementaryTests.hasAnyInput() -> (topRock.confidence + 32).coerceIn(48, 92)
            else -> (topRock.confidence + 20).coerceIn(28, 64)
        }
        if (!supplementaryTests.hasAnyInput() && liteRtProbs == null && margin < 5) {
            overallConf = overallConf.coerceAtMost(56)
        }

        val isSufficient = overallConf >= confidenceThreshold && (margin >= 4 || supplementaryTests.hasAnyInput())
        val status = if (isSufficient) {
            AnalysisStatus.TERIDENTIFIKASI
        } else {
            AnalysisStatus.BELUM_DAPAT_DITENTUKAN
        }

        val recommendedTests = buildList {
            val rockRef = GeologicalKnowledgeDatabase.findRockByName(topRock.rockName)
            rockRef?.distinguishingTests?.forEach { add(it) }
            if (features.lightPixelRatio > 0.40f) {
                add("Uji tetes HCl 10% (batugamping/marmer/kalsit berbuih vs kuarsit/riolit tidak bereaksi)")
                add("Uji kekerasan Mohs (kuku <2.5, koin ~3, pisau ~5.5, kaca >5.5)")
            }
            if (features.darkPixelRatio > 0.45f) {
                add("Uji berat jenis relatif & magnetisme (batubara sangat ringan vs basalt/gabro berat vs magnetit magnetik)")
            }
            if (liteRtProbs == null) {
                add("Tip akurasi visual maksimal: aktifkan 'Hybrid — Cloud Gemini Vision' di Pengaturan atau lengkapi Uji Tambahan di bawah")
            }
        }.distinct().take(4)

        val consistencyNote = if (status == AnalysisStatus.TERIDENTIFIKASI) {
            "Asosiasi mineral (${topRock.mineralAssociation}) & sifat fisik konsisten dengan ${topRock.rockName} (${topRock.rockGroup.displayName})."
        } else {
            "Database offline (${GeologicalKnowledgeDatabase.rocks.size} batuan, ${GeologicalKnowledgeDatabase.minerals.size} mineral) menyaring kandidat terkuat: ${topRock.rockName} vs ${secondRock?.rockName ?: "kandidat lain"}. Lengkapi Uji Tambahan Lapangan untuk memastikan."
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

    private fun scoreMineral(
        m: MineralReference,
        f: ExtractedVisualFeatures,
        tests: SupplementaryFieldTests
    ): Double {
        var score = 12.0
        val colorBlob = m.colors.joinToString(" ").lowercase()

        // Color matching
        if (colorBlob.contains("putih") || colorBlob.contains("bening") || colorBlob.contains("krem")) {
            score += f.lightPixelRatio * 28.0
        }
        if (colorBlob.contains("abu")) {
            score += f.midGrayRatio * 26.0
        }
        if (colorBlob.contains("hitam") || colorBlob.contains("gelap")) {
            score += f.darkPixelRatio * 30.0
        }
        if (colorBlob.contains("merah muda") || colorBlob.contains("salmon")) {
            score += f.pinkFeldsparRatio * 55.0
        }
        if (colorBlob.contains("merah") || colorBlob.contains("karat") || colorBlob.contains("tembaga") || colorBlob.contains("coklat")) {
            score += f.redRustRatio * 38.0
        }
        if (colorBlob.contains("kuning") || colorBlob.contains("emas") || colorBlob.contains("madu")) {
            score += f.yellowGoldRatio * 48.0
        }
        if (colorBlob.contains("hijau")) {
            score += f.greenRatio * 58.0
        }

        // Luster / metallic / foliation cues
        if (m.isMetallic) {
            score += f.specularRatio * 34.0
            if (f.specularRatio < 0.05f) score -= 12.0
        } else {
            if (m.luster.contains("kaca", ignoreCase = true) || m.luster.contains("mutiara", ignoreCase = true)) {
                score += f.specularRatio * 14.0
            } else if (m.luster.contains("tanah", ignoreCase = true) || m.luster.contains("kusam", ignoreCase = true)) {
                score += (1f - f.specularRatio) * 14.0
            }
        }

        if (m.crystalHabit.contains("lembar", ignoreCase = true) || m.crystalHabit.contains("sisik", ignoreCase = true)) {
            score += f.foliationAnisotropy * 24.0
        }

        // Slight prior boost for very common rock-forming minerals when no physical tests exist yet
        if (!tests.hasAnyInput() && m.id in listOf("quartz", "orthoclase", "plagioclase", "calcite", "biotite", "muscovite", "hornblende", "pyroxene", "olivine", "pyrite", "hematite", "limonite", "chlorite", "kaolinite")) {
            score += 6.0
        }

        // High-precision diagnostic scoring from Supplementary Field Tests (Simon & Schuster key)
        if (tests.hasAnyInput()) {
            val hcl = tests.hclReaction.lowercase()
            val hard = tests.hardness.lowercase()
            val mag = tests.magnetism.lowercase()
            val streak = tests.streak.lowercase()
            val sg = tests.specificGravity.lowercase()

            // 1. HCl Reaction
            val mHcl = m.hclReaction.lowercase()
            if (hcl.contains("kuat")) {
                if (mHcl.contains("kuat")) score += 52.0
                else if (mHcl.contains("lemah")) score += 16.0
                else score -= 26.0
            } else if (hcl.contains("lemah")) {
                if (mHcl.contains("lemah")) score += 46.0
                else if (mHcl.contains("kuat")) score += 14.0
                else score -= 12.0
            } else if (hcl.contains("tidak")) {
                if (mHcl.contains("kuat")) score -= 45.0
            }

            // 2. Mohs Hardness range
            if (hard.contains("sangat lunak") || hard.contains("<2.5")) {
                if (m.mohsMin <= 2.5f) score += 34.0 else if (m.mohsMin >= 5.0f) score -= 32.0
            } else if (hard.contains("lunak") && !hard.contains("sangat")) {
                if (m.mohsMin <= 3.8f && m.mohsMax >= 2.3f) score += 28.0 else if (m.mohsMin >= 6.0f) score -= 28.0
            } else if (hard.contains("sedang")) {
                if (m.mohsMin <= 5.8f && m.mohsMax >= 3.3f) score += 24.0
            } else if (hard.contains("keras") || hard.contains(">5.5")) {
                if (m.mohsMax >= 5.5f) score += 30.0 else if (m.mohsMax <= 3.5f) score -= 32.0
            }

            // 3. Magnetism
            val mMag = m.magnetism.lowercase()
            if (mag.contains("kuat")) {
                if (mMag.contains("kuat")) score += 65.0 else score -= 22.0
            } else if (mag.contains("lemah")) {
                if (mMag.contains("lemah") || mMag.contains("kuat")) score += 22.0
            } else if (mag.contains("non")) {
                if (mMag.contains("kuat")) score -= 36.0
            }

            // 4. Streak color
            val mStreak = m.streak.lowercase()
            if (streak.contains("merah")) {
                if (mStreak.contains("merah")) score += 52.0 else score -= 14.0
            } else if (streak.contains("kuning")) {
                if (mStreak.contains("kuning")) score += 48.0 else score -= 10.0
            } else if (streak.contains("hitam")) {
                if (mStreak.contains("hitam") || mStreak.contains("abu-abu timbal") || mStreak.contains("coklat tua")) score += 36.0
                else if (mStreak.contains("putih")) score -= 18.0
            } else if (streak.contains("putih")) {
                if (mStreak.contains("putih")) score += 16.0 else if (mStreak.contains("hitam")) score -= 20.0
            }

            // 5. Specific Gravity
            if (sg.contains("berat")) {
                if (m.sgTypical >= 3.7f) score += 30.0 else if (m.sgTypical <= 2.5f) score -= 22.0
            } else if (sg.contains("ringan")) {
                if (m.sgTypical <= 2.5f) score += 28.0 else if (m.sgTypical >= 4.0f) score -= 26.0
            }
        }

        return score.coerceIn(2.0, 120.0)
    }

    private fun scoreRock(
        rock: RockReference,
        f: ExtractedVisualFeatures,
        topMineralNames: Set<String>,
        tests: SupplementaryFieldTests
    ): Double {
        var score = 18.0

        // 1. Petrological Color Index (CI / Dark Ratio) closeness
        val ciDiff = abs(f.darkPixelRatio - rock.targetDarkRatio)
        score += (1f - (ciDiff * 1.45f).coerceIn(0f, 1f)) * 28.0

        // 2. Multi-scale Grain Size closeness
        val grainDiff = abs(f.coarseGrainScore - rock.targetCoarseScore)
        score += (1f - (grainDiff * 1.4f).coerceIn(0f, 1f)) * 22.0

        // 3. Hue tags matching
        for (tag in rock.colorHueTags) {
            when (tag) {
                "white" -> score += f.lightPixelRatio * 14.0
                "gray" -> score += f.midGrayRatio * 14.0
                "dark" -> score += f.darkPixelRatio * 14.0
                "pink" -> score += f.pinkFeldsparRatio * 30.0
                "red_rust" -> score += f.redRustRatio * 24.0
                "yellow_ochre" -> score += f.yellowGoldRatio * 24.0
                "green" -> score += f.greenRatio * 34.0
            }
        }

        // 4. Structural & textural hallmarks
        if (rock.prefersFoliated) {
            score += f.foliationAnisotropy * 38.0
            if (f.foliationAnisotropy < 0.08f) score -= 8.0
        } else if (f.foliationAnisotropy > 0.24f) {
            score -= 10.0
        }

        if (rock.prefersVesicular) {
            score += f.vesicularScore * 30.0
        }
        if (rock.prefersHeterogeneous) {
            score += f.colorHeterogeneity * 22.0
        }
        if (rock.prefersGlassyOrSpecular) {
            score += f.specularRatio * 26.0
        }

        // 5. Mineral paragenesis consistency
        val mineralOverlap = rock.keyMinerals.count { km ->
            topMineralNames.any { tm -> tm.contains(km, ignoreCase = true) || km.contains(tm, ignoreCase = true) }
        }
        score += mineralOverlap * 6.5

        // 6. Supplementary field test refinement
        if (tests.hasAnyInput()) {
            val hcl = tests.hclReaction.lowercase()
            val hard = tests.hardness.lowercase()
            val mag = tests.magnetism.lowercase()
            val sg = tests.specificGravity.lowercase()

            if (hcl.contains("kuat")) {
                if (rock.prefersCarbonateHcl) score += 48.0 else score -= 24.0
            } else if (hcl.contains("lemah")) {
                if (rock.id == "dolostone") score += 44.0 else if (rock.prefersCarbonateHcl) score += 20.0
            } else if (hcl.contains("tidak")) {
                if (rock.prefersCarbonateHcl) score -= 34.0
            }

            if (hard.contains("keras") || hard.contains(">5.5")) {
                if (rock.isHardRock) score += 24.0
                if (rock.isSoftRock) score -= 28.0
            } else if (hard.contains("sangat lunak") || hard.contains("lunak")) {
                if (rock.isSoftRock) score += 26.0
                if (rock.isHardRock) score -= 28.0
            }

            if (mag.contains("kuat") || mag.contains("lemah")) {
                if (rock.isMagneticPossible) score += 24.0
            }

            if (sg.contains("ringan")) {
                if (rock.id in listOf("pumis", "batubara", "tuf")) score += 38.0
                if (rock.id in listOf("gabro", "peridotit", "basalt", "skarn")) score -= 24.0
            } else if (sg.contains("berat")) {
                if (rock.id in listOf("gabro", "peridotit", "basalt", "skarn", "amfibolit")) score += 22.0
                if (rock.id in listOf("pumis", "batubara")) score -= 32.0
            }
        }

        return score
    }
}

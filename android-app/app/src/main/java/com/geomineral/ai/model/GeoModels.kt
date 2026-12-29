package com.geomineral.ai.model

enum class RockGroup(val displayName: String, val englishName: String) {
    BEKU("Batuan Beku", "Igneous"),
    SEDIMEN("Batuan Sedimen", "Sedimentary"),
    METAMORF("Batuan Metamorf", "Metamorphic"),
    TIDAK_PASTI("Belum Dapat Ditentukan", "Undetermined")
}

enum class AnalysisStatus(val displayName: String) {
    TERIDENTIFIKASI("Teridentifikasi"),
    BELUM_DAPAT_DITENTUKAN("Belum Dapat Ditentukan — Perlu Pengujian Tambahan")
}

enum class AnalysisMode(val displayName: String, val subtitle: String) {
    LOCAL_OFFLINE(
        "Offline — Local AI Engine",
        "Analisis fitur visual lokal + LiteRT + Geological Knowledge DB"
    ),
    CLOUD_GEMINI(
        "Hybrid — Cloud Gemini Vision",
        "Analisis lanjutan multimodal online (fallback otomatis ke lokal jika offline)"
    ),
    CLOUD_FASTAPI(
        "Hybrid — Server FastAPI/PyTorch",
        "Analisis server REST API khusus (fallback otomatis ke lokal jika offline)"
    )
}

data class ImageQualityResult(
    val sharpnessScore: Float,       // 0..100
    val brightnessScore: Float,      // 0..100
    val contrastScore: Float,        // 0..100
    val isAcceptable: Boolean,
    val statusLabel: String,
    val warnings: List<String> = emptyList()
)

/**
 * 8 karakteristik visual sesuai Spesifikasi Teknis GeoMineral AI Bagian 1.
 */
data class VisualCharacteristics(
    val primarySecondaryColor: String,
    val rockTexture: String,
    val relativeGrainSize: String,
    val crystalHabit: String,
    val rockStructure: String,
    val mineralDistribution: String,
    val alterationFeatures: String,
    val metallicNonMetallic: String
)

data class MineralCandidate(
    val name: String,
    val formula: String,
    val category: String,            // Mineral Utama, Mineral Bijih, Mineral Alterasi
    val confidence: Int,             // 0..100
    val luster: String,
    val crystalHabit: String,
    val visualNotes: String
)

data class RockPrediction(
    val rockName: String,
    val rockGroup: RockGroup,
    val confidence: Int,             // 0..100
    val petrologyDescription: String,
    val mineralAssociation: String,
    val geologicalOrigin: String
)

data class SupplementaryFieldTests(
    val streak: String = "",
    val hardness: String = "",
    val hclReaction: String = "",
    val magnetism: String = "",
    val specificGravity: String = "",
    val additionalNotes: String = ""
) {
    fun hasAnyInput(): Boolean =
        streak.isNotBlank() ||
            hardness.isNotBlank() ||
            hclReaction.isNotBlank() ||
            magnetism.isNotBlank() ||
            specificGravity.isNotBlank()
}

data class PipelineStepLog(
    val stepName: String,
    val status: String,              // "Selesai", "Peringatan", "Perlu Uji Tambahan"
    val detail: String
)

data class VerifiedSampleLabel(
    val isVerified: Boolean = false,
    val verifiedRockName: String = "",
    val verifiedRockGroup: RockGroup = RockGroup.TIDAK_PASTI,
    val verifiedMinerals: String = "",
    val referenceSource: String = "Koleksi Sampel Sendiri",
    val verifierName: String = "",
    val verifiedAtMillis: Long = 0L
)

data class GeoAnalysisResult(
    val sampleCode: String,
    val timestampMillis: Long,
    val imagePath: String,
    val latitude: Double?,
    val longitude: Double?,
    val fieldLocationName: String,
    val fieldNotes: String,
    val engineUsed: String,
    val qualityResult: ImageQualityResult,
    val visualCharacteristics: VisualCharacteristics,
    val mineralCandidates: List<MineralCandidate>,
    val primaryRock: RockPrediction,
    val alternativeRocks: List<RockPrediction>,
    val overallConfidence: Int,
    val status: AnalysisStatus,
    val scientificLimitationNote: String,
    val recommendedTests: List<String>,
    val supplementaryTests: SupplementaryFieldTests = SupplementaryFieldTests(),
    val pipelineLogs: List<PipelineStepLog> = emptyList(),
    val verifiedLabel: VerifiedSampleLabel? = null
)

data class MineralReference(
    val id: String,
    val name: String,
    val formula: String,
    val category: String,
    val chemicalClass: String = "Silikat",
    val crystalSystem: String = "-",
    val cleavageFracture: String = "-",
    val colors: List<String>,
    val luster: String,
    val crystalHabit: String,
    val mohsHardness: String,
    val mohsMin: Float = 5.0f,
    val mohsMax: Float = 6.0f,
    val streak: String,
    val hclReaction: String,
    val magnetism: String,
    val specificGravity: String,
    val sgTypical: Float = 2.7f,
    val isMetallic: Boolean,
    val description: String,
    val bookRefSection: String = "Simon & Schuster's Guide (1978) — Bagian I: Mineral"
)

data class RockReference(
    val id: String,
    val name: String,
    val group: RockGroup,
    val typicalColors: List<String>,
    val textures: List<String>,
    val grainSize: String,
    val structures: List<String>,
    val keyMinerals: List<String>,
    val petrologyDescription: String,
    val geologicalOrigin: String,
    val distinguishingTests: List<String>,
    // Structured petrological profile for accurate offline scoring across all 37 rocks
    val targetDarkRatio: Float = 0.35f,      // 0.05 (very light/felsic) .. 0.85 (very dark/ultramafic)
    val targetCoarseScore: Float = 0.40f,    // 0.10 (very fine/glassy) .. 0.80 (coarse phaneritic/conglomerate)
    val prefersFoliated: Boolean = false,
    val prefersVesicular: Boolean = false,
    val prefersHeterogeneous: Boolean = false,
    val prefersGlassyOrSpecular: Boolean = false,
    val prefersCarbonateHcl: Boolean = false,
    val isSoftRock: Boolean = false,         // Mohs <= 3.5 (e.g. limestone, marble, mudstone, coal, shale, serpentinite)
    val isHardRock: Boolean = false,         // Mohs >= 5.5 (e.g. granite, quartzite, chert, basalt, obsidian)
    val isMagneticPossible: Boolean = false,
    val colorHueTags: List<String> = emptyList(), // "white", "gray", "dark", "pink", "red_rust", "yellow_ochre", "green"
    val bookRefSection: String = "Simon & Schuster's Guide (1978) — Bagian II: Batuan"
)

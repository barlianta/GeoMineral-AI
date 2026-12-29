package com.geomineral.ai.ai

import android.content.Context
import android.graphics.Bitmap
import com.geomineral.ai.data.AppSettings
import com.geomineral.ai.data.GeologicalKnowledgeDatabase
import com.geomineral.ai.model.AnalysisMode
import com.geomineral.ai.model.AnalysisStatus
import com.geomineral.ai.model.GeoAnalysisResult
import com.geomineral.ai.model.PipelineStepLog
import com.geomineral.ai.model.SupplementaryFieldTests
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Orkestrator penuh Pipeline Pengenalan GeoMineral AI:
 * 1. Foto Hand Specimen
 * 2. Image Quality Control
 * 3. Deteksi Sampel & Segmentasi
 * 4. Feature Extraction (8 karakteristik visual)
 * 5. Mineral Classification & Rock Classification (Hybrid: Local/LiteRT atau Cloud AI)
 * 6. Geological Knowledge Engine
 * 7. Confidence & Consistency Check (Bukti cukup? Ya -> Hasil | Tidak -> Minta Pengujian Tambahan)
 * 8. Laporan Geologi
 */
class GeoAnalysisPipeline(context: Context) {

    private val liteRtRunner = LiteRtModelRunner(context.applicationContext)

    suspend fun runPipeline(
        bitmap: Bitmap,
        imagePath: String,
        sampleCode: String?,
        latitude: Double?,
        longitude: Double?,
        fieldLocationName: String,
        fieldNotes: String,
        settings: AppSettings,
        supplementaryTests: SupplementaryFieldTests = SupplementaryFieldTests()
    ): GeoAnalysisResult = withContext(Dispatchers.Default) {
        val logs = mutableListOf<PipelineStepLog>()
        val code = sampleCode?.takeIf { it.isNotBlank() } ?: generateSampleCode()

        // Stage 1: Input
        logs.add(
            PipelineStepLog(
                stepName = "1. Foto Hand Specimen",
                status = "Selesai",
                detail = "Resolusi ${bitmap.width}×${bitmap.height} px dimuat."
            )
        )

        // Stage 2: Image Quality Control
        val qc = ImageQualityAnalyzer.analyze(bitmap)
        logs.add(
            PipelineStepLog(
                stepName = "2. Image Quality Control",
                status = if (qc.isAcceptable) "Selesai" else "Peringatan",
                detail = "${qc.statusLabel} (Tajam ${qc.sharpnessScore.toInt()}%, Cahaya ${qc.brightnessScore.toInt()}%, Kontras ${qc.contrastScore.toInt()}%)."
            )
        )

        // Stage 3 & 4: Segmentation & Visual Feature Extraction
        val features = VisualFeatureExtractor.extract(bitmap)
        logs.add(
            PipelineStepLog(
                stepName = "3. Deteksi Sampel & Segmentasi",
                status = "Selesai",
                detail = "Foreground batuan tersegmentasi ${(features.foregroundCoverage * 100).toInt()}% (latar tepi diabaikan; warna primer: ${features.primaryColorName})."
            )
        )
        logs.add(
            PipelineStepLog(
                stepName = "4. Feature Extraction (8 Karakteristik)",
                status = "Selesai",
                detail = "Tekstur: ${features.visualCharacteristics.rockTexture}; Struktur: ${features.visualCharacteristics.rockStructure}."
            )
        )

        // Stage 5: Hybrid Classification (Cloud AI if enabled & reachable, else Local AI + LiteRT)
        val cloudCall: CloudCallResult? = withContext(Dispatchers.IO) {
            when (settings.analysisMode) {
                AnalysisMode.CLOUD_GEMINI -> CloudAiClient.analyzeWithGemini(
                    bitmap = bitmap,
                    apiKey = settings.geminiApiKey,
                    supplementaryTests = supplementaryTests,
                    confidenceThreshold = settings.confidenceThreshold
                )
                AnalysisMode.CLOUD_FASTAPI -> CloudAiClient.analyzeWithFastApi(
                    bitmap = bitmap,
                    baseUrl = settings.fastApiBaseUrl,
                    supplementaryTests = supplementaryTests,
                    confidenceThreshold = settings.confidenceThreshold
                )
                AnalysisMode.LOCAL_OFFLINE -> null
            }
        }
        val cloudResult = cloudCall?.payload

        if (cloudResult != null) {
            logs.add(
                PipelineStepLog(
                    stepName = "5. Mineral & Rock Classification (Cloud)",
                    status = "Selesai",
                    detail = "Dianalisis melalui ${cloudResult.engineLabel}."
                )
            )
            logs.add(
                PipelineStepLog(
                    stepName = "6. Geological Knowledge Engine",
                    status = "Selesai",
                    detail = "Kandidat utama: ${cloudResult.primaryRock.rockName} (${cloudResult.primaryRock.rockGroup.displayName})."
                )
            )
            logs.add(
                PipelineStepLog(
                    stepName = "7. Confidence & Consistency Check",
                    status = if (cloudResult.status == AnalysisStatus.TERIDENTIFIKASI) "Selesai" else "Perlu Uji Tambahan",
                    detail = "Keyakinan ${cloudResult.overallConfidence}% (ambang ${settings.confidenceThreshold}%)."
                )
            )

            return@withContext GeoAnalysisResult(
                sampleCode = code,
                timestampMillis = System.currentTimeMillis(),
                imagePath = imagePath,
                latitude = latitude,
                longitude = longitude,
                fieldLocationName = fieldLocationName,
                fieldNotes = fieldNotes,
                engineUsed = cloudResult.engineLabel,
                qualityResult = qc,
                visualCharacteristics = cloudResult.visualCharacteristics,
                mineralCandidates = cloudResult.mineralCandidates,
                primaryRock = cloudResult.primaryRock,
                alternativeRocks = cloudResult.alternativeRocks,
                overallConfidence = cloudResult.overallConfidence,
                status = cloudResult.status,
                scientificLimitationNote = SCIENTIFIC_LIMITATION_NOTE,
                recommendedTests = cloudResult.recommendedTests,
                supplementaryTests = supplementaryTests,
                pipelineLogs = logs
            )
        }

        // Local Offline Engine (LiteRT if .tflite bundled + Geological Knowledge Engine)
        val liteRtProbs = if (liteRtRunner.isModelAvailable) {
            liteRtRunner.predictRockProbabilities(bitmap, GeologicalKnowledgeDatabase.rocks.size)
        } else {
            null
        }

        val engineLabel = buildString {
            append("Offline — Local AI Engine")
            if (liteRtProbs != null) append(" + LiteRT")
            if (settings.analysisMode != AnalysisMode.LOCAL_OFFLINE) {
                val reason = cloudCall?.errorReason?.takeIf { it.isNotBlank() } ?: "offline"
                append(" (Fallback: $reason)")
            }
        }

        val knowledge = GeologicalKnowledgeEngine.evaluate(
            features = features,
            supplementaryTests = supplementaryTests,
            confidenceThreshold = settings.confidenceThreshold,
            liteRtProbs = liteRtProbs
        )

        logs.add(
            PipelineStepLog(
                stepName = "5. Mineral & Rock Classification (Lokal)",
                status = "Selesai",
                detail = "${knowledge.mineralCandidates.size} kandidat mineral & 3 kelompok batuan dievaluasi ($engineLabel)."
            )
        )
        logs.add(
            PipelineStepLog(
                stepName = "6. Geological Knowledge Engine",
                status = "Selesai",
                detail = knowledge.consistencyNote
            )
        )
        logs.add(
            PipelineStepLog(
                stepName = "7. Confidence & Consistency Check",
                status = if (knowledge.status == AnalysisStatus.TERIDENTIFIKASI) "Selesai" else "Perlu Uji Tambahan",
                detail = "Keyakinan ${knowledge.overallConfidence}% vs ambang ${settings.confidenceThreshold}%. " +
                    if (knowledge.status == AnalysisStatus.TERIDENTIFIKASI) "Bukti cukup." else "Bukti belum cukup — minta pengujian tambahan."
            )
        )

        GeoAnalysisResult(
            sampleCode = code,
            timestampMillis = System.currentTimeMillis(),
            imagePath = imagePath,
            latitude = latitude,
            longitude = longitude,
            fieldLocationName = fieldLocationName,
            fieldNotes = fieldNotes,
            engineUsed = engineLabel,
            qualityResult = qc,
            visualCharacteristics = features.visualCharacteristics,
            mineralCandidates = knowledge.mineralCandidates,
            primaryRock = knowledge.primaryRock,
            alternativeRocks = knowledge.alternativeRocks,
            overallConfidence = knowledge.overallConfidence,
            status = knowledge.status,
            scientificLimitationNote = SCIENTIFIC_LIMITATION_NOTE,
            recommendedTests = knowledge.recommendedTests,
            supplementaryTests = supplementaryTests,
            pipelineLogs = logs
        )
    }

    private fun generateSampleCode(): String {
        val fmt = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        return "GM-${fmt.format(Date())}"
    }

    companion object {
        const val SCIENTIFIC_LIMITATION_NOTE =
            "Batasan ilmiah: Foto hand specimen tidak dapat memastikan komposisi mineral secara lengkap. " +
                "Mineral yang mirip secara visual memerlukan verifikasi pengujian tambahan seperti warna gores (streak), " +
                "kekerasan Mohs (hardness), berat jenis (specific gravity), magnetisme, reaksi HCl 10%, atau analisis laboratorium (petrografi/XRD)."
    }
}

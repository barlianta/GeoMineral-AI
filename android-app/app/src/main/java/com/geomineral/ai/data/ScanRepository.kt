package com.geomineral.ai.data

import com.geomineral.ai.data.local.ScanDao
import com.geomineral.ai.data.local.ScanEntity
import com.geomineral.ai.model.GeoAnalysisResult
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedScan(
    val id: Long,
    val result: GeoAnalysisResult
)

class ScanRepository(private val dao: ScanDao) {
    private val gson = Gson()

    fun observeAllScans(): Flow<List<SavedScan>> {
        return dao.observeAllScans().map { entities ->
            entities.mapNotNull { entity ->
                runCatching {
                    SavedScan(
                        id = entity.id,
                        result = gson.fromJson(entity.resultJson, GeoAnalysisResult::class.java)
                    )
                }.getOrNull()
            }
        }
    }

    suspend fun getById(id: Long): SavedScan? {
        val entity = dao.getScanById(id) ?: return null
        return runCatching {
            SavedScan(id = entity.id, result = gson.fromJson(entity.resultJson, GeoAnalysisResult::class.java))
        }.getOrNull()
    }

    suspend fun saveResult(result: GeoAnalysisResult): Long {
        return dao.insert(toEntity(0L, result))
    }

    suspend fun updateResult(id: Long, result: GeoAnalysisResult) {
        dao.update(toEntity(id, result))
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    private fun toEntity(id: Long, result: GeoAnalysisResult): ScanEntity {
        return ScanEntity(
            id = id,
            sampleCode = result.sampleCode,
            timestampMillis = result.timestampMillis,
            imagePath = result.imagePath,
            rockName = result.primaryRock.rockName,
            rockGroup = result.primaryRock.rockGroup.displayName,
            overallConfidence = result.overallConfidence,
            analysisStatus = result.status.name,
            engineUsed = result.engineUsed,
            latitude = result.latitude,
            longitude = result.longitude,
            fieldLocationName = result.fieldLocationName,
            resultJson = gson.toJson(result)
        )
    }
}

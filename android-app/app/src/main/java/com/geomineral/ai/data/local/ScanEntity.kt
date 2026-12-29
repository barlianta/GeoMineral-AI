package com.geomineral.ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_records")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sampleCode: String,
    val timestampMillis: Long,
    val imagePath: String,
    val rockName: String,
    val rockGroup: String,
    val overallConfidence: Int,
    val analysisStatus: String,
    val engineUsed: String,
    val latitude: Double?,
    val longitude: Double?,
    val fieldLocationName: String,
    val resultJson: String
)

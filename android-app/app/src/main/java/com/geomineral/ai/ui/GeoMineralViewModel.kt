package com.geomineral.ai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.geomineral.ai.GeoMineralApp
import com.geomineral.ai.data.AppSettings
import com.geomineral.ai.data.SavedScan
import com.geomineral.ai.model.SupplementaryFieldTests
import com.geomineral.ai.model.VerifiedSampleLabel
import com.geomineral.ai.util.ImageStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GeoMineralViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GeoMineralApp
    private val repository = app.scanRepository
    private val settingsRepo = app.settingsRepository
    private val pipeline = app.analysisPipeline

    val history: StateFlow<List<SavedScan>> = repository.observeAllScans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _settings = MutableStateFlow(settingsRepo.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _currentScan = MutableStateFlow<SavedScan?>(null)
    val currentScan: StateFlow<SavedScan?> = _currentScan.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectScan(scan: SavedScan) {
        _currentScan.value = scan
    }

    fun updateSettings(newSettings: AppSettings) {
        settingsRepo.save(newSettings)
        _settings.value = newSettings
        _statusMessage.value = "Pengaturan disimpan."
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            repository.deleteById(id)
            if (_currentScan.value?.id == id) {
                _currentScan.value = null
            }
        }
    }

    fun analyzeSpecimen(
        imagePath: String,
        sampleCode: String,
        latitude: Double?,
        longitude: Double?,
        fieldLocationName: String,
        fieldNotes: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    ImageStorageHelper.loadScaledBitmap(imagePath, 1280)
                }
                if (bitmap == null) {
                    _statusMessage.value = "Gagal membaca file foto sampel."
                    _isAnalyzing.value = false
                    return@launch
                }
                val result = pipeline.runPipeline(
                    bitmap = bitmap,
                    imagePath = imagePath,
                    sampleCode = sampleCode,
                    latitude = latitude,
                    longitude = longitude,
                    fieldLocationName = fieldLocationName,
                    fieldNotes = fieldNotes,
                    settings = _settings.value
                )
                bitmap.recycle()
                val newId = repository.saveResult(result)
                _currentScan.value = SavedScan(id = newId, result = result)
                onComplete()
            } catch (e: Exception) {
                _statusMessage.value = "Terjadi kesalahan analisis: ${e.localizedMessage ?: "Unknown"}"
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun reEvaluateWithSupplementaryTests(scan: SavedScan, tests: SupplementaryFieldTests) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val old = scan.result
                val bitmap = withContext(Dispatchers.IO) {
                    ImageStorageHelper.loadScaledBitmap(old.imagePath, 1280)
                }
                if (bitmap == null) {
                    _statusMessage.value = "Foto sampel asli tidak ditemukan."
                    _isAnalyzing.value = false
                    return@launch
                }
                val updated = pipeline.runPipeline(
                    bitmap = bitmap,
                    imagePath = old.imagePath,
                    sampleCode = old.sampleCode,
                    latitude = old.latitude,
                    longitude = old.longitude,
                    fieldLocationName = old.fieldLocationName,
                    fieldNotes = old.fieldNotes,
                    settings = _settings.value,
                    supplementaryTests = tests
                ).copy(verifiedLabel = old.verifiedLabel)
                bitmap.recycle()
                repository.updateResult(scan.id, updated)
                _currentScan.value = SavedScan(id = scan.id, result = updated)
                _statusMessage.value = "Analisis diperbarui dengan data pengujian tambahan."
            } catch (e: Exception) {
                _statusMessage.value = "Gagal memperbarui analisis: ${e.localizedMessage ?: "Unknown"}"
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun saveVerifiedLabel(scan: SavedScan, label: VerifiedSampleLabel) {
        viewModelScope.launch {
            val updated = scan.result.copy(
                verifiedLabel = label.copy(
                    isVerified = true,
                    verifiedAtMillis = System.currentTimeMillis()
                )
            )
            repository.updateResult(scan.id, updated)
            _currentScan.value = SavedScan(id = scan.id, result = updated)
            _statusMessage.value = "Sampel diverifikasi & masuk ke Koleksi Dataset AI."
        }
    }
}

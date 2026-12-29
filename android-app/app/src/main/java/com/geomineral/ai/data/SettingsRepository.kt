package com.geomineral.ai.data

import android.content.Context
import com.geomineral.ai.model.AnalysisMode

data class AppSettings(
    val analysisMode: AnalysisMode = AnalysisMode.LOCAL_OFFLINE,
    val geminiApiKey: String = "",
    val fastApiBaseUrl: String = "http://10.0.2.2:8000",
    val confidenceThreshold: Int = 68,
    val showScaleOverlay: Boolean = true,
    val showColorCardOverlay: Boolean = true
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("geomineral_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val modeName = prefs.getString(KEY_MODE, AnalysisMode.LOCAL_OFFLINE.name)
        val mode = runCatching { AnalysisMode.valueOf(modeName ?: "") }
            .getOrDefault(AnalysisMode.LOCAL_OFFLINE)
        return AppSettings(
            analysisMode = mode,
            geminiApiKey = prefs.getString(KEY_GEMINI, "") ?: "",
            fastApiBaseUrl = prefs.getString(KEY_FASTAPI, "http://10.0.2.2:8000") ?: "http://10.0.2.2:8000",
            confidenceThreshold = prefs.getInt(KEY_THRESHOLD, 68),
            showScaleOverlay = prefs.getBoolean(KEY_SCALE, true),
            showColorCardOverlay = prefs.getBoolean(KEY_COLOR_CARD, true)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.analysisMode.name)
            .putString(KEY_GEMINI, settings.geminiApiKey.trim())
            .putString(KEY_FASTAPI, settings.fastApiBaseUrl.trim())
            .putInt(KEY_THRESHOLD, settings.confidenceThreshold.coerceIn(50, 90))
            .putBoolean(KEY_SCALE, settings.showScaleOverlay)
            .putBoolean(KEY_COLOR_CARD, settings.showColorCardOverlay)
            .apply()
    }

    companion object {
        private const val KEY_MODE = "analysis_mode"
        private const val KEY_GEMINI = "gemini_api_key"
        private const val KEY_FASTAPI = "fastapi_url"
        private const val KEY_THRESHOLD = "confidence_threshold"
        private const val KEY_SCALE = "show_scale"
        private const val KEY_COLOR_CARD = "show_color_card"
    }
}

package com.geomineral.ai

import android.app.Application
import com.geomineral.ai.ai.GeoAnalysisPipeline
import com.geomineral.ai.data.ScanRepository
import com.geomineral.ai.data.SettingsRepository
import com.geomineral.ai.data.local.GeoMineralDatabase

class GeoMineralApp : Application() {
    lateinit var database: GeoMineralDatabase
        private set
    lateinit var scanRepository: ScanRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var analysisPipeline: GeoAnalysisPipeline
        private set

    override fun onCreate() {
        super.onCreate()
        database = GeoMineralDatabase.getInstance(this)
        scanRepository = ScanRepository(database.scanDao())
        settingsRepository = SettingsRepository(this)
        analysisPipeline = GeoAnalysisPipeline(this)
    }
}

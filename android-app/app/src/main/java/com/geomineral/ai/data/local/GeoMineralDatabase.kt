package com.geomineral.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScanEntity::class], version = 1, exportSchema = false)
abstract class GeoMineralDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao

    companion object {
        @Volatile
        private var INSTANCE: GeoMineralDatabase? = null

        fun getInstance(context: Context): GeoMineralDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GeoMineralDatabase::class.java,
                    "geomineral_ai.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

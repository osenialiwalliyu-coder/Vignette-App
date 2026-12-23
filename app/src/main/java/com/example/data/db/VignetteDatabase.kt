package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.QuestionAttemptEntity
import com.example.data.model.QuestionEntity
import com.example.data.model.StudyModuleEntity
import com.example.data.model.StudySectionEntity

@Database(
    entities = [
        StudyModuleEntity::class,
        StudySectionEntity::class,
        QuestionEntity::class,
        QuestionAttemptEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VignetteDatabase : RoomDatabase() {
    abstract fun vignetteDao(): VignetteDao

    companion object {
        @Volatile
        private var INSTANCE: VignetteDatabase? = null

        fun getInstance(context: Context): VignetteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VignetteDatabase::class.java,
                    "vignette_offline_vault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

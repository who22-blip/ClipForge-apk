package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        TranscriptSegmentEntity::class,
        ClipCandidateEntity::class,
        GeneratedClipEntity::class,
        SubtitleCueEntity::class,
        ProcessingJobEntity::class,
        ExportRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ClipForgeDatabase : RoomDatabase() {
    abstract fun clipForgeDao(): ClipForgeDao

    companion object {
        @Volatile
        private var INSTANCE: ClipForgeDatabase? = null

        fun getInstance(context: Context): ClipForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClipForgeDatabase::class.java,
                    "clipforge_studio.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

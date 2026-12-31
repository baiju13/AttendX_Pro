package com.baiju13.attendx.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CachedClassEntity::class, CachedSummaryEntity::class, CachedHistoryEntity::class, CachedTeacherClassEntity::class, PendingManualMarkEntity::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun classDao(): ClassDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "attendx.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
        }
    }
}
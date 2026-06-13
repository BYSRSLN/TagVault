package com.tagvault.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.tagvault.data.dao.*
import com.tagvault.data.entity.*

@Database(
    entities = [
        ActressEntity::class,
        TagEntity::class,
        CodeEntity::class,
        ProfileEntity::class,
        ActressTagCrossRef::class,
        ActressCodeCrossRef::class,
        AchievementEntity::class,
        HitRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun actressDao(): ActressDao
    abstract fun tagDao(): TagDao
    abstract fun codeDao(): CodeDao
    abstract fun profileDao(): ProfileDao
    abstract fun achievementDao(): AchievementDao

    companion object {
        private const val DATABASE_NAME = "tagvault.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }

        /**
         * For testing — allows injecting an in-memory database.
         */
        fun getTestInstance(context: Context): AppDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                AppDatabase::class.java
            )
                .build()
        }
    }
}

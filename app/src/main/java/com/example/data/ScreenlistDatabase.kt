package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProfileEntity::class,
        SavedTitleEntity::class,
        WatchEntryEntity::class,
        EpisodeProgressEntity::class,
        CustomCollectionEntity::class,
        CollectionItemEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ScreenlistDatabase : RoomDatabase() {
    abstract fun screenlistDao(): ScreenlistDao

    companion object {
        @Volatile
        private var INSTANCE: ScreenlistDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_titles ADD COLUMN genreIdsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): ScreenlistDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScreenlistDatabase::class.java,
                    "my_screenlist_v6.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

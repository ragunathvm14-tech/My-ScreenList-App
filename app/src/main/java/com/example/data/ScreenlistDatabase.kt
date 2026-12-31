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
        CollectionItemEntity::class,
        MovieNoteEntity::class
    ],
    version = 6,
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

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS movie_notes (
                        id TEXT NOT NULL PRIMARY KEY,
                        profileId TEXT NOT NULL,
                        title TEXT NOT NULL DEFAULT '',
                        content TEXT NOT NULL DEFAULT '',
                        colorKey TEXT NOT NULL DEFAULT 'default',
                        tag TEXT NOT NULL DEFAULT 'Watched Log',
                        isPinned INTEGER NOT NULL DEFAULT 0,
                        isArchived INTEGER NOT NULL DEFAULT 0,
                        checklistJson TEXT NOT NULL DEFAULT '[]',
                        stickersJson TEXT NOT NULL DEFAULT '[]',
                        createdAtMillis INTEGER NOT NULL DEFAULT 0,
                        updatedAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE movie_notes ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE custom_collections ADD COLUMN colorKey TEXT NOT NULL DEFAULT 'default'")
            }
        }

        fun getInstance(context: Context): ScreenlistDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScreenlistDatabase::class.java,
                    "my_screenlist_v6.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

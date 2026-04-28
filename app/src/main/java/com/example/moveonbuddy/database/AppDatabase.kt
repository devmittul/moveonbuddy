package com.example.moveonbuddy.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Main database class for the application.
 * Manages both journal entries and tasks.
 */
@Database(
    entities = [
        JournalEntry::class,
        Task::class,
        CycleEntry::class,
        CycleSymptom::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    /**
     * Provides access to the JournalDao
     */
    abstract fun journalDao(): JournalDao

    /**
     * Provides access to the TaskDao
     */
    abstract fun taskDao(): TaskDao

    /**
     * Provides access to the CycleDao
     */
    abstract fun cycleDao(): CycleDao

    companion object {
        // Singleton prevents multiple instances of database opening at the same time
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Create the new tables for cycle tracking
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cycle_entries` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`startDate` INTEGER NOT NULL, " +
                    "`endDate` INTEGER, " +
                    "`cycleLength` INTEGER, " +
                    "`periodLength` INTEGER, " +
                    "`symptoms` TEXT NOT NULL, " +
                    "`notes` TEXT NOT NULL, " +
                    "`moodRating` INTEGER, " +
                    "`painLevel` INTEGER, " +
                    "`flowIntensity` INTEGER, " +
                    "`createdAt` INTEGER NOT NULL)"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cycle_symptoms` (" +
                    "`name` TEXT NOT NULL, " +
                    "`category` TEXT NOT NULL, " +
                    "PRIMARY KEY(`name`))"
                )
            }
        }

        /**
         * Gets the singleton instance of the database
         * @param context Application context
         * @return AppDatabase instance
         */
        fun getDatabase(context: Context): AppDatabase {
            // If the INSTANCE is not null, then return it,
            // if it is, then create the database
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
} 
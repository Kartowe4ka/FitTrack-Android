package ru.fittrack.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Миграция 1 -> 2 преобразует категории из TEXT в INTEGER без потери записей. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS workouts_new (
                uid TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                typeCode INTEGER NOT NULL,
                colorArgb INTEGER NOT NULL,
                scheduledAtEpochMillis INTEGER,
                isDone INTEGER NOT NULL,
                createdAtEpochSeconds INTEGER NOT NULL,
                changedAtEpochSeconds INTEGER NOT NULL,
                dirty INTEGER NOT NULL,
                deleted INTEGER NOT NULL,
                localVersion INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            INSERT INTO workouts_new (
                uid, title, typeCode, colorArgb, scheduledAtEpochMillis,
                isDone, createdAtEpochSeconds, changedAtEpochSeconds,
                dirty, deleted, localVersion
            )
            SELECT uid, title,
                CASE type
                    WHEN 'STRENGTH' THEN 0
                    WHEN 'CARDIO' THEN 1
                    WHEN 'STRETCHING' THEN 2
                    ELSE NULL -- unknown value violates NOT NULL and cancels migration
                END,
                colorArgb, scheduledAtEpochMillis, isDone,
                createdAtEpochSeconds, changedAtEpochSeconds,
                dirty, deleted, localVersion
            FROM workouts
        """.trimIndent())
        db.execSQL("DROP TABLE workouts")
        db.execSQL("ALTER TABLE workouts_new RENAME TO workouts")
    }
}

@Database(entities = [WorkoutEntity::class], version = 2, exportSchema = true)
abstract class FitTrackDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
}

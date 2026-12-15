package ru.fittrack.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** На устройстве создаётся реальная база v1, затем Room открывает её как v2. */
@RunWith(AndroidJUnit4::class)
class WorkoutMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "fittrack-migration-check.db"

    @After fun cleanUp() { context.deleteDatabase(name) }

    @Test fun v1TypeStringBecomesV2TypeCodeAndKeepsData() = runBlocking {
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { sqlite ->
            sqlite.execSQL("""
                CREATE TABLE workouts (
                    uid TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    type TEXT NOT NULL,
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
            sqlite.execSQL("""
                INSERT INTO workouts (
                    uid, title, type, colorArgb, scheduledAtEpochMillis,
                    isDone, createdAtEpochSeconds, changedAtEpochSeconds,
                    dirty, deleted, localVersion
                ) VALUES (
                    '11111111-1111-4111-8111-111111111111',
                    'Силовая на ноги', 'STRENGTH', -1, NULL,
                    1, 1764000000, 1764000000, 0, 0, 0
                )
            """.trimIndent())
            sqlite.version = 1
        }
        val room = Room.databaseBuilder(context, FitTrackDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2)
            .build()
        try {
            val row = room.workoutDao().find("11111111-1111-4111-8111-111111111111")
            assertNotNull(row)
            assertEquals(0, row!!.typeCode)
            assertEquals("Силовая на ноги", row.title)
            assertTrue(row.isDone)
        } finally {
            room.close()
        }
    }
}

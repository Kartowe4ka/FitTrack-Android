package ru.fittrack.app.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.fittrack.app.data.FileStorage
import timber.log.Timber
import java.io.File

/** Однократный перенос старого JSON-кэша из ДЗ 1/6 в Room. */
class LegacyFileImporter(context: Context, private val store: RoomWorkoutStore) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("fittrack_import", Context.MODE_PRIVATE)

    suspend fun importOnce() = withContext(Dispatchers.IO) {
        if (prefs.getBoolean("legacy_file_imported", false)) return@withContext
        val file = File(appContext.filesDir, "workouts.json")
        if (file.exists()) {
            val legacy = FileStorage(file)
            legacy.load()
            store.importLegacy(legacy.items)
            Timber.i("Transferred %s JSON workouts into Room", legacy.items.size)
        }
        // Пишем флаг только после успешного переноса; не теряем данные при ошибке.
        check(prefs.edit().putBoolean("legacy_file_imported", true).commit())
    }
}

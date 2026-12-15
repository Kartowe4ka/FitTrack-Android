package ru.fittrack.app.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import ru.fittrack.app.BuildConfig
import ru.fittrack.app.data.CachedWorkoutRepository
import ru.fittrack.app.data.WorkoutService
import ru.fittrack.app.data.local.FitTrackDatabase
import ru.fittrack.app.data.local.MIGRATION_1_2
import ru.fittrack.app.data.local.LegacyFileImporter
import ru.fittrack.app.data.local.RoomWorkoutStore
import ru.fittrack.app.data.remote.RetrofitWorkoutApi
import ru.fittrack.app.presentation.WorkoutsViewModel
import java.util.UUID

/** Рукописный DI-контейнер: зависимости создаются здесь и передаются в конструкторы. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: FitTrackDatabase by lazy {
        Room.databaseBuilder(appContext, FitTrackDatabase::class.java, "fittrack.db")
            .addMigrations(MIGRATION_1_2)
            // Намеренно НЕТ fallbackToDestructiveMigration(): данные нельзя терять.
            .build()
    }
    private val store: RoomWorkoutStore by lazy { RoomWorkoutStore(database) }
    private val deviceId: String by lazy {
        val prefs = appContext.getSharedPreferences("fittrack_device", Context.MODE_PRIVATE)
        prefs.getString("id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("id", it).apply()
        }
    }
    private val remoteApi by lazy {
        BuildConfig.FITTRACK_API_TOKEN.takeIf { it.isNotBlank() }
            ?.let { RetrofitWorkoutApi(it).backend }
    }
    private val importer by lazy { LegacyFileImporter(appContext, store) }
    private val repository by lazy {
        CachedWorkoutRepository(store, remoteApi, deviceId, importer::importOnce)
    }
    private val workoutService: WorkoutService by lazy { WorkoutService(repository) }

    val viewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkoutsViewModel::class.java)) {
                return WorkoutsViewModel(workoutService) as T
            }
            throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}

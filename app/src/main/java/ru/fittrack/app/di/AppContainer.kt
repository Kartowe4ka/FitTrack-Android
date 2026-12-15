package ru.fittrack.app.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.fittrack.app.data.CachedWorkoutRepository
import ru.fittrack.app.data.FakeWorkoutApi
import ru.fittrack.app.data.FileStorage
import ru.fittrack.app.data.WorkoutCache
import ru.fittrack.app.data.WorkoutService
import ru.fittrack.app.presentation.WorkoutsViewModel
import java.io.File

/** Композиционный корень: зависимости создаются только здесь. */
class AppContainer(context: Context) {
    private val fileStorage = FileStorage(File(context.filesDir, "workouts.json"))
    private val cache = WorkoutCache(fileStorage)
    private val api = FakeWorkoutApi()
    private val repository = CachedWorkoutRepository(cache, api)
    val workoutService = WorkoutService(repository)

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

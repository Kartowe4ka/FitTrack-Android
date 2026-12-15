package ru.fittrack.app.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.fittrack.app.data.CachedWorkoutRepository
import ru.fittrack.app.data.FileStorage
import ru.fittrack.app.data.WorkoutCache
import ru.fittrack.app.data.WorkoutService
import ru.fittrack.app.presentation.WorkoutsViewModel
import java.io.File

class AppContainer(context: Context) {
    private val storage = FileStorage(File(context.applicationContext.filesDir, "workouts.json"))
    private val cache = WorkoutCache(storage)
    private val repo = CachedWorkoutRepository(cache)
    private val service = WorkoutService(repo)
    val viewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkoutsViewModel::class.java)) return WorkoutsViewModel(service) as T
            error("Unknown ViewModel")
        }
    }
}

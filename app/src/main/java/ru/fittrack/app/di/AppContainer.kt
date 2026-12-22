package ru.fittrack.app.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.fittrack.app.BuildConfig
import ru.fittrack.app.data.CachedWorkoutRepository
import ru.fittrack.app.data.WorkoutCache
import ru.fittrack.app.data.WorkoutService
import ru.fittrack.app.data.remote.RetrofitWorkoutApi
import ru.fittrack.app.presentation.WorkoutsViewModel
import java.io.File
import java.util.UUID

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    // Both workouts and their pending state live in one atomic file snapshot.
    // Existing HW1-6 workouts.json is imported once, as pending upserts.
    private val cache by lazy {
        WorkoutCache(
            file = File(appContext.filesDir, "workouts_sync_v1.json"),
            legacyFile = File(appContext.filesDir, "workouts.json")
        )
    }
    private val remote by lazy {
        BuildConfig.FITTRACK_API_TOKEN.takeIf { it.isNotBlank() }
            ?.let { RetrofitWorkoutApi(it).backend }
    }
    private val deviceId by lazy { UUID.randomUUID().toString() }
    private val service by lazy { WorkoutService(CachedWorkoutRepository(cache, remote, deviceId)) }

    val viewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WorkoutsViewModel::class.java)) {
                return WorkoutsViewModel(service) as T
            }
            error("Unknown ViewModel")
        }
    }
}

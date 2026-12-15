package ru.fittrack.app

import android.app.Application
import ru.fittrack.app.di.AppContainer
import timber.log.Timber

class FitTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        container = AppContainer(this)
        Timber.i("FitTrack started")
    }
}

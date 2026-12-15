package ru.fittrack.app

import android.app.Application
import timber.log.Timber

class FitTrackApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
    }
}

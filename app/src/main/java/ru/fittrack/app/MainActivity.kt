package ru.fittrack.app

import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import timber.log.Timber
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.fittrack.app.data.FileStorage
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType
import ru.fittrack.app.ui.theme.FitTrackTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Timber.i("FitTrack main screen opened")
        setContent {
            FitTrackTheme {
                var result by remember { mutableStateOf("Проверка модели и JSON-хранилища") }
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("FitTrack · Android SDK", style = MaterialTheme.typography.headlineMedium)
                    Button(onClick = {
                        val storage = FileStorage(File(filesDir, "workouts.json"))
                        storage.load()
                        storage.add(Workout("Пробежка", WorkoutType.CARDIO))
                        storage.save()
                        storage.load()
                        result = "Сохранено и прочитано: ${storage.items.size}"
                    }) { Text("Проверить файловое хранилище") }
                    Text(result)
                }
            }
        }
    }
}

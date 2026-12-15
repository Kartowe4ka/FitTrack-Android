package ru.fittrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ru.fittrack.app.presentation.WorkoutDraft
import ru.fittrack.app.data.FileStorage
import ru.fittrack.app.ui.screens.EditWorkoutScreen
import ru.fittrack.app.ui.components.WorkoutColorPicker
import ru.fittrack.app.ui.theme.FitTrackTheme
import java.io.File
import timber.log.Timber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Timber.i("Compose editor opened")
        setContent {
            FitTrackTheme {
                var draft by remember { mutableStateOf(WorkoutDraft()) }
                var palette by remember { mutableStateOf(false) }
                var message by remember { mutableStateOf<String?>(null) }
                EditWorkoutScreen(
                    draft = draft,
                    onTitle = { draft = draft.copy(title = it) },
                    onType = { draft = draft.copy(type = it) },
                    onDate = { draft = draft.copy(scheduledAt = it) },
                    onDone = { draft = draft.copy(isDone = it) },
                    onColor = { draft = draft.copy(colorArgb = it) },
                    onCustomColor = { palette = true },
                    onBack = { message = "Редактор открыт" },
                    onSave = {
                        val storage = FileStorage(File(filesDir, "workouts.json"))
                        storage.load()
                        storage.add(draft.toWorkout())
                        storage.save()
                        message = "Тренировка сохранена"
                    }
                )
                if (palette) AlertDialog(
                    onDismissRequest = { palette = false },
                    title = { Text("Палитра") },
                    text = { WorkoutColorPicker(Color(draft.colorArgb), { draft = draft.copy(colorArgb = it.toArgb()) }) },
                    confirmButton = { TextButton(onClick = { palette = false }) { Text("Готово") } }
                )
                if (message != null) AlertDialog(
                    onDismissRequest = { message = null },
                    title = { Text("FitTrack") },
                    text = { Text(message ?: "") },
                    confirmButton = { TextButton(onClick = { message = null }) { Text("ОК") } }
                )
            }
        }
    }
}

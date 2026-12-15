package ru.fittrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.fittrack.app.data.FileStorage
import ru.fittrack.app.model.Workout
import ru.fittrack.app.presentation.WorkoutDraft
import ru.fittrack.app.presentation.WorkoutsState
import ru.fittrack.app.ui.components.WorkoutColorPicker
import ru.fittrack.app.ui.screens.EditWorkoutScreen
import ru.fittrack.app.ui.screens.WorkoutsListScreen
import ru.fittrack.app.ui.theme.FitTrackTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            val file = remember { FileStorage(File(filesDir, "workouts.json")) }
            var items by remember { mutableStateOf(emptyList<Workout>()) }
            var filter by remember { mutableStateOf<ru.fittrack.app.model.WorkoutType?>(null) }
            var draft by remember { mutableStateOf(WorkoutDraft()) }
            val navigator = rememberNavController()
            val snackbar = remember { SnackbarHostState() }
            fun reload() { file.load(); items = file.items }
            fun persist(newItems: List<Workout>) {
                file.items.forEach { file.delete(it.uid) }
                newItems.forEach(file::add)
                file.save()
                items = file.items
            }
            LaunchedEffect(Unit) { reload() }
            FitTrackTheme {
                NavHost(navigator, startDestination = "list") {
                    composable("list") {
                        WorkoutsListScreen(
                            state = WorkoutsState(items, filter),
                            snackbarHostState = snackbar,
                            onAdd = { draft = WorkoutDraft(); navigator.navigate("edit") },
                            onEdit = { uid ->
                                val item = items.firstOrNull { it.uid == uid }
                                draft = if (item == null) WorkoutDraft() else WorkoutDraft(item.uid, item.title, item.type, item.colorArgb, item.scheduledAt, item.isDone)
                                navigator.navigate("edit")
                            },
                            onDelete = { uid -> persist(items.filterNot { it.uid == uid }) },
                            onToggle = { uid -> persist(items.map { if(it.uid == uid) it.copy(isDone = !it.isDone) else it }) },
                            onFilter = { filter = it },
                            onRefresh = { reload() }
                        )
                    }
                    composable("edit") {
                        EditWorkoutScreen(
                            draft = draft,
                            onTitle = { draft = draft.copy(title = it) },
                            onType = { draft = draft.copy(type = it) },
                            onDate = { draft = draft.copy(scheduledAt = it) },
                            onDone = { draft = draft.copy(isDone = it) },
                            onColor = { draft = draft.copy(colorArgb = it) },
                            onCustomColor = { navigator.navigate("palette") },
                            onBack = { navigator.popBackStack() },
                            onSave = {
                                if (draft.title.isNotBlank()) {
                                    val saved = draft.toWorkout()
                                    persist(items.filterNot { it.uid == saved.uid } + saved)
                                    navigator.popBackStack()
                                }
                            }
                        )
                    }
                    composable("palette", enterTransition = { slideInVertically(tween(350)) { it } },
                        exitTransition = { slideOutVertically(tween(250)) { it } }) {
                        Column(Modifier.fillMaxSize().padding(20.dp)) {
                            WorkoutColorPicker(Color(draft.colorArgb), { draft = draft.copy(colorArgb = it.toArgb()) })
                            Button(onClick = { navigator.popBackStack() }) { Text("Применить") }
                        }
                    }
                }
            }
        }
    }
}

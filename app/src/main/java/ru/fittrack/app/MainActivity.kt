package ru.fittrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import ru.fittrack.app.presentation.*
import ru.fittrack.app.ui.components.WorkoutColorPicker
import ru.fittrack.app.ui.screens.EditWorkoutScreen
import ru.fittrack.app.ui.screens.WorkoutsListScreen
import ru.fittrack.app.ui.theme.FitTrackTheme
import timber.log.Timber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Timber.d("MainActivity.onCreate")
        val dependencies = (application as FitTrackApplication).container
        setContent {
            FitTrackTheme {
                FitTrackNavigation(dependencies.viewModelFactory)
            }
        }
    }
}

/** Маршруты передают только uid; сами экраны про NavController ничего не знают. */
private object Routes {
    const val list = "workouts"
    const val edit = "workout/edit?uid={uid}"
    const val color = "workout/palette"
    fun edit(uid: String) = "workout/edit?uid=$uid"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FitTrackNavigation(factory: androidx.lifecycle.ViewModelProvider.Factory) {
    val navController = rememberNavController()
    val vm: WorkoutsViewModel = viewModel(factory = factory)
    val editor: WorkoutEditorViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val draft by editor.draft.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.events.collect { message -> snackbarHost.showSnackbar(message) }
    }

    NavHost(navController = navController, startDestination = Routes.list) {
        composable(Routes.list) {
            WorkoutsListScreen(
                state = state,
                snackbarHostState = snackbarHost,
                onAdd = {
                    editor.clearForNew()
                    navController.navigate(Routes.edit("new")) { launchSingleTop = true }
                },
                onEdit = { uid -> navController.navigate(Routes.edit(uid)) { launchSingleTop = true } },
                onDelete = { uid -> vm.dispatch(WorkoutsAction.Delete(uid)) },
                onToggle = { uid -> vm.dispatch(WorkoutsAction.ToggleDone(uid)) },
                onFilter = { type -> vm.dispatch(WorkoutsAction.FilterChanged(type)) },
                onRefresh = { vm.dispatch(WorkoutsAction.Refresh) }
            )
        }
        composable(
            route = Routes.edit,
            arguments = listOf(navArgument("uid") { type = NavType.StringType; defaultValue = "new" })
        ) { entry ->
            val uid = entry.arguments?.getString("uid") ?: "new"
            val initial = state.workouts.firstOrNull { it.uid == uid }
            LaunchedEffect(uid) { editor.open(uid, initial) }
            EditWorkoutScreen(
                draft = draft,
                onTitle = editor::title,
                onType = editor::type,
                onDate = editor::date,
                onDone = editor::done,
                onColor = editor::color,
                onCustomColor = {
                    navController.navigate(Routes.color) { launchSingleTop = true }
                },
                onBack = { navController.popBackStack() },
                onSave = {
                    if (draft.title.isNotBlank()) {
                        vm.dispatch(WorkoutsAction.Save(draft.toWorkout()))
                        navController.popBackStack()
                    }
                }
            )
        }
        composable(
            route = Routes.color,
            enterTransition = { slideInVertically(animationSpec = tween(350), initialOffsetY = { it }) },
            exitTransition = { slideOutVertically(animationSpec = tween(250), targetOffsetY = { it }) }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Палитра") },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                            }
                        }
                    )
                }
            ) { padding ->
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    WorkoutColorPicker(
                        currentColor = Color(draft.colorArgb),
                        onColorChange = { editor.color(it.toArgb()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { navController.popBackStack() }
                    ) { Text("Применить цвет") }
                }
            }
        }
    }
}

package ru.fittrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType
import ru.fittrack.app.presentation.WorkoutsState
import ru.fittrack.app.presentation.RefreshStatus
import ru.fittrack.app.ui.theme.Ink
import ru.fittrack.app.ui.theme.PaleMint
import java.time.format.DateTimeFormatter

private val prettyDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsListScreen(
    state: WorkoutsState,
    snackbarHostState: SnackbarHostState,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String) -> Unit,
    onFilter: (WorkoutType?) -> Unit,
    onRefresh: () -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(title = { Text("FitTrack", fontWeight = FontWeight.Bold) }, actions = {
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Обновить") }
            })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Тренировка") })
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 8.dp)) {
                Text("Твой ритм. Твой прогресс.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Выполнено ${state.completedCount} из ${state.workouts.size} тренировок", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { if (state.workouts.isEmpty()) 0f else state.completedCount.toFloat() / state.workouts.size },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    FilterChip(
                        selected = state.selectedType == null,
                        onClick = { onFilter(null) },
                        label = { Text("Все") }
                    )
                    WorkoutType.entries.forEach { type ->
                        FilterChip(
                            selected = state.selectedType == type,
                            onClick = { onFilter(type) },
                            label = { Text(type.label) }
                        )
                    }
                }
            }
            if (!state.onlineEnabled) {
                Text(
                    "Локальный режим · для сервера нужен Bearer-токен",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (state.pendingCount > 0) {
                Text(
                    "Ожидают синхронизации: ${state.pendingCount}",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (state.refreshStatus is RefreshStatus.Failed) {
                Text(
                    state.refreshStatus.reason,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (state.refreshStatus is RefreshStatus.Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.visible.isEmpty() && state.refreshStatus !is RefreshStatus.Loading) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Здесь пока нет тренировок. Нажми «+» и добавь первую!", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.visible, key = { it.uid }) { workout ->
                        WorkoutSwipeRow(workout, onEdit, onDelete, onToggle)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutSwipeRow(
    workout: Workout,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String) -> Unit
) {
    val dismiss = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete(workout.uid)
            false // Строка исчезнет после обновления списка; отмена свайпа не ломает соседей.
        }
    )
    SwipeToDismissBox(
        state = dismiss,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().background(Color(0xFFFFD9D9), RoundedCornerShape(18.dp))
                    .clickable { onDelete(workout.uid) }.padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFB91C1C))
                Spacer(Modifier.width(6.dp))
                Text("Удалить", color = Color(0xFFB91C1C))
            }
        }
    ) {
        Card(
            onClick = { onEdit(workout.uid) },
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = if (workout.isDone) Color(0xFFE5E7EB) else Color(workout.colorArgb)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        workout.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (workout.isDone) TextDecoration.LineThrough else null,
                        color = Ink
                    )
                    Text(workout.type.label, style = MaterialTheme.typography.bodySmall, color = Ink)
                    workout.scheduledAt?.let { Text(it.format(prettyDate), style = MaterialTheme.typography.bodySmall, color = Ink) }
                }
                Checkbox(checked = workout.isDone, onCheckedChange = { onToggle(workout.uid) })
            }
        }
    }
}

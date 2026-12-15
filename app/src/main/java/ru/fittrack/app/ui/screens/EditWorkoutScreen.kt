package ru.fittrack.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import ru.fittrack.app.model.WorkoutType
import ru.fittrack.app.presentation.WorkoutDraft
import ru.fittrack.app.ui.theme.PaleMint
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val swatches = listOf(
    0xFFFFFFFF.toInt(), 0xFFFFD8B5.toInt(), 0xFFCBF1DB.toInt(),
    0xFFC9DFFD.toInt(), 0xFFE8D8FC.toInt()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWorkoutScreen(
    draft: WorkoutDraft,
    onTitle: (String) -> Unit,
    onType: (WorkoutType) -> Unit,
    onDate: (LocalDateTime?) -> Unit,
    onDone: (Boolean) -> Unit,
    onColor: (Int) -> Unit,
    onCustomColor: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val previewColor = if (draft.isDone) Color(0xFFE5E7EB) else Color(draft.colorArgb)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (draft.uid == null) "Новая тренировка" else "Редактирование") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text("Добавь тренировку в свой план", style = MaterialTheme.typography.headlineSmall)
                Card(colors = CardDefaults.cardColors(containerColor = previewColor)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Предпросмотр", style = MaterialTheme.typography.labelLarge)
                        Text(draft.title.ifBlank { "Название тренировки" }, style = MaterialTheme.typography.titleLarge)
                        Text(draft.type.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = onTitle,
                    label = { Text("Название тренировки") },
                    placeholder = { Text("Например, кардио на дорожке") },
                    minLines = 2,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
                WorkoutTypeSelector(draft.type, onType)
                HorizontalDivider()
                Text("Дата тренировки", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }) { Text("Выбрать дату") }
                    Text(draft.scheduledAt?.format(dateFormat) ?: "Не выбрана")
                }
                if (draft.scheduledAt != null) {
                    TextButton(onClick = { onDate(null) }) { Text("Убрать дату") }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = draft.isDone, onCheckedChange = onDone)
                    Text("Тренировка выполнена")
                }
                HorizontalDivider()
                Text("Цвет карточки", style = MaterialTheme.typography.titleMedium)
                ColorSwatches(draft.colorArgb, onColor, onCustomColor)
                Button(onClick = onSave, enabled = draft.title.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Сохранить тренировку")
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showDatePicker) {
        val initialDate = draft.scheduledAt?.toLocalDate()?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli()
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initialDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onDate(day.atTime(10, 0))
                    }
                    showDatePicker = false
                }) { Text("Выбрать") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            }
        ) { DatePicker(state = dateState) }
    }
}

@Composable
private fun WorkoutTypeSelector(type: WorkoutType, onType: (WorkoutType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Тип тренировки", style = MaterialTheme.typography.titleMedium)
        WorkoutType.entries.forEach { option ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = type == option, onClick = { onType(option) })
                Text(option.label, modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColorSwatches(selected: Int, onColor: (Int) -> Unit, onCustom: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        swatches.forEach { argb ->
            Box(
                modifier = Modifier.size(39.dp)
                    .background(Color(argb), RoundedCornerShape(8.dp))
                    .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                    .combinedClickable(onClick = { onColor(argb) }),
                contentAlignment = Alignment.Center
            ) {
                if (selected == argb) Icon(Icons.Default.Check, "Выбрано", tint = Color.Black)
            }
        }
        Box(
            modifier = Modifier.size(39.dp)
                .background(PaleMint, RoundedCornerShape(8.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                .combinedClickable(onClick = onCustom, onLongClick = onCustom),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Palette, contentDescription = "Выбрать свой цвет")
        }
    }
}

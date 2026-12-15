package ru.fittrack.app.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType
import java.time.LocalDateTime
import java.time.Instant

/** Общий черновик переживает переход на экран палитры и поворот устройства. */
data class WorkoutDraft(
    val uid: String? = null,
    val title: String = "",
    val type: WorkoutType = WorkoutType.CARDIO,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val scheduledAt: LocalDateTime? = null,
    val isDone: Boolean = false,
    val createdAt: Instant = Instant.now()
) {
    fun toWorkout(): Workout = Workout(
        title = title.trim(), type = type,
        uid = uid ?: java.util.UUID.randomUUID().toString(),
        colorArgb = colorArgb, scheduledAt = scheduledAt, isDone = isDone,
        createdAt = createdAt, changedAt = Instant.now()
    )
}

class WorkoutEditorViewModel : ViewModel() {
    private val mutableDraft = MutableStateFlow(WorkoutDraft())
    val draft = mutableDraft.asStateFlow()
    private var activeKey: String? = null

    fun open(key: String, workout: Workout?) {
        if (activeKey == key) return
        activeKey = key
        mutableDraft.value = workout?.let {
            WorkoutDraft(it.uid, it.title, it.type, it.colorArgb, it.scheduledAt, it.isDone, it.createdAt)
        } ?: WorkoutDraft()
    }

    fun clearForNew() { activeKey = null; mutableDraft.value = WorkoutDraft() }
    fun title(value: String) { mutableDraft.value = mutableDraft.value.copy(title = value) }
    fun type(value: WorkoutType) { mutableDraft.value = mutableDraft.value.copy(type = value) }
    fun color(value: Int) { mutableDraft.value = mutableDraft.value.copy(colorArgb = value) }
    fun date(value: LocalDateTime?) { mutableDraft.value = mutableDraft.value.copy(scheduledAt = value) }
    fun done(value: Boolean) { mutableDraft.value = mutableDraft.value.copy(isDone = value) }
}

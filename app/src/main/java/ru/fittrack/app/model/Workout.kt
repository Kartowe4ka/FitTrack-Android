package ru.fittrack.app.model

import java.time.LocalDateTime
import java.util.UUID

/** Доменные данные не зависят ни от Compose, ни от Android. */
enum class WorkoutType(val label: String) {
    STRENGTH("Силовая"),
    CARDIO("Кардио"),
    STRETCHING("Растяжка")
}

data class Workout(
    val title: String,
    val type: WorkoutType,
    val uid: String = UUID.randomUUID().toString(),
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val scheduledAt: LocalDateTime? = null,
    val isDone: Boolean = false
)

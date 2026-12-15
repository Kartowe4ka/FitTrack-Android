package ru.fittrack.app.model

import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

/** Чистая модель предметной области: ни Room, ни JSON, ни Retrofit. */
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
    val isDone: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val changedAt: Instant = createdAt
)

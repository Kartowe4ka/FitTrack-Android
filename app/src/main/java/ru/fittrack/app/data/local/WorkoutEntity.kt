package ru.fittrack.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Версия схемы 2: typeCode (INTEGER) вместо type (TEXT) в версии 1. */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val uid: String,
    val title: String,
    val typeCode: Int,
    val colorArgb: Int,
    val scheduledAtEpochMillis: Long?,
    val isDone: Boolean,
    val createdAtEpochSeconds: Long,
    val changedAtEpochSeconds: Long,
    val dirty: Boolean,
    val deleted: Boolean,
    val localVersion: Long
)

internal fun WorkoutEntity.toDomain(): Workout = Workout(
    uid = uid,
    title = title,
    type = when (typeCode) {
        0 -> WorkoutType.STRENGTH
        1 -> WorkoutType.CARDIO
        2 -> WorkoutType.STRETCHING
        else -> throw IllegalArgumentException("Unknown workout typeCode: $typeCode")
    },
    colorArgb = colorArgb,
    scheduledAt = scheduledAtEpochMillis?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) },
    isDone = isDone,
    createdAt = Instant.ofEpochSecond(createdAtEpochSeconds),
    changedAt = Instant.ofEpochSecond(changedAtEpochSeconds)
)

internal fun Workout.toEntity(
    dirty: Boolean = false,
    deleted: Boolean = false,
    version: Long = 0
) = WorkoutEntity(
    uid = uid,
    title = title,
    typeCode = when (type) {
        WorkoutType.STRENGTH -> 0
        WorkoutType.CARDIO -> 1
        WorkoutType.STRETCHING -> 2
    },
    colorArgb = colorArgb,
    scheduledAtEpochMillis = scheduledAt?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli(),
    isDone = isDone,
    createdAtEpochSeconds = createdAt.epochSecond,
    changedAtEpochSeconds = changedAt.epochSecond,
    dirty = dirty,
    deleted = deleted,
    localVersion = version
)

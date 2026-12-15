package ru.fittrack.app.model

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class WorkoutDatesTest {
    @Test fun copyKeepsCreationTime() {
        val time = Instant.parse("2026-10-01T10:00:00Z")
        val original = Workout(title = "Тренировка", type = WorkoutType.CARDIO, createdAt = time)
        val edited = original.copy(title = "Пробежка", changedAt = time.plusSeconds(60))
        assertEquals(time, edited.createdAt)
        assertEquals(time.plusSeconds(60), edited.changedAt)
        assertEquals(original.uid, edited.uid)
    }
}

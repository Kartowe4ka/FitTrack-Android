package ru.fittrack.app.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType

/** Unit-тесты без эмулятора, Android Context, сети или файлов. */
class WorkoutsReducerTest {
    private val first = Workout(uid = "a", title = "Бег", type = WorkoutType.CARDIO)
    private val second = Workout(uid = "b", title = "Йога", type = WorkoutType.STRETCHING)

    @Test
    fun newerRequestWinsOverOlderResponse() {
        var state = WorkoutsState()
        state = reduceWorkouts(state, WorkoutsAction.StartLoading(1))
        state = reduceWorkouts(state, WorkoutsAction.StartLoading(2))
        state = reduceWorkouts(state, WorkoutsAction.DataLoaded(2, listOf(second)))
        state = reduceWorkouts(state, WorkoutsAction.DataLoaded(1, listOf(first)))
        assertEquals(listOf(second), state.workouts)
        assertFalse(state.isLoading)
    }

    @Test
    fun filterChangesOnlyVisibleItems() {
        val before = WorkoutsState(workouts = listOf(first, second))
        val after = reduceWorkouts(before, WorkoutsAction.FilterChanged(WorkoutType.CARDIO))
        assertEquals(listOf(first), after.visible)
        assertEquals(2, after.workouts.size)
    }

    @Test
    fun failureKeepsPreviouslyLoadedWorkouts() {
        var state = WorkoutsState(workouts = listOf(first))
        state = reduceWorkouts(state, WorkoutsAction.StartLoading(11))
        state = reduceWorkouts(state, WorkoutsAction.LoadFailed(11))
        assertEquals(listOf(first), state.workouts)
        assertFalse(state.isLoading)
    }

    @Test
    fun modelIsImmutableAndUsesCopy() {
        val complete = first.copy(isDone = true)
        assertFalse(first.isDone)
        assertTrue(complete.isDone)
        assertEquals(first.uid, complete.uid)
    }
}

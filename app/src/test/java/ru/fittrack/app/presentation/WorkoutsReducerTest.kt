package ru.fittrack.app.presentation

import org.junit.Assert.*
import org.junit.Test
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType

class WorkoutsReducerTest {
    private val first = Workout(uid = "a", title = "Бег", type = WorkoutType.CARDIO)
    private val second = Workout(uid = "b", title = "Йога", type = WorkoutType.STRETCHING)

    @Test fun oldNetworkFailureCannotReplaceNewState() {
        var state = WorkoutsState(workouts = listOf(first))
        state = reduceWorkouts(state, WorkoutsAction.StartLoading(1))
        state = reduceWorkouts(state, WorkoutsAction.StartLoading(2))
        state = reduceWorkouts(state, WorkoutsAction.LocalChanged(listOf(first, second)))
        state = reduceWorkouts(state, WorkoutsAction.LoadFailed(1, "old error"))
        assertEquals(listOf(first, second), state.workouts)
        assertEquals(RefreshStatus.Loading, state.refreshStatus)
        state = reduceWorkouts(state, WorkoutsAction.RefreshCompleted(2))
        assertEquals(RefreshStatus.Idle, state.refreshStatus)
    }

    @Test fun filterChangesOnlyVisibleItems() {
        val before = WorkoutsState(workouts = listOf(first, second))
        val after = reduceWorkouts(before, WorkoutsAction.FilterChanged(WorkoutType.CARDIO))
        assertEquals(listOf(first), after.visible)
        assertEquals(2, after.workouts.size)
    }

    @Test fun failureKeepsRoomItems() {
        var state = WorkoutsState(workouts = listOf(first))
        state = reduceWorkouts(state, WorkoutsAction.StartLoading(11))
        state = reduceWorkouts(state, WorkoutsAction.LoadFailed(11, "network"))
        assertEquals(listOf(first), state.workouts)
        assertTrue(state.refreshStatus is RefreshStatus.Failed)
    }

    @Test fun immutableCopyPreservesId() {
        val complete = first.copy(isDone = true)
        assertFalse(first.isDone)
        assertTrue(complete.isDone)
        assertEquals(first.uid, complete.uid)
    }
}

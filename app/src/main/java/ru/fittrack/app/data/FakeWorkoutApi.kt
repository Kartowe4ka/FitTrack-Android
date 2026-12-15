package ru.fittrack.app.data

import kotlinx.coroutines.delay
import ru.fittrack.app.model.Workout
import timber.log.Timber
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

/** Учебный backend: никаких реальных HTTP-запросов и серверов нет. */
class FakeWorkoutApi {
    private val operation = AtomicInteger(0)

    private suspend fun simulate(action: String) {
        Timber.i("FakeWorkoutApi: %s", action)
        delay(400) // Корутина приостанавливается без блокирования главного потока.
        val number = operation.incrementAndGet()
        if (number % 5 == 0) {
            Timber.w("FakeWorkoutApi: simulated network failure")
            throw IOException("Тренировка сохранена локально, но синхронизация пока недоступна")
        }
    }

    suspend fun fetch(): List<Workout> {
        simulate("fetch")
        // В тестовом сервере пока нет записей. Локальный список не перезаписываем.
        return emptyList()
    }

    suspend fun send(workout: Workout) = simulate("send uid=${workout.uid}")

    suspend fun delete(uid: String) = simulate("delete uid=$uid")
}

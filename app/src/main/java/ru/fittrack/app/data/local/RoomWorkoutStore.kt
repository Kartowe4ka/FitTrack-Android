package ru.fittrack.app.data.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.fittrack.app.model.Workout
import java.time.Instant

/** Room — локальная копия + отложенные изменения; отдельный слой от домена и сети. */
class RoomWorkoutStore(private val db: FitTrackDatabase) {
    private val dao = db.workoutDao()

    fun observe(): Flow<List<Workout>> = dao.observeVisible().map { rows -> rows.map(WorkoutEntity::toDomain) }
    fun observePendingCount(): Flow<Int> = dao.observePendingCount()
    suspend fun get(uid: String): Workout? = dao.find(uid)?.takeUnless { it.deleted }?.toDomain()
    suspend fun pending(): List<WorkoutEntity> = dao.pending()

    suspend fun put(workout: Workout) = db.withTransaction {
        val old = dao.find(workout.uid)
        val now = Instant.now()
        val next = workout.copy(
            createdAt = old?.toDomain()?.createdAt ?: workout.createdAt,
            changedAt = if (old == null) now else Instant.ofEpochSecond(maxOf(now.epochSecond, old.changedAtEpochSeconds + 1))
        )
        dao.upsert(next.toEntity(dirty = true, version = (old?.localVersion ?: 0L) + 1L))
    }

    suspend fun delete(uid: String) = db.withTransaction {
        val old = dao.find(uid) ?: return@withTransaction
        dao.upsert(old.copy(deleted = true, dirty = true,
            changedAtEpochSeconds = maxOf(Instant.now().epochSecond, old.changedAtEpochSeconds + 1),
            localVersion = old.localVersion + 1))
    }

    /** Перенос старого FileStorage: повторное выполнение идемпотентно по uid. */
    suspend fun importLegacy(items: List<Workout>) = db.withTransaction {
        for (item in items) {
            if (dao.find(item.uid) == null) {
                dao.upsert(item.toEntity(dirty = true, version = 1))
            }
        }
    }

    /** Заменяем только синхронизированные записи: локальные правки не теряются. */
    suspend fun replaceCleanFromServer(remote: List<Workout>) = db.withTransaction {
        val dirty = dao.dirtyIds().toSet()
        dao.clearClean()
        dao.upsertAll(remote.filterNot { it.uid in dirty }.map { it.toEntity() })
    }

    /** Версия защищает от ответа старого HTTP-запроса после более новой правки. */
    suspend fun acknowledgeSave(uid: String, version: Long) = dao.markAcknowledged(uid, version)
    suspend fun acknowledgeDelete(uid: String, version: Long) = dao.deleteAcknowledged(uid, version)
}

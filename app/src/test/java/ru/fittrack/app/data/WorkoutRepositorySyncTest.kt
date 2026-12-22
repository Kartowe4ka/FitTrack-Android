package ru.fittrack.app.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import ru.fittrack.app.data.remote.CourseBackend
import ru.fittrack.app.data.remote.ObjectResponseDto
import ru.fittrack.app.data.remote.ObjectsResponseDto
import ru.fittrack.app.data.remote.StorageObjectDto
import ru.fittrack.app.data.remote.toNetworkDto
import ru.fittrack.app.model.Workout
import ru.fittrack.app.model.WorkoutType
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.UUID

/** HTTP is stubbed at the CourseBackend boundary; no teacher token is needed. */
class WorkoutRepositorySyncTest {
    private fun workout(title: String): Workout = Workout(
        uid = UUID.randomUUID().toString(), title = title, type = WorkoutType.CARDIO
    )

    private fun withCache(block: suspend (File, WorkoutCache) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("fittrack-hw7-sync-test").toFile()
        try {
            val file = File(directory, "workouts_sync_v1.json")
            block(file, WorkoutCache(file))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun revisionConflictReloadsRevisionAndRepeatsCreate() = withCache { _, cache ->
        val server = FakeCourseBackend()
        val repository = CachedWorkoutRepository(cache, server, "device-test")
        server.conflictNextMutation = true
        val item = workout("Cardio")

        repository.save(item)

        assertEquals(2, server.createAttempts)
        assertEquals(2, server.listCalls)
        assertTrue(server.has(item.uid))
        assertTrue(cache.pending().isEmpty())
    }

    @Test
    fun refreshReplacesCleanRecordsIncludingRemovedAndUpdated() = withCache { _, cache ->
        val old = workout("Before")
        val removed = workout("Delete remotely")
        val added = workout("Added remotely")
        val server = FakeCourseBackend()
        server.seed(old, removed)
        val repository = CachedWorkoutRepository(cache, server, "device-test")

        repository.refreshFromBackend()
        assertEquals(setOf(old.uid, removed.uid), cache.loadAll().map { it.uid }.toSet())

        server.seed(old.copy(title = "After"), added)
        repository.refreshFromBackend()
        val actual = cache.loadAll().associateBy { it.uid }

        assertEquals(setOf(old.uid, added.uid), actual.keys)
        assertEquals("After", actual[old.uid]?.title)
        assertFalse(actual.containsKey(removed.uid))
    }

    @Test
    fun offlineEditAndDeleteSurviveRestartAndDoNotResurrect() = withCache { file, cache ->
        val original = workout("Old")
        val deleted = workout("To delete")
        val added = workout("Third device")
        val server = FakeCourseBackend()
        server.seed(original, deleted)
        val repository = CachedWorkoutRepository(cache, server, "device-one")
        repository.refreshFromBackend()

        server.failWrites = true
        try {
            repository.save(original.copy(title = "Local edit"))
            throw AssertionError("Expected simulated network failure")
        } catch (_: IOException) {
            // Correct: changed data was saved to disk before network failed.
        }
        try {
            repository.delete(deleted.uid)
            throw AssertionError("Expected simulated network failure")
        } catch (_: IOException) {
            // Correct: the deletion tombstone was saved to disk.
        }
        assertEquals(2, cache.pending().size)
        assertEquals(listOf(original.uid), cache.loadAll().map { it.uid })

        // The server still has its outdated objects, and a third client adds one.
        server.seed(original, deleted, added)
        server.failWrites = false
        val afterRestart = WorkoutCache(file)
        val resumed = CachedWorkoutRepository(afterRestart, server, "device-one")
        resumed.initialize()
        assertEquals("Local edit", resumed.observeWorkouts().first().single().title)

        resumed.refreshFromBackend()
        val items = afterRestart.loadAll().associateBy { it.uid }
        assertEquals(setOf(original.uid, added.uid), items.keys)
        assertEquals("Local edit", items[original.uid]?.title)
        assertFalse(server.has(deleted.uid))
        assertEquals("Local edit", server.workoutTitle(original.uid))
        assertTrue(afterRestart.pending().isEmpty())
    }

    @Test
    fun repeatedRevisionConflictFailsWithoutLosingPendingEdits() = withCache { _, cache ->
        val server = FakeCourseBackend()
        server.alwaysConflict = true
        val repository = CachedWorkoutRepository(cache, server, "device-test")
        val item = workout("Pending")

        try {
            repository.save(item)
            throw AssertionError("Expected second conflict to fail")
        } catch (_: HttpException) {
            // One GET and one retry, then propagate the problem.
        }
        assertEquals(2, server.createAttempts)
        assertEquals(2, server.listCalls)
        assertEquals(item.uid, cache.pending().single().uid)
    }

    @Test
    fun refreshDoesNotDeleteLocalPendingUpsertMissingFromServer() = withCache { _, cache ->
        val item = workout("Offline workout")
        val offline = CachedWorkoutRepository(cache, null, "device-test")
        offline.save(item)

        val server = FakeCourseBackend()
        val online = CachedWorkoutRepository(cache, server, "device-test")
        online.refreshFromBackend()

        assertTrue(server.has(item.uid))
        assertEquals(item.uid, cache.loadAll().single().uid)
        assertTrue(cache.pending().isEmpty())
    }

    private class FakeCourseBackend : CourseBackend {
        private val objects = LinkedHashMap<String, StorageObjectDto>()
        private var revision = 1L
        var listCalls = 0
        var createAttempts = 0
        var conflictNextMutation = false
        var alwaysConflict = false
        var failWrites = false

        fun seed(vararg workouts: Workout) {
            objects.clear()
            workouts.forEach { objects[it.uid] = it.toNetworkDto("remote-device") }
            revision++
        }

        fun has(uid: String): Boolean = objects.containsKey(uid)
        fun workoutTitle(uid: String): String? = objects[uid]?.payload?.asJsonObject
            ?.get("title")?.asString

        override suspend fun list(): ObjectsResponseDto {
            listCalls++
            return ObjectsResponseDto(objects.values.toList(), revision)
        }

        override suspend fun create(revision: Long, item: StorageObjectDto): ObjectResponseDto {
            createAttempts++
            checkWrite(revision)
            objects[item.id] = item
            this.revision++
            return ObjectResponseDto(item, this.revision)
        }

        override suspend fun update(
            id: String, revision: Long, item: StorageObjectDto
        ): ObjectResponseDto {
            checkWrite(revision)
            require(objects.containsKey(id)) { "Missing remote object for update" }
            objects[id] = item
            this.revision++
            return ObjectResponseDto(item, this.revision)
        }

        override suspend fun remove(id: String, revision: Long): ObjectResponseDto {
            checkWrite(revision)
            val old = objects.remove(id) ?: error("Missing remote object for deletion")
            this.revision++
            return ObjectResponseDto(old, this.revision)
        }

        private fun checkWrite(providedRevision: Long) {
            if (failWrites) throw IOException("Simulated HTTP outage")
            if (alwaysConflict || conflictNextMutation) {
                conflictNextMutation = false
                revision++ // another client changed the server state
                throw conflict()
            }
            if (providedRevision != revision) throw conflict()
        }

        private fun conflict(): HttpException {
            val errorBody = """{"error":"unsynchronizedData"}"""
                .toResponseBody("application/json".toMediaType())
            return HttpException(Response.error<ObjectResponseDto>(400, errorBody))
        }
    }
}

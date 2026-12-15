package ru.fittrack.app.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.fittrack.app.model.Workout

/** Main-safe обёртка над файловым хранилищем. */
class WorkoutCache(
    private val storage: FileStorage,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    private val mutex = Mutex()
    private var initialized = false

    private fun loadIfNeeded() {
        if (!initialized) {
            storage.load()
            initialized = true
        }
    }

    suspend fun loadAll(): List<Workout> = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            storage.items
        }
    }

    suspend fun saveAll(items: List<Workout>) = withContext(io) {
        mutex.withLock {
            loadIfNeeded()
            storage.items.forEach { storage.delete(it.uid) }
            items.forEach(storage::add)
            storage.save()
        }
    }

    suspend fun get(uid: String): Workout? = withContext(io) {
        mutex.withLock { loadIfNeeded(); storage.items.firstOrNull { it.uid == uid } }
    }

    suspend fun put(item: Workout) = withContext(io) {
        mutex.withLock { loadIfNeeded(); storage.add(item); storage.save() }
    }

    suspend fun delete(uid: String) = withContext(io) {
        mutex.withLock { loadIfNeeded(); storage.delete(uid); storage.save() }
    }
}

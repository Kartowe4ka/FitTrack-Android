package ru.fittrack.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts WHERE deleted = 0 ORDER BY changedAtEpochSeconds DESC, uid")
    fun observeVisible(): Flow<List<WorkoutEntity>>

    @Query("SELECT COUNT(*) FROM workouts WHERE dirty = 1")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM workouts WHERE uid = :uid LIMIT 1")
    suspend fun find(uid: String): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE dirty = 1 ORDER BY changedAtEpochSeconds, uid")
    suspend fun pending(): List<WorkoutEntity>

    @Query("SELECT uid FROM workouts WHERE dirty = 1")
    suspend fun dirtyIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WorkoutEntity>)

    @Query("DELETE FROM workouts WHERE dirty = 0")
    suspend fun clearClean()

    @Query("DELETE FROM workouts WHERE uid = :uid")
    suspend fun deleteById(uid: String)

    @Query("DELETE FROM workouts WHERE uid = :uid AND localVersion = :version AND deleted = 1")
    suspend fun deleteAcknowledged(uid: String, version: Long)

    @Query("UPDATE workouts SET dirty = 0 WHERE uid = :uid AND localVersion = :version AND deleted = 0")
    suspend fun markAcknowledged(uid: String, version: Long)
}

package com.studyschedule.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM cached_schedule WHERE id = 1 LIMIT 1")
    fun observeCached(): Flow<CachedScheduleEntity?>

    @Query("SELECT * FROM cached_schedule WHERE id = 1 LIMIT 1")
    suspend fun getCached(): CachedScheduleEntity?

    @Upsert
    suspend fun saveCached(entity: CachedScheduleEntity)

    @Query("SELECT * FROM local_overlay WHERE id = 1 LIMIT 1")
    fun observeOverlay(): Flow<LocalOverlayEntity?>

    @Query("SELECT * FROM local_overlay WHERE id = 1 LIMIT 1")
    suspend fun getOverlay(): LocalOverlayEntity?

    @Upsert
    suspend fun saveOverlay(entity: LocalOverlayEntity)

    @Query("DELETE FROM local_overlay")
    suspend fun clearOverlay()
}


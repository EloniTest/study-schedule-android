package com.studyschedule.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_schedule")
data class CachedScheduleEntity(
    @PrimaryKey val id: Int = 1,
    val documentJson: String,
    val revision: Int,
    val publishedAt: String?,
)

@Entity(tableName = "local_overlay")
data class LocalOverlayEntity(
    @PrimaryKey val id: Int = 1,
    val overlayJson: String,
)


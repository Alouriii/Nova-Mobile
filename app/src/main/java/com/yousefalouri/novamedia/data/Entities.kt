package com.yousefalouri.novamedia.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_state")
data class MediaStateEntity(
    @PrimaryKey val contentId: String,
    val favorite: Boolean = false,
    val watched: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val mediaUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val manifestUrl: String,
    val enabled: Boolean = true,
    val checkedAt: Long = System.currentTimeMillis(),
)

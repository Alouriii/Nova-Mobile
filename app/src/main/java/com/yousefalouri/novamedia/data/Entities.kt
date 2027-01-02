package com.yousefalouri.novamedia.data

import androidx.room.Entity
import androidx.room.ColumnInfo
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
    @ColumnInfo(defaultValue = "''") val description: String = "",
    @ColumnInfo(defaultValue = "''") val version: String = "",
    @ColumnInfo(defaultValue = "'UNKNOWN'") val status: String = "UNKNOWN",
    val lastError: String? = null,
)

@Entity(tableName = "custom_lists")
data class CustomListEntity(
    @PrimaryKey val listId: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "custom_list_items",
    primaryKeys = ["listId", "contentId"],
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = CustomListEntity::class,
            parentColumns = ["listId"],
            childColumns = ["listId"],
            onDelete = androidx.room.ForeignKey.CASCADE,
        ),
    ],
    indices = [androidx.room.Index("listId")],
)
data class CustomListItemEntity(
    val listId: String,
    val contentId: String,
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val title: String = "",
    @ColumnInfo(defaultValue = "0") val year: Int = 0,
    @ColumnInfo(defaultValue = "''") val kindName: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "catalog_cache")
data class CatalogCacheEntity(
    @PrimaryKey val cacheKey: String,
    val responseJson: String,
    val fetchedAt: Long = System.currentTimeMillis(),
)

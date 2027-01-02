package com.yousefalouri.novamedia.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaStateDao {
    @Query("SELECT * FROM media_state ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MediaStateEntity>>

    @Query("SELECT * FROM media_state WHERE contentId = :contentId LIMIT 1")
    suspend fun get(contentId: String): MediaStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(state: MediaStateEntity)

    @Query("DELETE FROM media_state WHERE contentId = :contentId")
    suspend fun delete(contentId: String)

    @Query("UPDATE media_state SET positionMs = 0, durationMs = 0, mediaUri = NULL WHERE contentId = :contentId")
    suspend fun clearPlayback(contentId: String)
}

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(source: SourceEntity)

    @Query("SELECT * FROM sources WHERE id = :id LIMIT 1")
    suspend fun get(id: String): SourceEntity?

    @Query("UPDATE sources SET status = :status, checkedAt = :checkedAt, lastError = :lastError WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, checkedAt: Long, lastError: String?)

    @Query("UPDATE sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface CustomListDao {
    @Query("SELECT * FROM custom_lists ORDER BY createdAt DESC")
    fun observeLists(): Flow<List<CustomListEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun createList(list: CustomListEntity)

    @Query("UPDATE custom_lists SET name = :name WHERE listId = :listId")
    suspend fun renameList(listId: String, name: String)

    @Query("DELETE FROM custom_lists WHERE listId = :listId")
    suspend fun deleteList(listId: String)

    @Query("SELECT * FROM custom_list_items WHERE listId = :listId ORDER BY addedAt DESC")
    fun observeItems(listId: String): Flow<List<CustomListItemEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addItem(item: CustomListItemEntity)

    @Query("DELETE FROM custom_list_items WHERE listId = :listId AND contentId = :contentId")
    suspend fun removeItem(listId: String, contentId: String)
}

@Dao
interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clear()
}

@Dao
interface CatalogCacheDao {
    @Query("SELECT * FROM catalog_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun get(key: String): CatalogCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: CatalogCacheEntity)
}

@Database(
    entities = [
        MediaStateEntity::class,
        SourceEntity::class,
        CustomListEntity::class,
        CustomListItemEntity::class,
        RecentSearchEntity::class,
        CatalogCacheEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun mediaStateDao(): MediaStateDao
    abstract fun sourceDao(): SourceDao
    abstract fun customListDao(): CustomListDao
    abstract fun recentSearchDao(): RecentSearchDao
    abstract fun catalogCacheDao(): CatalogCacheDao
}

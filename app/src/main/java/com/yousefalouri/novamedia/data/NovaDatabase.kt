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
}

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(source: SourceEntity)

    @Query("UPDATE sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun delete(id: String)
}

@Database(entities = [MediaStateEntity::class, SourceEntity::class], version = 1, exportSchema = false)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun mediaStateDao(): MediaStateDao
    abstract fun sourceDao(): SourceDao
}

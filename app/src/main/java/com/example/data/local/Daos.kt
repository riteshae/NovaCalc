package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_entries ORDER BY isPinned DESC, timestamp DESC")
    fun observeAll(): Flow<List<HistoryEntry>>

    @Query(
        "SELECT * FROM history_entries " +
            "WHERE expression LIKE '%' || :query || '%' OR result LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' " +
            "ORDER BY isPinned DESC, timestamp DESC"
    )
    fun search(query: String): Flow<List<HistoryEntry>>

    @Query("SELECT * FROM history_entries ORDER BY isPinned DESC, timestamp DESC")
    suspend fun getAllSnapshot(): List<HistoryEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<HistoryEntry>)

    @Update
    suspend fun update(entry: HistoryEntry)

    @Query("UPDATE history_entries SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history_entries WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM history_entries")
    suspend fun clearAll()
}

@Dao
interface UserConstantDao {
    @Query("SELECT * FROM user_constants ORDER BY name ASC")
    fun observeAll(): Flow<List<UserConstant>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(constant: UserConstant): Long

    @Query("DELETE FROM user_constants WHERE id = :id")
    suspend fun deleteById(id: Long)
}

package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myapplication.data.database.entity.SyncQueueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncItem(item: SyncQueueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncItems(items: List<SyncQueueEntity>)

    @Query("SELECT * FROM sync_queue WHERE status = 'PENDING' OR status = 'SYNCING' ORDER BY timestamp ASC")
    suspend fun getPendingSyncItems(): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue ORDER BY timestamp DESC")
    fun getAllSyncItems(): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE status = :status ORDER BY timestamp ASC")
    suspend fun getSyncItemsByStatus(status: String): List<SyncQueueEntity>

    @Query("UPDATE sync_queue SET status = :status, retryCount = :retryCount WHERE id = :id")
    suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun deleteSyncItem(id: String)

    @Query("SELECT COUNT(*) FROM sync_queue")
    suspend fun getSyncItemCount(): Int

    @Query("DELETE FROM sync_queue WHERE status = 'SYNCED'")
    suspend fun clearSyncedItems()
}

package com.pickup.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pickup.mobile.data.local.entity.GameDraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DraftDao {
    @Query("SELECT * FROM game_drafts WHERE ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeAll(ownerId: Long): Flow<List<GameDraftEntity>>

    @Query("SELECT * FROM game_drafts WHERE localId = :localId")
    suspend fun get(localId: Long): GameDraftEntity?

    @Insert
    suspend fun insert(draft: GameDraftEntity): Long

    @Update
    suspend fun update(draft: GameDraftEntity)

    @Query("UPDATE game_drafts SET status = :status, errorMessage = :errorMessage, updatedAt = :updatedAt WHERE localId = :localId")
    suspend fun updateStatus(localId: Long, status: String, errorMessage: String?, updatedAt: Long)

    @Query("DELETE FROM game_drafts WHERE localId = :localId")
    suspend fun delete(localId: Long)
}

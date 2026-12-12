package com.pickup.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.pickup.mobile.data.local.entity.GameEntity
import com.pickup.mobile.data.local.entity.MyGameEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MyGamesDao {
    @Query(
        """
        SELECT games.* FROM games
        INNER JOIN my_games ON my_games.gameId = games.id
        WHERE my_games.role = :role AND games.startsAt > :now
        ORDER BY games.startsAt, games.id
        """,
    )
    abstract fun observeUpcoming(role: String, now: Long): Flow<List<GameEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(refs: List<MyGameEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(ref: MyGameEntity)

    @Query("DELETE FROM my_games WHERE gameId = :gameId AND role = :role")
    abstract suspend fun delete(gameId: Long, role: String)

    @Query("DELETE FROM my_games WHERE role = :role")
    abstract suspend fun deleteRole(role: String)

    @Query("DELETE FROM my_games")
    abstract suspend fun clear()

    @Upsert
    abstract suspend fun upsertGames(games: List<GameEntity>)

    @Transaction
    open suspend fun replaceRole(role: String, games: List<GameEntity>) {
        upsertGames(games)
        deleteRole(role)
        insert(games.map { MyGameEntity(gameId = it.id, role = role) })
    }
}

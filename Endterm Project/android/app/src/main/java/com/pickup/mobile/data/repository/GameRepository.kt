package com.pickup.mobile.data.repository

import com.pickup.mobile.data.local.SessionStore
import com.pickup.mobile.data.local.dao.GameDao
import com.pickup.mobile.data.local.dao.MyGamesDao
import com.pickup.mobile.data.local.entity.MyGameEntity
import com.pickup.mobile.data.mapper.toDomain
import com.pickup.mobile.data.mapper.toEntity
import com.pickup.mobile.data.remote.PickUpApi
import com.pickup.mobile.data.remote.apiCall
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Game
import com.pickup.mobile.domain.model.MyGamesRole
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.domain.model.Sport
import com.pickup.mobile.domain.model.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Games come from the server and are cached in Room. Screens observe the cache (it works offline)
 * and ask for a refresh when they open; Flow pushes every change to the UI.
 */
class GameRepository(
    private val api: PickUpApi,
    private val gameDao: GameDao,
    private val myGamesDao: MyGamesDao,
    private val sessionStore: SessionStore,
) {
    fun observeUpcoming(sport: Sport?, search: String): Flow<List<Game>> =
        gameDao.observeUpcoming(sport?.apiValue, search.trim(), System.currentTimeMillis())
            .map { list -> list.map { it.toDomain() } }

    suspend fun refreshUpcoming(sport: Sport?, search: String): Outcome<Unit> {
        val query = search.trim()
        return apiCall { api.games(sport?.apiValue, query.ifEmpty { null }, PickUpApi.MAX_PAGE_SIZE) }
            .map { page ->
                gameDao.replaceUpcoming(sport?.apiValue, query, System.currentTimeMillis(), page.items.map { it.toEntity() })
            }
    }

    fun observeGame(id: Long): Flow<Game?> = gameDao.observeGame(id).map { it?.toDomain() }

    suspend fun refreshGame(id: Long): Outcome<Unit> {
        val result = apiCall { api.game(id) }
        if (result is Outcome.Failure && (result.error as? AppError.Server)?.code == 404) {
            gameDao.delete(id)
        }
        return result.map { gameDao.upsert(it.toEntity()) }
    }

    suspend fun join(id: Long): Outcome<Unit> = apiCall { api.joinGame(id) }.map { game ->
        gameDao.upsert(game.toEntity())
        myGamesDao.insert(MyGameEntity(gameId = id, role = MyGamesRole.PLAYER.apiValue))
    }

    suspend fun leave(id: Long): Outcome<Unit> {
        val userId = sessionStore.current()?.userId
            ?: return Outcome.Failure(AppError.Unauthorized("Sign in to leave a game"))
        return apiCall { api.leaveGame(id, userId) }.map { game ->
            gameDao.upsert(game.toEntity())
            myGamesDao.delete(gameId = id, role = MyGamesRole.PLAYER.apiValue)
        }
    }

    fun observeMyGames(role: MyGamesRole): Flow<List<Game>> =
        myGamesDao.observeUpcoming(role.apiValue, System.currentTimeMillis())
            .map { list -> list.map { it.toDomain() } }

    suspend fun refreshMyGames(role: MyGamesRole): Outcome<Unit> =
        apiCall { api.myGames(role.apiValue, UPCOMING, PickUpApi.MAX_PAGE_SIZE) }
            .map { page -> myGamesDao.replaceRole(role.apiValue, page.items.map { it.toEntity() }) }

    private companion object {
        const val UPCOMING = "upcoming"
    }
}

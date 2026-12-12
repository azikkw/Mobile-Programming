package com.pickup.mobile.data.repository

import com.pickup.mobile.data.local.SessionStore
import com.pickup.mobile.data.local.dao.DraftDao
import com.pickup.mobile.data.local.dao.GameDao
import com.pickup.mobile.data.local.dao.MyGamesDao
import com.pickup.mobile.data.local.entity.MyGameEntity
import com.pickup.mobile.data.mapper.toCreateDto
import com.pickup.mobile.data.mapper.toDomain
import com.pickup.mobile.data.mapper.toEntity
import com.pickup.mobile.data.remote.PickUpApi
import com.pickup.mobile.data.remote.apiCall
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.DraftInput
import com.pickup.mobile.domain.model.DraftStatus
import com.pickup.mobile.domain.model.GameDraft
import com.pickup.mobile.domain.model.MyGamesRole
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.work.PublishScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Instant

sealed interface PublishResult {
    data class Published(val gameId: Long, val title: String) : PublishResult

    /** A temporary problem (no connection, server error): the job should try again later. */
    data class Retry(val title: String, val reason: String) : PublishResult

    /** The server refused the game; the user has to change the draft. */
    data class Rejected(val title: String, val reason: String) : PublishResult

    /** The draft was deleted in the meantime. */
    data object Missing : PublishResult
}

/**
 * Drafts let a signed-in user organize a game without a connection. They are stored in Room per user;
 * "Publish" hands the draft to WorkManager, which sends it when the device is online.
 */
class DraftRepository(
    private val api: PickUpApi,
    private val draftDao: DraftDao,
    private val gameDao: GameDao,
    private val myGamesDao: MyGamesDao,
    private val sessionStore: SessionStore,
    private val scheduler: PublishScheduler,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDrafts(): Flow<List<GameDraft>> = sessionStore.session
        .map { it?.userId }
        .distinctUntilChanged()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList<GameDraft>())
            } else {
                draftDao.observeAll(userId).map { list -> list.map { it.toDomain() } }
            }
        }

    suspend fun getDraft(localId: Long): GameDraft? {
        val ownerId = sessionStore.current()?.userId ?: return null
        return draftDao.get(localId)?.takeIf { it.ownerId == ownerId }?.toDomain()
    }

    /**
     * Inserts a new draft ([localId] = 0) or updates an existing one and returns its id.
     * Editing a draft that is waiting to be published stops that publication.
     */
    suspend fun save(localId: Long, input: DraftInput): Long? {
        val ownerId = sessionStore.current()?.userId ?: return null
        val entity = input.toEntity(localId = localId, ownerId = ownerId, now = Instant.now())
        return if (localId == 0L) {
            draftDao.insert(entity)
        } else {
            scheduler.cancel(localId)
            draftDao.update(entity)
            localId
        }
    }

    suspend fun delete(localId: Long) {
        scheduler.cancel(localId)
        draftDao.delete(localId)
    }

    /** Queues the draft; the background job publishes it as soon as there is a connection. */
    suspend fun queueForPublishing(localId: Long) {
        draftDao.updateStatus(localId, DraftStatus.QUEUED.name, null, System.currentTimeMillis())
        scheduler.enqueue(localId)
    }

    /** Called by the background job: sends the draft to POST /games. */
    suspend fun publish(localId: Long): PublishResult {
        val draft = draftDao.get(localId) ?: return PublishResult.Missing
        val body = draft.toCreateDto()
            ?: return reject(localId, draft.title, "The draft is incomplete. Open it and fill in every field.")

        val session = sessionStore.current()
        if (session == null || session.userId != draft.ownerId) {
            return reject(localId, draft.title, "Sign in as the draft's author to publish it.")
        }

        return when (val result = apiCall { api.createGame(body) }) {
            is Outcome.Success -> {
                val game = result.data
                gameDao.upsert(game.toEntity())
                myGamesDao.insert(MyGameEntity(gameId = game.id, role = MyGamesRole.ORGANIZER.apiValue))
                draftDao.delete(localId)
                PublishResult.Published(gameId = game.id, title = game.title)
            }
            is Outcome.Failure -> when (val error = result.error) {
                AppError.Network -> PublishResult.Retry(draft.title, error.message)
                is AppError.Server -> if (error.code >= 500) {
                    PublishResult.Retry(draft.title, error.message)
                } else {
                    reject(localId, draft.title, error.message)
                }
                else -> reject(localId, draft.title, error.message)
            }
        }
    }

    /** Marks the draft as failed so the user sees the reason and can fix it. */
    suspend fun markFailed(localId: Long, reason: String) {
        draftDao.updateStatus(localId, DraftStatus.FAILED.name, reason, System.currentTimeMillis())
    }

    private suspend fun reject(localId: Long, title: String, reason: String): PublishResult {
        markFailed(localId, reason)
        return PublishResult.Rejected(title, reason)
    }
}

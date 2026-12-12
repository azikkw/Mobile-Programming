package com.pickup.mobile.data.repository

import com.pickup.mobile.data.local.dao.GameDao
import com.pickup.mobile.data.local.dao.VenueDao
import com.pickup.mobile.data.mapper.toCreateDto
import com.pickup.mobile.data.mapper.toDomain
import com.pickup.mobile.data.mapper.toEntity
import com.pickup.mobile.data.remote.PickUpApi
import com.pickup.mobile.data.remote.apiCall
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.domain.model.Venue
import com.pickup.mobile.domain.model.VenueDetails
import com.pickup.mobile.domain.model.VenueInput
import com.pickup.mobile.domain.model.map
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

class VenueRepository(
    private val api: PickUpApi,
    private val venueDao: VenueDao,
    private val gameDao: GameDao,
) {
    fun observeVenues(search: String): Flow<List<Venue>> =
        venueDao.observeVenues(search.trim()).map { list -> list.map { it.toDomain() } }

    suspend fun refreshVenues(search: String): Outcome<Unit> {
        val query = search.trim()
        return apiCall { api.venues(query.ifEmpty { null }, PickUpApi.MAX_PAGE_SIZE) }
            .map { page -> venueDao.replaceMatching(query, page.items.map { it.toEntity() }) }
    }

    fun observeDetails(id: Long): Flow<VenueDetails?> =
        venueDao.observeWithGames(id).map { it?.toDomain(Instant.now()) }

    /** Loads the venue and its upcoming games in parallel. */
    suspend fun refreshDetails(id: Long): Outcome<Unit> = coroutineScope {
        val venueRequest = async { apiCall { api.venue(id) } }
        val gamesRequest = async { apiCall { api.venueGames(id) } }
        val venue = venueRequest.await()
        val games = gamesRequest.await()

        if (venue is Outcome.Failure) {
            if ((venue.error as? AppError.Server)?.code == 404) {
                venueDao.delete(id)
            }
            return@coroutineScope Outcome.Failure(venue.error)
        }
        if (games is Outcome.Failure) {
            return@coroutineScope Outcome.Failure(games.error)
        }
        venueDao.upsert((venue as Outcome.Success).data.toEntity())
        val entities = (games as Outcome.Success).data.map { it.toEntity() }
        gameDao.replaceUpcomingAtVenue(id, System.currentTimeMillis(), entities)
        Outcome.Success(Unit)
    }

    suspend fun createVenue(input: VenueInput): Outcome<Venue> =
        apiCall { api.createVenue(input.toCreateDto()) }.map { dto ->
            val entity = dto.toEntity()
            venueDao.upsert(entity)
            entity.toDomain()
        }
}

package com.pickup.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.pickup.mobile.data.local.entity.GameEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class GameDao {
    /** Upcoming, not cancelled games, filtered the same way the server filters GET /games. */
    @Query(
        """
        SELECT * FROM games
        WHERE startsAt > :now AND status != 'cancelled'
          AND (:sport IS NULL OR sport = :sport)
          AND (:search = '' OR title LIKE '%' || :search || '%'
               OR venueName LIKE '%' || :search || '%'
               OR venueDistrict LIKE '%' || :search || '%')
        ORDER BY startsAt, id
        """,
    )
    abstract fun observeUpcoming(sport: String?, search: String, now: Long): Flow<List<GameEntity>>

    @Query(
        """
        SELECT id FROM games
        WHERE startsAt > :now AND status != 'cancelled'
          AND (:sport IS NULL OR sport = :sport)
          AND (:search = '' OR title LIKE '%' || :search || '%'
               OR venueName LIKE '%' || :search || '%'
               OR venueDistrict LIKE '%' || :search || '%')
        """,
    )
    abstract suspend fun upcomingIds(sport: String?, search: String, now: Long): List<Long>

    @Query("SELECT id FROM games WHERE venueId = :venueId AND startsAt > :now")
    abstract suspend fun upcomingIdsAtVenue(venueId: Long, now: Long): List<Long>

    @Query("SELECT * FROM games WHERE id = :id")
    abstract fun observeGame(id: Long): Flow<GameEntity?>

    @Upsert
    abstract suspend fun upsert(games: List<GameEntity>)

    @Upsert
    abstract suspend fun upsert(game: GameEntity)

    @Query("DELETE FROM games WHERE id IN (:ids)")
    abstract suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM games WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /** After sign-in or sign-out the "joined" and "organizer" marks belong to another user. */
    @Query("UPDATE games SET isJoined = 0, isOrganizer = 0")
    abstract suspend fun clearViewerFlags()

    /**
     * Saves a fresh server list for one filter: games that match the filter locally but are no longer
     * returned by the server (cancelled, deleted, moved) are removed, the rest are inserted or updated.
     */
    @Transaction
    open suspend fun replaceUpcoming(sport: String?, search: String, now: Long, games: List<GameEntity>) {
        val freshIds = games.map { it.id }.toSet()
        val staleIds = upcomingIds(sport, search, now).filterNot { it in freshIds }
        if (staleIds.isNotEmpty()) {
            deleteByIds(staleIds)
        }
        upsert(games)
    }

    /** The same as [replaceUpcoming] for the upcoming games of one venue. */
    @Transaction
    open suspend fun replaceUpcomingAtVenue(venueId: Long, now: Long, games: List<GameEntity>) {
        val freshIds = games.map { it.id }.toSet()
        val staleIds = upcomingIdsAtVenue(venueId, now).filterNot { it in freshIds }
        if (staleIds.isNotEmpty()) {
            deleteByIds(staleIds)
        }
        upsert(games)
    }
}

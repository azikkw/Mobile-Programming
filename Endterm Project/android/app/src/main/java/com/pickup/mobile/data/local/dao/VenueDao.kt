package com.pickup.mobile.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.pickup.mobile.data.local.entity.VenueEntity
import com.pickup.mobile.data.local.entity.VenueWithGames
import kotlinx.coroutines.flow.Flow

@Dao
abstract class VenueDao {
    @Query(
        """
        SELECT * FROM venues
        WHERE :search = '' OR name LIKE '%' || :search || '%'
              OR address LIKE '%' || :search || '%'
              OR district LIKE '%' || :search || '%'
        ORDER BY name COLLATE NOCASE, id
        """,
    )
    abstract fun observeVenues(search: String): Flow<List<VenueEntity>>

    @Query(
        """
        SELECT id FROM venues
        WHERE :search = '' OR name LIKE '%' || :search || '%'
              OR address LIKE '%' || :search || '%'
              OR district LIKE '%' || :search || '%'
        """,
    )
    abstract suspend fun ids(search: String): List<Long>

    @Transaction
    @Query("SELECT * FROM venues WHERE id = :id")
    abstract fun observeWithGames(id: Long): Flow<VenueWithGames?>

    @Upsert
    abstract suspend fun upsert(venues: List<VenueEntity>)

    @Upsert
    abstract suspend fun upsert(venue: VenueEntity)

    @Query("DELETE FROM venues WHERE id IN (:ids)")
    abstract suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM venues WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Transaction
    open suspend fun replaceMatching(search: String, venues: List<VenueEntity>) {
        val freshIds = venues.map { it.id }.toSet()
        val staleIds = ids(search).filterNot { it in freshIds }
        if (staleIds.isNotEmpty()) {
            deleteByIds(staleIds)
        }
        upsert(venues)
    }
}

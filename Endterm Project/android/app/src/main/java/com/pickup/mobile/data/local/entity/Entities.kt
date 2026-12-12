package com.pickup.mobile.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "profile")
data class UserEntity(
    @PrimaryKey val id: Long,
    val email: String,
    val fullName: String,
    val skillLevel: String,
    val bio: String?,
    val createdAt: Long,
)

@Entity(tableName = "venues")
data class VenueEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val address: String,
    val district: String,
    val surface: String,
    val description: String?,
    val upcomingGamesCount: Int,
)

@Entity(tableName = "games", indices = [Index("venueId"), Index("startsAt")])
data class GameEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val sport: String,
    val level: String,
    /** Epoch milliseconds. */
    val startsAt: Long,
    val durationMinutes: Int,
    val capacity: Int,
    val price: Int,
    val description: String?,
    val status: String,
    val playersCount: Int,
    val spotsLeft: Int,
    val venueId: Long,
    val venueName: String,
    val venueAddress: String,
    val venueDistrict: String,
    val organizerId: Long,
    val organizerName: String,
    val isJoined: Boolean,
    val isOrganizer: Boolean,
)

@Entity(
    tableName = "my_games",
    primaryKeys = ["gameId", "role"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("gameId")],
)
data class MyGameEntity(
    val gameId: Long,
    val role: String,
)

@Entity(tableName = "game_drafts", indices = [Index("ownerId")])
data class GameDraftEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val ownerId: Long,
    val title: String,
    val sport: String,
    val level: String,
    /** Local date as ISO text (2026-12-20), or null while not chosen. */
    val date: String?,
    /** Local time as ISO text (18:30), or null while not chosen. */
    val time: String?,
    val durationMinutes: Int?,
    val capacity: Int?,
    val price: Int?,
    val description: String,
    val venueId: Long?,
    val venueName: String?,
    val status: String,
    val errorMessage: String?,
    val updatedAt: Long,
)

data class VenueWithGames(
    @Embedded val venue: VenueEntity,
    @Relation(parentColumn = "id", entityColumn = "venueId")
    val games: List<GameEntity>,
)

package com.pickup.mobile.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class Session(
    val userId: Long,
    val fullName: String,
)

data class User(
    val id: Long,
    val email: String,
    val fullName: String,
    val skillLevel: SkillLevel,
    val bio: String?,
    val createdAt: Instant,
)

data class VenueSummary(
    val id: Long,
    val name: String,
    val address: String,
    val district: String,
)

data class Game(
    val id: Long,
    val title: String,
    val sport: Sport,
    val level: GameLevel,
    val startsAt: Instant,
    val durationMinutes: Int,
    val capacity: Int,
    val price: Int,
    val description: String?,
    val status: GameStatus,
    val playersCount: Int,
    val spotsLeft: Int,
    val venue: VenueSummary,
    val organizerId: Long,
    val organizerName: String,
    val isJoined: Boolean,
    val isOrganizer: Boolean,
) {
    val hasStarted: Boolean
        get() = !startsAt.isAfter(Instant.now())

    /** The same rules the backend checks before letting someone join. */
    val isJoinable: Boolean
        get() = status == GameStatus.OPEN && spotsLeft > 0 && !hasStarted && !isJoined
}

data class Venue(
    val id: Long,
    val name: String,
    val address: String,
    val district: String,
    val surface: Surface,
    val description: String?,
    val upcomingGamesCount: Int,
)

data class VenueDetails(
    val venue: Venue,
    val upcomingGames: List<Game>,
)

data class GameDraft(
    val localId: Long,
    val title: String,
    val sport: Sport,
    val level: GameLevel,
    val date: LocalDate?,
    val time: LocalTime?,
    val durationMinutes: Int?,
    val capacity: Int?,
    val price: Int?,
    val description: String,
    val venueId: Long?,
    val venueName: String?,
    val status: DraftStatus,
    val errorMessage: String?,
    val updatedAt: Instant,
) {
    fun toInput(): DraftInput = DraftInput(
        title = title,
        sport = sport,
        level = level,
        date = date,
        time = time,
        durationMinutes = durationMinutes,
        capacity = capacity,
        price = price,
        description = description,
        venueId = venueId,
        venueName = venueName,
    )
}

data class DraftInput(
    val title: String,
    val sport: Sport,
    val level: GameLevel,
    val date: LocalDate?,
    val time: LocalTime?,
    val durationMinutes: Int?,
    val capacity: Int?,
    val price: Int?,
    val description: String,
    val venueId: Long?,
    val venueName: String?,
)

data class VenueInput(
    val name: String,
    val address: String,
    val district: String,
    val surface: Surface,
    val description: String,
)

enum class MyGamesRole(val apiValue: String, val label: String) {
    PLAYER("player", "Joined"),
    ORGANIZER("organizer", "Organized"),
}

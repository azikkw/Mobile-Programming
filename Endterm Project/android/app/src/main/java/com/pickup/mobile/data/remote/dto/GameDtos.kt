package com.pickup.mobile.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PageDto<T>(
    val items: List<T>,
    val total: Int,
    val page: Int,
    val size: Int,
    val pages: Int,
)

@Serializable
data class GameDto(
    val id: Long,
    val title: String,
    val sport: String,
    val level: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    val capacity: Int,
    val price: Int,
    val description: String? = null,
    val status: String,
    @SerialName("players_count") val playersCount: Int,
    @SerialName("spots_left") val spotsLeft: Int,
    val venue: VenueShortDto,
    val organizer: UserShortDto,
    @SerialName("is_joined") val isJoined: Boolean,
    @SerialName("is_organizer") val isOrganizer: Boolean,
)

@Serializable
data class GameCreateDto(
    val title: String,
    val sport: String,
    val level: String,
    /** ISO-8601 instant with a time zone, for example 2026-12-20T13:00:00Z. */
    @SerialName("starts_at") val startsAt: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    val capacity: Int,
    val price: Int,
    val description: String? = null,
    @SerialName("venue_id") val venueId: Long,
)

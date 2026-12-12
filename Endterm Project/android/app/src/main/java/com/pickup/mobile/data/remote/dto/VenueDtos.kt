package com.pickup.mobile.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VenueShortDto(
    val id: Long,
    val name: String,
    val address: String,
    val district: String,
)

@Serializable
data class VenueDto(
    val id: Long,
    val name: String,
    val address: String,
    val district: String,
    val surface: String,
    val description: String? = null,
    @SerialName("upcoming_games_count") val upcomingGamesCount: Int,
)

@Serializable
data class VenueCreateDto(
    val name: String,
    val address: String,
    val district: String,
    val surface: String,
    val description: String? = null,
)

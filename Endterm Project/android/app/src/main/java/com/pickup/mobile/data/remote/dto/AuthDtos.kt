package com.pickup.mobile.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
)

@Serializable
data class RegisterRequestDto(
    val email: String,
    @SerialName("full_name") val fullName: String,
    val password: String,
    @SerialName("skill_level") val skillLevel: String,
)

@Serializable
data class TokenDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("expires_in") val expiresIn: Long,
    val user: UserDto,
)

@Serializable
data class UserDto(
    val id: Long,
    val email: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("skill_level") val skillLevel: String,
    val bio: String? = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class UserShortDto(
    val id: Long,
    @SerialName("full_name") val fullName: String,
    @SerialName("skill_level") val skillLevel: String,
)

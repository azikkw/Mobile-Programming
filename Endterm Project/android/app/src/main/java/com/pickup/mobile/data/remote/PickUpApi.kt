package com.pickup.mobile.data.remote

import com.pickup.mobile.data.remote.dto.GameCreateDto
import com.pickup.mobile.data.remote.dto.GameDto
import com.pickup.mobile.data.remote.dto.LoginRequestDto
import com.pickup.mobile.data.remote.dto.PageDto
import com.pickup.mobile.data.remote.dto.RegisterRequestDto
import com.pickup.mobile.data.remote.dto.TokenDto
import com.pickup.mobile.data.remote.dto.UserDto
import com.pickup.mobile.data.remote.dto.VenueCreateDto
import com.pickup.mobile.data.remote.dto.VenueDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface PickUpApi {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): TokenDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): TokenDto

    /** Revokes the token on the server. */
    @POST("auth/logout")
    suspend fun logout()

    @GET("auth/me")
    suspend fun me(): UserDto

    @GET("users/me/games")
    suspend fun myGames(
        @Query("role") role: String,
        @Query("when") period: String,
        @Query("size") size: Int,
    ): PageDto<GameDto>

    /** Upcoming, not cancelled games, soonest first. Null parameters are not sent. */
    @GET("games")
    suspend fun games(
        @Query("sport") sport: String?,
        @Query("search") search: String?,
        @Query("size") size: Int,
    ): PageDto<GameDto>

    @GET("games/{id}")
    suspend fun game(@Path("id") id: Long): GameDto

    @POST("games")
    suspend fun createGame(@Body body: GameCreateDto): GameDto

    @POST("games/{id}/participants")
    suspend fun joinGame(@Path("id") id: Long): GameDto

    @DELETE("games/{id}/participants/{userId}")
    suspend fun leaveGame(@Path("id") id: Long, @Path("userId") userId: Long): GameDto

    @GET("venues")
    suspend fun venues(
        @Query("search") search: String?,
        @Query("size") size: Int,
    ): PageDto<VenueDto>

    @GET("venues/{id}")
    suspend fun venue(@Path("id") id: Long): VenueDto

    /** Upcoming, not cancelled games at the venue. */
    @GET("venues/{id}/games")
    suspend fun venueGames(@Path("id") id: Long): List<GameDto>

    @POST("venues")
    suspend fun createVenue(@Body body: VenueCreateDto): VenueDto

    companion object {
        const val MAX_PAGE_SIZE = 100
    }
}

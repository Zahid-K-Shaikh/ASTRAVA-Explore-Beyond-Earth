package com.astrava.explorer.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AstravaApi {
    // Authentication
    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterBody): AuthResponseDto

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginBody): AuthResponseDto

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshBody): AuthResponseDto

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body body: ForgotPasswordBody): MessageDto

    @GET("api/auth/me")
    suspend fun getMe(): UserSummaryDto

    // Astronomy & Catalog
    @GET("api/astronomy/sky")
    suspend fun getSky(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
    ): SkySnapshotDto

    @GET("api/astronomy/search")
    suspend fun searchObjects(
        @Query("q") query: String = "",
        @Query("category") category: String? = null,
        @Query("limit") limit: Int = 30,
    ): PaginatedObjectsDto

    @GET("api/astronomy/object/{id}")
    suspend fun getObject(@Path("id") id: String): CelestialObjectDto

    @GET("api/astronomy/events")
    suspend fun getEvents(@Query("limit") limit: Int = 10): List<AstronomyEventDto>

    @GET("api/planets")
    suspend fun getPlanets(): List<PlanetDto>

    @GET("api/satellites")
    suspend fun getSatellites(
        @Query("lat") lat: Double?,
        @Query("lon") lon: Double?,
    ): List<SatelliteDto>

    // Favorites
    @GET("api/favorites")
    suspend fun getFavorites(): List<FavoriteItemDto>

    @POST("api/favorites")
    suspend fun addFavorite(@Body body: FavoriteCreateBody): FavoriteItemDto

    @DELETE("api/favorites/{id}")
    suspend fun removeFavorite(@Path("id") id: String): Response<Unit>

    // History
    @POST("api/users/me/history")
    suspend fun logExploration(@Body body: ExplorationLogBody)

    // AI Assistant
    @POST("api/ai/chat")
    suspend fun chat(@Body body: AIChatBody): AIChatResponseDto
}

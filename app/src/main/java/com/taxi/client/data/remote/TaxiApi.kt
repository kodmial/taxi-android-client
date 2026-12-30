package com.taxi.client.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * HTTP contract of the taxi backend API.
 */
interface TaxiApi {
    @POST("api/v1/clients/register")
    suspend fun registerClient(@Body request: RegisterClientRequest): ClientDto

    @POST("api/v1/rides")
    suspend fun createRide(@Body request: CreateRideRequest): RideDto

    @GET("api/v1/rides/{id}")
    suspend fun getRide(@Path("id") id: Long): RideDto

    @GET("api/v1/rides")
    suspend fun getRides(
        @Query("client_id") clientId: Long? = null,
        @Query("status") status: String? = null
    ): List<RideDto>

    @POST("api/v1/rides/{id}/cancel")
    suspend fun cancelRide(
        @Path("id") id: Long,
        @Body request: CancelRideRequest
    ): RideDto
}

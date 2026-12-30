package com.taxi.client.data.remote

import com.taxi.client.core.result.ApiResult
import com.taxi.client.core.result.safeApiCall
import com.taxi.client.data.model.Client
import com.taxi.client.data.model.Ride
import com.taxi.client.data.model.RideStatus

/**
 * Repository that exposes the backend contract through domain models and [ApiResult].
 */
class TaxiRepository(
    private val api: TaxiApi
) {
    suspend fun registerClient(name: String, phone: String): ApiResult<Client> =
        safeApiCall {
            api.registerClient(RegisterClientRequest(name = name, phone = phone)).toDomain()
        }

    suspend fun createRide(
        clientId: Long,
        pickupAddress: String,
        destinationAddress: String
    ): ApiResult<Ride> = safeApiCall {
        api.createRide(
            CreateRideRequest(
                clientId = clientId,
                pickupAddress = pickupAddress,
                destinationAddress = destinationAddress
            )
        ).toDomain()
    }

    suspend fun getRide(id: Long): ApiResult<Ride> =
        safeApiCall { api.getRide(id).toDomain() }

    suspend fun getRides(
        clientId: Long? = null,
        status: RideStatus? = null
    ): ApiResult<List<Ride>> = safeApiCall {
        api.getRides(
            clientId = clientId,
            status = status?.apiValue
        ).map { it.toDomain() }
    }

    suspend fun cancelRide(id: Long, actorId: Long): ApiResult<Ride> =
        safeApiCall {
            api.cancelRide(
                id = id,
                request = CancelRideRequest(cancelledBy = "client", actorId = actorId)
            ).toDomain()
        }
}

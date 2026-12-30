package com.taxi.client.data.remote

import com.taxi.client.data.model.RideStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterClientRequest(
    val name: String,
    val phone: String
)

@Serializable
data class ClientDto(
    val id: Long,
    val name: String,
    val phone: String
)

@Serializable
data class CreateRideRequest(
    @SerialName("client_id")
    val clientId: Long,
    @SerialName("pickup_address")
    val pickupAddress: String,
    @SerialName("destination_address")
    val destinationAddress: String
)

@Serializable
data class CancelRideRequest(
    @SerialName("cancelled_by")
    val cancelledBy: String = "client",
    @SerialName("actor_id")
    val actorId: Long
)

@Serializable
data class RideDto(
    val id: Long,
    @SerialName("client_id")
    val clientId: Long,
    @SerialName("driver_id")
    val driverId: Long? = null,
    @SerialName("pickup_address")
    val pickupAddress: String,
    @SerialName("destination_address")
    val destinationAddress: String,
    val status: RideStatus,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("updated_at")
    val updatedAt: String
)

package com.taxi.client.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RideStatus(val apiValue: String) {
    @SerialName("pending")
    PENDING("pending"),

    @SerialName("accepted")
    ACCEPTED("accepted"),

    @SerialName("arrived")
    ARRIVED("arrived"),

    @SerialName("in_progress")
    IN_PROGRESS("in_progress"),

    @SerialName("completed")
    COMPLETED("completed"),

    @SerialName("cancelled")
    CANCELLED("cancelled");

    override fun toString(): String = apiValue

    companion object {
        fun fromApiValue(value: String): RideStatus =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown ride status: $value")
    }
}

data class Ride(
    val id: Long,
    val clientId: Long,
    val driverId: Long?,
    val pickupAddress: String,
    val destinationAddress: String,
    val status: RideStatus,
    val createdAt: String,
    val updatedAt: String
)

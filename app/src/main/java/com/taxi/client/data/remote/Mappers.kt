package com.taxi.client.data.remote

import com.taxi.client.data.model.Client
import com.taxi.client.data.model.Ride

fun ClientDto.toDomain(): Client = Client(
    id = id,
    name = name,
    phone = phone
)

fun RideDto.toDomain(): Ride = Ride(
    id = id,
    clientId = clientId,
    driverId = driverId,
    pickupAddress = pickupAddress,
    destinationAddress = destinationAddress,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

package com.taxi.client.data.remote

import com.taxi.client.core.network.NetworkClient
import com.taxi.client.core.network.NetworkConfig
import com.taxi.client.core.result.ApiError
import com.taxi.client.core.result.ApiResult
import com.taxi.client.core.result.toDomainError
import com.taxi.client.data.model.DomainError
import com.taxi.client.data.model.RideStatus
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaxiApiTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: TaxiRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val config = NetworkConfig(
            baseUrl = server.url("/").toString(),
            connectTimeoutMillis = 1_000L,
            readTimeoutMillis = 1_000L,
            writeTimeoutMillis = 1_000L
        )
        repository = TaxiRepository(NetworkClient.createApi(config))
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun registerClientSuccessSendsContractBodyAndMapsResponse() = runBlocking {
        server.enqueue(
            jsonResponse(
                """{"id":7,"name":"Alex","phone":"+79990001122"}"""
            )
        )

        val result = repository.registerClient(name = "Alex", phone = "+79990001122")

        assertTrue(result is ApiResult.Success)
        val client = (result as ApiResult.Success).data
        assertEquals(7L, client.id)
        assertEquals("Alex", client.name)
        assertEquals("+79990001122", client.phone)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/clients/register", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("Alex", body["name"]?.jsonPrimitive?.content)
        assertEquals("+79990001122", body["phone"]?.jsonPrimitive?.content)
    }

    @Test
    fun createRideSuccessSendsContractBodyAndMapsPendingRide() = runBlocking {
        server.enqueue(jsonResponse(rideJson(id = 11, status = "pending")))

        val result = repository.createRide(
            clientId = 7L,
            pickupAddress = "Lenina 1",
            destinationAddress = "Airport"
        )

        assertTrue(result is ApiResult.Success)
        val ride = (result as ApiResult.Success).data
        assertEquals(11L, ride.id)
        assertEquals(7L, ride.clientId)
        assertEquals("http://localhost", ride.pickupAddress)
        assertEquals("http://localhost:8080", ride.destinationAddress)
        assertEquals(RideStatus.PENDING, ride.status)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/rides", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("7", body["client_id"]?.jsonPrimitive?.content)
        assertEquals("Lenina 1", body["pickup_address"]?.jsonPrimitive?.content)
        assertEquals("Airport", body["destination_address"]?.jsonPrimitive?.content)
    }

    @Test
    fun getRideSuccessMapsRideStatusAndNullableDriver() = runBlocking {
        server.enqueue(jsonResponse(rideJson(id = 12, status = "in_progress", driverId = 5)))

        val result = repository.getRide(12L)

        assertTrue(result is ApiResult.Success)
        val ride = (result as ApiResult.Success).data
        assertEquals(RideStatus.IN_PROGRESS, ride.status)
        assertEquals(5L, ride.driverId)
        assertEquals("http://localhost", ride.pickupAddress)
        assertEquals("2026-01-01T10:00:00Z", ride.createdAt)

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v1/rides/12", request.path)
    }

    @Test
    fun getRidesSuccessPassesFiltersAndPreservesNewestFirstOrder() = runBlocking {
        server.enqueue(
            jsonResponse(
                """[
                    ${rideJson(id = 21, status = "completed", createdAt = "2026-01-02T10:00:00Z")},
                    ${rideJson(id = 20, status = "completed", createdAt = "2026-01-01T10:00:00Z")}
                ]"""
            )
        )

        val result = repository.getRides(clientId = 7L, status = RideStatus.COMPLETED)

        assertTrue(result is ApiResult.Success)
        val rides = (result as ApiResult.Success).data
        assertEquals(listOf(21L, 20L), rides.map { it.id })

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v1/rides", request.requestUrl?.encodedPath)
        assertEquals("7", request.requestUrl?.queryParameter("client_id"))
        assertEquals("completed", request.requestUrl?.queryParameter("status"))
    }

    @Test
    fun cancelRideSuccessSendsClientActorPayloadAndMapsCancelled() = runBlocking {
        server.enqueue(jsonResponse(rideJson(id = 30, status = "cancelled")))

        val result = repository.cancelRide(id = 30L, actorId = 7L)

        assertTrue(result is ApiResult.Success)
        assertEquals(RideStatus.CANCELLED, (result as ApiResult.Success).data.status)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/rides/30/cancel", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("client", body["cancelled_by"]?.jsonPrimitive?.content)
        assertEquals("7", body["actor_id"]?.jsonPrimitive?.content)
    }

    @Test
    fun getRideNotFoundMapsToTypedNotFoundError() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"detail":"Ride not found"}""")
        )

        val result = repository.getRide(999L)

        assertTrue(result is ApiResult.Error)
        val error = (result as ApiResult.Error).error
        assertTrue(error is ApiError.NotFound)
        assertEquals("""{"detail":"Ride not found"}""", (error as ApiError.NotFound).body)
        assertTrue(error.toDomainError() is DomainError.NotFound)
    }

    @Test
    fun cancelRideConflictMapsToTypedConflictError() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(409)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"detail":"Ride cannot be cancelled"}""")
        )

        val result = repository.cancelRide(id = 30L, actorId = 7L)

        assertTrue(result is ApiResult.Error)
        val error = (result as ApiResult.Error).error
        assertTrue(error is ApiError.Conflict)
        assertEquals("""{"detail":"Ride cannot be cancelled"}""", (error as ApiError.Conflict).body)
        assertTrue(error.toDomainError() is DomainError.Conflict)
    }

    @Test
    fun otherHttpErrorMapsToTypedHttpError() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("""{"detail":"Internal error"}""")
        )

        val result = repository.getRide(1L)

        assertTrue(result is ApiResult.Error)
        val error = (result as ApiResult.Error).error
        assertTrue(error is ApiError.Http)
        assertEquals(500, (error as ApiError.Http).statusCode)
        assertTrue(error.toDomainError() is DomainError.Server)
    }

    @Test
    fun networkFailureMapsToTypedNetworkError() = runBlocking {
        server.shutdown()

        val result = repository.getRide(1L)

        assertTrue(result is ApiResult.Error)
        val error = (result as ApiResult.Error).error
        assertTrue(error is ApiError.Network)
        assertTrue(error.toDomainError() is DomainError.Network)
    }

    @Test
    fun malformedJsonMapsToSerializationError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{"))

        val result = repository.getRide(1L)

        assertTrue(result is ApiResult.Error)
        val error = (result as ApiResult.Error).error
        assertTrue(error is ApiError.Serialization)
    }

    @Test
    fun defaultBaseUrlAndNormalizationMatchContract() {
        assertEquals("http://10.0.2.2:8000", NetworkConfig().baseUrl)
        assertEquals("http://10.0.2.2:8000/", NetworkConfig().normalizedBaseUrl)
        assertEquals("http://example.com/", NetworkConfig(baseUrl = " http://example.com ").normalizedBaseUrl)
    }

    private fun jsonResponse(body: String): MockResponse = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun rideJson(
        id: Long,
        status: String,
        driverId: Long? = null,
        createdAt: String = "2026-01-01T10:00:00Z"
    ): String {
        val driver = driverId?.toString() ?: "null"
        return """
            {
              "id": $id,
              "client_id": 7,
              "driver_id": $driver,
              "pickup_address": "http://localhost",
              "destination_address": "http://localhost:8080",
              "status": "$status",
              "created_at": "$createdAt",
              "updated_at": "2026-01-01T10:05:00Z"
            }
        """.trimIndent()
    }
}

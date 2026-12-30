package com.taxi.client.core.network

const val DEFAULT_BASE_URL = "http://10.0.2.2:8000"

data class NetworkConfig(
    val baseUrl: String = DEFAULT_BASE_URL,
    val connectTimeoutMillis: Long = 15_000L,
    val readTimeoutMillis: Long = 30_000L,
    val writeTimeoutMillis: Long = 30_000L,
    val enableLogging: Boolean = false,
    val retryOnConnectionFailure: Boolean = false
) {
    val normalizedBaseUrl: String
        get() = baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
}

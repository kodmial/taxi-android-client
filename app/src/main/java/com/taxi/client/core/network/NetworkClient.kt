package com.taxi.client.core.network

import com.taxi.client.data.remote.TaxiApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Factory for the configured Retrofit/OkHttp stack.
 */
object NetworkClient {
    val json: Json = createJson()

    fun createJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    fun createOkHttpClient(config: NetworkConfig = NetworkConfig()): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(config.connectTimeoutMillis, TimeUnit.MILLISECONDS)
            .readTimeout(config.readTimeoutMillis, TimeUnit.MILLISECONDS)
            .writeTimeout(config.writeTimeoutMillis, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(config.retryOnConnectionFailure)
            .apply {
                if (config.enableLogging) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BODY
                        }
                    )
                }
            }
            .build()

    fun createRetrofit(
        config: NetworkConfig = NetworkConfig(),
        client: OkHttpClient = createOkHttpClient(config)
    ): Retrofit = Retrofit.Builder()
        .baseUrl(config.normalizedBaseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    fun createApi(
        config: NetworkConfig = NetworkConfig(),
        client: OkHttpClient = createOkHttpClient(config)
    ): TaxiApi = createRetrofit(config, client).create(TaxiApi::class.java)

    fun createApi(baseUrl: String): TaxiApi =
        createApi(NetworkConfig(baseUrl = baseUrl))
}

package com.taxi.client.core.result

import com.taxi.client.data.model.DomainError
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Result of a network call with typed domain errors.
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val error: ApiError) : ApiResult<Nothing>

    val isSuccess: Boolean
        get() = this is Success

    val isError: Boolean
        get() = this is Error
}

/**
 * Typed errors produced by the API layer.
 */
sealed class ApiError {
    data class Network(val cause: Throwable? = null) : ApiError()
    data class Http(
        val statusCode: Int,
        val message: String? = null,
        val body: String? = null
    ) : ApiError()

    data class NotFound(
        val message: String? = null,
        val body: String? = null
    ) : ApiError()

    data class Conflict(
        val message: String? = null,
        val body: String? = null
    ) : ApiError()

    data class Serialization(val cause: Throwable? = null) : ApiError()
    data class Unknown(val cause: Throwable? = null) : ApiError()
}

fun <T> ApiResult<T>.getOrNull(): T? = when (this) {
    is ApiResult.Success -> data
    is ApiResult.Error -> null
}

fun ApiResult.Error.asDomainError(): DomainError = error.toDomainError()

/**
 * Executes a suspending API call and maps all failures into typed [ApiError] values.
 * Cancellation is always rethrown so structured concurrency keeps working.
 */
suspend fun <T> safeApiCall(call: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(call())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        ApiResult.Error(e.toApiError())
    } catch (e: IOException) {
        ApiResult.Error(ApiError.Network(e))
    } catch (e: SerializationException) {
        ApiResult.Error(ApiError.Serialization(e))
    } catch (e: Exception) {
        ApiResult.Error(ApiError.Unknown(e))
    }
}

private fun HttpException.toApiError(): ApiError {
    val response = response()
    val statusCode = response?.code() ?: -1
    val message = response?.message()
    val body = runCatching { response?.errorBody()?.string() }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }

    return when (statusCode) {
        404 -> ApiError.NotFound(message = message, body = body)
        409 -> ApiError.Conflict(message = message, body = body)
        else -> ApiError.Http(statusCode = statusCode, message = message, body = body)
    }
}

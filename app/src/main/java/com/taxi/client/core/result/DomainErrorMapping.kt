package com.taxi.client.core.result

import com.taxi.client.data.model.DomainError

/**
 * Maps transport-level [ApiError] values into domain-level errors.
 */
fun ApiError.toDomainError(): DomainError = when (this) {
    is ApiError.Network -> DomainError.Network(cause?.message)
    is ApiError.NotFound -> DomainError.NotFound(body ?: message)
    is ApiError.Conflict -> DomainError.Conflict(body ?: message)
    is ApiError.Http -> DomainError.Server(statusCode = statusCode, message = body ?: message)
    is ApiError.Serialization -> DomainError.Serialization(cause?.message)
    is ApiError.Unknown -> DomainError.Unknown(cause?.message)
}

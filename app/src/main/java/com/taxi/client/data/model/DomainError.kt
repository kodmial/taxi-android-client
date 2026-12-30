package com.taxi.client.data.model

/**
 * Domain-facing errors exposed by repositories.
 */
sealed interface DomainError {
    data class Network(val message: String? = null) : DomainError
    data class NotFound(val message: String? = null) : DomainError
    data class Conflict(val message: String? = null) : DomainError
    data class Server(val statusCode: Int, val message: String? = null) : DomainError
    data class Serialization(val message: String? = null) : DomainError
    data class Unknown(val message: String? = null) : DomainError
}

package com.pickup.mobile.domain.model

/** Result of an operation that talks to the server. */
sealed interface Outcome<out T> {
    data class Success<out T>(val data: T) : Outcome<T>

    data class Failure(val error: AppError) : Outcome<Nothing>
}

sealed interface AppError {
    val message: String

    data object Network : AppError {
        override val message: String = "No connection to the server. Check your internet and try again."
    }

    data class Unauthorized(override val message: String) : AppError

    /** 422: the server rejected some fields; [fields] maps a field name to its message. */
    data class Validation(val fields: Map<String, String>, override val message: String) : AppError

    /** Any other error response: 400, 403, 404, 409, 5xx. */
    data class Server(val code: Int, override val message: String) : AppError

    data class Unexpected(override val message: String) : AppError
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(data))
    is Outcome.Failure -> this
}

val Outcome<*>.errorOrNull: AppError?
    get() = (this as? Outcome.Failure)?.error

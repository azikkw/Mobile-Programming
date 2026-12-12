package com.pickup.mobile.data.remote

import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException

/**
 * Runs one API request and turns every possible failure into an [AppError],
 * so repositories and ViewModels never deal with exceptions.
 */
suspend fun <T> apiCall(request: suspend () -> T): Outcome<T> = try {
    Outcome.Success(request())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    Outcome.Failure(parseHttpError(e.code(), e.response()?.errorBody()?.string()))
} catch (e: IOException) {
    Outcome.Failure(AppError.Network)
} catch (e: SerializationException) {
    Outcome.Failure(AppError.Unexpected("The server sent an unexpected response"))
}

private val ERROR_JSON = Json { ignoreUnknownKeys = true }

private const val VALUE_ERROR_PREFIX = "Value error, "

/**
 * The backend always answers errors as {"detail": "text"} or, for 422,
 * {"detail": [{"loc": ["body", "field"], "msg": "text"}, ...]}.
 */
internal fun parseHttpError(code: Int, body: String?): AppError {
    val detail = body?.let { runCatching { ERROR_JSON.parseToJsonElement(it) }.getOrNull() }
        ?.let { (it as? JsonObject)?.get("detail") }

    val text = (detail as? JsonPrimitive)?.contentOrNull
    val fields = (detail as? JsonArray)?.let(::parseFieldErrors).orEmpty()

    return when (code) {
        401 -> AppError.Unauthorized(text ?: "Please sign in again")
        422 -> AppError.Validation(fields, fields.values.firstOrNull() ?: text ?: "Some fields are invalid")
        else -> AppError.Server(code, text ?: defaultMessage(code))
    }
}

private fun parseFieldErrors(items: JsonArray): Map<String, String> = buildMap {
    items.forEach { item ->
        val obj = item as? JsonObject ?: return@forEach
        val field = obj["loc"]?.let(::lastLocPart) ?: return@forEach
        val message = obj["msg"]?.jsonPrimitive?.contentOrNull?.removePrefix(VALUE_ERROR_PREFIX) ?: return@forEach
        if (field !in this) {
            put(field, message)
        }
    }
}

private fun lastLocPart(loc: JsonElement): String? =
    runCatching { loc.jsonArray.lastOrNull()?.jsonPrimitive?.contentOrNull }.getOrNull()

private fun defaultMessage(code: Int): String = when (code) {
    403 -> "You are not allowed to do this"
    404 -> "Not found"
    409 -> "This conflicts with the current data"
    in 500..599 -> "The server is having problems. Try again later."
    else -> "Request failed ($code)"
}

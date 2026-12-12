package com.pickup.mobile.domain.validation

import com.pickup.mobile.domain.model.DraftInput
import com.pickup.mobile.domain.model.VenueInput
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Client-side checks with the same limits as the backend, so most mistakes are shown before a request is sent.
 * Each function returns a map of field name to message; an empty map means the input is valid.
 */
object Validators {
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 128
    const val NAME_MIN = 2
    const val NAME_MAX = 100
    const val TITLE_MIN = 3
    const val TITLE_MAX = 120
    const val DURATION_MIN = 30
    const val DURATION_MAX = 240
    const val CAPACITY_MIN = 2
    const val CAPACITY_MAX = 30
    const val PRICE_MAX = 100_000
    const val GAME_DESCRIPTION_MAX = 1000
    const val VENUE_NAME_MAX = 120
    const val VENUE_ADDRESS_MIN = 3
    const val VENUE_ADDRESS_MAX = 200
    const val VENUE_DISTRICT_MAX = 80
    const val VENUE_DESCRIPTION_MAX = 500

    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun emailError(value: String): String? = when {
        value.isBlank() -> "Enter your email"
        !EMAIL_REGEX.matches(value.trim()) -> "Enter a valid email"
        else -> null
    }

    fun signIn(email: String, password: String): Map<String, String> = buildMap {
        emailError(email)?.let { put("email", it) }
        if (password.isEmpty()) {
            put("password", "Enter your password")
        }
    }

    fun signUp(fullName: String, email: String, password: String): Map<String, String> = buildMap {
        lengthError(fullName.trim(), NAME_MIN, NAME_MAX, "Name")?.let { put("full_name", it) }
        emailError(email)?.let { put("email", it) }
        when {
            password.length < PASSWORD_MIN -> put("password", "At least $PASSWORD_MIN characters")
            password.length > PASSWORD_MAX -> put("password", "At most $PASSWORD_MAX characters")
        }
    }

    /** A draft only needs a title to be saved on the device. */
    fun draftForSaving(input: DraftInput): Map<String, String> = buildMap {
        lengthError(input.title.trim(), TITLE_MIN, TITLE_MAX, "Title")?.let { put("title", it) }
    }

    fun draftForPublishing(input: DraftInput, zone: ZoneId = ZoneId.systemDefault()): Map<String, String> = buildMap {
        putAll(draftForSaving(input))
        if (input.venueId == null) {
            put("venue_id", "Choose a venue")
        }
        if (input.date == null || input.time == null) {
            put("starts_at", "Choose the date and time")
        } else if (!LocalDateTime.of(input.date, input.time).atZone(zone).toInstant().isAfter(Instant.now())) {
            put("starts_at", "The game must start in the future")
        }
        rangeError(input.durationMinutes, DURATION_MIN, DURATION_MAX)?.let { put("duration_minutes", it) }
        rangeError(input.capacity, CAPACITY_MIN, CAPACITY_MAX)?.let { put("capacity", it) }
        rangeError(input.price, 0, PRICE_MAX)?.let { put("price", it) }
        if (input.description.trim().length > GAME_DESCRIPTION_MAX) {
            put("description", "At most $GAME_DESCRIPTION_MAX characters")
        }
    }

    fun venue(input: VenueInput): Map<String, String> = buildMap {
        lengthError(input.name.trim(), NAME_MIN, VENUE_NAME_MAX, "Name")?.let { put("name", it) }
        lengthError(input.address.trim(), VENUE_ADDRESS_MIN, VENUE_ADDRESS_MAX, "Address")?.let { put("address", it) }
        lengthError(input.district.trim(), NAME_MIN, VENUE_DISTRICT_MAX, "District")?.let { put("district", it) }
        if (input.description.trim().length > VENUE_DESCRIPTION_MAX) {
            put("description", "At most $VENUE_DESCRIPTION_MAX characters")
        }
    }

    private fun lengthError(value: String, min: Int, max: Int, name: String): String? = when {
        value.isEmpty() -> "$name is required"
        value.length < min -> "At least $min characters"
        value.length > max -> "At most $max characters"
        else -> null
    }

    private fun rangeError(value: Int?, min: Int, max: Int): String? = when (value) {
        null -> "Enter a number"
        !in min..max -> "From $min to $max"
        else -> null
    }
}

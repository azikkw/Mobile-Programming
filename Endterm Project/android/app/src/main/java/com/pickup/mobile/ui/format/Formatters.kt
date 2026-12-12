package com.pickup.mobile.ui.format

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Text formatting shared by all screens. Times are shown in the device's time zone. */
object Formatters {
    private val GAME_TIME = DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", Locale.ENGLISH)
    private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun gameTime(instant: Instant): String = GAME_TIME.format(instant.atZone(ZoneId.systemDefault()))

    fun date(instant: Instant): String = DATE.format(instant.atZone(ZoneId.systemDefault()))

    fun date(date: LocalDate): String = DATE.format(date)

    fun time(time: LocalTime): String = TIME.format(time)

    fun price(price: Int): String = if (price == 0) "Free" else "$price ₸"

    fun duration(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }

    fun spots(spotsLeft: Int): String = when (spotsLeft) {
        0 -> "Full"
        1 -> "1 spot left"
        else -> "$spotsLeft spots left"
    }
}

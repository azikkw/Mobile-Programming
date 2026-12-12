package com.pickup.mobile.data.mapper

import com.pickup.mobile.data.local.entity.GameDraftEntity
import com.pickup.mobile.data.local.entity.GameEntity
import com.pickup.mobile.data.local.entity.UserEntity
import com.pickup.mobile.data.local.entity.VenueEntity
import com.pickup.mobile.data.local.entity.VenueWithGames
import com.pickup.mobile.data.remote.dto.GameCreateDto
import com.pickup.mobile.data.remote.dto.GameDto
import com.pickup.mobile.data.remote.dto.UserDto
import com.pickup.mobile.data.remote.dto.VenueCreateDto
import com.pickup.mobile.data.remote.dto.VenueDto
import com.pickup.mobile.domain.model.DraftInput
import com.pickup.mobile.domain.model.DraftStatus
import com.pickup.mobile.domain.model.Game
import com.pickup.mobile.domain.model.GameDraft
import com.pickup.mobile.domain.model.GameLevel
import com.pickup.mobile.domain.model.GameStatus
import com.pickup.mobile.domain.model.SkillLevel
import com.pickup.mobile.domain.model.Sport
import com.pickup.mobile.domain.model.Surface
import com.pickup.mobile.domain.model.User
import com.pickup.mobile.domain.model.Venue
import com.pickup.mobile.domain.model.VenueDetails
import com.pickup.mobile.domain.model.VenueInput
import com.pickup.mobile.domain.model.VenueSummary
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId


/** The backend sends ISO-8601 date-times with an offset ("2026-12-20T13:00:00Z" or "+00:00"). */
private fun parseInstant(value: String): Instant = OffsetDateTime.parse(value).toInstant()

fun UserDto.toEntity(): UserEntity = UserEntity(
    id = id,
    email = email,
    fullName = fullName,
    skillLevel = skillLevel,
    bio = bio,
    createdAt = parseInstant(createdAt).toEpochMilli(),
)

fun UserEntity.toDomain(): User = User(
    id = id,
    email = email,
    fullName = fullName,
    skillLevel = SkillLevel.fromApi(skillLevel),
    bio = bio,
    createdAt = Instant.ofEpochMilli(createdAt),
)

fun VenueDto.toEntity(): VenueEntity = VenueEntity(
    id = id,
    name = name,
    address = address,
    district = district,
    surface = surface,
    description = description,
    upcomingGamesCount = upcomingGamesCount,
)

fun VenueEntity.toDomain(): Venue = Venue(
    id = id,
    name = name,
    address = address,
    district = district,
    surface = Surface.fromApi(surface),
    description = description,
    upcomingGamesCount = upcomingGamesCount,
)

fun VenueWithGames.toDomain(now: Instant): VenueDetails = VenueDetails(
    venue = venue.toDomain(),
    upcomingGames = games
        .filter { it.status != GameStatus.CANCELLED.apiValue && Instant.ofEpochMilli(it.startsAt).isAfter(now) }
        .sortedBy { it.startsAt }
        .map { it.toDomain() },
)

fun VenueInput.toCreateDto(): VenueCreateDto = VenueCreateDto(
    name = name.trim(),
    address = address.trim(),
    district = district.trim(),
    surface = surface.apiValue,
    description = description.trim().ifEmpty { null },
)

fun GameDto.toEntity(): GameEntity = GameEntity(
    id = id,
    title = title,
    sport = sport,
    level = level,
    startsAt = parseInstant(startsAt).toEpochMilli(),
    durationMinutes = durationMinutes,
    capacity = capacity,
    price = price,
    description = description,
    status = status,
    playersCount = playersCount,
    spotsLeft = spotsLeft,
    venueId = venue.id,
    venueName = venue.name,
    venueAddress = venue.address,
    venueDistrict = venue.district,
    organizerId = organizer.id,
    organizerName = organizer.fullName,
    isJoined = isJoined,
    isOrganizer = isOrganizer,
)

fun GameEntity.toDomain(): Game = Game(
    id = id,
    title = title,
    sport = Sport.fromApi(sport),
    level = GameLevel.fromApi(level),
    startsAt = Instant.ofEpochMilli(startsAt),
    durationMinutes = durationMinutes,
    capacity = capacity,
    price = price,
    description = description,
    status = GameStatus.fromApi(status),
    playersCount = playersCount,
    spotsLeft = spotsLeft,
    venue = VenueSummary(id = venueId, name = venueName, address = venueAddress, district = venueDistrict),
    organizerId = organizerId,
    organizerName = organizerName,
    isJoined = isJoined,
    isOrganizer = isOrganizer,
)

fun GameDraftEntity.toDomain(): GameDraft = GameDraft(
    localId = localId,
    title = title,
    sport = Sport.fromApi(sport),
    level = GameLevel.fromApi(level),
    date = date?.let(LocalDate::parse),
    time = time?.let(LocalTime::parse),
    durationMinutes = durationMinutes,
    capacity = capacity,
    price = price,
    description = description,
    venueId = venueId,
    venueName = venueName,
    status = runCatching { DraftStatus.valueOf(status) }.getOrDefault(DraftStatus.DRAFT),
    errorMessage = errorMessage,
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun DraftInput.toEntity(localId: Long, ownerId: Long, now: Instant): GameDraftEntity = GameDraftEntity(
    localId = localId,
    ownerId = ownerId,
    title = title.trim(),
    sport = sport.apiValue,
    level = level.apiValue,
    date = date?.toString(),
    time = time?.toString(),
    durationMinutes = durationMinutes,
    capacity = capacity,
    price = price,
    description = description.trim(),
    venueId = venueId,
    venueName = venueName,
    status = DraftStatus.DRAFT.name,
    errorMessage = null,
    updatedAt = now.toEpochMilli(),
)

/**
 * The request body for POST /games, or null if the draft is incomplete.
 * The local date and time are converted to an instant in the device's time zone.
 */
fun GameDraftEntity.toCreateDto(zone: ZoneId = ZoneId.systemDefault()): GameCreateDto? {
    val localDate = date?.let(LocalDate::parse) ?: return null
    val localTime = time?.let(LocalTime::parse) ?: return null
    return GameCreateDto(
        title = title,
        sport = sport,
        level = level,
        startsAt = LocalDateTime.of(localDate, localTime).atZone(zone).toInstant().toString(),
        durationMinutes = durationMinutes ?: return null,
        capacity = capacity ?: return null,
        price = price ?: return null,
        description = description.ifEmpty { null },
        venueId = venueId ?: return null,
    )
}

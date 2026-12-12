package com.pickup.mobile.domain.model

enum class Sport(val apiValue: String, val label: String) {
    FOOTBALL("football", "Football"),
    BASKETBALL("basketball", "Basketball"),
    VOLLEYBALL("volleyball", "Volleyball");

    companion object {
        fun fromApi(value: String): Sport = entries.firstOrNull { it.apiValue == value } ?: FOOTBALL
    }
}

enum class GameLevel(val apiValue: String, val label: String) {
    ANY("any", "Any level"),
    BEGINNER("beginner", "Beginner"),
    INTERMEDIATE("intermediate", "Intermediate"),
    ADVANCED("advanced", "Advanced");

    companion object {
        fun fromApi(value: String): GameLevel = entries.firstOrNull { it.apiValue == value } ?: ANY
    }
}

enum class SkillLevel(val apiValue: String, val label: String) {
    BEGINNER("beginner", "Beginner"),
    INTERMEDIATE("intermediate", "Intermediate"),
    ADVANCED("advanced", "Advanced");

    companion object {
        fun fromApi(value: String): SkillLevel = entries.firstOrNull { it.apiValue == value } ?: BEGINNER
    }
}

enum class GameStatus(val apiValue: String, val label: String) {
    OPEN("open", "Open"),
    CLOSED("closed", "Registration closed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromApi(value: String): GameStatus = entries.firstOrNull { it.apiValue == value } ?: OPEN
    }
}

enum class Surface(val apiValue: String, val label: String) {
    GRASS("grass", "Grass"),
    ARTIFICIAL("artificial", "Artificial turf"),
    INDOOR("indoor", "Indoor"),
    HARD_COURT("hard_court", "Hard court"),
    SAND("sand", "Sand");

    companion object {
        fun fromApi(value: String): Surface = entries.firstOrNull { it.apiValue == value } ?: GRASS
    }
}

enum class DraftStatus {
    /** Saved on the device only. */
    DRAFT,

    /** Waiting for the background job to publish it (for example until the device is online). */
    QUEUED,

    /** The server refused it, or it could not be sent; [GameDraft.errorMessage] says why. */
    FAILED,
}

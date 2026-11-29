package com.example.taskflow.domain

data class TaskFormErrors(
    val title: String? = null,
    val hours: String? = null,
    val tags: String? = null
) {
    val hasErrors: Boolean get() = title != null || hours != null || tags != null
}

object TaskValidator {
    const val TITLE_MAX_LENGTH = 50
    const val HOURS_MIN = 1
    const val HOURS_MAX = 100
    const val TAGS_MAX = 5
    const val TAG_MAX_LENGTH = 20

    fun parseTags(text: String): Set<String> =
        text.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun validate(title: String, hours: String, tags: String): TaskFormErrors {
        val trimmedTitle = title.trim()
        val titleError = when {
            trimmedTitle.isEmpty() -> "Title is required"
            trimmedTitle.length > TITLE_MAX_LENGTH -> "At most $TITLE_MAX_LENGTH characters"
            else -> null
        }

        val hoursValue = hours.trim().toIntOrNull()
        val hoursError = when {
            hours.isBlank() -> "Estimate is required"
            hoursValue == null -> "Enter a whole number"
            hoursValue !in HOURS_MIN..HOURS_MAX -> "Must be between $HOURS_MIN and $HOURS_MAX hours"
            else -> null
        }

        val tagList = parseTags(tags)
        val tagsError = when {
            tagList.size > TAGS_MAX -> "At most $TAGS_MAX tags"
            tagList.any { it.length > TAG_MAX_LENGTH } -> "Each tag must be at most $TAG_MAX_LENGTH characters"
            else -> null
        }

        return TaskFormErrors(title = titleError, hours = hoursError, tags = tagsError)
    }
}

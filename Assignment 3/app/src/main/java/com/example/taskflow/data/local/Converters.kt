package com.example.taskflow.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromTags(tags: Set<String>): String = tags.joinToString(",")

    @TypeConverter
    fun toTags(value: String): Set<String> =
        value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

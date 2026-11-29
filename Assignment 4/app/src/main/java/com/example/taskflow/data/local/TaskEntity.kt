package com.example.taskflow.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.taskflow.model.Priority

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "priority")
    val priority: Priority,

    @ColumnInfo(name = "estimate_hours")
    val estimateHours: Int,

    @ColumnInfo(name = "assignee")
    val assignee: String,

    @ColumnInfo(name = "tags")
    val tags: Set<String>,

    @ColumnInfo(name = "done")
    val done: Boolean,
)

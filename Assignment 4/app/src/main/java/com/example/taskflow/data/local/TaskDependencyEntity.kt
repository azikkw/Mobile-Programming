package com.example.taskflow.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "task_dependencies",
    primaryKeys = ["task_id", "depends_on_id"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["task_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["depends_on_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("task_id"), Index("depends_on_id")]
)
data class TaskDependencyEntity(
    @ColumnInfo(name = "task_id")
    val taskId: Int,

    @ColumnInfo(name = "depends_on_id")
    val dependsOnId: Int,
)

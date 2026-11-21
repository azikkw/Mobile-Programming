package com.example.taskflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TaskEntity::class, TaskDependencyEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class TaskFlowDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    abstract fun taskDependencyDao(): TaskDependencyDao

    companion object {
        private const val DATABASE_NAME = "taskflow_database"

        @Volatile
        private var instance: TaskFlowDatabase? = null

        fun getDatabase(context: Context): TaskFlowDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaskFlowDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(SeedCallback)
                    .build()
                    .also { instance = it }
            }
    }

    private object SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            val tasks = listOf(
                arrayOf<Any>(1, "Design database", "HIGH", 6, "Alice", "backend,design", 0),
                arrayOf<Any>(2, "Write unit tests", "MEDIUM", 4, "Alice", "backend,testing", 0),
                arrayOf<Any>(3, "Build login screen", "HIGH", 8, "Bob", "frontend", 0),
                arrayOf<Any>(4, "Update documentation", "LOW", 2, "Bob", "docs", 0),
                arrayOf<Any>(5, "Fix payment bug", "HIGH", 3, "Alice", "backend,bugfix", 0)
            )
            tasks.forEach { row ->
                db.execSQL(
                    "INSERT INTO tasks (id, title, priority, estimate_hours, assignee, tags, done) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    row
                )
            }
            listOf(2 to 1, 4 to 2, 4 to 3).forEach { (taskId, dependsOnId) ->
                db.execSQL(
                    "INSERT INTO task_dependencies (task_id, depends_on_id) VALUES (?, ?)",
                    arrayOf<Any>(taskId, dependsOnId)
                )
            }
        }
    }
}

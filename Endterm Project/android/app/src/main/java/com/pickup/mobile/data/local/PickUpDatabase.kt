package com.pickup.mobile.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pickup.mobile.data.local.dao.DraftDao
import com.pickup.mobile.data.local.dao.GameDao
import com.pickup.mobile.data.local.dao.MyGamesDao
import com.pickup.mobile.data.local.dao.UserDao
import com.pickup.mobile.data.local.dao.VenueDao
import com.pickup.mobile.data.local.entity.GameDraftEntity
import com.pickup.mobile.data.local.entity.GameEntity
import com.pickup.mobile.data.local.entity.MyGameEntity
import com.pickup.mobile.data.local.entity.UserEntity
import com.pickup.mobile.data.local.entity.VenueEntity

@Database(
    entities = [
        UserEntity::class,
        VenueEntity::class,
        GameEntity::class,
        MyGameEntity::class,
        GameDraftEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class PickUpDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun venueDao(): VenueDao
    abstract fun gameDao(): GameDao
    abstract fun myGamesDao(): MyGamesDao
    abstract fun draftDao(): DraftDao

    companion object {
        private const val NAME = "pickup.db"

        fun build(context: Context): PickUpDatabase =
            Room.databaseBuilder(context, PickUpDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}

/** Adds the drafts table; the cached data of version 1 is kept. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `game_drafts` (
                `localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `ownerId` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `sport` TEXT NOT NULL,
                `level` TEXT NOT NULL,
                `date` TEXT,
                `time` TEXT,
                `durationMinutes` INTEGER,
                `capacity` INTEGER,
                `price` INTEGER,
                `description` TEXT NOT NULL,
                `venueId` INTEGER,
                `venueName` TEXT,
                `status` TEXT NOT NULL,
                `errorMessage` TEXT,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_game_drafts_ownerId` ON `game_drafts` (`ownerId`)")
    }
}

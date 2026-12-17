package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DestinationEntity::class,
        SavedSpotEntity::class,
        UserCollectionEntity::class,
        TripPlanEntity::class,
        SearchHistoryEntity::class,
        RecentlyViewedEntity::class,
        TourismStatEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IdamDatabase : RoomDatabase() {
    abstract fun destinationDao(): DestinationDao
    abstract fun savedSpotDao(): SavedSpotDao
    abstract fun collectionDao(): CollectionDao
    abstract fun tripPlanDao(): TripPlanDao
    abstract fun historyDao(): HistoryDao
    abstract fun tourismStatDao(): TourismStatDao

    companion object {
        @Volatile
        private var INSTANCE: IdamDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE destinations ADD COLUMN estimatedDuration TEXT")
                db.execSQL("ALTER TABLE destinations ADD COLUMN facilities TEXT")
            }
        }

        fun getInstance(context: Context): IdamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IdamDatabase::class.java,
                    "idam_kerala.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

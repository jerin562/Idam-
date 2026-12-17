package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DestinationDao {
    @Query("SELECT * FROM destinations ORDER BY name ASC")
    fun observeAll(): Flow<List<DestinationEntity>>

    @Query(
        """
        SELECT * FROM destinations
        WHERE publicationStatus = 'PUBLISHED'
          AND latitude IS NOT NULL AND longitude IS NOT NULL
          AND latitude BETWEEN :minLat AND :maxLat
          AND longitude BETWEEN :minLng AND :maxLng
        ORDER BY explorationValueScore DESC
        """
    )
    fun observePublishedInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double
    ): Flow<List<DestinationEntity>>

    @Query(
        """
        SELECT * FROM destinations
        WHERE publicationStatus = 'PUBLISHED'
          AND latitude IS NOT NULL AND longitude IS NOT NULL
          AND latitude BETWEEN :minLat AND :maxLat
          AND longitude BETWEEN :minLng AND :maxLng
        ORDER BY explorationValueScore DESC
        """
    )
    suspend fun getPublishedInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double
    ): List<DestinationEntity>

    @Query("SELECT * FROM destinations WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<DestinationEntity?>

    @Query("SELECT * FROM destinations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DestinationEntity?

    @Query("SELECT COUNT(*) FROM destinations")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DestinationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DestinationEntity)

    @Query("UPDATE destinations SET idamViewCount = idamViewCount + 1 WHERE id = :spotId")
    suspend fun incrementView(spotId: String)

    @Query("UPDATE destinations SET idamSaveCount = idamSaveCount + :delta WHERE id = :spotId")
    suspend fun adjustSaveCount(spotId: String, delta: Int)

    @Query("UPDATE destinations SET idamDirectionsCount = idamDirectionsCount + 1 WHERE id = :spotId")
    suspend fun incrementDirections(spotId: String)

    @Query("UPDATE destinations SET idamCheckInCount = idamCheckInCount + 1 WHERE id = :spotId")
    suspend fun incrementCheckIn(spotId: String)
}

@Dao
interface SavedSpotDao {
    @Query("SELECT * FROM saved_spots ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<SavedSpotEntity>>

    @Query("SELECT * FROM saved_spots ORDER BY updatedAtMillis DESC")
    suspend fun getAll(): List<SavedSpotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SavedSpotEntity)

    @Query("DELETE FROM saved_spots WHERE spotId = :spotId")
    suspend fun deleteById(spotId: String)

    @Query("DELETE FROM saved_spots")
    suspend fun clearAll()
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM user_collections ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<UserCollectionEntity>>

    @Query("SELECT * FROM user_collections ORDER BY updatedAtMillis DESC")
    suspend fun getAll(): List<UserCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: UserCollectionEntity)

    @Query("DELETE FROM user_collections WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM user_collections")
    suspend fun clearAll()
}

@Dao
interface TripPlanDao {
    @Query("SELECT * FROM trip_plans ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<TripPlanEntity>>

    @Query("SELECT * FROM trip_plans ORDER BY updatedAtMillis DESC")
    suspend fun getAll(): List<TripPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TripPlanEntity)

    @Query("DELETE FROM trip_plans WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM trip_plans")
    suspend fun clearAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAtMillis DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM recently_viewed ORDER BY viewedAtMillis DESC LIMIT 15")
    fun observeRecentlyViewed(): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentlyViewed(entry: RecentlyViewedEntity)
}

@Dao
interface TourismStatDao {
    @Query("SELECT * FROM tourism_stats")
    fun observeAll(): Flow<List<TourismStatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: TourismStatEntity)
}

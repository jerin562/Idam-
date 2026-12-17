package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "destinations")
data class DestinationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameMl: String?,
    val district: String,
    val state: String,
    val category: String,
    val region: String,
    val description: String,
    val descriptionMl: String?,
    val latitude: Double?,
    val longitude: Double?,
    val googleRating: Double?,
    val googleReviewCount: Int?,
    val googlePlaceId: String?,
    val csvVisibility: String?,
    val sourceName: String?,
    val sourceUrl: String?,
    val publicationStatus: String,
    val verificationStatus: String,
    val genuinenessScore: Double,
    val hiddenGemScore: Double,
    val popularityScore: Double,
    val explorationValueScore: Double,
    val accessibility: String?,
    val bestSeason: String?,
    val entryFee: String?,
    val howToReach: String?,
    val safetyNotes: String?,
    val estimatedDuration: String? = null,
    val facilities: String? = null,
    val moodsCsv: String,
    val photoKey: String,
    val customPhotoUri: String?,
    val idamViewCount: Int,
    val idamSaveCount: Int,
    val idamDirectionsCount: Int,
    val idamCheckInCount: Int,
    val idamReviewCount: Int,
    val idamAverageRating: Double?,
    val createdBy: String,
    val createdAtMillis: Long
)

@Entity(tableName = "saved_spots")
data class SavedSpotEntity(
    @PrimaryKey val spotId: String,
    val spotName: String,
    val district: String,
    val category: String,
    val note: String?,
    val updatedAtMillis: Long
)

@Entity(tableName = "user_collections")
data class UserCollectionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val spotIdsCsv: String,
    val visibility: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "trip_plans")
data class TripPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startDate: String?,
    val endDate: String?,
    val notes: String?,
    val spotIdsCsv: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAtMillis: Long
)

@Entity(tableName = "recently_viewed")
data class RecentlyViewedEntity(
    @PrimaryKey val spotId: String,
    val viewedAtMillis: Long
)

@Entity(tableName = "tourism_stats")
data class TourismStatEntity(
    @PrimaryKey val district: String,
    val officialVisitorCount: Long?,
    val periodLabel: String?,
    val sourceName: String?,
    val updatedAtMillis: Long
)

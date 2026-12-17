package com.example.domain.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PublicationStatus {
    RESEARCH_LEAD,
    PENDING_VERIFICATION,
    VERIFIED,
    PUBLISHED,
    NEEDS_UPDATE,
    REJECTED,
    ARCHIVED;

    companion object {
        fun fromRaw(raw: String?): PublicationStatus =
            entries.firstOrNull { it.name == raw } ?: RESEARCH_LEAD
    }
}

enum class ModerationStatus {
    PUBLISHED,
    HIDDEN,
    FLAGGED;

    companion object {
        fun fromRaw(raw: String?): ModerationStatus =
            entries.firstOrNull { it.name == raw } ?: PUBLISHED
    }
}

enum class SubmissionStatus {
    PENDING_REVIEW,
    NEEDS_CORRECTION,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_REVIEW
    }
}

enum class PostType {
    EXPERIENCE,
    TIP,
    PHOTO_STORY;

    companion object {
        fun fromRaw(raw: String?): PostType =
            entries.firstOrNull { it.name == raw } ?: EXPERIENCE
    }
}

enum class ReportTargetType {
    DESTINATION,
    REVIEW,
    QUESTION,
    COMMUNITY_POST;

    companion object {
        fun fromRaw(raw: String?): ReportTargetType =
            entries.firstOrNull { it.name == raw } ?: DESTINATION
    }
}

enum class ReportStatus {
    OPEN,
    RESOLVED,
    DISMISSED;

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ActivityEventType {
    PAGE_VIEW,
    SAVE,
    DIRECTIONS_CLICK,
    CHECK_IN
}

enum class CrowdCompassMode {
    MOST_VISITED,
    LEAST_VISITED,
    HIDDEN_GEM_DISCOVERY
}

enum class TravelMode(val label: String, val mapsDirMode: String, val navMode: String) {
    DRIVING("Driving", "driving", "d"),
    TWO_WHEELER("Two-Wheeler", "driving", "l"),
    WALKING("Walking", "walking", "w"),
    CYCLING("Cycling", "bicycling", "b"),
    TRANSIT("Transit", "transit", "r")
}

object NearbyRadiusOptions {
    val kmOptions: List<Int> = listOf(5, 10, 25, 50, 100)
}

data class GeoBoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double
) {
    fun contains(lat: Double, lng: Double): Boolean =
        lat in minLat..maxLat && lng in minLng..maxLng
}

enum class SearchSuggestionSource {
    IDAM_CURATED,
    KERALA_DISTRICT,
    IDAM_CATEGORY,
    GOOGLE_PLACES
}

data class SearchSuggestion(
    val id: String,
    val title: String,
    val subtitle: String,
    val source: SearchSuggestionSource,
    val destination: Destination? = null,
    val districtName: String? = null,
    val categoryName: String? = null,
    val googlePlaceId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class ResolvedPhoto(
    val imageUrl: String,
    val attribution: String?,
    val sourceLabel: String
)

data class ExternalPlaceResult(
    val placeId: String,
    val name: String,
    val formattedAddress: String,
    val latitude: Double,
    val longitude: Double,
    val categoryLabel: String,
    val rating: Double? = null,
    val reviewCount: Int? = null,
    val editorialSummary: String? = null,
    val googleMapsUri: String? = null,
    val openingHoursWeekday: List<String> = emptyList(),
    val photoUrl: String? = null,
    val photoAttribution: String? = null
)

data class Destination(
    val id: String,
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
    val publicationStatus: PublicationStatus,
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
    val moods: List<String>,
    val photoKey: String,
    val customPhotoUri: String? = null,
    val idamViewCount: Int = 0,
    val idamSaveCount: Int = 0,
    val idamDirectionsCount: Int = 0,
    val idamCheckInCount: Int = 0,
    val idamReviewCount: Int = 0,
    val idamAverageRating: Double? = null,
    val createdBy: String = "idam_seed",
    val createdAtMillis: Long = 0L
) {
    val hasCoordinates: Boolean get() = latitude != null && longitude != null
    val isHiddenGem: Boolean get() = hiddenGemScore >= 7.0 || csvVisibility == "less known"
}

data class DistrictInfo(
    val name: String,
    val mlName: String,
    val region: String,
    val tagline: String,
    val taglineMl: String,
    val latitude: Double,
    val longitude: Double,
    val mapNormalizedX: Float,
    val mapNormalizedY: Float,
    val highlights: List<String>,
    val officialVisitorCount: Long? = null,
    val officialStatsPeriod: String? = null,
    val officialStatsSource: String? = null
)

data class MoodInfo(
    val id: String,
    val labelEn: String,
    val labelMl: String,
    val categories: List<String>
)

data class DestinationFilter(
    val query: String = "",
    val district: String? = null,
    val category: String? = null,
    val mood: String? = null,
    val region: String? = null,
    val hiddenGemsOnly: Boolean = false,
    val verifiedCoordsOnly: Boolean = false,
    val minRating: Double? = null,
    val radiusKm: Int? = null,
    val centerLat: Double? = null,
    val centerLng: Double? = null
)

data class GuestDataSummary(
    val savedCount: Int,
    val collectionsCount: Int,
    val tripsCount: Int
) {
    val totalCount: Int get() = savedCount + collectionsCount + tripsCount
}

// --- Firestore Typed Models (Strict Null-Safety & Rule Parity) ---

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val bio: String? = null,
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val preferredTheme: String = "SYSTEM",
    val travelInterests: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val role: String = "USER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSavedSpot(
    @DocumentId val id: String = "",
    val spotId: String = "",
    val spotName: String = "",
    val district: String = "",
    val category: String = "",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsUserCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val spotIds: List<String> = emptyList(),
    val visibility: String = "PRIVATE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsTripPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val startDate: String? = null,
    val endDate: String? = null,
    val notes: String? = null,
    val spotIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsUserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SYSTEM",
    val targetId: String? = null,
    val unread: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDestination(
    @DocumentId val id: String = "",
    val name: String = "",
    val district: String = "",
    val state: String = "Kerala",
    val category: String = "",
    val description: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val publicationStatus: String = "PUBLISHED",
    val verificationStatus: String? = null,
    val genuinenessScore: Double? = null,
    val hiddenGemScore: Double? = null,
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val howToReach: String? = null,
    val bestSeason: String? = null,
    val entryFee: String? = null,
    val accessibility: String? = null,
    val safetyNotes: String? = null,
    val moods: List<String> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val name: String = "",
    val district: String = "",
    val category: String = "",
    val description: String = "",
    val locationLabel: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val sourceLink: String? = null,
    val accessNotes: String? = null,
    val status: String = "PENDING_REVIEW",
    val moderatorFeedback: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsReview(
    @DocumentId val id: String = "",
    val spotId: String = "",
    val spotName: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val reviewText: String = "",
    val visitDate: String? = null,
    val moderationStatus: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsQuestion(
    @DocumentId val id: String = "",
    val spotId: String = "",
    val spotName: String = "",
    val userId: String = "",
    val authorName: String = "",
    val questionText: String = "",
    val answerCount: Int = 0,
    val latestAnswer: String? = null,
    val latestAnswerAuthor: String? = null,
    val moderationStatus: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAnswer(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val answerText: String = "",
    val moderationStatus: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCommunityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val spotId: String? = null,
    val spotName: String? = null,
    val district: String = "",
    val title: String = "",
    val body: String = "",
    val postType: String = "EXPERIENCE",
    val moderationStatus: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "DESTINATION",
    val targetId: String = "",
    val reason: String = "",
    val details: String? = null,
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsModerationLog(
    @DocumentId val id: String = "",
    val moderatorId: String = "",
    val moderatorEmail: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val action: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSpotActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val spotId: String = "",
    val district: String = "",
    val eventType: String = "PAGE_VIEW",
    @ServerTimestamp val createdAt: Timestamp? = null
)

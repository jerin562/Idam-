package com.example.core.navigation

import kotlinx.serialization.Serializable

sealed interface IdamRoute {
    @Serializable data object Splash : IdamRoute
    @Serializable data object Onboarding : IdamRoute
    @Serializable data object Login : IdamRoute
    @Serializable data object Register : IdamRoute
    @Serializable data object ForgotPassword : IdamRoute

    // Primary 5 Tabs
    @Serializable data object Home : IdamRoute
    @Serializable data class Explore(
        val initialDistrict: String? = null,
        val initialCategory: String? = null,
        val initialMood: String? = null,
        val hiddenGemsOnly: Boolean = false
    ) : IdamRoute
    @Serializable data class Map(val focusSpotId: String? = null, val focusDistrict: String? = null) : IdamRoute
    @Serializable data object Saved : IdamRoute
    @Serializable data object Profile : IdamRoute

    // Search & Filters
    @Serializable data class Search(val initialQuery: String = "") : IdamRoute
    @Serializable data class SearchResults(
        val query: String = "",
        val district: String? = null,
        val category: String? = null,
        val mood: String? = null,
        val region: String? = null,
        val hiddenGemsOnly: Boolean = false,
        val verifiedCoordsOnly: Boolean = false
    ) : IdamRoute

    // Districts & Crowd Compass
    @Serializable data object DistrictsOverview : IdamRoute
    @Serializable data class DistrictDetail(val districtName: String) : IdamRoute
    @Serializable data class CrowdCompass(val initialMode: String = "HIDDEN_GEM_DISCOVERY") : IdamRoute

    // Destination Detail, Gallery, Reviews, Q&A
    @Serializable data class DestinationDetail(val spotId: String) : IdamRoute
    @Serializable data class DestinationGallery(val spotId: String) : IdamRoute
    @Serializable data class Reviews(val spotId: String) : IdamRoute
    @Serializable data class QuestionsAnswers(val spotId: String) : IdamRoute

    // Community
    @Serializable data object CommunityFeed : IdamRoute
    @Serializable data class CommunityPostDetail(val postId: String) : IdamRoute
    @Serializable data class CreateCommunityPost(val spotId: String? = null) : IdamRoute

    // Submissions
    @Serializable data object AddDestination : IdamRoute
    @Serializable data object SubmissionStatus : IdamRoute

    // Collections & Trips
    @Serializable data object Collections : IdamRoute
    @Serializable data class CreateCollection(val collectionId: String? = null) : IdamRoute
    @Serializable data class CollectionDetail(val collectionId: String) : IdamRoute
    @Serializable data object TripPlanner : IdamRoute
    @Serializable data class TripDetails(val tripId: String) : IdamRoute

    // Notifications & AI Discovery
    @Serializable data object Notifications : IdamRoute
    @Serializable data object AiDiscovery : IdamRoute

    // Profile, Settings, Localization & Appearance
    @Serializable data object EditProfile : IdamRoute
    @Serializable data object Settings : IdamRoute
    @Serializable data object LanguageSelection : IdamRoute
    @Serializable data object ThemeSelection : IdamRoute

    // Moderation (Bootstrapped Admin Only)
    @Serializable data object AdminModeration : IdamRoute
    @Serializable data class AdminDestinationReview(val spotId: String) : IdamRoute
    @Serializable data class AdminSubmissionReview(val submissionId: String) : IdamRoute
}

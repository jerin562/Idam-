package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.design.ThemeMode
import com.example.core.firebase.AuthManager
import com.example.core.firebase.AuthUser
import com.example.core.location.UserCoordinates
import com.example.data.datastore.AppPreferences
import com.example.data.local.KeralaDistrictCatalog
import com.example.data.repository.CollectionItemModel
import com.example.data.repository.IdamRepository
import com.example.data.repository.TripPlanModel
import com.example.domain.models.Destination
import com.example.domain.models.DistrictInfo
import com.example.domain.models.FsCommunityPost
import com.example.domain.models.FsSubmission
import com.example.domain.models.FsUserNotification
import com.example.domain.models.FsUserProfile
import com.example.domain.models.GuestDataSummary
import com.example.domain.models.PublicationStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class IdamMainViewModel(application: Application) : AndroidViewModel(application) {
    val repository = IdamRepository(application)

    val authUser: StateFlow<AuthUser?> = repository.authUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AuthManager.currentAuthUser())

    val preferences: StateFlow<AppPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val allDestinations: StateFlow<List<Destination>> = repository.allDestinationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publishedDestinations: StateFlow<List<Destination>> = repository.publishedDestinationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val researchLeads: StateFlow<List<Destination>> = repository.researchLeadDestinationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val districts: StateFlow<List<DistrictInfo>> = repository.districtsWithStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), KeralaDistrictCatalog.districts)

    val savedSpotIds: StateFlow<Set<String>> = repository.savedSpotIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val collections: StateFlow<List<CollectionItemModel>> = repository.collectionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trips: StateFlow<List<TripPlanModel>> = repository.tripsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<FsUserProfile?> = repository.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val notifications: StateFlow<List<FsUserNotification>> = repository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val communityPosts: StateFlow<List<FsCommunityPost>> = repository.communityPostsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySubmissions: StateFlow<List<FsSubmission>> = repository.mySubmissionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val searchHistory: StateFlow<List<String>> = repository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentlyViewedSpots: StateFlow<List<Destination>> = combine(
        repository.recentlyViewedIdsFlow,
        publishedDestinations
    ) { ids, spots ->
        val byId = spots.associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _userLocation = MutableStateFlow<UserCoordinates?>(null)
    val userLocation: StateFlow<UserCoordinates?> = _userLocation.asStateFlow()

    private val _guestMigrationPrompt = MutableStateFlow<GuestDataSummary?>(null)
    val guestMigrationPrompt: StateFlow<GuestDataSummary?> = _guestMigrationPrompt.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _previewSpot = MutableStateFlow<Destination?>(null)
    val previewSpot: StateFlow<Destination?> = _previewSpot.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedCsvIfEmpty()
        }
        viewModelScope.launch {
            authUser.collect { user ->
                if (user != null) {
                    repository.onUserSignedIn(user)
                    checkPendingGuestMigration(user.uid)
                }
            }
        }
    }

    private suspend fun checkPendingGuestMigration(uid: String) {
        val prefs = preferences.value
        if (prefs.migratedGuestForUid == uid) return
        val summary = repository.getGuestDataSummary()
        if (summary.totalCount > 0) {
            _guestMigrationPrompt.value = summary
        }
    }

    fun showPreview(spot: Destination?) {
        _previewSpot.value = spot
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun refreshLocation() {
        viewModelScope.launch {
            _userLocation.value = repository.fetchCurrentLocation()
        }
    }

    fun completeOnboarding(languageCode: String, interests: Set<String>) {
        viewModelScope.launch {
            repository.preferencesManager.setLanguage(languageCode)
            repository.preferencesManager.setTravelInterests(interests)
            repository.preferencesManager.setOnboardingCompleted(true)
        }
    }

    fun setLanguage(languageCode: String) {
        viewModelScope.launch {
            repository.preferencesManager.setLanguage(languageCode)
            if (authUser.value != null) {
                val p = userProfile.value
                repository.firestore.updateUserProfile(
                    displayName = p?.displayName ?: authUser.value?.displayName ?: "Traveler",
                    bio = p?.bio,
                    preferredLanguage = languageCode,
                    preferredTheme = preferences.value.themeMode.name,
                    travelInterests = p?.travelInterests ?: preferences.value.travelInterests.toList(),
                    notificationsEnabled = p?.notificationsEnabled ?: preferences.value.notificationsEnabled
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.preferencesManager.setThemeMode(mode)
            if (authUser.value != null) {
                val p = userProfile.value
                repository.firestore.updateUserProfile(
                    displayName = p?.displayName ?: authUser.value?.displayName ?: "Traveler",
                    bio = p?.bio,
                    preferredLanguage = preferences.value.languageCode,
                    preferredTheme = mode.name,
                    travelInterests = p?.travelInterests ?: preferences.value.travelInterests.toList(),
                    notificationsEnabled = p?.notificationsEnabled ?: preferences.value.notificationsEnabled
                )
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesManager.setNotificationsEnabled(enabled)
        }
    }

    fun setSelectedDistrict(district: String?) {
        viewModelScope.launch {
            repository.preferencesManager.setSelectedDistrict(district)
        }
    }

    fun toggleSaveSpot(spot: Destination) {
        viewModelScope.launch {
            val currentlySaved = savedSpotIds.value.contains(spot.id)
            val result = repository.toggleSaveSpot(spot, currentlySaved)
            result.onSuccess {
                _snackbarMessage.value = if (currentlySaved) {
                    "Removed ${spot.name} from Saved"
                } else {
                    "Saved ${spot.name}"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update saved spot"
            }
        }
    }

    fun saveCollection(id: String?, title: String, description: String?, spotIds: List<String>, visibility: String) {
        viewModelScope.launch {
            repository.saveCollection(id, title, description, spotIds, visibility)
                .onSuccess { _snackbarMessage.value = "Collection saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save collection" }
        }
    }

    fun deleteCollection(id: String) {
        viewModelScope.launch {
            repository.deleteCollection(id)
                .onSuccess { _snackbarMessage.value = "Collection deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete collection" }
        }
    }

    fun addSpotToCollection(collection: CollectionItemModel, spotId: String) {
        val updatedIds = (collection.spotIds + spotId).distinct()
        saveCollection(collection.id, collection.title, collection.description, updatedIds, collection.visibility)
    }

    fun saveTrip(id: String?, title: String, startDate: String?, endDate: String?, notes: String?, spotIds: List<String>) {
        viewModelScope.launch {
            repository.saveTrip(id, title, startDate, endDate, notes, spotIds)
                .onSuccess { _snackbarMessage.value = "Trip plan saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save trip" }
        }
    }

    fun deleteTrip(id: String) {
        viewModelScope.launch {
            repository.deleteTrip(id)
                .onSuccess { _snackbarMessage.value = "Trip deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete trip" }
        }
    }

    fun migrateGuestData() {
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            repository.migrateGuestDataToAccount(uid)
                .onSuccess {
                    _guestMigrationPrompt.value = null
                    _snackbarMessage.value = "Guest saves & trips synced to your Google account!"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Migration encountered an issue"
                }
        }
    }

    fun dismissGuestMigration() {
        val uid = authUser.value?.uid
        _guestMigrationPrompt.value = null
        if (uid != null) {
            viewModelScope.launch { repository.preferencesManager.markGuestMigratedForUid(uid) }
        }
    }

    fun addSearchQuery(query: String) {
        viewModelScope.launch { repository.addSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun recordSpotView(spot: Destination) {
        viewModelScope.launch { repository.recordSpotView(spot) }
    }

    fun recordDirectionsClick(spot: Destination) {
        viewModelScope.launch { repository.recordDirectionsClick(spot) }
    }

    fun recordCheckIn(spot: Destination) {
        viewModelScope.launch {
            repository.recordCheckIn(spot)
                .onSuccess { _snackbarMessage.value = "Checked in at ${spot.name}!" }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.firestore.markNotificationRead(id) }
    }

    fun updateProfile(
        displayName: String,
        bio: String?,
        interests: List<String>,
        notificationsEnabled: Boolean,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.preferencesManager.setTravelInterests(interests.toSet())
                repository.preferencesManager.setNotificationsEnabled(notificationsEnabled)
                val res = repository.firestore.updateUserProfile(
                    displayName = displayName,
                    bio = bio,
                    preferredLanguage = preferences.value.languageCode,
                    preferredTheme = preferences.value.themeMode.name,
                    travelInterests = interests,
                    notificationsEnabled = notificationsEnabled
                )
                res.onSuccess {
                    _snackbarMessage.value = "Profile updated"
                    onComplete(true)
                }.onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to update profile"
                    onComplete(false)
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun submitNewDestination(
        name: String,
        district: String,
        category: String,
        description: String,
        locationLabel: String?,
        latitude: Double,
        longitude: Double,
        sourceLink: String?,
        accessNotes: String?,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            repository.firestore.submitNewDestination(
                name, district, category, description, locationLabel,
                latitude, longitude, sourceLink, accessNotes
            ).onSuccess {
                _snackbarMessage.value = "Destination submitted for verification review!"
                onDone(true)
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to submit destination"
                onDone(false)
            }
        }
    }

    fun createCommunityPost(
        district: String,
        title: String,
        body: String,
        postType: String,
        spotId: String?,
        spotName: String?,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            repository.firestore.createCommunityPost(district, title, body, postType, spotId, spotName)
                .onSuccess {
                    _snackbarMessage.value = "Story shared with the IDAM community!"
                    onDone(true)
                }.onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to publish post"
                    onDone(false)
                }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String?) {
        viewModelScope.launch {
            repository.firestore.submitReport(targetType, targetId, reason, details)
                .onSuccess { _snackbarMessage.value = "Report received. Thank you for helping keep IDAM accurate." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Please sign in with Google to submit a report." }
        }
    }
}

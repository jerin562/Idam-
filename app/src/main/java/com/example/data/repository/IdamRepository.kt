package com.example.data.repository

import android.content.Context
import com.example.core.ai.AiDiscoveryResponse
import com.example.core.ai.IdamAiDiscoveryService
import com.example.core.design.ThemeMode
import com.example.core.firebase.AuthManager
import com.example.core.firebase.AuthUser
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.data.datastore.AppPreferences
import com.example.data.datastore.PreferencesManager
import com.example.data.local.CsvSeedImporter
import com.example.data.local.DestinationEntity
import com.example.data.local.IdamDatabase
import com.example.data.local.KeralaDistrictCatalog
import com.example.data.local.SavedSpotEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.TourismStatEntity
import com.example.data.local.TripPlanEntity
import com.example.data.local.UserCollectionEntity
import com.example.data.remote.FirestoreRepository
import com.example.domain.models.ActivityEventType
import com.example.domain.models.CrowdCompassMode
import com.example.domain.models.Destination
import com.example.domain.models.DestinationFilter
import com.example.domain.models.DistrictInfo
import com.example.domain.models.FsAnswer
import com.example.domain.models.FsCommunityPost
import com.example.domain.models.FsDestination
import com.example.domain.models.FsModerationLog
import com.example.domain.models.FsQuestion
import com.example.domain.models.FsReport
import com.example.domain.models.FsReview
import com.example.domain.models.FsSubmission
import com.example.domain.models.FsUserNotification
import com.example.domain.models.FsUserProfile
import com.example.domain.models.GuestDataSummary
import com.example.domain.models.PublicationStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

data class CollectionItemModel(
    val id: String,
    val title: String,
    val description: String?,
    val spotIds: List<String>,
    val visibility: String
)

data class TripPlanModel(
    val id: String,
    val title: String,
    val startDate: String?,
    val endDate: String?,
    val notes: String?,
    val spotIds: List<String>
)

@OptIn(ExperimentalCoroutinesApi::class)
class IdamRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = IdamDatabase.getInstance(appContext)
    private val destinationDao = db.destinationDao()
    private val savedSpotDao = db.savedSpotDao()
    private val collectionDao = db.collectionDao()
    private val tripPlanDao = db.tripPlanDao()
    private val historyDao = db.historyDao()
    private val tourismStatDao = db.tourismStatDao()

    val preferencesManager = PreferencesManager(appContext)
    val firestore = FirestoreRepository(appContext)
    private val aiService = IdamAiDiscoveryService()

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        repoScope.launch {
            seedCsvIfEmpty()
        }
    }

    suspend fun seedCsvIfEmpty() {
        try {
            if (destinationDao.countAll() == 0) {
                val seeded = CsvSeedImporter.loadFromAssets(appContext)
                if (seeded.isNotEmpty()) {
                    destinationDao.upsertAll(seeded)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Leave Room empty only if asset cannot be read
        }
    }

    val authUserFlow: Flow<AuthUser?> = AuthManager.observeAuthState()
    val preferencesFlow: Flow<AppPreferences> = preferencesManager.preferences

    val allDestinationsFlow: Flow<List<Destination>> = authUserFlow.flatMapLatest { user ->
        val cloudFlow = if (user != null) {
            firestore.observePublishedCloudDestinations().catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        } else {
            flowOf(emptyList())
        }
        combine(destinationDao.observeAll(), cloudFlow) { localList, cloudList ->
            val mappedLocal = localList.map { it.toDomain() }
            val byId = mappedLocal.associateBy { it.id }.toMutableMap()
            for (fsDest in cloudList) {
                val existing = byId[fsDest.id]
                byId[fsDest.id] = fsDest.toDomain(existing)
            }
            byId.values.toList()
        }
    }

    val publishedDestinationsFlow: Flow<List<Destination>> = allDestinationsFlow.map { list ->
        list.filter { it.publicationStatus == PublicationStatus.PUBLISHED }
    }

    val researchLeadDestinationsFlow: Flow<List<Destination>> = allDestinationsFlow.map { list ->
        list.filter { it.publicationStatus != PublicationStatus.PUBLISHED }
    }

    val districtsWithStatsFlow: Flow<List<DistrictInfo>> = tourismStatDao.observeAll().map { stats ->
        val byDistrict = stats.associateBy { it.district }
        KeralaDistrictCatalog.districts.map { d ->
            val stat = byDistrict[d.name]
            d.copy(
                officialVisitorCount = stat?.officialVisitorCount,
                officialStatsPeriod = stat?.periodLabel,
                officialStatsSource = stat?.sourceName
            )
        }
    }

    val savedSpotIdsFlow: Flow<Set<String>> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            savedSpotDao.observeAll().map { list -> list.map { it.spotId }.toSet() }
        } else {
            firestore.observeSavedSpots(user.uid).map { list -> list.map { it.spotId }.toSet() }
        }
    }

    val collectionsFlow: Flow<List<CollectionItemModel>> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            collectionDao.observeAll().map { list ->
                list.map {
                    CollectionItemModel(
                        id = it.id,
                        title = it.title,
                        description = it.description,
                        spotIds = it.spotIdsCsv.split(",").filter { s -> s.isNotBlank() },
                        visibility = it.visibility
                    )
                }
            }
        } else {
            firestore.observeCollections(user.uid).map { list ->
                list.map {
                    CollectionItemModel(
                        id = it.id,
                        title = it.title,
                        description = it.description,
                        spotIds = it.spotIds,
                        visibility = it.visibility
                    )
                }
            }
        }
    }

    val tripsFlow: Flow<List<TripPlanModel>> = authUserFlow.flatMapLatest { user ->
        if (user == null) {
            tripPlanDao.observeAll().map { list ->
                list.map {
                    TripPlanModel(
                        id = it.id,
                        title = it.title,
                        startDate = it.startDate,
                        endDate = it.endDate,
                        notes = it.notes,
                        spotIds = it.spotIdsCsv.split(",").filter { s -> s.isNotBlank() }
                    )
                }
            }
        } else {
            firestore.observeTrips(user.uid).map { list ->
                list.map {
                    TripPlanModel(
                        id = it.id,
                        title = it.title,
                        startDate = it.startDate,
                        endDate = it.endDate,
                        notes = it.notes,
                        spotIds = it.spotIds
                    )
                }
            }
        }
    }

    val userProfileFlow: Flow<FsUserProfile?> = authUserFlow.flatMapLatest { user ->
        if (user == null) flowOf(null) else firestore.observeUserProfile(user.uid)
    }

    val notificationsFlow: Flow<List<FsUserNotification>> = authUserFlow.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else firestore.observeNotifications(user.uid)
    }

    val communityPostsFlow: Flow<List<FsCommunityPost>> = authUserFlow.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else firestore.observeCommunityPosts()
    }

    val mySubmissionsFlow: Flow<List<FsSubmission>> = authUserFlow.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else firestore.observeMySubmissions(user.uid)
    }

    val searchHistoryFlow: Flow<List<String>> = historyDao.observeSearchHistory().map { list -> list.map { it.query } }
    val recentlyViewedIdsFlow: Flow<List<String>> = historyDao.observeRecentlyViewed().map { list -> list.map { it.spotId } }

    // --- Actions ---

    suspend fun recordSpotView(spot: Destination) {
        destinationDao.incrementView(spot.id)
        historyDao.insertRecentlyViewed(com.example.data.local.RecentlyViewedEntity(spot.id, System.currentTimeMillis()))
        if (AuthManager.currentAuthUser() != null) {
            firestore.logActivity(spot.id, spot.district, ActivityEventType.PAGE_VIEW.name)
        }
    }

    suspend fun recordDirectionsClick(spot: Destination) {
        destinationDao.incrementDirections(spot.id)
        if (AuthManager.currentAuthUser() != null) {
            firestore.logActivity(spot.id, spot.district, ActivityEventType.DIRECTIONS_CLICK.name)
        }
    }

    suspend fun recordCheckIn(spot: Destination): Result<Unit> {
        destinationDao.incrementCheckIn(spot.id)
        return if (AuthManager.currentAuthUser() != null) {
            firestore.logActivity(spot.id, spot.district, ActivityEventType.CHECK_IN.name)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun toggleSaveSpot(spot: Destination, currentlySaved: Boolean): Result<Unit> {
        val user = AuthManager.currentAuthUser()
        return if (user == null) {
            if (currentlySaved) {
                savedSpotDao.deleteById(spot.id)
                destinationDao.adjustSaveCount(spot.id, -1)
            } else {
                savedSpotDao.upsert(
                    SavedSpotEntity(
                        spotId = spot.id,
                        spotName = spot.name,
                        district = spot.district,
                        category = spot.category,
                        note = null,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                destinationDao.adjustSaveCount(spot.id, 1)
            }
            Result.success(Unit)
        } else {
            if (currentlySaved) {
                destinationDao.adjustSaveCount(spot.id, -1)
                firestore.removeSavedSpot(spot.id)
            } else {
                destinationDao.adjustSaveCount(spot.id, 1)
                firestore.logActivity(spot.id, spot.district, ActivityEventType.SAVE.name)
                firestore.saveSpot(spot.id, spot.name, spot.district, spot.category)
            }
        }
    }

    suspend fun saveCollection(id: String?, title: String, description: String?, spotIds: List<String>, visibility: String): Result<String> {
        val user = AuthManager.currentAuthUser()
        return if (user == null) {
            val colId = id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            collectionDao.upsert(
                UserCollectionEntity(
                    id = colId,
                    title = title.trim(),
                    description = description?.trim(),
                    spotIdsCsv = spotIds.distinct().joinToString(","),
                    visibility = visibility,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(colId)
        } else {
            firestore.upsertCollection(id, title, description, spotIds, visibility)
        }
    }

    suspend fun deleteCollection(id: String): Result<Unit> {
        val user = AuthManager.currentAuthUser()
        return if (user == null) {
            collectionDao.deleteById(id)
            Result.success(Unit)
        } else {
            firestore.deleteCollection(id)
        }
    }

    suspend fun saveTrip(id: String?, title: String, startDate: String?, endDate: String?, notes: String?, spotIds: List<String>): Result<String> {
        val user = AuthManager.currentAuthUser()
        return if (user == null) {
            val tripId = id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            tripPlanDao.upsert(
                TripPlanEntity(
                    id = tripId,
                    title = title.trim(),
                    startDate = startDate?.trim(),
                    endDate = endDate?.trim(),
                    notes = notes?.trim(),
                    spotIdsCsv = spotIds.distinct().joinToString(","),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(tripId)
        } else {
            firestore.upsertTrip(id, title, startDate, endDate, notes, spotIds)
        }
    }

    suspend fun deleteTrip(id: String): Result<Unit> {
        val user = AuthManager.currentAuthUser()
        return if (user == null) {
            tripPlanDao.deleteById(id)
            Result.success(Unit)
        } else {
            firestore.deleteTrip(id)
        }
    }

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            historyDao.insertSearch(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() = historyDao.clearSearchHistory()

    suspend fun onUserSignedIn(user: AuthUser) {
        val prefs = preferencesManager.preferences.first()
        firestore.ensureUserProfile(
            uid = user.uid,
            displayName = user.displayName,
            email = user.email,
            photoUrl = user.photoUrl,
            preferredLanguage = prefs.languageCode,
            preferredTheme = prefs.themeMode.name,
            travelInterests = prefs.travelInterests.toList()
        )
    }

    suspend fun getGuestDataSummary(): GuestDataSummary {
        return GuestDataSummary(
            savedCount = savedSpotDao.getAll().size,
            collectionsCount = collectionDao.getAll().size,
            tripsCount = tripPlanDao.getAll().size
        )
    }

    suspend fun migrateGuestDataToAccount(uid: String): Result<Unit> {
        return try {
            val guestSaved = savedSpotDao.getAll()
            for (item in guestSaved) {
                firestore.saveSpot(item.spotId, item.spotName, item.district, item.category, item.note)
            }
            val guestCols = collectionDao.getAll()
            for (col in guestCols) {
                firestore.upsertCollection(
                    id = null,
                    title = col.title,
                    description = col.description,
                    spotIds = col.spotIdsCsv.split(",").filter { it.isNotBlank() },
                    visibility = col.visibility
                )
            }
            val guestTrips = tripPlanDao.getAll()
            for (trip in guestTrips) {
                firestore.upsertTrip(
                    id = null,
                    title = trip.title,
                    startDate = trip.startDate,
                    endDate = trip.endDate,
                    notes = trip.notes,
                    spotIds = trip.spotIdsCsv.split(",").filter { it.isNotBlank() }
                )
            }
            savedSpotDao.clearAll()
            collectionDao.clearAll()
            tripPlanDao.clearAll()
            preferencesManager.markGuestMigratedForUid(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOfficialDistrictStats(
        district: String,
        visitorCount: Long?,
        periodLabel: String?,
        sourceName: String?
    ) {
        tourismStatDao.upsert(
            TourismStatEntity(
                district = district,
                officialVisitorCount = visitorCount,
                periodLabel = periodLabel?.takeIf { it.isNotBlank() },
                sourceName = sourceName?.takeIf { it.isNotBlank() },
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateLocalDestinationCoordsAndStatus(
        spot: Destination,
        newLat: Double?,
        newLng: Double?,
        newStatus: PublicationStatus,
        verificationLabel: String
    ) {
        destinationDao.upsert(
            spot.toEntity().copy(
                latitude = newLat,
                longitude = newLng,
                publicationStatus = newStatus.name,
                verificationStatus = verificationLabel
            )
        )
        if (AuthManager.currentAuthUser()?.isBootstrappedAdmin == true) {
            firestore.adminPublishDestinationToCloud(
                spotId = spot.id,
                name = spot.name,
                district = spot.district,
                category = spot.category,
                description = spot.description,
                latitude = newLat,
                longitude = newLng,
                publicationStatus = newStatus.name,
                verificationStatus = verificationLabel,
                sourceName = spot.sourceName,
                sourceUrl = spot.sourceUrl,
                genuinenessScore = spot.genuinenessScore,
                hiddenGemScore = spot.hiddenGemScore
            )
        }
    }

    suspend fun askAiDiscovery(query: String, languageCode: String, allSpots: List<Destination>): Result<AiDiscoveryResponse> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.length > 2 }
        val scored = allSpots
            .filter { it.publicationStatus == PublicationStatus.PUBLISHED }
            .sortedByDescending { spot ->
                var score = spot.explorationValueScore
                val hay = "${spot.name} ${spot.district} ${spot.category} ${spot.moods.joinToString(" ")}".lowercase()
                for (t in tokens) {
                    if (hay.contains(t)) score += 6.0
                }
                score
            }
        return aiService.askDiscoveryAssistant(query, languageCode, scored)
    }

    suspend fun fetchCurrentLocation(): UserCoordinates? = LocationHelper.fetchCurrentLocation(appContext)

    fun observePublishedInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double
    ): Flow<List<Destination>> = destinationDao
        .observePublishedInBounds(minLat, maxLat, minLng, maxLng)
        .map { rows -> rows.map { it.toDomain() } }

    suspend fun getPublishedInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double
    ): List<Destination> = destinationDao
        .getPublishedInBounds(minLat, maxLat, minLng, maxLng)
        .map { it.toDomain() }

    fun nearbyDestinations(
        spots: List<Destination>,
        centerLat: Double,
        centerLng: Double,
        radiusKm: Int,
        limit: Int = 60
    ): List<Pair<Destination, Double>> {
        return spots.mapNotNull { spot ->
            val lat = spot.latitude ?: return@mapNotNull null
            val lng = spot.longitude ?: return@mapNotNull null
            val dist = LocationHelper.haversineKm(centerLat, centerLng, lat, lng)
            if (dist <= radiusKm.toDouble()) spot to dist else null
        }.sortedBy { it.second }.take(limit)
    }

    fun filterDestinations(spots: List<Destination>, filter: DestinationFilter): List<Destination> {
        val q = filter.query.trim().lowercase()
        val hasRadiusFilter = filter.radiusKm != null && filter.centerLat != null && filter.centerLng != null
        val filtered = spots.filter { spot ->
            val matchesQuery = q.isBlank() ||
                spot.name.lowercase().contains(q) ||
                (spot.nameMl?.lowercase()?.contains(q) == true) ||
                spot.district.lowercase().contains(q) ||
                spot.category.lowercase().contains(q) ||
                spot.description.lowercase().contains(q)
            val matchesDistrict = filter.district.isNullOrBlank() ||
                spot.district.equals(filter.district, ignoreCase = true)
            val matchesCategory = filter.category.isNullOrBlank() ||
                spot.category.equals(filter.category, ignoreCase = true)
            val matchesMood = filter.mood.isNullOrBlank() ||
                spot.moods.any { it.equals(filter.mood, ignoreCase = true) }
            val matchesRegion = filter.region.isNullOrBlank() ||
                spot.region.equals(filter.region, ignoreCase = true)
            val matchesHiddenGem = !filter.hiddenGemsOnly || spot.isHiddenGem
            val matchesCoords = !filter.verifiedCoordsOnly || spot.hasCoordinates
            val matchesRating = filter.minRating == null || (spot.googleRating ?: 0.0) >= filter.minRating
            val matchesRadius = if (hasRadiusFilter) {
                if (spot.latitude != null && spot.longitude != null) {
                    LocationHelper.haversineKm(
                        filter.centerLat!!,
                        filter.centerLng!!,
                        spot.latitude,
                        spot.longitude
                    ) <= filter.radiusKm!!.toDouble()
                } else false
            } else true
            matchesQuery && matchesDistrict && matchesCategory && matchesMood && matchesRegion &&
                matchesHiddenGem && matchesCoords && matchesRating && matchesRadius
        }
        return if (hasRadiusFilter) {
            filtered.sortedBy { s ->
                LocationHelper.haversineKm(filter.centerLat!!, filter.centerLng!!, s.latitude!!, s.longitude!!)
            }
        } else {
            filtered
        }
    }

    fun rankCrowdCompass(spots: List<Destination>, mode: CrowdCompassMode): List<Destination> {
        val published = spots.filter { it.publicationStatus == PublicationStatus.PUBLISHED }
        return when (mode) {
            CrowdCompassMode.MOST_VISITED -> published.sortedByDescending {
                it.popularityScore + (it.idamViewCount + it.idamSaveCount * 2 + it.idamCheckInCount * 3) * 0.25
            }
            CrowdCompassMode.LEAST_VISITED -> published.sortedBy {
                (it.googleReviewCount ?: 150) + (it.idamViewCount * 5) + (it.idamCheckInCount * 10)
            }
            CrowdCompassMode.HIDDEN_GEM_DISCOVERY -> published
                .filter { it.hiddenGemScore >= 6.5 }
                .sortedByDescending { it.hiddenGemScore * 1.2 + it.genuinenessScore * 0.5 }
        }
    }

    // --- Admin & Community Passthroughs ---
    fun observeReviews(spotId: String): Flow<List<FsReview>> = firestore.observeReviewsForSpot(spotId)
    fun observeQuestions(spotId: String): Flow<List<FsQuestion>> = firestore.observeQuestionsForSpot(spotId)
    fun observeAnswers(questionId: String): Flow<List<FsAnswer>> = firestore.observeAnswersForQuestion(questionId)
    fun observeAdminSubmissions(): Flow<List<FsSubmission>> = firestore.observeAdminSubmissions()
    fun observeAdminReports(): Flow<List<FsReport>> = firestore.observeAdminReports()
    fun observeAdminLogs(): Flow<List<FsModerationLog>> = firestore.observeAdminModerationLogs()
}

private fun DestinationEntity.toDomain(): Destination = Destination(
    id = id,
    name = name,
    nameMl = nameMl,
    district = district,
    state = state,
    category = category,
    region = region,
    description = description,
    descriptionMl = descriptionMl,
    latitude = latitude,
    longitude = longitude,
    googleRating = googleRating,
    googleReviewCount = googleReviewCount,
    googlePlaceId = googlePlaceId,
    csvVisibility = csvVisibility,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    publicationStatus = PublicationStatus.fromRaw(publicationStatus),
    verificationStatus = verificationStatus,
    genuinenessScore = genuinenessScore,
    hiddenGemScore = hiddenGemScore,
    popularityScore = popularityScore,
    explorationValueScore = explorationValueScore,
    accessibility = accessibility,
    bestSeason = bestSeason,
    entryFee = entryFee,
    howToReach = howToReach,
    safetyNotes = safetyNotes,
    estimatedDuration = estimatedDuration,
    facilities = facilities,
    moods = moodsCsv.split(",").filter { it.isNotBlank() },
    photoKey = photoKey,
    customPhotoUri = customPhotoUri,
    idamViewCount = idamViewCount,
    idamSaveCount = idamSaveCount,
    idamDirectionsCount = idamDirectionsCount,
    idamCheckInCount = idamCheckInCount,
    idamReviewCount = idamReviewCount,
    idamAverageRating = idamAverageRating,
    createdBy = createdBy,
    createdAtMillis = createdAtMillis
)

private fun Destination.toEntity(): DestinationEntity = DestinationEntity(
    id = id,
    name = name,
    nameMl = nameMl,
    district = district,
    state = state,
    category = category,
    region = region,
    description = description,
    descriptionMl = descriptionMl,
    latitude = latitude,
    longitude = longitude,
    googleRating = googleRating,
    googleReviewCount = googleReviewCount,
    googlePlaceId = googlePlaceId,
    csvVisibility = csvVisibility,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    publicationStatus = publicationStatus.name,
    verificationStatus = verificationStatus,
    genuinenessScore = genuinenessScore,
    hiddenGemScore = hiddenGemScore,
    popularityScore = popularityScore,
    explorationValueScore = explorationValueScore,
    accessibility = accessibility,
    bestSeason = bestSeason,
    entryFee = entryFee,
    howToReach = howToReach,
    safetyNotes = safetyNotes,
    estimatedDuration = estimatedDuration,
    facilities = facilities,
    moodsCsv = moods.joinToString(","),
    photoKey = photoKey,
    customPhotoUri = customPhotoUri,
    idamViewCount = idamViewCount,
    idamSaveCount = idamSaveCount,
    idamDirectionsCount = idamDirectionsCount,
    idamCheckInCount = idamCheckInCount,
    idamReviewCount = idamReviewCount,
    idamAverageRating = idamAverageRating,
    createdBy = createdBy,
    createdAtMillis = createdAtMillis
)

private fun FsDestination.toDomain(local: Destination?): Destination {
    val photoKey = when (category) {
        "Waterfalls" -> "img_kerala_waterfall"
        "Backwaters & Lakes", "Dams & Lakes" -> "img_kerala_backwaters"
        "Beaches" -> "img_kerala_beach"
        "Forts & Palaces", "Heritage & Landmarks", "Religious Places" -> "img_kerala_heritage"
        else -> "img_kerala_hero"
    }
    return Destination(
        id = id,
        name = name,
        nameMl = local?.nameMl,
        district = district,
        state = state,
        category = category,
        region = local?.region ?: KeralaDistrictCatalog.regionForDistrict(district),
        description = description ?: local?.description ?: "",
        descriptionMl = local?.descriptionMl,
        latitude = latitude ?: local?.latitude,
        longitude = longitude ?: local?.longitude,
        googleRating = local?.googleRating,
        googleReviewCount = local?.googleReviewCount,
        googlePlaceId = local?.googlePlaceId,
        csvVisibility = local?.csvVisibility,
        sourceName = sourceName ?: local?.sourceName,
        sourceUrl = sourceUrl ?: local?.sourceUrl,
        publicationStatus = PublicationStatus.fromRaw(publicationStatus),
        verificationStatus = verificationStatus ?: local?.verificationStatus ?: "Cloud Verified",
        genuinenessScore = genuinenessScore ?: local?.genuinenessScore ?: 8.0,
        hiddenGemScore = hiddenGemScore ?: local?.hiddenGemScore ?: 7.5,
        popularityScore = local?.popularityScore ?: 5.0,
        explorationValueScore = local?.explorationValueScore ?: 7.5,
        accessibility = accessibility ?: local?.accessibility,
        bestSeason = bestSeason ?: local?.bestSeason,
        entryFee = entryFee ?: local?.entryFee,
        howToReach = howToReach ?: local?.howToReach,
        safetyNotes = safetyNotes ?: local?.safetyNotes,
        moods = moods.ifEmpty { local?.moods ?: emptyList() },
        photoKey = local?.photoKey ?: photoKey,
        customPhotoUri = local?.customPhotoUri,
        idamViewCount = local?.idamViewCount ?: 0,
        idamSaveCount = local?.idamSaveCount ?: 0,
        idamDirectionsCount = local?.idamDirectionsCount ?: 0,
        idamCheckInCount = local?.idamCheckInCount ?: 0,
        idamReviewCount = local?.idamReviewCount ?: 0,
        idamAverageRating = local?.idamAverageRating,
        createdBy = createdBy.ifBlank { local?.createdBy ?: "community" },
        createdAtMillis = createdAt?.toDate()?.time ?: local?.createdAtMillis ?: System.currentTimeMillis()
    )
}

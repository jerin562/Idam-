package com.example.feature.map

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.core.maps.DistrictBoundary
import com.example.core.maps.GeocodedLocation
import com.example.core.maps.GooglePlacesService
import com.example.core.maps.KeralaDistrictGeoJson
import com.example.core.maps.MapClusterNode
import com.example.core.maps.SmartSearchEngine
import com.example.core.maps.SpatialClusterEngine
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.DestinationFilter
import com.example.domain.models.ExternalPlaceResult
import com.example.domain.models.GeoBoundingBox
import com.example.domain.models.ResolvedPhoto
import com.example.domain.models.SearchSuggestion
import com.example.domain.models.SearchSuggestionSource
import com.google.maps.android.compose.MapType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

data class CameraTargetEvent(
    val id: Long,
    val latitude: Double,
    val longitude: Double,
    val zoom: Float
)

@OptIn(FlowPreview::class)
class MapViewModel(
    private val appContext: Context
) : ViewModel() {

    private val allSpotsFlow = MutableStateFlow<List<Destination>>(emptyList())

    val districtBoundaries: List<DistrictBoundary> = KeralaDistrictGeoJson.loadFromAssets(appContext)
    val hasMapsApiKey: Boolean = GooglePlacesService.canRenderGoogleMap(appContext)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchFocused = MutableStateFlow(false)
    val isSearchFocused: StateFlow<Boolean> = _isSearchFocused.asStateFlow()

    private val _suggestions = MutableStateFlow<List<SearchSuggestion>>(emptyList())
    val suggestions: StateFlow<List<SearchSuggestion>> = _suggestions.asStateFlow()

    private val _isSearchingPlaces = MutableStateFlow(false)
    val isSearchingPlaces: StateFlow<Boolean> = _isSearchingPlaces.asStateFlow()

    private val _externalPlaces = MutableStateFlow<List<ExternalPlaceResult>>(emptyList())
    val externalPlaces: StateFlow<List<ExternalPlaceResult>> = _externalPlaces.asStateFlow()

    private val _selectedExternalPlace = MutableStateFlow<ExternalPlaceResult?>(null)
    val selectedExternalPlace: StateFlow<ExternalPlaceResult?> = _selectedExternalPlace.asStateFlow()

    private val _selectedSpot = MutableStateFlow<Destination?>(null)
    val selectedSpot: StateFlow<Destination?> = _selectedSpot.asStateFlow()

    private val _selectedSpotPhoto = MutableStateFlow<ResolvedPhoto?>(null)
    val selectedSpotPhoto: StateFlow<ResolvedPhoto?> = _selectedSpotPhoto.asStateFlow()

    private val _selectedDistrictBoundary = MutableStateFlow<DistrictBoundary?>(null)
    val selectedDistrictBoundary: StateFlow<DistrictBoundary?> = _selectedDistrictBoundary.asStateFlow()

    private val _filter = MutableStateFlow(DestinationFilter())
    val filter: StateFlow<DestinationFilter> = _filter.asStateFlow()

    private val _nearbyRadiusKm = MutableStateFlow<Int?>(null)
    val nearbyRadiusKm: StateFlow<Int?> = _nearbyRadiusKm.asStateFlow()

    private val _nearbyCenter = MutableStateFlow<Pair<Double, Double>?>(null)
    val nearbyCenter: StateFlow<Pair<Double, Double>?> = _nearbyCenter.asStateFlow()

    private val _nearbyLabel = MutableStateFlow<String?>(null)
    val nearbyLabel: StateFlow<String?> = _nearbyLabel.asStateFlow()

    private val _mapType = MutableStateFlow(MapType.NORMAL)
    val mapType: StateFlow<MapType> = _mapType.asStateFlow()

    private val _showDistrictPolygons = MutableStateFlow(true)
    val showDistrictPolygons: StateFlow<Boolean> = _showDistrictPolygons.asStateFlow()

    private val _useVectorFallback = MutableStateFlow(!hasMapsApiKey)
    val useVectorFallback: StateFlow<Boolean> = _useVectorFallback.asStateFlow()

    private val _showListMode = MutableStateFlow(false)
    val showListMode: StateFlow<Boolean> = _showListMode.asStateFlow()

    private val _viewportBounds = MutableStateFlow<GeoBoundingBox?>(null)
    val viewportBounds: StateFlow<GeoBoundingBox?> = _viewportBounds.asStateFlow()

    private val _cameraZoom = MutableStateFlow(7.4f)
    val cameraZoom: StateFlow<Float> = _cameraZoom.asStateFlow()

    private val _cameraTarget = MutableStateFlow<CameraTargetEvent?>(null)
    val cameraTarget: StateFlow<CameraTargetEvent?> = _cameraTarget.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var photoJob: Job? = null
    private var lastCameraCenter: Pair<Double, Double> = 10.35 to 76.35

    init {
        viewModelScope.launch {
            _searchQuery
                .debounce(350L)
                .distinctUntilChanged()
                .collectLatest { q ->
                    if (q.isBlank()) {
                        _suggestions.value = emptyList()
                        _isSearchingPlaces.value = false
                        return@collectLatest
                    }
                    val local = SmartSearchEngine.buildLocalSuggestions(q, allSpotsFlow.value)
                    _suggestions.value = local
                    if (hasMapsApiKey && q.trim().length >= 2) {
                        _isSearchingPlaces.value = true
                        val remote = GooglePlacesService.autocomplete(
                            query = q,
                            biasLat = lastCameraCenter.first,
                            biasLng = lastCameraCenter.second
                        )
                        // Deduplicate remote suggestions against local spots by normalized name
                        val localNames = local.map { it.title.lowercase() }.toSet()
                        val filteredRemote = remote.filterNot { it.title.lowercase() in localNames }
                        _suggestions.value = (local + filteredRemote).take(10)
                        _isSearchingPlaces.value = false
                    }
                }
        }
    }

    fun updateCatalog(spots: List<Destination>) {
        allSpotsFlow.value = spots
    }

    fun applyInitialFocus(
        focusSpotId: String?,
        focusDistrict: String?,
        spots: List<Destination>
    ) {
        if (!focusSpotId.isNullOrBlank()) {
            val spot = spots.firstOrNull { it.id == focusSpotId }
            if (spot != null) {
                selectDestination(spot, moveCamera = true)
            }
        } else if (!focusDistrict.isNullOrBlank()) {
            selectDistrictByName(focusDistrict, zoomToDistrict = true)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _externalPlaces.value = emptyList()
            _filter.value = _filter.value.copy(query = "")
        }
    }

    fun setSearchFocused(focused: Boolean) {
        _isSearchFocused.value = focused
    }

    fun submitSearchQuery(rawQuery: String = _searchQuery.value) {
        val trimmed = rawQuery.trim()
        _searchQuery.value = trimmed
        _isSearchFocused.value = false
        if (trimmed.isBlank()) {
            _filter.value = DestinationFilter()
            _externalPlaces.value = emptyList()
            return
        }
        val parsed = SmartSearchEngine.parseNaturalQuery(trimmed, allSpotsFlow.value)
        if (parsed.district != null || parsed.category != null || parsed.hiddenGemsOnly || parsed.nearLat != null) {
            _filter.value = SmartSearchEngine.toDestinationFilter(parsed)
            if (parsed.nearLat != null && parsed.nearLng != null) {
                _nearbyCenter.value = parsed.nearLat to parsed.nearLng
                _nearbyRadiusKm.value = parsed.radiusKm
                _nearbyLabel.value = parsed.nearLandmarkName
                animateCamera(parsed.nearLat, parsed.nearLng, 10.6f)
            } else if (parsed.district != null) {
                val dist = KeralaDistrictCatalog.districtByName(parsed.district)
                if (dist != null) animateCamera(dist.latitude, dist.longitude, 9.8f)
            }
        } else {
            _filter.value = _filter.value.copy(query = trimmed)
            val firstLocal = SmartSearchEngine.buildLocalSuggestions(trimmed, allSpotsFlow.value).firstOrNull()
            if (firstLocal?.latitude != null && firstLocal.longitude != null) {
                animateCamera(firstLocal.latitude, firstLocal.longitude, 10.8f)
            }
        }

        if (hasMapsApiKey) {
            viewModelScope.launch {
                _isSearchingPlaces.value = true
                val places = GooglePlacesService.searchText(
                    query = trimmed,
                    biasLat = lastCameraCenter.first,
                    biasLng = lastCameraCenter.second
                )
                _externalPlaces.value = places
                _isSearchingPlaces.value = false
                if (_filter.value.query.isNotBlank() &&
                    places.isNotEmpty() &&
                    computeFilteredSpots(allSpotsFlow.value).isEmpty()
                ) {
                    val p = places.first()
                    selectExternalPlace(p.placeId, p)
                    animateCamera(p.latitude, p.longitude, 12.2f)
                }
            }
        }
    }

    fun selectSuggestion(suggestion: SearchSuggestion) {
        _isSearchFocused.value = false
        _searchQuery.value = suggestion.title
        when (suggestion.source) {
            SearchSuggestionSource.IDAM_CURATED -> {
                suggestion.destination?.let { spot ->
                    _filter.value = DestinationFilter()
                    selectDestination(spot, moveCamera = true)
                }
            }
            SearchSuggestionSource.KERALA_DISTRICT -> {
                suggestion.districtName?.let { selectDistrictByName(it, zoomToDistrict = true) }
            }
            SearchSuggestionSource.IDAM_CATEGORY -> {
                suggestion.categoryName?.let { cat ->
                    _filter.value = _filter.value.copy(category = cat, query = "")
                    _selectedSpot.value = null
                    _selectedExternalPlace.value = null
                }
            }
            SearchSuggestionSource.GOOGLE_PLACES -> {
                val placeId = suggestion.googlePlaceId ?: return
                viewModelScope.launch {
                    _isSearchingPlaces.value = true
                    val details = GooglePlacesService.fetchPlaceDetails(placeId)
                    _isSearchingPlaces.value = false
                    if (details != null) {
                        _externalPlaces.value = (listOf(details) + _externalPlaces.value).distinctBy { it.placeId }
                        selectExternalPlace(details.placeId, details)
                        animateCamera(details.latitude, details.longitude, 12.6f)
                    } else {
                        _statusBanner.value = "Could not load details for ${suggestion.title}"
                    }
                }
            }
        }
    }

    fun selectDestination(spot: Destination, moveCamera: Boolean = false) {
        _selectedExternalPlace.value = null
        _selectedDistrictBoundary.value = null
        _selectedSpot.value = spot
        _selectedSpotPhoto.value = null
        photoJob?.cancel()
        photoJob = viewModelScope.launch {
            _selectedSpotPhoto.value = GooglePlacesService.fetchVerifiedSpotPhoto(spot)
        }
        if (moveCamera && spot.latitude != null && spot.longitude != null) {
            animateCamera(spot.latitude, spot.longitude, 12.4f)
        }
    }

    fun selectExternalPlace(placeId: String, initial: ExternalPlaceResult? = null) {
        _selectedSpot.value = null
        _selectedDistrictBoundary.value = null
        _selectedExternalPlace.value = initial
        viewModelScope.launch {
            try {
                val full = GooglePlacesService.fetchPlaceDetails(placeId)
                if (full != null) {
                    _selectedExternalPlace.value = full
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun clearSelection() {
        _selectedSpot.value = null
        _selectedExternalPlace.value = null
        _selectedDistrictBoundary.value = null
    }

    fun selectDistrictByName(districtName: String?, zoomToDistrict: Boolean) {
        if (districtName.isNullOrBlank()) {
            _filter.value = _filter.value.copy(district = null)
            _selectedDistrictBoundary.value = null
            if (zoomToDistrict) recenterKerala()
            return
        }
        val boundary = districtBoundaries.firstOrNull { it.name.equals(districtName, ignoreCase = true) }
        val info = KeralaDistrictCatalog.districtByName(districtName)
        _filter.value = _filter.value.copy(district = districtName)
        _selectedSpot.value = null
        _selectedExternalPlace.value = null
        _selectedDistrictBoundary.value = boundary
        if (zoomToDistrict) {
            val lat = boundary?.centerLat ?: info?.latitude ?: 10.35
            val lng = boundary?.centerLng ?: info?.longitude ?: 76.35
            animateCamera(lat, lng, 9.9f)
        }
    }

    fun onDistrictBoundaryTapped(boundary: DistrictBoundary) {
        _selectedSpot.value = null
        _selectedExternalPlace.value = null
        _selectedDistrictBoundary.value = boundary
        animateCamera(boundary.centerLat, boundary.centerLng, 9.6f)
    }

    fun toggleCategoryShortcut(categoryOrSpecial: String?) {
        when (categoryOrSpecial) {
            null -> _filter.value = _filter.value.copy(category = null, hiddenGemsOnly = false)
            "Hidden Gems" -> _filter.value = _filter.value.copy(
                hiddenGemsOnly = !_filter.value.hiddenGemsOnly
            )
            else -> {
                val active = _filter.value.category.equals(categoryOrSpecial, ignoreCase = true)
                _filter.value = _filter.value.copy(category = if (active) null else categoryOrSpecial)
            }
        }
        _selectedSpot.value = null
    }

    fun applyFilter(updated: DestinationFilter) {
        _filter.value = updated
        _selectedSpot.value = null
    }

    fun setNearbyRadius(
        radiusKm: Int?,
        userLocation: UserCoordinates?,
        fallbackLabel: String? = null
    ) {
        if (radiusKm == null) {
            _nearbyRadiusKm.value = null
            _nearbyCenter.value = null
            _nearbyLabel.value = null
            _filter.value = _filter.value.copy(radiusKm = null, centerLat = null, centerLng = null)
            return
        }
        val center = when {
            userLocation != null -> userLocation.latitude to userLocation.longitude
            _nearbyCenter.value != null -> _nearbyCenter.value!!
            else -> lastCameraCenter
        }
        val label = when {
            userLocation != null -> "your location"
            fallbackLabel != null -> fallbackLabel
            _nearbyLabel.value != null -> _nearbyLabel.value
            else -> "map center"
        }
        _nearbyRadiusKm.value = radiusKm
        _nearbyCenter.value = center
        _nearbyLabel.value = label
        _filter.value = _filter.value.copy(
            radiusKm = radiusKm,
            centerLat = center.first,
            centerLng = center.second
        )
        val zoomForRadius = when (radiusKm) {
            5 -> 12.0f
            10 -> 11.2f
            25 -> 10.2f
            50 -> 9.3f
            else -> 8.5f
        }
        animateCamera(center.first, center.second, zoomForRadius)
    }

    fun setManualAreaCenter(query: String, onDone: (Boolean, String) -> Unit) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            onDone(false, "Enter a town or landmark in Kerala")
            return
        }
        // Check 14 districts first (offline-instant!)
        val distHit = KeralaDistrictCatalog.districts.firstOrNull {
            it.name.equals(trimmed, ignoreCase = true) || it.name.lowercase().contains(trimmed.lowercase())
        }
        if (distHit != null) {
            val radius = _nearbyRadiusKm.value ?: 25
            _nearbyCenter.value = distHit.latitude to distHit.longitude
            _nearbyLabel.value = distHit.name
            _nearbyRadiusKm.value = radius
            _filter.value = _filter.value.copy(
                radiusKm = radius,
                centerLat = distHit.latitude,
                centerLng = distHit.longitude
            )
            animateCamera(distHit.latitude, distHit.longitude, 10.2f)
            onDone(true, "Centered within $radius km of ${distHit.name}")
            return
        }

        viewModelScope.launch {
            val geocoded: GeocodedLocation? = GooglePlacesService.geocodeLocation(trimmed)
            if (geocoded != null) {
                val radius = _nearbyRadiusKm.value ?: 25
                _nearbyCenter.value = geocoded.latitude to geocoded.longitude
                _nearbyLabel.value = geocoded.formattedAddress.substringBefore(",")
                _nearbyRadiusKm.value = radius
                _filter.value = _filter.value.copy(
                    radiusKm = radius,
                    centerLat = geocoded.latitude,
                    centerLng = geocoded.longitude
                )
                animateCamera(geocoded.latitude, geocoded.longitude, 10.5f)
                onDone(true, "Showing spots within $radius km of ${geocoded.formattedAddress.substringBefore(",")}")
            } else {
                onDone(false, "Could not locate \"$trimmed\" in Kerala. Try a district or enable GPS.")
            }
        }
    }

    fun searchThisArea() {
        val (lat, lng) = lastCameraCenter
        val radius = _nearbyRadiusKm.value ?: 25
        _nearbyCenter.value = lat to lng
        _nearbyLabel.value = "map center"
        _nearbyRadiusKm.value = radius
        _filter.value = _filter.value.copy(radiusKm = radius, centerLat = lat, centerLng = lng)
        if (hasMapsApiKey && _searchQuery.value.isNotBlank()) {
            viewModelScope.launch {
                _externalPlaces.value = GooglePlacesService.searchText(_searchQuery.value, lat, lng)
            }
        }
        _statusBanner.value = "Showing destinations within $radius km of current map center"
    }

    fun onViewportChanged(
        centerLat: Double,
        centerLng: Double,
        zoom: Float,
        bounds: GeoBoundingBox?
    ) {
        lastCameraCenter = centerLat to centerLng
        _cameraZoom.value = zoom
        if (bounds != null) _viewportBounds.value = bounds
    }

    fun setMapType(type: MapType) {
        _mapType.value = type
    }

    fun toggleDistrictPolygons() {
        _showDistrictPolygons.value = !_showDistrictPolygons.value
    }

    fun toggleVectorFallback() {
        if (!hasMapsApiKey) {
            _useVectorFallback.value = true
            _statusBanner.value = "Using IDAM Kerala Vector Map. Set a valid Google Maps API key in AI Studio Secrets to enable live map tiles."
            return
        }
        _useVectorFallback.value = !_useVectorFallback.value
    }

    fun setShowListMode(showList: Boolean) {
        _showListMode.value = showList
    }

    fun recenterKerala() {
        animateCamera(10.35, 76.35, 7.4f)
    }

    fun animateCamera(lat: Double, lng: Double, zoom: Float) {
        _cameraTarget.value = CameraTargetEvent(
            id = System.nanoTime(),
            latitude = lat,
            longitude = lng,
            zoom = zoom
        )
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun computeFilteredSpots(spots: List<Destination>): List<Destination> {
        val f = _filter.value
        val q = f.query.trim().lowercase()
        val hasRadius = f.radiusKm != null && f.centerLat != null && f.centerLng != null
        val list = spots.filter { spot ->
            val okQuery = q.isBlank() ||
                spot.name.lowercase().contains(q) ||
                (spot.nameMl?.lowercase()?.contains(q) == true) ||
                spot.district.lowercase().contains(q) ||
                spot.category.lowercase().contains(q) ||
                spot.description.lowercase().contains(q)
            val okDist = f.district.isNullOrBlank() || spot.district.equals(f.district, ignoreCase = true)
            val okCat = f.category.isNullOrBlank() || spot.category.equals(f.category, ignoreCase = true)
            val okMood = f.mood.isNullOrBlank() || spot.moods.any { it.equals(f.mood, ignoreCase = true) }
            val okRegion = f.region.isNullOrBlank() || spot.region.equals(f.region, ignoreCase = true)
            val okGem = !f.hiddenGemsOnly || spot.isHiddenGem
            val okRating = f.minRating == null || (spot.googleRating ?: 0.0) >= f.minRating
            val okRadius = if (hasRadius) {
                if (spot.latitude != null && spot.longitude != null) {
                    LocationHelper.haversineKm(f.centerLat!!, f.centerLng!!, spot.latitude, spot.longitude) <= f.radiusKm!!
                } else false
            } else true
            okQuery && okDist && okCat && okMood && okRegion && okGem && okRating && okRadius
        }
        return if (hasRadius) {
            list.sortedBy { LocationHelper.haversineKm(f.centerLat!!, f.centerLng!!, it.latitude!!, it.longitude!!) }
        } else {
            list.sortedByDescending { it.explorationValueScore }
        }
    }

    fun clusterForMap(filteredSpots: List<Destination>): List<MapClusterNode> {
        return SpatialClusterEngine.clusterDestinations(
            spots = filteredSpots,
            bounds = if (_useVectorFallback.value) null else _viewportBounds.value,
            zoomLevel = _cameraZoom.value
        )
    }
}

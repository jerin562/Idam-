package com.example.feature.map

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.DestinationCard
import com.example.core.design.DestinationPhoto
import com.example.core.design.ExternalMapsHelper
import com.example.core.design.IdamForestGreen
import com.example.core.design.IdamKeralaMapCanvas
import com.example.core.design.IdamPrimaryGreen
import com.example.core.design.IdamWarmOrange
import com.example.core.design.LocalAppStrings
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.core.maps.DistrictBoundary
import com.example.core.maps.MapClusterNode
import com.example.core.maps.MarkerIconFactory
import com.example.core.maps.SmartSearchEngine
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.CrowdCompassMode
import com.example.domain.models.Destination
import com.example.domain.models.DestinationFilter
import com.example.domain.models.DistrictInfo
import com.example.domain.models.ExternalPlaceResult
import com.example.domain.models.GeoBoundingBox
import com.example.domain.models.NearbyRadiusOptions
import com.example.domain.models.ResolvedPhoto
import com.example.domain.models.SearchSuggestionSource
import com.example.domain.models.TravelMode
import com.example.feature.explore.FiltersBottomSheet
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.rememberCameraPositionState

private data class CategoryShortcut(val label: String, val filterValue: String?)

private val mapCategoryShortcuts = listOf(
    CategoryShortcut("All", null),
    CategoryShortcut("Hidden Gems", "Hidden Gems"),
    CategoryShortcut("Waterfalls", "Waterfalls"),
    CategoryShortcut("Mountains", "Hills"),
    CategoryShortcut("Beaches", "Beaches"),
    CategoryShortcut("Forests", "Forests & Nature"),
    CategoryShortcut("Lakes", "Backwaters & Lakes"),
    CategoryShortcut("Viewpoints", "Viewpoints"),
    CategoryShortcut("Historical", "Heritage & Landmarks"),
    CategoryShortcut("Caves & Adventure", "Caves & Nature")
)

@Composable
fun MapScreen(
    mapViewModel: MapViewModel,
    publishedSpots: List<Destination>,
    districts: List<DistrictInfo>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    focusSpotId: String? = null,
    focusDistrict: String? = null,
    onRequestLocation: () -> Unit,
    onOpenCrowdCompass: () -> Unit,
    onOpenDistrictDetail: (String) -> Unit,
    onOpenSpotDetail: (Destination) -> Unit,
    onRecordDirections: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val searchQuery by mapViewModel.searchQuery.collectAsStateWithLifecycle()
    val isSearchFocused by mapViewModel.isSearchFocused.collectAsStateWithLifecycle()
    val suggestions by mapViewModel.suggestions.collectAsStateWithLifecycle()
    val isSearchingPlaces by mapViewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val externalPlaces by mapViewModel.externalPlaces.collectAsStateWithLifecycle()
    val selectedExternalPlace by mapViewModel.selectedExternalPlace.collectAsStateWithLifecycle()
    val selectedSpot by mapViewModel.selectedSpot.collectAsStateWithLifecycle()
    val selectedSpotPhoto by mapViewModel.selectedSpotPhoto.collectAsStateWithLifecycle()
    val selectedBoundary by mapViewModel.selectedDistrictBoundary.collectAsStateWithLifecycle()
    val filter by mapViewModel.filter.collectAsStateWithLifecycle()
    val nearbyRadiusKm by mapViewModel.nearbyRadiusKm.collectAsStateWithLifecycle()
    val nearbyCenter by mapViewModel.nearbyCenter.collectAsStateWithLifecycle()
    val nearbyLabel by mapViewModel.nearbyLabel.collectAsStateWithLifecycle()
    val mapType by mapViewModel.mapType.collectAsStateWithLifecycle()
    val showDistrictPolygons by mapViewModel.showDistrictPolygons.collectAsStateWithLifecycle()
    val useVectorFallback by mapViewModel.useVectorFallback.collectAsStateWithLifecycle()
    val showListMode by mapViewModel.showListMode.collectAsStateWithLifecycle()
    val cameraTarget by mapViewModel.cameraTarget.collectAsStateWithLifecycle()
    val statusBanner by mapViewModel.statusBanner.collectAsStateWithLifecycle()

    var showFilterSheet by remember { mutableStateOf(false) }
    var showMapTypeMenu by remember { mutableStateOf(false) }
    var showNearbyMenu by remember { mutableStateOf(false) }
    var showManualLocationDialog by remember { mutableStateOf(false) }
    var sheetExpanded by remember { mutableStateOf(false) }
    var pendingLocationAction by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            onRequestLocation()
            pendingLocationAction = true
        } else {
            pendingLocationAction = false
            showManualLocationDialog = true
        }
    }

    LaunchedEffect(userLocation, pendingLocationAction) {
        if (pendingLocationAction && userLocation != null) {
            pendingLocationAction = false
            mapViewModel.animateCamera(userLocation.latitude, userLocation.longitude, 11.4f)
            if (nearbyRadiusKm != null) {
                mapViewModel.setNearbyRadius(nearbyRadiusKm, userLocation)
            }
        }
    }

    LaunchedEffect(publishedSpots) {
        mapViewModel.updateCatalog(publishedSpots)
    }

    LaunchedEffect(focusSpotId, focusDistrict, publishedSpots.isNotEmpty()) {
        if (publishedSpots.isNotEmpty() && (!focusSpotId.isNullOrBlank() || !focusDistrict.isNullOrBlank())) {
            mapViewModel.applyInitialFocus(focusSpotId, focusDistrict, publishedSpots)
        }
    }

    val filteredSpots = remember(publishedSpots, filter) {
        mapViewModel.computeFilteredSpots(publishedSpots)
    }
    val viewportBounds by mapViewModel.viewportBounds.collectAsStateWithLifecycle()
    val cameraZoom by mapViewModel.cameraZoom.collectAsStateWithLifecycle()
    val clusterNodes = remember(filteredSpots, viewportBounds, cameraZoom, useVectorFallback) {
        mapViewModel.clusterForMap(filteredSpots)
    }

    if (selectedSpot != null || selectedExternalPlace != null || selectedBoundary != null) {
        BackHandler {
            mapViewModel.clearSelection()
            sheetExpanded = false
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        val mapContent: @Composable (Modifier) -> Unit = { mapModifier ->
            Box(modifier = mapModifier) {
                if (!useVectorFallback && mapViewModel.hasMapsApiKey) {
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(LatLng(10.35, 76.35), 7.4f)
                    }

                    LaunchedEffect(cameraTarget?.id) {
                        cameraTarget?.let { target ->
                            cameraState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(target.latitude, target.longitude),
                                    target.zoom
                                ),
                                durationMs = 450
                            )
                        }
                    }

                    LaunchedEffect(cameraState.isMoving) {
                        if (!cameraState.isMoving) {
                            val pos = cameraState.position
                            val latLngBounds = cameraState.projection?.visibleRegion?.latLngBounds
                            val geoBounds = latLngBounds?.let { b ->
                                GeoBoundingBox(
                                    minLat = b.southwest.latitude,
                                    maxLat = b.northeast.latitude,
                                    minLng = b.southwest.longitude,
                                    maxLng = b.northeast.longitude
                                )
                            }
                            mapViewModel.onViewportChanged(
                                centerLat = pos.target.latitude,
                                centerLng = pos.target.longitude,
                                zoom = pos.zoom,
                                bounds = geoBounds
                            )
                        }
                    }

                    val hasLocPerm = remember(userLocation) { LocationHelper.hasLocationPermission(context) }

                    GoogleMap(
                        modifier = Modifier.fillMaxSize().testTag("google_discovery_map"),
                        cameraPositionState = cameraState,
                        properties = MapProperties(
                            mapType = mapType,
                            isMyLocationEnabled = hasLocPerm
                        ),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = false,
                            myLocationButtonEnabled = false,
                            mapToolbarEnabled = false,
                            compassEnabled = true
                        ),
                        onMapClick = {
                            focusManager.clearFocus()
                            mapViewModel.setSearchFocused(false)
                            if (selectedSpot != null || selectedExternalPlace != null || selectedBoundary != null) {
                                mapViewModel.clearSelection()
                                sheetExpanded = false
                            }
                        }
                    ) {
                        // Kerala 14-District GeoJSON Polygons
                        if (showDistrictPolygons) {
                            mapViewModel.districtBoundaries.forEach { boundary ->
                                val isActiveDistrict =
                                    selectedBoundary?.name.equals(boundary.name, ignoreCase = true) ||
                                        filter.district.equals(boundary.name, ignoreCase = true)
                                boundary.polygons.forEach { ring ->
                                    Polygon(
                                        points = ring.map { it.toLatLng() },
                                        fillColor = if (isActiveDistrict) IdamWarmOrange.copy(alpha = 0.16f)
                                        else IdamPrimaryGreen.copy(alpha = 0.04f),
                                        strokeColor = if (isActiveDistrict) IdamWarmOrange
                                        else IdamForestGreen.copy(alpha = 0.42f),
                                        strokeWidth = if (isActiveDistrict) 5f else 2.4f,
                                        clickable = true,
                                        onClick = {
                                            mapViewModel.onDistrictBoundaryTapped(boundary)
                                        }
                                    )
                                }
                            }
                        }

                        // Nearby radius visual circle
                        if (nearbyCenter != null && nearbyRadiusKm != null) {
                            Circle(
                                center = LatLng(nearbyCenter!!.first, nearbyCenter!!.second),
                                radius = nearbyRadiusKm!! * 1000.0,
                                fillColor = IdamPrimaryGreen.copy(alpha = 0.10f),
                                strokeColor = IdamPrimaryGreen.copy(alpha = 0.65f),
                                strokeWidth = 3f
                            )
                        }

                        // Clustered + Individual IDAM Destination Markers
                        clusterNodes.forEach { node ->
                            when (node) {
                                is MapClusterNode.Cluster -> {
                                    Marker(
                                        state = MarkerState(position = LatLng(node.centerLat, node.centerLng)),
                                        icon = MarkerIconFactory.clusterBadge(
                                            context = context,
                                            count = node.count,
                                            hasGems = node.hiddenGemCount > 0
                                        ),
                                        title = "${node.count} places (${node.dominantCategory})",
                                        onClick = {
                                            mapViewModel.animateCamera(
                                                node.centerLat,
                                                node.centerLng,
                                                (cameraZoom + 2.1f).coerceAtMost(13.5f)
                                            )
                                            true
                                        }
                                    )
                                }
                                is MapClusterNode.SingleDestination -> {
                                    val spot = node.destination
                                    val isSel = selectedSpot?.id == spot.id
                                    Marker(
                                        state = MarkerState(position = LatLng(spot.latitude!!, spot.longitude!!)),
                                        icon = MarkerIconFactory.categoryPin(
                                            context = context,
                                            category = spot.category,
                                            isHiddenGem = spot.isHiddenGem,
                                            isSelected = isSel
                                        ),
                                        title = spot.name,
                                        snippet = "${spot.district} · ${spot.category}",
                                        onClick = {
                                            sheetExpanded = false
                                            mapViewModel.selectDestination(spot, moveCamera = false)
                                            true
                                        }
                                    )
                                }
                            }
                        }

                        // Google Places API search results (distinct red "G" markers)
                        externalPlaces.forEach { place ->
                            val isSel = selectedExternalPlace?.placeId == place.placeId
                            Marker(
                                state = MarkerState(position = LatLng(place.latitude, place.longitude)),
                                icon = MarkerIconFactory.googlePlacePin(context, isSel),
                                title = place.name,
                                snippet = "Google Places · ${place.categoryLabel}",
                                onClick = {
                                    mapViewModel.selectExternalPlace(place.placeId, place)
                                    true
                                }
                            )
                        }
                    }
                } else {
                    IdamKeralaMapCanvas(
                        spots = filteredSpots,
                        districts = districts,
                        selectedSpotId = selectedSpot?.id,
                        selectedDistrict = selectedBoundary?.name ?: filter.district,
                        nearbyCenter = nearbyCenter,
                        nearbyRadiusKm = nearbyRadiusKm,
                        onSpotTapped = { spot ->
                            sheetExpanded = false
                            mapViewModel.selectDestination(spot)
                        },
                        onDistrictTapped = { d ->
                            val b = mapViewModel.districtBoundaries.firstOrNull {
                                it.name.equals(d.name, ignoreCase = true)
                            }
                            if (b != null) mapViewModel.onDistrictBoundaryTapped(b)
                            else mapViewModel.selectDistrictByName(d.name, zoomToDistrict = true)
                        },
                        modifier = Modifier.fillMaxSize().testTag("kerala_interactive_map")
                    )
                }

                // Floating Right-Edge Map Controls (compact & uncluttered)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 12.dp,
                            bottom = when {
                                selectedSpot != null || selectedExternalPlace != null || selectedBoundary != null -> 215.dp
                                else -> 18.dp
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // My Location button (requests foreground permission only when tapped)
                    SmallFloatingActionButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                onRequestLocation()
                                if (userLocation != null) {
                                    mapViewModel.animateCamera(userLocation.latitude, userLocation.longitude, 11.4f)
                                } else {
                                    pendingLocationAction = true
                                }
                            } else {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = IdamPrimaryGreen,
                        modifier = Modifier.testTag("map_my_location_btn")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "My Location")
                    }

                    // Map Type + Layers Menu (only shown when Google Maps active or toggling fallback)
                    Box {
                        SmallFloatingActionButton(
                            onClick = { showMapTypeMenu = true },
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("map_layers_btn")
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = "Map Layers & Type")
                        }
                        DropdownMenu(
                            expanded = showMapTypeMenu,
                            onDismissRequest = { showMapTypeMenu = false }
                        ) {
                            if (mapViewModel.hasMapsApiKey) {
                                listOf(
                                    MapType.NORMAL to "Standard Map",
                                    MapType.TERRAIN to "Terrain",
                                    MapType.SATELLITE to "Satellite",
                                    MapType.HYBRID to "Hybrid"
                                ).forEach { (type, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (mapType == type && !useVectorFallback) "✓ $label" else label,
                                                fontWeight = if (mapType == type) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            if (useVectorFallback) mapViewModel.toggleVectorFallback()
                                            mapViewModel.setMapType(type)
                                            showMapTypeMenu = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(if (useVectorFallback) "Switch to Google Map" else "IDAM GeoJSON Vector View") },
                                    onClick = {
                                        mapViewModel.toggleVectorFallback()
                                        showMapTypeMenu = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (showDistrictPolygons) "✓ 14-District Borders" else "14-District Borders") },
                                onClick = {
                                    mapViewModel.toggleDistrictPolygons()
                                    showMapTypeMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Search This Map Area (25 km)") },
                                onClick = {
                                    mapViewModel.searchThisArea()
                                    showMapTypeMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("IDAM Crowd Compass") },
                                onClick = {
                                    showMapTypeMenu = false
                                    onOpenCrowdCompass()
                                }
                            )
                        }
                    }

                    // Recenter Kerala button
                    SmallFloatingActionButton(
                        onClick = { mapViewModel.recenterKerala() },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("map_recenter_btn")
                    ) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Recenter Kerala")
                    }
                }
            }
        }

        val listContent: @Composable (Modifier) -> Unit = { listModifier ->
            Column(
                modifier = listModifier
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append("${filteredSpots.size} IDAM spots")
                            if (nearbyRadiusKm != null) append(" · within $nearbyRadiusKm km")
                            filter.district?.let { append(" · $it") }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (filter != DestinationFilter()) {
                        TextButton(onClick = { mapViewModel.applyFilter(DestinationFilter()) }) {
                            Text("Reset")
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredSpots, key = { it.id }) { spot ->
                        DestinationCard(
                            spot = spot,
                            isSaved = savedSpotIds.contains(spot.id),
                            userLocation = userLocation,
                            onClick = {
                                if (isWideScreen) {
                                    mapViewModel.selectDestination(spot, moveCamera = true)
                                } else {
                                    onOpenSpotDetail(spot)
                                }
                            },
                            onToggleSave = { onToggleSave(spot) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Main Adaptive Layout: Full-screen Map (with compact Map/List toggle) or Wide Split View
        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
                    mapContent(Modifier.fillMaxSize())
                }
                listContent(
                    Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .padding(top = 128.dp)
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                mapContent(Modifier.fillMaxSize())
                if (showListMode) {
                    listContent(
                        Modifier
                            .fillMaxSize()
                            .padding(top = 152.dp)
                    )
                }
            }
        }

        // Top Overlay Controls: Search Bar + Shortcuts + Map/List + Near Me + Filter
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Prominent Search Bar + Map/List Toggle + Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 5.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { mapViewModel.onSearchQueryChanged(it) },
                        placeholder = {
                            Text(
                                "Search places, districts or hidden gems...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { mapViewModel.onSearchQueryChanged("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                                IconButton(
                                    onClick = { showFilterSheet = true },
                                    modifier = Modifier.testTag("map_filter_btn")
                                ) {
                                    Icon(
                                        Icons.Filled.FilterList,
                                        contentDescription = "Filters",
                                        tint = if (filter != DestinationFilter()) IdamPrimaryGreen
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                mapViewModel.submitSearchQuery()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { mapViewModel.setSearchFocused(it.isFocused) }
                            .testTag("map_search_bar")
                    )
                }

                if (!isWideScreen) {
                    Surface(
                        onClick = { mapViewModel.setShowListMode(!showListMode) },
                        shape = CircleShape,
                        shadowElevation = 5.dp,
                        color = if (showListMode) IdamForestGreen else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(48.dp).testTag("map_list_toggle_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showListMode) Icons.Filled.Map else Icons.Filled.List,
                                contentDescription = if (showListMode) "Show Map" else "Show List",
                                tint = if (showListMode) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Autocomplete Suggestions Dropdown (Distinguishes IDAM Curated vs Google Places)
            AnimatedVisibility(visible = isSearchFocused) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .heightIn(max = 310.dp),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        if (isSearchingPlaces) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
                        }
                        if (searchQuery.isBlank()) {
                            LazyColumn(contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                item {
                                    Text(
                                        "Try discovering",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                items(SmartSearchEngine.emptyStateDiscoveryPrompts) { prompt ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                focusManager.clearFocus()
                                                mapViewModel.submitSearchQuery(prompt)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(prompt, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        } else if (suggestions.isEmpty() && !isSearchingPlaces) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("No instant matches — press Search to query Kerala & Google Places", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(vertical = 6.dp)) {
                                items(suggestions, key = { it.id }) { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                focusManager.clearFocus()
                                                mapViewModel.selectSuggestion(item)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (item.source) {
                                                SearchSuggestionSource.GOOGLE_PLACES -> Icons.Filled.Public
                                                SearchSuggestionSource.KERALA_DISTRICT -> Icons.Filled.Map
                                                else -> Icons.Filled.LocationOn
                                            },
                                            contentDescription = null,
                                            tint = when (item.source) {
                                                SearchSuggestionSource.GOOGLE_PLACES -> Color(0xFFD93025)
                                                SearchSuggestionSource.KERALA_DISTRICT -> IdamForestGreen
                                                else -> IdamPrimaryGreen
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Surface(
                                            color = when (item.source) {
                                                SearchSuggestionSource.GOOGLE_PLACES -> Color(0xFFFCE8E6)
                                                SearchSuggestionSource.IDAM_CURATED -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.secondaryContainer
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = when (item.source) {
                                                    SearchSuggestionSource.GOOGLE_PLACES -> "Google Places"
                                                    SearchSuggestionSource.IDAM_CURATED -> "IDAM"
                                                    SearchSuggestionSource.KERALA_DISTRICT -> "District"
                                                    SearchSuggestionSource.IDAM_CATEGORY -> "Category"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (item.source) {
                                                    SearchSuggestionSource.GOOGLE_PLACES -> Color(0xFFB3261E)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }
            }

            // Category Shortcuts + Near Me Radius Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Near Me Radius Selector Chip
                item {
                    Box {
                        FilterChip(
                            selected = nearbyRadiusKm != null,
                            onClick = { showNearbyMenu = true },
                            leadingIcon = {
                                Icon(Icons.Filled.NearMe, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    if (nearbyRadiusKm != null) "Near (${nearbyRadiusKm} km)" else "Near Me"
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                selectedContainerColor = IdamForestGreen,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("map_near_me_chip")
                        )
                        DropdownMenu(
                            expanded = showNearbyMenu,
                            onDismissRequest = { showNearbyMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Kerala (Off)") },
                                onClick = {
                                    mapViewModel.setNearbyRadius(null, userLocation)
                                    showNearbyMenu = false
                                }
                            )
                            NearbyRadiusOptions.kmOptions.forEach { km ->
                                DropdownMenuItem(
                                    text = { Text("Within $km km" + (nearbyLabel?.let { " of $it" } ?: "")) },
                                    onClick = {
                                        showNearbyMenu = false
                                        if (userLocation != null || LocationHelper.hasLocationPermission(context)) {
                                            if (userLocation == null) {
                                                onRequestLocation()
                                                pendingLocationAction = true
                                            }
                                            mapViewModel.setNearbyRadius(km, userLocation)
                                        } else {
                                            mapViewModel.setNearbyRadius(km, null)
                                        }
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Pick Area / Town Manually") },
                                onClick = {
                                    showNearbyMenu = false
                                    showManualLocationDialog = true
                                }
                            )
                        }
                    }
                }

                // Active district chip if filtered
                filter.district?.let { activeDist ->
                    item {
                        FilterChip(
                            selected = true,
                            onClick = { mapViewModel.selectDistrictByName(null, zoomToDistrict = true) },
                            label = { Text("$activeDist ×") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IdamWarmOrange,
                                selectedLabelColor = Color(0xFF281900)
                            )
                        )
                    }
                }

                // Category Shortcuts
                items(mapCategoryShortcuts) { sc ->
                    val isSelected = when (sc.filterValue) {
                        null -> filter.category == null && !filter.hiddenGemsOnly
                        "Hidden Gems" -> filter.hiddenGemsOnly
                        else -> filter.category.equals(sc.filterValue, ignoreCase = true)
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { mapViewModel.toggleCategoryShortcut(sc.filterValue) },
                        label = { Text(sc.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            selectedContainerColor = IdamPrimaryGreen,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("map_cat_${sc.label}")
                    )
                }
            }

            // Optional brief status banner (e.g., manual search feedback or count pill)
            statusBanner?.let { banner ->
                Surface(
                    onClick = { mapViewModel.clearStatusBanner() },
                    color = IdamForestGreen.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // --- Bottom Interactive Sheets (Over Map without Covering It) ---

        // 1. Expandable IDAM Destination Marker Bottom Sheet
        selectedSpot?.let { spot ->
            val distanceKm = remember(spot.latitude, spot.longitude, userLocation, nearbyCenter) {
                val refLat = userLocation?.latitude ?: nearbyCenter?.first
                val refLng = userLocation?.longitude ?: nearbyCenter?.second
                if (spot.latitude != null && spot.longitude != null && refLat != null && refLng != null) {
                    LocationHelper.haversineKm(refLat, refLng, spot.latitude, spot.longitude)
                } else null
            }
            MapSpotBottomSheet(
                spot = spot,
                resolvedPhoto = selectedSpotPhoto,
                isSaved = savedSpotIds.contains(spot.id),
                distanceKm = distanceKm,
                expanded = sheetExpanded,
                onToggleExpand = { sheetExpanded = !sheetExpanded },
                onClose = {
                    mapViewModel.clearSelection()
                    sheetExpanded = false
                },
                onToggleSave = { onToggleSave(spot) },
                onViewDetails = { onOpenSpotDetail(spot) },
                onDirections = { mode ->
                    if (spot.latitude != null && spot.longitude != null) {
                        onRecordDirections(spot)
                        ExternalMapsHelper.openDirections(context, spot.latitude, spot.longitude, spot.name, mode)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            )
        }

        // 2. Google Place Bottom Sheet (External Place Selection)
        if (selectedSpot == null && selectedExternalPlace != null) {
            GooglePlaceBottomSheet(
                place = selectedExternalPlace!!,
                onClose = { mapViewModel.clearSelection() },
                onDirections = {
                    ExternalMapsHelper.openDirections(
                        context,
                        selectedExternalPlace!!.latitude,
                        selectedExternalPlace!!.longitude,
                        selectedExternalPlace!!.name
                    )
                },
                onOpenGoogleMaps = {
                    ExternalMapsHelper.openPlaceOnGoogleMaps(
                        context,
                        selectedExternalPlace!!.latitude,
                        selectedExternalPlace!!.longitude,
                        selectedExternalPlace!!.name,
                        selectedExternalPlace!!.placeId
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            )
        }

        // 3. Tapped District GeoJSON Information Panel
        if (selectedSpot == null && selectedExternalPlace == null && selectedBoundary != null) {
            val b = selectedBoundary!!
            val districtInfo = KeralaDistrictCatalog.districtByName(b.name)
            val spotsInDistrict = publishedSpots.filter { it.district.equals(b.name, ignoreCase = true) }
            val gemsInDistrict = spotsInDistrict.count { it.isHiddenGem }
            DistrictMapInfoPanel(
                boundary = b,
                districtInfo = districtInfo,
                spotCount = spotsInDistrict.size,
                hiddenGemCount = gemsInDistrict,
                onClose = { mapViewModel.clearSelection() },
                onFilterToDistrict = {
                    mapViewModel.selectDistrictByName(b.name, zoomToDistrict = true)
                    mapViewModel.clearSelection()
                },
                onExploreDistrict = { onOpenDistrictDetail(b.name) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            )
        }
    }

    if (showFilterSheet) {
        FiltersBottomSheet(
            currentFilter = filter,
            onApply = { updated ->
                mapViewModel.applyFilter(updated)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showManualLocationDialog) {
        ManualLocationFallbackDialog(
            districts = districts,
            onSearchArea = { query, done ->
                mapViewModel.setManualAreaCenter(query) { ok, msg ->
                    done(ok, msg)
                    if (ok) showManualLocationDialog = false
                }
            },
            onPickDistrict = { dist ->
                mapViewModel.selectDistrictByName(dist.name, zoomToDistrict = true)
                mapViewModel.setNearbyRadius(25, UserCoordinates(dist.latitude, dist.longitude), dist.name)
                showManualLocationDialog = false
            },
            onUseMapCenter = {
                mapViewModel.searchThisArea()
                showManualLocationDialog = false
            },
            onDismiss = { showManualLocationDialog = false }
        )
    }
}

@Composable
private fun MapSpotBottomSheet(
    spot: Destination,
    resolvedPhoto: ResolvedPhoto?,
    isSaved: Boolean,
    distanceKm: Double?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onToggleSave: () -> Unit,
    onViewDetails: () -> Unit,
    onDirections: (TravelMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableStateOf(TravelMode.DRIVING) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("map_selected_spot_card"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Header: Photo Thumbnail + Key Facts + Expand/Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DestinationPhoto(
                    photoKey = spot.photoKey,
                    customPhotoUri = spot.customPhotoUri,
                    contentDescription = spot.name,
                    spot = spot,
                    resolvedPhotoOverride = resolvedPhoto,
                    showHonestPlaceholderLabel = false,
                    modifier = Modifier
                        .size(width = 86.dp, height = 74.dp)
                        .clip(MaterialTheme.shapes.medium)
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = spot.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (spot.isHiddenGem) {
                            Surface(color = IdamWarmOrange, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "Gem",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF281900),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = buildString {
                            append("${spot.district} · ${spot.category}")
                            if (distanceKm != null) append(" · ${"%.1f".format(distanceKm)} km")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = IdamPrimaryGreen, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Genuineness ${"%.1f".format(spot.genuinenessScore)}/10",
                                style = MaterialTheme.typography.labelSmall,
                                color = IdamPrimaryGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        spot.googleRating?.let { rating ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = IdamWarmOrange, modifier = Modifier.size(13.dp))
                                Text("${"%.1f".format(rating)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onToggleExpand, modifier = Modifier.size(32.dp).testTag("map_sheet_expand_btn")) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = if (expanded) "Collapse" else "Expand details"
                        )
                    }
                }
            }

            if (expanded) {
                Text(
                    text = spot.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Verification: ${spot.verificationStatus}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (resolvedPhoto?.attribution != null) {
                    Text(
                        text = resolvedPhoto.attribution,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (spot.latitude != null && spot.longitude != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TravelMode.entries) { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // Primary Actions: Save · View Details · Get Directions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleSave,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = if (isSaved) IdamWarmOrange else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSaved) "Saved" else "Save", maxLines = 1)
                }
                Button(
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f).height(44.dp).testTag("map_open_spot_detail_btn")
                ) {
                    Text("View Details", maxLines = 1)
                }
                if (spot.latitude != null && spot.longitude != null) {
                    OutlinedButton(
                        onClick = { onDirections(selectedMode) },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(44.dp).testTag("map_directions_btn")
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Go", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun GooglePlaceBottomSheet(
    place: ExternalPlaceResult,
    onClose: () -> Unit,
    onDirections: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().testTag("map_google_place_card"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = Color(0xFFFCE8E6), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "Google Places · ${place.categoryLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB3261E),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
            if (!place.photoUrl.isNullOrBlank()) {
                DestinationPhoto(
                    photoKey = "img_kerala_hero",
                    customPhotoUri = null,
                    contentDescription = place.name,
                    resolvedPhotoOverride = ResolvedPhoto(
                        imageUrl = place.photoUrl,
                        attribution = place.photoAttribution,
                        sourceLabel = "Google Places"
                    ),
                    modifier = Modifier.fillMaxWidth().height(130.dp).clip(MaterialTheme.shapes.medium)
                )
            }
            Text(place.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(place.formattedAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (place.rating != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = IdamWarmOrange, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${"%.1f".format(place.rating)}" + (place.reviewCount?.let { " ($it Google reviews)" } ?: ""),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            if (!place.editorialSummary.isNullOrBlank()) {
                Text(place.editorialSummary, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDirections, modifier = Modifier.weight(1f).height(44.dp)) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Directions")
                }
                OutlinedButton(onClick = onOpenGoogleMaps, modifier = Modifier.weight(1f).height(44.dp)) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google Maps")
                }
            }
        }
    }
}

@Composable
private fun DistrictMapInfoPanel(
    boundary: DistrictBoundary,
    districtInfo: DistrictInfo?,
    spotCount: Int,
    hiddenGemCount: Int,
    onClose: () -> Unit,
    onFilterToDistrict: () -> Unit,
    onExploreDistrict: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().testTag("map_district_info_panel"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${boundary.region} Kerala · District",
                        style = MaterialTheme.typography.labelSmall,
                        color = IdamPrimaryGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(boundary.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
            if (districtInfo != null) {
                Text(districtInfo.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text("$spotCount IDAM spots") })
                AssistChip(onClick = {}, label = { Text("$hiddenGemCount hidden gems") })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onFilterToDistrict, modifier = Modifier.weight(1f).height(44.dp)) {
                    Text("Filter Map")
                }
                Button(onClick = onExploreDistrict, modifier = Modifier.weight(1f).height(44.dp)) {
                    Text("Explore District")
                }
            }
        }
    }
}

@Composable
private fun ManualLocationFallbackDialog(
    districts: List<DistrictInfo>,
    onSearchArea: (String, (Boolean, String) -> Unit) -> Unit,
    onPickDistrict: (DistrictInfo) -> Unit,
    onUseMapCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    var townQuery by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Discover Without GPS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Location access is optional. Search any Kerala town, pick a district, or search around the current map center.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = townQuery,
                    onValueChange = { townQuery = it; feedback = null },
                    label = { Text("Town or area (e.g., Munnar, Kochi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                feedback?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(districts, key = { it.name }) { d ->
                        AssistChip(
                            onClick = { onPickDistrict(d) },
                            label = { Text(d.name) }
                        )
                    }
                }
                OutlinedButton(onClick = onUseMapCenter, modifier = Modifier.fillMaxWidth()) {
                    Text("Search Around Current Map Center")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSearchArea(townQuery) { ok, msg -> if (!ok) feedback = msg }
            }) {
                Text("Find Area")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrowdCompassScreen(
    initialMode: CrowdCompassMode,
    publishedSpots: List<Destination>,
    districts: List<DistrictInfo>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    rankFn: (List<Destination>, CrowdCompassMode) -> List<Destination>,
    onBack: () -> Unit,
    onOpenSpotDetail: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    val strings = LocalAppStrings.current
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedDistrict by remember { mutableStateOf<String?>(null) }

    val rankedSpots = remember(publishedSpots, mode, selectedDistrict) {
        val base = rankFn(publishedSpots, mode)
        if (selectedDistrict.isNullOrBlank()) base
        else base.filter { it.district.equals(selectedDistrict, ignoreCase = true) }
    }
    val heatByDistrict = remember(publishedSpots, mode) {
        rankFn(publishedSpots, mode).take(60).groupingBy { it.district }.eachCount()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.crowdCompassTitle, fontWeight = FontWeight.Bold)
                        Text(strings.crowdCompassTagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        CrowdCompassMode.MOST_VISITED to "Most Visited",
                        CrowdCompassMode.LEAST_VISITED to "Least Visited",
                        CrowdCompassMode.HIDDEN_GEM_DISCOVERY to "Hidden Gems"
                    )
                    modes.forEachIndexed { index, (m, label) ->
                        SegmentedButton(
                            selected = mode == m,
                            onClick = { mode = m },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                            modifier = Modifier.testTag("crowd_mode_${m.name}")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            item {
                IdamKeralaMapCanvas(
                    spots = rankedSpots.take(60),
                    districts = districts,
                    selectedSpotId = null,
                    selectedDistrict = selectedDistrict,
                    heatCountsByDistrict = heatByDistrict,
                    onSpotTapped = onOpenSpotDetail,
                    onDistrictTapped = { d ->
                        selectedDistrict = if (selectedDistrict == d.name) null else d.name
                    },
                    modifier = Modifier.fillMaxWidth().height(235.dp)
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedDistrict == null,
                            onClick = { selectedDistrict = null },
                            label = { Text("All 14 Districts") }
                        )
                    }
                    items(districts, key = { it.name }) { d ->
                        FilterChip(
                            selected = selectedDistrict == d.name,
                            onClick = { selectedDistrict = if (selectedDistrict == d.name) null else d.name },
                            label = { Text("${d.name} (${heatByDistrict[d.name] ?: 0})") }
                        )
                    }
                }
            }

            // Explicit Two-Tier Data Transparency Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Two-Tier Data Transparency Notice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val activeDistrictInfo = selectedDistrict?.let { sel -> districts.firstOrNull { it.name == sel } }
                        if (activeDistrictInfo != null) {
                            Text(
                                text = if (activeDistrictInfo.officialVisitorCount != null) {
                                    "1. Official ${activeDistrictInfo.name} Stats (${activeDistrictInfo.officialStatsPeriod ?: "Reported"}): ${activeDistrictInfo.officialVisitorCount} · Source: ${activeDistrictInfo.officialStatsSource ?: "Kerala Tourism"}"
                                } else {
                                    "1. Official ${activeDistrictInfo.name} Tourism Stats: ${strings.visitorDataUnavailable} (no fabricated counts shown)."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            val officialReporting = districts.count { it.officialVisitorCount != null }
                            Text(
                                text = "1. Official Kerala Tourism Statistics: " + if (officialReporting > 0) {
                                    "$officialReporting of 14 districts reporting official counts with source attribution."
                                } else {
                                    "${strings.visitorDataUnavailable} across 14 districts (no fabricated tourism figures shown)."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        val totalViews = rankedSpots.sumOf { it.idamViewCount }
                        val totalSaves = rankedSpots.sumOf { it.idamSaveCount }
                        Text(
                            text = "2. IDAM Discovery Analytics (${strings.earlyDataLabel}): Derived from public reference review volume, visibility tier, $totalViews app views & $totalSaves bookmarks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            items(rankedSpots.take(35), key = { it.id }) { spot ->
                DestinationCard(
                    spot = spot,
                    isSaved = savedSpotIds.contains(spot.id),
                    userLocation = userLocation,
                    onClick = { onOpenSpotDetail(spot) },
                    onToggleSave = { onToggleSave(spot) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

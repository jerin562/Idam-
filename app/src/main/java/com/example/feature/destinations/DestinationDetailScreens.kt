package com.example.feature.destinations

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.DestinationCard
import com.example.core.design.DestinationPhoto
import com.example.core.design.DiscoveryIndicatorsCard
import com.example.core.design.ExternalMapsHelper
import com.example.core.design.IdamKeralaMapCanvas
import com.example.core.design.IdamPrimaryGreen
import com.example.core.design.IdamWarmOrange
import com.example.core.design.LocalAppStrings
import com.example.core.design.LocalLanguageCode
import com.example.core.firebase.AuthUser
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.core.maps.GooglePlacesService
import com.example.core.maps.MarkerIconFactory
import com.example.data.local.KeralaDistrictCatalog
import com.example.data.repository.CollectionItemModel
import com.example.data.repository.TripPlanModel
import com.example.domain.models.Destination
import com.example.domain.models.TravelMode
import com.example.domain.models.UiState
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestinationPreviewSheet(
    spot: Destination,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onOpenFullDetail: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenMap: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DestinationPhoto(
                photoKey = spot.photoKey,
                customPhotoUri = spot.customPhotoUri,
                contentDescription = spot.name,
                spot = spot,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Text(spot.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${spot.district} · ${spot.category} · ${spot.verificationStatus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(spot.description, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onToggleSave, modifier = Modifier.weight(1f)) {
                    Text(if (isSaved) "Saved" else "Save")
                }
                OutlinedButton(onClick = onOpenMap, modifier = Modifier.weight(1f)) {
                    Text("Map")
                }
                Button(onClick = onOpenFullDetail, modifier = Modifier.weight(1.3f)) {
                    Text("Explore Story")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DestinationDetailScreen(
    spot: Destination,
    authUser: AuthUser?,
    isSaved: Boolean,
    collections: List<CollectionItemModel>,
    trips: List<TripPlanModel>,
    detailViewModel: DestinationDetailViewModel,
    nearbySpots: List<Destination> = emptyList(),
    savedSpotIds: Set<String> = emptySet(),
    userLocation: UserCoordinates? = null,
    onBack: () -> Unit,
    onRecordView: () -> Unit,
    onRecordDirections: () -> Unit,
    onRecordCheckIn: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenQa: () -> Unit,
    onOpenNearbySpot: (Destination) -> Unit = {},
    onToggleNearbySave: (Destination) -> Unit = {},
    onAddToCollection: (CollectionItemModel) -> Unit,
    onAddToTrip: (TripPlanModel) -> Unit,
    onReportInfo: (String, String?) -> Unit,
    onOpenAdminReview: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lang = LocalLanguageCode.current
    val strings = LocalAppStrings.current
    val reviewsState by detailViewModel.reviewsState.collectAsStateWithLifecycle()
    val questionsState by detailViewModel.questionsState.collectAsStateWithLifecycle()
    val verifiedPhoto by detailViewModel.verifiedPhoto.collectAsStateWithLifecycle()
    val placeDetails by detailViewModel.placeDetails.collectAsStateWithLifecycle()

    var showCollectionDialog by remember { mutableStateOf(false) }
    var showTripDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedTravelMode by remember { mutableStateOf(TravelMode.DRIVING) }

    LaunchedEffect(spot.id) {
        onRecordView()
        detailViewModel.loadVerifiedMedia(spot)
    }

    val nearbyWithin25Km = remember(spot, nearbySpots) {
        if (spot.latitude == null || spot.longitude == null) emptyList()
        else nearbySpots.filter { other ->
            other.id != spot.id && other.latitude != null && other.longitude != null &&
                LocationHelper.haversineKm(spot.latitude, spot.longitude, other.latitude, other.longitude) <= 25.0
        }.sortedBy { other ->
            LocationHelper.haversineKm(spot.latitude, spot.longitude, other.latitude!!, other.longitude!!)
        }.take(8)
    }

    val displayName = if (lang == "ml" && !spot.nameMl.isNullOrBlank()) spot.nameMl else spot.name
    val displayDesc = if (lang == "ml" && !spot.descriptionMl.isNullOrBlank()) spot.descriptionMl else spot.description

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(displayName, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (authUser?.isBootstrappedAdmin == true && onOpenAdminReview != null) {
                        IconButton(onClick = onOpenAdminReview, modifier = Modifier.testTag("detail_admin_edit_btn")) {
                            Icon(Icons.Filled.EditLocationAlt, contentDescription = "Admin Edit")
                        }
                    }
                    IconButton(onClick = { ExternalMapsHelper.shareDestination(context, spot) }, modifier = Modifier.testTag("detail_share_btn")) {
                        Icon(Icons.Filled.Share, contentDescription = strings.sharePlace)
                    }
                    IconButton(onClick = onToggleSave, modifier = Modifier.testTag("detail_save_btn")) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = strings.savePlace,
                            tint = if (isSaved) IdamWarmOrange else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Photography-led Header
            item {
                Box {
                    Surface(
                        onClick = onOpenGallery,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().height(236.dp)
                    ) {
                        DestinationPhoto(
                            photoKey = spot.photoKey,
                            customPhotoUri = spot.customPhotoUri,
                            contentDescription = displayName,
                            spot = spot,
                            resolvedPhotoOverride = verifiedPhoto,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                    ) {
                        Text(
                            text = if (verifiedPhoto != null) "${verifiedPhoto!!.sourceLabel} · Gallery" else "Tap for gallery",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 2. Title, Badges & Compact Quick-Info Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AssistChip(onClick = {}, label = { Text(KeralaDistrictCatalog.translateDistrict(spot.district, lang)) })
                        AssistChip(onClick = {}, label = { Text(KeralaDistrictCatalog.translateCategory(spot.category, lang)) })
                        if (spot.isHiddenGem) {
                            Surface(color = IdamWarmOrange, shape = MaterialTheme.shapes.small) {
                                Text(
                                    "Hidden Gem",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF281900),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Text(displayName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(spot.verificationStatus, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    // Compact Quick-Info Strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { QuickInfoChip("Location", "${spot.district}, Kerala") }
                        item { QuickInfoChip("Best Season", spot.bestSeason ?: "Check seasonal advisories") }
                        item { QuickInfoChip("Accessibility", spot.accessibility ?: "Ask community Q&A") }
                        spot.estimatedDuration?.takeIf { it.isNotBlank() }?.let { dur ->
                            item { QuickInfoChip("Visit Duration", dur) }
                        }
                    }
                }
            }

            // 3. Multi-Mode Get Directions & Action Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (spot.latitude != null && spot.longitude != null) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(TravelMode.entries) { mode ->
                                FilterChip(
                                    selected = selectedTravelMode == mode,
                                    onClick = { selectedTravelMode = mode },
                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (spot.latitude != null && spot.longitude != null) {
                            Button(
                                onClick = {
                                    onRecordDirections()
                                    ExternalMapsHelper.openDirections(
                                        context,
                                        spot.latitude,
                                        spot.longitude,
                                        spot.name,
                                        selectedTravelMode
                                    )
                                },
                                modifier = Modifier.weight(1.35f).height(48.dp).testTag("detail_directions_btn")
                            ) {
                                Icon(Icons.Filled.Directions, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.getDirections)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenMap,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("detail_map_btn")
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Map")
                        }
                        OutlinedButton(
                            onClick = onRecordCheckIn,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("detail_checkin_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Check in")
                        }
                    }
                }
            }

            // 4. Overview & Why Visit?
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Overview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(displayDesc, style = MaterialTheme.typography.bodyMedium)
                        placeDetails?.editorialSummary?.takeIf { it.isNotBlank() && it != displayDesc }?.let { summary ->
                            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Why Visit?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val whyVisitText = buildString {
                            if (spot.isHiddenGem) {
                                append("Less-crowded offbeat ${spot.category.lowercase()} discovery in ${spot.district}. ")
                            } else {
                                append("Notable ${spot.category.lowercase()} destination in ${spot.district}, ${spot.region} Kerala. ")
                            }
                            spot.googleRating?.let {
                                append("Rated ${"%.1f".format(it)}/5 publicly. ")
                            }
                            if (spot.moods.isNotEmpty()) {
                                append("Best matched for: ${spot.moods.joinToString(", ")}.")
                            }
                        }
                        Text(whyVisitText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 5. Embedded Interactive Map Preview & Location Coordinates
            if (spot.latitude != null && spot.longitude != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            ) {
                                val canUseGoogleMap = remember(context) {
                                    GooglePlacesService.canRenderGoogleMap(context)
                                }
                                if (canUseGoogleMap) {
                                    val cameraState = rememberCameraPositionState {
                                        position = CameraPosition.fromLatLngZoom(
                                            LatLng(spot.latitude, spot.longitude),
                                            13.0f
                                        )
                                    }
                                    GoogleMap(
                                        modifier = Modifier.fillMaxSize().testTag("detail_embedded_map"),
                                        cameraPositionState = cameraState,
                                        uiSettings = MapUiSettings(
                                            zoomControlsEnabled = false,
                                            mapToolbarEnabled = false,
                                            scrollGesturesEnabled = true
                                        )
                                    ) {
                                        Marker(
                                            state = MarkerState(position = LatLng(spot.latitude, spot.longitude)),
                                            icon = MarkerIconFactory.categoryPin(
                                                context = context,
                                                category = spot.category,
                                                isHiddenGem = spot.isHiddenGem,
                                                isSelected = true
                                            ),
                                            title = spot.name,
                                            snippet = spot.district
                                        )
                                    }
                                } else {
                                    IdamKeralaMapCanvas(
                                        spots = listOf(spot),
                                        districts = KeralaDistrictCatalog.districts,
                                        selectedSpotId = spot.id,
                                        selectedDistrict = spot.district,
                                        onSpotTapped = { onOpenMap() },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Verified Coordinates", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${"%.5f".format(spot.latitude)}, ${"%.5f".format(spot.longitude)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    ExternalMapsHelper.openPlaceOnGoogleMaps(context, spot.latitude, spot.longitude, spot.name, spot.googlePlaceId)
                                }) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Google Maps")
                                }
                            }
                        }
                    }
                }
            }

            // 6. Collections & Trip Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCollectionDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CollectionsBookmark, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Collection")
                    }
                    OutlinedButton(
                        onClick = { showTripDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Luggage, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Trip")
                    }
                }
            }

            // 7. How to Reach, Best Time, Facilities (when verified), Safety & Guidelines
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Planning & Practical Guide", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        InfoLine("How to Reach", spot.howToReach ?: "Verify local transport route before departure")
                        InfoLine("Best Time to Visit", spot.bestSeason ?: "Unverified — check Kerala monsoon/weather advisories before visiting")
                        spot.facilities?.takeIf { it.isNotBlank() }?.let { fac ->
                            InfoLine("Facilities", fac)
                        }
                        if (!placeDetails?.openingHoursWeekday.isNullOrEmpty()) {
                            InfoLine(
                                "Reported Opening Hours (Google Places)",
                                placeDetails!!.openingHoursWeekday.take(3).joinToString(" · ")
                            )
                        }
                        InfoLine("Entry Fee", spot.entryFee ?: "Unverified — confirm at local counter if applicable")
                        InfoLine(
                            "Safety & Local Guidelines",
                            spot.safetyNotes ?: "Carry water, respect local habitats, and verify monsoon trail access locally."
                        )
                    }
                }
            }

            // 8. Public Reference Rating vs IDAM Community Ratings
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Visitor Experiences & Provenance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = IdamWarmOrange, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (spot.googleRating != null) {
                                    "Public Google Reference: ${"%.1f".format(spot.googleRating)}" +
                                        (spot.googleReviewCount?.let { " ($it public reviews)" } ?: "")
                                } else {
                                    "Public Google Reference: Not yet recorded"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        val idamReviewsCount = (reviewsState as? UiState.Success)?.data?.size ?: 0
                        val idamAvg = (reviewsState as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }?.map { it.rating }?.average()
                        Text(
                            text = if (idamAvg != null) {
                                "IDAM Community Rating: ${"%.1f".format(idamAvg)} ($idamReviewsCount reviews)"
                            } else {
                                "IDAM Community Rating: No traveler reviews yet — be the first!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (!spot.sourceUrl.isNullOrBlank()) {
                            TextButton(
                                onClick = { ExternalMapsHelper.openUrl(context, spot.sourceUrl) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Source (${spot.sourceName ?: "Reference"})")
                            }
                        }
                    }
                }
            }

            // 9. Reviews & Q&A Entry Cards
            item {
                val reviewCount = (reviewsState as? UiState.Success)?.data?.size ?: 0
                val qaCount = (questionsState as? UiState.Success)?.data?.size ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        onClick = onOpenReviews,
                        modifier = Modifier.weight(1f).testTag("detail_reviews_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.RateReview, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.writeReview, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$reviewCount IDAM reviews", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Card(
                        onClick = onOpenQa,
                        modifier = Modifier.weight(1f).testTag("detail_qa_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.QuestionAnswer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(strings.askQuestion, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$qaCount questions", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // 10. Nearby Destinations (<= 25 km)
            if (nearbyWithin25Km.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nearby Places (Within 25 km)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(nearbyWithin25Km, key = { it.id }) { near ->
                                DestinationCard(
                                    spot = near,
                                    isSaved = savedSpotIds.contains(near.id),
                                    userLocation = userLocation ?: UserCoordinates(spot.latitude!!, spot.longitude!!),
                                    onClick = { onOpenNearbySpot(near) },
                                    onToggleSave = { onToggleNearbySave(near) },
                                    compact = true,
                                    modifier = Modifier.width(220.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 11. 4 Independent Indicators
            item {
                DiscoveryIndicatorsCard(spot = spot)
            }

            // 12. Report Incorrect Info
            item {
                TextButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier.testTag("detail_report_btn")
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.reportInfo)
                }
            }
        }
    }

    if (showCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showCollectionDialog = false },
            title = { Text("Add to Collection") },
            text = {
                if (collections.isEmpty()) {
                    Text("You don't have any collections yet. Create one in the Saved tab.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        collections.forEach { col ->
                            OutlinedButton(
                                onClick = {
                                    onAddToCollection(col)
                                    showCollectionDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${col.title} (${col.spotIds.size})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCollectionDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTripDialog) {
        AlertDialog(
            onDismissRequest = { showTripDialog = false },
            title = { Text("Add to Trip Itinerary") },
            text = {
                if (trips.isEmpty()) {
                    Text("No trip itineraries yet. Create one in Trip Planner from your Saved or Profile tab.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trips.forEach { trip ->
                            OutlinedButton(
                                onClick = {
                                    onAddToTrip(trip)
                                    showTripDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${trip.title} (${trip.spotIds.size} stops)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTripDialog = false }) { Text("Close") }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Incorrect coordinates or location") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Incorrect Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Incorrect coordinates or location",
                        "Place closed or inaccessible",
                        "Wrong district or category",
                        "Duplicate listing"
                    ).forEach { opt ->
                        Surface(
                            onClick = { reason = opt },
                            shape = MaterialTheme.shapes.small,
                            color = if (reason == opt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Additional details (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportInfo(reason, details.takeIf { it.isNotBlank() })
                    showReportDialog = false
                }) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickInfoChip(label: String, value: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = IdamPrimaryGreen, fontWeight = FontWeight.Bold)
            Text(value, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestinationGalleryScreen(
    spot: Destination,
    onBack: () -> Unit
) {
    var resolved by remember(spot.id) { mutableStateOf<com.example.domain.models.ResolvedPhoto?>(null) }
    LaunchedEffect(spot.id) {
        resolved = GooglePlacesService.fetchVerifiedSpotPhoto(spot)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${spot.name} · Gallery") },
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
            if (!spot.customPhotoUri.isNullOrBlank()) {
                item {
                    Card {
                        Column {
                            DestinationPhoto(
                                photoKey = spot.photoKey,
                                customPhotoUri = spot.customPhotoUri,
                                contentDescription = spot.name,
                                modifier = Modifier.fillMaxWidth().height(230.dp)
                            )
                            Text("Community / User Verified Photo", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
            if (resolved != null) {
                item {
                    Card {
                        Column {
                            DestinationPhoto(
                                photoKey = spot.photoKey,
                                customPhotoUri = null,
                                contentDescription = spot.name,
                                spot = spot,
                                resolvedPhotoOverride = resolved,
                                modifier = Modifier.fillMaxWidth().height(240.dp)
                            )
                            Text(
                                text = resolved!!.attribution ?: "Verified landmark photo (${resolved!!.sourceLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            } else if (spot.customPhotoUri.isNullOrBlank()) {
                item {
                    Card {
                        Column {
                            DestinationPhoto(
                                photoKey = spot.photoKey,
                                customPhotoUri = null,
                                contentDescription = spot.name,
                                spot = spot,
                                modifier = Modifier.fillMaxWidth().height(220.dp)
                            )
                            Text(
                                text = "Verified photography for ${spot.name} is pending. IDAM never displays generic stock photos as real photographs of a specific place.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

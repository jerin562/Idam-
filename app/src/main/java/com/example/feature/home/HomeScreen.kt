package com.example.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.DestinationCard
import com.example.core.design.IdamForestGreen
import com.example.core.design.IdamKeralaMapCanvas
import com.example.core.design.IdamLogoBadge
import com.example.core.design.IdamPrimaryGreen
import com.example.core.design.IdamWarmOrange
import com.example.core.design.LocalAppStrings
import com.example.core.design.LocalLanguageCode
import com.example.core.firebase.AuthUser
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.DistrictInfo
import com.example.domain.models.FsCommunityPost

@Composable
fun HomeScreen(
    authUser: AuthUser?,
    publishedSpots: List<Destination>,
    districts: List<DistrictInfo>,
    savedSpotIds: Set<String>,
    communityPosts: List<FsCommunityPost>,
    unreadNotificationCount: Int,
    userLocation: UserCoordinates?,
    selectedDistrict: String?,
    onRequestLocation: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiDiscovery: () -> Unit,
    onOpenExplore: (district: String?, category: String?, mood: String?, hiddenGems: Boolean) -> Unit,
    onOpenDistrictsOverview: () -> Unit,
    onOpenDistrictDetail: (String) -> Unit,
    onOpenMap: () -> Unit,
    onOpenCrowdCompass: () -> Unit,
    onOpenSpotDetail: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit,
    onOpenCommunityFeed: () -> Unit,
    onOpenAddSpot: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLogin: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalLanguageCode.current
    val context = LocalContext.current

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            onRequestLocation()
        }
    }

    val hiddenGems = remember(publishedSpots, userLocation, selectedDistrict) {
        val gems = publishedSpots.filter { it.isHiddenGem }
        when {
            userLocation != null -> gems.sortedBy { s ->
                if (s.latitude != null && s.longitude != null) {
                    LocationHelper.haversineKm(userLocation.latitude, userLocation.longitude, s.latitude, s.longitude)
                } else Double.MAX_VALUE
            }.take(10)
            !selectedDistrict.isNullOrBlank() -> {
                val matching = gems.filter { it.district.equals(selectedDistrict, ignoreCase = true) }
                (matching + gems.filterNot { it.district.equals(selectedDistrict, ignoreCase = true) }).take(10)
            }
            else -> gems.sortedByDescending { it.hiddenGemScore }.take(10)
        }
    }

    val trending = remember(publishedSpots) {
        publishedSpots.sortedByDescending { it.popularityScore + it.idamViewCount * 0.2 }.take(10)
    }

    val weekendEscapes = remember(publishedSpots) {
        publishedSpots.filter { it.moods.contains("Weekend Escapes") }.sortedByDescending { it.explorationValueScore }.take(10)
    }

    val recentlyAdded = remember(publishedSpots) {
        publishedSpots.sortedByDescending { it.createdAtMillis }.take(10)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IdamLogoBadge(size = 40.dp)
                    Column {
                        Text(
                            text = "IDAM · ഇടം",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenAddSpot, modifier = Modifier.testTag("home_add_spot_btn")) {
                        Icon(Icons.Filled.AddLocationAlt, contentDescription = "Add a Destination")
                    }
                    Box {
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_btn")) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                        if (unreadNotificationCount > 0) {
                            Surface(
                                color = IdamWarmOrange,
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                            ) {
                                Text(
                                    text = "$unreadNotificationCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF281900),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Guest status pill or signed-in notice
        if (authUser == null) {
            item {
                Surface(
                    onClick = onOpenLogin,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("guest_signin_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.guestModeNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Spec Section 8B Hero Section
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kerala_hero),
                        contentDescription = "Kerala landscape",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        IdamForestGreen.copy(alpha = 0.72f),
                                        IdamForestGreen.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = IdamWarmOrange.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, IdamWarmOrange.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = strings.heroEyebrow,
                                style = MaterialTheme.typography.labelSmall,
                                color = IdamWarmOrange,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = strings.heroHeadline,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.heroDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { onOpenExplore(null, null, null, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IdamWarmOrange,
                                    contentColor = Color(0xFF281900)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hero_explore_kerala_btn")
                            ) {
                                Text(strings.heroPrimaryCta, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { onOpenExplore(null, null, "Hidden Gems", true) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hero_hidden_gems_btn")
                            ) {
                                Text(strings.heroSecondaryCta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Quick Search & AI Assistant Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenSearch,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("home_search_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onOpenAiDiscovery,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("home_ai_assistant_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Discovery Assistant", tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ask AI",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Discover by Mood (10 moods)
        item {
            SectionHeader(
                title = strings.discoverByMood,
                actionLabel = strings.viewAll,
                onAction = { onOpenExplore(null, null, null, false) }
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(KeralaDistrictCatalog.moods) { mood ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            onOpenExplore(null, null, mood.id, mood.id == "Hidden Gems")
                        },
                        label = {
                            Text(if (lang == "ml") mood.labelMl else mood.labelEn)
                        },
                        modifier = Modifier.testTag("mood_chip_${mood.id}")
                    )
                }
            }
        }

        // Explore Kerala — 14 Districts
        item {
            SectionHeader(
                title = strings.exploreKeralaTitle,
                actionLabel = strings.viewAll,
                onAction = onOpenDistrictsOverview
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(districts, key = { it.name }) { district ->
                    val count = publishedSpots.count { it.district.equals(district.name, ignoreCase = true) }
                    Card(
                        onClick = { onOpenDistrictDetail(district.name) },
                        modifier = Modifier
                            .width(178.dp)
                            .testTag("district_card_${district.name}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = district.region,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "$count spots",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (lang == "ml") district.mlName else district.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (lang == "ml") district.taglineMl else district.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Hidden Gems Near You (with runtime location prompt or manual district fallback)
        item {
            SectionHeader(
                title = strings.hiddenGemsNearYou,
                actionLabel = if (userLocation == null) "Use Location" else strings.viewAll,
                onAction = {
                    if (userLocation == null) {
                        if (LocationHelper.hasLocationPermission(context)) {
                            onRequestLocation()
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    } else {
                        onOpenExplore(null, null, "Hidden Gems", true)
                    }
                }
            )
            if (userLocation == null) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (selectedDistrict != null) "Showing gems prioritizing $selectedDistrict · Tap Use Location for distance"
                        else "Enable location for distance or pick a district in Explore",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (publishedSpots.isEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(3) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.width(236.dp).height(206.dp)
                        ) {}
                    }
                }
            } else {
                HorizontalDestinationCarousel(
                    spots = hiddenGems,
                    savedSpotIds = savedSpotIds,
                    userLocation = userLocation,
                    onSpotClick = onOpenSpotDetail,
                    onToggleSave = onToggleSave
                )
            }
        }

        // IDAM Crowd Compass Promo Banner
        item {
            Card(
                onClick = onOpenCrowdCompass,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_crowd_compass_card"),
                colors = CardDefaults.cardColors(containerColor = IdamForestGreen)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.crowdCompassTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = IdamWarmOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.crowdCompassTagline} Compare popular hubs vs quiet undiscovered places.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.Filled.TravelExplore, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
        }

        // Trending Discoveries
        item {
            SectionHeader(
                title = strings.trendingDiscoveries,
                actionLabel = strings.viewAll,
                onAction = { onOpenExplore(null, null, null, false) }
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDestinationCarousel(
                spots = trending,
                savedSpotIds = savedSpotIds,
                userLocation = userLocation,
                onSpotClick = onOpenSpotDetail,
                onToggleSave = onToggleSave
            )
        }

        // Weekend Escapes
        item {
            SectionHeader(
                title = strings.weekendEscapes,
                actionLabel = strings.viewAll,
                onAction = { onOpenExplore(null, null, "Weekend Escapes", false) }
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDestinationCarousel(
                spots = weekendEscapes,
                savedSpotIds = savedSpotIds,
                userLocation = userLocation,
                onSpotClick = onOpenSpotDetail,
                onToggleSave = onToggleSave
            )
        }

        // Recently Added
        item {
            SectionHeader(
                title = strings.recentlyAdded,
                actionLabel = strings.viewAll,
                onAction = { onOpenExplore(null, null, null, false) }
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDestinationCarousel(
                spots = recentlyAdded,
                savedSpotIds = savedSpotIds,
                userLocation = userLocation,
                onSpotClick = onOpenSpotDetail,
                onToggleSave = onToggleSave
            )
        }

        // Community Experiences
        item {
            SectionHeader(
                title = strings.communityExperiences,
                actionLabel = strings.viewAll,
                onAction = onOpenCommunityFeed
            )
            Spacer(Modifier.height(8.dp))
            if (communityPosts.isEmpty()) {
                Card(
                    onClick = onOpenCommunityFeed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_community_cta_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Read & Share Kerala Travel Stories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Discover local route tips, waterfall seasons, and community experiences across 14 districts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(communityPosts.take(6), key = { it.id }) { post ->
                        Card(
                            onClick = onOpenCommunityFeed,
                            modifier = Modifier.width(260.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(post.district, style = MaterialTheme.typography.labelSmall, color = IdamPrimaryGreen, fontWeight = FontWeight.Bold)
                                Text(post.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(post.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("by ${post.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Map Preview Card
        item {
            SectionHeader(
                title = strings.mapPreviewTitle,
                actionLabel = strings.openFullMap,
                onAction = onOpenMap
            )
            Spacer(Modifier.height(8.dp))
            Card(
                onClick = onOpenMap,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_map_preview_card"),
                shape = MaterialTheme.shapes.large
            ) {
                Column {
                    IdamKeralaMapCanvas(
                        spots = publishedSpots,
                        districts = districts,
                        selectedSpotId = null,
                        selectedDistrict = selectedDistrict,
                        onSpotTapped = onOpenSpotDetail,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Explore all ${publishedSpots.size} mapped spots & 14 districts", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun HorizontalDestinationCarousel(
    spots: List<Destination>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    onSpotClick: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(spots, key = { it.id }) { spot ->
            DestinationCard(
                spot = spot,
                isSaved = savedSpotIds.contains(spot.id),
                userLocation = userLocation,
                onClick = { onSpotClick(spot) },
                onToggleSave = { onToggleSave(spot) },
                compact = true,
                modifier = Modifier.width(236.dp)
            )
        }
    }
}

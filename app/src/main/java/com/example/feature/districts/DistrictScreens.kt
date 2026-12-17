package com.example.feature.districts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.DestinationCard
import com.example.core.design.IdamKeralaMapCanvas
import com.example.core.design.LocalAppStrings
import com.example.core.design.LocalLanguageCode
import com.example.core.location.UserCoordinates
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.DistrictInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistrictsOverviewScreen(
    districts: List<DistrictInfo>,
    publishedSpots: List<Destination>,
    onBack: () -> Unit,
    onDistrictClick: (String) -> Unit
) {
    val lang = LocalLanguageCode.current
    var selectedRegion by remember { mutableStateOf<String?>(null) }

    val visibleDistricts = remember(districts, selectedRegion) {
        if (selectedRegion == null) districts
        else districts.filter { it.region == selectedRegion }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kerala · 14 Districts", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IdamKeralaMapCanvas(
                    spots = publishedSpots,
                    districts = visibleDistricts,
                    selectedSpotId = null,
                    selectedDistrict = null,
                    onDistrictTapped = { d -> onDistrictClick(d.name) },
                    modifier = Modifier.fillMaxWidth().height(210.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "All (14)", "North" to "North", "Central" to "Central", "South" to "South").forEach { (reg, label) ->
                        FilterChip(
                            selected = selectedRegion == reg,
                            onClick = { selectedRegion = reg },
                            label = { Text(label) }
                        )
                    }
                }
            }
            items(visibleDistricts, key = { it.name }) { district ->
                val districtSpots = publishedSpots.filter { it.district.equals(district.name, ignoreCase = true) }
                val gemCount = districtSpots.count { it.isHiddenGem }
                Card(
                    onClick = { onDistrictClick(district.name) },
                    modifier = Modifier.fillMaxWidth().testTag("overview_district_${district.name}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == "ml") "${district.mlName} (${district.name})" else district.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = "${districtSpots.size} verified · $gemCount gems",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = if (lang == "ml") district.taglineMl else district.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Highlights: ${district.highlights.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistrictDetailScreen(
    districtName: String,
    districts: List<DistrictInfo>,
    publishedSpots: List<Destination>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    onBack: () -> Unit,
    onOpenMapForDistrict: (String) -> Unit,
    onSelectDefaultDistrict: (String) -> Unit,
    onSpotClick: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    val lang = LocalLanguageCode.current
    val strings = LocalAppStrings.current
    val district = districts.firstOrNull { it.name.equals(districtName, ignoreCase = true) }
        ?: KeralaDistrictCatalog.districtByName(districtName)
    val districtSpots = remember(publishedSpots, districtName) {
        publishedSpots.filter { it.district.equals(districtName, ignoreCase = true) }
    }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val visibleSpots = remember(districtSpots, selectedCategory) {
        if (selectedCategory == null) districtSpots
        else districtSpots.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }
    val idamViews = districtSpots.sumOf { it.idamViewCount }
    val idamSaves = districtSpots.sumOf { it.idamSaveCount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (lang == "ml" && district != null) district.mlName else districtName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onOpenMapForDistrict(districtName) }) {
                        Icon(Icons.Filled.Map, contentDescription = "Open District on Map")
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
            if (district != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${district.region} Kerala · ${district.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (lang == "ml") district.taglineMl else district.tagline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onOpenMapForDistrict(district.name) }) {
                                    Text("View on Map")
                                }
                                OutlinedButton(onClick = { onSelectDefaultDistrict(district.name) }) {
                                    Text("Set Home District")
                                }
                            }
                        }
                    }
                }

                // Strict Separation: Official Kerala Tourism Statistics vs IDAM Early Data
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("District Tourism Intelligence", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (district.officialVisitorCount != null) {
                                    "Official Kerala Tourism Stats (${district.officialStatsPeriod ?: "Reported"}): ${district.officialVisitorCount} visitors · Source: ${district.officialStatsSource ?: "Kerala Tourism"}"
                                } else {
                                    "Official Kerala Tourism Stats: ${strings.visitorDataUnavailable} (dataset pending verified government import)"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "IDAM Analytics (${strings.earlyDataLabel}): ${districtSpots.size} mapped places · $idamViews in-app views · $idamSaves saves",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            item {
                val categories = districtSpots.map { it.category }.distinct()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${districtSpots.size})") }
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(KeralaDistrictCatalog.translateCategory(cat, lang)) }
                        )
                    }
                }
            }

            items(visibleSpots, key = { it.id }) { spot ->
                DestinationCard(
                    spot = spot,
                    isSaved = savedSpotIds.contains(spot.id),
                    userLocation = userLocation,
                    onClick = { onSpotClick(spot) },
                    onToggleSave = { onToggleSave(spot) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

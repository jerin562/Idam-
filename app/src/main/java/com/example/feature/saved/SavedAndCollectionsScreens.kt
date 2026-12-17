package com.example.feature.saved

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.core.design.LocalAppStrings
import com.example.core.location.UserCoordinates
import com.example.data.repository.CollectionItemModel
import com.example.domain.models.Destination

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedDestinationsScreen(
    allPublishedSpots: List<Destination>,
    savedSpotIds: Set<String>,
    recentlyViewedSpots: List<Destination>,
    collectionsCount: Int,
    tripsCount: Int,
    userLocation: UserCoordinates?,
    onOpenCollections: () -> Unit,
    onOpenTrips: () -> Unit,
    onOpenExplore: () -> Unit,
    onSpotClick: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    val strings = LocalAppStrings.current
    val savedSpots = remember(allPublishedSpots, savedSpotIds) {
        allPublishedSpots.filter { savedSpotIds.contains(it.id) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.navSaved, fontWeight = FontWeight.Bold) }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        onClick = onOpenCollections,
                        modifier = Modifier.weight(1f).testTag("saved_collections_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Collections", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$collectionsCount lists", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Card(
                        onClick = onOpenTrips,
                        modifier = Modifier.weight(1f).testTag("saved_trips_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Luggage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(strings.tripPlannerTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$tripsCount trips", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Text("Saved Places (${savedSpots.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (savedSpots.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No saved places yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Tap the bookmark icon on any Kerala destination to save it here for offline viewing or cloud sync.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onOpenExplore) { Text("Explore Kerala") }
                        }
                    }
                }
            } else {
                items(savedSpots, key = { it.id }) { spot ->
                    DestinationCard(
                        spot = spot,
                        isSaved = true,
                        userLocation = userLocation,
                        onClick = { onSpotClick(spot) },
                        onToggleSave = { onToggleSave(spot) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (recentlyViewedSpots.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Recently Viewed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(recentlyViewedSpots.take(6), key = { "recent_${it.id}" }) { spot ->
                    DestinationCard(
                        spot = spot,
                        isSaved = savedSpotIds.contains(spot.id),
                        userLocation = userLocation,
                        onClick = { onSpotClick(spot) },
                        onToggleSave = { onToggleSave(spot) },
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreen(
    collections: List<CollectionItemModel>,
    onBack: () -> Unit,
    onCreateCollection: () -> Unit,
    onOpenCollection: (String) -> Unit,
    onDeleteCollection: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Collections", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateCollection, modifier = Modifier.testTag("create_collection_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Create Collection")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (collections.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No collections yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Group waterfalls, beaches, or weekend routes into custom lists.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onCreateCollection) { Text("Create First Collection") }
                        }
                    }
                }
            }
            items(collections, key = { it.id }) { col ->
                Card(
                    onClick = { onOpenCollection(col.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(col.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${col.spotIds.size} places · ${col.visibility}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteCollection(col.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete collection")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCollectionScreen(
    existing: CollectionItemModel?,
    onBack: () -> Unit,
    onSave: (id: String?, title: String, description: String?, spotIds: List<String>, visibility: String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var visibility by remember { mutableStateOf(existing?.visibility ?: "PRIVATE") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New Collection" else "Edit Collection") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Collection Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("collection_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = visibility == "PRIVATE", onClick = { visibility = "PRIVATE" }, label = { Text("Private") })
                FilterChip(selected = visibility == "PUBLIC", onClick = { visibility = "PUBLIC" }, label = { Text("Public") })
            }
            Button(
                onClick = {
                    onSave(existing?.id, title, description.takeIf { it.isNotBlank() }, existing?.spotIds ?: emptyList(), visibility)
                    onBack()
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_collection_btn")
            ) {
                Text("Save Collection")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    collection: CollectionItemModel?,
    allSpots: List<Destination>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSpotClick: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    val spots = remember(collection, allSpots) {
        val ids = collection?.spotIds?.toSet() ?: emptySet()
        allSpots.filter { ids.contains(it.id) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(collection?.title ?: "Collection") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (collection != null) {
                        OutlinedButton(onClick = onEdit, modifier = Modifier.padding(end = 8.dp)) { Text("Edit") }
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
            if (!collection?.description.isNullOrBlank()) {
                item { Text(collection!!.description!!, style = MaterialTheme.typography.bodyMedium) }
            }
            if (spots.isEmpty()) {
                item {
                    Text("No destinations added to this collection yet. Open any destination and tap Add to Collection.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(spots, key = { it.id }) { spot ->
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

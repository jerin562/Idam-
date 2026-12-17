package com.example.feature.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.ExternalMapsHelper
import com.example.core.design.LocalAppStrings
import com.example.data.repository.TripPlanModel
import com.example.domain.models.Destination

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripPlannerScreen(
    trips: List<TripPlanModel>,
    onBack: () -> Unit,
    onCreateTrip: (title: String, startDate: String?, endDate: String?, notes: String?) -> Unit,
    onOpenTrip: (String) -> Unit,
    onDeleteTrip: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.tripPlannerTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("create_trip_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "New Trip")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (trips.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Plan Your Kerala Route", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Create multi-stop itineraries across Wayanad, Idukki, Alappuzha, or coastal Kerala.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { showCreateDialog = true }) { Text("Create Trip Plan") }
                        }
                    }
                }
            }
            items(trips, key = { it.id }) { trip ->
                Card(
                    onClick = { onOpenTrip(trip.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(trip.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val dateRange = listOfNotNull(trip.startDate, trip.endDate).joinToString(" → ")
                            Text(
                                text = "${trip.spotIds.size} stops" + if (dateRange.isNotBlank()) " · $dateRange" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteTrip(trip.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete trip")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var startDate by remember { mutableStateOf("") }
        var endDate by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Trip Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Trip Title *") }, singleLine = true, modifier = Modifier.testTag("trip_title_input"))
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date (e.g. 2026-12-18)") }, singleLine = true)
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date (e.g. 2026-12-21)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Trip Notes") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTrip(title, startDate.takeIf { it.isNotBlank() }, endDate.takeIf { it.isNotBlank() }, notes.takeIf { it.isNotBlank() })
                        showCreateDialog = false
                    },
                    enabled = title.trim().isNotEmpty(),
                    modifier = Modifier.testTag("save_trip_btn")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailsScreen(
    trip: TripPlanModel?,
    allSpots: List<Destination>,
    onBack: () -> Unit,
    onUpdateTrip: (TripPlanModel) -> Unit,
    onSpotClick: (Destination) -> Unit
) {
    val context = LocalContext.current
    var showAddStopDialog by remember { mutableStateOf(false) }

    val stops = remember(trip, allSpots) {
        val byId = allSpots.associateBy { it.id }
        trip?.spotIds?.mapNotNull { byId[it] } ?: emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(trip?.title ?: "Trip Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (trip != null) {
                FloatingActionButton(onClick = { showAddStopDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Stop")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (trip != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(trip.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            val dates = listOfNotNull(trip.startDate, trip.endDate).joinToString(" → ")
                            if (dates.isNotBlank()) Text(dates, style = MaterialTheme.typography.labelLarge)
                            if (!trip.notes.isNullOrBlank()) Text(trip.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (stops.isEmpty()) {
                item {
                    Text("No stops added yet. Tap + to add Kerala destinations to this trip.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            itemsIndexed(stops, key = { idx, s -> "${idx}_${s.id}" }) { index, spot ->
                Card(
                    onClick = { onSpotClick(spot) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stop ${index + 1} · ${spot.district}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(spot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(spot.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row {
                            if (spot.latitude != null && spot.longitude != null) {
                                IconButton(onClick = { ExternalMapsHelper.openDirections(context, spot.latitude, spot.longitude, spot.name) }) {
                                    Icon(Icons.Filled.Directions, contentDescription = "Directions")
                                }
                            }
                            if (trip != null) {
                                IconButton(onClick = {
                                    onUpdateTrip(trip.copy(spotIds = trip.spotIds.filterNot { it == spot.id }))
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove stop")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStopDialog && trip != null) {
        var search by remember { mutableStateOf("") }
        val candidates = remember(allSpots, search, trip.spotIds) {
            allSpots.filter {
                !trip.spotIds.contains(it.id) &&
                    (search.isBlank() || it.name.contains(search, true) || it.district.contains(search, true))
            }.take(12)
        }
        AlertDialog(
            onDismissRequest = { showAddStopDialog = false },
            title = { Text("Add Destination Stop") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Filter by name or district") }, singleLine = true)
                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        items(candidates, key = { it.id }) { spot ->
                            OutlinedButton(
                                onClick = {
                                    onUpdateTrip(trip.copy(spotIds = trip.spotIds + spot.id))
                                    showAddStopDialog = false
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            ) {
                                Text("${spot.name} (${spot.district})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddStopDialog = false }) { Text("Close") }
            }
        )
    }
}

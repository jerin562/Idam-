package com.example.feature.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.DestinationCard
import com.example.core.design.LocalAppStrings
import com.example.core.design.LocalLanguageCode
import com.example.core.location.UserCoordinates
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.DestinationFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    publishedSpots: List<Destination>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    initialDistrict: String? = null,
    initialCategory: String? = null,
    initialMood: String? = null,
    initialHiddenGemsOnly: Boolean = false,
    filterFn: (List<Destination>, DestinationFilter) -> List<Destination>,
    onOpenSearch: () -> Unit,
    onOpenAiDiscovery: () -> Unit,
    onOpenSpotDetail: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    val lang = LocalLanguageCode.current
    val strings = LocalAppStrings.current
    var filter by remember(initialDistrict, initialCategory, initialMood, initialHiddenGemsOnly) {
        mutableStateOf(
            DestinationFilter(
                district = initialDistrict,
                category = initialCategory,
                mood = initialMood,
                hiddenGemsOnly = initialHiddenGemsOnly
            )
        )
    }
    var showFilterSheet by remember { mutableStateOf(false) }

    val filtered = remember(publishedSpots, filter) {
        filterFn(publishedSpots, filter)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.navExplore, fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = onOpenAiDiscovery, modifier = Modifier.testTag("explore_ai_btn")) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Discovery Assistant")
                }
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("explore_search_btn")) {
                    Icon(Icons.Filled.Search, contentDescription = "Search")
                }
                IconButton(onClick = { showFilterSheet = true }, modifier = Modifier.testTag("explore_filter_btn")) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Filters")
                }
            }
        )

        // Category & Quick Filters Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filter.hiddenGemsOnly,
                    onClick = { filter = filter.copy(hiddenGemsOnly = !filter.hiddenGemsOnly) },
                    label = { Text(if (lang == "ml") "രഹസ്യ ഇടങ്ങൾ" else "Hidden Gems") },
                    modifier = Modifier.testTag("filter_hidden_gems_chip")
                )
            }
            items(KeralaDistrictCatalog.categories) { cat ->
                val active = filter.category.equals(cat, ignoreCase = true)
                FilterChip(
                    selected = active,
                    onClick = { filter = filter.copy(category = if (active) null else cat) },
                    label = { Text(KeralaDistrictCatalog.translateCategory(cat, lang)) },
                    modifier = Modifier.testTag("explore_cat_$cat")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filtered.size} destinations" + (filter.district?.let { " in $it" } ?: ""),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (filter != DestinationFilter()) {
                TextButton(onClick = { filter = DestinationFilter() }) {
                    Text("Reset filters")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filtered, key = { it.id }) { spot ->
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

    if (showFilterSheet) {
        FiltersBottomSheet(
            currentFilter = filter,
            onApply = { updated ->
                filter = updated
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltersBottomSheet(
    currentFilter: DestinationFilter,
    onApply: (DestinationFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var district by remember { mutableStateOf(currentFilter.district) }
    var category by remember { mutableStateOf(currentFilter.category) }
    var region by remember { mutableStateOf(currentFilter.region) }
    var hiddenGems by remember { mutableStateOf(currentFilter.hiddenGemsOnly) }
    var verifiedCoordsOnly by remember { mutableStateOf(currentFilter.verifiedCoordsOnly) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Filter Destinations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text("Region", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("North", "Central", "South").forEach { r ->
                    val selected = region == r
                    FilterChip(
                        selected = selected,
                        onClick = { region = if (selected) null else r },
                        label = { Text(r) }
                    )
                }
            }

            Text("District", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KeralaDistrictCatalog.districts.forEach { d ->
                    val selected = district.equals(d.name, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { district = if (selected) null else d.name },
                        label = { Text(d.name) }
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KeralaDistrictCatalog.categories.forEach { cat ->
                    val selected = category.equals(cat, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { category = if (selected) null else cat },
                        label = { Text(cat) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hidden Gems only")
                Switch(checked = hiddenGems, onCheckedChange = { hiddenGems = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verified Coordinates only")
                Switch(checked = verifiedCoordsOnly, onCheckedChange = { verifiedCoordsOnly = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onApply(DestinationFilter()) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear All")
                }
                Button(
                    onClick = {
                        onApply(
                            currentFilter.copy(
                                district = district,
                                category = category,
                                region = region,
                                hiddenGemsOnly = hiddenGems,
                                verifiedCoordsOnly = verifiedCoordsOnly
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("apply_filters_btn")
                ) {
                    Text("Apply Filters")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialQuery: String,
    searchHistory: List<String>,
    publishedSpots: List<Destination>,
    onBack: () -> Unit,
    onExecuteSearch: (DestinationFilter) -> Unit,
    onClearHistory: () -> Unit,
    onSpotClick: (Destination) -> Unit,
    onSelectDistrict: ((String) -> Unit)? = null,
    onOpenPlaceOnMap: ((String) -> Unit)? = null
) {
    var query by remember { mutableStateOf(initialQuery) }
    var suggestions by remember { mutableStateOf<List<com.example.domain.models.SearchSuggestion>>(emptyList()) }
    var isLoadingRemote by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(query, publishedSpots) {
        if (query.isBlank()) {
            suggestions = emptyList()
            isLoadingRemote = false
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(350L)
        val local = com.example.core.maps.SmartSearchEngine.buildLocalSuggestions(query, publishedSpots)
        suggestions = local
        if (com.example.core.maps.GooglePlacesService.hasValidMapsApiKey() && query.trim().length >= 2) {
            isLoadingRemote = true
            val remote = com.example.core.maps.GooglePlacesService.autocomplete(query)
            val localTitles = local.map { it.title.lowercase() }.toSet()
            suggestions = (local + remote.filterNot { it.title.lowercase() in localTitles }).take(10)
            isLoadingRemote = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search Kerala") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search places, districts or hidden gems...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("search_input_field")
            )

            Button(
                onClick = {
                    val parsed = com.example.core.maps.SmartSearchEngine.parseNaturalQuery(query, publishedSpots)
                    val filter = if (parsed.district != null || parsed.category != null || parsed.hiddenGemsOnly || parsed.nearLat != null) {
                        com.example.core.maps.SmartSearchEngine.toDestinationFilter(parsed)
                    } else {
                        DestinationFilter(query = query)
                    }
                    onExecuteSearch(filter)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("search_submit_btn")
            ) {
                Text("Search Destinations")
            }

            if (isLoadingRemote) {
                androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (suggestions.isNotEmpty()) {
                Text("Matches (IDAM & Google Places)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions, key = { it.id }) { item ->
                        Surface(
                            onClick = {
                                when (item.source) {
                                    com.example.domain.models.SearchSuggestionSource.IDAM_CURATED ->
                                        item.destination?.let(onSpotClick)
                                    com.example.domain.models.SearchSuggestionSource.KERALA_DISTRICT ->
                                        item.districtName?.let { d ->
                                            if (onSelectDistrict != null) onSelectDistrict(d)
                                            else onExecuteSearch(DestinationFilter(district = d))
                                        }
                                    com.example.domain.models.SearchSuggestionSource.IDAM_CATEGORY ->
                                        item.categoryName?.let { c -> onExecuteSearch(DestinationFilter(category = c)) }
                                    com.example.domain.models.SearchSuggestionSource.GOOGLE_PLACES ->
                                        onOpenPlaceOnMap?.invoke(item.title)
                                            ?: onExecuteSearch(DestinationFilter(query = item.title))
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    color = if (item.source == com.example.domain.models.SearchSuggestionSource.GOOGLE_PLACES)
                                        MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = when (item.source) {
                                            com.example.domain.models.SearchSuggestionSource.GOOGLE_PLACES -> "Google Places"
                                            com.example.domain.models.SearchSuggestionSource.IDAM_CURATED -> "IDAM"
                                            com.example.domain.models.SearchSuggestionSource.KERALA_DISTRICT -> "District"
                                            com.example.domain.models.SearchSuggestionSource.IDAM_CATEGORY -> "Category"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text("Try Natural Discovery Queries", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.core.maps.SmartSearchEngine.emptyStateDiscoveryPrompts.forEach { prompt ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val parsed = com.example.core.maps.SmartSearchEngine.parseNaturalQuery(prompt, publishedSpots)
                                onExecuteSearch(com.example.core.maps.SmartSearchEngine.toDestinationFilter(parsed))
                            },
                            label = { Text(prompt) }
                        )
                    }
                }
                if (searchHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onClearHistory) { Text("Clear") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        searchHistory.forEach { item ->
                            FilterChip(
                                selected = false,
                                onClick = { onExecuteSearch(DestinationFilter(query = item)) },
                                leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) },
                                label = { Text(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchResultsScreen(
    filter: DestinationFilter,
    results: List<Destination>,
    savedSpotIds: Set<String>,
    userLocation: UserCoordinates?,
    onBack: () -> Unit,
    onEditSearch: () -> Unit,
    onSpotClick: (Destination) -> Unit,
    onToggleSave: (Destination) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(filter.query.ifBlank { "Filtered Results" }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEditSearch) {
                        Icon(Icons.Filled.Search, contentDescription = "Edit search")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (results.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No destinations matched your search", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Try broadening your keywords or checking another Kerala district.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onEditSearch) { Text("Adjust Search") }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("${results.size} places found", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(results, key = { it.id }) { spot ->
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
}

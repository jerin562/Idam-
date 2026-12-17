package com.example.feature.submissions

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.design.GoogleSignInButton
import com.example.core.design.IdamKeralaMapCanvas
import com.example.core.firebase.AuthUser
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.DistrictInfo
import com.example.domain.models.FsSubmission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDestinationScreen(
    authUser: AuthUser?,
    districts: List<DistrictInfo>,
    userLocation: UserCoordinates?,
    onBack: () -> Unit,
    onRequestLocation: () -> Unit,
    onSignInSuccess: () -> Unit,
    onError: (String) -> Unit,
    onSubmit: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("Idukki") }
    var category by remember { mutableStateOf("Hills") }
    var description by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var accessNotes by remember { mutableStateOf("") }
    var sourceLink by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("9.8494") }
    var lngText by remember { mutableStateOf("76.9683") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var expandedDistrict by remember { mutableStateOf(false) }
    var expandedCategory by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedPhotoUri = uri }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            onRequestLocation()
        }
    }

    val currentLat = latText.toDoubleOrNull()
    val currentLng = lngText.toDoubleOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add a Kerala Destination", fontWeight = FontWeight.Bold) },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (authUser == null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Sign in to Contribute Places", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("New places go through IDAM verification before appearing on the public map. Sign in with Google to submit.", style = MaterialTheme.typography.bodySmall)
                        GoogleSignInButton(onAuthSuccess = onSignInSuccess, onAuthError = onError, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Place Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("submit_spot_name")
            )

            ExposedDropdownMenuBox(expanded = expandedDistrict, onExpandedChange = { expandedDistrict = !expandedDistrict }) {
                OutlinedTextField(
                    value = district,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("District *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDistrict) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expandedDistrict, onDismissRequest = { expandedDistrict = false }) {
                    KeralaDistrictCatalog.districts.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d.name) },
                            onClick = {
                                district = d.name
                                latText = "%.5f".format(d.latitude)
                                lngText = "%.5f".format(d.longitude)
                                expandedDistrict = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = expandedCategory, onExpandedChange = { expandedCategory = !expandedCategory }) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategory) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expandedCategory, onDismissRequest = { expandedCategory = false }) {
                    KeralaDistrictCatalog.categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                expandedCategory = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Why is this place special? (min 10 chars) *") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("submit_spot_description")
            )

            // Zero-permission Android Photo Picker
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().testTag("submit_pick_photo_btn")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (selectedPhotoUri != null) "Change Selected Photo" else "Attach Photo (Photo Picker)")
            }

            selectedPhotoUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Selected destination preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(MaterialTheme.shapes.medium)
                )
            }

            // Pin-Drop Map + Coordinates
            Text("Pin Exact Coordinates (Tap Map or Enter Lat/Lng)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            IdamKeralaMapCanvas(
                spots = emptyList(),
                districts = districts,
                selectedSpotId = null,
                selectedDistrict = district,
                pinDropMode = true,
                droppedPinLatLng = if (currentLat != null && currentLng != null) currentLat to currentLng else null,
                onPinDropped = { lat, lng ->
                    latText = "%.5f".format(lat)
                    lngText = "%.5f".format(lng)
                },
                modifier = Modifier.fillMaxWidth().height(180.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("Latitude") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it },
                    label = { Text("Longitude") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = {
                    if (userLocation != null) {
                        latText = "%.5f".format(userLocation.latitude)
                        lngText = "%.5f".format(userLocation.longitude)
                    } else if (LocationHelper.hasLocationPermission(context)) {
                        onRequestLocation()
                    } else {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (userLocation != null) "Fill Current GPS Location" else "Request Current GPS Location")
            }

            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("Landmark / Nearest Town (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = accessNotes,
                onValueChange = { accessNotes = it },
                label = { Text("Access / Road / Trail Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sourceLink,
                onValueChange = { sourceLink = it },
                label = { Text("Google Maps or Reference Link (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val lat = currentLat ?: return@Button
                    val lng = currentLng ?: return@Button
                    submitting = true
                    onSubmit(
                        name,
                        district,
                        category,
                        description,
                        locationLabel.takeIf { it.isNotBlank() },
                        lat,
                        lng,
                        sourceLink.takeIf { it.isNotBlank() },
                        accessNotes.takeIf { it.isNotBlank() }
                    ) { ok ->
                        submitting = false
                        if (ok) onBack()
                    }
                },
                enabled = authUser != null && !submitting && name.trim().length >= 2 && description.trim().length >= 10 && currentLat != null && currentLng != null,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_destination_btn")
            ) {
                Text("Submit for Verification")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmissionStatusScreen(
    authUser: AuthUser?,
    submissions: List<FsSubmission>,
    onBack: () -> Unit,
    onAddDestination: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Submissions", fontWeight = FontWeight.Bold) },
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
            if (authUser == null) {
                item {
                    Text("Sign in with Google to track your submitted destinations.", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (submissions.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No submissions yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Know a waterfall, quiet viewpoint, or heritage site in Kerala? Submit it for verification.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onAddDestination) { Text("Add a Destination") }
                        }
                    }
                }
            }
            items(submissions, key = { it.id }) { sub ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                                Text(sub.status.replace("_", " "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text("${sub.district} · ${sub.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!sub.moderatorFeedback.isNullOrBlank()) {
                            Text("Moderator note: ${sub.moderatorFeedback}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

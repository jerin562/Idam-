package com.example.feature.profile

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.design.GoogleSignInButton
import com.example.core.design.LocalAppStrings
import com.example.core.design.ThemeMode
import com.example.core.firebase.AuthManager
import com.example.core.firebase.AuthUser
import com.example.data.datastore.AppPreferences
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.FsUserProfile
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    authUser: AuthUser?,
    userProfile: FsUserProfile?,
    preferences: AppPreferences,
    savedCount: Int,
    collectionsCount: Int,
    tripsCount: Int,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSubmissions: () -> Unit,
    onAddDestination: () -> Unit,
    onOpenTrips: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenAiDiscovery: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminModeration: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.navProfile, fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_btn")) {
                    Icon(Icons.Filled.Settings, contentDescription = strings.settingsTitle)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (authUser == null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.padding(14.dp))
                                }
                                Column {
                                    Text("Guest Explorer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Sign in with Google to sync trips, post reviews & contribute spots.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            GoogleSignInButton(
                                label = strings.signInWithGoogle,
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = onAuthError,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                    if (!authUser.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = authUser.photoUrl,
                                            contentDescription = authUser.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(56.dp).clip(CircleShape)
                                        )
                                    } else {
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(56.dp)) {
                                            Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.padding(14.dp))
                                        }
                                    }
                                    Column {
                                        Text(userProfile?.displayName ?: authUser.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(authUser.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (!userProfile?.bio.isNullOrBlank()) {
                                            Text(userProfile!!.bio!!, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_btn")) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Profile")
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            StatChip("$savedCount", "Saved")
                            StatChip("$collectionsCount", "Collections")
                            StatChip("$tripsCount", "Trips")
                        }
                    }
                }
            }

            if (authUser?.isBootstrappedAdmin == true) {
                item {
                    ProfileMenuCard(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = strings.adminModerationTitle,
                        subtitle = "Verify research leads, review submissions & update official stats",
                        onClick = onOpenAdminModeration,
                        highlight = true,
                        testTag = "profile_admin_moderation_btn"
                    )
                }
            }

            item {
                ProfileMenuCard(Icons.Filled.AutoAwesome, strings.aiAssistantTitle, strings.aiAssistantSubtitle, onOpenAiDiscovery, testTag = "profile_ai_btn")
            }
            item {
                ProfileMenuCard(Icons.Filled.Luggage, strings.tripPlannerTitle, "Build and organize multi-stop Kerala routes", onOpenTrips, testTag = "profile_trips_btn")
            }
            item {
                ProfileMenuCard(Icons.Filled.AddLocationAlt, strings.addSpotTitle, "Submit a verified destination or hidden gem", onAddDestination, testTag = "profile_add_spot_btn")
            }
            item {
                ProfileMenuCard(Icons.Filled.FactCheck, "Submission Status", "Track verification progress on your submitted spots", onOpenSubmissions, testTag = "profile_submissions_btn")
            }
            item {
                ProfileMenuCard(Icons.Filled.Forum, strings.communityExperiences, "Read traveler tips & stories across 14 districts", onOpenCommunity, testTag = "profile_community_btn")
            }
            item {
                ProfileMenuCard(Icons.Filled.Notifications, "Notifications", "Updates on submissions & community replies", onOpenNotifications, testTag = "profile_notifications_btn")
            }
            item {
                ProfileMenuCard(Icons.Filled.Settings, strings.settingsTitle, "Language (${preferences.languageCode.uppercase()}), Theme (${preferences.themeMode.name})", onOpenSettings, testTag = "profile_settings_card")
            }

            if (authUser != null) {
                item {
                    OutlinedButton(
                        onClick = {
                            scope.launch { AuthManager.signOut(context) }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    highlight: Boolean = false,
    testTag: String
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    authUser: AuthUser?,
    userProfile: FsUserProfile?,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onSave: (displayName: String, bio: String?, interests: List<String>, notificationsEnabled: Boolean, onDone: (Boolean) -> Unit) -> Unit
) {
    var displayName by remember(userProfile, authUser) {
        mutableStateOf(userProfile?.displayName ?: authUser?.displayName ?: "Traveler")
    }
    var bio by remember(userProfile) { mutableStateOf(userProfile?.bio ?: "") }
    var interests by remember(userProfile, preferences) {
        mutableStateOf((userProfile?.travelInterests?.takeIf { it.isNotEmpty() } ?: preferences.travelInterests.toList()).toSet())
    }
    var notificationsEnabled by remember(userProfile, preferences) {
        mutableStateOf(userProfile?.notificationsEnabled ?: preferences.notificationsEnabled)
    }
    var saving by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Profile") },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio (optional)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Travel Interests", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KeralaDistrictCatalog.moods.forEach { mood ->
                    val selected = interests.contains(mood.id)
                    FilterChip(
                        selected = selected,
                        onClick = { interests = if (selected) interests - mood.id else interests + mood.id },
                        label = { Text(mood.labelEn) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications Enabled")
                Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
            }
            Button(
                onClick = {
                    saving = true
                    onSave(displayName, bio.takeIf { it.isNotBlank() }, interests.toList(), notificationsEnabled) { ok ->
                        saving = false
                        if (ok) onBack()
                    }
                },
                enabled = !saving && displayName.trim().isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Profile")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenTheme: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle, fontWeight = FontWeight.Bold) },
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
            ProfileMenuCard(
                icon = Icons.Filled.Language,
                title = strings.languageTitle,
                subtitle = if (preferences.languageCode == "ml") "മലയാളം (Malayalam)" else "English",
                onClick = onOpenLanguage,
                testTag = "settings_language_btn"
            )
            ProfileMenuCard(
                icon = Icons.Filled.Brightness6,
                title = strings.themeTitle,
                subtitle = preferences.themeMode.name,
                onClick = onOpenTheme,
                testTag = "settings_theme_btn"
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Notifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Submission reviews & replies", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = onToggleNotifications
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
    currentLanguage: String,
    onBack: () -> Unit,
    onSelectLanguage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.languageTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("en" to "English", "ml" to "മലയാളം (Malayalam)").forEach { (code, label) ->
                val selected = currentLanguage == code
                Card(
                    onClick = { onSelectLanguage(code) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSelectionScreen(
    currentTheme: ThemeMode,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit
) {
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.themeTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                ThemeMode.SYSTEM to "Follow System",
                ThemeMode.LIGHT to "Light (Warm Off-White & Forest Green)",
                ThemeMode.DARK to "Dark (Forest Night)"
            ).forEach { (mode, label) ->
                val selected = currentTheme == mode
                Card(
                    onClick = { onSelectTheme(mode) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected")
                    }
                }
            }
        }
    }
}

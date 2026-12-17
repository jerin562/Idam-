package com.example.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.GoogleSignInButton
import com.example.core.design.IdamForestGreen
import com.example.core.design.IdamLogoBadge
import com.example.core.design.IdamWarmOffWhite
import com.example.core.design.IdamWarmOrange
import com.example.data.local.KeralaDistrictCatalog
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onNavigateNext: (Boolean) -> Unit
) {
    LaunchedEffect(onboardingCompleted) {
        delay(900L)
        onNavigateNext(onboardingCompleted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(IdamForestGreen, Color(0xFF0E261F))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = IdamWarmOffWhite,
                shadowElevation = 8.dp,
                modifier = Modifier.size(112.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_idam_logo),
                        contentDescription = "IDAM Logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(
                text = "IDAM",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "ഇടം — Every place has a story.",
                style = MaterialTheme.typography.titleMedium,
                color = IdamWarmOrange,
                textAlign = TextAlign.Center
            )
            Text(
                text = "KERALA · 14 DISTRICTS",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialLanguage: String,
    onCompleteGuest: (String, Set<String>) -> Unit,
    onSignedIn: (String, Set<String>) -> Unit,
    onError: (String) -> Unit
) {
    var selectedLang by remember { mutableStateOf(initialLanguage) }
    var selectedInterests by remember { mutableStateOf(setOf("Hidden Gems", "Waterfalls", "Hills")) }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kerala_hero),
                        contentDescription = "Misty Kerala Hills",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        IdamLogoBadge(size = 48.dp)
                        Column {
                            Text(
                                text = "Welcome to IDAM",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Every place has a story · 14 Kerala Districts",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Step 1: Optional Language choice
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Preferred Language", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = selectedLang == "en",
                                onClick = { selectedLang = "en" },
                                label = { Text("English") },
                                leadingIcon = if (selectedLang == "en") {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("onboarding_lang_en")
                            )
                            FilterChip(
                                selected = selectedLang == "ml",
                                onClick = { selectedLang = "ml" },
                                label = { Text("മലയാളം (Malayalam)") },
                                leadingIcon = if (selectedLang == "ml") {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("onboarding_lang_ml")
                            )
                        }
                    }
                }

                // Step 2: Travel Moods
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("What draws you outdoors?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KeralaDistrictCatalog.moods.forEach { mood ->
                                val selected = selectedInterests.contains(mood.id)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedInterests = if (selected) {
                                            selectedInterests - mood.id
                                        } else {
                                            selectedInterests + mood.id
                                        }
                                    },
                                    label = { Text(if (selectedLang == "ml") mood.labelMl else mood.labelEn) },
                                    modifier = Modifier.testTag("onboarding_mood_${mood.id}")
                                )
                            }
                        }
                    }
                }

                // Step 3: Sign in or Browse as Guest
                GoogleSignInButton(
                    label = if (selectedLang == "ml") "ഗൂഗിൾ വഴി തുടരുക" else "Sign in with Google",
                    onAuthSuccess = { onSignedIn(selectedLang, selectedInterests) },
                    onAuthError = onError,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { onCompleteGuest(selectedLang, selectedInterests) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_guest_button")
                ) {
                    Text(if (selectedLang == "ml") "അതിഥിയായി തുടരുക" else "Continue as Guest")
                }

                TextButton(
                    onClick = { onCompleteGuest(selectedLang, selectedInterests) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Skip for now")
                }
            }
        }
    }
}

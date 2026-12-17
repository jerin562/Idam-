package com.example.feature.community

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.GoogleSignInButton
import com.example.core.design.IdamWarmOrange
import com.example.core.firebase.AuthUser
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.FsCommunityPost
import com.example.domain.models.FsQuestion
import com.example.domain.models.UiState
import com.example.feature.destinations.DestinationDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewsScreen(
    spot: Destination,
    authUser: AuthUser?,
    viewModel: DestinationDetailViewModel,
    onBack: () -> Unit,
    onSignInSuccess: () -> Unit,
    onError: (String) -> Unit,
    onReportReview: (String) -> Unit
) {
    val state by viewModel.reviewsState.collectAsStateWithLifecycle()
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }
    var visitDate by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reviews · ${spot.name}") },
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Write a Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (authUser == null) {
                            Text("Sign in with Google to publish a verified traveler review.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            GoogleSignInButton(onAuthSuccess = onSignInSuccess, onAuthError = onError, modifier = Modifier.fillMaxWidth())
                        } else {
                            Row {
                                (1..5).forEach { star ->
                                    IconButton(onClick = { rating = star }) {
                                        Icon(
                                            imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "$star stars",
                                            tint = IdamWarmOrange
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = reviewText,
                                onValueChange = { reviewText = it },
                                label = { Text("Share road conditions, season & experience (min 5 chars)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("review_text_input")
                            )
                            OutlinedTextField(
                                value = visitDate,
                                onValueChange = { visitDate = it },
                                label = { Text("Visit month/year (optional, e.g. Nov 2026)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    submitting = true
                                    viewModel.submitReview(spot.name, rating, reviewText, visitDate.takeIf { it.isNotBlank() }) { ok ->
                                        submitting = false
                                        if (ok) {
                                            reviewText = ""
                                            visitDate = ""
                                        }
                                    }
                                },
                                enabled = !submitting && reviewText.trim().length >= 5,
                                modifier = Modifier.fillMaxWidth().testTag("submit_review_btn")
                            ) {
                                Text("Publish Review")
                            }
                        }
                    }
                }
            }

            when (val current = state) {
                UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(current.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (current.data.isEmpty()) {
                        item {
                            Text(
                                "No IDAM reviews yet for ${spot.name}. Share your honest visit experience above!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(current.data, key = { it.id }) { rev ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rev.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Star, contentDescription = null, tint = IdamWarmOrange, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                                            IconButton(onClick = { onReportReview(rev.id) }) {
                                                Icon(Icons.Filled.Flag, contentDescription = "Report review", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Text(rev.reviewText, style = MaterialTheme.typography.bodyMedium)
                                    if (!rev.visitDate.isNullOrBlank()) {
                                        Text("Visited: ${rev.visitDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionsAnswersScreen(
    spot: Destination,
    authUser: AuthUser?,
    viewModel: DestinationDetailViewModel,
    onBack: () -> Unit,
    onSignInSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val state by viewModel.questionsState.collectAsStateWithLifecycle()
    val answers by viewModel.selectedQuestionAnswers.collectAsStateWithLifecycle()
    var questionText by remember { mutableStateOf("") }
    var activeQuestion by remember { mutableStateOf<FsQuestion?>(null) }
    var answerText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Q&A · ${spot.name}") },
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Ask Travelers or Locals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (authUser == null) {
                            Text("Sign in with Google to ask or answer destination questions.", style = MaterialTheme.typography.bodySmall)
                            GoogleSignInButton(onAuthSuccess = onSignInSuccess, onAuthError = onError, modifier = Modifier.fillMaxWidth())
                        } else {
                            OutlinedTextField(
                                value = questionText,
                                onValueChange = { questionText = it },
                                label = { Text("Ask about bus access, parking, monsoon safety, etc.") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("ask_question_input")
                            )
                            Button(
                                onClick = {
                                    viewModel.askQuestion(spot.name, questionText) { ok ->
                                        if (ok) questionText = ""
                                    }
                                },
                                enabled = questionText.trim().length >= 5,
                                modifier = Modifier.fillMaxWidth().testTag("submit_question_btn")
                            ) {
                                Text("Post Question")
                            }
                        }
                    }
                }
            }

            when (val current = state) {
                UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(current.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (current.data.isEmpty()) {
                        item {
                            Text("No questions yet. Ask the community about visiting ${spot.name}!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(current.data, key = { it.id }) { q ->
                            Card(
                                onClick = {
                                    activeQuestion = q
                                    viewModel.loadAnswers(q.id)
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(q.questionText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Asked by ${q.authorName} · ${q.answerCount} answers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!q.latestAnswer.isNullOrBlank()) {
                                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small) {
                                            Text(
                                                text = "${q.latestAnswerAuthor ?: "Traveler"}: ${q.latestAnswer}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                    Text("Tap to view or add answers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeQuestion?.let { q ->
        AlertDialog(
            onDismissRequest = { activeQuestion = null },
            title = { Text(q.questionText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (answers.isEmpty()) {
                        Text("No answers yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        answers.forEach { ans ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(ans.authorName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(ans.answerText, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (authUser != null) {
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            label = { Text("Your answer") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (authUser != null) {
                    Button(
                        onClick = {
                            viewModel.postAnswer(q.id, answerText) { ok ->
                                if (ok) {
                                    answerText = ""
                                    activeQuestion = null
                                }
                            }
                        },
                        enabled = answerText.trim().length >= 2
                    ) { Text("Post Answer") }
                } else {
                    TextButton(onClick = { activeQuestion = null }) { Text("Close") }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeQuestion = null }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityFeedScreen(
    authUser: AuthUser?,
    posts: List<FsCommunityPost>,
    onBack: () -> Unit,
    onCreatePost: () -> Unit,
    onPostClick: (FsCommunityPost) -> Unit,
    onSignInSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Community Experiences", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (authUser != null) {
                FloatingActionButton(onClick = onCreatePost, modifier = Modifier.testTag("create_post_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Story")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (authUser == null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Join the Kerala Traveler Feed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Sign in with Google to read live community posts and publish your own travel notes.", style = MaterialTheme.typography.bodySmall)
                            GoogleSignInButton(onAuthSuccess = onSignInSuccess, onAuthError = onError, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            } else if (posts.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No community posts yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Be the first explorer to share a hidden waterfall trail, monsoon tip, or Kerala story!", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onCreatePost) { Text("Share Your Story") }
                        }
                    }
                }
            }
            items(posts, key = { it.id }) { post ->
                Card(
                    onClick = { onPostClick(post) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                                Text(post.postType.replace("_", " "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Text(post.district, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(post.body, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                        Text("by ${post.authorName}" + (post.spotName?.let { " · $it" } ?: ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityPostDetailScreen(
    post: FsCommunityPost,
    onBack: () -> Unit,
    onOpenSpot: ((String) -> Unit)?,
    onReportPost: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(post.district) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onReportPost(post.id) }) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report post")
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(post.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("By ${post.authorName} · ${post.postType.replace("_", " ")}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (!post.spotId.isNullOrBlank() && !post.spotName.isNullOrBlank() && onOpenSpot != null) {
                OutlinedButton(onClick = { onOpenSpot(post.spotId) }) {
                    Text("View Spot: ${post.spotName}")
                }
            }
            Text(post.body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCommunityPostScreen(
    spots: List<Destination>,
    preselectedSpotId: String?,
    onBack: () -> Unit,
    onPublish: (district: String, title: String, body: String, postType: String, spotId: String?, spotName: String?, onDone: (Boolean) -> Unit) -> Unit
) {
    val preSpot = spots.firstOrNull { it.id == preselectedSpotId }
    var district by remember { mutableStateOf(preSpot?.district ?: "Idukki") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var postType by remember { mutableStateOf("EXPERIENCE") }
    var expandedDistrict by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Share Kerala Experience") },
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("EXPERIENCE", "TIP", "PHOTO_STORY").forEach { t ->
                    FilterChip(
                        selected = postType == t,
                        onClick = { postType = t },
                        label = { Text(t.replace("_", " ")) }
                    )
                }
            }

            ExposedDropdownMenuBox(expanded = expandedDistrict, onExpandedChange = { expandedDistrict = !expandedDistrict }) {
                OutlinedTextField(
                    value = district,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("District") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDistrict) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = expandedDistrict, onDismissRequest = { expandedDistrict = false }) {
                    KeralaDistrictCatalog.districts.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d.name) },
                            onClick = {
                                district = d.name
                                expandedDistrict = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Headline (min 3 chars)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("post_title_input")
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Your experience or tip (min 10 chars)") },
                minLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("post_body_input")
            )

            Button(
                onClick = {
                    publishing = true
                    onPublish(district, title, body, postType, preSpot?.id, preSpot?.name) { ok ->
                        publishing = false
                        if (ok) onBack()
                    }
                },
                enabled = !publishing && title.trim().length >= 3 && body.trim().length >= 10,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_post_btn")
            ) {
                Text("Publish to Community")
            }
        }
    }
}

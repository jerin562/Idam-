package com.example.feature.moderation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.models.Destination
import com.example.domain.models.DistrictInfo
import com.example.domain.models.FsSubmission
import com.example.domain.models.PublicationStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminModerationScreen(
    viewModel: ModerationViewModel,
    researchLeads: List<Destination>,
    districts: List<DistrictInfo>,
    onBack: () -> Unit,
    onOpenDestinationReview: (String) -> Unit,
    onOpenSubmissionReview: (String) -> Unit
) {
    val submissions by viewModel.submissions.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    var tabIndex by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Moderation Console", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val tabs = listOf("Submissions", "CSV Leads", "Reports", "Stats")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size)
                    ) { Text(label, maxLines = 1) }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        if (submissions.isEmpty()) {
                            item { Text("No community submissions in queue.") }
                        }
                        items(submissions, key = { it.id }) { sub ->
                            Card(
                                onClick = { onOpenSubmissionReview(sub.id) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(sub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${sub.district} · ${sub.category} · ${sub.status}", style = MaterialTheme.typography.bodySmall)
                                    Text("Submitted by ${sub.authorName}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Text(
                                "${researchLeads.size} CSV research leads awaiting coordinates/district verification",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        items(researchLeads.take(60), key = { it.id }) { lead ->
                            Card(
                                onClick = { onOpenDestinationReview(lead.id) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(lead.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${lead.district} · ${lead.category} · ${lead.publicationStatus.name}", style = MaterialTheme.typography.bodySmall)
                                    Text(lead.verificationStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    2 -> {
                        if (reports.isEmpty()) {
                            item { Text("No open content reports.") }
                        }
                        items(reports, key = { it.id }) { report ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${report.targetType}: ${report.targetId}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Reason: ${report.reason} · Status: ${report.status}", style = MaterialTheme.typography.bodySmall)
                                    if (report.status == "OPEN") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { viewModel.resolveReport(report.id, "RESOLVED", "Verified & resolved") }) {
                                                Text("Resolve")
                                            }
                                            OutlinedButton(onClick = { viewModel.resolveReport(report.id, "DISMISSED", "No issue found") }) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (logs.isNotEmpty()) {
                            item { Text("Recent Audit Logs (${logs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                            items(logs.take(10), key = { it.id }) { log ->
                                Text("${log.action} ${log.targetType} (${log.targetId}) — ${log.reason}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    else -> {
                        item {
                            Text("Official Kerala Tourism Statistics Entry (Separate from IDAM Analytics)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(districts, key = { it.name }) { d ->
                            var countInput by remember(d.officialVisitorCount) { mutableStateOf(d.officialVisitorCount?.toString() ?: "") }
                            var periodInput by remember(d.officialStatsPeriod) { mutableStateOf(d.officialStatsPeriod ?: "2025 Annual") }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(d.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = countInput,
                                            onValueChange = { countInput = it },
                                            label = { Text("Official Visitors") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = periodInput,
                                            onValueChange = { periodInput = it },
                                            label = { Text("Period") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Button(onClick = {
                                        viewModel.updateOfficialDistrictStats(
                                            district = d.name,
                                            visitorCount = countInput.toLongOrNull(),
                                            periodLabel = periodInput,
                                            sourceName = "Kerala Tourism Dept"
                                        )
                                    }) { Text("Save Official Stat") }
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
fun AdminDestinationReviewScreen(
    spot: Destination?,
    viewModel: ModerationViewModel,
    onBack: () -> Unit
) {
    if (spot == null) {
        onBack()
        return
    }
    var latText by remember(spot.id) { mutableStateOf(spot.latitude?.toString() ?: "") }
    var lngText by remember(spot.id) { mutableStateOf(spot.longitude?.toString() ?: "") }
    var status by remember(spot.id) { mutableStateOf(spot.publicationStatus) }
    var verificationNote by remember(spot.id) { mutableStateOf(spot.verificationStatus) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review: ${spot.name}") },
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
            Text("${spot.district} · ${spot.category}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(spot.description, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Latitude") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("Longitude") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(
                value = verificationNote,
                onValueChange = { verificationNote = it },
                label = { Text("Verification Label") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PublicationStatus.PUBLISHED, PublicationStatus.VERIFIED, PublicationStatus.RESEARCH_LEAD, PublicationStatus.NEEDS_UPDATE).forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.name) }
                    )
                }
            }
            Button(
                onClick = {
                    viewModel.updateDestinationVerification(
                        spot = spot,
                        newLat = latText.toDoubleOrNull(),
                        newLng = lngText.toDoubleOrNull(),
                        newStatus = status,
                        verificationLabel = verificationNote
                    ) { onBack() }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save & Sync Destination")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSubmissionReviewScreen(
    submission: FsSubmission?,
    viewModel: ModerationViewModel,
    onBack: () -> Unit
) {
    if (submission == null) {
        onBack()
        return
    }
    var feedback by remember(submission.id) { mutableStateOf(submission.moderatorFeedback ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Submission: ${submission.name}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                Text("Status: ${submission.status}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            Text("${submission.district} · ${submission.category}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Coords: ${submission.latitude}, ${submission.longitude}", style = MaterialTheme.typography.bodySmall)
            Text(submission.description, style = MaterialTheme.typography.bodyLarge)
            OutlinedTextField(
                value = feedback,
                onValueChange = { feedback = it },
                label = { Text("Moderator Feedback") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { viewModel.reviewSubmission(submission, "APPROVED", feedback) { onBack() } },
                    modifier = Modifier.weight(1f)
                ) { Text("Approve") }
                OutlinedButton(
                    onClick = { viewModel.reviewSubmission(submission, "NEEDS_CORRECTION", feedback) { onBack() } },
                    modifier = Modifier.weight(1f)
                ) { Text("Correction") }
                OutlinedButton(
                    onClick = { viewModel.reviewSubmission(submission, "REJECTED", feedback) { onBack() } },
                    modifier = Modifier.weight(1f)
                ) { Text("Reject") }
            }
        }
    }
}

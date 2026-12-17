package com.example.feature.moderation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.IdamRepository
import com.example.domain.models.Destination
import com.example.domain.models.FsModerationLog
import com.example.domain.models.FsReport
import com.example.domain.models.FsSubmission
import com.example.domain.models.PublicationStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ModerationViewModel(private val repository: IdamRepository) : ViewModel() {

    val submissions: StateFlow<List<FsSubmission>> = repository.observeAdminSubmissions()
        .catch { err ->
            val fs = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && err is CancellationException) throw err
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<FsReport>> = repository.observeAdminReports()
        .catch { err ->
            val fs = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && err is CancellationException) throw err
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val logs: StateFlow<List<FsModerationLog>> = repository.observeAdminLogs()
        .catch { err ->
            val fs = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && err is CancellationException) throw err
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun reviewSubmission(submission: FsSubmission, newStatus: String, feedback: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.firestore.adminReviewSubmission(submission, newStatus, feedback)
                .onSuccess {
                    _statusMessage.value = "Submission marked $newStatus"
                    onDone()
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to update submission"
                }
        }
    }

    fun updateDestinationVerification(
        spot: Destination,
        newLat: Double?,
        newLng: Double?,
        newStatus: PublicationStatus,
        verificationLabel: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateLocalDestinationCoordsAndStatus(spot, newLat, newLng, newStatus, verificationLabel)
            _statusMessage.value = "${spot.name} updated to ${newStatus.name}"
            onDone()
        }
    }

    fun resolveReport(reportId: String, newStatus: String, reason: String) {
        viewModelScope.launch {
            repository.firestore.adminResolveReport(reportId, newStatus, reason)
                .onSuccess { _statusMessage.value = "Report marked $newStatus" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update report" }
        }
    }

    fun updateOfficialDistrictStats(
        district: String,
        visitorCount: Long?,
        periodLabel: String?,
        sourceName: String?
    ) {
        viewModelScope.launch {
            repository.updateOfficialDistrictStats(district, visitorCount, periodLabel, sourceName)
            _statusMessage.value = "Official statistics updated for $district"
        }
    }
}

package com.example.feature.destinations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.maps.GooglePlacesService
import com.example.data.repository.IdamRepository
import com.example.domain.models.Destination
import com.example.domain.models.ExternalPlaceResult
import com.example.domain.models.FsAnswer
import com.example.domain.models.FsQuestion
import com.example.domain.models.FsReview
import com.example.domain.models.ResolvedPhoto
import com.example.domain.models.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DestinationDetailViewModel(
    private val spotId: String,
    private val repository: IdamRepository
) : ViewModel() {

    val reviewsState: StateFlow<UiState<List<FsReview>>> = repository.observeReviews(spotId)
        .map<List<FsReview>, UiState<List<FsReview>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Could not load reviews"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val questionsState: StateFlow<UiState<List<FsQuestion>>> = repository.observeQuestions(spotId)
        .map<List<FsQuestion>, UiState<List<FsQuestion>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Could not load Q&A"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedQuestionAnswers = MutableStateFlow<List<FsAnswer>>(emptyList())
    val selectedQuestionAnswers: StateFlow<List<FsAnswer>> = _selectedQuestionAnswers.asStateFlow()

    private val _verifiedPhoto = MutableStateFlow<ResolvedPhoto?>(null)
    val verifiedPhoto: StateFlow<ResolvedPhoto?> = _verifiedPhoto.asStateFlow()

    private val _placeDetails = MutableStateFlow<ExternalPlaceResult?>(null)
    val placeDetails: StateFlow<ExternalPlaceResult?> = _placeDetails.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var mediaLoadedForId: String? = null

    fun loadVerifiedMedia(spot: Destination) {
        if (mediaLoadedForId == spot.id) return
        mediaLoadedForId = spot.id
        viewModelScope.launch {
            _verifiedPhoto.value = GooglePlacesService.fetchVerifiedSpotPhoto(spot)
            if (!spot.googlePlaceId.isNullOrBlank() && GooglePlacesService.hasValidMapsApiKey()) {
                _placeDetails.value = GooglePlacesService.fetchPlaceDetails(spot.googlePlaceId)
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun loadAnswers(questionId: String) {
        viewModelScope.launch {
            repository.observeAnswers(questionId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { _selectedQuestionAnswers.value = it }
        }
    }

    fun submitReview(spotName: String, rating: Int, text: String, visitDate: String?, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.firestore.submitReview(spotId, spotName, rating, text, visitDate)
                .onSuccess {
                    _actionMessage.value = "Review published!"
                    onDone(true)
                }.onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Please sign in with Google to post a review"
                    onDone(false)
                }
        }
    }

    fun askQuestion(spotName: String, questionText: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.firestore.askQuestion(spotId, spotName, questionText)
                .onSuccess {
                    _actionMessage.value = "Question posted!"
                    onDone(true)
                }.onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Please sign in with Google to ask a question"
                    onDone(false)
                }
        }
    }

    fun postAnswer(questionId: String, answerText: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.firestore.postAnswer(questionId, answerText)
                .onSuccess {
                    _actionMessage.value = "Answer added!"
                    onDone(true)
                }.onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Please sign in with Google to answer"
                    onDone(false)
                }
        }
    }
}

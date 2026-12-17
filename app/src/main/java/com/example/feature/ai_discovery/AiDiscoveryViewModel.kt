package com.example.feature.ai_discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiDiscoveryResponse
import com.example.data.repository.IdamRepository
import com.example.domain.models.Destination
import com.example.domain.models.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiConversationTurn(
    val query: String,
    val state: UiState<AiDiscoveryResponse>
)

class AiDiscoveryViewModel(private val repository: IdamRepository) : ViewModel() {
    private val _turns = MutableStateFlow<List<AiConversationTurn>>(emptyList())
    val turns: StateFlow<List<AiConversationTurn>> = _turns.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    fun ask(query: String, languageCode: String, allSpots: List<Destination>) {
        val clean = query.trim()
        if (clean.isBlank() || _isThinking.value) return

        _isThinking.value = true
        val index = _turns.value.size
        _turns.value = _turns.value + AiConversationTurn(clean, UiState.Loading)

        viewModelScope.launch {
            try {
                val result = repository.askAiDiscovery(clean, languageCode, allSpots)
                val updated = _turns.value.toMutableList()
                updated[index] = result.fold(
                    onSuccess = { AiConversationTurn(clean, UiState.Success(it)) },
                    onFailure = {
                        AiConversationTurn(
                            clean,
                            UiState.Error(it.localizedMessage ?: "Unable to reach IDAM Discovery Assistant right now.")
                        )
                    }
                )
                _turns.value = updated
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isThinking.value = false
            }
        }
    }
}

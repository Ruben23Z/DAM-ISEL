package A51388.spinnet.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import A51388.spinnet.data.model.GeneratedRoutine
import A51388.spinnet.data.model.GeneratedPlan
import A51388.spinnet.data.remote.GroqApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AiState {
    object Idle : AiState()
    object Loading : AiState()
    data class SuccessRoutine(val routine: GeneratedRoutine) : AiState()
    data class SuccessPlan(val plan: GeneratedPlan) : AiState()
    data class Error(val message: String) : AiState()
}

class AiRoutineViewModel : ViewModel() {
    private val _state = MutableStateFlow<AiState>(AiState.Idle)
    val state: StateFlow<AiState> = _state

    fun generateRoutine(prompt: String) {
        viewModelScope.launch {
            _state.value = AiState.Loading
            val result = try{ // para caso a Ai retorne um json com estrutura invaldia cai no try
                GroqApiService.generateRoutine(prompt)
            } catch (e: Exception) {
                Result.failure(e)
            }
            _state.value = result.fold<AiState, GeneratedRoutine>(
                onSuccess = { AiState.SuccessRoutine(it) },
                onFailure = { AiState.Error(it.message ?: "Erro desconhecido") }
            )
        }
    }

    fun generatePlan(prompt: String) {
        viewModelScope.launch {
            _state.value = AiState.Loading
            val result = try{ // para caso a Ai retorne um json com estrutura invaldia cai no try
                GroqApiService.generateTrainingPlan(prompt)
            } catch (e: Exception) {
                Result.failure(e)
            }
            _state.value = result.fold<AiState, GeneratedPlan>(
                onSuccess = { AiState.SuccessPlan(it) },
                onFailure = { AiState.Error(it.message ?: "Erro desconhecido") }
            )
        }
    }

    fun reset() { _state.value = AiState.Idle }
}

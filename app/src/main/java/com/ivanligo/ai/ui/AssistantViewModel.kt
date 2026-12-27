package com.ivanligo.ai.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivanligo.ai.data.AiRepository
import com.ivanligo.ai.data.HistoryEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class AssistantState(
    val selectedMode: String = "reply",
    val message: String = "",
    val imageUri: Uri? = null,
    val isLoading: Boolean = false,
    val alternatives: List<String> = emptyList(),
    val error: String? = null,
    val showHistory: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
)

class AssistantViewModel(private val repository: AiRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(AssistantState())
    val state: StateFlow<AssistantState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repositoryHistory().collect { entries ->
                mutableState.update { it.copy(history = entries) }
            }
        }
    }

    private fun repositoryHistory() = repository.history()

    fun selectMode(mode: String) = mutableState.update {
        if (it.isLoading) it else {
            it.copy(selectedMode = mode, alternatives = emptyList(), error = null, showHistory = false)
        }
    }

    fun updateMessage(message: String) = mutableState.update {
        if (it.isLoading) it else it.copy(message = message)
    }

    fun selectImage(uri: Uri?) = mutableState.update {
        if (it.isLoading) it else it.copy(imageUri = uri, error = null)
    }

    fun toggleHistory() = mutableState.update { it.copy(showHistory = !it.showHistory, error = null) }

    fun restore(entry: HistoryEntry) = mutableState.update {
        it.copy(
            selectedMode = entry.mode,
            message = entry.input,
            imageUri = null,
            alternatives = runCatching {
                val json = org.json.JSONArray(entry.alternativesJson)
                (0 until json.length()).map(json::getString)
            }.getOrDefault(emptyList()),
            showHistory = false,
            error = null,
        )
    }

    fun generate() {
        val current = mutableState.value
        if ((current.message.isBlank() && current.imageUri == null) || current.isLoading) return
        val requestMessage = current.message.trim().ifBlank {
            "Analiza la imagen y ayudame con una respuesta o un calculo, segun corresponda."
        }
        val historyInput = if (current.imageUri == null) {
            requestMessage
        } else {
            buildString {
                append("[Imagen adjunta; no se guarda en el historial]")
                if (current.message.isNotBlank()) append("\n").append(current.message.trim())
            }
        }
        mutableState.update { it.copy(isLoading = true, error = null, alternatives = emptyList()) }
        viewModelScope.launch {
            try {
                val result = repository.generate(current.selectedMode, requestMessage, current.imageUri)
                mutableState.update { it.copy(isLoading = false, alternatives = result.alternatives) }
                try {
                    repository.saveHistory(current.selectedMode, historyInput, result)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    mutableState.update {
                        it.copy(error = "Respuesta creada, pero no se pudo guardar en el historial.")
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message ?: "No se pudo conectar. Intenta de nuevo.",
                    )
                }
            }
        }
    }
}

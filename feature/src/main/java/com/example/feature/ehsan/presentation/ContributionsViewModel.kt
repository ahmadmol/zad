package com.example.feature.ehsan.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.ehsan.domain.model.Donation
import com.example.feature.ehsan.domain.repository.ContributionsRepository
import com.example.feature.ehsan.domain.repository.isDone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ContributionsUiState(
    val items: List<Donation> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val writeFailed: Boolean = false
)

class ContributionsViewModel(private val repository: ContributionsRepository) : ViewModel() {
    private val _state = MutableStateFlow(ContributionsUiState())
    val state = _state.asStateFlow()
    private var observation: Job? = null

    init { retry() }

    fun retry() {
        observation?.cancel()
        _state.update { it.copy(isLoading = true, loadFailed = false) }
        observation = repository.observe()
            .onEach { items -> _state.update { it.copy(items = items, isLoading = false) } }
            .catch { error -> if (error is CancellationException) throw error; _state.update { it.copy(isLoading = false, loadFailed = true) } }
            .launchIn(viewModelScope)
    }

    fun add(text: String, kind: String) = write { repository.add(text, kind) }
    fun toggleDone(item: Donation) = write { repository.setDone(item.id, !item.isDone) }
    fun restore(item: Donation) = write { repository.restore(item) }
    fun remove(item: Donation) = write {
        repository.remove(item.id)
        // Leaving the screen ends the offer to undo, but the files still have to go.
        viewModelScope.launch(NonCancellable) {
            delay(UNDO_WINDOW_MS)
            runCatching { repository.releaseImages(item) }
        }
    }
    fun failureShown() = _state.update { it.copy(writeFailed = false) }

    private fun write(work: suspend () -> Unit) {
        viewModelScope.launch {
            try { work() }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { _state.update { it.copy(writeFailed = true) } }
        }
    }

    private companion object { const val UNDO_WINDOW_MS = 15_000L }
}

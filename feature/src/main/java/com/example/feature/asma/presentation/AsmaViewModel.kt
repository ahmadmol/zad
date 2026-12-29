package com.example.feature.asma.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.asma.domain.model.AllahName
import com.example.feature.asma.domain.repository.AsmaRepository
import com.example.feature.asma.domain.util.AsmaTodayResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.feature.core.search.ArabicSearch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AsmaViewModel @JvmOverloads constructor(
    private val repository: AsmaRepository,
    private val handle: androidx.lifecycle.SavedStateHandle = androidx.lifecycle.SavedStateHandle()
) : ViewModel() {
    private val _uiState = MutableStateFlow(AsmaUiState(searchQuery = handle["query"] ?: "", showFavoritesOnly = handle["favorites"] ?: false))
    val uiState: StateFlow<AsmaUiState> = _uiState.asStateFlow()

    private var readJob: kotlinx.coroutines.Job? = null
    init {
        loadAsma()
    }

    private fun loadAsma() {
        readJob?.cancel()
        readJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository.loadAsma()
                repository.getAllAsma().collect { names ->
                    _uiState.update { state ->
                        state.copy(asmaList = names, isLoading = false, error = null).withVisibleNames()
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (error: Exception) { _uiState.update { it.copy(isLoading = false, error = "تعذر قراءة أسماء الله الحسنى؛ أعد المحاولة") } }
        }
    }

    fun onAction(action: AsmaAction) {
        when (action) {
            is AsmaAction.OnRetry -> loadAsma()
            is AsmaAction.OnNameClick -> {
                handle["selected"] = action.name.id
                handle["query"] = ""
                _uiState.update {
                    it.copy(
                        selectedName = action.name,
                        searchQuery = "",
                        searchResults = emptyList()
                    )
                }
                // Opening content does not imply the user's daily activity is complete.
            }
            is AsmaAction.OnSearchQueryChange -> {
                val query = action.query
                handle["query"] = query
                val filtered = filterNames(_uiState.value.visibleAsmaList, query)
                _uiState.update {
                    it.copy(
                        searchQuery = query,
                        searchResults = filtered
                    )
                }
            }
            AsmaAction.OnSelectNext -> moveSelection(1)
            AsmaAction.OnSelectPrevious -> moveSelection(-1)
            is AsmaAction.OnToggleFavorite -> {
                viewModelScope.launch {
                    try { repository.toggleFavorite(action.id) }
                    catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (error: Exception) { _uiState.update { it.copy(error = "تعذر حفظ المفضلة؛ أعد المحاولة") } }
                }
            }
            is AsmaAction.OnToggleFavoritesOnly -> {
                handle["favorites"] = action.show
                _uiState.update { it.copy(showFavoritesOnly = action.show).withVisibleNames() }
            }
            AsmaAction.OnOpenDetails -> {
                _uiState.update { it.copy(isDetailsOpen = true) }
            }
            AsmaAction.OnDismissDetails -> {
                _uiState.update { it.copy(isDetailsOpen = false) }
            }
        }
    }

    private fun AsmaUiState.withVisibleNames(): AsmaUiState {
        val visible = if (showFavoritesOnly) asmaList.filter { it.isFavorite } else asmaList
        val preferred = selectedName?.id ?: handle.get<Int>("selected")
        val selected = visible.find { it.id == preferred }
            ?: AsmaTodayResolver.selectDailyName(visible) ?: visible.firstOrNull()
        return copy(visibleAsmaList = visible, selectedName = selected,
            isDetailsOpen = isDetailsOpen && selected?.id == preferred && selected != null,
            searchResults = filterNames(visible, searchQuery))
    }

    private fun moveSelection(step: Int) {
        val state = _uiState.value
        val names = state.visibleAsmaList
        if (names.isEmpty()) return
        val index = names.indexOfFirst { it.id == state.selectedName?.id }
        val selected = names[if (index < 0) 0 else (index + step + names.size) % names.size]
        handle["selected"] = selected.id
        _uiState.update { it.copy(selectedName = selected) }
    }

    private fun filterNames(list: List<AllahName>, query: String): List<AllahName> {
        val key = ArabicSearch.key(query)
        if (key.isBlank()) return emptyList()
        val id = key.toIntOrNull()
        return list.filter { item ->
            if (id != null) item.id == id
            else ArabicSearch.matches(listOf(item.name, item.explanation, item.transliteration, item.meaning).joinToString(" "), key)
        }
    }
}

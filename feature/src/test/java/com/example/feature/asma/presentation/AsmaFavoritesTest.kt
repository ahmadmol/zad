package com.example.feature.asma.presentation

import com.example.feature.asma.domain.model.AllahName
import com.example.feature.asma.domain.repository.AsmaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AsmaFavoritesTest {
    @Test fun searchAndNavigationFollowTheVisibleList() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val rows = MutableStateFlow(listOf(
                AllahName(1, "الرَّحْمَنُ", "", "", "الرحمة الواسعة", true),
                AllahName(2, "الرحيم", "", "", "الرحمة")
            ))
            val vm = AsmaViewModel(object : AsmaRepository {
                override fun getAllAsma() = rows
                override suspend fun loadAsma() {}
                override suspend fun toggleFavorite(id: Int) {
                    rows.value = rows.value.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
                }
            })
            vm.onAction(AsmaAction.OnSearchQueryChange("٢"))
            assertEquals(2, vm.uiState.value.searchResults.single().id)
            vm.onAction(AsmaAction.OnToggleFavoritesOnly(true))
            assertTrue(vm.uiState.value.searchResults.isEmpty())
            vm.onAction(AsmaAction.OnSearchQueryChange("الواسعه الرحمن"))
            assertEquals(1, vm.uiState.value.searchResults.single().id)
            vm.onAction(AsmaAction.OnSelectNext)
            assertEquals(1, vm.uiState.value.selectedName?.id)
            vm.onAction(AsmaAction.OnOpenDetails)
            vm.onAction(AsmaAction.OnToggleFavorite(1))
            assertNull(vm.uiState.value.selectedName)
            assertFalse(vm.uiState.value.isDetailsOpen)
            assertTrue(vm.uiState.value.searchResults.isEmpty())
        } finally { Dispatchers.resetMain() }
    }
}

package com.example.feature.sanhya.presentation

import com.example.designsystem.theme.IhsanTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.sanhya.presentation.components.QuranStoryCard
import com.example.feature.sanhya.presentation.components.StoryEmptyState
import com.example.feature.sanhya.presentation.components.StorySearchBar
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun SanhyaSearchResultsScreen(
    initialQuery: String,
    viewModel: SanhyaViewModel,
    onNavigateBack: () -> Unit,
    onStoryClick: (storyId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.mainUiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotEmpty()) {
            viewModel.initializeSearch(initialQuery)
        }
    }

    val readState by viewModel.mainUiState.collectAsStateWithLifecycle()
    val writeError by viewModel.actionError.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (IhsanTheme.isDark) IhsanTheme.colors.surfaceBase else MaterialTheme.colorScheme.surface)
    ) {
        // Top Bar & Search Input
        com.example.designsystem.component.IhsanTopBar(
            title = "نتائج البحث", style = com.example.designsystem.component.IhsanTopBarStyle.CompactSkyline,
            onNavigateBack = onNavigateBack)
        com.example.designsystem.component.IhsanSearchBar(
            query=uiState.searchQuery,onQueryChange=viewModel::onSearchQueryChanged,
            placeholder=stringResource(R.string.ui_sanhya_search_results_screen_6e69209c),modifier=Modifier.padding(horizontal=16.dp,vertical=8.dp))

        if (com.example.feature.learning.presentation.components.LearningReadState(readState.isLoading, readState.errorMessage, viewModel::retry)) return@Column
        com.example.feature.learning.presentation.components.LearningActionError(writeError, viewModel::retry)
        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.filteredStories.isEmpty()) {
            StoryEmptyState(
                title = "لا توجد نتائج",
                message = stringResource(R.string.ui_sanhya_search_results_screen_5e093055),
                onRetryClick = { viewModel.onSearchQueryChanged("") }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.filteredStories,
                    key = { it.id }
                ) { story ->
                    QuranStoryCard(
                        story = story,
                        onClick = { onStoryClick(story.id) },
                        onFavoriteClick = { viewModel.toggleFavorite(story.id) }
                    )
                }
            }
        }
    }
}

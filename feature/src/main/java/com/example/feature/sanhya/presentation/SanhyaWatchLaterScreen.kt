package com.example.feature.sanhya.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.sanhya.domain.model.QuranStory
import com.example.feature.sanhya.presentation.components.StoryEmptyState
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun SanhyaWatchLaterScreen(
    viewModel: SanhyaViewModel,
    onNavigateBack: () -> Unit,
    onStoryClick: (storyId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val watchLaterList by viewModel.watchLaterStories.collectAsStateWithLifecycle()

    val readState by viewModel.mainUiState.collectAsStateWithLifecycle()
    val writeError by viewModel.actionError.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (IhsanTheme.isDark) IhsanTheme.colors.surfaceBase else MaterialTheme.colorScheme.surface)
    ) {
        // Top Bar
        com.example.designsystem.component.IhsanTopBar(
            title = stringResource(R.string.ui_nabi_ihsan_watch_later_screen_28af5013), style = com.example.designsystem.component.IhsanTopBarStyle.CompactSkyline,
            onNavigateBack = onNavigateBack)

        if (com.example.feature.learning.presentation.components.LearningReadState(readState.isLoading, readState.errorMessage, viewModel::retry)) return@Column
        com.example.feature.learning.presentation.components.LearningActionError(writeError, viewModel::retry)
        Spacer(modifier = Modifier.height(8.dp))

        if (watchLaterList.isEmpty()) {
            StoryEmptyState(
                title = "قائمة المشاهدة لاحقاً فارغة",
                message = stringResource(R.string.ui_sanhya_watch_later_screen_b5bfe80f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = watchLaterList,
                    key = { it.id }
                ) { story ->
                    WatchLaterStoryCard(
                        story = story,
                        onClick = { onStoryClick(story.id) },
                        onRemoveClick = { viewModel.toggleWatchLater(story.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchLaterStoryCard(story: QuranStory, onClick: () -> Unit, onRemoveClick: () -> Unit) {
    com.example.feature.learning.presentation.components.MediaCard(story.title, story.subtitle, story.coverUrl,
        story.episodes.firstOrNull()?.durationLabel, false, onClick, onRemoveClick,
        metadata = story.formattedSurahLabel, showFavorite = false, trailing = {
            com.example.feature.learning.presentation.components.WatchLaterButton(true, onRemoveClick)
        })
}

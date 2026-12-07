package com.example.feature.sanhya.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.feature.learning.presentation.components.MediaCard
import com.example.feature.sanhya.domain.model.QuranStory
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun QuranStoryCard(story: QuranStory, onClick: () -> Unit, onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier) {
    MediaCard(story.title, story.subtitle, story.coverUrl,
        if (story.totalEpisodesCount > 1) stringResource(R.string.ui_sanhya_story_detail_screen_0189cfce, story.totalEpisodesCount) else story.episodes.firstOrNull()?.durationLabel,
        story.isFavorite, onClick, onFavoriteClick, modifier, story.formattedSurahLabel)
}

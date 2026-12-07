package com.example.feature.sanhya.presentation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.sanhya.presentation.components.QuranReferenceCard
import com.example.feature.sanhya.presentation.components.QuranStoryVideoPlayer
import com.example.feature.sanhya.presentation.components.StoryEpisodeCard
import com.example.feature.sanhya.presentation.components.StoryLessonCard
import com.example.feature.sanhya.presentation.components.StorySectionHeader
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun SanhyaStoryDetailScreen(
    storyId: String,
    viewModel: SanhyaViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToQuranVerses: (storyId: String) -> Unit,
    onNavigateToEpisodes: (storyId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val progressReady by viewModel.progressReady.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    LaunchedEffect(storyId) {
        viewModel.loadStoryDetails(storyId)
    }

    val story = detailState.story

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (IhsanTheme.isDark) IhsanTheme.colors.surfaceBase else MaterialTheme.colorScheme.surface)
    ) {
        // Top Bar
        com.example.designsystem.component.IhsanTopBar(
            title = story?.title ?: "تفاصيل القصة", style = com.example.designsystem.component.IhsanTopBarStyle.Minimal,
            onNavigateBack = onNavigateBack ,
            actions = { IconButton(onClick = {
                story?.let { item ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.episodes.firstOrNull()?.sourceUrl.orEmpty()}")
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة القصة")) } .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح تطبيق العرض أو المشاركة؛ أعد المحاولة") }
                }
            }, enabled = story != null) { Icon(Icons.Default.Share, "مشاركة", tint = IhsanTheme.colors.accentContent) } })

        if (story == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (detailState.isLoading) com.example.designsystem.component.IhsanLoadingState(message = stringResource(R.string.ui_sanhya_story_detail_screen_b5e5129c))
                else com.example.designsystem.component.IhsanErrorState(stringResource(R.string.ui_sanhya_story_detail_screen_fa853b9c),
                    message = detailState.errorMessage ?: "القصة غير موجودة في البيانات الحالية",
                    retryLabel = "إعادة المحاولة", onRetry = { viewModel.loadStoryDetails(storyId) })

            }
            return
        }

        val activeEpisode = story.episodes.find { it.id == detailState.selectedEpisodeId }
            ?: story.episodes.firstOrNull()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Video Player Area (16:9)
            QuranStoryVideoPlayer(
                videoId = activeEpisode?.youtubeVideoId,
                coverUrl = activeEpisode?.thumbnailUrl ?: story.coverUrl.takeIf { it.isNotBlank() },
                startSeconds = activeEpisode?.id?.let { progress[it]?.seconds } ?: 0,
                isOnline = isOnline,
                isEmbeddable = activeEpisode?.isEmbeddable == true,
                onOpenExternalYouTube = {
                    activeEpisode?.youtubeVideoId?.takeIf { it.isNotBlank() }?.let { videoId ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId"))
                        runCatching { context.startActivity(intent) } .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح تطبيق العرض أو المشاركة؛ أعد المحاولة") }
                    }
                }
            )

            activeEpisode?.let { episode ->
                com.example.feature.learning.presentation.components.ManualLearningProgressCard(episode.id,
                    progress[episode.id], busy || !progressReady, actionError) { seconds, completed -> viewModel.saveProgress(episode.id, seconds, completed) }
            }
            com.example.feature.learning.presentation.components.LearningActionError(actionError, viewModel::retry)
            // Story Title & Badges Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = story.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = IhsanTheme.colors.accentContent
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = story.subtitle,
                    fontSize = 14.sp,
                    color = IhsanTheme.colors.textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (story.formattedSurahLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = story.formattedSurahLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IhsanTheme.colors.accentContent
                            )
                        }
                    }

                    activeEpisode?.durationLabel?.takeIf { it.isNotBlank() }?.let { duration ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = duration,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IhsanTheme.colors.accentContent
                            )
                        }
                    }

                    if (story.totalEpisodesCount > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ui_sanhya_story_detail_screen_0189cfce, story.totalEpisodesCount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IhsanTheme.colors.accentContent
                            )
                        }
                    }
                }
            }

            // Action Buttons Bar: [حفظ] [مشاركة] [لاحقاً]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Favorite Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { viewModel.toggleFavorite(story.id) }
                ) {
                    com.example.feature.learning.presentation.components.FavoriteButton(story.isFavorite, { viewModel.toggleFavorite(story.id) })

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.polish_save),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Share Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "شاهد قصة \"${story.title}\" - ${story.subtitle} عبر تطبيق إحسان"
                            )
                            type = "text/plain"
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "مشاركة القصة")) }
                            .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح تطبيق المشاركة") }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "مشاركة",
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.common_share),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Watch Later Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { viewModel.toggleWatchLater(story.id) }
                ) {
                    com.example.feature.learning.presentation.components.WatchLaterButton(story.isInWatchLater, { viewModel.toggleWatchLater(story.id) })

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ui_fahm_episode_detail_screen_eb821f4b),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // "عن القصة" Section (only rendered if non-blank)
            if (story.summary.isNotBlank()) {
                StorySectionHeader(title = stringResource(R.string.ui_sanhya_story_detail_screen_be7f3f02))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, IhsanTheme.colors.borderSubtle),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Text(
                        text = story.summary,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // "آيات القصة" Section
            if (story.quranReferences.isNotEmpty()) {
                StorySectionHeader(title = stringResource(R.string.ui_sanhya_quran_verses_screen_77388f75))
                story.quranReferences.forEach { ref ->
                    QuranReferenceCard(
                        reference = ref,
                        onViewVersesClick = { onNavigateToQuranVerses(story.id) }
                    )
                }
            }

            // "حلقات هذه القصة" Section (if multi-episode)
            if (story.episodes.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StorySectionHeader(
                        title = stringResource(R.string.ui_sanhya_episodes_screen_36e0e52b),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.correction_view_all),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = IhsanTheme.colors.accentContent,
                        modifier = Modifier.clickable { onNavigateToEpisodes(story.id) }
                    )
                }

                story.episodes.take(2).forEach { episode ->
                    StoryEpisodeCard(
                        episode = episode,
                        coverUrl = episode.thumbnailUrl ?: story.coverUrl,
                        isSelected = episode.id == activeEpisode?.id,
                        onClick = { viewModel.selectEpisode(episode.id) }
                    )
                }
            }

            // "ماذا نتعلم؟" Section
            if (story.lessons.isNotEmpty()) {
                StorySectionHeader(title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_5fc8ca61))
                story.lessons.forEach { lesson ->
                    StoryLessonCard(lesson = lesson)
                }
            }

            // "المصدر" Section
            StorySectionHeader(title = "المصدر")
            com.example.feature.learning.presentation.components.RelatedContentCard(story.sourceTitle, story.sourceAuthor,
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse(com.example.feature.sanhya.data.datasource.SanhyaFixtureData.PROGRAM_URL))) }
                    .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, context.getString(R.string.ui_sanhya_story_detail_screen_421460c1)) } })

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

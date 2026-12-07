package com.example.feature.nabiihsan.presentation

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.nabiihsan.presentation.components.NabiIhsanVideoPlayer
import com.example.feature.nabiihsan.presentation.components.NabiLessonItem
import com.example.feature.nabiihsan.presentation.components.NabiRecipeCard
import com.example.feature.nabiihsan.presentation.components.NabiSectionHeader
import com.example.feature.nabiihsan.presentation.components.NabiSourceCard
import com.example.feature.nabiihsan.util.cleanEpisodeTitle
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun NabiIhsanEpisodeDetailScreen(
    episodeId: String,
    viewModel: NabiIhsanViewModel = koinViewModel(),
    onNavigateBack: () -> Unit = {},
    onRecipeClick: (String) -> Unit = {},
    onOpenEpisode: (String) -> Unit = {}
) {
    val uiState by viewModel.episodeDetailState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val progressReady by viewModel.progressReady.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    var isAboutExpanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(episodeId) {
        viewModel.loadEpisodeDetail(episodeId)
    }

    val episode = uiState.episode

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (IhsanTheme.isDark) IhsanTheme.colors.surfaceBase else MaterialTheme.colorScheme.surface)
    ) {
        // Top Header
        com.example.designsystem.component.IhsanTopBar(
            title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_93673a1c), style = com.example.designsystem.component.IhsanTopBarStyle.Minimal,
            onNavigateBack = onNavigateBack ,
            actions = { IconButton(onClick = {
                episode?.let { item ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.sourceUrl.orEmpty()}")
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة الحلقة")) } .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح تطبيق العرض أو المشاركة؛ أعد المحاولة") }
                }
            }, enabled = episode != null) { Icon(Icons.Default.Share, "مشاركة", tint = IhsanTheme.colors.accentContent) } })

        if (uiState.isLoading) {
            IhsanLoadingState(modifier = Modifier.fillMaxSize())
        } else if (episode == null || uiState.errorMessage != null) {
            IhsanErrorState(
                title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_c94c750a),
                message = uiState.errorMessage ?: "تعذر تحميل تفاصيل الحلقة",
                retryLabel = "إعادة المحاولة",
                onRetry = { viewModel.loadEpisodeDetail(episodeId) },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Video Player Container (16:9)
                NabiIhsanVideoPlayer(
                    videoId = episode.youtubeVideoId,
                    coverUrl = episode.coverUrl,
                    startSeconds = progress[episode.id]?.seconds ?: 0,
                    isOnline = isOnline,
                    isEmbeddable = episode.isEmbeddable,
                    onOpenExternalYouTube = {
                        episode.youtubeVideoId?.takeIf { it.isNotBlank() }?.let { videoId ->
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId"))
                            runCatching { context.startActivity(intent) } .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح تطبيق العرض أو المشاركة؛ أعد المحاولة") }
                        }
                    }
                )

                val displayTitle = remember(episode.title, episode.episodeNumber) {
                    cleanEpisodeTitle(episode.title, episode.episodeNumber)
                }

                com.example.feature.learning.presentation.components.ManualLearningProgressCard(episode.id,
                    progress[episode.id], busy || !progressReady, actionError) { seconds, completed -> viewModel.saveProgress(episode.id, seconds, completed) }
                com.example.feature.learning.presentation.components.LearningActionError(actionError, viewModel::retry)
                // Title & Subtitle Block
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (episode.episodeNumber != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_d258b7d3, episode.episodeNumber),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = IhsanTheme.colors.accentContent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Text(
                        text = displayTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (episode.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = episode.subtitle,
                            fontSize = 13.sp,
                            color = IhsanTheme.colors.textSecondary
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        com.example.feature.learning.presentation.components.FavoriteButton(episode.isFavorite, { viewModel.toggleEpisodeFavorite(episode.id) })
                        Text(stringResource(R.string.polish_save), fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${episode.title}\n${episode.sourceUrl.orEmpty()}")
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة")) } .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح تطبيق العرض أو المشاركة؛ أعد المحاولة") }
                        }) { Icon(Icons.Default.Share, "مشاركة", tint = IhsanTheme.colors.accentContent) }
                        Text(stringResource(R.string.common_share), fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        com.example.feature.learning.presentation.components.WatchLaterButton(episode.isWatchLater, { viewModel.toggleEpisodeWatchLater(episode.id) })
                        Text(stringResource(R.string.ui_fahm_episode_detail_screen_eb821f4b), fontSize = 12.sp)
                    }
                }

                // About Episode (only rendered if non-blank)
                if (episode.aboutText.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_167d44ef),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = episode.aboutText,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = if (isAboutExpanded) Int.MAX_VALUE else 3,
                                lineHeight = 18.sp
                            )
                            if (episode.aboutText.length > 100) {
                                TextButton(
                                    onClick = { isAboutExpanded = !isAboutExpanded },
                                    modifier = Modifier.align(Alignment.End),
                                    colors = com.example.designsystem.theme.ihsanTextButtonColors()
                                ) {
                                    Text(
                                        text = if (isAboutExpanded) "عرض أقل" else "عرض المزيد",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // From Seerah Section
                if (episode.seerahContext.isNotBlank()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NabiSectionHeader(title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_409c1c36))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = episode.seerahContext,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 19.sp
                        )
                    }
                }

                // What We Learn Section
                if (episode.lessons.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NabiSectionHeader(title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_5fc8ca61))
                        Spacer(modifier = Modifier.height(6.dp))
                        episode.lessons.forEach { lesson ->
                            NabiLessonItem(text = lesson)
                        }
                    }
                }

                // Linked Prophetic Recipe Card
                if (uiState.linkedRecipes.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NabiSectionHeader(title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_8199af6d))
                        Spacer(modifier = Modifier.height(8.dp))
                        uiState.linkedRecipes.forEach { recipe ->
                            NabiRecipeCard(
                                recipe = recipe,
                                onRecipeClick = onRecipeClick
                            )
                        }
                    }
                }

                // Practical Reflection
                if (episode.practicalReflection.isNotBlank()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NabiSectionHeader(title = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_5fdd3749))
                        Spacer(modifier = Modifier.height(6.dp))
                        NabiLessonItem(text = episode.practicalReflection)
                    }
                }

                // Source Attribution Card
                NabiSourceCard(
                    sourceTitle = episode.source,
                    authorName = stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_ac9a7229)
                )

                // Navigation Row: Previous / Next Episode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (uiState.previousEpisodeId != null) {
                        Button(
                            onClick = { onOpenEpisode(uiState.previousEpisodeId!!) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_feb66368), fontSize = 12.sp)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (uiState.nextEpisodeId != null) {
                        Button(
                            onClick = { onOpenEpisode(uiState.nextEpisodeId!!) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.ui_nabi_ihsan_episode_detail_screen_938cb270), fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ActionButtonItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isHighlight: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isHighlight) IhsanTheme.colors.accentContent else IhsanTheme.colors.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isHighlight) IhsanTheme.colors.accentContent else IhsanTheme.colors.textSecondary,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium
        )
    }
}

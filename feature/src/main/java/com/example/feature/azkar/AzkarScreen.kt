package com.example.feature.azkar

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.azkar.presentation.AzkarViewModel
import org.koin.androidx.compose.koinViewModel

internal val HeroMinHeight = 168.dp

internal val ScreenHorizontalPadding = 12.dp

@Composable
fun AzkarScreen(
    viewModel: AzkarViewModel = koinViewModel(),
    initialZikrId: Long? = null,
    onNavigateBack: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenSebha: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var openedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var initialTargetHandled by rememberSaveable(initialZikrId) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(initialZikrId, uiState.azkarList.map { it.id }) {
        if (!initialTargetHandled) uiState.azkarList.firstOrNull { it.id == initialZikrId }?.let { zikr ->
            initialTargetHandled = true
            openedCategory = zikr.category
            viewModel.onAction(AzkarAction.OnSearchQueryChanged(zikr.text))
        }
    }

    BackHandler(enabled = openedCategory != null) {
        openedCategory = null
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        val colors = IhsanTheme.colors
        Scaffold(containerColor = colors.surfaceBase) { scaffoldPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = scaffoldPadding.calculateBottomPadding())
                    .background(colors.surfaceBase)
            ) {
                IhsanTopBar(
                    title = "الأذكار",
                    style = IhsanTopBarStyle.Surface,
                    onNavigateBack = {
                        if (openedCategory != null) openedCategory = null else onNavigateBack()
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.onAction(
                                    AzkarAction.OnToggleShowFavorites(!uiState.showFavoritesOnly)
                                )
                            },
                            modifier = Modifier.size(IhsanTheme.dimens.minTouchTarget)
                        ) {
                            Icon(
                                imageVector = if (uiState.showFavoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (uiState.showFavoritesOnly) R.string.azkar_show_all else R.string.azkar_show_favorites
                                ),
                                tint = if (uiState.showFavoritesOnly) IhsanTheme.colors.favorite else IhsanTheme.colors.accentContent
                            )
                        }
                    }
                )

                AzkarSearchField(
                    query = uiState.searchQuery,
                    onQueryChange = {
                        viewModel.onAction(AzkarAction.OnSearchQueryChanged(it))
                    }
                )

                CategoryChips(
                    categories = uiState.availableCategories,
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = { category ->
                        if (category == "تسبيح") {
                            onOpenSebha()
                        } else {
                            openedCategory = null
                            viewModel.onAction(AzkarAction.OnCategorySelected(category))
                        }
                    }
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        uiState.isLoading -> IhsanLoadingState(
                            message = stringResource(R.string.azkar_loading),
                            modifier = Modifier.fillMaxSize()
                        )

                        uiState.error != null -> IhsanErrorState(
                            title = stringResource(R.string.azkar_error_title),
                            message = uiState.error,
                            retryLabel = stringResource(R.string.common_retry),
                            onRetry = { viewModel.onAction(AzkarAction.Retry) },
                            modifier = Modifier.fillMaxSize()
                        )

                        uiState.azkarList.isEmpty() -> IhsanEmptyState(
                            title = stringResource(R.string.azkar_empty_title),
                            message = when {
                                uiState.searchQuery.isNotBlank() -> stringResource(
                                    R.string.azkar_search_empty_message,
                                    uiState.searchQuery
                                )
                                uiState.showFavoritesOnly -> stringResource(R.string.azkar_favorites_empty_message)
                                else -> stringResource(R.string.azkar_empty_message)
                            },
                            primaryActionLabel = if (uiState.searchQuery.isNotBlank()) "مسح البحث" else null,
                            onPrimaryAction = if (uiState.searchQuery.isNotBlank()) {
                                { viewModel.onAction(AzkarAction.OnSearchQueryChanged("")) }
                            } else null,
                            modifier = Modifier.fillMaxSize()
                        )

                        openedCategory != null -> AzkarList(
                            azkar = uiState.azkarList,
                            category = openedCategory,
                            fontSize = uiState.fontSize,
                            onAction = viewModel::onAction
                        )

                        else -> CategoryCards(
                            azkar = uiState.azkarList,
                            onOpenCategory = { category ->
                                if (category == "تسبيح") {
                                    onOpenSebha()
                                } else {
                                    if (uiState.selectedCategory != category) {
                                        viewModel.onAction(AzkarAction.OnCategorySelected(category))
                                    }
                                    openedCategory = category
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

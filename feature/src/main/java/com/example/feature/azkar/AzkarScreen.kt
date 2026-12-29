package com.example.feature.azkar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanMessageHost
import com.example.designsystem.component.IhsanPill
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.rememberIhsanMessages
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.azkar.presentation.AzkarViewModel
import org.koin.androidx.compose.koinViewModel
import com.example.designsystem.R as DesignR

/** Opens on the azkar of this time of day, at the first one not yet finished. */
@Composable
fun AzkarScreen(
    viewModel: AzkarViewModel = koinViewModel(),
    initialZikrId: Long? = null,
    onOpenSebha: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messages = rememberIhsanMessages()
    var asList by rememberSaveable { mutableStateOf(false) }
    var targetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var linkHandled by rememberSaveable(initialZikrId) { mutableStateOf(initialZikrId == null) }
    val searching = state.searchQuery.isNotBlank()

    fun open(id: Long, category: String) {
        if (category == TASBIH_CATEGORY) { viewModel.selectTasbih(id); onOpenSebha(); return }
        targetId = id
        asList = false
        viewModel.onAction(AzkarAction.OnSearchQueryChanged(""))
        viewModel.onAction(AzkarAction.OnToggleShowFavorites(state.showFavoritesOnly && !searching))
        if (!state.showFavoritesOnly || searching) viewModel.onAction(AzkarAction.OnCategorySelected(category))
    }
    LaunchedEffect(initialZikrId) {
        if (!linkHandled && initialZikrId != null) {
            viewModel.categoryOf(initialZikrId)?.let { open(initialZikrId, it) }
            linkHandled = true
        }
    }
    LaunchedEffect(state.error, state.azkarList.isEmpty()) {
        if (state.error != null && state.azkarList.isNotEmpty()) {
            messages.show(state.error.orEmpty())
            viewModel.onAction(AzkarAction.OnErrorShown)
        }
    }
    BackHandler(enabled = asList) {
        if (searching) viewModel.onAction(AzkarAction.OnSearchQueryChanged("")) else asList = false
    }
    val reset = {
        val category = state.selectedCategory
        if (state.showFavoritesOnly || category == null) state.azkarList.forEach { viewModel.onAction(AzkarAction.OnReset(it.id)) }
        else viewModel.onAction(AzkarAction.OnResetCategory(category))
    }
    val list: List<Zikr> = if (searching) state.azkarList else state.azkarList.filter { it.category != TASBIH_CATEGORY }

    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().statusBarsPadding()) {
            IhsanScreenTitle(stringResource(R.string.azkar_redesign_title)) {
                IhsanPill(stringResource(R.string.tasbih_title), onOpenSebha, icon = DesignR.drawable.ihsan_icon_beads)
                IhsanIconButton(
                    if (asList) DesignR.drawable.ihsan_icon_card else DesignR.drawable.ihsan_icon_list,
                    stringResource(if (asList) R.string.azkar_show_one else R.string.azkar_show_list),
                    { asList = !asList; viewModel.onAction(AzkarAction.OnSearchQueryChanged("")) })
            }
            if (asList) AzkarSearchField(state.searchQuery) { viewModel.onAction(AzkarAction.OnSearchQueryChanged(it)) }
            if (!searching) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                AzkarPeriodChips(
                    categories = state.availableCategories,
                    selectedCategory = state.selectedCategory,
                    favoritesOnly = state.showFavoritesOnly,
                    onCategory = {
                        targetId = null
                        viewModel.onAction(AzkarAction.OnToggleShowFavorites(false))
                        viewModel.onAction(AzkarAction.OnCategorySelected(it))
                    },
                    onFavorites = { targetId = null; viewModel.onAction(AzkarAction.OnToggleShowFavorites(true)) }
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    state.isLoading || !linkHandled -> IhsanLoadingState(message = stringResource(R.string.azkar_loading))
                    state.error != null && list.isEmpty() -> IhsanErrorState(
                        title = stringResource(R.string.azkar_error_title), message = state.error.orEmpty(),
                        retryLabel = stringResource(R.string.common_retry), onRetry = { viewModel.onAction(AzkarAction.Retry) })
                    list.isEmpty() -> IhsanEmptyState(
                        title = stringResource(R.string.azkar_empty_title),
                        message = when {
                            searching -> stringResource(R.string.azkar_search_empty_message, state.searchQuery)
                            state.showFavoritesOnly -> stringResource(R.string.azkar_favorites_empty_message)
                            else -> stringResource(R.string.azkar_empty_message)
                        })
                    asList -> AzkarOverview(list, state.selectedCategory.takeUnless { state.showFavoritesOnly }, searching,
                        onOpen = { open(it.id, it.category) }, onReset = reset)
                    else -> key(state.selectedCategory, state.showFavoritesOnly, targetId) {
                        AzkarReader(
                            azkar = list,
                            category = state.selectedCategory.takeUnless { state.showFavoritesOnly },
                            startId = targetId,
                            fontSize = state.fontSize,
                            vibrate = state.isVibrationEnabled,
                            onAction = viewModel::onAction,
                            onReset = reset
                        )
                    }
                }
            }
        }
        IhsanMessageHost(messages, Modifier.align(Alignment.BottomCenter))
    }
}

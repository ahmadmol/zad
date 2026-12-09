package com.example.feature.hadith.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanSearchBar
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.component.shimmerEffect
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.hadith.domain.model.Hadith
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithScreen(
    viewModel: HadithViewModel = koinViewModel(),
    initialHadithId: Long? = null,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.queryState.collectAsStateWithLifecycle()
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var selectedHadith by rememberSaveable(initialHadithId) { mutableStateOf(initialHadithId) }
    val selectedHadithObj = remember(uiState.allHadiths, selectedHadith) {
        uiState.allHadiths.find { it.id == selectedHadith }
    }
    val closeSearch = {
        searchOpen = false
        viewModel.onAction(HadithAction.OnSearchQueryChanged(""))
    }
    BackHandler(enabled = selectedHadithObj != null || searchOpen) {
        if (selectedHadithObj != null) selectedHadith = null else closeSearch()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (selectedHadithObj != null) {
            HadithDetailsScreen(
                hadith = selectedHadithObj,
                onBack = { selectedHadith = null },
                onToggleFavorite = { viewModel.onAction(HadithAction.OnToggleFavorite(selectedHadithObj.id)) }
            )
            return@CompositionLocalProvider
        }
        Scaffold(
            topBar = {
                IhsanTopBar(
                    title = "الأحاديث النبوية",
                    onNavigateBack = onBack,
                    style = IhsanTopBarStyle.Surface,
                    actions = {
                        IconButton(onClick = { if (searchOpen) closeSearch() else searchOpen = true }) {
                            Icon(
                                if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                                stringResource(if (searchOpen) R.string.hadith_close_search else R.string.ui_hadith_screen_2e39d57b)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (searchOpen) {
                    IhsanSearchBar(
                        query = query,
                        onQueryChange = { viewModel.onAction(HadithAction.OnSearchQueryChanged(it)) },
                        placeholder = stringResource(R.string.ui_hadith_screen_2e39d57b),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).focusRequester(searchFocus)
                    )
                    LaunchedEffect(Unit) { searchFocus.requestFocus() }
                }

                CategoryChips(
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = { viewModel.onAction(HadithAction.OnCategorySelected(it)) }
                )

                uiState.actionError?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
                }
                if (uiState.error != null) {
                    com.example.designsystem.component.IhsanErrorState(stringResource(R.string.ui_hadith_screen_a5e65fe0), message = uiState.error,
                        retryLabel = "إعادة المحاولة", onRetry = { viewModel.onAction(HadithAction.Retry) })
                    return@Column
                }
                if (uiState.isLoading || query != uiState.searchQuery) {
                    HadithShimmerList()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (query.isBlank() && uiState.selectedCategory == null) {
                            uiState.hadithOfTheDay?.let { today ->
                                item(key = "daily_hadith") {
                                    Card(
                                        onClick = { selectedHadith = today.id },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.extraLarge,
                                        colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceWarm)
                                    ) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(stringResource(R.string.ui_hadith_screen_e5b85666),
                                                fontWeight = FontWeight.Bold, color = IhsanTheme.colors.goldContent)
                                            Text("« ${today.text} »", color = IhsanTheme.colors.textPrimary,
                                                style = IhsanTheme.readingTypography.devotional, maxLines = 2,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        if (uiState.hadiths.isEmpty()) {
                            item { Text(stringResource(if (query.isBlank() && uiState.selectedCategory == "المفضلة")
                                R.string.hadith_no_favorites else R.string.hadith_no_results),
                                style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 24.dp)) }
                        }
                        items(uiState.hadiths, key = { it.id }) { hadith ->
                            HadithCard(hadith = hadith, onToggleFavorite = {
                                viewModel.onAction(HadithAction.OnToggleFavorite(hadith.id))
                            }, onOpenDetails = { selectedHadith = hadith.id })
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun HadithShimmerList() {
    com.example.designsystem.component.IhsanSkeleton {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(5) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .shimmerEffect()
            )
        }
    }
    }
}

@Composable
fun CategoryChips(
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit
) {
    val categories = listOf("الكل", "المفضلة", "موسوعة الأحاديث")
    
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            val isSelected = (category == "الكل" && selectedCategory == null) || (category == selectedCategory)
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelected(if (category == "الكل") null else category) },
                label = { Text(category) },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = IhsanTheme.colors.surfaceElevated,
                    selectedContainerColor = IhsanTheme.colors.brand,
                    selectedLabelColor = IhsanTheme.colors.onBrand
                )
            )
        }
    }
}

@Composable
fun HadithCard(hadith: Hadith, onToggleFavorite: () -> Unit, onOpenDetails: () -> Unit) {
    Card(
        onClick = onOpenDetails,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, IhsanTheme.colors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "« ${hadith.text} »",
                style = IhsanTheme.readingTypography.devotional.copy(textAlign = TextAlign.Start),
                modifier = Modifier.weight(1f), maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (hadith.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (hadith.isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                        tint = if (hadith.isFavorite) IhsanTheme.colors.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
        }
    }
}

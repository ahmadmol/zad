package com.example.feature.hadith.presentation

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanSearchBar
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.component.shimmerEffect
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.hadith.domain.model.Hadith
import org.koin.androidx.compose.koinViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.example.feature.core.notification.UserMessageNotifier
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
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var selectedHadith by rememberSaveable(initialHadithId) { mutableStateOf(initialHadithId) }
    val selectedHadithObj by remember(uiState.hadiths, selectedHadith) {
        derivedStateOf { uiState.hadiths.find { it.id == selectedHadith } }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                IhsanTopBar(
                    title = "الأحاديث النبوية",
                    onNavigateBack = onBack,
                    style = IhsanTopBarStyle.Surface
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                IhsanSearchBar(
                    query = query,
                    onQueryChange = { viewModel.onAction(HadithAction.OnSearchQueryChanged(it)) },
                    placeholder = stringResource(R.string.ui_hadith_screen_2e39d57b),
                    modifier = Modifier.padding(16.dp)
                )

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
                // Hadith of the Day
                uiState.hadithOfTheDay?.let { today ->
                    Card(
                        onClick = { selectedHadith = today.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceWarm)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = stringResource(R.string.ui_hadith_screen_e5b85666), fontWeight = FontWeight.Bold, color = IhsanTheme.colors.goldContent)
                            Spacer(Modifier.height(8.dp))
                            Text(text = "« ${today.text} »", color = IhsanTheme.colors.textPrimary,
                                style = IhsanTheme.readingTypography.devotional, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }

                if (uiState.isLoading || query != uiState.searchQuery) {
                    HadithShimmerList()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.hadiths, key = { it.id }) { hadith ->
                            HadithCard(hadith = hadith, onToggleFavorite = {
                                viewModel.onAction(HadithAction.OnToggleFavorite(hadith.id))
                            }, onOpenDetails = { selectedHadith = hadith.id })
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }

    // Details sheet
    selectedHadithObj?.let { hadith ->
        HadithDetailsBottomSheet(hadith = hadith, onDismiss = { selectedHadith = null }, onCopied = {
            coroutineScope.launch {
                UserMessageNotifier.notify(context, "تم النسخ")
                snackbarHostState.showSnackbar("تم النسخ")
            }
        })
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
        modifier = Modifier.fillMaxWidth().clickable { onOpenDetails() },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, IhsanTheme.colors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = hadith.category,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (hadith.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (hadith.isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                        tint = if (hadith.isFavorite) IhsanTheme.colors.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "« ${hadith.text} »",
                style = IhsanTheme.readingTypography.devotional.copy(textAlign = TextAlign.Start),
                modifier = Modifier.fillMaxWidth(), maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.ui_hadith_details_bottom_sheet_03289ffc, hadith.narrator),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "المصدر: ${hadith.source}",
                        style = MaterialTheme.typography.bodySmall,
                        color = IhsanTheme.colors.accentContent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

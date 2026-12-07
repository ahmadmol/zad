package com.example.feature.quran.presentation

import com.example.designsystem.theme.IhsanTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanActionCard
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanSearchBar
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.component.IhsanArchIcon
import com.example.designsystem.component.IhsanBentoProgress
import com.example.designsystem.component.IhsanBentoTile
import com.example.designsystem.component.IhsanBentoTone
import com.example.designsystem.component.IhsanHeaderAction
import com.example.designsystem.component.ihsanArchShape
import com.example.designsystem.component.shimmerEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.res.painterResource
import com.example.feature.R
import com.example.designsystem.R as DesignR
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranListScreen(
    state: QuranUiState,
    onSurahClick: (Int, Int?) -> Unit,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onBack: () -> Unit,
    onMemorization: () -> Unit = {},
    onReadingJourney: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    var showGoToSheet by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = isSearchActive && !showGoToSheet) {
        isSearchActive = false
        onClearSearch()
    }

    Scaffold(
        topBar = {
            if (isSearchActive) {
                TopAppBar(
                    title = {
                        IhsanSearchBar(
                            query = state.searchQuery,
                            onQueryChange = onSearch,
                            placeholder = stringResource(R.string.ui_quran_list_screen_d32145f5),
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { 
                            isSearchActive = false
                            onClearSearch()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.ui_quran_list_screen_0f4a9563))
                        }
                    }
                )
            } else {
                IhsanTopBar(
                    title = "القرآن الكريم",
                    onNavigateBack = onBack,
                    style = IhsanTopBarStyle.Surface,
                    actions = {
                        IhsanHeaderAction(ImageVector.vectorResource(DesignR.drawable.ihsan_icon_search), "بحث", { isSearchActive = true })
                        IhsanHeaderAction(ImageVector.vectorResource(DesignR.drawable.ihsan_icon_list), stringResource(R.string.ui_quran_go_to_sheet_ca9c7ff5), { showGoToSheet = true })
                    }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (!isSearchActive) {
                val labels = listOf(
                    stringResource(R.string.ui_quran_list_screen_b290cdd2),
                    stringResource(R.string.ui_fahm_saved_screen_9310b24a),
                    stringResource(R.string.ui_quran_list_screen_9be50e1c)
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    labels.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                            icon = {},
                            label = { Text(label, textAlign = TextAlign.Center) }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.isLoading && state.surahs.isEmpty() && !isSearchActive) {
                    QuranShimmerList()
                } else if (state.errorMessage != null && state.surahs.isEmpty() && !isSearchActive) {
                    IhsanErrorState(title = stringResource(R.string.ui_quran_list_screen_481ab2aa), message = state.errorMessage,
                        modifier = Modifier.align(Alignment.Center), onRetry = onRetry)
                } else if (isSearchActive) {
                    if (state.isLoading) {
                        QuranShimmerList()
                    } else if (state.errorMessage != null) {
                        IhsanErrorState(title = "تعذر البحث", message = state.errorMessage,
                            modifier = Modifier.align(Alignment.Center), retryLabel = "إعادة المحاولة",
                            onRetry = { onSearch(state.searchQuery) })
                    } else if (state.searchResults.isEmpty() && state.searchQuery.isNotBlank()) {
                        IhsanEmptyState(title = "لا توجد نتائج", message = stringResource(R.string.ui_quran_list_screen_8f9fed99),
                            modifier = Modifier.align(Alignment.Center), primaryActionLabel = stringResource(R.string.ui_quran_list_screen_2d8ed610),
                            onPrimaryAction = onClearSearch)
                    } else if (state.searchQuery.isBlank()) {
                        IhsanEmptyState(title = stringResource(R.string.ui_quran_list_screen_0c91dde5), message = stringResource(R.string.ui_quran_list_screen_6f209ee7),
                            icon = Icons.Default.Search, modifier = Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.searchResults, key = { "${it.surahId}:${it.verseNumber}" }) { verse ->
                                val surahName = state.surahs.find { it.id == verse.surahId }?.name ?: ""
                                IhsanActionCard(
                                    title = stringResource(R.string.ui_quran_list_screen_4bc66af5, surahName, verse.verseNumber),
                                    subtitle = verse.text,
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    onClick = { onSurahClick(verse.surahId, verse.verseNumber) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    if (selectedTab == 0) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "reading_introduction") {
                                QuranBentoReading(state, onSurahClick)
                            }
                            item {
                                IhsanActionCard(title = stringResource(R.string.ui_quran_list_screen_eafd5f14),
                                    subtitle = stringResource(R.string.ui_quran_list_screen_65e22dbb),
                                    icon = Icons.Default.Bookmark, onClick = onReadingJourney)
                            }
                            item {
                                IhsanActionCard(title = stringResource(R.string.ui_quran_list_screen_d43e6e6d), subtitle = stringResource(R.string.ui_quran_list_screen_7c8f9c74),
                                    icon = Icons.Default.Bookmark, onClick = onMemorization)
                            }
                            item {
                                KhatmaProgressCard(progress = state.khatmaProgress)
                            }

                            item { Text(stringResource(R.string.ui_quran_list_screen_26668aca), style = MaterialTheme.typography.headlineSmall) }
                            items(state.surahs, key = { it.id }) { surah ->
                                val readingProgress = state.surahReadingProgress[surah.id]
                                val lastAyah = state.lastRead
                                    ?.takeIf { it.first.id == surah.id }
                                    ?.second
                                val subtitle = buildString {
                                    append("${surah.revelationType} • ${surah.totalVerses} آية")
                                    if (lastAyah != null) {
                                        append(" • وصلت للآية $lastAyah")
                                    }
                                }
                                QuranIndexTile(surah.id, surah.name, subtitle, readingProgress) {
                                    onSurahClick(surah.id, lastAyah)
                                }
                            }
                        }
                    } else if (selectedTab == 2) {
                        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(com.example.feature.quran.domain.model.QuranNavigation.juzStarts.withIndex().toList()) { (index, start) ->
                                val surah = state.surahs.firstOrNull { it.id == start.first }
                                IhsanActionCard(title = stringResource(R.string.ui_mushaf_page_762b15ea, index + 1), subtitle = stringResource(R.string.ui_quran_list_screen_23f79b15, surah?.name.orEmpty(), start.second),
                                    icon = Icons.AutoMirrored.Filled.MenuBook, onClick = { onSurahClick(start.first, start.second) }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    } else {
                        if (state.bookmarks.isEmpty()) {
                            IhsanEmptyState(title = stringResource(R.string.ui_quran_list_screen_68b51ea1), message = stringResource(R.string.ui_quran_list_screen_190c4dae),
                                icon = Icons.Default.Bookmark, modifier = Modifier.align(Alignment.Center),
                                primaryActionLabel = stringResource(R.string.ui_quran_list_screen_9e0ac23e), onPrimaryAction = { selectedTab = 0 })
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.bookmarks, key = { it.id }) { bookmark ->
                                    IhsanBentoTile(Modifier.fillMaxWidth(), radius = 20.dp,
                                        onClick = { onSurahClick(bookmark.surahId, bookmark.verseNumber) }) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(painterResource(DesignR.drawable.ihsan_icon_bookmark), null, Modifier.size(18.dp), IhsanTheme.colors.goldContent)
                                            Text(stringResource(R.string.ui_quran_list_screen_c8db782e, bookmark.surahName, bookmark.verseNumber), style = MaterialTheme.typography.bodySmall,
                                                color = IhsanTheme.colors.textSecondary)
                                        }
                                        Text(bookmark.text, style = IhsanTheme.readingTypography.devotional,
                                            maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        Text(stringResource(R.string.ui_quran_list_screen_bb18dc43), style = MaterialTheme.typography.labelMedium, color = IhsanTheme.colors.accentContent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showGoToSheet) {
            QuranGoToSheet(
                surahs = state.surahs,
                onDismiss = { showGoToSheet = false },
                onNavigate = { surahId, ayahNumber ->
                    showGoToSheet = false
                    onSurahClick(surahId, ayahNumber)
                }
            )
        }
    }
}

@Composable
private fun QuranBentoReading(state: QuranUiState, open: (Int, Int?) -> Unit) {
    val colors = IhsanTheme.colors
    val lastRead = state.lastRead
    val surah = lastRead?.first
    val ayah = lastRead?.second
    val progress = if (surah != null && ayah != null && surah.totalVerses > 0) ayah.toFloat() / surah.totalVerses else null
    IhsanBentoTile(
        modifier = Modifier.fillMaxWidth(),
        tone = IhsanBentoTone.Brand,
        radius = 28.dp,
        onClick = if (surah == null) null else { { open(surah.id, ayah) } }
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(if (surah == null) R.string.home_quran_start_title else R.string.home_quran_continue_title),
                    color = colors.goldOnBrand, style = MaterialTheme.typography.labelMedium)
                Text(surah?.name ?: stringResource(R.string.ui_quran_list_screen_b9e7af03), style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (surah != null) "الآية $ayah من ${surah.totalVerses}" else stringResource(R.string.ui_quran_list_screen_4c37c588),
                    color = colors.onBrandMuted, style = MaterialTheme.typography.bodySmall
                )
            }
            IhsanArchIcon(DesignR.drawable.ihsan_icon_quran, size = 52.dp)
        }
        progress?.let {
            Text(stringResource(R.string.ui_quran_list_screen_67db09ab, (it.coerceIn(0f, 1f) * 100).roundToInt()), style = MaterialTheme.typography.labelMedium, color = colors.onBrand)
            IhsanBentoProgress(it, color = colors.goldAccent, track = colors.onBrand.copy(alpha = .24f))
        }
    }
}

@Composable
private fun QuranIndexTile(number: Int, name: String, subtitle: String, progress: Float?, open: () -> Unit) {
    val colors = IhsanTheme.colors
    IhsanBentoTile(Modifier.fillMaxWidth(), radius = 14.dp, contentPadding = 12.dp, onClick = open) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = ihsanArchShape(16.dp), color = colors.surfaceElevated, contentColor = colors.goldContent,
                border = BorderStroke(1.dp, colors.goldAccent)) {
                Box(Modifier.defaultMinSize(minWidth = 34.dp, minHeight = 42.dp).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                    Text(number.toString(), style = MaterialTheme.typography.labelMedium)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("سورة $name", style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        if (progress != null && progress > 0f) IhsanBentoProgress(progress)
    }
}

@Composable
private fun QuranShimmerList() {
    com.example.designsystem.component.IhsanSkeleton {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(8) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .shimmerEffect()
            )
        }
    }
    }
}

@Composable
fun KhatmaProgressCard(progress: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.ui_quran_list_screen_bd0d95d9),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${progress.toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (IhsanTheme.isDark) IhsanTheme.colors.textBody else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (IhsanTheme.isDark) IhsanTheme.colors.textBody else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.ui_quran_list_screen_52101903),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

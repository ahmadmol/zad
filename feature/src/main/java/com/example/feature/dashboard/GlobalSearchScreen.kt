package com.example.feature.dashboard

import com.example.feature.dashboard.presentation.SearchResultKind
import com.example.feature.dashboard.presentation.GlobalLearningSearchViewModel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.R
import com.example.feature.asma.presentation.AsmaAction
import com.example.feature.asma.presentation.AsmaViewModel
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.azkar.presentation.AzkarViewModel
import com.example.feature.duas.presentation.DuaAction
import com.example.feature.duas.presentation.DuaViewModel
import com.example.feature.ehsan.presentation.EhsanViewModel
import com.example.feature.hadith.presentation.HadithAction
import com.example.feature.hadith.presentation.HadithViewModel
import com.example.feature.quran.presentation.QuranAction
import com.example.feature.quran.presentation.QuranViewModel
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource

internal val DeepTeal: Color
    @Composable get() = IhsanTheme.colors.accentContent

internal val SoftMint: Color
    @Composable get() = IhsanTheme.colors.surfaceMint

internal val SoftMintBorder: Color
    @Composable get() = IhsanTheme.colors.borderSubtle

internal enum class SearchCategory(val title: String, val iconRes: Int) {
    HADITH("الأحاديث", R.drawable.ic_search_hadith),
    DUA("الأدعية", R.drawable.ic_search_dua),
    AZKAR("الأذكار", R.drawable.ic_search_azkar),
    QURAN("القرآن", R.drawable.ic_search_quran),
    EHSAN("مجتمع إحسان", R.drawable.ic_search_ehsan),
    ASMA("أسماء الله الحسنى", R.drawable.ic_search_asma),
    TASBIH("التسبيح", R.drawable.ic_search_tasbih),
    VIDEOS("الدروس والفيديو", android.R.drawable.ic_media_play),
    PRAYER("الصلاة", R.drawable.ihsan_icon_prayer)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun GlobalSearchScreen(
    onBack: () -> Unit,
    onNavigateToQuran: (Int, Int?) -> Unit,
    onNavigateToDua: (Long) -> Unit,
    onNavigateToDuaLibrary: () -> Unit,
    onOpenResult: (SearchResultKind, String) -> Unit,
    onNavigateToAzkar: () -> Unit = {},
    onNavigateToHadith: () -> Unit = {},
    onNavigateToAsma: () -> Unit = {},
    onNavigateToPrayer: () -> Unit = {},
    onNavigateToQibla: () -> Unit = {},
    onNavigateToDonations: () -> Unit = {},
    onNavigateToLive: () -> Unit = {},
    quranViewModel: QuranViewModel = koinViewModel(),
    duaViewModel: DuaViewModel = koinViewModel(),
    azkarViewModel: AzkarViewModel = koinViewModel(),
    hadithViewModel: HadithViewModel = koinViewModel(),
    asmaViewModel: AsmaViewModel = koinViewModel(),
    ehsanViewModel: EhsanViewModel = koinViewModel(),
    learningViewModel: GlobalLearningSearchViewModel = koinViewModel(),
    onOpenService: (String) -> Unit = {}
) {
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var selectedCategoryFilter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<SearchCategory?>(null) }

    val quranState by quranViewModel.uiState.collectAsStateWithLifecycle()
    val duaState by duaViewModel.uiState.collectAsStateWithLifecycle()
    val azkarState by azkarViewModel.uiState.collectAsStateWithLifecycle()
    val hadithState by hadithViewModel.uiState.collectAsStateWithLifecycle()
    val asmaState by asmaViewModel.uiState.collectAsStateWithLifecycle()
    val ehsanState by ehsanViewModel.uiState.collectAsStateWithLifecycle()
    val learningState by learningViewModel.uiState.collectAsStateWithLifecycle()
    val learningHits = learningState.hits

    val focusManager = LocalFocusManager.current
    val isDark = IhsanTheme.isDark

    LaunchedEffect(query) {
        if (query.isBlank()) selectedCategoryFilter = null
        learningViewModel.search(query)
        run {
            quranViewModel.onAction(QuranAction.Search(query))
            duaViewModel.onAction(DuaAction.OnSearchQueryChanged(query))
            azkarViewModel.onAction(AzkarAction.OnSearchQueryChanged(query))
            hadithViewModel.onAction(HadithAction.OnSearchQueryChanged(query))
            asmaViewModel.onAction(AsmaAction.OnSearchQueryChange(query))
            ehsanViewModel.onTypeChange("ALL")
            ehsanViewModel.onSearchQueryChange(query)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = IhsanTheme.colors.surfaceBase,
            topBar = {
                com.example.designsystem.component.IhsanTopBar(
                    title = "البحث", subtitle = stringResource(R.string.ui_global_search_screen_a2d5d7c5),
                    style = com.example.designsystem.component.IhsanTopBarStyle.Hero,
                    onNavigateBack = onBack,
                    bottomContent = {
                        com.example.designsystem.component.IhsanSearchBar(
                            query = query, onQueryChange = { query = it }, placeholder = stringResource(R.string.ui_global_search_screen_f93512ec),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }))
                    })
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (query.isBlank()) {
                    // Default Landing View (Categories Grid + Popular Searches + Tip)
                    GlobalSearchLanding(
                        isDark = isDark,
                        onCategoryClick = { category ->
                            when (category) {
                                SearchCategory.QURAN -> onOpenService("quran")
                                SearchCategory.DUA -> onNavigateToDuaLibrary()
                                SearchCategory.AZKAR -> onNavigateToAzkar()
                                SearchCategory.HADITH -> onNavigateToHadith()
                                SearchCategory.EHSAN -> onNavigateToDonations()
                                SearchCategory.ASMA -> onNavigateToAsma()
                                SearchCategory.TASBIH -> onOpenResult(SearchResultKind.TASBIH, "")
                                SearchCategory.VIDEOS -> { selectedCategoryFilter = SearchCategory.VIDEOS; query = "حلقة" }
                                SearchCategory.PRAYER -> onNavigateToPrayer()
                            }
                        },
                        onSuggestionClick = { suggestion ->
                            if (suggestion == "المسجد الحرام بث مباشر") onNavigateToLive() else query = suggestion
                        }
                    )
                } else {
                    // Category Filter Row
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            val isAllSelected = selectedCategoryFilter == null
                            FilterChip(
                                selected = isAllSelected,
                                onClick = { selectedCategoryFilter = null },
                                label = { Text(stringResource(R.string.category_all)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IhsanTheme.colors.selectedContainer,
                                    selectedLabelColor = IhsanTheme.colors.selectedContent,
                                    selectedLeadingIconColor = IhsanTheme.colors.selectedContent
                                )
                            )
                        }
                        items(SearchCategory.entries) { category ->
                            val isSelected = selectedCategoryFilter == category
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategoryFilter = if (isSelected) null else category
                                },
                                leadingIcon = {
                                    SearchSymbol(category.iconRes, Modifier.size(16.dp))
                                },
                                label = { Text(category.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IhsanTheme.colors.selectedContainer,
                                    selectedLabelColor = IhsanTheme.colors.selectedContent,
                                    selectedLeadingIconColor = IhsanTheme.colors.selectedContent
                                )
                            )
                        }
                    }

                    // Active Search Results List
                    val filter = selectedCategoryFilter
                    val services = remember(query, filter) {
                        com.example.feature.dashboard.presentation.components.matchingServices(query)
                            .filter { it.route != "search" && (filter == null ||
                                filter == SearchCategory.PRAYER && it.route in listOf("prayer", "prayer_journal", "qibla", "mosques", "reminders")) }
                            .flatMap {
                                if (it.route == "live_chooser") listOf(
                                    it.copy(title = "بث المسجد الحرام", route = "haram"),
                                    it.copy(title = "بث المسجد النبوي", route = "nabawi")
                                ) else listOf(it)
                            }
                    }
                    // Each repository emits independently. Never count an unfiltered or stale
                    // library as a result while its new query is still being processed.
                    val quranResults = quranState.searchResults.takeIf { quranState.searchQuery == query && !quranState.isSearching }.orEmpty().distinctBy { it.surahId to it.verseNumber }
                    val duaResults = duaState.duas.takeIf { duaState.searchQuery == query }.orEmpty().distinctBy { it.id }
                    val hadithResults = if (hadithState.searchQuery == query && hadithState.error == null) hadithState.hadiths.distinctBy { it.id } else emptyList()
                    val asmaResults = asmaState.searchResults.takeIf { asmaState.searchQuery == query }.orEmpty().distinctBy { it.id }
                    // Arabic normalization over every row is not free; only redo it when its inputs change.
                    val communityResults = remember(ehsanState.filteredDonations, query) {
                        ehsanState.filteredDonations.filter {
                            com.example.feature.core.search.ArabicSearch.matches(it.title + " " + it.description, query)
                        }.distinctBy { it.id }
                    }
                    val visibleAzkar = remember(azkarState.azkarList, query, filter) {
                        azkarState.azkarList.filter {
                            (filter != SearchCategory.TASBIH || it.category == "تسبيح") &&
                                com.example.feature.core.search.ArabicSearch.matches(it.category + " " + it.text, query)
                        }.distinctBy { it.id }
                    }
                    val learningResults = learningHits.filter { it.query == query.trim() }.distinctBy { it.kind to it.id }
                    val showLearning = (filter == null || filter == SearchCategory.VIDEOS) && learningResults.isNotEmpty()
                    val showQuran = (filter == null || filter == SearchCategory.QURAN) && quranResults.isNotEmpty()
                    val showDua = (filter == null || filter == SearchCategory.DUA) && duaResults.isNotEmpty()
                    val showAzkar = (filter == null || filter == SearchCategory.AZKAR || filter == SearchCategory.TASBIH) && visibleAzkar.isNotEmpty()
                    val showHadith = (filter == null || filter == SearchCategory.HADITH) && hadithResults.isNotEmpty()
                    val showAsma = (filter == null || filter == SearchCategory.ASMA) && asmaResults.isNotEmpty()
                    val showEhsan = (filter == null || filter == SearchCategory.EHSAN) && communityResults.isNotEmpty()

                    val hasAnyResult = services.isNotEmpty() || showQuran || showDua || showAzkar || showHadith || showAsma || showEhsan || showLearning

                    val resultCount = services.size + (if (showQuran) quranResults.size else 0) +
                        (if (showDua) duaResults.size else 0) + (if (showAzkar) visibleAzkar.size else 0) +
                        (if (showHadith) hadithResults.size else 0) + (if (showAsma) asmaResults.size else 0) +
                        (if (showEhsan) communityResults.size else 0) + (if (showLearning) learningResults.size else 0)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.ui_global_search_screen_912ef062), Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal)
                        Text("($resultCount)", fontSize = 12.sp, color = IhsanTheme.colors.textSecondary)
                    }

                    val errors = listOfNotNull(
                        quranState.errorMessage?.takeIf { filter == null || filter == SearchCategory.QURAN }?.let { "القرآن: $it" to { quranViewModel.onAction(QuranAction.Search(query)) } },
                        duaState.errorMessage?.takeIf { filter == null || filter == SearchCategory.DUA }?.let { "الأدعية: $it" to { duaViewModel.onAction(DuaAction.Refresh) } },
                        azkarState.error?.takeIf { filter == null || filter == SearchCategory.AZKAR || filter == SearchCategory.TASBIH }?.let { "الأذكار: $it" to { azkarViewModel.onAction(AzkarAction.Retry) } },
                        hadithState.error?.takeIf { filter == null || filter == SearchCategory.HADITH }?.let { "الأحاديث: $it" to { hadithViewModel.onAction(HadithAction.Retry) } },
                        asmaState.error?.takeIf { filter == null || filter == SearchCategory.ASMA }?.let { "الأسماء: $it" to { asmaViewModel.onAction(AsmaAction.OnRetry) } },
                        ehsanState.error?.takeIf { filter == null || filter == SearchCategory.EHSAN }?.let { "المجتمع: $it" to { ehsanViewModel.retry() } })
                    errors.forEach { (message, retry) ->
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
                        TextButton(onClick = retry) { Text(stringResource(R.string.prayer_retry_location)) }
                    }
                    if ((filter == null || filter == SearchCategory.VIDEOS) && learningState.failedSources.isNotEmpty()) {
                        com.example.feature.learning.presentation.components.LearningActionError(
                            "تعذر قراءة: ${learningState.failedSources.joinToString("، ")}. نتائج المصادر الأخرى متاحة.", learningViewModel::retry)
                    }
                    if ((filter == null || filter == SearchCategory.VIDEOS) && learningState.isLoading) {
                        Text(stringResource(R.string.ui_global_search_screen_6089a581), color = IhsanTheme.colors.textSecondary)
                    }
                    if (!hasAnyResult) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = if (isDark) IhsanTheme.colors.textDisabled else Color.Gray.copy(alpha = 0.4f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (errors.isNotEmpty() || learningState.failedSources.isNotEmpty()) stringResource(R.string.ui_global_search_screen_576648b1) else if (learningState.isLoading) "البحث قيد التحميل" else "لا توجد نتائج مطابقة للكلمات المدخلة",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.ui_global_search_screen_7c38dd0c),
                                fontSize = 13.sp,
                                color = if (isDark) IhsanTheme.colors.textSecondary else Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = com.example.designsystem.component.ihsanListContentPadding(top = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(services, key = { "service_" + it.route }) { service ->
                                androidx.compose.material3.OutlinedCard(
                                    onClick = { onOpenService(service.route) }, modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(service.icon, null, tint = IhsanTheme.colors.accentContent)
                                        Text(service.title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                        Text("خدمة", color = IhsanTheme.colors.textSecondary)
                                    }
                                }
                            }
                            if (showQuran) {
                                item { SearchCategoryHeader("القرآن الكريم", R.drawable.ic_search_quran, isDark) }
                                items(quranResults, key = { "quran_${it.surahId}_${it.verseNumber}" }) { verse ->
                                    val chapter = quranState.surahs.firstOrNull { it.id == verse.surahId }
                                    val isChapterHit = verse.verseNumber == 1 && chapter != null &&
                                        com.example.feature.quran.domain.model.QuranSearch.matchesSurah(chapter.name, query)
                                    SearchResultCard(
                                        tag = if (isChapterHit) "سورة" else "آية قرآنية",
                                        title = if (isChapterHit) "سورة ${chapter!!.name}" else verse.text,
                                        subtitle = "سورة ${quranState.surahs.firstOrNull { it.id == verse.surahId }?.name ?: verse.surahId} - الآية ${verse.verseNumber}",
                                        iconRes = R.drawable.ic_search_quran,
                                        isDark = isDark,
                                        onClick = { onNavigateToQuran(verse.surahId, verse.verseNumber) }
                                    )
                                }
                            }

                            if (showDua) {
                                item { SearchCategoryHeader("الأدعية المأثورة", R.drawable.ic_search_dua, isDark) }
                                items(duaResults, key = { "dua_${it.id}" }) { dua ->
                                    SearchResultCard(
                                        tag = "دعاء",
                                        title = dua.title,
                                        subtitle = dua.text,
                                        iconRes = R.drawable.ic_search_dua,
                                        isDark = isDark,
                                        onClick = { onNavigateToDua(dua.id) }
                                    )
                                }
                            }

                            if (showAzkar) {
                                item { SearchCategoryHeader(stringResource(R.string.ui_global_search_screen_7d194f12), R.drawable.ic_search_azkar, isDark) }
                                items(visibleAzkar, key = { "zikr_${it.id}" }) { zikr ->
                                    SearchResultCard(
                                        tag = "ذكر",
                                        title = zikr.category,
                                        subtitle = zikr.text,
                                        iconRes = R.drawable.ic_search_azkar,
                                        isDark = isDark,
                                        onClick = { onOpenResult(SearchResultKind.ZIKR, zikr.id.toString()) }
                                    )
                                }
                            }

                            if (showHadith) {
                                item { SearchCategoryHeader("الأحاديث النبوية", R.drawable.ic_search_hadith, isDark) }
                                items(hadithResults, key = { "hadith_${it.id}" }) { hadith ->
                                    SearchResultCard(
                                        tag = "حديث نبوي",
                                        title = hadith.text,
                                        subtitle = hadith.narrator.ifBlank { "حديث مأثور" },
                                        iconRes = R.drawable.ic_search_hadith,
                                        isDark = isDark,
                                        onClick = { onOpenResult(SearchResultKind.HADITH, hadith.id.toString()) }
                                    )
                                }
                            }

                            if (showAsma) {
                                item { SearchCategoryHeader(stringResource(R.string.asma_hero_title), R.drawable.ic_search_asma, isDark) }
                                items(asmaResults, key = { "asma_${it.id}" }) { allahName ->
                                    SearchResultCard(
                                        tag = "اسم من أسماء الله الحسنى",
                                        title = allahName.name,
                                        subtitle = allahName.explanation,
                                        iconRes = R.drawable.ic_search_asma,
                                        isDark = isDark,
                                        onClick = { onOpenResult(SearchResultKind.ASMA, allahName.id.toString()) }
                                    )
                                }
                            }

                            if (showLearning) {
                                item { SearchCategoryHeader(stringResource(R.string.ui_global_search_screen_b4529d65), android.R.drawable.ic_media_play, isDark) }
                                items(learningResults, key = { "learn_${it.kind}_${it.id}" }) { hit -> SearchResultCard(tag = hit.source, title = hit.title,
                                    subtitle = stringResource(R.string.ui_global_search_screen_35e00631), iconRes = android.R.drawable.ic_media_play,
                                    isDark = isDark, onClick = { onOpenResult(hit.kind, hit.id) }) }
                            }

                            if (showEhsan) {
                                item { SearchCategoryHeader(stringResource(R.string.ui_global_search_screen_ac6d9d80), R.drawable.ic_search_ehsan, isDark) }
                                items(communityResults, key = { "ehsan_${it.id}" }) { donation ->
                                    SearchResultCard(
                                        tag = if (donation.origin == "DEMO") stringResource(R.string.ui_global_search_screen_bf788061) else "سجل محلي",
                                        title = donation.title,
                                        subtitle = donation.description,
                                        iconRes = R.drawable.ic_search_ehsan,
                                        isDark = isDark,
                                        onClick = { onOpenResult(SearchResultKind.COMMUNITY, donation.id.toString()) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

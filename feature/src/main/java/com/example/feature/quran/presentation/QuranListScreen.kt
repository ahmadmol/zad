package com.example.feature.quran.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanArchIcon
import com.example.designsystem.component.IhsanBentoTile
import com.example.designsystem.component.IhsanBentoTone
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanPill
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.IhsanSearchBar
import com.example.designsystem.component.IhsanSegmentedChoice
import com.example.designsystem.component.IhsanSkeleton
import com.example.designsystem.component.shimmerEffect
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.util.arabic
import com.example.feature.quran.domain.model.QuranNavigation
import com.example.feature.quran.domain.model.Surah
import kotlin.math.roundToInt
import com.example.designsystem.R as DesignR

/** Index of the mushaf: one search box for surahs, ayahs and pages, then the three ways to browse. */
@Composable
fun QuranListScreen(
    state: QuranUiState,
    onSurahClick: (Int, Int?) -> Unit,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onMemorization: () -> Unit = {},
    onReadingJourney: () -> Unit = {},
    onRetry: () -> Unit = {},
    onResumeRecitation: () -> Unit = {}
) {
    var showGoTo by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val searching = state.searchQuery.isNotBlank()
    val anchors = rememberPageAnchors()
    val list = rememberLazyListState()
    val pageOf: (Int, Int) -> Int? = { surah, ayah -> anchors?.pageNumberFor(surah, ayah) }
    BackHandler(enabled = searching && !showGoTo, onBack = onClearSearch)
    LaunchedEffect(searching) { list.scrollToItem(0) }

    Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().statusBarsPadding()) {
            IhsanScreenTitle(stringResource(R.string.quran_tab_title)) {
                IhsanPill(stringResource(R.string.quran_juz_and_page), { showGoTo = true })
            }
            IhsanSearchBar(
                query = state.searchQuery,
                onQueryChange = onSearch,
                onClear = onClearSearch,
                placeholder = stringResource(R.string.quran_search_hint),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)
            )
        }
        when {
            state.isLoading && state.surahs.isEmpty() -> QuranShimmerList()
            state.errorMessage != null && state.surahs.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IhsanErrorState(title = stringResource(R.string.ui_quran_list_screen_481ab2aa), message = state.errorMessage, onRetry = onRetry)
            }
            else -> LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)
            ) {
                if (searching) searchResults(state, anchors, pageOf, onSurahClick, onSearch)
                else {
                    item(key = "continue") { QuranContinue(state, pageOf, onSurahClick) }
                    val recitation = state.lastRecitation
                    val recited = state.surahs.firstOrNull { it.id == recitation?.surahId }
                    if (recitation != null && recited != null) item(key = "continue_recitation") {
                        IhsanBentoTile(Modifier.padding(top = 10.dp).fillMaxWidth(), contentPadding = 12.dp, onClick = onResumeRecitation) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(painterResource(DesignR.drawable.ihsan_icon_headphones), null, tint = IhsanTheme.colors.accentContent)
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.quran_continue_recitation), style = MaterialTheme.typography.titleSmall)
                                    Text("${recited.name}، الآية ${recitation.verseNumber.arabic()}", style = MaterialTheme.typography.bodySmall,
                                        color = IhsanTheme.colors.textSecondary)
                                }
                                Icon(painterResource(DesignR.drawable.ihsan_icon_play), null, Modifier.size(20.dp), tint = IhsanTheme.colors.accentContent)
                            }
                        }
                    }
                    item(key = "tools") {
                        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IhsanPill(stringResource(R.string.quran_reading_plan), onReadingJourney, Modifier.weight(1f, fill = false),
                                icon = DesignR.drawable.ihsan_icon_check)
                            IhsanPill(stringResource(R.string.quran_memorization), onMemorization, Modifier.weight(1f, fill = false),
                                icon = DesignR.drawable.ihsan_icon_repeat)
                        }
                    }
                    item(key = "tabs") {
                        IhsanSegmentedChoice(
                            listOf(stringResource(R.string.ui_quran_list_screen_b290cdd2), stringResource(R.string.ui_quran_list_screen_9be50e1c),
                                stringResource(R.string.ui_fahm_saved_screen_9310b24a)),
                            tab, { tab = it }, Modifier.padding(bottom = 10.dp)
                        )
                    }
                    when (tab) {
                        0 -> surahRows(state.surahs, pageOf) { surah ->
                            onSurahClick(surah.id, state.lastRead?.takeIf { it.first.id == surah.id }?.second)
                        }
                        1 -> itemsIndexed(QuranNavigation.juzStarts) { index, (surahId, ayah) ->
                            GroupedRow(index, QuranNavigation.juzStarts.size, { onSurahClick(surahId, ayah) }) {
                                Text("الجزء ${(index + 1).arabic()}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Text("${state.surahs.firstOrNull { it.id == surahId }?.name.orEmpty()}، ${ayah.arabic()}",
                                    style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                            }
                        }
                        else -> if (state.bookmarks.isEmpty()) item(key = "no_bookmarks") {
                            IhsanEmptyState(title = stringResource(R.string.quran_no_bookmarks), message = stringResource(R.string.quran_no_bookmarks_hint),
                                icon = ImageVector.vectorResource(DesignR.drawable.ihsan_icon_bookmark))
                        } else itemsIndexed(state.bookmarks, key = { _, it -> it.id }) { index, mark ->
                            AyahRow(index, state.bookmarks.size, mark.text, "${mark.surahName}، ${mark.verseNumber.arabic()}") {
                                onSurahClick(mark.surahId, mark.verseNumber)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoTo) {
        val current = state.lastRead
        QuranGoToSheet(
            surahs = state.surahs,
            anchors = anchors,
            currentPage = current?.let { pageOf(it.first.id, it.second) } ?: 1,
            onDismiss = { showGoTo = false },
            onNavigate = { surahId, ayah -> showGoTo = false; onSurahClick(surahId, ayah) }
        )
    }
}

private fun LazyListScope.searchResults(
    state: QuranUiState,
    anchors: List<Pair<Int, Int>>?,
    pageOf: (Int, Int) -> Int?,
    onOpen: (Int, Int?) -> Unit,
    onSearch: (String) -> Unit
) {
    val shortcuts = quranShortcuts(state.searchQuery, state.surahs)
    val page = shortcuts.page
    val start = page?.let { anchors?.getOrNull(it - 1) }
    if (page != null && start != null) item(key = "page") {
        DirectRow("صفحة ${page.arabic()}") { onOpen(start.first, start.second) }
    }
    shortcuts.ayah?.let { (surah, ayah) -> item(key = "ayah") {
        DirectRow("سورة ${surah.name}، الآية ${ayah.arabic()}") { onOpen(surah.id, ayah) }
    } }
    surahRows(shortcuts.surahs, pageOf) { onOpen(it.id, null) }
    val verses = state.searchResults
    when {
        state.isLoading || state.isSearching -> item(key = "searching") {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 16.dp), color = IhsanTheme.colors.accentContent)
        }
        state.errorMessage != null -> item(key = "search_error") {
            IhsanErrorState(title = "تعذر البحث", message = state.errorMessage, onRetry = { onSearch(state.searchQuery) })
        }
        verses.isNotEmpty() -> {
            item(key = "ayahs_title") {
                Text(stringResource(R.string.quran_in_ayahs), Modifier.padding(top = 14.dp, bottom = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium, color = IhsanTheme.colors.textPrimary)
            }
            itemsIndexed(verses, key = { _, it -> "${it.surahId}:${it.verseNumber}" }) { index, verse ->
                AyahRow(index, verses.size, verse.text,
                    "${state.surahs.firstOrNull { it.id == verse.surahId }?.name.orEmpty()}، ${verse.verseNumber.arabic()}") {
                    onOpen(verse.surahId, verse.verseNumber)
                }
            }
        }
        shortcuts.isEmpty -> item(key = "nothing") {
            IhsanEmptyState(title = "لا نتائج لـ«${state.searchQuery.trim()}»", message = stringResource(R.string.quran_search_empty_hint),
                icon = ImageVector.vectorResource(DesignR.drawable.ihsan_icon_search))
        }
    }
}

private fun LazyListScope.surahRows(surahs: List<Surah>, pageOf: (Int, Int) -> Int?, onOpen: (Surah) -> Unit) {
    itemsIndexed(surahs, key = { _, it -> "surah_${it.id}" }) { index, surah ->
        GroupedRow(index, surahs.size, { onOpen(surah) }) {
            Text(surah.id.arabic(), Modifier.widthIn(min = 32.dp), style = MaterialTheme.typography.titleSmall, color = IhsanTheme.colors.goldContent)
            Column(Modifier.weight(1f)) {
                Text(surah.name, style = MaterialTheme.typography.titleMedium)
                Text("${surah.revelationType}، ${surah.totalVerses.arabic()} ${if (surah.totalVerses in 3..10) "آيات" else "آية"}",
                    style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            }
            pageOf(surah.id, 1)?.let {
                Text("ص ${it.arabic()}", style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            }
        }
    }
}

/** A lazily built row that looks like part of one card: rounded only at the ends of the group. */
@Composable
private fun GroupedRow(index: Int, count: Int, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val top = if (index == 0) 20.dp else 0.dp
    val bottom = if (index == count - 1) 20.dp else 0.dp
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
        color = IhsanTheme.colors.surfaceElevated, contentColor = IhsanTheme.colors.textPrimary) {
        Column {
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = IhsanTheme.colors.borderSubtle)
            Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun AyahRow(index: Int, count: Int, text: String, reference: String, onClick: () -> Unit) {
    GroupedRow(index, count, onClick) {
        Column(Modifier.weight(1f)) {
            Text(text, style = IhsanTheme.readingTypography.devotional, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(reference, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun DirectRow(title: String, onClick: () -> Unit) {
    IhsanBentoTile(Modifier.padding(bottom = 10.dp).fillMaxWidth(), IhsanBentoTone.Mint, contentPadding = 14.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(DesignR.drawable.ihsan_icon_quran), null, tint = IhsanTheme.colors.accentContent)
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(painterResource(DesignR.drawable.ihsan_icon_chevron), null, Modifier.size(20.dp), tint = IhsanTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun QuranContinue(state: QuranUiState, pageOf: (Int, Int) -> Int?, open: (Int, Int?) -> Unit) {
    val colors = IhsanTheme.colors
    val surah = state.lastRead?.first
    val ayah = state.lastRead?.second
    IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, contentPadding = 13.dp, onClick = { open(surah?.id ?: 1, ayah) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IhsanArchIcon(DesignR.drawable.ihsan_icon_quran, size = 40.dp)
            Column(Modifier.weight(1f)) {
                if (surah == null || ayah == null) {
                    Text(stringResource(R.string.home_quran_start_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.quran_start_from_fatiha), style = MaterialTheme.typography.bodySmall, color = colors.onBrandMuted)
                } else {
                    Text(stringResource(R.string.home_resume_surah, surah.name), style = MaterialTheme.typography.titleMedium)
                    val khatma = state.khatmaProgress.roundToInt()
                    Text(listOfNotNull(
                        pageOf(surah.id, ayah)?.let { stringResource(R.string.home_resume_detail, ayah.arabic(), it.arabic()) }
                            ?: stringResource(R.string.home_quran_ayah_format, ayah.arabic()),
                        khatma.takeIf { it > 0 }?.let { stringResource(R.string.quran_khatma_percent, it.arabic()) }
                    ).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onBrandMuted)
                }
            }
            Icon(painterResource(DesignR.drawable.ihsan_icon_chevron), null, Modifier.size(20.dp), tint = colors.onBrandMuted)
        }
    }
}

@Composable
private fun QuranShimmerList() {
    IhsanSkeleton {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(8) { Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(16.dp)).shimmerEffect()) }
        }
    }
}

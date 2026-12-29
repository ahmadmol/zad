package com.example.feature.quran.presentation

import kotlin.math.roundToInt
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.painterResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.quran.domain.model.Reader
import com.example.feature.quran.domain.model.Verse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.example.feature.R
import com.example.designsystem.R as DesignR

/**
 * Enhanced, stable Quran Reader Screen.
 *
 * Core Guarantees:
 * 1. Strict Opening Priority: Explicit target always wins and lands deterministically.
 * 2. Request-Scoped Landing Guard: `initialLandingDone` is tied to the identity of the current
 *    reading request (`activeRequestKey`), preventing stale state restoration or blocked re-entry
 *    while still preserving user page flips across configuration changes of the same request.
 * 3. Two High-Quality Paradigms:
 *    - Mushaf Mode: Classic 604-page Madani Mushaf with pinch-to-zoom, slider zoom, and reset badge.
 *    - Text Mode: Flowing scalable continuous typography for maximum readability.
 * 4. Preserves approved visual language, religious respect, and audio integration without
 *    redundant saves or page jumps during audio playback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    state: QuranUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSaveLastRead: (Int, Int) -> Unit,
    onToggleBookmark: (Int, Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onPlayAyah: (Int, Int) -> Unit = { _, _ -> },
    onSelectReader: (Reader) -> Unit = {},
    onDownloadSurah: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onSelectPageSurah: (Int, Int) -> Unit = { _, _ -> },
    onPrivateNote: (Int, Int) -> Unit = { _, _ -> },
    onUpdateActivePosition: (Int, Int) -> Unit = { _, _ -> },
    onSetReadingMode: (QuranReadingMode) -> Unit = {}
) {
    val context = LocalContext.current
    var pageLoadError by remember { mutableStateOf<String?>(null) }

    @Suppress("ProduceStateDoesNotAssignValue")
    val pages by produceState<List<MushafPage>>(emptyList(), context) {
        val result = withContext(Dispatchers.IO) { runCatching { loadMushafPages(context) } }
        value = result.getOrElse {
            pageLoadError = "تعذر تحميل صفحات المصحف"
            emptyList()
        }
    }

    val pageScope = rememberCoroutineScope()
    val pager = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    var selectedVerseForTafsir by remember { mutableStateOf<Verse?>(null) }
    var activeActionVerse by remember { mutableStateOf<Verse?>(null) }
    var showOptions by remember { mutableStateOf(false) }
    var showReaderPicker by remember { mutableStateOf(false) }
    var playerExpanded by rememberSaveable { mutableStateOf(false) }
    var chromeVisible by rememberSaveable { mutableStateOf(true) }

    val targetSurahId = state.currentReadingSurahId ?: state.selectedSurah?.id ?: 1
    val targetAyahNumber = state.currentReadingAyah ?: state.initialAyahScroll ?: 1

    // Request identity ties `initialLandingDone` to the specific reading request so a new
    // target always initializes cleanly while configuration changes on the same request stay locked.
    val requestIdentity = state.activeRequestKey.ifBlank {
        "fallback:${state.selectedSurah?.id ?: targetSurahId}:${state.initialAyahScroll ?: targetAyahNumber}"
    }
    var landedRequestKey by rememberSaveable { mutableStateOf("") }
    val initialLandingDone = landedRequestKey == requestIdentity &&
        (state.isTargetLocked || state.selectedSurah != null)

    val targetPageIndex = remember(pages, targetSurahId, targetAyahNumber) {
        if (pages.isNotEmpty()) pages.pageFor(targetSurahId, targetAyahNumber) else 0
    }
    val isWaitingForInitialLanding = pages.isNotEmpty() && !initialLandingDone && targetPageIndex != pager.currentPage

    BackHandler(
        enabled = showReaderPicker || activeActionVerse != null || selectedVerseForTafsir != null || playerExpanded
    ) {
        when {
            showReaderPicker -> showReaderPicker = false
            selectedVerseForTafsir != null -> selectedVerseForTafsir = null
            activeActionVerse != null -> activeActionVerse = null
            playerExpanded -> playerExpanded = false
        }
    }

    val selectedSurah = state.selectedSurah
    val currentPage = pages.getOrNull(pager.currentPage)
    val visibleVerse = currentPage?.verses?.firstOrNull()

    val saveLastRead by rememberUpdatedState(onSaveLastRead)
    val updateActivePosition by rememberUpdatedState(onUpdateActivePosition)
    val selectPageSurah by rememberUpdatedState(onSelectPageSurah)
    val latestState by rememberUpdatedState(state)

    val toggleChrome = {
        chromeVisible = !chromeVisible
    }

    // Initial landing execution: scroll to resolved target page once per reading request.
    LaunchedEffect(pages.isNotEmpty(), requestIdentity, state.isTargetLocked, state.selectedSurah?.id) {
        val readyToLand = state.isTargetLocked || state.selectedSurah != null
        if (pages.isNotEmpty() && readyToLand && landedRequestKey != requestIdentity) {
            val targetPageIndex = pages.pageFor(targetSurahId, targetAyahNumber)
            if (pager.currentPage != targetPageIndex) {
                pager.scrollToPage(targetPageIndex)
            }
            snapshotFlow { pager.currentPage == targetPageIndex && !pager.isScrollInProgress }
                .filter { it }
                .first()
            pages[targetPageIndex].verses
                .firstOrNull { it.surahId == targetSurahId && it.verseNumber == targetAyahNumber }
                ?.let { saveLastRead(it.surahId, it.verseNumber) }
            landedRequestKey = requestIdentity
        }
    }

    // Mode switch synchronization: if user switches from ContinuousText back to Mushaf,
    // ensure the Mushaf pager aligns with the active reading position without re-saving.
    LaunchedEffect(state.readingMode) {
        if (state.readingMode == QuranReadingMode.Mushaf && initialLandingDone && pages.isNotEmpty()) {
            val activePage = pages.pageFor(targetSurahId, targetAyahNumber)
            if (pager.currentPage != activePage) {
                pager.scrollToPage(activePage)
            }
        }
    }

    // Audio tracking: automatically flip page when audio advances to an ayah on another page
    LaunchedEffect(state.currentPlayingSurahId, state.currentPlayingAyah, state.isPlaying, pages.isNotEmpty(), initialLandingDone) {
        if (initialLandingDone && state.isPlaying && state.currentPlayingAyah != null && pages.isNotEmpty()) {
            val playingSurah = state.currentPlayingSurahId ?: targetSurahId
            val playingPage = pages.pageFor(playingSurah, state.currentPlayingAyah)
            if (pager.currentPage != playingPage && !pager.isScrollInProgress) {
                pager.animateScrollToPage(playingPage)
            }
        }
    }

    // Turning the page by hand means reading: put the tools away. Zoomed pages turn with those tools, so keep them.
    LaunchedEffect(pager, initialLandingDone) {
        if (!initialLandingDone) return@LaunchedEffect
        pager.interactionSource.interactions.filter { it is androidx.compose.foundation.interaction.DragInteraction.Start }
            .collect { if (QuranZoomPolicy.canSwipe(latestState.fontSize)) chromeVisible = false }
    }

    // Track user page flips ONLY after initial landing for the current request is settled.
    LaunchedEffect(pager, pages, initialLandingDone, requestIdentity) {
        if (!initialLandingDone || pages.isEmpty()) return@LaunchedEffect
        var lastDispatchedPage = pager.settledPage
        snapshotFlow { pager.settledPage }
            .distinctUntilChanged()
            .collect { index ->
                if (index == lastDispatchedPage) return@collect
                lastDispatchedPage = index
                val current = latestState
                // If audio playback just drove this page flip, update active position to the playing ayah
                // rather than snapping back to the first verse of the page.
                if (current.isPlaying && current.currentPlayingAyah != null) {
                    val playingSurah = current.currentPlayingSurahId ?: current.currentReadingSurahId ?: 1
                    val playingPage = pages.pageFor(playingSurah, current.currentPlayingAyah)
                    if (playingPage == index) {
                        updateActivePosition(playingSurah, current.currentPlayingAyah)
                        return@collect
                    }
                }
                pages.getOrNull(index)?.let { page ->
                    val currentSurah = current.currentReadingSurahId ?: current.selectedSurah?.id ?: 1
                    val currentAyah = current.currentReadingAyah ?: current.initialAyahScroll ?: 1
                    // If the newly settled page already contains the current reading position, do not overwrite it.
                    val alreadyOnThisPage = page.verses.any {
                        it.surahId == currentSurah && it.verseNumber == currentAyah
                    }
                    if (!alreadyOnThisPage) {
                        val verse = page.verses.firstOrNull { it.surahId == currentSurah }
                            ?: page.verses.firstOrNull()
                        if (verse != null) {
                            saveLastRead(verse.surahId, verse.verseNumber)
                            updateActivePosition(verse.surahId, verse.verseNumber)
                            selectPageSurah(verse.surahId, verse.verseNumber)
                        }
                    }
                }
            }
    }

    if (showReaderPicker) {
        ReaderPickerSheet(
            readers = state.availableReaders,
            selected = state.selectedReader,
            onSelect = {
                onSelectReader(it)
                showReaderPicker = false
            },
            onDismiss = { showReaderPicker = false }
        )
    }

    val isDark = IhsanTheme.isDark
    val colors = IhsanTheme.colors
    val bgCanvas = colors.readingPaper
    val topBarIconTint = colors.textPrimary

    val activeSurahOnPage = currentPage?.verses?.firstOrNull {
        it.surahId == (state.currentReadingSurahId ?: selectedSurah?.id)
    } ?: visibleVerse

    val displayedSurahName = when {
        state.readingMode == QuranReadingMode.ContinuousText -> selectedSurah?.name ?: "…"
        currentPage != null && activeSurahOnPage != null -> currentPage.names[activeSurahOnPage.surahId] ?: selectedSurah?.name ?: "…"
        else -> selectedSurah?.name ?: "…"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(bgCanvas)) {
            // The page owns the whole safe area at all times. Tools are drawn over it, so showing or
            // hiding them never changes the size of the Quran text or the line the reader is on.
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
                    when {
                        state.isLoading && state.ayahs.isEmpty() -> {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = topBarIconTint
                            )
                        }
                        state.errorMessage != null && state.ayahs.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = onRetry) { Text("إعادة المحاولة") }
                            }
                        }
                        else -> {
                            if (pageLoadError != null) {
                                Text(pageLoadError.orEmpty(), modifier = Modifier.align(Alignment.Center))
                            } else if (pages.isEmpty()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = topBarIconTint)
                            } else if (state.readingMode == QuranReadingMode.ContinuousText && selectedSurah != null) {
                                // Mode 2: Continuous Scalable Reading Mode
                                QuranContinuousTextSurface(
                                    surah = selectedSurah,
                                    ayahs = state.ayahs,
                                    fontSizeSp = state.fontSize,
                                    activeSurahId = state.currentPlayingSurahId ?: state.currentReadingSurahId ?: selectedSurah.id,
                                    activeVerseNumber = state.currentPlayingAyah ?: state.currentReadingAyah ?: 1,
                                    onVerseClick = { verse ->
                                        activeActionVerse = verse
                                    },
                                    onVisibleAyahChanged = { sId, aNum ->
                                        saveLastRead(sId, aNum)
                                        updateActivePosition(sId, aNum)
                                    },
                                    initialAyah = targetAyahNumber,
                                    requestKey = requestIdentity,
                                    onZoomFontSize = onUpdateFontSize,
                                    onToggleChrome = toggleChrome,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // Mode 1: Classic Mushaf Page Mode
                                Box(modifier = Modifier.fillMaxSize()) {
                                    HorizontalPager(
                                        state = pager,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(if (isWaitingForInitialLanding) 0f else 1f),
                                        userScrollEnabled = QuranZoomPolicy.canSwipe(state.fontSize),
                                        key = { it },
                                        beyondViewportPageCount = 1
                                    ) { index ->
                                        MushafPageSurface(
                                            page = pages[index],
                                            requestedFontSize = state.fontSize,
                                            activeSurahId = state.currentPlayingSurahId ?: state.currentReadingSurahId,
                                            activeVerseNumber = state.currentPlayingAyah ?: state.currentReadingAyah,
                                                    onVerse = { verse ->
                                                updateActivePosition(verse.surahId, verse.verseNumber)
                                                saveLastRead(verse.surahId, verse.verseNumber)
                                                activeActionVerse = state.ayahs.firstOrNull {
                                                    it.surahId == verse.surahId && it.verseNumber == verse.verseNumber
                                                } ?: verse
                                            },
                                            onZoomFontSize = onUpdateFontSize,
                                            onToggleChrome = toggleChrome,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    if (isWaitingForInitialLanding) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.align(Alignment.Center),
                                            color = topBarIconTint
                                        )
                                    }

                                }
                            }
                        }
                    }
            }

            AnimatedVisibility(visible = chromeVisible, modifier = Modifier.align(Alignment.TopCenter),
                enter = slideInVertically { -it }, exit = slideOutVertically { -it }) {
                val verseNumber = activeSurahOnPage?.verseNumber ?: state.currentReadingAyah ?: 1
                val surahId = activeSurahOnPage?.surahId ?: state.currentReadingSurahId ?: selectedSurah?.id ?: 1
                QuranReadingHeader(
                    title = stringResource(R.string.quran_reader_surah, displayedSurahName),
                    reference = "الجزء ${toArabicNumerals(juzFor(surahId, verseNumber))}",
                    bookmarked = state.bookmarks.any { it.surahId == surahId && it.verseNumber == verseNumber },
                    onBack = onBack,
                    onBookmark = { onToggleBookmark(surahId, verseNumber) },
                    onOptions = { showOptions = true }
                )
            }

            Column(Modifier.align(Alignment.BottomCenter)) {
                if (state.errorMessage != null && state.ayahs.isNotEmpty() &&
                    state.errorMessage != com.example.feature.quran.util.RecitationAvailability.MESSAGE
                ) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer) {
                        Row(
                            Modifier.fillMaxWidth().then(if (chromeVisible) Modifier else Modifier.navigationBarsPadding())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(state.errorMessage, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = onTogglePlay) { Text(stringResource(R.string.ui_quran_reader_screen_01f24559)) }
                        }
                    }
                }
                AnimatedVisibility(visible = chromeVisible, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                    Column {
                        QuranDownloadStatusPanel(state = state, onRetry = onDownloadSurah)
                        // While zoomed, swiping moves the page itself, so turning needs its own buttons.
                        if (state.readingMode == QuranReadingMode.Mushaf && pages.isNotEmpty() &&
                            QuranZoomPolicy.showControls(state.fontSize) && !isWaitingForInitialLanding) {
                            ZoomedPageControls(
                                canGoBack = !pager.isScrollInProgress && pager.currentPage > 0,
                                canGoForward = !pager.isScrollInProgress && pager.currentPage < pages.lastIndex,
                                onReset = { onUpdateFontSize(QuranZoomPolicy.FIT_FONT) },
                                onTurn = { step -> pageScope.launch {
                                    pager.animateScrollToPage((pager.currentPage + step).coerceIn(0, pages.lastIndex))
                                } }
                            )
                        }
                        ReaderTools(
                            state = state,
                            page = if (state.readingMode == QuranReadingMode.Mushaf && pages.isNotEmpty()) pager.currentPage + 1 else null,
                            playerExpanded = playerExpanded,
                            surahName = state.surahs.firstOrNull { it.id == state.currentPlayingSurahId }?.name ?: displayedSurahName,
                            onPage = { page -> pageScope.launch { pager.scrollToPage(page - 1) } },
                            onExpandPlayer = { playerExpanded = it },
                            onTogglePlay = onTogglePlay,
                            onPlayNext = onPlayNext,
                            onPlayPrevious = onPlayPrevious,
                            onSeekTo = onSeekTo,
                            onChooseReader = { showReaderPicker = true }
                        )
                    }
                }
            }

            if (showOptions) ReadingOptionsSheet(
                state = state,
                canDownload = selectedSurah != null && !state.isDownloading && !state.isSurahDownloaded &&
                    com.example.feature.quran.util.RecitationAvailability.RECORDINGS_APPROVED,
                onUpdateFontSize = onUpdateFontSize,
                onSetReadingMode = { showOptions = false; onSetReadingMode(it) },
                onDownload = { showOptions = false; onDownloadSurah() },
                onDismiss = { showOptions = false }
            )

            selectedVerseForTafsir?.let { verse ->
                TafsirBottomSheet(
                    verse = verse,
                    surahName = displayedSurahName,
                    onDismiss = { selectedVerseForTafsir = null }
                )
            }

            activeActionVerse?.let { verse ->
                val loadedVerse = state.ayahs.firstOrNull { it.surahId == verse.surahId && it.verseNumber == verse.verseNumber }
                val actionVerse = loadedVerse ?: verse
                VerseQuickActionSheet(
                    verse = actionVerse,
                    surahName = currentPage?.names?.get(verse.surahId) ?: displayedSurahName,
                    pageNumber = if (pages.isNotEmpty()) pages.pageFor(verse.surahId, verse.verseNumber) + 1 else null,
                    contentReady = selectedSurah?.id == verse.surahId && loadedVerse != null,
                    isBookmarked = state.bookmarks.any { it.surahId == verse.surahId && it.verseNumber == verse.verseNumber },
                    onBookmarkToggle = {
                        onToggleBookmark(verse.surahId, verse.verseNumber)
                        activeActionVerse = null
                    },
                    onTafsirClick = {
                        selectedVerseForTafsir = actionVerse
                        activeActionVerse = null
                    },
                    onPlayClick = {
                        onPlayAyah(verse.surahId, verse.verseNumber)
                        activeActionVerse = null
                    },
                    onPrivateNote = {
                        onPrivateNote(actionVerse.surahId, actionVerse.verseNumber)
                        activeActionVerse = null
                    },
                    onDismiss = { activeActionVerse = null }
                )
            }
        }
    }
}

@Composable
private fun QuranDownloadStatusPanel(
    state: QuranUiState,
    onRetry: () -> Unit
) {
    val label = when {
        state.isSurahDownloaded -> "تم تنزيل السورة وأصبحت متاحة دون اتصال"
        state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Enqueued -> stringResource(R.string.ui_quran_reader_screen_714a8579)
        state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Running -> "جارٍ تنزيل السورة: ${state.downloadProgress}%"
        state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Succeeded -> "اكتمل العمل، جارٍ التحقق من الملفات المنزلة"
        state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Failed ->
            state.downloadErrorMessage ?: "تعذر تنزيل السورة"
        state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Cancelled -> "أُلغي تنزيل السورة"
        else -> null
    } ?: return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Failed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            if (IhsanTheme.isDark) IhsanTheme.colors.surfaceMuted else IhsanTheme.colors.surfaceMint
        }
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Failed) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else if (IhsanTheme.isDark) {
                        IhsanTheme.colors.textBody
                    } else {
                        IhsanTheme.colors.accentContent
                    }
                )
                if (state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Failed ||
                    state.downloadStatus == com.example.feature.quran.domain.usecase.QuranDownloadStatus.Cancelled
                ) {
                    TextButton(
                        onClick = onRetry,
                        colors = com.example.designsystem.theme.ihsanTextButtonColors()
                    ) {
                        Text("إعادة")
                    }
                }
            }
        }
    }
}

/** What can be done with one ayah: four actions, then a private note and copying. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerseQuickActionSheet(
    verse: Verse,
    surahName: String,
    pageNumber: Int?,
    contentReady: Boolean,
    isBookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    onTafsirClick: () -> Unit,
    onPlayClick: () -> Unit,
    onDismiss: () -> Unit,
    onPrivateNote: () -> Unit
) {
    val context = LocalContext.current
    val colors = IhsanTheme.colors
    val approved = com.example.feature.quran.util.RecitationAvailability.RECORDINGS_APPROVED
    val shareText = "${verse.text}\n\nسورة $surahName (${verse.surahId}:${verse.verseNumber})\nالمصدر: Tanzil Project — Uthmani 1.1، CC BY 3.0، النص دون تعديل\nhttps://tanzil.net"

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceElevated,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$surahName، الآية ${toArabicNumerals(verse.verseNumber)}", style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary)
                // Where this ayah sits in the 604-page Madinah mushaf.
                Text(listOfNotNull(pageNumber?.let { "صفحة ${toArabicNumerals(it)}" },
                    "الجزء ${toArabicNumerals(juzFor(verse.surahId, verse.verseNumber))}").joinToString("، "),
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Text(verse.text, style = IhsanTheme.readingTypography.devotional.copy(fontSize = 22.sp, lineHeight = 42.sp),
                color = colors.textPrimary, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerseAction(DesignR.drawable.ihsan_icon_play, stringResource(R.string.quran_action_listen),
                    enabled = contentReady && approved, onClick = onPlayClick)
                VerseAction(if (isBookmarked) DesignR.drawable.ihsan_icon_bookmark_filled else DesignR.drawable.ihsan_icon_bookmark,
                    stringResource(if (isBookmarked) R.string.quran_action_saved else R.string.quran_action_save), onClick = onBookmarkToggle)
                VerseAction(DesignR.drawable.ihsan_icon_quran, stringResource(R.string.quran_action_tafsir)) {
                    if (!verse.tafsir.isNullOrBlank()) onTafsirClick()
                    else com.example.feature.quran.util.OfficialRecitationLink.quranComTafsir(verse.surahId, verse.verseNumber)?.let { url ->
                        com.example.feature.core.util.openExternalActivity(context, android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                    }
                }
                VerseAction(DesignR.drawable.ihsan_icon_share, stringResource(R.string.quran_action_share)) {
                    runCatching {
                        context.startActivity(
                            android.content.Intent.createChooser(
                                android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                },
                                "مشاركة الآية"
                            )
                        )
                    }.onFailure {
                        com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح المشاركة")
                    }
                }
            }
            if (verse.tafsir.isNullOrBlank()) {
                Text(stringResource(R.string.ui_quran_reader_screen_bd3de9f0), style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary, textAlign = TextAlign.Center)
            }
            com.example.designsystem.component.IhsanGroupedCard {
                com.example.designsystem.component.IhsanListRow(stringResource(R.string.quran_action_note), onPrivateNote,
                    icon = DesignR.drawable.ihsan_icon_edit)
                HorizontalDivider(color = colors.borderSubtle)
                com.example.designsystem.component.IhsanListRow(stringResource(R.string.ui_quran_reader_screen_6ef466d2), {
                    (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                        .setPrimaryClip(android.content.ClipData.newPlainText("آية قرآنية", shareText))
                    com.example.feature.core.notification.UserMessageNotifier.notify(context, "نُسخت الآية مع مرجعها")
                }, icon = DesignR.drawable.ihsan_icon_scroll, trailing = {})
            }
            if (!approved) {
                Text(stringResource(R.string.ui_quran_reader_screen_b6725103), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                com.example.feature.quran.util.OfficialRecitationLink.quranComVerse(verse.surahId, verse.verseNumber)?.let { officialUrl ->
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(officialUrl)))
                            }.onFailure {
                                com.example.feature.core.notification.UserMessageNotifier.notify(context, context.getString(R.string.ui_quran_reader_screen_ec08563e))
                            }
                        },
                        colors = com.example.designsystem.theme.ihsanTextButtonColors()
                    ) { Text(stringResource(R.string.ui_quran_reader_screen_a73ac753)) }
                }
            }
        }
    }
}

@Composable
private fun RowScope.VerseAction(icon: Int, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = IhsanTheme.colors
    Surface(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f).fillMaxHeight().alpha(if (enabled) 1f else .45f),
        shape = RoundedCornerShape(18.dp), color = colors.surfaceBase, contentColor = colors.textPrimary,
        border = BorderStroke(1.dp, colors.borderSubtle)) {
        Column(Modifier.heightIn(min = 76.dp).padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            Icon(painterResource(icon), null, tint = colors.accentContent)
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ZoomedPageControls(canGoBack: Boolean, canGoForward: Boolean, onReset: () -> Unit, onTurn: (Int) -> Unit) {
    Surface(color = IhsanTheme.colors.surfaceElevated, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(enabled = canGoBack, onClick = { onTurn(-1) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.mushaf_previous_page))
            }
            TextButton(onClick = onReset, modifier = Modifier.weight(1f), colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                Text(stringResource(R.string.ui_quran_reader_screen_dde32537), textAlign = TextAlign.Center)
            }
            IconButton(enabled = canGoForward, onClick = { onTurn(1) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.mushaf_next_page))
            }
        }
    }
}

/** Page slider and recitation. The full player, with seeking, opens from the ayah line. */
@Composable
private fun ReaderTools(
    state: QuranUiState,
    page: Int?,
    playerExpanded: Boolean,
    surahName: String,
    onPage: (Int) -> Unit,
    onExpandPlayer: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onChooseReader: () -> Unit
) {
    val colors = IhsanTheme.colors
    Surface(color = colors.surfaceElevated, contentColor = colors.textPrimary) {
        Column {
            HorizontalDivider(color = colors.borderSubtle)
            if (page != null) {
                // Follows the finger while dragging and the pager otherwise; the page opens on release.
                var dragged by remember { mutableStateOf<Float?>(null) }
                val shown = dragged?.roundToInt() ?: page
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.quran_page_number, toArabicNumerals(shown)), Modifier.widthIn(min = 76.dp),
                        style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = dragged ?: page.toFloat(),
                        onValueChange = { dragged = it },
                        onValueChangeFinished = { dragged?.let { onPage(it.roundToInt().coerceIn(1, 604)) }; dragged = null },
                        valueRange = 1f..604f,
                        modifier = Modifier.weight(1f).semantics { contentDescription = "الصفحة"; stateDescription = "$shown من 604" }
                    )
                }
            }
            if (state.ayahs.isEmpty()) Spacer(Modifier.navigationBarsPadding())
            else if (playerExpanded) AudioBar(
                isPlaying = state.isPlaying,
                isBuffering = state.isBuffering,
                playbackPosition = state.playbackPosition,
                playbackDuration = state.playbackDuration,
                surahName = surahName,
                readerName = state.selectedReader?.name ?: "قارئ غير محدد",
                onTogglePlay = onTogglePlay,
                onNext = onPlayNext,
                onPrevious = onPlayPrevious,
                onSeek = onSeekTo,
                onExpandReader = { onExpandPlayer(false) }
            ) else Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 8.dp, top = 2.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledIconButton(onClick = onTogglePlay, modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.brand, contentColor = colors.onBrand)) {
                    if (state.isBuffering) CircularProgressIndicator(Modifier.size(20.dp), color = colors.onBrand, strokeWidth = 2.dp)
                    else Icon(painterResource(if (state.isPlaying) DesignR.drawable.ihsan_icon_pause else DesignR.drawable.ihsan_icon_play),
                        if (state.isPlaying) stringResource(R.string.ui_quran_reader_screen_1e5093f2) else "تشغيل")
                }
                Column(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .clickable(onClickLabel = stringResource(R.string.quran_reader_expand_player)) { onExpandPlayer(true) }
                        .padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    val playing = state.currentPlayingAyah
                    Text(if (state.isPlaying && playing != null) "الآية ${toArabicNumerals(playing)}" else stringResource(R.string.quran_listen_from_here),
                        style = MaterialTheme.typography.titleSmall)
                    Text(state.selectedReader?.name ?: stringResource(R.string.quran_reader_player),
                        style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                TextButton(onClick = onChooseReader, colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                    Text(stringResource(R.string.quran_change_reciter))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingOptionsSheet(
    state: QuranUiState,
    canDownload: Boolean,
    onUpdateFontSize: (Float) -> Unit,
    onSetReadingMode: (QuranReadingMode) -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = IhsanTheme.colors
    val mushaf = state.readingMode == QuranReadingMode.Mushaf
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceElevated) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.quran_reading_options), Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(DesignR.drawable.ihsan_icon_textsize), null, tint = colors.accentContent)
                Text(stringResource(R.string.quran_text_zoom), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text("${toArabicNumerals((state.fontSize / QuranZoomPolicy.FIT_FONT * 100f).roundToInt())}٪", style = MaterialTheme.typography.labelLarge)
                if (QuranZoomPolicy.showControls(state.fontSize)) TextButton({ onUpdateFontSize(QuranZoomPolicy.FIT_FONT) },
                    colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                    Text(stringResource(R.string.ui_quran_reader_screen_dde32537))
                }
            }
            Slider(value = state.fontSize, onValueChange = onUpdateFontSize, valueRange = 20f..48f,
                modifier = Modifier.padding(horizontal = 14.dp).semantics { contentDescription = "تكبير النص" })
            com.example.designsystem.component.IhsanListRow(
                stringResource(if (mushaf) R.string.quran_view_continuous else R.string.quran_view_mushaf),
                { onSetReadingMode(if (mushaf) QuranReadingMode.ContinuousText else QuranReadingMode.Mushaf) },
                icon = if (mushaf) DesignR.drawable.ihsan_icon_scroll else DesignR.drawable.ihsan_icon_quran)
            if (canDownload || state.isSurahDownloaded || state.isDownloading) com.example.designsystem.component.IhsanListRow(
                stringResource(if (state.isSurahDownloaded) R.string.quran_downloaded else R.string.quran_download_recitation),
                { if (canDownload) onDownload() },
                subtitle = if (state.isDownloading) "${toArabicNumerals(state.downloadProgress)}٪" else null,
                icon = DesignR.drawable.ihsan_icon_headphones,
                trailing = {})
        }
    }
}

/** Bottom Media3 Audio Player Bar Matching Reference Design */
@Composable
fun AudioBar(
    isPlaying: Boolean,
    playbackPosition: Long,
    playbackDuration: Long,
    surahName: String,
    readerName: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    isBuffering: Boolean = false,
    onExpandReader: () -> Unit
) {
    val isDark = IhsanTheme.isDark
    val isApproved = com.example.feature.quran.util.RecitationAvailability.RECORDINGS_APPROVED
    val colors = IhsanTheme.colors
    val barBg = colors.surfaceElevated
    val barBorder = colors.borderSubtle
    val primaryText = colors.textPrimary
    val subtext = colors.textSecondary
    val accentColor = colors.accentContent
    val playContainer = if (isApproved) colors.primaryAction else colors.surfaceMuted
    val playIconTint = if (isApproved) colors.onPrimaryAction else colors.textSecondary
    val controlTint = if (isApproved) primaryText else subtext.copy(alpha = 0.4f)

    val durationMs = playbackDuration.coerceAtLeast(1L)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        color = barBg,
        shape = MaterialTheme.shapes.large,
        shadowElevation = if (isDark) 0.dp else 4.dp,
        border = BorderStroke(1.dp, barBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Controls Group
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onPrevious,
                        enabled = isApproved,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.ui_islamic_calendar_screen_f533ebab),
                            tint = controlTint
                        )
                    }

                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(48.dp) // 48dp touch target, 44dp visible disc
                            .padding(2.dp)
                            .background(playContainer, com.example.designsystem.component.ihsanArchShape(24.dp))
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = playIconTint,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) stringResource(R.string.ui_quran_reader_screen_1e5093f2) else "تشغيل",
                                tint = playIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        enabled = isApproved,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "التالي",
                            tint = controlTint
                        )
                    }
                }

                // Surah Name and Reciter Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onExpandReader)
                        .padding(start = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = if (surahName.isNotBlank()) "سورة $surahName" else "التلاوة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryText,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (isApproved) readerName.ifBlank { "اختر القارئ" } else "التلاوات تنتظر الترخيص",
                            style = MaterialTheme.typography.bodySmall,
                            color = subtext,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "طي المشغل",
                        tint = subtext,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Time Slider & Duration Text
            if (!isApproved) {
                Text(
                    text = stringResource(R.string.ui_quran_reader_screen_ebbe5f30),
                    style = MaterialTheme.typography.bodySmall,
                    color = subtext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    textAlign = TextAlign.Start
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = playbackPosition.coerceIn(0L, durationMs).toFloat(),
                        onValueChange = { onSeek(it.toLong()) },
                        valueRange = 0f..durationMs.toFloat(),
                        enabled = isApproved && playbackDuration > 0,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = if (isDark) IhsanTheme.colors.progressTrack else accentColor.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.heightIn(min = 40.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(playbackPosition),
                            style = MaterialTheme.typography.labelSmall,
                            color = subtext,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (playbackDuration > 0) formatTime(playbackDuration) else "--:--",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtext,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderPickerSheet(
    readers: List<Reader>,
    selected: Reader?,
    onSelect: (Reader) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = IhsanTheme.isDark
    val sheetBg = IhsanTheme.colors.surfaceElevated
    val primaryText = if (isDark) IhsanTheme.colors.textPrimary else IhsanTheme.colors.accentContent
    val accentColor = IhsanTheme.colors.accentContent

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = "اختر القارئ",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.ui_quran_reader_screen_056eb098),
                style = MaterialTheme.typography.bodySmall,
                color = IhsanTheme.colors.textSecondary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(readers, key = { it.id }) { reader ->
                    val isSelected = reader.id == selected?.id
                    Surface(
                        onClick = { onSelect(reader) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            accentColor.copy(alpha = 0.15f)
                        } else {
                            if (isDark) IhsanTheme.colors.surfaceMuted else IhsanTheme.colors.surfaceBase
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) accentColor else IhsanTheme.colors.borderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = reader.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentColor else IhsanTheme.colors.textPrimary
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "محدد",
                                    tint = accentColor
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

package com.example.feature.quran.presentation

import com.example.feature.quran.domain.model.Surah
import com.example.feature.quran.domain.model.Verse
import com.example.feature.quran.domain.model.Bookmark
import com.example.feature.quran.domain.model.Reader
import com.example.feature.quran.domain.model.RecitationPosition
import com.example.feature.quran.domain.usecase.QuranDownloadStatus

enum class QuranReadingMode {
    /** Classic 604-page Madani Mushaf page layout with page frame artwork */
    Mushaf,
    /** Flowing continuous reading layout with scalable Arabic typography */
    ContinuousText
}

@androidx.compose.runtime.Immutable
data class QuranUiState(
    val surahs: List<Surah> = emptyList(),
    val ayahs: List<Verse> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val searchResults: List<Verse> = emptyList(),
    val selectedSurah: Surah? = null,
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val errorMessage: String? = null,
    val lastRead: Pair<Surah, Int>? = null,
    val initialAyahScroll: Int? = null,
    val searchQuery: String = "",
    val khatmaProgress: Float = 0f,
    val fontSize: Float = 28f,
    /** Progress (0..1) for surahs that have a tracked reading position. */
    val surahReadingProgress: Map<Int, Float> = emptyMap(),

    // Audio State
    val lastRecitation: RecitationPosition? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPlayingSurahId: Int? = null,
    val currentPlayingAyah: Int? = null,
    val playbackPosition: Long = 0L,
    val playbackDuration: Long = 0L,
    val selectedReader: Reader? = null,
    val availableReaders: List<Reader> = emptyList(),
    val downloadedAyahs: List<Int> = emptyList(),
    val downloadStatus: QuranDownloadStatus = QuranDownloadStatus.Unknown,
    val downloadProgress: Int = 0,
    val downloadErrorMessage: String? = null,

    // Reader Mode & Navigation State
    val currentReadingSurahId: Int? = null,
    val currentReadingAyah: Int? = null,
    val isTargetLocked: Boolean = false,
    val activeRequestKey: String = "",
    val readingMode: QuranReadingMode = QuranReadingMode.Mushaf
) {
    val isDownloading: Boolean
        get() = downloadStatus == QuranDownloadStatus.Enqueued ||
            downloadStatus == QuranDownloadStatus.Running

    val isSurahDownloaded: Boolean
        get() = ayahs.isNotEmpty() && downloadedAyahs.size >= ayahs.size
}

sealed interface QuranAction {
    object LoadSurahs : QuranAction
    data class SelectSurah(val surahId: Int, val ayahNumber: Int? = null) : QuranAction
    data class InitializeReaderTarget(val explicitSurahId: Int?, val explicitAyahNumber: Int?) : QuranAction
    data class UpdateActivePosition(val surahId: Int, val ayahNumber: Int) : QuranAction
    data class SetReadingMode(val mode: QuranReadingMode) : QuranAction
    data class SaveLastRead(val surahId: Int, val ayahNumber: Int) : QuranAction
    data class ToggleBookmark(val surahId: Int, val verseNumber: Int) : QuranAction
    object LoadBookmarks : QuranAction
    data class Search(val query: String) : QuranAction
    object ClearSearch : QuranAction
    object LoadKhatmaProgress : QuranAction

    // Audio Actions
    object TogglePlay : QuranAction
    object ResumeRecitation : QuranAction
    data class PlayAyah(val ayahNumber: Int, val surahId: Int? = null) : QuranAction
    object PlayNext : QuranAction
    object PlayPrevious : QuranAction
    data class SeekTo(val position: Long) : QuranAction
    data class SelectReader(val reader: Reader) : QuranAction
    data class UpdateFontSize(val size: Float) : QuranAction
    object DownloadSurah : QuranAction

    object Retry : QuranAction
    object ClearError : QuranAction
}

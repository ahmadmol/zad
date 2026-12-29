package com.example.feature.quran.presentation

/**
 * Pinch zoom commits one font size when the fingers lift. While the gesture moves,
 * only a graphics-layer scale changes, so the Quran text is not remeasured per event.
 * One-finger paging stays available at the fitted size.
 */
internal object QuranZoomPolicy {
    const val FIT_FONT = 28f
    private const val PAN_THRESHOLD = 28.5f / FIT_FONT

    fun canSwipe(fontSize: Float) = !blocksHorizontalPaging(fontSize / FIT_FONT, 1)
    fun showControls(fontSize: Float) = fontSize != FIT_FONT

    const val MIN_FONT = 20f
    const val MAX_FONT = 48f

    fun committedFontSize(currentFontSize: Float, gestureScale: Float): Float =
        (currentFontSize * gestureScale).coerceIn(MIN_FONT, MAX_FONT)

    fun blocksHorizontalPaging(liveZoom: Float, pressedPointers: Int): Boolean =
        pressedPointers >= 2 || liveZoom > PAN_THRESHOLD

    /** Ending a pinch only changes the font scale. The reading anchor stays put. */
    fun anchorAfterZoomCommit(anchor: ReadingAnchor): ReadingAnchor = anchor
}

@androidx.compose.runtime.Immutable
internal data class ReadingAnchor(val surahId: Int, val ayahNumber: Int, val pageIndex: Int)

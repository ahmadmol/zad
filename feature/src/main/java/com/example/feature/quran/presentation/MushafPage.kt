package com.example.feature.quran.presentation

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.QuranDecorativeGreen
import com.example.designsystem.theme.QuranInk
import com.example.feature.R
import com.example.feature.quran.domain.model.QuranNavigation
import com.example.feature.quran.domain.model.Verse
import org.json.JSONArray
import kotlin.math.abs
import androidx.compose.ui.res.stringResource

/** Presentation assets only. IDs are matched against the application's existing Quran text. */
@androidx.compose.runtime.Immutable
internal data class MushafPage(val number: Int, val verses: List<Verse>, val names: Map<Int, String>)

/** Parsed once per process: reopening the reader must not re-read 1.8 MB of JSON. */
private object MushafPageCache {
    @Volatile var pages: List<MushafPage>? = null
}

internal fun loadMushafPages(context: Context): List<MushafPage> =
    MushafPageCache.pages ?: synchronized(MushafPageCache) {
        MushafPageCache.pages ?: parseMushafPages(context.applicationContext).also { MushafPageCache.pages = it }
    }

private fun parseMushafPages(context: Context): List<MushafPage> {
    val full = JSONArray(context.assets.open("quran_full.json").bufferedReader().use { it.readText() })
    val starts = JSONArray(context.assets.open("mushaf_page_starts.json").bufferedReader().use { it.readText() })
    val verses = mutableListOf<Verse>()
    val names = mutableMapOf<Int, String>()
    for (s in 0 until full.length()) {
        val surah = full.getJSONObject(s)
        val id = surah.getInt("id")
        names[id] = surah.getString("name")
        val ayahs = surah.getJSONArray("verses")
        for (v in 0 until ayahs.length()) {
            val ayah = ayahs.getJSONObject(v)
            verses += Verse(verses.size + 1, id, ayah.getInt("id"), ayah.getString("text"))
        }
    }
    val indexByKey = HashMap<Long, Int>(verses.size * 2)
    verses.forEachIndexed { i, v -> indexByKey[v.surahId * 1000L + v.verseNumber] = i }
    val offsets = (0 until starts.length()).map { p ->
        val key = starts.getJSONArray(p)
        requireNotNull(indexByKey[key.getInt(0) * 1000L + key.getInt(1)])
    } + verses.size
    require(starts.length() == 604 && verses.size == 6236 && offsets.zipWithNext().all { it.first < it.second })
    return (0 until 604).map { MushafPage(it + 1, verses.subList(offsets[it], offsets[it + 1]).toList(), names) }
}

internal fun List<MushafPage>.pageFor(surahId: Int, verseNumber: Int): Int {
    val exact = indexOfFirst { page ->
        page.verses.any { it.surahId == surahId && it.verseNumber == verseNumber }
    }
    if (exact >= 0) return exact
    val surahFallback = indexOfFirst { page ->
        page.verses.any { it.surahId == surahId }
    }
    return surahFallback.coerceAtLeast(0)
}

/** Juz (1..30) that contains the given ayah, from the Hafs/Madinah juz boundaries. */
internal fun juzFor(surahId: Int, verseNumber: Int): Int {
    val index = QuranNavigation.juzStarts.indexOfLast { (s, v) -> s < surahId || (s == surahId && v <= verseNumber) }
    return (index + 1).coerceIn(1, 30)
}

/**
 * A full-screen text page: running header (surah • juz), the page text fitted to fill the
 * remaining space, and the page number. No artwork frame, so the text gets the whole screen
 * on phones and tablets, and colors follow light / dark reading themes.
 */
@Composable
internal fun MushafPageSurface(
    page: MushafPage,
    requestedFontSize: Float,
    activeSurahId: Int?,
    activeVerseNumber: Int?,
    onVerse: (Verse) -> Unit,
    onZoomFontSize: (Float) -> Unit = {},
    onToggleChrome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = IhsanTheme.isDark
    val ink = if (isDark) IhsanTheme.colors.textPrimary else QuranInk
    val accent = if (isDark) IhsanTheme.colors.accentContent else QuranDecorativeGreen
    val muted = IhsanTheme.colors.textSecondary
    val highlight = accent.copy(alpha = if (isDark) 0.30f else 0.20f)
    val font = remember { FontFamily(Font(R.font.amiri_quran)) }

    val zoom = (requestedFontSize / QuranZoomPolicy.FIT_FONT).coerceIn(.7f, 2f)
    var gestureScale by remember(page.number) { mutableFloatStateOf(1f) }
    val liveZoom by rememberUpdatedState((zoom * gestureScale).coerceIn(.7f, 2f))
    var pan by remember(page.number) { mutableStateOf(Offset.Zero) }
    val currentFontSize by rememberUpdatedState(requestedFontSize)
    val updateFontSize by rememberUpdatedState(onZoomFontSize)
    val toggleChrome by rememberUpdatedState(onToggleChrome)
    val openVerse by rememberUpdatedState(onVerse)

    val first = page.verses.first()
    val headerSurah = page.names[first.surahId].orEmpty()
    val juz = remember(page.number) { juzFor(first.surahId, first.verseNumber) }

    BoxWithConstraints(modifier.clipToBounds().semantics(mergeDescendants = true) {
        customActions = page.verses.map { verse ->
            CustomAccessibilityAction("خيارات الآية ${verse.verseNumber} من سورة ${page.names[verse.surahId].orEmpty()}") {
                onVerse(verse); true
            }
        }
    }) {
        val panLimitX by rememberUpdatedState(with(LocalDensity.current) { maxWidth.toPx() } * (liveZoom - 1f).coerceAtLeast(0f) / 2f)
        val panLimitY by rememberUpdatedState(with(LocalDensity.current) { maxHeight.toPx() } * (liveZoom - 1f).coerceAtLeast(0f) / 2f)
        androidx.compose.runtime.LaunchedEffect(requestedFontSize, maxWidth, maxHeight) {
            pan = if (QuranZoomPolicy.canSwipe(requestedFontSize)) Offset.Zero else Offset(
                pan.x.coerceIn(-panLimitX, panLimitX), pan.y.coerceIn(-panLimitY, panLimitY)
            )
        }

        // Pinch updates a local scale only. The fitted text is measured again once, when the
        // gesture ends, instead of on every pointer move. A plain tap toggles the reader chrome.
        val zoomAndPanGesture = Modifier.pointerInput(page.number, requestedFontSize) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var pinched = false
                var handled = down.isConsumed
                var dragged = false
                do {
                    val event = awaitPointerEvent()
                    handled = handled || event.changes.any { it.isConsumed }
                    dragged = dragged || event.changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }
                    val pressedCount = event.changes.count { it.pressed }
                    if (pressedCount >= 2) {
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        if (abs(zoomChange - 1f) > 0.001f || panChange != Offset.Zero) {
                            pinched = true
                            gestureScale = (gestureScale * zoomChange).coerceIn(0.7f / zoom, 2f / zoom)
                            if (QuranZoomPolicy.blocksHorizontalPaging(liveZoom, 1)) {
                                pan = Offset(
                                    (pan.x + panChange.x).coerceIn(-panLimitX, panLimitX),
                                    (pan.y + panChange.y).coerceIn(-panLimitY, panLimitY)
                                )
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } else if (pressedCount == 1 && QuranZoomPolicy.blocksHorizontalPaging(liveZoom, pressedCount)) {
                        val panChange = event.calculatePan()
                        if (panChange.getDistance() > 2f) {
                            pinched = true
                            pan = Offset(
                                (pan.x + panChange.x).coerceIn(-panLimitX, panLimitX),
                                (pan.y + panChange.y).coerceIn(-panLimitY, panLimitY)
                            )
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                } while (event.changes.any { it.pressed })
                if (pinched && abs(gestureScale - 1f) > 0.01f) {
                    updateFontSize(QuranZoomPolicy.committedFontSize(currentFontSize, gestureScale))
                } else if (!pinched && !handled && !dragged) {
                    toggleChrome()
                }
                gestureScale = 1f
            }
        }

        Column(
            Modifier.fillMaxSize().then(zoomAndPanGesture).graphicsLayer {
                scaleX = liveZoom; scaleY = liveZoom; translationX = pan.x; translationY = pan.y
            }.padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Running header: surah name and juz, as printed in the Madinah mushaf.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("سورة $headerSurah", fontFamily = font, fontSize = 17.sp, color = accent,
                    modifier = Modifier.weight(1f), maxLines = 1)
                Text(stringResource(R.string.ui_mushaf_page_762b15ea, toArabicNumerals(juz)), fontFamily = font, fontSize = 17.sp, color = accent, maxLines = 1)
            }
            HorizontalDivider(Modifier.padding(top = 4.dp, bottom = 6.dp), thickness = 0.8.dp, color = accent.copy(alpha = 0.35f))

            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds(), contentAlignment = Alignment.Center) {
                val density = LocalDensity.current
                val measurer = rememberTextMeasurer()
                val text = remember(page, activeSurahId, activeVerseNumber, ink, accent, highlight) {
                    buildAnnotatedString {
                        page.verses.forEachIndexed { index, verse ->
                            if (verse.verseNumber == 1) {
                                if (index > 0) append("\n")
                                withStyle(ParagraphStyle(textAlign = TextAlign.Center)) {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accent)) {
                                        append("سُورَةُ ${page.names[verse.surahId].orEmpty()}")
                                    }
                                    // Al-Fatihah's basmala is its first ayah; At-Tawbah has none.
                                    if (verse.surahId != 1 && verse.surahId != 9) append("\nبِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
                                }
                            }
                            pushStringAnnotation("verse", index.toString())
                            val active = verse.surahId == activeSurahId && verse.verseNumber == activeVerseNumber
                            withStyle(SpanStyle(color = if (active) accent else ink, background = if (active) highlight else Color.Unspecified)) {
                                append(verse.text)
                            }
                            withStyle(SpanStyle(color = accent)) {
                                append(" ۝${toArabicNumerals(verse.verseNumber)} ")
                            }
                            pop()
                            if (page.number <= 2 && index < page.verses.lastIndex) append("\n")
                        }
                    }
                }
                val width = with(density) { maxWidth.roundToPx() }
                val height = with(density) { maxHeight.roundToPx() }
                val align = if (page.number <= 2) TextAlign.Center else TextAlign.Justify
                // Largest size whose full page fits the available area (fit once per page and size).
                val fitted = remember(page.number, width, height, density.fontScale, density.density) {
                    var min = 24
                    var max = 80
                    while (min < max) {
                        val candidate = (min + max + 1) / 2
                        val size = candidate / 2f
                        val result = measurer.measure(text, style = TextStyle(fontFamily = font, fontSize = size.sp,
                            lineHeight = (size * 1.75f).sp, textDirection = TextDirection.Rtl, textAlign = align),
                            constraints = Constraints(maxWidth = width, maxHeight = height))
                        if (result.hasVisualOverflow) max = candidate - 1 else min = candidate
                    }
                    min / 2f
                }
                var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                Text(text, color = ink, fontFamily = font, fontSize = fitted.sp, lineHeight = (fitted * 1.75f).sp,
                    textAlign = align, style = TextStyle(textDirection = TextDirection.Rtl), onTextLayout = { layout = it },
                    modifier = Modifier.fillMaxWidth().pointerInput(page, text) {
                        fun verseAt(point: Offset): Verse? {
                            val measured = layout ?: return null
                            val line = measured.getLineForVerticalPosition(point.y)
                            if (point.x < measured.getLineLeft(line) || point.x > measured.getLineRight(line)) return null
                            val offset = measured.getOffsetForPosition(point)
                            val index = text.getStringAnnotations("verse", offset, offset).firstOrNull()?.item?.toIntOrNull()
                            return index?.let(page.verses::getOrNull)
                        }
                        detectTapGestures(
                            // One meaning per gesture: tap shows or hides the tools, long press acts on the ayah.
                            onTap = { toggleChrome() },
                            onLongPress = { point -> verseAt(point)?.let(openVerse) }
                        )
                    })
            }

            // Page number, centred as in the printed mushaf.
            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                Text(
                    toArabicNumerals(page.number),
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                )
            }
        }
    }
}

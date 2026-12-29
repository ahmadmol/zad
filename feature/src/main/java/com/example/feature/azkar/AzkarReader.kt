package com.example.feature.azkar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanArchIcon
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.component.ihsanPressScale
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.designsystem.theme.rememberIhsanMotionEnabled
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.core.util.arabic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.designsystem.R as DesignR

/** Where reading continues: the first unfinished zikr after [from], then any earlier one. Null when all are done. */
internal fun nextOpenZikr(azkar: List<Zikr>, from: Int = -1): Int? {
    fun open(zikr: Zikr) = zikr.targetCount > 0 && !zikr.isCompleted
    return azkar.withIndex().firstOrNull { it.index > from && open(it.value) }?.index
        ?: azkar.indexOfFirst(::open).takeIf { it >= 0 }
}

/** Long texts get a smaller base size so most azkar fit without scrolling; the reader's own size setting scales it. */
internal fun zikrTextSize(text: String, preferred: Float): Float =
    (when { text.length > 330 -> 20f; text.length > 130 -> 22f; else -> 26f }) * (preferred / 24f)

private const val ADVANCE_DELAY_MS = 550L

/** One zikr at a time. The whole card counts, and a finished zikr moves on by itself. */
@Composable
internal fun AzkarReader(
    azkar: List<Zikr>,
    category: String?,
    startId: Long?,
    fontSize: Float,
    vibrate: Boolean,
    onAction: (AzkarAction) -> Unit,
    onReset: () -> Unit
) {
    val colors = IhsanTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val motion = rememberIhsanMotionEnabled()
    val start = remember { azkar.indexOfFirst { it.id == startId }.takeIf { it >= 0 } ?: nextOpenZikr(azkar) }
    val pager = rememberPagerState(start ?: 0) { azkar.size }
    var finished by rememberSaveable { mutableStateOf(start == null && azkar.any { it.targetCount > 0 }) }
    var counting by remember { mutableStateOf<Long?>(null) }
    val index = pager.currentPage.coerceIn(0, azkar.lastIndex)
    val current = azkar[index]
    val allDone = azkar.any { it.targetCount > 0 } && nextOpenZikr(azkar) == null

    suspend fun advance() {
        val next = nextOpenZikr(azkar, index)
        when {
            next == null -> finished = true
            motion -> pager.animateScrollToPage(next)
            else -> pager.scrollToPage(next)
        }
    }
    // Move on only after a count finished this zikr. Undoing or turning the page cancels the wait.
    LaunchedEffect(counting, current.id, current.isCompleted) {
        if (counting != current.id || !current.isCompleted) return@LaunchedEffect
        if (vibrate) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(ADVANCE_DELAY_MS)
        counting = null
        // Its own job: turning the page changes this effect's keys and would cancel the animation half way.
        scope.launch { advance() }
    }

    if (finished && allDone) {
        AzkarFinished(category, onRestart = {
            onReset(); finished = false; counting = null
            scope.launch { pager.scrollToPage(0) }
        }, onReview = { finished = false; scope.launch { pager.scrollToPage(0) } })
        return
    }

    val count = {
        if (current.isCompleted) scope.launch { advance() }
        else {
            counting = current.id
            if (vibrate) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onAction(AzkarAction.OnIncrement(current.id))
        }
        Unit
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(stringResource(R.string.azkar_position, (index + 1).arabic(), azkar.size.arabic()), Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Text(stringResource(R.string.azkar_finished_count, azkar.count { it.isCompleted }.arabic()),
                    style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            }
            ZikrSegments(azkar, index)
        }
        HorizontalPager(pager, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 12.dp,
            key = { azkar.getOrNull(it)?.id ?: it }) { page ->
            azkar.getOrNull(page)?.let { zikr ->
                ZikrPage(zikr, fontSize, note = if (page == 0) periodNote(category) else null, onCount = { if (page == index) count() },
                    onFavorite = { onAction(AzkarAction.OnToggleFavorite(zikr.id)) })
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            IhsanIconButton(DesignR.drawable.ihsan_icon_undo, stringResource(R.string.azkar_undo), {
                counting = null
                onAction(AzkarAction.OnUndo(current.id))
            }, enabled = current.currentCount > 0)
            ZikrCounter(current, count)
            IhsanIconButton(DesignR.drawable.ihsan_icon_chevron, stringResource(R.string.azkar_next), {
                counting = null
                scope.launch {
                    when {
                        index < azkar.lastIndex -> pager.animateScrollToPage(index + 1)
                        allDone -> finished = true
                    }
                }
            }, enabled = index < azkar.lastIndex || allDone)
        }
    }
}

@Composable
private fun ZikrPage(zikr: Zikr, fontSize: Float, note: Int?, onCount: () -> Unit, onFavorite: () -> Unit) {
    val colors = IhsanTheme.colors
    val size = zikrTextSize(zikr.text, fontSize)
    var showSource by rememberSaveable(zikr.id) { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    Surface(
        Modifier.fillMaxSize(),
        shape = RoundedCornerShape(26.dp), color = colors.surfaceElevated, contentColor = colors.textPrimary,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(Modifier.clickable(interaction, indication = null, onClickLabel = stringResource(R.string.azkar_count), onClick = onCount)) {
            Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(zikr.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = colors.accentContent)
                IhsanIconButton(if (zikr.isFavorite) DesignR.drawable.ihsan_icon_heart_filled else DesignR.drawable.ihsan_icon_heart,
                    stringResource(if (zikr.isFavorite) R.string.azkar_remove_favorite else R.string.azkar_add_favorite),
                    onFavorite, tint = if (zikr.isFavorite) colors.goldContent else colors.textSecondary)
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (note != null) Text(stringResource(note), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
                        textAlign = TextAlign.Center) else Box(Modifier)
                    Text(zikr.text, Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center,
                        style = IhsanTheme.readingTypography.devotional.copy(fontSize = size.sp, lineHeight = (size * 1.9f).sp))
                    if (zikr.source.isNotBlank()) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TextButton({ showSource = !showSource }, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.azkar_source)) }
                        if (showSource) Text(zikr.source, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
                            textAlign = TextAlign.Center)
                    } else Box(Modifier)
                }
            }
        }
    }
}

@Composable
private fun ZikrCounter(zikr: Zikr, onCount: () -> Unit) {
    val colors = IhsanTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shown = if (zikr.targetCount > 0) zikr.currentCount.coerceAtMost(zikr.targetCount) else zikr.currentCount
    val description = if (zikr.targetCount > 0) stringResource(R.string.azkar_count_state, shown.arabic(), zikr.targetCount.arabic())
        else stringResource(R.string.azkar_count_free_state, shown.arabic())
    val track = colors.onBrand.copy(alpha = .22f)
    val gold = colors.goldOnBrand
    Box(
        Modifier.size(104.dp).ihsanPressScale(interaction).clip(CircleShape).background(colors.brand)
            .clickable(interaction, indication = null, onClick = onCount)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onCount(); true }
            },
        contentAlignment = Alignment.Center
    ) {
        if (zikr.targetCount > 0) Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val stroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = stroke)
            if (shown > 0) drawArc(gold, -90f, 360f * shown / zikr.targetCount, false, Offset(inset, inset), arc, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(shown.arabic(), style = MaterialTheme.typography.headlineLarge, color = colors.onBrand, maxLines = 1)
            if (zikr.targetCount > 0) Text(stringResource(R.string.azkar_of, zikr.targetCount.arabic()),
                style = MaterialTheme.typography.labelMedium, color = colors.onBrandMuted, maxLines = 1)
        }
    }
}

@Composable
private fun ZikrSegments(azkar: List<Zikr>, index: Int) {
    val colors = IhsanTheme.colors
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(if (azkar.size > 25) 1.dp else 3.dp)) {
        azkar.forEachIndexed { i, zikr ->
            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(
                when { zikr.isCompleted -> colors.accentContent; i == index -> colors.goldAccent; else -> colors.progressTrack }
            ))
        }
    }
}

@Composable
private fun AzkarFinished(category: String?, onRestart: () -> Unit, onReview: () -> Unit) {
    val colors = IhsanTheme.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
        IhsanArchIcon(DesignR.drawable.ihsan_icon_check, size = 84.dp)
        Text(stringResource(R.string.azkar_finished_title, category ?: stringResource(R.string.azkar_favorites)),
            style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, textAlign = TextAlign.Center)
        Text(stringResource(R.string.azkar_finished_message), style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
        periodClosing(category)?.let {
            Text(stringResource(R.string.azkar_general_dua), style = MaterialTheme.typography.titleSmall, color = colors.accentContent)
            Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, textAlign = TextAlign.Center)
        }
        IhsanButton(onClick = onReview) { Text(stringResource(R.string.azkar_review)) }
        TextButton(onRestart, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.azkar_start_again)) }
    }
}

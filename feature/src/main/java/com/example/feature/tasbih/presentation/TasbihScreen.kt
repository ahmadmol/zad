package com.example.feature.tasbih.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanMessageHost
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.IhsanSegmentedChoice
import com.example.designsystem.component.ihsanPressScale
import com.example.designsystem.component.rememberIhsanMessages
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.core.util.arabic
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import com.example.designsystem.R as DesignR

/** A counter that never stops: reaching the goal closes a round and starts the next one. */
@Composable
fun TasbihScreen(
    viewModel: TasbihViewModel = koinViewModel(),
    onNavigateBack: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val colors = IhsanTheme.colors
    val messages = rememberIhsanMessages()
    val tasbih = state.currentTasbih

    val roundDone = stringResource(R.string.tasbih_round_done, state.rounds.arabic())
    val cleared = stringResource(R.string.tasbih_cleared)
    val undo = stringResource(R.string.azkar_undo)
    // Announce a round only when counting closed it, not when a reset is undone or the goal changes.
    var seen by remember { mutableStateOf<Triple<Long, Int, Int>?>(null) }
    LaunchedEffect(tasbih?.id, state.goal, state.total) {
        val id = tasbih?.id ?: return@LaunchedEffect
        val before = seen
        seen = Triple(id, state.goal, state.total)
        if (before != null && before.first == id && before.second == state.goal &&
            state.total - before.third in 1..5 && state.rounds > before.third / state.goal) {
            if (state.isVibrationEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            messages.show(roundDone)
        }
    }
    LaunchedEffect(state.error, tasbih == null) {
        if (state.error != null && tasbih != null) {
            messages.show(state.error.orEmpty())
            viewModel.onAction(TasbihAction.OnErrorShown)
        }
    }

    Surface(Modifier.fillMaxSize(), color = colors.surfaceBase, contentColor = colors.textPrimary) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                IhsanScreenTitle(stringResource(R.string.tasbih_title), onBack = onNavigateBack) {
                    IhsanIconButton(DesignR.drawable.ihsan_icon_list, stringResource(R.string.tasbih_statistics), onNavigateToStatistics)
                    val on = state.isVibrationEnabled
                    IhsanIconButton(DesignR.drawable.ihsan_icon_vibrate, stringResource(R.string.ui_tasbih_screen_6e3c1674),
                        { viewModel.onAction(TasbihAction.OnToggleVibration) },
                        Modifier.alpha(if (on) 1f else .45f).semantics { stateDescription = if (on) "مفعّل" else "متوقف" })
                }
                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IhsanLoadingState(message = stringResource(R.string.common_loading))
                    }
                    tasbih == null && state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IhsanErrorState(title = stringResource(R.string.common_retry), message = state.error.orEmpty(),
                            retryLabel = stringResource(R.string.common_retry), onRetry = { viewModel.onAction(TasbihAction.Retry) })
                    }
                    tasbih == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        IhsanEmptyState(title = stringResource(R.string.tasbih_empty_title), message = stringResource(R.string.tasbih_empty_subtitle))
                    }
                    else -> Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        DhikrChooser(state.tasbihList, state.selectedTasbihIndex) { viewModel.onAction(TasbihAction.OnSelectTasbih(it)) }
                        TasbihCounter(state.count, state.goal) {
                            if (state.isVibrationEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onAction(TasbihAction.OnIncrement(tasbih.id))
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton({ viewModel.onAction(TasbihAction.OnUndo(tasbih.id)) }, enabled = state.total > 0, colors = ihsanTextButtonColors()) {
                                Icon(painterResource(DesignR.drawable.ihsan_icon_undo), null, Modifier.size(20.dp))
                                Text(undo, Modifier.padding(start = 6.dp))
                            }
                            Text(stringResource(R.string.tasbih_rounds, state.rounds.arabic()), style = MaterialTheme.typography.titleMedium)
                            TextButton({
                                val total = state.total
                                viewModel.onAction(TasbihAction.OnReset(tasbih.id))
                                messages.show(cleared, undo) { viewModel.onAction(TasbihAction.OnRestore(tasbih.id, total)) }
                            }, enabled = state.total > 0, colors = ihsanTextButtonColors()) {
                                Icon(painterResource(DesignR.drawable.ihsan_icon_reset), null, Modifier.size(20.dp))
                                Text(stringResource(R.string.tasbih_clear), Modifier.padding(start = 6.dp))
                            }
                        }
                        val goalLabel = stringResource(R.string.tasbih_goal)
                        IhsanSegmentedChoice(state.goalOptions.map { it.arabic() }, state.goalOptions.indexOf(state.goal),
                            { viewModel.onAction(TasbihAction.OnSetGoal(tasbih.id, state.goalOptions[it])) },
                            Modifier.semantics { contentDescription = goalLabel })
                        Text(stringResource(R.string.tasbih_totals, state.todayCount.arabic(), state.weekCount.arabic(), state.monthCount.arabic()),
                            style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, textAlign = TextAlign.Center)
                    }
                }
            }
            IhsanMessageHost(messages, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}

/** Swipe or use the arrows; the dots show how many there are. */
@Composable
private fun DhikrChooser(list: List<Zikr>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = IhsanTheme.colors
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(selected) { list.size }
    val latestSelected by rememberUpdatedState(selected)
    val latestSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(selected) { if (pager.currentPage != selected && !pager.isScrollInProgress) pager.scrollToPage(selected) }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { if (it != latestSelected && it < list.size) latestSelect(it) } }
    fun move(step: Int) { scope.launch { pager.animateScrollToPage((pager.currentPage + step).coerceIn(0, list.lastIndex)) } }

    Row(verticalAlignment = Alignment.CenterVertically) {
        IhsanIconButton(DesignR.drawable.ihsan_icon_chevron, stringResource(R.string.tasbih_previous), { move(-1) },
            Modifier.scale(scaleX = -1f, scaleY = 1f), enabled = pager.currentPage > 0)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalPager(pager, key = { list.getOrNull(it)?.id ?: it }) { page ->
                Box(Modifier.fillMaxWidth().heightIn(min = 76.dp), contentAlignment = Alignment.Center) {
                    Text(list.getOrNull(page)?.text.orEmpty(), textAlign = TextAlign.Center,
                        style = IhsanTheme.readingTypography.devotional.copy(fontSize = 24.sp, lineHeight = 40.sp))
                }
            }
            if (list.size > 1) Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                list.indices.forEach { i ->
                    val on = i == pager.currentPage
                    Box(Modifier.width(if (on) 18.dp else 7.dp).heightIn(min = 7.dp).clip(CircleShape)
                        .background(if (on) colors.accentContent else colors.progressTrack))
                }
            }
        }
        IhsanIconButton(DesignR.drawable.ihsan_icon_chevron, stringResource(R.string.tasbih_next), { move(1) }, enabled = pager.currentPage < list.lastIndex)
    }
}

@Composable
internal fun TasbihCounter(count: Int, goal: Int, onIncrement: () -> Unit) {
    val colors = IhsanTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val track = colors.onBrand.copy(alpha = .2f)
    val gold = colors.goldOnBrand
    // The number lives in a fixed circle, so it takes only part of a very large system font size.
    val numberSize = 96f / LocalDensity.current.fontScale.coerceAtLeast(1f) * LocalDensity.current.fontScale.coerceIn(1f, 1.2f)
    Surface(
        onClick = onIncrement,
        modifier = Modifier.widthIn(max = 292.dp).fillMaxWidth(.88f).aspectRatio(1f).ihsanPressScale(interaction)
            .semantics(mergeDescendants = true) {
                contentDescription = "عداد التسبيح"
                stateDescription = "$count من $goal"
            },
        shape = CircleShape, color = colors.brand, contentColor = colors.onBrand, interactionSource = interaction
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val stroke = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val arc = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = stroke)
                if (count > 0) drawArc(gold, -90f, 360f * count / goal, false, Offset(inset, inset), arc, style = stroke)
            }
            Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(count.arabic(), style = MaterialTheme.typography.displayLarge.copy(fontSize = numberSize.sp, lineHeight = (numberSize * 1.1f).sp), maxLines = 1)
                Text(stringResource(R.string.azkar_of, goal.arabic()), style = MaterialTheme.typography.titleMedium, color = colors.onBrandMuted)
            }
        }
    }
}

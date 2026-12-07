package com.example.feature.tasbih.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanMotion
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.OnSurfaceDark
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.designsystem.theme.rememberIhsanMotionEnabled
import com.example.feature.R
import com.example.feature.core.notification.UserMessageNotifier
import org.koin.androidx.compose.koinViewModel
import com.example.designsystem.R as DesignR

@Composable
fun TasbihScreen(
    viewModel: TasbihViewModel = koinViewModel(),
    onNavigateBack: () -> Unit = {},
    onNavigateHome: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val colors = IhsanTheme.colors
    var pendingResetId by rememberSaveable { mutableStateOf<Long?>(null) }

    Surface(Modifier.fillMaxSize(), color = colors.surfaceBase) {
        Column {
            IhsanTopBar(
                title = stringResource(R.string.tasbih_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    IhsanHeaderAction(Icons.Outlined.BarChart, "الإحصائيات", onNavigateToStatistics)
                }
            )
            val tasbih = state.currentTasbih
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IhsanLoadingState(message = stringResource(R.string.common_loading))
                }
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IhsanErrorState(
                        title = stringResource(R.string.common_retry),
                        message = state.error,
                        retryLabel = stringResource(R.string.common_retry),
                        onRetry = { viewModel.onAction(TasbihAction.Retry) }
                    )
                }
                tasbih == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IhsanEmptyState(
                        title = stringResource(R.string.tasbih_empty_title),
                        message = stringResource(R.string.tasbih_empty_subtitle)
                    )
                }
                else -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.tasbihList.size > 1) {
                        LazyRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(state.tasbihList, key = { _, zikr -> zikr.id }) { index, zikr ->
                                val selected = index == state.selectedTasbihIndex
                                Surface(
                                    onClick = { viewModel.onAction(TasbihAction.OnSelectTasbih(index)) },
                                    modifier = Modifier.heightIn(min = 48.dp).semantics { this.selected = selected },
                                    shape = CircleShape,
                                    color = if (selected) colors.brand else colors.surfaceElevated,
                                    contentColor = if (selected) colors.onBrand else colors.textPrimary,
                                    border = if (selected) null else BorderStroke(1.dp, colors.borderSubtle)
                                ) {
                                    Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(zikr.title.ifBlank { zikr.text.take(16) }, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    TasbihArch(
                        count = tasbih.currentCount,
                        target = tasbih.targetCount,
                        dhikr = tasbih.text.ifBlank { "سبحان الله" },
                        completed = tasbih.isCompleted,
                        onIncrement = {
                            if (tasbih.isCompleted) {
                                UserMessageNotifier.notify(
                                    context, "اكتمل العدد (" + tasbih.targetCount + ")، اضغط إعادة الضبط لبدء دورة جديدة"
                                )
                            } else {
                                if (state.isVibrationEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.onAction(TasbihAction.OnIncrement(tasbih.id))
                            }
                        }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        TasbihActionButton(DesignR.drawable.ihsan_icon_reset, stringResource(R.string.settings_clear_data_confirm_btn), enabled = tasbih.currentCount > 0) {
                            pendingResetId = tasbih.id
                        }
                        TasbihActionButton(DesignR.drawable.ihsan_icon_vibrate, stringResource(R.string.ui_tasbih_screen_6e3c1674), active = state.isVibrationEnabled) {
                            viewModel.onAction(TasbihAction.OnToggleVibration)
                        }
                    }

                    Text(stringResource(R.string.ui_tasbih_screen_d962e323), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TasbihStatistic(state.monthCount, stringResource(R.string.ui_tasbih_screen_b7523863), Modifier.weight(1f))
                        TasbihStatistic(state.weekCount, stringResource(R.string.ui_tasbih_screen_e97122ce), Modifier.weight(1f))
                        TasbihStatistic(state.todayCount, "اليوم", Modifier.weight(1f))
                    }
                    IhsanSecondaryButton(onNavigateHome, Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Icon(painterResource(DesignR.drawable.ihsan_icon_home), null, Modifier.size(20.dp))
                        Text(stringResource(R.string.ui_tasbih_screen_3fb53126), Modifier.padding(horizontal = 8.dp))
                    }
                }
            }
        }
    }

    pendingResetId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingResetId = null },
            icon = {
                Icon(painterResource(DesignR.drawable.ihsan_icon_reset), null, tint = MaterialTheme.colorScheme.error)
            },
            title = { Text(stringResource(R.string.sprint_reset_title)) },
            text = { Text(stringResource(R.string.sprint_reset_message)) },
            containerColor = colors.surfaceElevated,
            confirmButton = {
                IhsanButton(
                    onClick = {
                        viewModel.onAction(TasbihAction.OnReset(id))
                        pendingResetId = null
                    },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) { Text(stringResource(R.string.sprint_reset_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetId = null }, colors = ihsanTextButtonColors()) {
                    Text(stringResource(R.string.sprint_cancel))
                }
            }
        )
    }
}

@Composable
internal fun TasbihArch(count: Int, target: Int, dhikr: String, completed: Boolean, onIncrement: () -> Unit) {
    val colors = IhsanTheme.colors
    val animate = rememberIhsanMotionEnabled()
    val interaction = remember { MutableInteractionSource() }
    val ratio = if (target > 0) (count.toFloat() / target).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(
        ratio, tween(if (animate) IhsanMotion.Quick else 0), label = "tasbihProgress"
    )
    val countStyle = if (LocalDensity.current.fontScale < 1.3f && count < 1000) {
        MaterialTheme.typography.displayLarge
    } else {
        MaterialTheme.typography.displayMedium
    }
    val foreground = if (completed) OnSurfaceDark else colors.onBrand
    BoxWithConstraints(Modifier.widthIn(max = 300.dp).fillMaxWidth(.88f)) {
        val archWidth = maxWidth
        Surface(
            onClick = onIncrement,
            modifier = Modifier.fillMaxWidth().heightIn(min = 318.dp)
                .ihsanPressScale(interaction)
                .semantics(mergeDescendants = true) {
                    contentDescription = "عداد التسبيح"
                    stateDescription = if (completed) "اكتمل العدد" else "$count من $target"
                },
            shape = ihsanArchShape(archWidth / 2, 36.dp),
            color = if (completed) colors.goldAccent else colors.brand,
            contentColor = foreground,
            interactionSource = interaction
        ) {
            Column(
                Modifier.padding(start = 36.dp, end = 36.dp, top = 72.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (completed) Icon(painterResource(DesignR.drawable.ihsan_icon_check), null, Modifier.size(22.dp))
                if (animate) {
                    AnimatedContent(
                        targetState = count,
                        transitionSpec = {
                            (fadeIn(tween(IhsanMotion.Quick)) + slideInVertically(tween(IhsanMotion.Quick)) { it / 8 })
                                .togetherWith(fadeOut(tween(IhsanMotion.Quick)))
                        },
                        label = "tasbihCount"
                    ) { value -> Text(value.toString(), style = countStyle, modifier = Modifier.clearAndSetSemantics {}) }
                } else {
                    Text(count.toString(), style = countStyle, modifier = Modifier.clearAndSetSemantics {})
                }
                Text(dhikr, style = IhsanTheme.readingTypography.devotional, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                IhsanBentoProgress(progress, Modifier.widthIn(max = 180.dp), if (completed) foreground else colors.goldAccent,
                    foreground.copy(alpha = .26f))
                Spacer(Modifier.height(8.dp))
                Text(if (completed) "اكتمل العدد" else "$count من $target", style = MaterialTheme.typography.bodySmall,
                    color = if (completed) foreground else colors.onBrandMuted, modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}

@Composable
private fun TasbihActionButton(icon: Int, label: String, enabled: Boolean = true, active: Boolean? = null, onClick: () -> Unit) {
    val colors = IhsanTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            onClick = onClick, enabled = enabled,
            modifier = Modifier.size(48.dp).semantics {
                contentDescription = label
                active?.let { stateDescription = if (it) "مفعّل" else "متوقف" }
            },
            shape = CircleShape,
            color = if (active == true) colors.surfaceMint else colors.surfaceElevated,
            contentColor = if (enabled) colors.accentContent else colors.textDisabled,
            border = BorderStroke(1.dp, colors.borderSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(20.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary, modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun TasbihStatistic(count: Int, label: String, modifier: Modifier) {
    IhsanBentoTile(modifier, contentPadding = 8.dp) {
        Text(count.toString(), Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.titleMedium)
        Text(label, Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

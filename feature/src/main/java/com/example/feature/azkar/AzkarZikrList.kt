package com.example.feature.azkar

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.azkar.presentation.AzkarViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun AzkarList(
    azkar: List<Zikr>,
    category: String?,
    fontSize: Float,
    onAction: (AzkarAction) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (category != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        color = IhsanTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .semantics { heading() }
                    )
                    TextButton(
                        onClick = { onAction(AzkarAction.OnResetCategory(category)) },
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    , colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(stringResource(R.string.azkar_reset_all))
                    }
                }
            }
            val tracked = azkar.filter { it.targetCount > 0 }
            if (tracked.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)) {
                        val completed = tracked.count { it.isCompleted }
                        Text(stringResource(R.string.azkar_collection_progress, completed, tracked.size),
                            style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { completed.toFloat() / tracked.size },
                            modifier = Modifier.fillMaxWidth()
                        )
                        when (category) {
                            "أذكار المساء" -> Text(stringResource(R.string.azkar_evening_time),
                                style = MaterialTheme.typography.bodySmall)
                            "أذكار بعد الصلاة" -> Text(stringResource(R.string.azkar_after_prayer_note),
                                style = MaterialTheme.typography.bodySmall)
                            else -> Unit
                        }
                    }
                }
            }
        }

        val prayerTasbih = azkar.filter { it.collectionId == "ps-6" || it.collectionId == "ps-7" || it.collectionId == "ps-8" }
        items(azkar, key = { it.id }) { zikr ->
            if (category == "أذكار بعد الصلاة" && prayerTasbih.size == 3 && zikr.id == prayerTasbih.first().id) {
                Text(stringResource(R.string.azkar_post_prayer_tasbih,
                    prayerTasbih.sumOf { it.currentCount.coerceIn(0, it.targetCount) }),
                    modifier = Modifier.padding(bottom = 6.dp),
                    style = MaterialTheme.typography.titleSmall)
            }
            ZikrCard(zikr = zikr, fontSize = fontSize, onAction = onAction)
        }
        val closing = when (category) {
            "أذكار الصباح" -> R.string.azkar_morning_closing
            "أذكار المساء" -> R.string.azkar_evening_closing
            "أذكار بعد الصلاة" -> R.string.azkar_prayer_closing
            else -> null
        }
        if (closing != null && azkar.isNotEmpty()) {
            item {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.azkar_general_dua), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(closing), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
internal fun ZikrCard(zikr: Zikr, fontSize: Float, onAction: (AzkarAction) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val colors = IhsanTheme.colors
    val motion = com.example.designsystem.theme.rememberIhsanMotionEnabled()
    val counterDescription = if (zikr.targetCount > 0) {
        stringResource(R.string.azkar_counter_description, zikr.currentCount, zikr.targetCount)
    } else {
        stringResource(R.string.azkar_free_counter_description, zikr.currentCount)
    }
    val incrementDescription = stringResource(
        if (zikr.isCompleted) R.string.azkar_completed else R.string.azkar_increment
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (motion) Modifier.animateContentSize() else Modifier),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = if (zikr.isCompleted) colors.surfaceMint
            else colors.surfaceElevated
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            1.dp,
            if (zikr.isCompleted) colors.progressActive.copy(alpha = 0.35f) else colors.borderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = zikr.title,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { onAction(AzkarAction.OnToggleFavorite(zikr.id)) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (zikr.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(
                            if (zikr.isFavorite) R.string.azkar_remove_favorite else R.string.azkar_add_favorite
                        ),
                        tint = if (zikr.isFavorite) colors.favorite else colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = zikr.text,
                style = IhsanTheme.readingTypography.devotional.copy(
                    lineHeight = (fontSize * 1.9f).sp,
                    textAlign = TextAlign.Center,
                    fontSize = fontSize.sp
                ),
                modifier = Modifier.fillMaxWidth(),
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = {
                    if (zikr.targetCount > 0) {
                        (zikr.currentCount.toFloat() / zikr.targetCount).coerceIn(0f, 1f)
                    } else 0f
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = colors.progressActive,
                trackColor = colors.progressTrack
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (zikr.targetCount > 0) {
                        stringResource(R.string.azkar_counter_format, zikr.currentCount, zikr.targetCount)
                    } else zikr.currentCount.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics {
                        stateDescription = counterDescription
                    }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onAction(AzkarAction.OnReset(zikr.id)) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.azkar_reset_counter),
                            tint = colors.textSecondary
                        )
                    }
                    Button(
                        onClick = {
                            if (!zikr.isCompleted) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAction(AzkarAction.OnIncrement(zikr.id))
                            }
                        },
                        enabled = !zikr.isCompleted,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAction,
                            contentColor = colors.onPrimaryAction,
                            disabledContainerColor = colors.surfaceMuted,
                            disabledContentColor = colors.textSecondary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .semantics {
                                contentDescription = incrementDescription
                            }
                    ) {
                        Icon(
                            imageVector = if (zikr.isCompleted) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(
                                if (zikr.isCompleted) R.string.azkar_completed else R.string.azkar_increment
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

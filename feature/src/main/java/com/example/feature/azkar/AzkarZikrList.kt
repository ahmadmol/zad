package com.example.feature.azkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.core.util.arabic
import com.example.designsystem.R as DesignR

/** The whole collection at a glance; a row opens that zikr in the reader. */
@Composable
internal fun AzkarOverview(
    azkar: List<Zikr>,
    category: String?,
    searching: Boolean,
    onOpen: (Zikr) -> Unit,
    onReset: () -> Unit
) {
    val colors = IhsanTheme.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)) {
        if (!searching) item(key = "summary") {
            Column(Modifier.padding(bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tracked = azkar.filter { it.targetCount > 0 }
                    Text(stringResource(R.string.azkar_done_of, tracked.count { it.isCompleted }.arabic(), tracked.size.arabic()),
                        Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    if (azkar.any { it.currentCount > 0 }) TextButton(onReset, colors = ihsanTextButtonColors()) {
                        Text(stringResource(R.string.azkar_start_again))
                    }
                }
                periodNote(category)?.let {
                    Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
        itemsIndexed(azkar, key = { _, it -> it.id }) { index, zikr ->
            val top = if (index == 0) 20.dp else 0.dp
            val bottom = if (index == azkar.lastIndex) 20.dp else 0.dp
            Surface(onClick = { onOpen(zikr) }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(top, top, bottom, bottom), color = colors.surfaceElevated, contentColor = colors.textPrimary) {
                Column {
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = colors.borderSubtle)
                    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.widthIn(min = 28.dp), contentAlignment = Alignment.Center) {
                            if (zikr.isCompleted) Icon(painterResource(DesignR.drawable.ihsan_icon_check),
                                stringResource(R.string.azkar_completed), tint = colors.accentContent)
                            else Text((index + 1).arabic(), style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(zikr.title.ifBlank { zikr.category }, style = MaterialTheme.typography.titleSmall)
                            Text(if (searching) "${zikr.category} · ${zikr.text}" else zikr.text, style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (zikr.category != TASBIH_CATEGORY) Text(
                            if (zikr.targetCount > 0) "${zikr.currentCount.coerceAtMost(zikr.targetCount).arabic()}/${zikr.targetCount.arabic()}"
                            else zikr.currentCount.arabic(),
                            style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

internal fun periodNote(category: String?): Int? = when (category) {
    "أذكار المساء" -> R.string.azkar_evening_time
    "أذكار بعد الصلاة" -> R.string.azkar_after_prayer_note
    else -> null
}

internal fun periodClosing(category: String?): Int? = when (category) {
    "أذكار الصباح" -> R.string.azkar_morning_closing
    "أذكار المساء" -> R.string.azkar_evening_closing
    "أذكار بعد الصلاة" -> R.string.azkar_prayer_closing
    else -> null
}

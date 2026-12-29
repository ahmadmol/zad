package com.example.feature.dashboard.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanArchIcon
import com.example.designsystem.component.IhsanBentoProgress
import com.example.designsystem.component.IhsanBentoTile
import com.example.designsystem.component.IhsanBentoTone
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.component.IhsanIllustration
import com.example.designsystem.component.IhsanPill
import com.example.designsystem.component.IhsanScene
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.OnSurfaceDark
import com.example.feature.R
import com.example.feature.core.util.arabic
import com.example.designsystem.R as DesignR

/** One of the five prayers as the home screen shows it. */
@Immutable
data class HomePrayerCell(
    val name: String,
    val time: String,
    val isNext: Boolean,
    val isDue: Boolean,
    val isLogged: Boolean
)

@Composable
internal fun HomeTodayHeader(date: String, city: String, onCityClick: () -> Unit, onSearchClick: () -> Unit) {
    val colors = IhsanTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.home_hero_title), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text(date, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        IhsanPill(city, onCityClick, Modifier.widthIn(max = 148.dp), icon = DesignR.drawable.ihsan_icon_pin)
        IhsanIconButton(DesignR.drawable.ihsan_icon_search, stringResource(R.string.home_search_services), onSearchClick)
    }
}

@Composable
internal fun HomePrayerHero(
    nextPrayer: String,
    countdown: String,
    prayers: List<HomePrayerCell>,
    onOpenPrayer: () -> Unit,
    onPrayerClick: (String) -> Unit
) {
    val colors = IhsanTheme.colors
    val largeText = LocalDensity.current.fontScale >= 1.4f
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.brand,
        contentColor = colors.onBrand
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onOpenPrayer)
                    .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                    if (nextPrayer.isBlank()) {
                        Text(stringResource(R.string.polish_service_prayer), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.home_prayer_pick_city), color = colors.onBrandMuted,
                            style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text(stringResource(R.string.home_next_prayer_label), color = colors.goldOnBrand,
                            style = MaterialTheme.typography.labelLarge)
                        Text(nextPrayer, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 27.sp, lineHeight = 40.sp),
                            fontWeight = FontWeight.Bold)
                        Text(countdown, style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (!largeText) IhsanIllustration(IhsanScene.AQSA, Modifier.size(width = 92.dp, height = 100.dp))
            }
            if (prayers.isNotEmpty()) {
                val strip = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .16f)).padding(horizontal = 6.dp, vertical = 8.dp)
                if (largeText) Column(strip) {
                    prayers.forEach { cell ->
                        HomePrayerSlot(cell, Modifier.fillMaxWidth(), onPrayerClick) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(cell.name, style = MaterialTheme.typography.labelLarge)
                                Text(cell.time, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else Row(strip) {
                    prayers.forEach { cell ->
                        HomePrayerSlot(cell, Modifier.weight(1f), onPrayerClick) {
                            Text(cell.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Text(cell.time, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePrayerSlot(
    cell: HomePrayerCell,
    modifier: Modifier,
    onClick: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val colors = IhsanTheme.colors
    Surface(
        onClick = { onClick(cell.name) },
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (cell.isNext) colors.goldAccent else Color.Transparent,
        contentColor = if (cell.isNext) OnSurfaceDark else colors.onBrand
    ) {
        Column(
            Modifier.heightIn(min = 48.dp).padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) { content() }
    }
}

/** Asks about the latest prayer that has started and is not recorded yet. */
@Composable
internal fun HomePrayerPrompt(pending: String?, anyDue: Boolean, onLog: () -> Unit) {
    val colors = IhsanTheme.colors
    IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Mint, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pending != null) {
                Text(stringResource(R.string.home_prayed_question, pending), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                IhsanButton(onClick = onLog) {
                    Icon(painterResource(DesignR.drawable.ihsan_icon_check), null, Modifier.size(18.dp))
                    Text(stringResource(R.string.home_prayed_confirm), Modifier.padding(start = 6.dp))
                }
            } else {
                Icon(painterResource(DesignR.drawable.ihsan_icon_check), null, tint = colors.accentContent)
                Text(stringResource(if (anyDue) R.string.home_prayers_all_logged else R.string.home_prayers_not_started),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
        }
    }
}

@Composable
internal fun HomeResumeQuran(title: String, detail: String, onClick: () -> Unit) {
    IhsanBentoTile(Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IhsanArchIcon(DesignR.drawable.ihsan_icon_quran, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            }
            HomeChevron()
        }
    }
}

@Composable
internal fun HomeAzkarNow(title: String, done: Int, total: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    val colors = IhsanTheme.colors
    IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Gold, contentPadding = 14.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(icon), null, Modifier.width(44.dp).size(28.dp), tint = colors.goldContent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (total > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IhsanBentoProgress(done.toFloat() / total, Modifier.weight(1f), color = colors.goldContent)
                    Text(stringResource(R.string.home_count_of, done.arabic(), total.arabic()), style = MaterialTheme.typography.labelMedium)
                }
            }
            HomeChevron()
        }
    }
}

/** The day at a glance: five prayers, morning and evening azkar. */
@Composable
internal fun HomeDayCard(
    prayers: List<HomePrayerCell>,
    azkar: List<HomeAzkarProgress>,
    onOpenLog: () -> Unit,
    onOpenAzkar: (String) -> Unit,
    logCircle: @Composable (HomePrayerCell) -> Unit
) {
    val colors = IhsanTheme.colors
    IhsanBentoTile(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_your_day), Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium)
            TextButton(onOpenLog, colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                Text(stringResource(R.string.home_your_day_log))
            }
        }
        if (prayers.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            prayers.forEach { cell ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    logCircle(cell)
                    Text(cell.name, Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
        azkar.forEach { row ->
            HorizontalDivider(color = colors.borderSubtle)
            val count = stringResource(R.string.home_count_of, row.done.arabic(), row.total.arabic())
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onOpenAzkar(row.key) }
                    .heightIn(min = 48.dp).semantics(mergeDescendants = true) { contentDescription = "${row.title}، $count" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(row.title, Modifier.weight(1f).clearAndSetSemantics { }, style = MaterialTheme.typography.bodyMedium)
                IhsanBentoProgress(if (row.total == 0) 0f else row.done.toFloat() / row.total,
                    Modifier.width(84.dp).clearAndSetSemantics { })
                Text(count, Modifier.widthIn(min = 56.dp).clearAndSetSemantics { },
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
            }
        }
    }
}

@Immutable
data class HomeAzkarProgress(val key: String, val title: String, val done: Int, val total: Int)

@Composable
private fun HomeChevron() {
    Icon(painterResource(DesignR.drawable.ihsan_icon_chevron), null, Modifier.size(20.dp),
        tint = IhsanTheme.colors.textSecondary)
}

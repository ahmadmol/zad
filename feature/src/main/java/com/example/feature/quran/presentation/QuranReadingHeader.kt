package com.example.feature.quran.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.designsystem.R as DesignR

@Composable
internal fun QuranReadingHeader(
    title: String,
    reference: String,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    onOptions: () -> Unit
) {
    val colors = IhsanTheme.colors
    Surface(color = colors.surfaceElevated, contentColor = colors.textPrimary) {
        Column(Modifier.statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                IhsanIconButton(DesignR.drawable.ihsan_icon_back, stringResource(R.string.quran_reader_back), onBack)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(reference, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IhsanIconButton(
                    if (bookmarked) DesignR.drawable.ihsan_icon_bookmark_filled else DesignR.drawable.ihsan_icon_bookmark,
                    stringResource(if (bookmarked) R.string.ui_quran_reader_screen_6b637801 else R.string.quran_reader_save_bookmark),
                    onBookmark, tint = if (bookmarked) colors.goldContent else colors.textPrimary)
                IhsanIconButton(DesignR.drawable.ihsan_icon_textsize, stringResource(R.string.quran_reading_options), onOptions)
            }
            HorizontalDivider(color = colors.borderSubtle)
        }
    }
}

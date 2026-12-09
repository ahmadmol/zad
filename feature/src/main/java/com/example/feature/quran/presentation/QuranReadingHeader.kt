package com.example.feature.quran.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R

@Composable
internal fun QuranReadingHeader(
    title: String,
    reference: String,
    bookmarked: Boolean,
    mushafMode: Boolean,
    canDownload: Boolean,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    onChooseReader: () -> Unit,
    onDownload: () -> Unit,
    onTextSize: () -> Unit,
    onToggleView: () -> Unit
) {
    var showOptions by remember { mutableStateOf(false) }
    Surface(color = IhsanTheme.colors.surfaceElevated, contentColor = IhsanTheme.colors.textPrimary) {
        Column(Modifier.statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.quran_reader_back)) }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(reference, style = MaterialTheme.typography.labelMedium, color = IhsanTheme.colors.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onBookmark) {
                    Icon(if (bookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        stringResource(if (bookmarked) R.string.ui_quran_reader_screen_6b637801 else R.string.quran_reader_save_bookmark))
                }
                IconButton(onClick = onChooseReader) { Icon(Icons.AutoMirrored.Filled.VolumeUp, stringResource(R.string.quran_reader_choose_reciter)) }
                Box {
                    IconButton(onClick = { showOptions = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.quran_reader_options)) }
                    DropdownMenu(expanded = showOptions, onDismissRequest = { showOptions = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.quran_reader_text_size)) },
                            onClick = { showOptions = false; onTextSize() })
                        DropdownMenuItem(text = { Text(stringResource(if (mushafMode) R.string.quran_reader_continuous else R.string.quran_reader_mushaf)) },
                            onClick = { showOptions = false; onToggleView() })
                        DropdownMenuItem(text = { Text(stringResource(R.string.quran_reader_download)) },
                            enabled = canDownload, onClick = { showOptions = false; onDownload() })
                    }
                }
            }
            HorizontalDivider(color = IhsanTheme.colors.borderSubtle)
        }
    }
}

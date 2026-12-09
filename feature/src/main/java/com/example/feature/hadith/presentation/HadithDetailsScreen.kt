package com.example.feature.hadith.presentation

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.notification.UserMessageNotifier
import com.example.feature.core.util.openExternalActivity
import com.example.feature.hadith.domain.model.Hadith

@Composable
internal fun HadithDetailsScreen(hadith: Hadith, onBack: () -> Unit, onToggleFavorite: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val raw = hadith.explanation.orEmpty()
    val publisherNotice = raw.substringAfter("\n\n#---", "").let { if (it.isBlank()) it else "#---$it" }
    val editorial = raw.substringBefore("\n\n#---")
    val explanation = editorial.substringBefore("\n\nمعاني الكلمات\n")
    val meanings = editorial.substringAfter("\n\nمعاني الكلمات\n", "").substringBefore("\n\nالفوائد\n")
    val benefits = editorial.substringAfter("\n\nالفوائد\n", "")
    val narrator = hadith.narrator.takeUnless { it == "مذكور في النص الأصلي" }
        ?: remember(hadith.text) {
            // The publisher includes the chain in the original narration rather than a separate field.
            hadith.text.substringBefore(':', "").takeIf {
                it.length in 3..160 && (it.startsWith("عن ") || it.startsWith("عَنْ "))
            } ?: hadith.narrator
        }
    val narratorLine = stringResource(R.string.ui_hadith_details_bottom_sheet_03289ffc, narrator)
    val citation = "${hadith.text}\n\n$narratorLine\n${hadith.source}"

    Scaffold(
        topBar = {
            IhsanTopBar(
                title = stringResource(R.string.ui_hadith_details_bottom_sheet_2c0c822b),
                onNavigateBack = onBack,
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(if (hadith.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            if (hadith.isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = IhsanTheme.colors.surfaceWarm
            ) {
                Text(hadith.text, Modifier.padding(20.dp), style = IhsanTheme.readingTypography.devotional,
                    color = IhsanTheme.colors.textPrimary)
            }
            EvidenceSection(stringResource(R.string.hadith_narrator), narrator)
            EvidenceSection(stringResource(R.string.hadith_explanation), explanation)
            EvidenceSection(stringResource(R.string.hadith_word_meanings), meanings)
            EvidenceSection(stringResource(R.string.hadith_benefits), benefits)
            HorizontalDivider()
            EvidenceSection(stringResource(R.string.hadith_source), hadith.source)
            if (publisherNotice.isNotBlank()) {
                Text(publisherNotice, style = MaterialTheme.typography.labelSmall, color = IhsanTheme.colors.textSecondary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    onClick = {
                        clipboard.setText(AnnotatedString(citation))
                        UserMessageNotifier.notify(context, context.getString(R.string.hadith_copied))
                    }
                ) {
                    Icon(Icons.Default.ContentCopy, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.asma_copy_action))
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, citation)
                        openExternalActivity(context, Intent.createChooser(intent, null))
                    }
                ) {
                    Icon(Icons.Default.Share, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.common_share))
                }
            }
        }
    }
}

@Composable
private fun EvidenceSection(title: String, content: String) {
    if (content.isBlank()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = IhsanTheme.colors.accentContent)
        Text(content, style = MaterialTheme.typography.bodyLarge)
    }
}

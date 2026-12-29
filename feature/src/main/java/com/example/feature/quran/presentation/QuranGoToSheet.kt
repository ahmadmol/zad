package com.example.feature.quran.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.util.arabic
import com.example.feature.quran.domain.model.QuranNavigation
import com.example.feature.quran.domain.model.Surah
import kotlin.math.roundToInt

/** Jump by juz with one tap, or by page with a slider that names the surah it lands on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuranGoToSheet(
    surahs: List<Surah>,
    anchors: List<Pair<Int, Int>>?,
    currentPage: Int,
    onDismiss: () -> Unit,
    onNavigate: (Int, Int?) -> Unit
) {
    val colors = IhsanTheme.colors
    var page by rememberSaveable { mutableFloatStateOf(currentPage.toFloat()) }
    val number = page.roundToInt().coerceIn(1, 604)
    val start = anchors?.getOrNull(number - 1)
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 4 else 6

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceElevated) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.quran_juz), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            QuranNavigation.juzStarts.withIndex().chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (index, juz) ->
                        Surface(onClick = { onNavigate(juz.first, juz.second) },
                            modifier = Modifier.weight(1f).semantics { contentDescription = "الجزء ${(index + 1).arabic()}" },
                            shape = RoundedCornerShape(14.dp), color = colors.surfaceBase, border = BorderStroke(1.dp, colors.borderSubtle)) {
                            Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                                Text((index + 1).arabic(), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.quran_page), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    start?.let { (surahId, ayah) ->
                        Text("${surahs.firstOrNull { it.id == surahId }?.name.orEmpty()}، الآية ${ayah.arabic()}",
                            style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
                Text(number.arabic(), style = MaterialTheme.typography.headlineMedium, color = colors.accentContent)
            }
            Slider(page, { page = it }, Modifier.semantics {
                contentDescription = "الصفحة"; stateDescription = "صفحة ${number.arabic()}"
            }, valueRange = 1f..604f)
            IhsanButton(onClick = { start?.let { onNavigate(it.first, it.second) } }, modifier = Modifier.fillMaxWidth(), enabled = start != null) {
                Text(stringResource(R.string.quran_open_page))
            }
        }
    }
}

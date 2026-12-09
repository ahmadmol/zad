package com.example.feature.ehsan.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.*
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EhsanAdvancedFilters(state: EhsanUiState, onDismiss: () -> Unit,
    onResetExamples: () -> Unit, onApply: (String, String, String, String, String) -> Unit) {
    var location by remember { mutableStateOf(state.selectedLocation) }
    var category by remember { mutableStateOf(state.selectedCategory) }
    var sort by remember { mutableStateOf(state.selectedSort) }
    var status by remember { mutableStateOf(state.selectedStatus) }
    var origin by remember { mutableStateOf(state.selectedOrigin) }
    IhsanFilterSheet(onDismiss, rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.ui_ehsan_advanced_filters_6a02249f), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.settings_location_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("الكل") + state.donations.map { it.location }.filter { it.isNotBlank() }.distinct()).forEach {
                    IhsanFilterChip(it, location == it, { location = it })
                }
            }
            Text(stringResource(R.string.ui_ehsan_advanced_filters_7c75fec5), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("الكل") + state.donations.map { it.category }.filter { it.isNotBlank() }.distinct()).forEach {
                    IhsanFilterChip(it, category == it, { category = it })
                }
            }
            Text(stringResource(R.string.ui_ehsan_advanced_filters_4175f573), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IhsanFilterChip(stringResource(R.string.ehsan_sort_default), sort == "DEFAULT", { sort = "DEFAULT" })
                IhsanFilterChip(stringResource(R.string.polish_filter_latest), sort == "LATEST", { sort = "LATEST" })
            }
            Text(stringResource(R.string.ehsan_filter_status), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "الكل", "AVAILABLE" to "متاح", "PENDING" to "قيد المتابعة", "COMPLETED" to "مكتمل",
                    "EXPIRED" to "منتهي", "CANCELLED" to "ملغى").forEach { (value, label) ->
                    IhsanFilterChip(label, status == value, { status = value })
                }
            }
            Text(stringResource(R.string.ehsan_filter_origin), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "الكل", "USER" to "محلي", "LEGACY" to "قديم", "DEMO" to "أمثلة").forEach { (value, label) ->
                    IhsanFilterChip(label, origin == value, { origin = value })
                }
            }
            Button(onClick = { onApply(location, category, sort, status, origin) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.quran_repeat_apply)) }
            OutlinedButton(colors = com.example.designsystem.theme.ihsanOutlinedButtonColors(), onClick = {
                location = "الكل"; category = "الكل"; sort = "DEFAULT"; status = "ALL"; origin = "ALL"
            },
                modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ui_ehsan_advanced_filters_93b11346)) }
            TextButton(onClick = onResetExamples, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ui_ehsan_screen_8ad6121a))
            }
        }
    }
}

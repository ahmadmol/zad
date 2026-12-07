package com.example.feature.quran.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.feature.quran.domain.model.Surah
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranGoToSheet(
    surahs: List<Surah>,
    onDismiss: () -> Unit,
    onNavigate: (Int, Int?) -> Unit
) {
    var selectedSurahId by rememberSaveable { mutableStateOf<Int?>(null) }
    var ayahNumber by rememberSaveable { mutableStateOf("") }
    var jumpMode by rememberSaveable { mutableIntStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var pageAttempt by remember { mutableIntStateOf(0) }
    var pageLoadFailed by remember { mutableStateOf(false) }
    var pageStarts by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    LaunchedEffect(context, pageAttempt) {
        pageLoadFailed = false
        pageStarts = emptyList()
        try {
            pageStarts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { readPageAnchors(context) }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            pageLoadFailed = true
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.ui_quran_go_to_sheet_4fc66c28),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            var expanded by remember { mutableStateOf(false) }
            val selectedSurah = surahs.find { it.id == selectedSurahId }

            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("سورة / آية", "صفحة", "جزء").forEachIndexed { index, label ->
                    FilterChip(selected = jumpMode == index, onClick = { jumpMode = index; ayahNumber = "" }, label = { Text(label) })
                }
            }

            if (jumpMode == 1 && pageLoadFailed) {
                com.example.designsystem.component.IhsanErrorState(
                    title = stringResource(R.string.ui_quran_go_to_sheet_2e34aeaf),
                    message = stringResource(R.string.ui_quran_go_to_sheet_8cfc1812),
                    onRetry = { pageAttempt++ }
                )
            } else if (jumpMode == 1 && pageStarts.isEmpty()) {
                com.example.designsystem.component.IhsanLoadingState()
            }
            
            if (jumpMode == 0) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        selectedSurah?.name ?: "اختر السورة",
                        modifier = Modifier.padding(16.dp)
                    )
                }
                
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.fillMaxWidth(0.8f).heightIn(max = 300.dp)
                ) {
                    surahs.forEach { surah ->
                        DropdownMenuItem(
                            text = { Text(surah.name) },
                            onClick = {
                                selectedSurahId = surah.id
                                expanded = false
                            }
                        )
                    }
                }
            }
            }

            val valid = when (jumpMode) {
                0 -> com.example.feature.quran.domain.model.QuranNavigation.validAyah(selectedSurah, ayahNumber)
                1 -> ayahNumber.toIntOrNull()?.let { it in 1..pageStarts.size } == true
                else -> ayahNumber.toIntOrNull()?.let { it in 1..30 } == true
            }

            OutlinedTextField(
                colors = if (com.example.designsystem.theme.IhsanTheme.isDark) OutlinedTextFieldDefaults.colors(
                    cursorColor = com.example.designsystem.theme.IhsanTheme.colors.accentContent,
                    focusedContainerColor = com.example.designsystem.theme.IhsanTheme.colors.fieldContainer,
                    unfocusedContainerColor = com.example.designsystem.theme.IhsanTheme.colors.fieldContainer,
                    focusedBorderColor = com.example.designsystem.theme.IhsanTheme.colors.fieldFocusedBorder,
                    unfocusedBorderColor = com.example.designsystem.theme.IhsanTheme.colors.fieldBorder,
                    focusedLabelColor = com.example.designsystem.theme.IhsanTheme.colors.textSecondary,
                    unfocusedLabelColor = com.example.designsystem.theme.IhsanTheme.colors.textSecondary,
                    focusedTextColor = com.example.designsystem.theme.IhsanTheme.colors.textBody,
                    unfocusedTextColor = com.example.designsystem.theme.IhsanTheme.colors.textBody
                ) else OutlinedTextFieldDefaults.colors(),
                value = ayahNumber,
                onValueChange = { if (it.all { char -> char.isDigit() }) ayahNumber = it },
                label = { Text(when (jumpMode) { 0 -> "رقم الآية (اختياري)"; 1 -> "رقم الصفحة (1–604)"; else -> stringResource(R.string.ui_quran_go_to_sheet_8c733c06) }) },
                isError = ayahNumber.isNotBlank() && !valid,
                supportingText = { if (ayahNumber.isNotBlank() && !valid) Text(stringResource(R.string.ui_quran_go_to_sheet_5b8aee6c)) },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Button(
                onClick = {
                    when (jumpMode) {
                        0 -> selectedSurahId?.let { onNavigate(it, ayahNumber.toIntOrNull()) }
                        1 -> pageStarts.getOrNull((ayahNumber.toIntOrNull() ?: 0) - 1)?.let { onNavigate(it.first, it.second) }
                        else -> com.example.feature.quran.domain.model.QuranNavigation.juzStarts.getOrNull((ayahNumber.toIntOrNull() ?: 0) - 1)?.let { onNavigate(it.first, it.second) }
                    }
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.ui_quran_go_to_sheet_ca9c7ff5), fontWeight = FontWeight.Bold)
            }
        }
    }
}

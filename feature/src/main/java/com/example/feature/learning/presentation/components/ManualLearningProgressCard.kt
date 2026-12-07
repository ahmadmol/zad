package com.example.feature.learning.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.learning.data.LearningEpisodeProgress
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun ManualLearningProgressCard(id: String, progress: LearningEpisodeProgress?, busy: Boolean,
    error: String?, onSave: (Int, Boolean) -> Unit) {
    var seconds by rememberSaveable(id, progress?.seconds) { mutableStateOf((progress?.seconds ?: 0).toString()) }
    var confirmComplete by rememberSaveable(id) { mutableStateOf(false) }
    val value = seconds.toIntOrNull()?.takeIf { it in 0..86400 }
    Card(colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceElevated)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ui_manual_learning_progress_card_9cda0cc0), style = MaterialTheme.typography.titleMedium, color = IhsanTheme.colors.accentContent)
            Text(if (progress?.completed == true) "أكدت إكمال هذه الحلقة" else "لم تؤكد إكمال هذه الحلقة", color = IhsanTheme.colors.textBody)
            Text(stringResource(R.string.ui_manual_learning_progress_card_0e8d7fdd), color = IhsanTheme.colors.textSecondary)
            OutlinedTextField(value = seconds, onValueChange = { seconds = it.take(5) },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.ui_manual_learning_progress_card_df0c3748)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = value == null, enabled = !busy)
            progress?.let { Text(stringResource(R.string.ui_manual_learning_progress_card_b374843d, java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(it.updatedAt))), color = IhsanTheme.colors.textSecondary) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { value?.let { onSave(it, progress?.completed == true) } }, enabled = !busy && value != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.ui_manual_learning_progress_card_f4de983c)) }
            OutlinedButton(onClick = { confirmComplete = true }, enabled = !busy && value != null,
                colors = com.example.designsystem.theme.ihsanOutlinedButtonColors(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (progress?.completed == true) stringResource(R.string.ui_manual_learning_progress_card_8e04b0be) else "تأكيد إكمال الحلقة") }
        }
    }
    if (confirmComplete) AlertDialog(onDismissRequest = { if (!busy) confirmComplete = false },
        title = { Text(if (progress?.completed == true) "إلغاء تأكيد الإكمال؟" else "هل أكملت هذه الحلقة؟") },
        text = { Text(stringResource(R.string.ui_manual_learning_progress_card_60883f64)) },
        confirmButton = { TextButton(onClick = { value?.let { onSave(it, progress?.completed != true) }; confirmComplete = false }, enabled = !busy) { Text(stringResource(R.string.ui_manual_learning_progress_card_911aafd4)) } },
        dismissButton = { TextButton(onClick = { confirmComplete = false }) { Text(stringResource(R.string.common_cancel)) } })
}

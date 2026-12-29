package com.example.feature.core.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanGroupedCard
import com.example.designsystem.component.IhsanMessages
import com.example.designsystem.component.IhsanPrimaryButton
import com.example.designsystem.component.IhsanSecondaryButton
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.feature.R
import com.example.feature.core.util.arabic
import com.example.feature.core.util.withArabicDigits
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.designsystem.R as DesignR

private const val MIN_PASSWORD = 6
private const val FILE_TYPE = "application/octet-stream"

private fun dateText(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar"))).withArabicDigits()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupCard(messages: IhsanMessages, modifier: Modifier = Modifier, viewModel: BackupViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val last by viewModel.lastBackupAt.collectAsStateWithLifecycle()
    var choosingPassword by remember { mutableStateOf(false) }
    var source by rememberSaveable { mutableStateOf<Uri?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FILE_TYPE), viewModel::save)
    // File managers do not know this extension, so every type is offered and the file itself is checked.
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) source = it }

    val saved = stringResource(R.string.backup_saved)
    val restored = stringResource(R.string.backup_restored)
    val undone = stringResource(R.string.backup_undone)
    val undo = stringResource(R.string.azkar_undo)
    val noPicker = stringResource(R.string.backup_no_picker)
    LaunchedEffect(state.event) {
        when (state.event ?: return@LaunchedEffect) {
            BackupEvent.SAVED -> messages.show(saved)
            BackupEvent.RESTORED -> { source = null; messages.show(restored, undo) { viewModel.undoRestore() } }
            BackupEvent.UNDONE -> messages.show(undone)
        }
        viewModel.eventShown()
    }

    IhsanGroupedCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(DesignR.drawable.ihsan_icon_shield), null, Modifier.size(24.dp), tint = IhsanTheme.colors.accentContent)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.titleSmall)
                    Text(last?.let { stringResource(R.string.backup_last, dateText(it)) } ?: stringResource(R.string.backup_never),
                        style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                }
            }
            // Problems while opening a file are shown inside its dialog.
            if (source == null) state.problem?.let { ProblemText(it) }
            if (state.busy && source == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IhsanPrimaryButton({ viewModel.problemShown(); choosingPassword = true }, Modifier.testTag("backup_save"), enabled = !state.busy) {
                    Text(stringResource(R.string.backup_save))
                }
                IhsanSecondaryButton({
                    viewModel.problemShown()
                    runCatching { pick.launch(arrayOf("*/*")) }.onFailure { messages.show(noPicker) }
                }, Modifier.testTag("backup_restore"), enabled = !state.busy) { Text(stringResource(R.string.backup_restore)) }
            }
            if (state.canUndo) TextButton({ viewModel.undoRestore() }, enabled = !state.busy, colors = ihsanTextButtonColors()) {
                Text(stringResource(R.string.backup_undo_last))
            }
        }
    }

    if (choosingPassword) NewPasswordDialog({ choosingPassword = false }) { password ->
        choosingPassword = false
        viewModel.choosePassword(password)
        runCatching { create.launch("ihsan-${LocalDate.now()}.ihsan") }.onFailure { messages.show(noPicker) }
    }
    val preview = state.preview
    source?.let { file ->
        val close = { if (!state.busy) { source = null; viewModel.cancelRestore() } }
        if (preview == null) OpenBackupDialog(state, close) { viewModel.open(file, it) }
        else RestoreDialog(preview, state, close, viewModel::restore)
    }
}

@Composable
private fun NewPasswordDialog(onDismiss: () -> Unit, onContinue: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val differs = again.isNotEmpty() && again != password
    BackupDialog(
        title = stringResource(R.string.backup_password_title), onDismiss = onDismiss,
        action = stringResource(R.string.backup_choose_place),
        actionEnabled = password.length >= MIN_PASSWORD && again == password, onAction = { onContinue(password) }
    ) {
        Text(stringResource(R.string.backup_password_note))
        PasswordField(password, { password = it }, stringResource(R.string.backup_password),
            stringResource(R.string.backup_password_length, MIN_PASSWORD.arabic()), false, "backup_password")
        PasswordField(again, { again = it }, stringResource(R.string.backup_password_again),
            if (differs) stringResource(R.string.backup_password_differs) else null, differs, "backup_password_again")
        Text(stringResource(R.string.backup_not_included), style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
    }
}

@Composable
private fun OpenBackupDialog(state: BackupUiState, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    BackupDialog(
        title = stringResource(R.string.backup_open_title), onDismiss = onDismiss,
        action = stringResource(R.string.backup_open), actionEnabled = password.isNotEmpty() && !state.busy, onAction = { onOpen(password) }
    ) {
        Text(stringResource(R.string.backup_open_note))
        PasswordField(password, { password = it }, stringResource(R.string.backup_password), null, state.problem == BackupProblem.WRONG_PASSWORD, "backup_open_password")
        state.problem?.let { ProblemText(it) }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun RestoreDialog(preview: BackupSummary, state: BackupUiState, onDismiss: () -> Unit, onRestore: () -> Unit) {
    BackupDialog(
        title = stringResource(R.string.backup_preview_title), onDismiss = onDismiss,
        action = stringResource(R.string.backup_restore_now), actionEnabled = !state.busy, onAction = onRestore
    ) {
        Text(stringResource(R.string.backup_preview_date, dateText(preview.createdAt)), style = MaterialTheme.typography.titleSmall)
        listOf(
            R.string.backup_count_prayer to preview.prayerDays, R.string.backup_count_dhikr to preview.dhikrDays,
            R.string.backup_count_bookmarks to preview.bookmarks, R.string.backup_count_notes to preview.notes,
            R.string.backup_count_contributions to preview.contributions
        ).forEach { (label, count) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(label)); Text(count.arabic())
            }
        }
        Text(stringResource(R.string.backup_replace_note), color = IhsanTheme.colors.textSecondary)
        state.problem?.let { ProblemText(it) }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun BackupDialog(
    title: String, onDismiss: () -> Unit, action: String, actionEnabled: Boolean, onAction: () -> Unit, content: @Composable () -> Unit
) = AlertDialog(
    onDismissRequest = onDismiss, containerColor = IhsanTheme.colors.surfaceElevated,
    titleContentColor = IhsanTheme.colors.textPrimary, textContentColor = IhsanTheme.colors.textPrimary,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() } },
    confirmButton = { TextButton(onAction, Modifier.testTag("backup_confirm"), enabled = actionEnabled, colors = ihsanTextButtonColors()) { Text(action) } },
    dismissButton = { TextButton(onDismiss, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.polish_cancel)) } }
)

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, note: String?, isError: Boolean, tag: String) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth().testTag(tag), singleLine = true, isError = isError,
        label = { Text(label) }, supportingText = note?.let { { Text(it) } },
        visualTransformation = PasswordVisualTransformation(), shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false))

@Composable
private fun ProblemText(problem: BackupProblem) = Text(
    stringResource(when (problem) {
        BackupProblem.NOT_A_BACKUP -> R.string.backup_problem_other_file
        BackupProblem.WRONG_PASSWORD -> R.string.backup_problem_password
        BackupProblem.DAMAGED -> R.string.backup_problem_damaged
        BackupProblem.TOO_NEW -> R.string.backup_problem_new
        BackupProblem.INCOMPATIBLE -> R.string.backup_problem_incompatible
        BackupProblem.STORAGE -> R.string.backup_problem_storage
    }),
    Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium
)

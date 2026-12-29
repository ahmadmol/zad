package com.example.feature.ehsan.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanGroupedCard
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanMessageHost
import com.example.designsystem.component.IhsanPill
import com.example.designsystem.component.IhsanPrimaryButton
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.rememberIhsanMessages
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.ehsan.domain.model.Donation
import com.example.feature.ehsan.domain.repository.ContributionsRepository
import com.example.feature.ehsan.domain.repository.isDone
import org.koin.androidx.compose.koinViewModel
import com.example.designsystem.R as DesignR

/** A private list of good deeds. Listings written with earlier versions appear in it and open with their details. */
@Composable
fun ContributionsScreen(
    onBack: () -> Unit,
    onOpenListing: (Donation) -> Unit,
    viewModel: ContributionsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = IhsanTheme.colors
    val messages = rememberIhsanMessages()
    val removed = stringResource(R.string.contributions_removed)
    val undo = stringResource(R.string.azkar_undo)
    val failed = stringResource(R.string.contributions_failed)
    var adding by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.writeFailed) { if (state.writeFailed) { messages.show(failed); viewModel.failureShown() } }

    Surface(Modifier.fillMaxSize(), color = colors.surfaceBase, contentColor = colors.textPrimary) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                IhsanScreenTitle(stringResource(R.string.contributions_title), onBack = onBack)
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(DesignR.drawable.ihsan_icon_lock), null, Modifier.size(18.dp), tint = colors.accentContent)
                    Text(stringResource(R.string.contributions_private), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        state.isLoading -> IhsanLoadingState(message = stringResource(R.string.common_loading))
                        state.loadFailed -> IhsanErrorState(title = stringResource(R.string.contributions_load_failed), message = "",
                            retryLabel = stringResource(R.string.common_retry), onRetry = viewModel::retry)
                        state.items.isEmpty() -> IhsanEmptyState(title = stringResource(R.string.contributions_empty_title),
                            message = stringResource(R.string.contributions_empty),
                            icon = ImageVector.vectorResource(DesignR.drawable.ihsan_icon_aid))
                        else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.items, key = { it.id }) { item ->
                                ContributionRow(item, { viewModel.toggleDone(item) }, { onOpenListing(item) }) {
                                    viewModel.remove(item)
                                    messages.show(removed, undo) { viewModel.restore(item) }
                                }
                            }
                        }
                    }
                }
                IhsanMessageHost(messages)
                IhsanPrimaryButton({ adding = true }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).testTag("contribution_add")) {
                    Icon(painterResource(DesignR.drawable.ihsan_icon_plus), null, Modifier.size(20.dp))
                    Text(stringResource(R.string.contributions_add), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
    if (adding) AddContributionSheet({ adding = false }) { text, kind -> viewModel.add(text, kind); adding = false }
}

@Composable
private fun ContributionRow(item: Donation, onToggle: () -> Unit, onOpen: () -> Unit, onRemove: () -> Unit) {
    val colors = IhsanTheme.colors
    val done = item.isDone
    val oldListing = item.origin != ContributionsRepository.PRIVATE_ORIGIN
    IhsanGroupedCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 60.dp).toggleable(done, role = Role.Checkbox) { onToggle() }
                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(Modifier.size(28.dp), shape = CircleShape, color = if (done) colors.brand else Color.Transparent,
                    contentColor = colors.onBrand,
                    border = if (done) null else androidx.compose.foundation.BorderStroke(2.dp, colors.accentContent)) {
                    if (done) Icon(painterResource(DesignR.drawable.ihsan_icon_check), null, Modifier.padding(5.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall,
                        color = if (done) colors.textSecondary else colors.textPrimary,
                        textDecoration = if (done) TextDecoration.LineThrough else null)
                    Text(item.category, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
            if (oldListing) IhsanIconButton(DesignR.drawable.ihsan_icon_info, stringResource(R.string.contributions_open, item.title), onOpen, tint = colors.textSecondary)
            IhsanIconButton(DesignR.drawable.ihsan_icon_close, stringResource(R.string.contributions_remove, item.title), onRemove, tint = colors.textSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddContributionSheet(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val colors = IhsanTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(ContributionsRepository.kinds.first()) }
    val save = { if (text.isNotBlank()) onSave(text, kind) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceElevated) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.contributions_sheet_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(text, { text = it.replace('\n', ' ').take(ContributionsRepository.MAX_LENGTH) },
                Modifier.fillMaxWidth().testTag("contribution_text"),
                label = { Text(stringResource(R.string.contributions_field)) },
                placeholder = { Text(stringResource(R.string.contributions_example)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                shape = MaterialTheme.shapes.medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContributionsRepository.kinds.forEach { IhsanPill(it, { kind = it }, selected = it == kind) }
            }
            IhsanPrimaryButton(save, Modifier.fillMaxWidth().testTag("contribution_save"), enabled = text.isNotBlank()) {
                Text(stringResource(R.string.polish_save))
            }
        }
    }
}

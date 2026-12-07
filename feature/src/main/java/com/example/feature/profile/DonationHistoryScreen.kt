package com.example.feature.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.ehsan.domain.model.Donation
import com.example.feature.profile.presentation.ProfileViewModel
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource
import com.example.feature.R

enum class HistoryFilterTab(val label: String) { ALL("الكل"), OFFERS("عروض التبرع"), REQUESTS("طلبات المساعدة") }

@Composable
fun DonationHistoryScreen(onBack: () -> Unit, onItemClick: (Long) -> Unit, viewModel: ProfileViewModel = koinViewModel()) {
    OwnedListingsContent(stringResource(R.string.ui_donation_history_screen_a651b6f2), null, false, onBack, onItemClick, viewModel)
}

@Composable
fun ManageListingsScreen(type: String, onBack: () -> Unit, onItemClick: (Long) -> Unit, viewModel: ProfileViewModel = koinViewModel()) {
    OwnedListingsContent(if (type == "REQUEST") stringResource(R.string.ui_profile_screen_00246e91) else stringResource(R.string.ui_profile_screen_3225f28f), type, true, onBack, onItemClick, viewModel)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnedListingsContent(title: String, type: String?, manage: Boolean, onBack: () -> Unit, onItemClick: (Long) -> Unit, vm: ProfileViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = state.myDonations.find { it.id == editingId }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val deleting = state.myDonations.find { it.id == deletingId }
    val rows = state.myDonations.filter { (type == null || it.type == type) && (tab == 0 || it.type == if (tab == 1) "OFFER" else "REQUEST") }
    Scaffold(containerColor = IhsanTheme.colors.surfaceBase, contentWindowInsets = WindowInsets(0,0,0,0),
        topBar = { IhsanTopBar(title, style = IhsanTopBarStyle.CompactSkyline, onNavigateBack = onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(stringResource(R.string.ui_donation_history_screen_5aeb8a51),
                Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            if (type == null) FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryFilterTab.entries.forEachIndexed { index, item -> com.example.designsystem.component.IhsanFilterChip(item.label, selected = tab == index, onClick = { tab = index }) }
            }
            state.managementError?.takeIf { rows.isNotEmpty() }?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = vm::retry, enabled = !state.isManaging) { Text(stringResource(R.string.ui_donation_history_screen_d3846f15)) } }
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { com.example.designsystem.component.IhsanLoadingState() }
                rows.isEmpty() && state.managementError != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    com.example.designsystem.component.IhsanErrorState(title = stringResource(R.string.ui_donation_history_screen_f6991186), message = state.managementError,
                        onRetry = vm::retry)
                }
                rows.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IhsanEmptyState(title = if (state.isUserLoggedIn) stringResource(R.string.ui_donation_history_screen_3eff3213) else "افتح ملفك المحلي أولًا",
                        message = stringResource(R.string.ui_donation_history_screen_5224c85c), primaryActionLabel = "رجوع", onPrimaryAction = onBack)
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = com.example.designsystem.component.ihsanListContentPadding(top = 0.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!manage) item(key = "contributions_summary") {
                        IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, 28.dp) {
                            Text(stringResource(R.string.ui_donation_history_screen_0f373df6), style = MaterialTheme.typography.titleMedium, color = IhsanTheme.colors.goldOnBrand)
                            Text(state.myDonations.size.toString(), style = MaterialTheme.typography.displayMedium)
                            Text(
                                "عروض التبرع " + state.myDonations.count { it.type == "OFFER" } +
                                    " · طلبات المساعدة " + state.myDonations.count { it.type == "REQUEST" },
                                style = MaterialTheme.typography.bodyMedium, color = IhsanTheme.colors.onBrandMuted
                            )
                        }
                    }
                    items(rows, key = { it.id }) { row ->
                        Card(colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceElevated)) {
                            IhsanActionCard(title = row.title, subtitle = "${row.location} • ${statusLabel(row.status)} • ${if (row.type == "OFFER") "عرض" else "طلب"}",
                                icon = Icons.Default.Favorite, onClick = { onItemClick(row.id) }, modifier = Modifier.fillMaxWidth())
                            if (manage) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { editingId = row.id }, enabled = !state.isManaging) { Text(stringResource(R.string.common_edit)) }
                                TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { vm.updateStatus(row.id, row.status != "COMPLETED") }, enabled = !state.isManaging) { Text(if (row.status == "COMPLETED") "إعادة إتاحة" else "إنهاء محلي") }
                                TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { deletingId = row.id }, enabled = !state.isManaging) { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { row -> EditListingDialog(row, state.isManaging, state.managementError, { editingId = null }) { edited, images -> vm.editListing(edited, images) { editingId = null } } }
    deleting?.let { row -> AlertDialog(onDismissRequest = { if (!state.isManaging) deletingId = null }, title = { Text(stringResource(R.string.ui_donation_history_screen_c4c14199)) },
        text = { Text(stringResource(R.string.ui_donation_history_screen_bcfdf6c9, row.title)) },
        confirmButton = { TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { vm.deleteDonation(row) { deletingId = null } }, enabled = !state.isManaging) { Text(stringResource(R.string.common_delete)) } },
        dismissButton = { TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { deletingId = null }) { Text(stringResource(R.string.common_cancel)) } }) }
}

private fun statusLabel(status: String) = when (status) { "COMPLETED" -> "منتهٍ محليًا"; "PENDING" -> "بانتظار محلي"; else -> "متاح محليًا" }

@Composable
private fun EditListingDialog(row: Donation, saving: Boolean, error: String?, onDismiss: () -> Unit, onSave: (Donation, List<String>?) -> Unit) {
    var title by rememberSaveable(row.id) { mutableStateOf(row.title) }
    var description by rememberSaveable(row.id) { mutableStateOf(row.description) }
    var category by rememberSaveable(row.id) { mutableStateOf(row.category) }
    var location by rememberSaveable(row.id) { mutableStateOf(row.location) }
    var status by rememberSaveable(row.id) { mutableStateOf(row.status) }
    var expanded by remember { mutableStateOf(false) }
    var selectedImages by rememberSaveable(row.id) { mutableStateOf<ArrayList<String>?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val imageStore = remember(context) { com.example.feature.ehsan.data.image.EhsanImageStore(context) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) {
        val accepted = uris.take(3).filter { runCatching { context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }.isSuccess }
        if (accepted.isNotEmpty()) selectedImages = ArrayList(accepted.map { it.toString() })
        if (accepted.size != uris.size) com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر الاحتفاظ بإذن بعض الصور أو تجاوزت الحد؛ راجع الاختيار")
    } }
    AlertDialog(onDismissRequest = { if (!saving) onDismiss() }, title = { Text(stringResource(R.string.ui_donation_history_screen_83687867)) }, text = {
        Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(colors = listingFieldColors(), value = title, onValueChange = { title = it.take(120) }, label = { Text(stringResource(R.string.ui_donation_history_screen_baffa49c)) }, singleLine = true)
            OutlinedTextField(colors = listingFieldColors(), value = description, onValueChange = { description = it.take(3000) }, label = { Text(stringResource(R.string.ui_donation_history_screen_a9965b94)) }, minLines = 3)
            OutlinedTextField(colors = listingFieldColors(), value = category, onValueChange = { category = it.take(60) }, label = { Text(stringResource(R.string.ui_donation_history_screen_59de6a8f)) }, singleLine = true)
            OutlinedTextField(colors = listingFieldColors(), value = location, onValueChange = { location = it.take(80) }, label = { Text(stringResource(R.string.ui_donation_history_screen_75124a00)) }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val references = selectedImages ?: imageStore.imageReferences(row.imageUrl)
                references.take(3).forEach { reference ->
                    coil.compose.AsyncImage(model = imageStore.resolve(reference), contentDescription = stringResource(R.string.ui_donation_history_screen_afec418d),
                        modifier = Modifier.size(64.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { picker.launch(arrayOf("image/*")) }, enabled = !saving) { Text(stringResource(R.string.ui_donation_history_screen_402591c8)) }
                TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { selectedImages = arrayListOf() }, enabled = !saving &&
                    (selectedImages ?: imageStore.imageReferences(row.imageUrl)).isNotEmpty()) { Text(stringResource(R.string.ui_donation_history_screen_54003cff)) }
            }
            Box { OutlinedButton(colors = com.example.designsystem.theme.ihsanOutlinedButtonColors(), onClick = { expanded = true }) { Text(statusLabel(status)) }
                DropdownMenu(expanded, { expanded = false }) { listOf("AVAILABLE", "PENDING", "COMPLETED").forEach { value -> DropdownMenuItem(text = { Text(statusLabel(value)) }, onClick = { status = value; expanded = false }) } } }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = { TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = { onSave(row.copy(title = title, description = description, category = category, location = location, status = status), selectedImages) },
        enabled = !saving && listOf(title, description, category, location).all { it.isNotBlank() }) { Text(if (saving) "جارٍ الحفظ…" else "حفظ") } },
        dismissButton = { TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = onDismiss, enabled = !saving) { Text(stringResource(R.string.common_cancel)) } })
}

@Composable
private fun listingFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = IhsanTheme.colors.textBody, unfocusedTextColor = IhsanTheme.colors.textBody,
    focusedContainerColor = IhsanTheme.colors.fieldContainer, unfocusedContainerColor = IhsanTheme.colors.fieldContainer,
    cursorColor = IhsanTheme.colors.accentContent, focusedBorderColor = IhsanTheme.colors.fieldFocusedBorder,
    unfocusedBorderColor = IhsanTheme.colors.fieldBorder, focusedLabelColor = IhsanTheme.colors.textSecondary,
    unfocusedLabelColor = IhsanTheme.colors.textSecondary)

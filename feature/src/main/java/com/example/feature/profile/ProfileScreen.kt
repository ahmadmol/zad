package com.example.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.designsystem.component.IhsanGroupedCard
import com.example.designsystem.component.IhsanListRow
import com.example.designsystem.component.IhsanMessageHost
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.IhsanSegmentedChoice
import com.example.designsystem.component.rememberIhsanMessages
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.feature.R
import com.example.feature.azkar.data.local.SettingsManager.ThemeMode
import com.example.feature.components.AuthBottomSheet
import com.example.feature.core.backup.BackupCard
import com.example.feature.core.presentation.ContentAttributionsDialog
import com.example.feature.core.util.arabic
import com.example.feature.ehsan.data.image.EhsanImageStore
import com.example.feature.profile.presentation.ProfileUiState
import com.example.feature.profile.presentation.ProfileViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import com.example.designsystem.R as DesignR

private val themeModes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)

/** The person's own page: their name, a safe copy of their data, how the app looks, and the few places that matter. */
@Composable
fun ProfileScreen(
    onEditProfile: () -> Unit = {},
    onOpenContributions: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    viewModel: ProfileViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val contributions by viewModel.contributionCount.collectAsStateWithLifecycle()
    val colors = IhsanTheme.colors
    val messages = rememberIhsanMessages()
    var creatingProfile by rememberSaveable { mutableStateOf(false) }
    var showingData by rememberSaveable { mutableStateOf(false) }
    var showingAbout by rememberSaveable { mutableStateOf(false) }
    var showingSources by rememberSaveable { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = colors.surfaceBase, contentColor = colors.textPrimary) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize().statusBarsPadding()) {
                IhsanScreenTitle(stringResource(R.string.profile_title))
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NameRow(state) { if (state.isUserLoggedIn) onEditProfile() else creatingProfile = true }
                    state.managementError?.let { error ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(error, Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                            TextButton(viewModel::retry, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.common_retry)) }
                        }
                    }
                    BackupCard(messages)
                    AppearanceCard(state.fontSize, viewModel::setFontSize, themeMode, viewModel::setThemeMode)
                    IhsanGroupedCard {
                        IhsanListRow(stringResource(R.string.contributions_title), onOpenContributions, Modifier.testTag("profile_contributions"),
                            subtitle = if (contributions > 0) stringResource(R.string.contributions_in_log, contributions.arabic()) else stringResource(R.string.contributions_hint),
                            icon = DesignR.drawable.ihsan_icon_aid)
                        HorizontalDivider(color = colors.divider)
                        IhsanListRow(stringResource(R.string.profile_reminders), onOpenReminders,
                            subtitle = stringResource(R.string.profile_reminders_hint), icon = DesignR.drawable.ihsan_icon_bell)
                        HorizontalDivider(color = colors.divider)
                        IhsanListRow(stringResource(R.string.profile_all_settings), onOpenSettings, icon = DesignR.drawable.ihsan_icon_gear)
                        HorizontalDivider(color = colors.divider)
                        IhsanListRow(stringResource(R.string.polish_local_data), { showingData = true }, icon = DesignR.drawable.ihsan_icon_lock)
                        HorizontalDivider(color = colors.divider)
                        IhsanListRow(stringResource(R.string.profile_help), { showingAbout = true }, icon = DesignR.drawable.ihsan_icon_info)
                    }
                    Spacer(Modifier.height(IhsanTheme.dimens.contentBottomSpacing))
                }
            }
            IhsanMessageHost(messages, Modifier.align(Alignment.BottomCenter))
        }
    }

    if (creatingProfile) AuthBottomSheet(onDismiss = { creatingProfile = false }, onAuthSuccess = { creatingProfile = false })
    if (showingData) LocalDataDialog(state, { showingData = false }) { viewModel.logout(); showingData = false }
    if (showingAbout) AboutDialog({ showingAbout = false }, { showingAbout = false; onOpenSupport() }) { showingAbout = false; showingSources = true }
    if (showingSources) ContentAttributionsDialog { showingSources = false }
}

@Composable
private fun NameRow(state: ProfileUiState, onEdit: () -> Unit) {
    val colors = IhsanTheme.colors
    val images: EhsanImageStore = koinInject()
    val picture = remember(state.avatarUrl) { images.resolve(state.avatarUrl) }
    var pictureFailed by remember(picture) { mutableStateOf(false) }
    Surface(onClick = onEdit, modifier = Modifier.fillMaxWidth().testTag("profile_name"), color = colors.surfaceBase,
        contentColor = colors.textPrimary, shape = MaterialTheme.shapes.large) {
        Row(Modifier.heightIn(min = 72.dp).padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(colors.surfaceMint), contentAlignment = Alignment.Center) {
                if (picture != null && !pictureFailed) {
                    AsyncImage(model = picture, contentDescription = null, onError = { pictureFailed = true },
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else Icon(painterResource(DesignR.drawable.ihsan_icon_user), null, Modifier.size(28.dp), tint = colors.accentContent)
            }
            Column(Modifier.weight(1f)) {
                Text(state.userName, style = MaterialTheme.typography.titleMedium)
                if (!state.isUserLoggedIn) Text(stringResource(R.string.profile_name_hint),
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Icon(painterResource(DesignR.drawable.ihsan_icon_edit), stringResource(R.string.polish_edit_profile_action),
                Modifier.size(22.dp), tint = colors.textSecondary)
        }
    }
}

/** The sample follows the thumb; the size is stored once, when the thumb is released. */
@Composable
private fun AppearanceCard(savedSize: Float, onSize: (Float) -> Unit, theme: ThemeMode?, onTheme: (ThemeMode) -> Unit) {
    val colors = IhsanTheme.colors
    var size by remember(savedSize) { mutableFloatStateOf(savedSize.coerceIn(16f, 42f)) }
    val label = stringResource(R.string.profile_text_size)
    IhsanGroupedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(size.roundToInt().arabic(), style = MaterialTheme.typography.titleSmall, color = colors.accentContent)
            }
            Text(stringResource(R.string.polish_preview_bismillah), Modifier.fillMaxWidth().heightIn(min = 64.dp),
                style = IhsanTheme.readingTypography.devotional.copy(fontSize = size.sp, lineHeight = (size * 1.8f).sp), textAlign = TextAlign.Center)
            Slider(size, { size = it.roundToInt().toFloat() }, Modifier.testTag("profile_text_size").semantics {
                contentDescription = label
                stateDescription = size.roundToInt().arabic()
            }, valueRange = 16f..42f, onValueChangeFinished = { onSize(size) },
                colors = SliderDefaults.colors(thumbColor = colors.accentContent, activeTrackColor = colors.accentContent, inactiveTrackColor = colors.progressTrack))
            IhsanSegmentedChoice(
                listOf(stringResource(R.string.sprint_theme_light), stringResource(R.string.sprint_theme_dark), stringResource(R.string.profile_theme_system)),
                themeModes.indexOf(theme), { onTheme(themeModes[it]) })
        }
    }
}

@Composable
private fun LocalDataDialog(state: ProfileUiState, onDismiss: () -> Unit, onLogout: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss, containerColor = IhsanTheme.colors.surfaceElevated,
    titleContentColor = IhsanTheme.colors.textPrimary, textContentColor = IhsanTheme.colors.textPrimary,
    title = { Text(stringResource(R.string.polish_local_data), style = MaterialTheme.typography.titleLarge) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.polish_local_profile_info))
            if (state.isUserLoggedIn) Text(stringResource(R.string.polish_local_logout_info),
                style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
        }
    },
    confirmButton = { TextButton(onDismiss, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.polish_close)) } },
    dismissButton = if (!state.isUserLoggedIn) null else {
        { TextButton(onLogout) { Text(stringResource(R.string.polish_logout), color = MaterialTheme.colorScheme.error) } }
    }
)

@Composable
private fun AboutDialog(onDismiss: () -> Unit, onSupport: () -> Unit, onSources: () -> Unit) {
    val context = LocalContext.current
    val version = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = IhsanTheme.colors.surfaceElevated,
        titleContentColor = IhsanTheme.colors.textPrimary, textContentColor = IhsanTheme.colors.textPrimary,
        title = { Text(stringResource(R.string.profile_help), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (version.isNotBlank()) Text(stringResource(R.string.polish_about_version, version), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.polish_about_description))
                Text(stringResource(R.string.polish_privacy_description), style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                TextButton(onSupport, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.settings_support_title)) }
                TextButton(onSources, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.settings_sources_title)) }
            }
        },
        confirmButton = { TextButton(onDismiss, colors = ihsanTextButtonColors()) { Text(stringResource(R.string.polish_close)) } }
    )
}

package com.example.feature.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanSwitch
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.azkar.data.local.SettingsManager.ThemeMode
import com.example.feature.prayer.presentation.CitySelectionBottomSheet
import com.example.feature.settings.presentation.SettingsAction
import com.example.feature.settings.presentation.SettingsUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onBack: () -> Unit,
    onSupport: () -> Unit = {},
    onPrayerSettings: () -> Unit = {},
    onReminders: () -> Unit = {}
) {
    val context = LocalContext.current
    val backCd = stringResource(R.string.cd_back)
    val isDark = IhsanTheme.isDark

    var settingsQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var showFontSizeSlider by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }
    var showSourcesDialog by remember { mutableStateOf(false) }
    val appVersion = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }
    val defaultSoundLabel = stringResource(R.string.settings_adhan_sound_default)
    // RingtoneManager reads a ContentProvider; resolve the title once per URI, not on every recomposition.
    val soundName = remember(uiState.adhanSoundUri, defaultSoundLabel) {
        uiState.adhanSoundUri?.let { uri ->
            runCatching { RingtoneManager.getRingtone(context, Uri.parse(uri))?.getTitle(context) }.getOrNull()
        } ?: defaultSoundLabel
    }
    val soundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            uri?.let {
                onAction(SettingsAction.SetAdhanSound(it.toString()))
            }
        }
    }

    val darkTealColor = if (isDark) IhsanTheme.colors.textPrimary else IhsanTheme.colors.accentContent
    val darkTealSubtext = if (isDark) IhsanTheme.colors.textSecondary else IhsanTheme.colors.textSecondary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IhsanTheme.colors.surfaceBase)
    ) {
        // 1. Hero Header
        IhsanTopBar(
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.settings_subtitle),
            style = IhsanTopBarStyle.Surface,
            onNavigateBack = onBack
        )

        // 2. Main Scrollable Content Overlay
        Surface(
            modifier = Modifier
                .fillMaxSize(),
            color = IhsanTheme.colors.surfaceBase,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = IhsanTheme.colors.accentContent)
                }
            } else if (uiState.error != null) {
                com.example.designsystem.component.IhsanErrorState(stringResource(R.string.ui_settings_screen_bd2bf4b8), message = uiState.error,
                    retryLabel = "إعادة المحاولة", onRetry = { onAction(SettingsAction.Retry) })
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.designsystem.component.IhsanSearchBar(
                        query = settingsQuery,
                        onQueryChange = { settingsQuery = it },
                        placeholder = "ابحث في الإعدادات"
                    )
                    val visibleSections = mutableSetOf<Int>()
                    for ((id, words) in settingsKeywords) {
                        val title = stringResource(id)
                        if (com.example.feature.core.search.ArabicSearch.matches("$title $words", settingsQuery)) {
                            visibleSections += id
                        }
                    }
                    if (visibleSections.isEmpty()) {
                        com.example.designsystem.component.IhsanEmptyState(
                            title = "لم نجد إعدادًا مطابقًا", message = "جرّب كلمات مثل الخط أو الموقع أو التذكيرات.",
                            primaryActionLabel = "عرض الكل", onPrimaryAction = { settingsQuery = "" }
                        )
                    }

                    if (R.string.settings_section_appearance in visibleSections) SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                        CardGroup {
                            PaletteRow(uiState.palette) { onAction(SettingsAction.SetPalette(it)) }
                            ThemeModeRow(
                                selected = uiState.themeMode,
                                onSelected = { onAction(SettingsAction.SetThemeMode(it)) }
                            )

                            HorizontalDivider(color = IhsanTheme.colors.divider)

                            // Font Size Row
                            SettingsClickableRow(
                                icon = Icons.Default.TextFields,
                                title = stringResource(R.string.font_size_scope_label),
                                subtitle = stringResource(R.string.ui_profile_screen_04ea882d, uiState.fontSize.toInt()),
                                onClick = { showFontSizeSlider = !showFontSizeSlider }
                            )

                            AnimatedVisibility(visible = showFontSizeSlider) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(IhsanTheme.colors.surfaceMuted)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ui_settings_screen_720a6360),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IhsanTheme.colors.textSecondary
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_profile_screen_04ea882d, uiState.fontSize.toInt()),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = IhsanTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_settings_screen_71b93884),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IhsanTheme.colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Slider(
                                        value = uiState.fontSize,
                                        onValueChange = { onAction(SettingsAction.SetFontSize(it)) },
                                        valueRange = 16f..42f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = IhsanTheme.colors.selectedContent,
                                            activeTrackColor = IhsanTheme.colors.selectedContainer
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .semantics {
                                                contentDescription = "حجم الخط ${uiState.fontSize.toInt()}"
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // --- SECTION 2: الإشعارات ---
                    if (R.string.settings_section_notifications in visibleSections) SettingsSection(title = stringResource(R.string.settings_section_notifications)) {
                        CardGroup {
                            // Adhan Sound Picker Row
                            SettingsClickableRow(
                                icon = Icons.Default.Notifications,
                                title = stringResource(R.string.settings_adhan_sound_title),
                                subtitle = soundName,
                                onClick = {
                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                        putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_TITLE,
                                            context.getString(R.string.settings_adhan_sound_picker_title)
                                        )
                                        putExtra(
                                            RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                            uiState.adhanSoundUri?.let { Uri.parse(it) }
                                        )
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    }
                                    runCatching { soundPickerLauncher.launch(intent) }.onFailure {
                                        com.example.feature.core.notification.UserMessageNotifier.notify(context, context.getString(R.string.ui_settings_screen_faa32ea7))
                                    }
                                }
                            )

                            HorizontalDivider(color = IhsanTheme.colors.divider)

                            // Vibration Toggle Row
                            SettingsSwitchRow(
                                icon = Icons.Default.Vibration,
                                title = stringResource(R.string.vibration_label),
                                subtitle = if (uiState.isVibrationEnabled) stringResource(R.string.ui_settings_screen_1b388b1d) else stringResource(R.string.ui_settings_screen_01813f1f),
                                checked = uiState.isVibrationEnabled,
                                onCheckedChange = { onAction(SettingsAction.SetVibration(it)) }
                            )

                            HorizontalDivider(color = IhsanTheme.colors.divider)

                            SettingsClickableRow(
                                icon = Icons.Default.AccessTime,
                                title = stringResource(R.string.notice_center),
                                subtitle = uiState.enabledReminders?.let {
                                    stringResource(R.string.notice_settings_count, it)
                                } ?: stringResource(R.string.notice_center_summary),
                                onClick = onReminders
                            )
                        }
                    }

                    if (R.string.ui_settings_screen_d76522a0 in visibleSections) SettingsSection(title = stringResource(R.string.ui_settings_screen_d76522a0)) {
                        CardGroup { Text(stringResource(R.string.ui_settings_screen_cf29a19e), Modifier.padding(20.dp), style = MaterialTheme.typography.bodyLarge) }
                    }
                    // --- SECTION 3: الصلاة والموقع ---
                    if (R.string.settings_section_prayer_location in visibleSections) SettingsSection(title = stringResource(R.string.settings_section_prayer_location)) {
                        CardGroup {
                            SettingsClickableRow(
                                icon = Icons.Default.AccessTime,
                                title = stringResource(R.string.settings_prayer_title),
                                subtitle = stringResource(R.string.settings_prayer_subtitle),
                                onClick = onPrayerSettings
                            )

                            HorizontalDivider(color = IhsanTheme.colors.divider)

                            SettingsClickableRow(
                                icon = Icons.Default.Place,
                                title = stringResource(R.string.settings_location_title),
                                subtitle = uiState.locationCity.ifBlank { stringResource(R.string.default_city) },
                                onClick = { showCitySheet = true }
                            )
                        }
                    }

                    if (R.string.settings_section_privacy in visibleSections) SettingsSection(title = stringResource(R.string.settings_section_privacy)) {
                        CardGroup {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.ui_settings_screen_4fef2ed0), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.ui_settings_screen_b74358e8),
                                    style = MaterialTheme.typography.bodyMedium, color = IhsanTheme.colors.textSecondary)
                            }
                        }
                    }

                    // --- SECTION 4: عام ---
                    if (R.string.settings_section_general in visibleSections) SettingsSection(title = stringResource(R.string.settings_section_general)) {
                        CardGroup {
                            SettingsClickableRow(
                                icon = Icons.Default.Share,
                                title = stringResource(R.string.settings_share_app_title),
                                subtitle = stringResource(R.string.settings_share_app),
                                onClick = {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            context.getString(
                                                R.string.settings_share_message_with_link,
                                                com.example.feature.core.util.storeListingWebUrl(context.packageName)
                                            )
                                        )
                                        type = "text/plain"
                                    }
                                    com.example.feature.core.util.openExternalActivity(context, Intent.createChooser(sendIntent, null))
                                }
                            )

                            HorizontalDivider(color = IhsanTheme.colors.divider)

                            SettingsClickableRow(
                                icon = Icons.Outlined.StarRate,
                                title = stringResource(R.string.settings_rate_app_title),
                                subtitle = stringResource(R.string.settings_rate_app_subtitle),
                                onClick = { com.example.feature.core.util.openStoreListing(context) }
                            )
                        }
                    }

                    // --- SECTION 5: الدعم وحول التطبيق ---
                    if (R.string.settings_section_support_about in visibleSections) SettingsSection(title = stringResource(R.string.settings_section_support_about)) {
                        CardGroup {
                            SettingsClickableRow(
                                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                                title = stringResource(R.string.settings_support_title),
                                subtitle = stringResource(R.string.settings_support_subtitle),
                                onClick = onSupport
                            )

                            HorizontalDivider(color = IhsanTheme.colors.divider)

                            SettingsClickableRow(
                                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                                title = stringResource(R.string.settings_sources_title),
                                subtitle = stringResource(R.string.settings_sources_subtitle),
                                onClick = { showSourcesDialog = true }
                            )
                        }
                    }

                    if (appVersion.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = IhsanTheme.colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_version_label, appVersion),
                                style = MaterialTheme.typography.labelMedium,
                                color = IhsanTheme.colors.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // City Selection BottomSheet
    if (showCitySheet) {
        CitySelectionBottomSheet(
            onDismiss = { showCitySheet = false },
            onCitySelected = { city ->
                onAction(SettingsAction.SetManualLocation(city.name, city.lat, city.lng))
                showCitySheet = false
            }
        )
    }

    if (showSourcesDialog) {
        com.example.feature.core.presentation.ContentAttributionsDialog { showSourcesDialog = false }
    }
}

@Composable
private fun ThemeModeRow(selected: ThemeMode, onSelected: (ThemeMode) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup().padding(vertical = 8.dp)) {
        Text(stringResource(R.string.sprint_appearance), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall, color = IhsanTheme.colors.textPrimary)
        listOf(ThemeMode.SYSTEM to R.string.sprint_theme_system,
            ThemeMode.LIGHT to R.string.sprint_theme_light,
            ThemeMode.DARK to R.string.sprint_theme_dark).forEach { (mode, label) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .selectable(selected = selected == mode, role = Role.RadioButton, onClick = { onSelected(mode) })
                .padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                    color = IhsanTheme.colors.textPrimary)
                RadioButton(selected = selected == mode, onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = IhsanTheme.colors.accentContent,
                        unselectedColor = IhsanTheme.colors.textSecondary))
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = IhsanTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        content()
    }
}

@Composable
private fun CardGroup(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = IhsanTheme.colors.surfaceElevated,
        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tonal Icon Halo
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(IhsanTheme.colors.surfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (IhsanTheme.isDark) IhsanTheme.colors.textSecondary else IhsanTheme.colors.accentContent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = IhsanTheme.colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondary
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = IhsanTheme.colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tonal Icon Halo
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(IhsanTheme.colors.surfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (IhsanTheme.isDark) IhsanTheme.colors.textSecondary else IhsanTheme.colors.accentContent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = IhsanTheme.colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondary
                )
            }
        }

        IhsanSwitch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun PaletteRow(selected: com.example.designsystem.theme.IhsanPalette,
    onSelected: (com.example.designsystem.theme.IhsanPalette) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.ui_settings_screen_1f1e301a), style = MaterialTheme.typography.titleMedium)
        com.example.designsystem.theme.IhsanPalette.entries.forEach { palette ->
            Surface(Modifier.fillMaxWidth().selectable(selected == palette, role = Role.RadioButton, onClick = { onSelected(palette) }),
                shape = MaterialTheme.shapes.medium, color = if (selected == palette) IhsanTheme.colors.surfaceMuted else IhsanTheme.colors.surfaceElevated,
                border = BorderStroke(1.dp, if (selected == palette) IhsanTheme.colors.accentContent else IhsanTheme.colors.borderSubtle)) {
                Row(Modifier.padding(12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp).background(palette.accent, CircleShape))
                        Box(Modifier.size(14.dp).background(palette.gold, CircleShape))
                        Box(Modifier.size(14.dp).background(palette.nightAccent, CircleShape))
                    }
                    Text(palette.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    RadioButton(selected == palette, onClick = null)
                }
            }
        }
        Text(stringResource(R.string.ui_settings_screen_fa720042), style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
    }
}

private val settingsKeywords = mapOf(
    R.string.settings_section_appearance to "حجم الخط القراءة النص الألوان اللون الثيم الوضع الداكن الليلي الفاتح النظام",
    R.string.settings_section_notifications to "التنبيهات الإشعارات التذكيرات صوت الأذان النغمة الاهتزاز مركز التنبيهات",
    R.string.ui_settings_screen_d76522a0 to "العربية لغة الواجهة",
    R.string.settings_section_prayer_location to "المدينة تحديد الموقع مواقيت الأذان طريقة الحساب العصر مذهب GPS",
    R.string.settings_section_privacy to "حفظ التخزين البيانات الخصوصية",
    R.string.settings_section_general to "مشاركة التطبيق تقييم المتجر",
    R.string.settings_section_support_about to "المصادر الإصدار الدعم المساعدة اقتراح مشكلة الإبلاغ"
)

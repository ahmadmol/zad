package com.example.feature.prayer.presentation

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.prayer.util.BatteryOptimizationHelper
import org.koin.compose.koinInject
import androidx.compose.ui.res.stringResource
import com.example.feature.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerSettingsBottomSheet(
    onDismiss: () -> Unit,
    onUpdateMethod: (String) -> Unit,
    onUpdateMadhab: (String) -> Unit,
    onUpdateLocationMode: (Boolean) -> Unit,
    onUpdateSound: (String) -> Unit,
    onUpdatePrePrayer: (Int) -> Unit,
    onSelectCityClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    settingsManager: SettingsManager = koinInject()
) {
    val context = LocalContext.current
    var retry by remember { mutableIntStateOf(0) }
    val state by remember(settingsManager,retry) { settingsManager.observePrayerSheetState() }
        .collectAsStateWithLifecycle(initialValue=PrayerSheetState())
    val method=state.method
    val madhab=state.madhab
    val autoLocation=state.autoLocation
    val cityName=state.cityName
    val soundType=state.soundType
    val earlyAdhan = state.earlyAdhan
    val scope = rememberCoroutineScope()
    var changingEarlyAdhan by remember { mutableStateOf(false) }
    var earlyAdhanError by remember { mutableStateOf(false) }

    val isIgnoringOptimizations = remember { BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context) }

    val colors = IhsanTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.borderSubtle)
        },
        containerColor = colors.surfaceElevated
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.settings_prayer_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = IhsanTheme.colors.accentContent,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                val methodLabel = prayerMethodChoices.firstOrNull { it.first.name == method }?.second ?: method
                val madhabLabel = if (madhab == "HANAFI") stringResource(R.string.ui_prayer_settings_bottom_sheet_5cd99ce2) else "شافعي، مالكي، حنبلي"
                val placeLabel = if (autoLocation) "موقع تلقائي" else "موقع يدوي: ${cityName.ifBlank { "غير محدد" }}"
                Text(
                    text = stringResource(R.string.ui_prayer_settings_bottom_sheet_3cde04cd, methodLabel, madhabLabel, placeLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.ui_prayer_settings_bottom_sheet_6459c575),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                )

                // Battery Optimization Card
                if (!state.ready) {
                    if (state.error != null) com.example.designsystem.component.IhsanErrorState(
                        title=stringResource(R.string.ui_prayer_settings_bottom_sheet_78e845e0),message=state.error,onRetry={retry++})
                    else com.example.designsystem.component.IhsanLoadingState()
                    return@Column
                }
                // Location
                SettingsSectionTitle("الموقع")
                Text(
                    text = if (autoLocation) {
                        "يُستخدم موقع الجهاز إذا كان أحدث من 30 دقيقة. الموقع الأقدم يُستبدل بطلب جديد، وإلى أن ينجح قد يبقى آخر موقع محفوظ."
                    } else {
                        "الموقع اليدوي هو المستخدم في الحساب، ولا يتبدل مع حركة الجهاز."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = autoLocation,
                            role = androidx.compose.ui.semantics.Role.Switch,
                            onValueChange = { useDevice ->
                                // Commit manual mode only when the user has actually selected a city.
                                if (useDevice) onUpdateLocationMode(true) else onSelectCityClick()
                            }
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_prayer_settings_bottom_sheet_d4a6a3a8), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    com.example.designsystem.component.IhsanSwitch(checked = autoLocation, onCheckedChange = null)
                }

                if (!autoLocation) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedCard(
                        onClick = onSelectCityClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationCity, contentDescription = null, tint = IhsanTheme.colors.accentContent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(stringResource(R.string.ui_prayer_settings_bottom_sheet_1ecd6b7a), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(cityName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                // Calculation Method
                SettingsSectionTitle(stringResource(R.string.ui_prayer_screen_7358ee1c))
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(methodLabel, Modifier.weight(1f))
                        Icon(Icons.Default.KeyboardArrowDown, null)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        prayerMethodChoices.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                trailingIcon = { if (method == key.name) Icon(Icons.Default.Check, null) },
                                onClick = {
                                    expanded = false
                                    if (method != key.name) onUpdateMethod(key.name)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Madhab
                SettingsSectionTitle("طريقة حساب العصر")
                val madhabs = listOf(
                    "SHAFI" to "شافعي، مالكي، حنبلي",
                    "HANAFI" to "حنفي"
                )
                madhabs.forEach { (key, label) ->
                    SelectableItem(
                        label = label,
                        isSelected = madhab == key,
                        onClick = { onUpdateMadhab(key) }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (!isIgnoringOptimizations) {
                    BatteryOptimizationCard(onAction = {
                        BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                    })
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Sound Settings
                SettingsSectionTitle(stringResource(R.string.ui_prayer_settings_bottom_sheet_78f2ed65))
                val sounds = listOf(
                    "SHORT_ADHAN" to stringResource(R.string.prayer_sound_short_adhan),
                    "DEFAULT_ATHAN" to stringResource(R.string.prayer_sound_full_adhan),
                    "SHORT_TONE" to "نغمة قصيرة",
                    "SILENT" to stringResource(R.string.prayer_sound_silent)
                )
                sounds.forEach { (key, label) ->
                    SelectableItem(
                        label = label,
                        isSelected = soundType == key,
                        onClick = { onUpdateSound(key) }
                    )
                }
                Spacer(Modifier.height(16.dp))
                SettingsSectionTitle(stringResource(R.string.prayer_reminder_title))
                var reminder by remember(state.prePrayerMins) { mutableFloatStateOf(state.prePrayerMins.toFloat()) }
                val reminderLabel = if (reminder < 1f) stringResource(R.string.prayer_reminder_off)
                    else stringResource(R.string.prayer_reminder_minutes, reminder.toInt())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.material3.Slider(
                        value = reminder,
                        onValueChange = { reminder = (it / 5f).roundToInt() * 5f },
                        onValueChangeFinished = { if (reminder.toInt() != state.prePrayerMins) onUpdatePrePrayer(reminder.toInt()) },
                        valueRange = 0f..30f,
                        steps = 5,
                        modifier = Modifier.weight(1f).semantics { stateDescription = reminderLabel }
                    )
                    Text(reminderLabel, Modifier.widthIn(min = 72.dp), style = MaterialTheme.typography.labelLarge)
                }
                if (state.prePrayerMins > 0 && com.example.feature.prayer.domain.scheduler.PrayerAlarmDeliveryPolicy.isAdhan(soundType)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                            value = earlyAdhan, enabled = !changingEarlyAdhan, role = androidx.compose.ui.semantics.Role.Switch
                        ) { enabled ->
                            changingEarlyAdhan = true
                            earlyAdhanError = false
                            scope.launch {
                                try { settingsManager.setAdhanAtReminder(enabled) }
                                catch (cancelled: CancellationException) { throw cancelled }
                                catch (_: Exception) { earlyAdhanError = true }
                                finally { changingEarlyAdhan = false }
                            }
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.prayer_early_adhan), Modifier.weight(1f))
                        com.example.designsystem.component.IhsanSwitch(checked = earlyAdhan, onCheckedChange = null)
                    }
                    Text(stringResource(R.string.prayer_early_adhan_summary), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    if (earlyAdhanError) Text(stringResource(R.string.prayer_early_adhan_error), color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Spacer(modifier = Modifier.height(32.dp))

                IhsanButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.ui_prayer_settings_bottom_sheet_5e748814), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BatteryOptimizationCard(onAction: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.BatteryAlert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    stringResource(R.string.ui_prayer_settings_bottom_sheet_8a43a3ba),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.ui_prayer_settings_bottom_sheet_6427712f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onAction,
                modifier = Modifier.align(Alignment.End)
            , colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                Text(stringResource(R.string.common_open_settings), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun SelectableItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min=48.dp)
            .selectable(selected=isSelected,role=androidx.compose.ui.semantics.Role.RadioButton,onClick=onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isSelected) IhsanTheme.colors.accentContent else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
        RadioButton(selected = isSelected, onClick = null)
    }
}

package com.example.feature.reminders

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.dashboard.presentation.ArabicClockFormatter
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private val ReminderStyle.label get() = when (this) {
    ReminderStyle.STANDARD -> R.string.notice_standard
    ReminderStyle.PROMINENT -> R.string.notice_prominent
    ReminderStyle.QUIET -> R.string.notice_quiet
}

private fun Context.openNotificationSettings(channel: String? = null) {
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    val intent = when {
        Build.VERSION.SDK_INT < 26 -> details
        channel == null -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        else -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, channel)
    }
    try { startActivity(intent) }
    catch (_: android.content.ActivityNotFoundException) { startActivity(details) }
}

@Composable
fun RemindersScreen(
    onBack: () -> Unit,
    onPrayerSettings: () -> Unit = {}
) {
    val coordinator: AzkarReminderCoordinator = koinInject()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = IhsanTheme.colors
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var updating by remember { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<AzkarReminderKind?>(AzkarReminderKind.MORNING) }
    var refresh by remember { mutableIntStateOf(0) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        asked = true
        refresh++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val allowed = remember(refresh) { ReminderNotifications.allowed(context) }
    val now by produceState(Instant.now(), refresh) {
        while (true) {
            value = Instant.now()
            delay(60_000L - value.toEpochMilli() % 60_000L)
        }
    }
    val configs by produceState<List<AzkarReminderConfig>?>(null, coordinator, retry) {
        value = null
        failed = false
        coordinator.configs.catch { failed = true }.collect { value = it }
    }
    fun edit(change: suspend () -> Unit) {
        if (updating) return
        updating = true
        scope.launch {
            try { change() }
            catch (error: CancellationException) { throw error }
            catch (failure: Exception) {
                android.util.Log.w("IhsanReminders", "Could not update reminder", failure)
                Toast.makeText(context, R.string.notice_save_failed, Toast.LENGTH_LONG).show()
            }
            finally { updating = false }
        }
    }
    fun ask() {
        if (Build.VERSION.SDK_INT >= 33 && !asked) request.launch(Manifest.permission.POST_NOTIFICATIONS)
        else context.openNotificationSettings()
    }

    Surface(Modifier.fillMaxSize(), color = colors.surfaceBase) {
        Column {
            IhsanTopBar(title = stringResource(R.string.notice_center), style = IhsanTopBarStyle.Surface, onNavigateBack = onBack)
            val list = configs
            when {
                failed -> IhsanErrorState(
                    modifier = Modifier.fillMaxSize(), title = stringResource(R.string.reminders_error_title),
                    message = stringResource(R.string.reminders_error_body), onRetry = { retry++ }
                )
                list == null -> IhsanLoadingState(Modifier.fillMaxSize(), message = stringResource(R.string.reminders_loading))
                else -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val day = now.atZone(ZoneId.systemDefault()).toLocalDate()
                    val blockedChannels = remember(context, refresh, list) {
                        list.map { it.style }.distinct().mapNotNull { style ->
                            ReminderNotifications.blockedChannel(context, style)?.let { style to it }
                        }.toMap()
                    }
                    val active = ReminderPolicy.activeCount(list, day, allowed, blockedChannels.keys)
                    Surface(shape = RoundedCornerShape(20.dp), color = if (allowed) colors.surfaceMint else colors.surfaceWarm) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.NotificationsNone, null, tint = colors.accentContent)
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(stringResource(R.string.notice_active, active), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                Text(stringResource(if (allowed) R.string.notice_time_hint else R.string.notice_denied),
                                    color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { if (allowed) context.openNotificationSettings() else ask() }) {
                                Text(stringResource(if (allowed || asked || Build.VERSION.SDK_INT < 33)
                                    R.string.notice_system else R.string.notice_allow))
                            }
                        }
                    }
                    AzkarReminderKind.entries.forEach { kind ->
                        val config = list[kind.ordinal]
                        val paused = config.pausedDay == day.toEpochDay()
                        val message = ReminderPolicy.message(kind, day)
                        val blocked = blockedChannels[config.style]
                        ReminderCard(
                            kind, config, message, now, selected == kind, paused, allowed, asked, blocked, updating,
                            onSelect = { selected = if (selected == kind) null else kind },
                            onToggle = { enabled ->
                                selected = kind
                                edit { coordinator.update(kind, enabled, config.hour, config.minute) }
                                if (enabled && !allowed && !asked && Build.VERSION.SDK_INT >= 33) ask()
                            },
                            onTime = {
                                selected = kind
                                TimePickerDialog(context, { _, hour, minute ->
                                    edit { coordinator.update(kind, config.enabled, hour, minute) }
                                }, config.hour, config.minute, DateFormat.is24HourFormat(context)).show()
                            },
                            onStyle = { edit { coordinator.setStyle(kind, it) } },
                            onPause = { edit { coordinator.pauseToday(kind, !paused) } },
                            onRemaining = { edit { coordinator.setOnlyRemaining(kind, it) } },
                            onTest = {
                                when {
                                    !allowed -> ask()
                                    blocked != null -> context.openNotificationSettings(blocked)
                                    else -> {
                                        val posted = ReminderNotifications.post(context, kind, config.style, message, preview = true)
                                        refresh++
                                        Toast.makeText(context, if (posted) R.string.notice_posted else R.string.notice_denied, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                    Surface(onClick = onPrayerSettings, shape = RoundedCornerShape(20.dp), color = colors.surfaceElevated) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            NoticeArt(R.drawable.notice_prayer)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(stringResource(R.string.notice_prayer), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.notice_prayer_settings), color = colors.accentContent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeArt(resource: Int) {
    Image(painterResource(resource), null, Modifier.size(54.dp).clip(RoundedCornerShape(15.dp)))
}

@Composable
private fun ReminderCard(
    kind: AzkarReminderKind, config: AzkarReminderConfig, message: ReminderMessage,
    now: Instant, selected: Boolean, paused: Boolean, allowed: Boolean, asked: Boolean, blocked: String?, busy: Boolean,
    onSelect: () -> Unit, onToggle: (Boolean) -> Unit, onTime: () -> Unit,
    onStyle: (ReminderStyle) -> Unit, onPause: () -> Unit, onRemaining: (Boolean) -> Unit, onTest: () -> Unit
) {
    val context = LocalContext.current
    val colors = IhsanTheme.colors
    val zone = ZoneId.systemDefault()
    val today = now.atZone(zone).toLocalDate()
    val time = DateFormat.getTimeFormat(context)
    fun clock(instant: Instant) = ArabicClockFormatter.sanitize(time.format(Date.from(instant)))
    val chosen = today.atTime(config.hour, config.minute).atZone(zone).toInstant()
    val next = ReminderPolicy.next(config, now, zone)
    val summary = when {
        !config.enabled -> R.string.notice_off
        paused -> R.string.notice_paused
        !allowed -> R.string.notice_saved
        blocked != null -> R.string.notice_blocked
        next?.atZone(zone)?.toLocalDate() == today -> R.string.notice_today
        else -> R.string.notice_tomorrow
    }
    Surface(
        shape = RoundedCornerShape(22.dp), color = colors.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) colors.accentContent else colors.borderSubtle)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                NoticeArt(kind.art)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(message.title, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    Text(listOf(clock(next ?: chosen), stringResource(config.style.label), stringResource(summary)).joinToString(" · "),
                        color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = config.enabled, onCheckedChange = onToggle, enabled = !busy,
                    modifier = Modifier.semantics { contentDescription = message.title })
            }
            if (selected) {
                Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = colors.borderSubtle)
                    Row(Modifier.fillMaxWidth().clickable(enabled = !busy, onClick = onTime).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccessTime, null, tint = colors.accentContent)
                        Text(stringResource(R.string.notice_edit_time), Modifier.weight(1f).padding(horizontal = 8.dp), color = colors.textPrimary)
                        Text(clock(chosen), color = colors.accentContent, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReminderStyle.entries.forEach { style ->
                            val checked = style == config.style
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(14.dp),
                                color = if (checked) colors.selectedContainer else colors.surfaceBase) {
                                Box(Modifier.selectable(checked, enabled = !busy, role = Role.RadioButton) { onStyle(style) }
                                    .heightIn(min = 48.dp).padding(5.dp), contentAlignment = Alignment.Center) {
                                    Text(stringResource(style.label), color = if (checked) colors.selectedContent else colors.textPrimary,
                                        textAlign = TextAlign.Center, fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                    val channel = if (Build.VERSION.SDK_INT >= 26)
                        context.getSystemService(NotificationManager::class.java)
                            .getNotificationChannel(ReminderNotifications.channelId(config.style)) else null
                    val hint = when {
                        blocked != null -> R.string.notice_blocked_hint
                        config.style == ReminderStyle.QUIET -> R.string.notice_quiet_hint
                        Build.VERSION.SDK_INT >= 26 && channel != null && config.style == ReminderStyle.PROMINENT &&
                            channel.importance < NotificationManager.IMPORTANCE_HIGH -> R.string.notice_lowered
                        Build.VERSION.SDK_INT >= 26 && channel != null && channel.sound == null -> R.string.notice_no_sound
                        config.style == ReminderStyle.PROMINENT -> R.string.notice_high_hint
                        else -> R.string.notice_normal_hint
                    }
                    Text(stringResource(hint), color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                    if (kind == AzkarReminderKind.MORNING || kind == AzkarReminderKind.EVENING) {
                        Row(Modifier.fillMaxWidth().toggleable(value = config.onlyRemaining, enabled = !busy, role = Role.Checkbox) {
                            onRemaining(it)
                        }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(config.onlyRemaining, onCheckedChange = null, enabled = !busy)
                            Text(stringResource(R.string.notice_remaining), Modifier.padding(start = 10.dp),
                                color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceMint) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.notice_preview, clock(chosen)), style = MaterialTheme.typography.labelMedium, color = colors.accentContent)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(message.title, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                    Text(message.body, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                }
                                NoticeArt(kind.art)
                            }
                            Text(stringResource(kind.openLabel) + "     ·     " + stringResource(
                                if (kind == AzkarReminderKind.SALAWAT) R.string.notice_pause else R.string.notice_later
                            ), color = colors.accentContent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onTest, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(stringResource(when {
                                !allowed && !asked && Build.VERSION.SDK_INT >= 33 -> R.string.notice_allow
                                !allowed || blocked != null -> R.string.notice_system
                                else -> R.string.notice_test
                            }))
                        }
                        if (config.enabled) TextButton(onClick = onPause, enabled = !busy, modifier = Modifier.weight(1f)) {
                            Text(stringResource(if (paused) R.string.notice_resume else R.string.notice_pause))
                        }
                    }
                    if (allowed && Build.VERSION.SDK_INT >= 26 && channel != null && blocked == null) {
                        TextButton(onClick = { context.openNotificationSettings(channel.id) }) {
                            Text(stringResource(R.string.notice_channel))
                        }
                    }
                    config.lastRunAt?.let {
                        val date = Date(it)
                        Text(stringResource(R.string.notice_last, DateFormat.getDateFormat(context).format(date), clock(date.toInstant())),
                            style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

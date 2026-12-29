package com.example.feature.dashboard.presentation.components

import com.example.designsystem.component.rememberIhsanMessages
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.IhsanMessageHost
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.*
import androidx.compose.ui.res.stringResource
import com.example.feature.R
import com.example.designsystem.R as DesignR
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.core.search.ArabicSearch
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Public service keys are presentation keys; stored learning IDs and routes stay intact. */
@androidx.compose.runtime.Immutable
data class ServiceItemData(val title: String, val icon: ImageVector, val route: String, val group: String = "عبادتك")
val ihsanServices = listOf(
    ServiceItemData("القرآن الكريم", Icons.AutoMirrored.Outlined.MenuBook, "quran"),
    ServiceItemData("الأذكار", Icons.Outlined.WbSunny, "azkar"),
    ServiceItemData("اتجاه القبلة", Icons.Outlined.Explore, "qibla"),
    ServiceItemData("الأدعية", Icons.Outlined.VolunteerActivism, "dua"),
    ServiceItemData("التقويم", Icons.Outlined.CalendarMonth, "calendar"),
    ServiceItemData("الأسماء الحسنى", Icons.Outlined.AutoAwesome, "asma"),
    ServiceItemData("مواقيت الصلاة", Icons.Outlined.Mosque, "prayer"),
    ServiceItemData("التسبيح", Icons.Outlined.TouchApp, "tasbih"),
    ServiceItemData("الأحاديث", Icons.Outlined.AutoStories, "hadith"),
    ServiceItemData("سجل الصلاة", Icons.AutoMirrored.Outlined.FactCheck, "prayer_journal"),
    ServiceItemData("سجل الصيام", Icons.Outlined.EventAvailable, "fasting"),
    ServiceItemData("مركز رمضان", Icons.Outlined.NightsStay, "ramadan"),
    ServiceItemData("الحفظ والمراجعة", Icons.Outlined.BookmarkBorder, "memorization"),
    ServiceItemData("رحلتي مع القرآن", Icons.Outlined.Route, "reading_journey"),
    ServiceItemData("الفهم عن الله", Icons.Outlined.School, "fahm", "تعلّم واكتشف"),
    ServiceItemData("سنحيا بالقرآن", Icons.Outlined.HistoryEdu, "sanhya", "تعلّم واكتشف"),
    ServiceItemData("نبي الإحسان", Icons.Outlined.AutoAwesome, "nabi_ihsan", "تعلّم واكتشف"),
    ServiceItemData("البث المباشر", Icons.Outlined.LiveTv, "live_chooser", "تعلّم واكتشف"),
    ServiceItemData("زيارة الحرمين", Icons.Outlined.TravelExplore, "visit", "تعلّم واكتشف"),
    ServiceItemData("المساجد القريبة", Icons.Outlined.Map, "mosques", "تعلّم واكتشف"),
    ServiceItemData("أهدافي اليومية", Icons.Outlined.TaskAlt, "goals", "يومك وإحسانك"),
    ServiceItemData("مسيرتك كل يوم", Icons.Outlined.Checklist, "daily", "يومك وإحسانك"),
    ServiceItemData("الإحصائيات", Icons.Outlined.BarChart, "statistics", "يومك وإحسانك"),
    ServiceItemData("مساهماتي", Icons.Outlined.FavoriteBorder, "donations", "يومك وإحسانك"),
    ServiceItemData("التذكيرات", Icons.Outlined.Notifications, "reminders", "يومك وإحسانك"),
    ServiceItemData("البحث", Icons.Outlined.Search, "search", "يومك وإحسانك"),
    ServiceItemData("الإعدادات", Icons.Outlined.Settings, "settings", "يومك وإحسانك"),
    ServiceItemData("الدعم والمساعدة", Icons.AutoMirrored.Outlined.HelpOutline, "support", "يومك وإحسانك")
)

private val serviceAliases = mapOf(
    "prayer" to "الأذان المؤذن الفجر الظهر العصر المغرب العشاء",
    "quran" to "مصحف تلاوة سور آيات", "azkar" to "ذكر الصباح المساء النوم",
    "qibla" to "الكعبة البوصلة", "tasbih" to "المسبحة سبحة عداد",
    "dua" to "دعاء", "hadith" to "حديث السنة", "calendar" to "الهجري التاريخ",
    "reminders" to "الإشعارات تنبيه التنبيهات", "statistics" to "تقرير الإنجاز",
    "fasting" to "صوم قضاء", "memorization" to "تحفيظ", "daily" to "النشاطات العادات",
    "donations" to "صدقة تبرع التبرعات مساعدة طلب مجتمع إحسان عمل خير", "live_chooser" to "الحرمين مكة المدينة",
    "mosques" to "مسجد جامع", "settings" to "التفضيلات المظهر", "reading_journey" to "ختمة المحفوظات"
)

internal fun matchingServices(query: String) = ihsanServices.filter {
    ArabicSearch.matches("${it.title} ${it.group} ${serviceAliases[it.route].orEmpty()}", query)
}

private val defaultShortcuts = listOf("qibla", "tasbih", "hadith")

/** Home shortcuts: what the user pinned, or a small default. "All services" always follows them. */
internal fun homeServices(pins: List<String>): List<ServiceItemData> {
    val byKey = ihsanServices.associateBy { it.route }
    return pins.mapNotNull(byKey::get).distinct().take(6).ifEmpty { defaultShortcuts.mapNotNull(byKey::get) }
}

@Composable
fun HomeDiscoverServicesGrid(onServiceClick: (String) -> Unit, modifier: Modifier = Modifier, onViewAll: () -> Unit = {}) {
    val preferences: UserPreferences = koinInject()
    val pins by remember(preferences) { preferences.homeShortcuts.catch { emit(emptyList()) } }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val columns = if (LocalDensity.current.fontScale >= 1.4f) 2 else 4
    val all = stringResource(R.string.home_all_services)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (homeServices(pins) + null).chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { service ->
                    HomeShortcutTile(service?.shortTitle ?: all, service?.icon ?: Icons.Outlined.GridView,
                        Modifier.weight(1f).fillMaxHeight()) { if (service == null) onViewAll() else onServiceClick(service.route) }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private val ServiceItemData.shortTitle: String get() = if (route == "qibla") "القبلة" else title

@Composable
private fun HomeShortcutTile(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val colors = com.example.designsystem.theme.IhsanTheme.colors
    Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large, color = colors.surfaceElevated,
        contentColor = colors.textPrimary, border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle)) {
        Column(Modifier.heightIn(min = 76.dp).padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            Icon(icon, null, tint = colors.accentContent)
            Text(title, style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** Every service in one searchable list, pinned ones first. */
@Composable
fun AllServicesScreen(onServiceClick: (String) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var liveChooser by rememberSaveable { mutableStateOf(false) }
    val preferences: UserPreferences = koinInject()
    val scope = rememberCoroutineScope()
    val messages = rememberIhsanMessages()
    val pins by remember(preferences) { preferences.homeShortcuts.catch {
        messages.show("تعذرت قراءة الاختصارات")
        emit(emptyList())
    } }.collectAsStateWithLifecycle(initialValue = emptyList())
    val limit = stringResource(R.string.services_pin_limit)
    val open: (ServiceItemData) -> Unit = { if (it.route == "live_chooser") liveChooser = true else onServiceClick(it.route) }
    val pin: (ServiceItemData) -> Unit = { service -> scope.launch {
        try { if (!preferences.toggleHomeShortcut(service.route)) messages.show(limit) }
        catch (e: java.io.IOException) { messages.show("تعذر حفظ الاختصار. حاول مجددًا.") }
    } }
    val visible = remember(query) { matchingServices(query) }
    val pinned = remember(pins) { pins.mapNotNull { key -> ihsanServices.firstOrNull { it.route == key } } }
    val list = rememberLazyListState()
    LaunchedEffect(query) { list.scrollToItem(0) }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().statusBarsPadding()) {
            IhsanScreenTitle(stringResource(R.string.home_all_services), onBack = onBack)
            IhsanSearchBar(query = query, onQueryChange = { query = it }, onClear = { query = "" },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("service_search"),
                placeholder = stringResource(R.string.services_search_hint))
            LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)) {
                if (query.isNotBlank()) {
                    if (visible.isEmpty()) item(key = "empty") {
                        IhsanEmptyState(title = "لا نتائج لـ«${query.trim()}»", message = stringResource(R.string.services_empty_hint))
                    } else serviceRows(visible, pins, open, pin)
                } else {
                    item(key = "pinned_title") { ServiceGroupTitle(stringResource(R.string.services_pinned)) }
                    if (pinned.isEmpty()) item(key = "pinned_hint") {
                        Text(stringResource(R.string.services_pin_hint), style = MaterialTheme.typography.bodySmall,
                            color = com.example.designsystem.theme.IhsanTheme.colors.textSecondary)
                    } else serviceRows(pinned, pins, open, pin)
                    ihsanServices.filter { it.route !in pins }.groupBy { it.group }.forEach { (group, services) ->
                        item(key = "group_$group") { ServiceGroupTitle(group) }
                        serviceRows(services, pins, open, pin)
                    }
                }
            }
        }
        IhsanMessageHost(messages, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (liveChooser) AlertDialog(onDismissRequest = { liveChooser = false }, title = { Text(stringResource(R.string.ui_home_discover_services_grid_d230c454)) },
        text = { Text(stringResource(R.string.ui_home_discover_services_grid_2e515a8f)) },
        confirmButton = { TextButton({ liveChooser = false; onServiceClick("haram") }) { Text(stringResource(R.string.ui_home_discover_services_grid_7a2f6492)) } },
        dismissButton = { TextButton({ liveChooser = false; onServiceClick("nabawi") }) { Text(stringResource(R.string.home_live_nabawi)) } })
}

@Composable
private fun ServiceGroupTitle(title: String) {
    Text(title, Modifier.padding(top = 14.dp, bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium,
        color = com.example.designsystem.theme.IhsanTheme.colors.textPrimary)
}

private fun LazyListScope.serviceRows(
    services: List<ServiceItemData>, pins: List<String>, onOpen: (ServiceItemData) -> Unit, onPin: (ServiceItemData) -> Unit
) = itemsIndexed(services, key = { _, it -> it.route }) { index, service ->
    val colors = com.example.designsystem.theme.IhsanTheme.colors
    val pinned = service.route in pins
    val top = if (index == 0) 20.dp else 0.dp
    val bottom = if (index == services.lastIndex) 20.dp else 0.dp
    Surface(onClick = { onOpen(service) }, modifier = Modifier.fillMaxWidth().testTag("service_${service.route}"),
        shape = RoundedCornerShape(top, top, bottom, bottom), color = colors.surfaceElevated, contentColor = colors.textPrimary) {
        Column {
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = colors.borderSubtle)
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(service.icon, null, tint = colors.accentContent)
                Text(service.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                IconToggleButton(checked = pinned, onCheckedChange = { onPin(service) }) {
                    Icon(painterResource(if (pinned) DesignR.drawable.ihsan_icon_star_filled else DesignR.drawable.ihsan_icon_star),
                        (if (pinned) "إلغاء تثبيت " else "تثبيت ") + service.title,
                        tint = if (pinned) colors.goldContent else colors.textSecondary)
                }
            }
        }
    }
}

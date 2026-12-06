package com.example.feature.prayer.presentation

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerSettingsBottomSheet(
    onDismiss: () -> Unit,
    onUpdateMethod: (String) -> Unit,
    onUpdateMadhab: (String) -> Unit,
    onUpdateLocationMode: (Boolean) -> Unit,
    onUpdateSound: (String) -> Unit,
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
                    text = "إعدادات الصلاة",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = IhsanTheme.colors.accentContent,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                val methodLabel = prayerMethodChoices.firstOrNull { it.first.name == method }?.second ?: method
                val madhabLabel = if (madhab == "HANAFI") "حنفي" else "شافعي، مالكي، حنبلي"
                val placeLabel = if (autoLocation) "موقع تلقائي" else "موقع يدوي: ${cityName.ifBlank { "غير محدد" }}"
                Text(
                    text = "المستخدم الآن: $methodLabel • $madhabLabel • $placeLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "هذه طريقة حساب، وليست مطابقة تلقائية لموعد مسجدك المحلي. التنبيه لا يُشغَّل إذا وصل بعد 15 دقيقة من الموعد المحسوب.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                )

                // Battery Optimization Card
                if (!state.ready) {
                    if (state.error != null) com.example.designsystem.component.IhsanErrorState(
                        title="تعذر قراءة الإعدادات",message=state.error,onRetry={retry++})
                    else com.example.designsystem.component.IhsanLoadingState()
                    return@Column
                }
                if (!isIgnoringOptimizations) {
                    BatteryOptimizationCard(onAction = {
                        BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                    })
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Sound Settings
                SettingsSectionTitle("صوت التنبيه")
                val sounds = listOf(
                    "DEFAULT_ATHAN" to "أذان افتراضي",
                    "SHORT_TONE" to "نغمة قصيرة",
                    "SILENT" to "صامت / اهتزاز فقط"
                )
                sounds.forEach { (key, label) ->
                    SelectableItem(
                        label = label,
                        isSelected = soundType == key,
                        onClick = { onUpdateSound(key) }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Calculation Method
                SettingsSectionTitle("طريقة الحساب")
                val methods = prayerMethodChoices
                
                methods.forEach { (key, label) ->
                    SelectableItem(
                        label = label,
                        isSelected = method == key.name,
                        onClick = { onUpdateMethod(key.name) }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Madhab
                SettingsSectionTitle("المذهب")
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
                            onValueChange = { onUpdateLocationMode(it) }
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("استخدام الموقع التلقائي (GPS)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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
                                Text("المدينة المختارة", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(cityName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                IhsanButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ وإغلاق", fontWeight = FontWeight.Bold)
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
                    "تحسين دقة التنبيهات",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "لضمان وصول تنبيهات الصلاة بدقة، يُفضّل السماح للتطبيق بالعمل في الخلفية وعدم تقييده بتحسين البطارية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onAction,
                modifier = Modifier.align(Alignment.End)
            , colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                Text("فتح الإعدادات", fontWeight = FontWeight.Bold)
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

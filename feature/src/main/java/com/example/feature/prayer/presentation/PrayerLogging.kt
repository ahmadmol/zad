package com.example.feature.prayer.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanMessages
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.prayer.domain.model.ManualPrayerDaySummary
import com.example.feature.prayer.domain.model.ManualPrayerStatus
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.prayer.domain.repository.ManualPrayerLogRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

internal fun ManualPrayerStatus?.isPrayed(): Boolean =
    this == ManualPrayerStatus.PERFORMED || this == ManualPrayerStatus.LATE

/** One tap records a prayer, one tap takes it back, and every change can be undone from the message. */
internal class PrayerLogActions(
    private val repository: ManualPrayerLogRepository,
    private val messages: IhsanMessages,
    private val scope: CoroutineScope
) {
    fun toggle(date: LocalDate, prayer: PrayerName, current: ManualPrayerStatus?) {
        val target = if (current.isPrayed()) null else ManualPrayerStatus.PERFORMED
        save(date, prayer, target) {
            messages.show(
                if (target == null) "أُلغي تسجيل صلاة ${prayer.arabic}" else "سُجّلت صلاة ${prayer.arabic}",
                actionLabel = "تراجع"
            ) { save(date, prayer, current) {} }
        }
    }

    private fun save(date: LocalDate, prayer: PrayerName, status: ManualPrayerStatus?, onSaved: () -> Unit) {
        scope.launch {
            try {
                // The user already tapped: leaving the screen must not drop the entry.
                withContext(NonCancellable) {
                    if (status == null) repository.clear(date, prayer) else repository.log(date, prayer, status)
                }
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messages.show("تعذر حفظ التسجيل. حاول مرة أخرى.")
            }
        }
    }
}

@Composable
internal fun rememberPrayerLogActions(messages: IhsanMessages): PrayerLogActions {
    val repository: ManualPrayerLogRepository = koinInject()
    val scope = rememberCoroutineScope()
    return remember(repository, messages, scope) { PrayerLogActions(repository, messages, scope) }
}

internal fun ManualPrayerDaySummary?.statusOf(prayer: PrayerName): ManualPrayerStatus? = this?.logs?.get(prayer)

/** The circle next to a prayer. Tapping it says "I prayed this"; before its time it cannot be tapped. */
@Composable
internal fun PrayerLogCircle(
    prayerName: String,
    logged: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = logged, enabled = enabled, role = Role.Checkbox) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .semantics {
                contentDescription = "تسجيل صلاة $prayerName"
                stateDescription = when {
                    logged -> "سُجّلت"
                    enabled -> "لم تُسجّل"
                    else -> "لم يحن وقتها"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            Modifier.size(28.dp),
            shape = CircleShape,
            color = if (logged) colors.brand else Color.Transparent,
            contentColor = colors.onBrand,
            border = when {
                logged -> null
                enabled -> BorderStroke(2.dp, colors.accentContent)
                else -> BorderStroke(1.5.dp, colors.textDisabled)
            }
        ) {
            if (logged) Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(com.example.designsystem.R.drawable.ihsan_icon_check), null, Modifier.size(18.dp))
            }
        }
    }
}

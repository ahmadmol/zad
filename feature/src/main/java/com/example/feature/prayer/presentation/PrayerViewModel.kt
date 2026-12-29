package com.example.feature.prayer.presentation

import kotlinx.coroutines.flow.first
import com.example.feature.prayer.domain.model.TrackablePrayers
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.prayer.domain.model.PrayerAlertMode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.core.util.HijriDateFormatter
import com.example.feature.prayer.PrayerTime
import com.example.feature.prayer.data.calculator.AdhanPrayerCalculator
import com.example.feature.prayer.domain.calculator.RegionalPrayerMethod
import com.example.feature.prayer.domain.facade.PrayerTimesFacade
import com.example.feature.prayer.domain.model.CityProvider
import com.example.feature.prayer.domain.model.PrayerCalculationMethod
import com.example.feature.prayer.domain.model.PrayerCalculationSettings
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.prayer.domain.model.PrayerLocationUnavailableReason
import com.example.feature.prayer.domain.model.PrayerMadhhab
import com.example.feature.prayer.domain.model.PrayerReconciliationReason
import com.example.feature.prayer.domain.repository.PrayerSettingsRepository
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerViewModel(
    private val facade: PrayerTimesFacade,
    private val settingsRepository: PrayerSettingsRepository? = null,
    private val observeDay: com.example.feature.prayer.domain.usecase.ObservePrayerDayUseCase? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrayerUiState())
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    private val dateFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale.forLanguageTag("ar"))
    private var observation: kotlinx.coroutines.Job? = null

    /**
     * Serializes writes instead of dropping them: a setting changed during a slow location refresh
     * must still be saved. An identical action already queued or running is a double tap and is ignored.
     * Declared before `init`: init launches on Main.immediate, which runs before later initializers.
     */
    private val actionMutex = kotlinx.coroutines.sync.Mutex()
    private var pendingActions = 0
    private val inFlightKeys = mutableSetOf<Any>()

    init {
        observePrayerState()
        perform {
            facade.refreshLocation()
            facade.reconcileSchedule(PrayerReconciliationReason.ApplicationStart)
        }
    }

    private fun observePrayerState() {
        observation?.cancel()
        _uiState.update { it.copy(isLoading = true, error = null) }
        observation = viewModelScope.launch {
            val settingsFlow = settingsRepository?.observeSettings()
                ?: MutableStateFlow(PrayerCalculationSettings())

            combine(
                facade.prayerDay,
                facade.nextPrayer,
                facade.locationState,
                settingsFlow,
                facade.systemStatus
            ) { day, next, location, settings, system ->
                UiBundle(day, next, location, settings, system)
            }.catch { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                _uiState.update { it.copy(isLoading = false, error = "تعذر قراءة إعدادات الصلاة؛ أعد المحاولة دون مسح البيانات") }
            }.collect { bundle ->
                val day = bundle.day
                val next = bundle.next
                val location = bundle.location
                val settings = bundle.settings

                val now = System.currentTimeMillis()
                val zone = day?.let { java.time.ZoneId.of(it.timeZoneId) } ?: java.time.ZoneId.systemDefault()
                val prayerDate = day?.let { java.time.LocalDate.ofEpochDay(it.dateEpochDay) }
                val active = day?.instants?.filter { it.epochMillis <= now }?.maxByOrNull { it.epochMillis }
                    ?.takeIf { it.name.isNotifiable }
                val times = day?.instants?.map { it.toRow(zone, now, isActive = it == active) }.orEmpty()
                if (_uiState.value.prayerDate.let { it != null && it != prayerDate }) showDay(0)

                val countdown = next?.let { n ->
                    val diff = n.remainingMillis + 999L
                    val h = diff / (1000 * 60 * 60)
                    val m = (diff / (1000 * 60)) % 60
                    val s = (diff / 1000) % 60
                    String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
                } ?: "—"

                dateFormat.timeZone = java.util.TimeZone.getTimeZone(
                    day?.timeZoneId ?: java.time.ZoneId.systemDefault().id
                )
                _uiState.update {
                    it.copy(
                        prayerTimes = times,
                        selectedPrayer = it.selectedPrayer?.let { selected -> times.find { row -> row.timestamp == selected.timestamp } },
                        prayerDate = prayerDate,
                        nextPrayerName = next?.name?.arabic.orEmpty(),
                        nextPrayerTime = next?.let { upcoming ->
                            val date = java.time.Instant.ofEpochMilli(upcoming.epochMillis).atZone(zone).toLocalDate()
                            val prefix = if (prayerDate != null && date > prayerDate) "غدًا " else ""
                            prefix + PrayerTimeFormatter.format(upcoming.epochMillis, zone, Locale.forLanguageTag("ar"))
                        }.orEmpty(),
                        nextPrayerEpochMillis = next?.epochMillis,
                        nextPrayerCountdown = countdown,
                        locationName = locationLabel(location),
                        locationSourceLabel = locationSourceLabel(location),
                        currentDate = dateFormat.format(Date()),
                        hijriDate = HijriDateFormatter.nowFormatted(),
                        isLoading = location is PrayerLocationState.Loading,
                        locationUnavailable = location is PrayerLocationState.Unavailable,
                        locationUnavailableMessage = (location as? PrayerLocationState.Unavailable)
                            ?.let { unavailableMessage(it.reason) },
                        calculationMethodName = methodLabel(settings.method, location),
                        madhhabName = madhhabLabel(settings.madhhab),
                        showAleppoPreset = location is PrayerLocationState.Available &&
                            CityProvider.isNearAleppo(location.location.latitude, location.location.longitude) &&
                            (settings.madhhab != PrayerMadhhab.SHAFI ||
                                settings.method !in listOf(PrayerCalculationMethod.AUTO, PrayerCalculationMethod.UMM_AL_QURA)),
                        silentPrayers = if (!settings.notificationsEnabled) TrackablePrayers.all.toSet()
                            else TrackablePrayers.all.filter(settings.notificationModes::isMuted).toSet(),
                        prePrayerReminderMinutes = settings.prePrayerNotificationMinutes,
                        adhanEnabled = settings.notificationsEnabled,
                        scheduleWarning = bundle.system.lastFailureSummary
                    )
                }
            }
        }

    }

    private fun com.example.feature.prayer.domain.model.PrayerInstant.toRow(
        zone: java.time.ZoneId, now: Long, isActive: Boolean = false
    ) = PrayerTime(
        nameAr = name.arabic,
        nameEn = name.english,
        time = PrayerTimeFormatter.format(epochMillis, zone, Locale.forLanguageTag("ar")),
        timestamp = epochMillis,
        isPast = now > epochMillis && !isActive,
        isActive = isActive
    )

    private var browsing: kotlinx.coroutines.Job? = null

    private fun showDay(requested: Int) {
        val today = _uiState.value.prayerDate
        val observe = observeDay
        val offset = if (today == null || observe == null) 0 else requested.coerceIn(-MAX_DAY_OFFSET, MAX_DAY_OFFSET)
        browsing?.cancel()
        if (offset == 0 || today == null || observe == null) {
            _uiState.update { it.copy(dayOffset = 0, browsedTimes = emptyList()) }
            return
        }
        browsing = viewModelScope.launch {
            observe(today.plusDays(offset.toLong())).catch { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                _uiState.update { it.copy(dayOffset = 0, browsedTimes = emptyList(), error = "تعذر حساب مواقيت هذا اليوم") }
            }.collect { day ->
                val zone = day?.let { java.time.ZoneId.of(it.timeZoneId) } ?: return@collect
                // Date and times change together, so the header never names one day above another day's times.
                _uiState.update { state ->
                    state.copy(dayOffset = offset, browsedTimes = day.instants.map { it.toRow(zone, System.currentTimeMillis()) })
                }
            }
        }
    }

    private suspend fun toggleBell(prayer: PrayerName) {
        val repository = settingsRepository ?: return
        val settings = repository.observeSettings().first()
        // With the master switch off every bell reads as off, so turning one on turns on only that one.
        val current = if (settings.notificationsEnabled) settings.notificationModes
            else TrackablePrayers.all.fold(settings.notificationModes) { modes, name -> modes.with(name, PrayerAlertMode.MUTED) }
        val modes = current.with(prayer, if (current.isMuted(prayer)) PrayerAlertMode.ADHAN else PrayerAlertMode.MUTED)
        val keepsAnyAlert = TrackablePrayers.all.any { !modes.isMuted(it) } ||
            (settings.notificationsEnabled && (settings.prePrayerNotificationMinutes > 0 || settings.iqamahNotificationMinutes > 0))
        repository.updateNotificationModes(modes, enabled = keepsAnyAlert)
        facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
    }

    private fun perform(key: Any? = null, action: suspend () -> Unit) {
        if (key != null && !inFlightKeys.add(key)) return
        pendingActions++
        _uiState.update { it.copy(isUpdating = true, error = null) }
        viewModelScope.launch {
            try { actionMutex.withLock { action() } }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (error: Exception) {
                runCatching { android.util.Log.w("PrayerViewModel", "prayer_action_failed", error) }
                _uiState.update { it.copy(isLoading = false, error = "تعذر تحديث الصلاة أو حفظ إعدادها؛ أعد المحاولة") }
            } finally {
                if (key != null) inFlightKeys.remove(key)
                pendingActions--
                if (pendingActions == 0) _uiState.update { it.copy(isUpdating = false) }
            }
        }
    }

    fun onAction(action: PrayerAction) {
        when (action) {
            PrayerAction.OnRefresh -> {
                if (_uiState.value.isUpdating) return
                observePrayerState()
                perform(action) {
                    facade.refreshLocation()
                    facade.reconcileSchedule(PrayerReconciliationReason.ManualRetry)
                }
            }
            is PrayerAction.OnShowDay -> showDay(action.offset)
            is PrayerAction.OnToggleBell -> perform(action) { toggleBell(action.prayer) }
            is PrayerAction.OnSelectPrayer -> {
                _uiState.update { it.copy(selectedPrayer = action.prayer) }
            }
            is PrayerAction.OnToggleSettingsSheet -> {
                _uiState.update { it.copy(showSettingsBottomSheet = action.show) }
            }
            is PrayerAction.OnToggleCalendarSheet -> {
                _uiState.update { it.copy(showCalendarBottomSheet = action.show) }
            }
            PrayerAction.OnApplyAleppoPreset -> perform(action) {
                if (!_uiState.value.showAleppoPreset) return@perform
                settingsRepository?.updateCalculationPreferences(PrayerCalculationMethod.AUTO, PrayerMadhhab.SHAFI)
                facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
            }
            is PrayerAction.OnUpdateCalculationMethod -> {
                perform(action) {
                    val methodEnum = AdhanPrayerCalculator.parseMethod(action.methodStr)
                    settingsRepository?.updateCalculationMethod(methodEnum)
                    facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
                }
            }
            is PrayerAction.OnUpdateMadhhab -> perform(action) {
                val madhhab = runCatching { PrayerMadhhab.valueOf(action.madhhab) }
                    .getOrDefault(PrayerMadhhab.SHAFI)
                settingsRepository?.updateMadhhab(madhhab)
                facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
            }
            is PrayerAction.OnUpdateLocationMode -> perform(action) {
                settingsRepository?.updateUseAutoLocation(action.enabled)
                facade.refreshLocation()
                facade.reconcileSchedule(PrayerReconciliationReason.LocationChanged)
            }
            is PrayerAction.OnUpdateManualLocation -> perform(action) {
                settingsRepository?.updateManualLocation(action.city, action.latitude, action.longitude)
                facade.refreshLocation()
                facade.reconcileSchedule(PrayerReconciliationReason.LocationChanged)
            }
            is PrayerAction.OnUpdateSound -> perform(action) {
                settingsRepository?.updateNotificationSoundType(action.soundType)
                facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
            }
            is PrayerAction.OnUpdatePrePrayerMinutes -> {
                perform(action) {
                    settingsRepository?.updatePrePrayerMinutes(action.minutes)
                    facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
                }
            }
            is PrayerAction.OnUpdateIqamahMinutes -> perform(action) {
                settingsRepository?.updateIqamahMinutes(action.minutes)
                facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
            }
            is PrayerAction.OnToggleAdhan -> {
                perform(action) {
                    settingsRepository?.updateNotificationsEnabled(action.enabled)
                    facade.reconcileSchedule(PrayerReconciliationReason.SettingsChanged)
                }
            }
        }
    }

    private fun methodLabel(method: PrayerCalculationMethod, location: PrayerLocationState): String {
        if (method != PrayerCalculationMethod.AUTO) return methodLabel(method)
        val available = location as? PrayerLocationState.Available ?: return "تلقائي حسب المنطقة"
        val resolved = RegionalPrayerMethod.recommend(
            available.location.latitude, available.location.longitude
        )
        return "تلقائي: ${methodLabel(resolved)}"
    }

    private fun methodLabel(method: PrayerCalculationMethod): String = when (method) {
        PrayerCalculationMethod.AUTO -> "تلقائي حسب المنطقة"
        PrayerCalculationMethod.TURKEY -> "رئاسة الشؤون الدينية (تركيا)"
        PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE -> "رابطة العالم الإسلامي"
        PrayerCalculationMethod.EGYPTIAN -> "الهيئة المصرية العامة للمساحة"
        PrayerCalculationMethod.KARACHI -> "جامعة العلوم الإسلامية بكراتشي"
        PrayerCalculationMethod.UMM_AL_QURA -> "أم القرى (مكة)"
        PrayerCalculationMethod.DUBAI -> "دبي"
        PrayerCalculationMethod.MOON_SIGHTING_COMMITTEE -> "لجنة رؤية الهلال"
        PrayerCalculationMethod.NORTH_AMERICA -> "ISNA (أمريكا الشمالية)"
        PrayerCalculationMethod.KUWAIT -> "الكويت"
        PrayerCalculationMethod.QATAR -> "قطر"
        PrayerCalculationMethod.SINGAPORE -> "سنغافورة"
        PrayerCalculationMethod.OTHER -> "طريقة أخرى"
    }

    private fun madhhabLabel(madhhab: com.example.feature.prayer.domain.model.PrayerMadhhab): String = when (madhhab) {
        com.example.feature.prayer.domain.model.PrayerMadhhab.SHAFI -> "شافعي، مالكي، حنبلي"
        com.example.feature.prayer.domain.model.PrayerMadhhab.HANAFI -> "حنفي"
    }

    private fun locationLabel(state: PrayerLocationState): String = when (state) {
        is PrayerLocationState.Available -> state.location.displayName
        is PrayerLocationState.Unavailable -> "الموقع غير متاح"
        PrayerLocationState.Loading -> "جاري تحديد الموقع..."
    }

    private fun locationSourceLabel(state: PrayerLocationState): String? = when (state) {
        is PrayerLocationState.Available -> when (state.source) {
            PrayerLocationSource.Device -> "المصدر: الجهاز"
            PrayerLocationSource.Saved -> "المصدر: موقع محفوظ"
            PrayerLocationSource.Manual -> "المصدر: يدوي"
        }
        else -> null
    }

    private fun unavailableMessage(reason: PrayerLocationUnavailableReason): String = when (reason) {
        PrayerLocationUnavailableReason.PERMISSION_DENIED -> "يلزم إذن الموقع لحساب المواقيت"
        PrayerLocationUnavailableReason.PROVIDER_DISABLED -> "خدمة الموقع متوقفة"
        PrayerLocationUnavailableReason.TIMEOUT -> "تعذر الحصول على الموقع، حاول مرة أخرى"
        PrayerLocationUnavailableReason.STALE_LOCATION -> "موقع الجهاز أقدم من 30 دقيقة وتعذر تحديثه. لن يُعرض كموقع حالي؛ أعد المحاولة أو اختر مدينة."
        PrayerLocationUnavailableReason.NO_SAVED_LOCATION -> "لا يوجد موقع محفوظ. حدّث الموقع أو اختر مدينة يدوياً"
        PrayerLocationUnavailableReason.UNKNOWN -> "تعذر تحديد الموقع"
    }

    private companion object {
        const val MAX_DAY_OFFSET = 7
    }

    private data class UiBundle(
        val day: com.example.feature.prayer.domain.model.PrayerDay?,
        val next: com.example.feature.prayer.domain.model.NextPrayer?,
        val location: PrayerLocationState,
        val settings: PrayerCalculationSettings,
        val system: com.example.feature.prayer.domain.model.PrayerSystemStatus
    )
}


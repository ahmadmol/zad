package com.example.feature.qibla.presentation

import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.prayer.domain.model.PrayerLocationUnavailableReason
import com.example.feature.prayer.domain.repository.PrayerLocationRepository
import com.example.feature.qibla.util.QiblaManager
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@androidx.compose.runtime.Immutable
data class QiblaUiState(
    val compassRotation: Float = 0f,
    val qiblaAngle: Float = 0f,
    val hasCalculatedBearing: Boolean = false,
    val locationName: String = "",
    val cityAndCountry: String = "",
    val isLoading: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val error: String? = null,
    val calibrationMessage: String? = null,
    val sensorAccuracy: Int? = null,
    val hasCompassSensors: Boolean = true,
    val hasFreshHeading: Boolean = false,
    val locationUnavailable: Boolean = false,
    val isAligned: Boolean = false,
    /** The heading is usable, but the sensor or the location is not good enough to confirm the qibla. */
    val isApproximate: Boolean = false,
    val isFieldDisturbed: Boolean = false
)

/** Qibla consumes Prayer's canonical saved/manual/device location source. */
class QiblaViewModel(
    private val qiblaManager: QiblaManager,
    private val locationRepository: PrayerLocationRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(QiblaUiState(hasCompassSensors = qiblaManager.hasCompassSensors))
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()
    internal var elapsedMillis: () -> Long = { System.nanoTime() / 1_000_000L }
    private var centeredSince: Long? = null
    private var lastSample: Long? = null

    private fun resetHeading() {
        centeredSince = null
        lastSample = null
        _uiState.update { it.copy(isAligned = false, hasFreshHeading = false, isApproximate = false) }
    }

    private fun reliable(accuracy: Int?) = accuracy == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM ||
        accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH

    private var compassJob: kotlinx.coroutines.Job? = null
    private var accuracyJob: kotlinx.coroutines.Job? = null
    private var locationJob: kotlinx.coroutines.Job? = null
    private var refreshJob: kotlinx.coroutines.Job? = null

    init {
        observeLocation()
    }

    fun setCompassActive(active: Boolean) {
        if (active) {
            if (compassJob?.isActive != true) {
                _uiState.update { it.copy(hasCompassSensors = qiblaManager.hasCompassSensors) }
                compassJob = observeCompass()
            }
            if (accuracyJob?.isActive != true) accuracyJob = observeSensorAccuracy()
        } else {
            compassJob?.cancel(); accuracyJob?.cancel()
            resetHeading()
            _uiState.update { it.copy(sensorAccuracy = null, calibrationMessage = null, isFieldDisturbed = false) }
        }
    }

    private fun observeCompass() = viewModelScope.launch {
        qiblaManager.getRotationFlow().catch { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            resetHeading()
            _uiState.update { it.copy(hasCompassSensors = false, error = "تعذر قراءة مستشعر الاتجاه، أعد فتح الشاشة للمحاولة") }
        }.collectLatest { rotation ->
            val state = _uiState.value
            val disturbed = qiblaManager.isFieldDisturbed
            if (state.isFieldDisturbed != disturbed) _uiState.update { it.copy(isFieldDisturbed = disturbed) }
            if (!rotation.isFinite() || !state.hasCompassSensors || !state.hasCalculatedBearing || disturbed) {
                resetHeading()
                return@collectLatest
            }
            // Many phones keep reporting weak accuracy although the reading is sound. Show such a heading
            // as approximate instead of hiding the compass, and never confirm the qibla from it.
            if (state.locationUnavailable || !reliable(state.sensorAccuracy)) {
                centeredSince = null
                lastSample = null
                _uiState.update { it.copy(compassRotation = rotation, hasFreshHeading = true, isAligned = false, isApproximate = true) }
                delay(1_000L)
                resetHeading()
                return@collectLatest
            }
            val now = elapsedMillis()
            val continuous = lastSample?.let { now - it in 0L..750L } == true
            lastSample = now
            val difference = abs((rotation - state.qiblaAngle + 540f) % 360f - 180f)
            if (!continuous || difference > QIBLA_ENTER_DEGREES) centeredSince = null
            if (difference <= QIBLA_ENTER_DEGREES && centeredSince == null) centeredSince = now
            val aligned = if (continuous && state.isAligned) difference <= QIBLA_EXIT_DEGREES
                else centeredSince?.let { now - it >= 1_500L } == true
            _uiState.update { it.copy(compassRotation = rotation, hasFreshHeading = true, isAligned = aligned, isApproximate = false) }
            // A new sample cancels this timeout. A stalled sensor clears the arrow and haptic lock.
            delay(1_000L)
            resetHeading()
        }
    }

    private fun observeSensorAccuracy() = viewModelScope.launch {
        qiblaManager.getAccuracyFlow().catch { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            resetHeading()
            _uiState.update { it.copy(sensorAccuracy=null,calibrationMessage="تعذر قراءة دقة المستشعر") }
        }.collect { accuracy ->
            if (!reliable(accuracy)) {
                centeredSince = null
                _uiState.update { it.copy(isAligned = false) }
            }
            val message = if (reliable(accuracy)) null else "حرّك الهاتف على شكل رقم 8 لمعايرة البوصلة"
            _uiState.update { it.copy(calibrationMessage = message, sensorAccuracy = accuracy) }
        }
    }

    private fun observeLocation() {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
        locationRepository.observeLocation().catch { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            resetHeading()
            _uiState.update { it.copy(isLoading=false,locationUnavailable=true,error="تعذر قراءة الموقع المحفوظ؛ أعد المحاولة دون مسح البيانات") }
        }.collect { state ->
            when (state) {
                PrayerLocationState.Loading -> {
                    resetHeading()
                    _uiState.update { it.copy(isLoading = true) }
                }
                is PrayerLocationState.Available -> applyLocation(state.location, state.source)
                is PrayerLocationState.Unavailable -> {
                    resetHeading()
                    _uiState.update {
                        it.copy(isLoading = false, locationUnavailable = true,
                            error = if (it.hasCalculatedBearing) null else unavailableMessage(state.reason))
                    }
                }
            }
        }
        }
    }

    fun updateLocationAndCalculateQibla() {
        if (refreshJob?.isActive == true) return
        if (locationJob?.isActive != true) observeLocation()
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = !it.hasCalculatedBearing, error = null) }
            try {
            locationRepository.refreshLocation()
                .onSuccess { location ->
                    // Refresh may return the selected manual city without requesting GPS.
                    // Keep the canonical source instead of presenting that city as a device fix.
                    val canonical = locationRepository.observeLocation().first()
                    val source = (canonical as? PrayerLocationState.Available)
                        ?.takeIf { it.location == location }?.source ?: PrayerLocationSource.Device
                    applyLocation(location, source)
                }
                .onFailure { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    if (!_uiState.value.hasCalculatedBearing) {
                        _uiState.update {
                            it.copy(isLoading = false, error = "تعذر تحديث الموقع. تحقق من الإذن وخدمة الموقع أو استخدم موقعًا محفوظًا.")
                        }
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) {
                _uiState.update { it.copy(isLoading=false,error="تعذر تحديث الموقع؛ أعد المحاولة. يبقى الاتجاه السابق إن توفر.") }
            }
        }
    }

    private fun applyLocation(location: PrayerLocation, source: PrayerLocationSource) {
        resetHeading()
        qiblaManager.updateDeclinationFromLocation(location.latitude, location.longitude)
        val angle = QiblaManager.calculateQiblaDirection(location.latitude, location.longitude)
        val sourceLabel = when (source) {
            PrayerLocationSource.Device -> "الموقع الحالي"
            PrayerLocationSource.Saved -> "موقع محفوظ"
            PrayerLocationSource.Manual -> "موقع يدوي"
        }
        _uiState.update {
            it.copy(
                qiblaAngle = angle,
                hasCalculatedBearing = true,
                locationUnavailable = false,
                locationName = location.displayName,
                cityAndCountry = sourceLabel,
                isLoading = false,
                error = null
            )
        }
    }

    private fun unavailableMessage(reason: PrayerLocationUnavailableReason) = when (reason) {
        PrayerLocationUnavailableReason.PERMISSION_DENIED -> "يلزم إذن الموقع عند عدم وجود موقع محفوظ أو يدوي"
        PrayerLocationUnavailableReason.PROVIDER_DISABLED -> "خدمة الموقع متوقفة"
        PrayerLocationUnavailableReason.TIMEOUT -> "تعذر الحصول على موقع جديد"
        PrayerLocationUnavailableReason.STALE_LOCATION -> "موقع الجهاز قديم وتعذر تحديثه. لن يُستخدم كموقع حالي."
        PrayerLocationUnavailableReason.NO_SAVED_LOCATION -> "لا يوجد موقع محفوظ. اسمح بالموقع أو اختر مدينة من إعدادات الصلاة."
        PrayerLocationUnavailableReason.UNKNOWN -> "تعذر تحديد الموقع"
    }
}

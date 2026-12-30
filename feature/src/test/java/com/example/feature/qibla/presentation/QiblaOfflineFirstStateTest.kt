package com.example.feature.qibla.presentation

import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.prayer.domain.model.PrayerLocationUnavailableReason
import com.example.feature.prayer.domain.repository.PrayerLocationRepository
import com.example.feature.qibla.util.QiblaManager
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import android.hardware.SensorManager
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QiblaOfflineFirstStateTest {

    @Test
    fun `saved location makes the first bearing immediately usable`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val state = harness.viewModel.uiState.value

        assertEquals(169.3f, state.qiblaAngle, 1.0f)
        assertFalse(state.isLoading)
        assertEquals("حلب", state.locationName)
        assertEquals("موقع محفوظ", state.cityAndCountry)
        assertNull(state.error)
    }

    @Test
    fun `manual location uses the canonical manual source label`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Manual)
    ) { harness ->
        val state = harness.viewModel.uiState.value

        assertEquals("حلب", state.locationName)
        assertEquals("موقع يدوي", state.cityAndCountry)
        assertFalse(state.isLoading)
    }

    @Test
    fun `refreshing a manual location must not relabel it as a device fix`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Manual)
    ) { harness ->
        harness.repository.refreshResult = Result.success(ALEPPO)
        harness.viewModel.updateLocationAndCalculateQibla()
        runCurrent()
        assertEquals("موقع يدوي", harness.viewModel.uiState.value.cityAndCountry)
        assertEquals("حلب", harness.viewModel.uiState.value.locationName)
    }

    @Test
    fun `initial unavailable location produces a location-specific error`() = qiblaTest(
        PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.NO_SAVED_LOCATION)
    ) { harness ->
        val state = harness.viewModel.uiState.value

        assertEquals(0f, state.qiblaAngle)
        assertFalse(state.isLoading)
        assertTrue(state.error.orEmpty().contains("موقع"))
        assertFalse(state.error.orEmpty().contains("الإنترنت"))
    }

    @Test
    fun `later location failure cannot remove an existing usable bearing`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val bearing = harness.viewModel.uiState.value.qiblaAngle
        harness.viewModel.setCompassActive(true)
        runCurrent()

        harness.repository.locations.value =
            PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.TIMEOUT)
        runCurrent()

        val state = harness.viewModel.uiState.value
        assertEquals(bearing, state.qiblaAngle)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `refresh success replaces the unavailable state with device location`() = qiblaTest(
        PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.TIMEOUT)
    ) { harness ->
        harness.repository.refreshResult = Result.success(ALEPPO)

        harness.viewModel.updateLocationAndCalculateQibla()
        runCurrent()

        val state = harness.viewModel.uiState.value
        assertEquals(169.3f, state.qiblaAngle, 1.0f)
        assertEquals("الموقع الحالي", state.cityAndCountry)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `refresh failure without cached bearing clears loading and reports location error`() = qiblaTest(
        PrayerLocationState.Loading
    ) { harness ->
        harness.repository.refreshResult = Result.failure(IllegalStateException("provider off"))

        harness.viewModel.updateLocationAndCalculateQibla()
        runCurrent()

        val state = harness.viewModel.uiState.value
        assertEquals(0f, state.qiblaAngle)
        assertFalse(state.isLoading)
        assertTrue(state.error.orEmpty().contains("الموقع"))
    }

    @Test
    fun `alignment uses enter and exit hysteresis around the current bearing`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val bearing = harness.viewModel.uiState.value.qiblaAngle
        harness.viewModel.setCompassActive(true)
        runCurrent()

        harness.rotations.emit(bearing)
        runCurrent()
        assertFalse(harness.viewModel.uiState.value.isAligned)
        harness.accuracy.value = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
        runCurrent()
        repeat(3) {
            harness.rotations.emit(bearing + 2f)
            runCurrent()
            assertFalse(harness.viewModel.uiState.value.isAligned)
            advanceTimeBy(500)
        }
        harness.rotations.emit(bearing + 2f)
        runCurrent()
        assertTrue(harness.viewModel.uiState.value.isAligned)
        harness.rotations.emit(bearing + 6f)
        runCurrent()
        assertTrue(harness.viewModel.uiState.value.isAligned)

        harness.rotations.emit(bearing + 8f)
        runCurrent()
        assertFalse(harness.viewModel.uiState.value.isAligned)
        harness.viewModel.setCompassActive(false)
        harness.rotations.emit(bearing)
        runCurrent()
        assertFalse(harness.viewModel.uiState.value.isAligned)
    }

    @Test
    fun `low accuracy, stalled samples and unavailable location revoke confirmation`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val vm = harness.viewModel
        vm.setCompassActive(true)
        runCurrent()
        suspend fun align() {
            harness.accuracy.value = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
            runCurrent()
            repeat(4) {
                harness.rotations.emit(vm.uiState.value.qiblaAngle)
                runCurrent()
                advanceTimeBy(500)
            }
            assertTrue(vm.uiState.value.isAligned)
        }
        align()
        harness.accuracy.value = SensorManager.SENSOR_STATUS_ACCURACY_LOW
        runCurrent()
        assertFalse(vm.uiState.value.isAligned)
        harness.rotations.emit(vm.uiState.value.qiblaAngle)
        runCurrent()
        assertFalse(vm.uiState.value.isAligned)
        assertTrue(vm.uiState.value.isApproximate)
        align()
        advanceTimeBy(1001)
        runCurrent()
        assertFalse(vm.uiState.value.isAligned)
        align()
        harness.repository.locations.value = PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.STALE_LOCATION)
        runCurrent()
        assertFalse(vm.uiState.value.isAligned)
        assertTrue(vm.uiState.value.hasCalculatedBearing)
        vm.setCompassActive(false)
    }

    @Test
    fun `weak accuracy still shows a moving compass but never confirms the qibla`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val vm = harness.viewModel
        vm.setCompassActive(true)
        runCurrent()
        harness.rotations.emit(40f)
        runCurrent()
        assertTrue(vm.uiState.value.hasFreshHeading)
        assertEquals(40f, vm.uiState.value.compassRotation)
        repeat(6) {
            harness.rotations.emit(vm.uiState.value.qiblaAngle)
            runCurrent()
            assertTrue(vm.uiState.value.hasFreshHeading)
            assertTrue(vm.uiState.value.isApproximate)
            assertFalse(vm.uiState.value.isAligned)
            advanceTimeBy(500)
        }
        advanceTimeBy(1001)
        runCurrent()
        assertFalse("A stalled sensor must clear the compass", vm.uiState.value.hasFreshHeading)
        vm.setCompassActive(false)
    }

    @Test
    fun `the compass keeps working from the last known location`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val vm = harness.viewModel
        vm.setCompassActive(true)
        harness.accuracy.value = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        harness.repository.locations.value = PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.TIMEOUT)
        runCurrent()
        harness.rotations.emit(90f)
        runCurrent()
        assertTrue(vm.uiState.value.hasFreshHeading)
        assertTrue(vm.uiState.value.isApproximate)
        assertFalse(vm.uiState.value.isAligned)
        vm.setCompassActive(false)
    }

    @Test
    fun `a disturbed magnetic field hides the compass even when accuracy is high`() = qiblaTest(
        PrayerLocationState.Available(ALEPPO, PrayerLocationSource.Saved)
    ) { harness ->
        val vm = harness.viewModel
        every { harness.manager.isFieldDisturbed } returns true
        vm.setCompassActive(true)
        harness.accuracy.value = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        runCurrent()
        harness.rotations.emit(90f)
        runCurrent()
        assertFalse(vm.uiState.value.hasFreshHeading)
        assertTrue(vm.uiState.value.isFieldDisturbed)
        every { harness.manager.isFieldDisturbed } returns false
        harness.rotations.emit(91f)
        runCurrent()
        assertTrue(vm.uiState.value.hasFreshHeading)
        assertFalse(vm.uiState.value.isFieldDisturbed)
        vm.setCompassActive(false)
    }

    @Test
    fun `field strength separates a normal reading from a magnet or an uncalibrated sensor`() {
        // A real reading from a phone that reports weak accuracy, then strong bias, then almost no field.
        assertFalse(QiblaManager.isMagneticFieldDisturbed(floatArrayOf(14.85f, -32.79f, -21.23f), 46.5f))
        assertTrue(QiblaManager.isMagneticFieldDisturbed(floatArrayOf(219f, -68f, -1f), 46.5f))
        assertTrue(QiblaManager.isMagneticFieldDisturbed(floatArrayOf(5f, 5f, 5f), 46.5f))
        assertFalse("Unknown location cannot judge the field", QiblaManager.isMagneticFieldDisturbed(floatArrayOf(219f, 0f, 0f), 0f))
    }

    @Test
    fun `approximate guidance never claims an exact qibla`() {
        assertEquals("القبلة أمامك تقريبًا", qiblaGuidance(3f, aligned = false, approximate = true).title)
        assertEquals("استدر يمينًا ٤٠°", qiblaGuidance(40f, aligned = false, approximate = true).title)
        assertEquals("ثبّت الهاتف قليلًا", qiblaGuidance(3f, aligned = false).title)
    }

    @Test
    fun `bearing calculation remains unchanged for Aleppo`() {
        assertEquals(169.3f, QiblaManager.calculateQiblaDirection(36.2021, 37.1343), 1.0f)
    }

    private fun qiblaTest(
        initialLocation: PrayerLocationState,
        block: suspend TestScope.(Harness) -> Unit
    ) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val rotations = MutableSharedFlow<Float>(extraBufferCapacity = 1)
            val accuracy = MutableStateFlow(SensorManager.SENSOR_STATUS_UNRELIABLE)
            val manager = mockk<QiblaManager>(relaxed = true) {
                every { getRotationFlow() } returns rotations
                every { hasCompassSensors } returns true
                every { getAccuracyFlow() } returns accuracy
            }
            val repository = FakeLocationRepository(initialLocation)
            val harness = Harness(QiblaViewModel(manager, repository), repository, rotations, accuracy, manager)
            harness.viewModel.elapsedMillis = { testScheduler.currentTime }
            runCurrent()
            block(harness)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private data class Harness(
        val viewModel: QiblaViewModel,
        val repository: FakeLocationRepository,
        val rotations: MutableSharedFlow<Float>,
        val accuracy: MutableStateFlow<Int>,
        val manager: QiblaManager
    )

    private class FakeLocationRepository(initial: PrayerLocationState) : PrayerLocationRepository {
        val locations = MutableStateFlow(initial)
        var refreshResult: Result<PrayerLocation> = Result.failure(IllegalStateException("not configured"))

        override fun observeLocation(): Flow<PrayerLocationState> = locations
        override suspend fun refreshLocation(): Result<PrayerLocation> = refreshResult
        override suspend fun saveManualLocation(
            latitude: Double,
            longitude: Double,
            displayName: String
        ): Result<Unit> = Result.success(Unit)
    }

    private companion object {
        val ALEPPO = PrayerLocation(36.2021, 37.1343, "حلب")
    }
}

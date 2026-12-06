package com.example.feature.prayer

import com.example.feature.prayer.domain.facade.PrayerTimesFacade
import com.example.feature.prayer.domain.model.*
import com.example.feature.prayer.domain.repository.PrayerSettingsRepository
import com.example.feature.prayer.presentation.PrayerViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * The app runs viewModelScope on Main.immediate, so work launched from `init` executes before
 * properties declared later in the class are initialised. An unconfined dispatcher reproduces
 * that ordering; the opening refresh must succeed rather than surface a generic error.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PrayerViewModelEagerInitTest {
    private val facade = mockk<PrayerTimesFacade>(relaxUnitFun = true)
    private val settings = mockk<PrayerSettingsRepository>(relaxUnitFun = true)

    @Before fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { facade.prayerDay } returns MutableStateFlow(null)
        every { facade.nextPrayer } returns MutableStateFlow(null)
        every { facade.locationState } returns MutableStateFlow(PrayerLocationState.Loading)
        every { facade.systemStatus } returns MutableStateFlow(
            PrayerSystemStatus(PrayerLocationState.Loading, PrayerAlarmPermissionState.Unknown, null, null, null, 0)
        )
        every { settings.observeSettings() } returns flowOf(PrayerCalculationSettings())
    }

    @After fun teardown() = Dispatchers.resetMain()

    @Test fun `opening refresh runs eagerly without a spurious error`() {
        val vm = PrayerViewModel(facade, settings)
        assertNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isUpdating)
        coVerify(exactly = 1) { facade.refreshLocation() }
    }
}

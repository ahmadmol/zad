package com.example.feature.prayer.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.prayer.domain.model.PrayerLocationUnavailableReason
import com.example.feature.prayer.domain.repository.PrayerLocationRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class PrayerLocationRepositoryImpl(
    private val context: Context,
    private val settingsManager: SettingsManager,
    private val userPreferences: UserPreferences
) : PrayerLocationRepository {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val lastDeviceFix = MutableStateFlow<PrayerLocation?>(null)

    override fun observeLocation(): Flow<PrayerLocationState> {
        val manualBase = combine(
            settingsManager.useAutoLocationFlow,
            settingsManager.manualLocationLatFlow,
            settingsManager.manualLocationLngFlow,
            settingsManager.manualLocationCityFlow,
            userPreferences.userLatitude
        ) { useAuto, manualLat, manualLng, manualCity, savedLat ->
            ManualPartial(useAuto, manualLat, manualLng, manualCity, savedLat)
        }
        val manualOrSaved = combine(
            manualBase,
            userPreferences.userLongitude
        ) { partial, savedLng ->
            ManualSavedSnapshot(
                useAuto = partial.useAuto,
                manualLat = partial.manualLat,
                manualLng = partial.manualLng,
                manualCity = partial.manualCity,
                savedLat = partial.savedLat,
                savedLng = savedLng
            )
        }
        return combine(manualOrSaved, lastDeviceFix) { snapshot, device ->
            if (!snapshot.useAuto) {
                PrayerLocationState.Available(
                    location = PrayerLocation(
                        snapshot.manualLat,
                        snapshot.manualLng,
                        snapshot.manualCity.ifBlank { "موقع يدوي" }
                    ),
                    source = PrayerLocationSource.Manual
                )
            } else if (device != null) {
                PrayerLocationState.Available(location = device, source = PrayerLocationSource.Device)
            } else if (snapshot.savedLat != null && snapshot.savedLng != null) {
                PrayerLocationState.Available(
                    location = PrayerLocation(snapshot.savedLat, snapshot.savedLng, "موقع محفوظ"),
                    source = PrayerLocationSource.Saved
                )
            } else {
                PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.NO_SAVED_LOCATION)
            }
        }.distinctUntilChanged()
    }

    private data class ManualPartial(
        val useAuto: Boolean,
        val manualLat: Double,
        val manualLng: Double,
        val manualCity: String,
        val savedLat: Double?
    )

    private data class ManualSavedSnapshot(
        val useAuto: Boolean,
        val manualLat: Double,
        val manualLng: Double,
        val manualCity: String,
        val savedLat: Double?,
        val savedLng: Double?
    )

    override suspend fun refreshLocation(): Result<PrayerLocation> {
        val useAuto = settingsManager.useAutoLocationFlow.first()
        if (!useAuto) {
            val lat = settingsManager.manualLocationLatFlow.first()
            val lng = settingsManager.manualLocationLngFlow.first()
            val city = settingsManager.manualLocationCityFlow.first()
            return Result.success(PrayerLocation(lat, lng, city.ifBlank { "موقع يدوي" }))
        }

        if (!hasLocationPermission()) {
            return Result.failure(LocationUnavailableException(PrayerLocationUnavailableReason.PERMISSION_DENIED))
        }

        return try {
            val now = System.currentTimeMillis()
            val cached = permittedLastLocation()
            val cachedFresh = cached != null &&
                com.example.feature.prayer.domain.location.DeviceLocationFreshness.isFresh(cached.time, now)
            val fresh = if (cachedFresh) null else permittedCurrentLocation()
            val choice = com.example.feature.prayer.domain.location.DeviceLocationFreshness.choose(
                hasCachedFix = cached != null,
                cachedFresh = cachedFresh,
                freshFixAvailable = fresh != null
            )
            val location = when (choice) {
                com.example.feature.prayer.domain.location.DeviceLocationFreshness.FixChoice.UseCached -> cached
                com.example.feature.prayer.domain.location.DeviceLocationFreshness.FixChoice.UseFresh -> fresh
                com.example.feature.prayer.domain.location.DeviceLocationFreshness.FixChoice.RejectStale -> null
                com.example.feature.prayer.domain.location.DeviceLocationFreshness.FixChoice.Missing -> null
            }

            if (location == null) {
                if (choice == com.example.feature.prayer.domain.location.DeviceLocationFreshness.FixChoice.RejectStale) {
                    lastDeviceFix.value = null
                }
                Result.failure(LocationUnavailableException(
                    if (choice == com.example.feature.prayer.domain.location.DeviceLocationFreshness.FixChoice.RejectStale) {
                        PrayerLocationUnavailableReason.STALE_LOCATION
                    } else {
                        PrayerLocationUnavailableReason.TIMEOUT
                    }
                ))
            } else {
                val displayName = resolveDisplayName(location.latitude, location.longitude)
                val prayerLocation = PrayerLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    displayName = displayName
                )
                userPreferences.saveLocation(location.latitude, location.longitude)
                lastDeviceFix.value = prayerLocation
                Result.success(prayerLocation)
            }
        } catch (e: SecurityException) {
            Result.failure(LocationUnavailableException(PrayerLocationUnavailableReason.PERMISSION_DENIED))
        } catch (e: Exception) {
            Result.failure(LocationUnavailableException(PrayerLocationUnavailableReason.UNKNOWN))
        }
    }

    override suspend fun saveManualLocation(
        latitude: Double,
        longitude: Double,
        displayName: String
    ): Result<Unit> = runCatching {
        settingsManager.setUseAutoLocation(false)
        settingsManager.setManualLocation(displayName, latitude, longitude)
    }

    @SuppressLint("MissingPermission")
    private suspend fun permittedLastLocation() = fusedLocationClient.lastLocation.await()

    @SuppressLint("MissingPermission")
    private suspend fun permittedCurrentLocation() =
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Reverse geocoding is a cosmetic label only. It is bounded and always resumes: the platform
     * listener's onError is a no-op by default, so an unanswered request must never hold up the fix.
     */
    private suspend fun resolveDisplayName(lat: Double, lng: Double): String {
        val fallback = "موقعك الحالي"
        return try {
            if (!Geocoder.isPresent()) return fallback
            val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
            val name = withTimeoutOrNull(GEOCODE_TIMEOUT_MILLIS) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<String?> { cont ->
                        geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<android.location.Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull()?.displayLabel())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.displayLabel()
                    }
                }
            }
            name ?: fallback
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            fallback
        }
    }

    private fun android.location.Address.displayLabel(): String? = locality ?: subAdminArea ?: adminArea

    private companion object {
        const val GEOCODE_TIMEOUT_MILLIS = 5_000L
    }
}

class LocationUnavailableException(
    val reason: PrayerLocationUnavailableReason
) : Exception(reason.name)

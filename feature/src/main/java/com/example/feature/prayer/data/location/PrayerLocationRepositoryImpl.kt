package com.example.feature.prayer.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.prayer.domain.location.CoordinateTimeZone
import com.example.feature.prayer.domain.location.DeviceLocationFreshness
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.prayer.domain.model.PrayerLocationUnavailableReason
import com.example.feature.prayer.domain.repository.PrayerLocationRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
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
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val lastDeviceFix = MutableStateFlow<PrayerLocation?>(null)

    override fun observeLocation(): Flow<PrayerLocationState> {
        val manualLocation = combine(
            settingsManager.useAutoLocationFlow,
            settingsManager.manualLocationLatFlow,
            settingsManager.manualLocationLngFlow,
            settingsManager.manualLocationCityFlow
        ) { useAuto, latitude, longitude, city ->
            if (useAuto) null else PrayerLocation(latitude, longitude, city.ifBlank { "موقع يدوي" })
        }
        return combine(manualLocation, userPreferences.savedPrayerLocation, lastDeviceFix) { manual, saved, device ->
            when {
                manual != null -> PrayerLocationState.Available(manual, PrayerLocationSource.Manual)
                device != null -> PrayerLocationState.Available(device, PrayerLocationSource.Device)
                saved != null -> PrayerLocationState.Available(saved, PrayerLocationSource.Saved)
                else -> PrayerLocationState.Unavailable(PrayerLocationUnavailableReason.NO_SAVED_LOCATION)
            }
        }.distinctUntilChanged()
    }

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
        if (locationManager != null && !LocationManagerCompat.isLocationEnabled(locationManager)) {
            return Result.failure(LocationUnavailableException(PrayerLocationUnavailableReason.PROVIDER_DISABLED))
        }

        return try {
            val cached = tryLocation(2_500L) { permittedLastLocation() }
            val cachedFresh = cached != null && isFresh(cached)
            val fresh = if (cachedFresh) null else {
                tryLocation(9_000L) { permittedCurrentLocation() }?.takeIf(::isFresh)
                    ?: tryLocation(15_000L) { permittedPlatformLocation() }?.takeIf(::isFresh)
            }
            val choice = DeviceLocationFreshness.choose(
                hasCachedFix = cached != null,
                cachedFresh = cachedFresh,
                freshFixAvailable = fresh != null
            )
            val location = when (choice) {
                DeviceLocationFreshness.FixChoice.UseCached -> cached
                DeviceLocationFreshness.FixChoice.UseFresh -> fresh
                DeviceLocationFreshness.FixChoice.RejectStale, DeviceLocationFreshness.FixChoice.Missing -> null
            }

            if (location == null) {
                if (choice == DeviceLocationFreshness.FixChoice.RejectStale) {
                    lastDeviceFix.value = null
                }
                Result.failure(LocationUnavailableException(
                    if (choice == DeviceLocationFreshness.FixChoice.RejectStale) {
                        PrayerLocationUnavailableReason.STALE_LOCATION
                    } else {
                        PrayerLocationUnavailableReason.TIMEOUT
                    }
                ))
            } else {
                val displayName = resolveDisplayName(location.latitude, location.longitude)
                val zoneId = withContext(Dispatchers.IO) {
                    CoordinateTimeZone.resolve(location.latitude, location.longitude)?.id
                }
                val prayerLocation = PrayerLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    displayName = displayName,
                    timeZoneId = zoneId
                )
                userPreferences.saveLocation(location.latitude, location.longitude, zoneId)
                lastDeviceFix.value = prayerLocation
                Result.success(prayerLocation)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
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
        settingsManager.setManualLocation(displayName, latitude, longitude)
    }

    @SuppressLint("MissingPermission")
    private suspend fun permittedLastLocation() = fusedLocationClient.lastLocation.await()

    @SuppressLint("MissingPermission")
    private suspend fun permittedCurrentLocation(): Location? {
        val token = CancellationTokenSource()
        return try {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, token.token).await()
        } finally {
            token.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun permittedPlatformLocation(): Location? {
        val manager = locationManager ?: return null
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val provider = when {
            fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return null
        }
        return suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) {
                if (continuation.isActive) continuation.resume(it)
            }
        }
    }

    private fun isFresh(location: Location): Boolean =
        DeviceLocationFreshness.isFresh(location.time, System.currentTimeMillis())

    private suspend fun tryLocation(timeout: Long, find: suspend () -> Location?): Location? =
        try {
            withTimeoutOrNull(timeout) { find() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (denied: SecurityException) {
            throw denied
        } catch (_: Exception) {
            null
        }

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

package com.example.skyclockwidget.work

import android.content.Context
import com.example.skyclockwidget.R
import com.example.skyclockwidget.data.DeviceLocation
import com.example.skyclockwidget.data.LocationRepository
import com.example.skyclockwidget.data.WeatherRepository
import com.example.skyclockwidget.data.WidgetState
import com.example.skyclockwidget.data.WidgetStateStore
import com.example.skyclockwidget.widget.WidgetRenderer

/**
 * Shared refresh path for MainActivity (foreground) and WorkManager (background).
 * Background workers often cannot obtain a fresh GPS fix without ACCESS_BACKGROUND_LOCATION,
 * so they fall back to last-known coordinates stored in [WidgetState].
 */
object WidgetRefreshCoordinator {

    sealed class RefreshResult {
        data class Success(val state: WidgetState) : RefreshResult()
        data class Failure(val message: String, val state: WidgetState) : RefreshResult()
    }

    suspend fun refresh(context: Context): RefreshResult {
        val appContext = context.applicationContext
        val store = WidgetStateStore(appContext)
        val cached = store.load()
        val locationRepo = LocationRepository(appContext)

        if (!locationRepo.hasLocationPermission()) {
            val fallbackBg = com.example.skyclockwidget.domain.SkyBackgroundMapper().fallback()
            val state = (cached ?: WidgetState.placeholder(
                appContext.getString(R.string.location_unavailable)
            )).copy(
                locationLabel = appContext.getString(R.string.location_unavailable),
                conditionLabel = appContext.getString(R.string.waiting_for_location),
                backgroundTopColor = fallbackBg.topColor,
                backgroundBottomColor = fallbackBg.bottomColor,
                backgroundScrimColor = fallbackBg.scrimColor,
                useLightText = fallbackBg.useLightText,
            )
            store.save(state)
            WidgetRenderer.updateAll(appContext, state)
            return RefreshResult.Failure(appContext.getString(R.string.location_denied), state)
        }

        if (!locationRepo.isLocationEnabled()) {
            val state = (cached ?: WidgetState.placeholder()).copy(
                locationLabel = appContext.getString(R.string.turn_on_location),
                conditionLabel = cached?.conditionLabel
                    ?: appContext.getString(R.string.waiting_for_location),
                isStale = true,
            )
            store.save(state)
            WidgetRenderer.updateAll(appContext, state)
            return RefreshResult.Failure(appContext.getString(R.string.turn_on_location), state)
        }

        val fresh = locationRepo.getCurrentLocation()
        val location = fresh ?: cachedLocation(cached, appContext)

        if (location == null) {
            val state = (cached ?: WidgetState.placeholder(
                appContext.getString(R.string.location_unavailable)
            )).copy(
                locationLabel = appContext.getString(R.string.location_unavailable),
                conditionLabel = appContext.getString(R.string.waiting_for_location),
                isStale = cached != null,
            )
            store.save(state)
            WidgetRenderer.updateAll(appContext, state)
            return RefreshResult.Failure(
                appContext.getString(R.string.location_fix_unavailable),
                state
            )
        }

        return try {
            val weatherRepo = WeatherRepository()
            val state = weatherRepo.fetchWidgetState(location)
            store.save(state)
            WidgetRenderer.updateAll(appContext, state)
            SunsetSunriseScheduler.schedule(appContext, state)
            RefreshResult.Success(state)
        } catch (_: Exception) {
            if (cached != null) {
                val stale = cached.copy(
                    locationLabel = location.label,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isStale = true,
                )
                store.save(stale)
                WidgetRenderer.updateAll(appContext, stale)
                RefreshResult.Failure(appContext.getString(R.string.weather_refresh_failed), stale)
            } else {
                val state = WidgetState.placeholder(location.label).copy(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    conditionLabel = appContext.getString(R.string.weather_refresh_failed),
                )
                store.save(state)
                WidgetRenderer.updateAll(appContext, state)
                RefreshResult.Failure(appContext.getString(R.string.weather_refresh_failed), state)
            }
        }
    }

    private fun cachedLocation(cached: WidgetState?, context: Context): DeviceLocation? {
        val lat = cached?.latitude ?: return null
        val lon = cached?.longitude ?: return null
        val label = cached.locationLabel
            .takeIf { it.isNotBlank() && it != context.getString(R.string.location_unavailable) }
            ?: context.getString(R.string.current_location)
        return DeviceLocation(lat, lon, label)
    }
}

package com.example.skyclockwidget

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.skyclockwidget.data.LocationRepository
import com.example.skyclockwidget.data.WidgetStateStore
import com.example.skyclockwidget.work.WidgetRefreshCoordinator
import com.example.skyclockwidget.work.WidgetUpdateScheduler
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var locationRepo: LocationRepository

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            statusText.setText(R.string.location_granted)
            refreshWidgetFromForeground()
        } else {
            statusText.setText(R.string.location_denied)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        locationRepo = LocationRepository(this)
        statusText = findViewById(R.id.status_text)
        val grantButton = findViewById<Button>(R.id.grant_location_button)
        val refreshButton = findViewById<Button>(R.id.refresh_button)

        findViewById<TextView>(R.id.help_text).setText(R.string.add_widget_help)
        findViewById<TextView>(R.id.rationale_text).setText(R.string.permission_rationale)

        updateStatusBanner()

        grantButton.setOnClickListener {
            when {
                hasLocationPermission() -> {
                    if (!locationRepo.isLocationEnabled()) {
                        statusText.setText(R.string.turn_on_location)
                        openLocationSettings()
                    } else {
                        refreshWidgetFromForeground()
                    }
                }
                else -> {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            }
        }

        refreshButton.setOnClickListener {
            if (!hasLocationPermission()) {
                statusText.setText(R.string.location_denied)
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            } else if (!locationRepo.isLocationEnabled()) {
                statusText.setText(R.string.turn_on_location)
                openLocationSettings()
            } else {
                refreshWidgetFromForeground()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatusBanner()
        // After returning from Settings, or when the widget still has no fix.
        if (hasLocationPermission() && locationRepo.isLocationEnabled() && needsForegroundRefresh()) {
            refreshWidgetFromForeground()
        }
    }

    private fun needsForegroundRefresh(): Boolean {
        val state = WidgetStateStore(this).load() ?: return true
        val unavailable = getString(R.string.location_unavailable)
        val turnOn = getString(R.string.turn_on_location)
        return state.latitude == null ||
            state.locationLabel == unavailable ||
            state.locationLabel == turnOn ||
            state.lastUpdatedEpochMs == 0L
    }

    private fun updateStatusBanner() {
        statusText.text = when {
            !hasLocationPermission() -> getString(R.string.permission_rationale)
            !locationRepo.isLocationEnabled() -> getString(R.string.turn_on_location)
            else -> getString(R.string.location_granted)
        }
    }

    private fun refreshWidgetFromForeground() {
        statusText.setText(R.string.refreshing_location)
        WidgetUpdateScheduler.ensurePeriodic(this)
        lifecycleScope.launch {
            when (val result = WidgetRefreshCoordinator.refresh(this@MainActivity)) {
                is WidgetRefreshCoordinator.RefreshResult.Success -> {
                    statusText.text = getString(
                        R.string.widget_updated,
                        result.state.locationLabel,
                        result.state.conditionLabel
                    )
                }
                is WidgetRefreshCoordinator.RefreshResult.Failure -> {
                    statusText.text = result.message
                }
            }
        }
    }

    private fun openLocationSettings() {
        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    private fun hasLocationPermission(): Boolean = locationRepo.hasLocationPermission()
}

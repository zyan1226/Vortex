package cn.yzdoit.vortex.mock

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.util.Log

private const val TAG = "MockLocationEngine"

fun isMockLocationAppSelected(context: Context): Boolean = runCatching {
    val appOpsManager = context.getSystemService(AppOpsManager::class.java) ?: return@runCatching false
    val mode = appOpsManager.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_MOCK_LOCATION,
        Process.myUid(),
        context.packageName
    )
    mode == AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

fun openDeveloperSettings(context: Context): Boolean {
    val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(devIntent)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

class MockLocationEngine(context: Context) {
    private val locationManager: LocationManager =
        context.getSystemService(LocationManager::class.java)
            ?: throw IllegalStateException("系统定位服务不可用")

    private val candidateProviders: List<String> = buildList {
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(LocationManager.FUSED_PROVIDER)
        }
    }

    fun setupProviders(): List<String> {
        val registered = mutableListOf<String>()
        for (provider in candidateProviders) {
            try {
                try {
                    locationManager.removeTestProvider(provider)
                } catch (_: IllegalArgumentException) {
                    // Provider was not previously registered as a test provider.
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val properties = ProviderProperties.Builder()
                        .setHasNetworkRequirement(false)
                        .setHasSatelliteRequirement(false)
                        .setHasCellRequirement(false)
                        .setHasMonetaryCost(false)
                        .setHasAltitudeSupport(true)
                        .setHasSpeedSupport(true)
                        .setHasBearingSupport(true)
                        .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                        .setAccuracy(ProviderProperties.ACCURACY_FINE)
                        .build()
                    locationManager.addTestProvider(provider, properties)
                } else {
                    @Suppress("DEPRECATION")
                    locationManager.addTestProvider(
                        provider,
                        false,
                        false,
                        false,
                        false,
                        true,
                        true,
                        true,
                        Criteria.POWER_LOW,
                        Criteria.ACCURACY_FINE
                    )
                }
                locationManager.setTestProviderEnabled(provider, true)
                registered.add(provider)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Skipping unavailable test provider: $provider", e)
            }
        }

        if (registered.isEmpty()) {
            throw IllegalStateException("没有可用的系统定位提供器")
        }
        return registered
    }

    fun pushLocation(coordinate: GeoCoordinate, providers: List<String>) {
        val nowMillis = System.currentTimeMillis()
        val elapsedNanos = SystemClock.elapsedRealtimeNanos()

        for (provider in providers) {
            val location = Location(provider).apply {
                latitude = coordinate.latitude
                longitude = coordinate.longitude
                altitude = coordinate.altitude
                accuracy = coordinate.accuracy
                time = nowMillis
                elapsedRealtimeNanos = elapsedNanos
                speed = 0f
                bearing = 0f
                verticalAccuracyMeters = coordinate.accuracy
                speedAccuracyMetersPerSecond = 0.5f
                bearingAccuracyDegrees = 1.0f
            }
            locationManager.setTestProviderLocation(provider, location)
        }
    }

    fun teardownProviders(providers: List<String>) {
        for (provider in providers) {
            runCatching { locationManager.setTestProviderEnabled(provider, false) }
            runCatching { locationManager.removeTestProvider(provider) }
        }
    }
}

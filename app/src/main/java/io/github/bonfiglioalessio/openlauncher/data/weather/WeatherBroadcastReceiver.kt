package io.github.bonfiglioalessio.openlauncher.data.weather

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WeatherReceiverEntryPoint {
    fun prefsRepository(): PrefsRepository
}

/**
 * Receives opt-in local weather updates from Breezy Weather and Gadgetbridge-compatible apps.
 * Data is ignored and never stored when the user has not enabled Weather in Home header.
 */
class WeatherBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_GENERIC_WEATHER) return
        val weatherJson = intent.getStringExtra(EXTRA_WEATHER_JSON)
        val weatherGz = intent.getByteArrayExtra(EXTRA_WEATHER_GZ)
        if (weatherJson.isNullOrBlank() && weatherGz == null) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val nowMillis = System.currentTimeMillis()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WeatherReceiverEntryPoint::class.java,
                )
                handleWeatherBroadcast(
                    prefsRepository = entryPoint.prefsRepository(),
                    weatherJson = weatherJson,
                    weatherGz = weatherGz,
                    receivedAtMillis = nowMillis,
                )
            } catch (_: Exception) {
                // Ignore malformed or unexpected broadcasts safely.
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal suspend fun handleWeatherBroadcast(
    prefsRepository: PrefsRepository,
    weatherJson: String?,
    weatherGz: ByteArray?,
    receivedAtMillis: Long,
) {
    if (!prefsRepository.isWeatherEnabledOnce()) return
    val snapshot = parseGadgetbridgeWeather(
        weatherJson = weatherJson,
        weatherGz = weatherGz,
        receivedAtMillis = receivedAtMillis,
    ) ?: return
    prefsRepository.setWeatherSnapshot(snapshot)
}

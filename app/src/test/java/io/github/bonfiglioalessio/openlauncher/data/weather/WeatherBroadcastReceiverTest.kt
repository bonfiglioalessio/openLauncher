package io.github.bonfiglioalessio.openlauncher.data.weather

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class WeatherBroadcastReceiverTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `broadcast is ignored when weather is disabled and stored when enabled`() =
        runTest(UnconfinedTestDispatcher()) {
            val file = tempFolder.newFile("weather_prefs_${System.nanoTime()}.preferences_pb")
            val repo = PrefsRepository(
                PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file }),
            )
            val payload = """{"timestamp":1700000000,"location":"Milan","currentTemp":291.15,"currentConditionCode":802}"""

            // Off by default: broadcast must be ignored.
            handleWeatherBroadcast(repo, payload, null, receivedAtMillis = 1700000100000L)
            assertNull(repo.weatherSnapshot.first())

            // Enable and receive again: snapshot is saved.
            repo.setShowWeather(true)
            handleWeatherBroadcast(repo, payload, null, receivedAtMillis = 1700000100000L)
            val saved = repo.weatherSnapshot.first()
            assertNotNull(saved)
            assertEquals("Milan", saved!!.location)
            assertEquals(291.15, saved.tempKelvin, 0.001)

            // Disabling clears the cached snapshot.
            repo.setShowWeather(false)
            assertNull(repo.weatherSnapshot.first())
            repo.setShowWeather(true)
            assertNull(repo.weatherSnapshot.first())
        }
}

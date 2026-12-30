package io.github.bonfiglioalessio.openlauncher.data.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
class WeatherModelsTest {

    private fun gzip(text: String): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).bufferedWriter(Charsets.UTF_8).use { it.write(text) }
        return bos.toByteArray()
    }

    @Test
    fun `parseGadgetbridgeWeather parses WeatherJson payload`() {
        val json = """
            {
              "timestamp": 1700000000,
              "location": "  Milan  ",
              "currentTemp": 291.15,
              "currentCondition": " Partly cloudy ",
              "currentConditionCode": 802,
              "sunRise": 1699940000,
              "sunSet": 1699975000
            }
        """.trimIndent()
        val snap = parseGadgetbridgeWeather(weatherJson = json, weatherGz = null, receivedAtMillis = 12345L)
        assertNotNull(snap)
        snap!!
        assertEquals(291.15, snap.tempKelvin, 0.001)
        assertEquals(802, snap.conditionCode)
        assertEquals("Partly cloudy", snap.conditionLabel)
        assertEquals("Milan", snap.location)
        assertEquals(1700000000L, snap.timestampSec)
        assertEquals(12345L, snap.receivedAtMillis)
        assertEquals(1699940000L, snap.sunRiseSec)
        assertEquals(1699975000L, snap.sunSetSec)
    }

    @Test
    fun `parseGadgetbridgeWeather falls back to gzipped WeatherGz array`() {
        val gz = gzip("""[{"timestamp":1700000001,"location":"Rome","currentTemp":295.15,"currentConditionCode":800}]""")
        val snap = parseGadgetbridgeWeather(weatherJson = "{invalid", weatherGz = gz, receivedAtMillis = 999L)
        assertNotNull(snap)
        assertEquals("Rome", snap!!.location)
        assertEquals(295.15, snap.tempKelvin, 0.001)
        assertEquals(800, snap.conditionCode)
    }

    @Test
    fun `parseGadgetbridgeWeather rejects invalid, out-of-range, or oversized payloads`() {
        assertNull(parseGadgetbridgeWeather(null, null, 1L))
        assertNull(parseGadgetbridgeWeather("", ByteArray(0), 1L))
        assertNull(parseGadgetbridgeWeather("""{"location":"Nowhere"}""", null, 1L))
        assertNull(parseGadgetbridgeWeather("""{"currentTemp":50.0}""", null, 1L))
        assertNull(parseGadgetbridgeWeather("""{"currentTemp":500.0}""", null, 1L))

        val hugePayload = "a".repeat(300 * 1024)
        assertNull(parseGadgetbridgeWeather(null, gzip(hugePayload), 1L))
    }

    @Test
    fun `resolveWeatherConditionKind maps OWM codes and respects sunrise sunset`() {
        val rise = 1_000L
        val set = 2_000L
        assertEquals(WeatherConditionKind.THUNDERSTORM, resolveWeatherConditionKind(211, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.RAIN, resolveWeatherConditionKind(301, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.RAIN, resolveWeatherConditionKind(500, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.SNOW, resolveWeatherConditionKind(600, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.FOG, resolveWeatherConditionKind(741, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.WIND, resolveWeatherConditionKind(771, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.CLEAR_DAY, resolveWeatherConditionKind(800, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.CLEAR_NIGHT, resolveWeatherConditionKind(800, 2_500L, rise, set))
        assertEquals(WeatherConditionKind.CLEAR_NIGHT, resolveWeatherConditionKind(800, 500L, rise, set))
        assertEquals(WeatherConditionKind.PARTLY_CLOUDY_DAY, resolveWeatherConditionKind(802, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.PARTLY_CLOUDY_NIGHT, resolveWeatherConditionKind(801, 2_500L, rise, set))
        assertEquals(WeatherConditionKind.CLOUDY, resolveWeatherConditionKind(804, 1_500L, rise, set))
        assertEquals(WeatherConditionKind.UNKNOWN, resolveWeatherConditionKind(3200, 1_500L, rise, set))
    }

    @Test
    fun `formatWeatherTemperature handles Celsius, Fahrenheit, and Auto locale`() {
        val k = 291.15 // 18 C / 64.4 F
        assertEquals("18°", formatWeatherTemperature(k, WeatherTempUnit.CELSIUS, Locale.US))
        assertEquals("18°C", formatWeatherTemperature(k, WeatherTempUnit.CELSIUS, Locale.US, includeUnitSymbol = true))
        assertEquals("64°", formatWeatherTemperature(k, WeatherTempUnit.FAHRENHEIT, Locale.ITALY))
        assertEquals("64°F", formatWeatherTemperature(k, WeatherTempUnit.FAHRENHEIT, Locale.ITALY, includeUnitSymbol = true))
        assertEquals("64°F", formatWeatherTemperature(k, WeatherTempUnit.AUTO, Locale.US, includeUnitSymbol = true))
        assertEquals("18°C", formatWeatherTemperature(k, WeatherTempUnit.AUTO, Locale.ITALY, includeUnitSymbol = true))
    }

    @Test
    fun `isWeatherSnapshotFresh enforces received and provider age limits`() {
        val now = 1_700_010_000_000L
        val fresh = WeatherSnapshot(
            tempKelvin = 290.0,
            conditionCode = 800,
            timestampSec = (now - 3_600_000L) / 1000L,
            receivedAtMillis = now - 60_000L,
        )
        assertTrue(isWeatherSnapshotFresh(fresh, now))

        val staleReceived = fresh.copy(receivedAtMillis = now - WEATHER_MAX_AGE_MILLIS - 1L)
        assertFalse(isWeatherSnapshotFresh(staleReceived, now))

        val staleProvider = fresh.copy(timestampSec = (now - WEATHER_PROVIDER_MAX_AGE_MILLIS - 10_000L) / 1000L)
        assertFalse(isWeatherSnapshotFresh(staleProvider, now))

        val futureReceived = fresh.copy(receivedAtMillis = now + 10_000L)
        assertFalse(isWeatherSnapshotFresh(futureReceived, now))
    }

    @Test
    fun `serialize and deserialize WeatherSnapshot round-trip cleanly`() {
        val original = WeatherSnapshot(
            tempKelvin = 285.4,
            conditionCode = 500,
            conditionLabel = "Light rain",
            location = "Turin",
            timestampSec = 1700000123L,
            receivedAtMillis = 1700000200000L,
            sunRiseSec = 1699940000L,
            sunSetSec = 1699975000L,
        )
        assertEquals(original, deserializeWeatherSnapshot(serializeWeatherSnapshot(original)))
        assertNull(deserializeWeatherSnapshot(null))
        assertNull(deserializeWeatherSnapshot("not json"))
    }

    @Test
    fun `parseGadgetbridgeWeather reads optional min, max, feels like, and humidity fields`() {
        val json = """
            {
              "timestamp": 1700000000,
              "location": "Milan",
              "currentTemp": 291.15,
              "todayMinTemp": 286.15,
              "todayMaxTemp": 295.15,
              "feelsLikeTemp": 290.15,
              "currentHumidity": 62,
              "currentCondition": "Clear",
              "currentConditionCode": 800
            }
        """.trimIndent()
        val snap = parseGadgetbridgeWeather(weatherJson = json, weatherGz = null, receivedAtMillis = 12345L)
        assertNotNull(snap)
        snap!!
        assertEquals(286.15, snap.minTempKelvin!!, 0.001)
        assertEquals(295.15, snap.maxTempKelvin!!, 0.001)
        assertEquals(290.15, snap.feelsLikeKelvin!!, 0.001)
        assertEquals(62, snap.humidityPercent)
    }

    @Test
    fun `parseGadgetbridgeWeather falls back to forecasts zero and drops invalid optional fields`() {
        val fallbackJson = """
            {
              "currentTemp": 291.15,
              "forecasts": [{"minTemp": 285.15, "maxTemp": 294.15}]
            }
        """.trimIndent()
        val fallback = parseGadgetbridgeWeather(fallbackJson, null, 1L)!!
        assertEquals(285.15, fallback.minTempKelvin!!, 0.001)
        assertEquals(294.15, fallback.maxTempKelvin!!, 0.001)

        val invalidOptionalsJson = """
            {
              "currentTemp": 291.15,
              "todayMinTemp": 10.0,
              "todayMaxTemp": 500.0,
              "feelsLikeTemp": -5.0,
              "currentHumidity": 140
            }
        """.trimIndent()
        val cleaned = parseGadgetbridgeWeather(invalidOptionalsJson, null, 1L)!!
        assertEquals(291.15, cleaned.tempKelvin, 0.001)
        assertNull(cleaned.minTempKelvin)
        assertNull(cleaned.maxTempKelvin)
        assertNull(cleaned.feelsLikeKelvin)
        assertNull(cleaned.humidityPercent)
    }

    @Test
    fun `serialize and deserialize preserve optional fields and accept legacy snapshots`() {
        val full = WeatherSnapshot(
            tempKelvin = 291.15,
            conditionCode = 801,
            conditionLabel = "Partly cloudy",
            location = "Rome",
            timestampSec = 1700000123L,
            receivedAtMillis = 1700000200000L,
            sunRiseSec = 1699940000L,
            sunSetSec = 1699975000L,
            minTempKelvin = 287.15,
            maxTempKelvin = 296.15,
            feelsLikeKelvin = 292.15,
            humidityPercent = 54,
        )
        assertEquals(full, deserializeWeatherSnapshot(serializeWeatherSnapshot(full)))

        val legacy = """{"tempKelvin":290.0,"conditionCode":800,"receivedAtMillis":1700000200000}"""
        val decoded = deserializeWeatherSnapshot(legacy)
        assertNotNull(decoded)
        assertNull(decoded!!.minTempKelvin)
        assertNull(decoded.maxTempKelvin)
        assertNull(decoded.feelsLikeKelvin)
        assertNull(decoded.humidityPercent)
    }
}

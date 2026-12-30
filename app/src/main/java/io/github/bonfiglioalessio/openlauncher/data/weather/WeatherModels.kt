package io.github.bonfiglioalessio.openlauncher.data.weather

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt

/** Broadcast action used by Breezy Weather and Gadgetbridge-compatible weather apps. */
const val ACTION_GENERIC_WEATHER = "nodomain.freeyourgadget.gadgetbridge.ACTION_GENERIC_WEATHER"
const val EXTRA_WEATHER_JSON = "WeatherJson"
const val EXTRA_WEATHER_GZ = "WeatherGz"

const val WEATHER_MAX_AGE_MILLIS = 12L * 60L * 60L * 1000L
const val WEATHER_PROVIDER_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L

private const val MAX_GZ_UNCOMPRESSED_BYTES = 256 * 1024
private const val MAX_TEXT_LENGTH = 80
private const val MIN_KELVIN = 150.0
private const val MAX_KELVIN = 360.0
private const val DEFAULT_CONDITION_CODE = 3200
private const val KELVIN_ZERO_CELSIUS = 273.15

private val FAHRENHEIT_COUNTRIES = setOf("US", "BS", "BZ", "KY", "PW", "LR")

@Immutable
data class WeatherSnapshot(
    val tempKelvin: Double,
    val conditionCode: Int,
    val conditionLabel: String = "",
    val location: String = "",
    val timestampSec: Long = 0L,
    val receivedAtMillis: Long = 0L,
    val sunRiseSec: Long? = null,
    val sunSetSec: Long? = null,
    val minTempKelvin: Double? = null,
    val maxTempKelvin: Double? = null,
    val feelsLikeKelvin: Double? = null,
    val humidityPercent: Int? = null,
)

enum class WeatherTempUnit(val id: String) {
    AUTO("auto"),
    CELSIUS("celsius"),
    FAHRENHEIT("fahrenheit");

    companion object {
        fun fromId(id: String?): WeatherTempUnit =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class WeatherConditionKind {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    CLOUDY,
    RAIN,
    THUNDERSTORM,
    SNOW,
    FOG,
    WIND,
    UNKNOWN,
}

/** Maps OpenWeatherMap / Gadgetbridge condition codes and sunrise/sunset bounds to an icon kind. */
fun resolveWeatherConditionKind(
    code: Int,
    nowSec: Long,
    sunRiseSec: Long?,
    sunSetSec: Long?,
): WeatherConditionKind {
    val isNight = sunRiseSec != null &&
        sunSetSec != null &&
        sunRiseSec in 1 until sunSetSec &&
        (nowSec < sunRiseSec || nowSec >= sunSetSec)
    return when (code) {
        in 200..232 -> WeatherConditionKind.THUNDERSTORM
        in 300..321, in 500..531 -> WeatherConditionKind.RAIN
        in 600..622 -> WeatherConditionKind.SNOW
        771, 781 -> WeatherConditionKind.WIND
        in 700..770 -> WeatherConditionKind.FOG
        800 -> if (isNight) WeatherConditionKind.CLEAR_NIGHT else WeatherConditionKind.CLEAR_DAY
        801, 802 -> if (isNight) {
            WeatherConditionKind.PARTLY_CLOUDY_NIGHT
        } else {
            WeatherConditionKind.PARTLY_CLOUDY_DAY
        }
        803, 804 -> WeatherConditionKind.CLOUDY
        else -> WeatherConditionKind.UNKNOWN
    }
}

fun usesFahrenheit(unit: WeatherTempUnit, locale: Locale): Boolean = when (unit) {
    WeatherTempUnit.CELSIUS -> false
    WeatherTempUnit.FAHRENHEIT -> true
    WeatherTempUnit.AUTO -> locale.country.uppercase(Locale.ROOT) in FAHRENHEIT_COUNTRIES
}

fun formatWeatherTemperature(
    tempKelvin: Double,
    unit: WeatherTempUnit,
    locale: Locale,
    includeUnitSymbol: Boolean = false,
): String {
    val celsius = tempKelvin - KELVIN_ZERO_CELSIUS
    return if (usesFahrenheit(unit, locale)) {
        val fahrenheit = (celsius * 9.0 / 5.0 + 32.0).roundToInt()
        if (includeUnitSymbol) "$fahrenheit°F" else "$fahrenheit°"
    } else {
        val rounded = celsius.roundToInt()
        if (includeUnitSymbol) "$rounded°C" else "$rounded°"
    }
}

fun isWeatherSnapshotFresh(snapshot: WeatherSnapshot, nowMillis: Long): Boolean {
    val receivedAgeMs = nowMillis - snapshot.receivedAtMillis
    if (receivedAgeMs !in 0..WEATHER_MAX_AGE_MILLIS) return false
    if (snapshot.timestampSec > 0L) {
        val providerAgeMs = nowMillis - snapshot.timestampSec * 1000L
        if (providerAgeMs > WEATHER_PROVIDER_MAX_AGE_MILLIS) return false
    }
    return true
}

/**
 * Parses a Gadgetbridge / Breezy Weather broadcast payload. Tries [weatherJson] first,
 * falling back to gzip-compressed [weatherGz] (either a JSON object or JSON array).
 */
fun parseGadgetbridgeWeather(
    weatherJson: String?,
    weatherGz: ByteArray?,
    receivedAtMillis: Long,
): WeatherSnapshot? {
    if (!weatherJson.isNullOrBlank()) {
        parseWeatherJsonObject(weatherJson, receivedAtMillis)?.let { return it }
    }
    if (weatherGz != null && weatherGz.isNotEmpty()) {
        val text = decompressGzipBounded(weatherGz, MAX_GZ_UNCOMPRESSED_BYTES) ?: return null
        val trimmed = text.trim()
        if (trimmed.startsWith("[")) {
            val array = runCatching { JSONArray(trimmed) }.getOrNull() ?: return null
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                parseWeatherObject(obj, receivedAtMillis)?.let { return it }
            }
        } else if (trimmed.startsWith("{")) {
            parseWeatherJsonObject(trimmed, receivedAtMillis)?.let { return it }
        }
    }
    return null
}

private fun parseWeatherJsonObject(raw: String, receivedAtMillis: Long): WeatherSnapshot? {
    val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
    return parseWeatherObject(obj, receivedAtMillis)
}

private fun parseWeatherObject(obj: JSONObject, receivedAtMillis: Long): WeatherSnapshot? {
    if (!obj.has("currentTemp") || obj.isNull("currentTemp")) return null
    val tempKelvin = obj.optDouble("currentTemp", Double.NaN)
    if (!tempKelvin.isFinite() || tempKelvin !in MIN_KELVIN..MAX_KELVIN) return null

    val conditionCode = if (obj.has("currentConditionCode") && !obj.isNull("currentConditionCode")) {
        obj.optInt("currentConditionCode", DEFAULT_CONDITION_CODE)
    } else {
        DEFAULT_CONDITION_CODE
    }
    val conditionLabel = obj.optCleanString("currentCondition")
    val location = obj.optCleanString("location")
    val timestampSec = obj.optLong("timestamp", 0L).coerceAtLeast(0L)
    val sunRiseSec = obj.optLong("sunRise", 0L).takeIf { it > 0L }
    val sunSetSec = obj.optLong("sunSet", 0L).takeIf { it > 0L }
    val firstForecast = obj.optJSONArray("forecasts")?.optJSONObject(0)
    val minTempKelvin = obj.optValidKelvin("todayMinTemp") ?: firstForecast?.optValidKelvin("minTemp")
    val maxTempKelvin = obj.optValidKelvin("todayMaxTemp") ?: firstForecast?.optValidKelvin("maxTemp")
    val feelsLikeKelvin = obj.optValidKelvin("feelsLikeTemp")
    val humidityPercent = if (obj.has("currentHumidity") && !obj.isNull("currentHumidity")) {
        obj.optInt("currentHumidity", -1).takeIf { it in 0..100 }
    } else {
        null
    }

    return WeatherSnapshot(
        tempKelvin = tempKelvin,
        conditionCode = conditionCode,
        conditionLabel = conditionLabel,
        location = location,
        timestampSec = timestampSec,
        receivedAtMillis = receivedAtMillis,
        sunRiseSec = sunRiseSec,
        sunSetSec = sunSetSec,
        minTempKelvin = minTempKelvin,
        maxTempKelvin = maxTempKelvin,
        feelsLikeKelvin = feelsLikeKelvin,
        humidityPercent = humidityPercent,
    )
}

private fun JSONObject.optValidKelvin(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val value = optDouble(key, Double.NaN)
    return value.takeIf { it.isFinite() && it in MIN_KELVIN..MAX_KELVIN }
}

private fun JSONObject.optCleanString(key: String): String {
    if (!has(key) || isNull(key)) return ""
    return optString(key, "").trim().take(MAX_TEXT_LENGTH)
}

private fun decompressGzipBounded(data: ByteArray, maxBytes: Int): String? = runCatching {
    GZIPInputStream(ByteArrayInputStream(data)).use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return@runCatching null
            out.write(buffer, 0, read)
        }
        out.toString(Charsets.UTF_8.name())
    }
}.getOrNull()

fun serializeWeatherSnapshot(snapshot: WeatherSnapshot): String = JSONObject().apply {
    put("tempKelvin", snapshot.tempKelvin)
    put("conditionCode", snapshot.conditionCode)
    put("conditionLabel", snapshot.conditionLabel)
    put("location", snapshot.location)
    put("timestampSec", snapshot.timestampSec)
    put("receivedAtMillis", snapshot.receivedAtMillis)
    snapshot.sunRiseSec?.let { put("sunRiseSec", it) }
    snapshot.sunSetSec?.let { put("sunSetSec", it) }
    snapshot.minTempKelvin?.let { put("minTempKelvin", it) }
    snapshot.maxTempKelvin?.let { put("maxTempKelvin", it) }
    snapshot.feelsLikeKelvin?.let { put("feelsLikeKelvin", it) }
    snapshot.humidityPercent?.let { put("humidityPercent", it) }
}.toString()

fun deserializeWeatherSnapshot(raw: String?): WeatherSnapshot? {
    if (raw.isNullOrBlank()) return null
    val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
    if (!obj.has("tempKelvin") || obj.isNull("tempKelvin")) return null
    val tempKelvin = obj.optDouble("tempKelvin", Double.NaN)
    if (!tempKelvin.isFinite() || tempKelvin !in MIN_KELVIN..MAX_KELVIN) return null
    val receivedAtMillis = obj.optLong("receivedAtMillis", 0L)
    if (receivedAtMillis <= 0L) return null
    val humidityPercent = if (obj.has("humidityPercent") && !obj.isNull("humidityPercent")) {
        obj.optInt("humidityPercent", -1).takeIf { it in 0..100 }
    } else {
        null
    }
    return WeatherSnapshot(
        tempKelvin = tempKelvin,
        conditionCode = obj.optInt("conditionCode", DEFAULT_CONDITION_CODE),
        conditionLabel = obj.optCleanString("conditionLabel"),
        location = obj.optCleanString("location"),
        timestampSec = obj.optLong("timestampSec", 0L).coerceAtLeast(0L),
        receivedAtMillis = receivedAtMillis,
        sunRiseSec = obj.optLong("sunRiseSec", 0L).takeIf { it > 0L },
        sunSetSec = obj.optLong("sunSetSec", 0L).takeIf { it > 0L },
        minTempKelvin = obj.optValidKelvin("minTempKelvin"),
        maxTempKelvin = obj.optValidKelvin("maxTempKelvin"),
        feelsLikeKelvin = obj.optValidKelvin("feelsLikeKelvin"),
        humidityPercent = humidityPercent,
    )
}

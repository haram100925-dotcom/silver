package com.example.service

import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.IntentHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class WidgetWeatherData(
    val locationName: String,
    val temperatureC: Int,
    val highTempC: Int?,
    val lowTempC: Int?,
    val conditionText: String,
    val emoji: String,
    val updatedAtMillis: Long
) {
    fun toFullDisplayText(): String {
        val minMax = if (highTempC != null && lowTempC != null) {
            " (최고 ${highTempC}° / 최저 ${lowTempC}°)"
        } else {
            ""
        }
        return "$locationName ${temperatureC}° · $conditionText$minMax"
    }

    fun toShortDisplayText(): String = "$locationName ${temperatureC}° · $conditionText"
}

object SeniorWeatherService {

    private const val DEFAULT_LAT = 37.5665
    private const val DEFAULT_LON = 126.9780
    private const val DEFAULT_CITY = "서울"
    const val STALE_THRESHOLD_MS = 20 * 60 * 1000L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    private val koreanCityAliasMap = mapOf(
        "seoul" to "서울",
        "busan" to "부산",
        "incheon" to "인천",
        "daegu" to "대구",
        "daejeon" to "대전",
        "gwangju" to "광주",
        "ulsan" to "울산",
        "sejong" to "세종",
        "suwon" to "수원",
        "seongnam" to "성남",
        "goyang" to "고양",
        "yongin" to "용인",
        "bucheon" to "부천",
        "ansan" to "안산",
        "anyang" to "안양",
        "changwon" to "창원",
        "cheongju" to "청주",
        "jeonju" to "전주",
        "cheonan" to "천안",
        "pohang" to "포항",
        "gimhae" to "김해",
        "jeju" to "제주",
        "jeju city" to "제주",
        "chuncheon" to "춘천",
        "wonju" to "원주",
        "gangneung" to "강릉",
        "yeosu" to "여수",
        "suncheon" to "순천",
        "mokpo" to "목포",
        "gyeongju" to "경주",
        "jinju" to "진주",
        "pyeongtaek" to "평택",
        "hwaseong" to "화성",
        "namyangju" to "남양주",
        "uijeongbu" to "의정부"
    )

    suspend fun fetchAndCacheWeather(context: Context): WidgetWeatherData? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val (lat, lon, city) = resolveLocationAndCity(appContext)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=1"

        val body = executeGet(url) ?: return@withContext null
        val weather = parseOpenMeteoWeather(body, city) ?: return@withContext null

        runCatching {
            UserPreferencesRepository(appContext).saveWidgetWeather(
                emoji = weather.emoji,
                summary = weather.toFullDisplayText(),
                shortSummary = weather.toShortDisplayText(),
                updatedAtMillis = weather.updatedAtMillis
            )
        }
        weather
    }

    private suspend fun resolveLocationAndCity(context: Context): Triple<Double, Double, String> {
        val lastKnown = runCatching { IntentHelpers.getBestLastKnownLocation(context) }.getOrNull()
        if (lastKnown != null) {
            val geocoded = reverseGeocodeCity(context, lastKnown.latitude, lastKnown.longitude)
            return Triple(lastKnown.latitude, lastKnown.longitude, geocoded ?: "내 위치")
        }

        val ipGeoJson = executeGet("https://ipwho.is/?fields=success,city,latitude,longitude")
        if (!ipGeoJson.isNullOrBlank()) {
            val parsedIp = runCatching {
                val obj = JSONObject(ipGeoJson)
                if (!obj.optBoolean("success", false)) null
                else {
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    val rawCity = obj.optString("city", "").trim()
                    if (lat.isNaN() || lon.isNaN()) null
                    else Triple(lat, lon, rawCity)
                }
            }.getOrNull()

            if (parsedIp != null) {
                val (lat, lon, rawCity) = parsedIp
                val localized = koreanCityAliasMap[rawCity.lowercase(Locale.ROOT)]
                    ?: reverseGeocodeCity(context, lat, lon)
                    ?: rawCity.takeIf { it.isNotBlank() }
                    ?: DEFAULT_CITY
                return Triple(lat, lon, localized)
            }
        }

        return Triple(DEFAULT_LAT, DEFAULT_LON, DEFAULT_CITY)
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeCity(context: Context, lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.KOREA)
        val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(2000L) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
        } ?: return null

        val candidate = address.locality
            ?: address.subAdminArea
            ?: address.adminArea
            ?: return null
        val cleaned = candidate
            .replace("특별시", "")
            .replace("광역시", "")
            .replace("특별자치시", "")
            .replace("특별자치도", "")
            .trim()
        return cleaned.ifBlank { candidate }
    }

    private fun executeGet(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SeniorHelperApp/1.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        }
    }.getOrNull()

    fun parseOpenMeteoWeather(
        json: String,
        locationName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): WidgetWeatherData? = runCatching {
        val root = JSONObject(json)
        val current = root.optJSONObject("current") ?: return null
        if (!current.has("temperature_2m")) return null
        val tempC = current.getDouble("temperature_2m").roundToInt()
        val wmoCode = current.optInt("weather_code", 0)
        val (condition, emoji) = mapWmoWeatherCode(wmoCode)

        val daily = root.optJSONObject("daily")
        val maxArr = daily?.optJSONArray("temperature_2m_max")
        val minArr = daily?.optJSONArray("temperature_2m_min")
        val highTemp = if (maxArr != null && maxArr.length() > 0 && !maxArr.isNull(0)) {
            maxArr.getDouble(0).roundToInt()
        } else {
            null
        }
        val lowTemp = if (minArr != null && minArr.length() > 0 && !minArr.isNull(0)) {
            minArr.getDouble(0).roundToInt()
        } else {
            null
        }

        WidgetWeatherData(
            locationName = locationName,
            temperatureC = tempC,
            highTempC = highTemp,
            lowTempC = lowTemp,
            conditionText = condition,
            emoji = emoji,
            updatedAtMillis = nowMillis
        )
    }.getOrNull()

    fun mapWmoWeatherCode(code: Int): Pair<String, String> = when (code) {
        0 -> "맑음" to "☀️"
        1, 2 -> "구름 조금" to "⛅"
        3 -> "흐림" to "☁️"
        45, 48 -> "안개" to "🌫️"
        in 51..57 -> "이슬비" to "🌦️"
        in 61..67, in 80..82 -> "비" to "🌧️"
        in 71..77, 85, 86 -> "눈" to "❄️"
        in 95..99 -> "천둥번개" to "⛈️"
        else -> "구름" to "🌤️"
    }
}

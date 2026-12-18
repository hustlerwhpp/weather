package ru.pogodafree.app.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.pogodafree.app.data.model.AirQuality
import ru.pogodafree.app.data.model.CurrentWeather
import ru.pogodafree.app.data.model.DailyForecast
import ru.pogodafree.app.data.model.HourlyForecast
import ru.pogodafree.app.data.model.SavedCity
import ru.pogodafree.app.data.model.WeatherData
import ru.pogodafree.app.util.WeatherFormatters
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val ruLocale = Locale("ru", "RU")

    suspend fun fetchWeather(city: SavedCity): Result<WeatherData> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildString {
                append("https://api.open-meteo.com/v1/forecast")
                append("?latitude=${city.latitude}&longitude=${city.longitude}")
                append("&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m")
                append("&minutely_15=precipitation")
                append("&hourly=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation_probability,precipitation,weather_code,wind_speed_10m,visibility,uv_index,dew_point_2m,is_day")
                append("&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max")
                append("&wind_speed_unit=ms")
                append("&timezone=auto")
                append("&forecast_days=10")
                append("&forecast_minutely_15=8")
            }

            val body = httpGet(url)
            val root = json.parseToJsonElement(body).jsonObject

            val currentObj = root["current"]!!.jsonObject
            val hourlyObj = root["hourly"]!!.jsonObject
            val dailyObj = root["daily"]!!.jsonObject

            val currentTimeStr = currentObj["time"]!!.jsonPrimitive.content
            val hourlyTimes = hourlyObj["time"]!!.jsonArray.map { it.jsonPrimitive.content }
            val startIdx = hourlyTimes.indexOfFirst { it >= currentTimeStr.take(13) }.coerceAtLeast(0)

            val hourlyVisibilityArr = hourlyObj["visibility"]?.jsonArray
            val hourlyUvArr = hourlyObj["uv_index"]?.jsonArray
            val hourlyDewArr = hourlyObj["dew_point_2m"]?.jsonArray

            val current = CurrentWeather(
                temperatureC = currentObj.double("temperature_2m"),
                feelsLikeC = currentObj.double("apparent_temperature"),
                weatherCode = currentObj.int("weather_code"),
                isDay = currentObj.int("is_day") == 1,
                humidity = currentObj.int("relative_humidity_2m"),
                windSpeedMs = currentObj.double("wind_speed_10m"),
                windGustsMs = currentObj.double("wind_gusts_10m"),
                windDirectionDeg = currentObj.int("wind_direction_10m"),
                pressureHpa = currentObj.double("surface_pressure"),
                cloudCover = currentObj.int("cloud_cover"),
                precipitationMm = currentObj.double("precipitation"),
                uvIndex = hourlyUvArr?.getOrNull(startIdx)?.jsonPrimitive?.doubleOrNull ?: 0.0,
                visibilityKm = (hourlyVisibilityArr?.getOrNull(startIdx)?.jsonPrimitive?.doubleOrNull ?: 10000.0) / 1000.0,
                dewPointC = hourlyDewArr?.getOrNull(startIdx)?.jsonPrimitive?.doubleOrNull ?: 0.0,
                timeIso = currentTimeStr
            )

            val hourlyTemps = hourlyObj["temperature_2m"]!!.jsonArray
            val hourlyFeels = hourlyObj["apparent_temperature"]!!.jsonArray
            val hourlyCodes = hourlyObj["weather_code"]!!.jsonArray
            val hourlyIsDay = hourlyObj["is_day"]!!.jsonArray
            val hourlyProb = hourlyObj["precipitation_probability"]!!.jsonArray
            val hourlyPrecip = hourlyObj["precipitation"]!!.jsonArray
            val hourlyWind = hourlyObj["wind_speed_10m"]!!.jsonArray
            val hourlyHum = hourlyObj["relative_humidity_2m"]!!.jsonArray

            val hourlyList = (startIdx until minOf(startIdx + 28, hourlyTimes.size)).map { idx ->
                val t = hourlyTimes[idx]
                HourlyForecast(
                    timeIso = t,
                    hourLabel = if (idx == startIdx) "Сейчас" else t.substringAfter("T").take(5),
                    temperatureC = hourlyTemps[idx].jsonPrimitive.doubleOrNull ?: 0.0,
                    feelsLikeC = hourlyFeels[idx].jsonPrimitive.doubleOrNull ?: 0.0,
                    weatherCode = hourlyCodes[idx].jsonPrimitive.intOrNull ?: 0,
                    isDay = (hourlyIsDay[idx].jsonPrimitive.intOrNull ?: 1) == 1,
                    precipitationProb = hourlyProb[idx].jsonPrimitive.intOrNull ?: 0,
                    precipitationMm = hourlyPrecip[idx].jsonPrimitive.doubleOrNull ?: 0.0,
                    windSpeedMs = hourlyWind[idx].jsonPrimitive.doubleOrNull ?: 0.0,
                    humidity = hourlyHum[idx].jsonPrimitive.intOrNull ?: 0
                )
            }

            // Build lookup for morning / day / evening / night temperatures
            val tempByHour = HashMap<String, Double>()
            for (i in hourlyTimes.indices) {
                val key = hourlyTimes[i].take(13) // yyyy-MM-ddTHH
                tempByHour[key] = hourlyTemps[i].jsonPrimitive.doubleOrNull ?: 0.0
            }

            val dailyDates = dailyObj["time"]!!.jsonArray.map { it.jsonPrimitive.content }
            val dailyCodes = dailyObj["weather_code"]!!.jsonArray
            val dailyMax = dailyObj["temperature_2m_max"]!!.jsonArray
            val dailyMin = dailyObj["temperature_2m_min"]!!.jsonArray
            val dailyProb = dailyObj["precipitation_probability_max"]!!.jsonArray
            val dailyPrecipSum = dailyObj["precipitation_sum"]!!.jsonArray
            val dailyWindMax = dailyObj["wind_speed_10m_max"]!!.jsonArray
            val dailyUvMax = dailyObj["uv_index_max"]!!.jsonArray
            val dailySunrise = dailyObj["sunrise"]!!.jsonArray
            val dailySunset = dailyObj["sunset"]!!.jsonArray

            val dailyList = dailyDates.indices.map { i ->
                val dateStr = dailyDates[i]
                val parsed = LocalDate.parse(dateStr)
                val dayName = when (i) {
                    0 -> "Сегодня"
                    1 -> "Завтра"
                    else -> parsed.dayOfWeek.getDisplayName(TextStyle.SHORT, ruLocale)
                        .replaceFirstChar { it.uppercase(ruLocale) }
                }
                val monthShort = parsed.month.getDisplayName(TextStyle.SHORT, ruLocale).trimEnd('.')
                val dateLabel = "${parsed.dayOfMonth} $monthShort"

                DailyForecast(
                    dateIso = dateStr,
                    dayName = dayName,
                    dateLabel = dateLabel,
                    weatherCode = dailyCodes[i].jsonPrimitive.intOrNull ?: 0,
                    tempMinC = dailyMin[i].jsonPrimitive.doubleOrNull ?: 0.0,
                    tempMaxC = dailyMax[i].jsonPrimitive.doubleOrNull ?: 0.0,
                    precipitationProbMax = dailyProb[i].jsonPrimitive.intOrNull ?: 0,
                    precipitationSumMm = dailyPrecipSum[i].jsonPrimitive.doubleOrNull ?: 0.0,
                    windSpeedMaxMs = dailyWindMax[i].jsonPrimitive.doubleOrNull ?: 0.0,
                    uvIndexMax = dailyUvMax[i].jsonPrimitive.doubleOrNull ?: 0.0,
                    sunriseIso = dailySunrise[i].jsonPrimitive.content,
                    sunsetIso = dailySunset[i].jsonPrimitive.content,
                    morningTempC = tempByHour["${dateStr}T09"],
                    dayTempC = tempByHour["${dateStr}T15"],
                    eveningTempC = tempByHour["${dateStr}T21"],
                    nightTempC = tempByHour["${dateStr}T03"]
                )
            }

            // Nowcast 15-min precipitation (next 2 hours)
            val nowcastMm = root["minutely_15"]?.jsonObject
                ?.get("precipitation")?.jsonArray
                ?.take(8)
                ?.map { it.jsonPrimitive.doubleOrNull ?: 0.0 }
                ?: hourlyList.take(2).flatMap { h -> List(4) { h.precipitationMm / 4.0 } }

            val airQuality = fetchAirQualitySafe(city.latitude, city.longitude)

            WeatherData(
                city = city,
                current = current,
                hourly = hourlyList,
                daily = dailyList,
                nowcastMm = nowcastMm,
                airQuality = airQuality
            )
        }
    }

    private fun fetchAirQualitySafe(lat: Double, lon: Double): AirQuality? = runCatching {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=$lat&longitude=$lon&current=european_aqi,pm10,pm2_5"
        val body = httpGet(url)
        val curr = json.parseToJsonElement(body).jsonObject["current"]!!.jsonObject
        val aqi = curr.int("european_aqi")
        val pm25 = curr.double("pm2_5")
        val pm10 = curr.double("pm10")
        val (title, advice) = WeatherFormatters.aqiInfo(aqi)
        AirQuality(
            europeanAqi = aqi,
            pm25 = pm25,
            pm10 = pm10,
            statusTitle = title,
            advice = advice
        )
    }.getOrNull()

    suspend fun searchCities(query: String): Result<List<SavedCity>> = withContext(Dispatchers.IO) {
        runCatching {
            if (query.trim().length < 2) return@runCatching emptyList()
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=12&language=ru&format=json"
            val body = httpGet(url)
            val root = json.parseToJsonElement(body).jsonObject
            val results = root["results"]?.jsonArray ?: return@runCatching emptyList()
            results.map { el ->
                val obj = el.jsonObject
                val id = obj.int("id").toString()
                SavedCity(
                    id = id,
                    name = obj["name"]?.jsonPrimitive?.content ?: "",
                    region = obj["admin1"]?.jsonPrimitive?.content ?: "",
                    country = obj["country"]?.jsonPrimitive?.content ?: "",
                    latitude = obj.double("latitude"),
                    longitude = obj.double("longitude")
                )
            }
        }
    }

    private fun httpGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "YasnayaPogoda-Android/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Ошибка сети: HTTP ${resp.code}")
            return resp.body?.string() ?: error("Пустой ответ сервера")
        }
    }

    private fun JsonObject.double(key: String): Double =
        this[key]?.jsonPrimitive?.doubleOrNull ?: 0.0

    private fun JsonObject.int(key: String): Int =
        this[key]?.jsonPrimitive?.intOrNull ?: 0
}

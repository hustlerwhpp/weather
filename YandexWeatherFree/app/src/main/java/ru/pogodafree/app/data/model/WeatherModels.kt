package ru.pogodafree.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedCity(
    val id: String,
    val name: String,
    val region: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false
)

enum class TempUnit(val label: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

enum class WindUnit(val label: String) {
    MS("м/с"),
    KMH("км/ч"),
    KNOTS("узл")
}

enum class PressureUnit(val label: String) {
    MMHG("мм рт. ст."),
    HPA("гПа")
}

enum class AppThemeMode(val label: String) {
    AUTO("По погоде"),
    DARK("Тёмная"),
    LIGHT("Светлая")
}

@Serializable
data class AppSettings(
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.MS,
    val pressureUnit: PressureUnit = PressureUnit.MMHG,
    val themeMode: AppThemeMode = AppThemeMode.AUTO
)

data class WeatherConditionInfo(
    val code: Int,
    val title: String,
    val emoji: String,
    val category: WeatherCategory
)

enum class WeatherCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDERSTORM
}

data class CurrentWeather(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val humidity: Int,
    val windSpeedMs: Double,
    val windGustsMs: Double,
    val windDirectionDeg: Int,
    val pressureHpa: Double,
    val cloudCover: Int,
    val precipitationMm: Double,
    val uvIndex: Double,
    val visibilityKm: Double,
    val dewPointC: Double,
    val timeIso: String
)

data class HourlyForecast(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipitationProb: Int,
    val precipitationMm: Double,
    val windSpeedMs: Double,
    val humidity: Int
)

data class DailyForecast(
    val dateIso: String,
    val dayName: String,
    val dateLabel: String,
    val weatherCode: Int,
    val tempMinC: Double,
    val tempMaxC: Double,
    val precipitationProbMax: Int,
    val precipitationSumMm: Double,
    val windSpeedMaxMs: Double,
    val uvIndexMax: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val morningTempC: Double?,
    val dayTempC: Double?,
    val eveningTempC: Double?,
    val nightTempC: Double?
)

data class AirQuality(
    val europeanAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val statusTitle: String,
    val advice: String
)

data class WeatherData(
    val city: SavedCity,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    val nowcastMm: List<Double>,
    val airQuality: AirQuality?,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

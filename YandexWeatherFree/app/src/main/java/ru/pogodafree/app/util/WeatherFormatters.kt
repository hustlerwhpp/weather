package ru.pogodafree.app.util

import ru.pogodafree.app.data.model.PressureUnit
import ru.pogodafree.app.data.model.TempUnit
import ru.pogodafree.app.data.model.WeatherCategory
import ru.pogodafree.app.data.model.WeatherConditionInfo
import ru.pogodafree.app.data.model.WindUnit
import kotlin.math.roundToInt

object WeatherFormatters {

    fun wmoInfo(code: Int, isDay: Boolean = true): WeatherConditionInfo = when (code) {
        0 -> WeatherConditionInfo(code, "Ясно", if (isDay) "☀️" else "🌙", WeatherCategory.CLEAR)
        1 -> WeatherConditionInfo(code, "Малооблачно", if (isDay) "🌤" else "🌙", WeatherCategory.PARTLY_CLOUDY)
        2 -> WeatherConditionInfo(code, "Переменная облачность", if (isDay) "⛅" else "☁️", WeatherCategory.PARTLY_CLOUDY)
        3 -> WeatherConditionInfo(code, "Пасмурно", "☁️", WeatherCategory.CLOUDY)
        45, 48 -> WeatherConditionInfo(code, "Туман", "🌫", WeatherCategory.FOG)
        51 -> WeatherConditionInfo(code, "Слабая морось", "🌦", WeatherCategory.DRIZZLE)
        53, 55 -> WeatherConditionInfo(code, "Морось", "🌧", WeatherCategory.DRIZZLE)
        56, 57 -> WeatherConditionInfo(code, "Ледяная морось", "🌧", WeatherCategory.DRIZZLE)
        61 -> WeatherConditionInfo(code, "Небольшой дождь", "🌦", WeatherCategory.RAIN)
        63 -> WeatherConditionInfo(code, "Дождь", "🌧", WeatherCategory.RAIN)
        65 -> WeatherConditionInfo(code, "Сильный дождь", "⛈", WeatherCategory.RAIN)
        66, 67 -> WeatherConditionInfo(code, "Ледяной дождь", "🌧", WeatherCategory.RAIN)
        71 -> WeatherConditionInfo(code, "Небольшой снег", "🌨", WeatherCategory.SNOW)
        73 -> WeatherConditionInfo(code, "Снег", "❄️", WeatherCategory.SNOW)
        75 -> WeatherConditionInfo(code, "Снегопад", "❄️", WeatherCategory.SNOW)
        77 -> WeatherConditionInfo(code, "Снежная крупа", "🌨", WeatherCategory.SNOW)
        80 -> WeatherConditionInfo(code, "Кратковременный дождь", "🌦", WeatherCategory.RAIN)
        81 -> WeatherConditionInfo(code, "Ливень", "🌧", WeatherCategory.RAIN)
        82 -> WeatherConditionInfo(code, "Сильный ливень", "⛈", WeatherCategory.RAIN)
        85, 86 -> WeatherConditionInfo(code, "Снежный ливень", "🌨", WeatherCategory.SNOW)
        95 -> WeatherConditionInfo(code, "Гроза", "⛈", WeatherCategory.THUNDERSTORM)
        96, 99 -> WeatherConditionInfo(code, "Гроза с градом", "⛈", WeatherCategory.THUNDERSTORM)
        else -> WeatherConditionInfo(code, "Облачно", "☁️", WeatherCategory.CLOUDY)
    }

    fun formatTemp(tempC: Double, unit: TempUnit, showPlus: Boolean = true): String {
        val value = if (unit == TempUnit.CELSIUS) tempC else tempC * 9.0 / 5.0 + 32.0
        val rounded = value.roundToInt()
        val sign = if (showPlus && rounded > 0) "+" else ""
        return "$sign$rounded°"
    }

    fun formatWind(speedMs: Double, unit: WindUnit): String = when (unit) {
        WindUnit.MS -> "${"%.1f".format(speedMs).replace('.', ',')} м/с"
        WindUnit.KMH -> "${(speedMs * 3.6).roundToInt()} км/ч"
        WindUnit.KNOTS -> "${(speedMs * 1.94384).roundToInt()} узл"
    }

    fun formatPressure(hpa: Double, unit: PressureUnit): String = when (unit) {
        PressureUnit.MMHG -> "${(hpa * 0.750062).roundToInt()} мм рт. ст."
        PressureUnit.HPA -> "${hpa.roundToInt()} гПа"
    }

    fun windDirectionLabel(deg: Int): String {
        val dirs = arrayOf("С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ")
        val idx = (((deg % 360) + 360) % 360 + 22) / 45 % 8
        return dirs[idx]
    }

    fun uvLabel(uv: Double): String = when {
        uv < 3 -> "Низкий"
        uv < 6 -> "Умеренный"
        uv < 8 -> "Высокий"
        uv < 11 -> "Очень высокий"
        else -> "Экстремальный"
    }

    fun pressureLabel(hpa: Double): String {
        val mmhg = hpa * 0.750062
        return when {
            mmhg < 745 -> "Пониженное"
            mmhg > 765 -> "Повышенное"
            else -> "Норма"
        }
    }

    fun nowcastSummary(mmList: List<Double>, weatherCode: Int): String {
        val info = wmoInfo(weatherCode)
        val precipWord = if (info.category == WeatherCategory.SNOW) "снег" else "дождь"
        if (mmList.isEmpty() || mmList.all { it < 0.05 }) {
            return "В ближайшие 2 часа осадков не ожидается"
        }
        val firstWet = mmList.indexOfFirst { it >= 0.05 }
        val lastWet = mmList.indexOfLast { it >= 0.05 }
        return when {
            firstWet == 0 && lastWet == mmList.lastIndex ->
                "Ближайшие 2 часа ожидается $precipWord"
            firstWet == 0 ->
                "Осадки закончатся примерно через ${(lastWet + 1) * 15} мин"
            else ->
                "Примерно через ${firstWet * 15} мин начнётся $precipWord"
        }
    }

    fun clothingAdvice(feelsLikeC: Double, windMs: Double, precipProb: Int, uv: Double): String {
        val base = when {
            feelsLikeC <= -20 -> "Очень холодно: тёплый пуховик, термобельё, шапка, шарф и варежки."
            feelsLikeC <= -10 -> "Морозно: зимняя куртка, шапка, перчатки и тёплая обувь."
            feelsLikeC <= -2 -> "Прохладно: утеплённая куртка, шапка и тёплый слой под низ."
            feelsLikeC <= 7 -> "Свежо: демисезонная куртка или пальто, толстовка."
            feelsLikeC <= 14 -> "Умеренно: лёгкая куртка, ветровка или плотный свитер."
            feelsLikeC <= 20 -> "Комфортно: лонгслив, худи или джинсовка."
            feelsLikeC <= 26 -> "Тепло: футболка, лёгкие брюки или шорты."
            else -> "Жарко: максимально лёгкая светлая одежда и вода с собой."
        }
        val extras = mutableListOf<String>()
        if (precipProb >= 45) extras.add("возьмите зонт")
        if (windMs >= 9.0) extras.add("ветрозащитный слой не помешает")
        if (uv >= 6.0) extras.add("солнцезащитные очки и SPF")
        return if (extras.isEmpty()) base else "$base Дополнительно: ${extras.joinToString(", ")}."
    }

    fun aqiInfo(aqi: Int): Pair<String, String> = when {
        aqi <= 20 -> "Отличное" to "Воздух чистый — идеальное время для прогулок и проветривания."
        aqi <= 40 -> "Хорошее" to "Качество воздуха комфортное для любых активностей."
        aqi <= 60 -> "Умеренное" to "Чувствительным людям стоит ограничить долгие нагрузки на улице."
        aqi <= 80 -> "Повышенное" to "Лучше сократить интенсивные тренировки на свежем воздухе."
        aqi <= 100 -> "Плохое" to "Рекомендуется держать окна закрытыми."
        else -> "Очень плохое" to "Избегайте длительного пребывания на улице."
    }
}

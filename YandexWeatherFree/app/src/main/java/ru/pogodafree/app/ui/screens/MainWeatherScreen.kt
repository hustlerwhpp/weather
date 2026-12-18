package ru.pogodafree.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pogodafree.app.data.model.DailyForecast
import ru.pogodafree.app.data.model.WeatherData
import ru.pogodafree.app.ui.WeatherUiState
import ru.pogodafree.app.ui.components.CardHeader
import ru.pogodafree.app.ui.components.GlassCard
import ru.pogodafree.app.ui.components.MetricTile
import ru.pogodafree.app.ui.components.NowcastBarChart
import ru.pogodafree.app.ui.components.SunArcChart
import ru.pogodafree.app.ui.components.TempRangeBar
import ru.pogodafree.app.ui.theme.WeatherPalette
import ru.pogodafree.app.util.WeatherFormatters
import kotlin.math.roundToInt

@Composable
fun MainWeatherScreen(
    state: WeatherUiState,
    palette: WeatherPalette,
    onRefresh: () -> Unit,
    onOpenCities: () -> Unit,
    onOpenRadar: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestGps: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.cardColor)
                    .clickable { onOpenCities() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "Город",
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = state.selectedCity.name,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRequestGps) {
                    Icon(Icons.Rounded.MyLocation, "GPS", tint = palette.textPrimary)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, "Обновить", tint = palette.textPrimary)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, "Настройки", tint = palette.textPrimary)
                }
            }
        }

        val weather = state.weather
        when {
            state.isLoading && weather == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = palette.textPrimary)
                        Spacer(Modifier.height(12.dp))
                        Text("Загружаем прогноз…", color = palette.textSecondary, fontSize = 14.sp)
                    }
                }
            }
            weather == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.error ?: "Нет данных о погоде",
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text("Повторить", color = Color(0xFF0F172A))
                        }
                    }
                }
            }
            else -> {
                WeatherContent(
                    data = weather,
                    state = state,
                    palette = palette,
                    onOpenRadar = onOpenRadar
                )
            }
        }
    }
}

@Composable
private fun WeatherContent(
    data: WeatherData,
    state: WeatherUiState,
    palette: WeatherPalette,
    onOpenRadar: () -> Unit
) {
    val settings = state.settings
    val curr = data.current
    val info = WeatherFormatters.wmoInfo(curr.weatherCode, curr.isDay)
    val today = data.daily.firstOrNull()
    val weekMin = data.daily.minOfOrNull { it.tempMinC } ?: 0.0
    val weekMax = data.daily.maxOfOrNull { it.tempMaxC } ?: 10.0

    var expandedDayIso by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Loading bar on refresh
        if (state.isLoading) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp)),
                    color = palette.accent,
                    trackColor = palette.cardColor
                )
            }
        }

        // HERO Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = info.emoji,
                        fontSize = 52.sp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = WeatherFormatters.formatTemp(curr.temperatureC, settings.tempUnit),
                        color = palette.textPrimary,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2).sp
                    )
                }
                Text(
                    text = info.title,
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("Ощущается как ")
                        append(WeatherFormatters.formatTemp(curr.feelsLikeC, settings.tempUnit))
                        if (today != null) {
                            append("  •  Днём ")
                            append(WeatherFormatters.formatTemp(today.tempMaxC, settings.tempUnit))
                            append(" / Ночью ")
                            append(WeatherFormatters.formatTemp(today.tempMinC, settings.tempUnit))
                        }
                    },
                    color = palette.textSecondary,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.cardColor)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Без рекламы • Open-Meteo",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Nowcast 2-Hour Precipitation Card (Yandex Weather signature!)
        item {
            GlassCard(palette = palette) {
                CardHeader(
                    title = "Осадки в ближайшие 2 часа",
                    palette = palette
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = WeatherFormatters.nowcastSummary(data.nowcastMm, curr.weatherCode),
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(10.dp))
                NowcastBarChart(mmValues = data.nowcastMm, palette = palette)
            }
        }

        // Hourly Forecast Strip
        item {
            GlassCard(palette = palette) {
                CardHeader(title = "Почасовой прогноз", subtitle = "24+ часов", palette = palette)
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(data.hourly) { hour ->
                        val hInfo = WeatherFormatters.wmoInfo(hour.weatherCode, hour.isDay)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(54.dp)
                        ) {
                            Text(
                                text = hour.hourLabel,
                                color = if (hour.hourLabel == "Сейчас") palette.accent else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (hour.hourLabel == "Сейчас") FontWeight.Bold else FontWeight.Normal
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(text = hInfo.emoji, fontSize = 22.sp)
                            Spacer(Modifier.height(4.dp))
                            if (hour.precipitationProb >= 15) {
                                Text(
                                    text = "${hour.precipitationProb}%",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(" ", fontSize = 11.sp)
                            }
                            Text(
                                text = WeatherFormatters.formatTemp(hour.temperatureC, settings.tempUnit),
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Radar Preview CTA Card
        item {
            GlassCard(
                palette = palette,
                modifier = Modifier.clickable { onOpenRadar() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = "Карта осадков",
                                tint = palette.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Карта осадков",
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Живой радар дождя и снега • RainViewer",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Text(
                        text = "Открыть →",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 10-Day Forecast Card with Yandex-style range bars
        item {
            GlassCard(palette = palette) {
                CardHeader(title = "Прогноз на 10 дней", palette = palette)
                Spacer(Modifier.height(10.dp))
                data.daily.forEachIndexed { idx, day ->
                    DayForecastRow(
                        day = day,
                        isToday = idx == 0,
                        currentTemp = if (idx == 0) curr.temperatureC else null,
                        weekMin = weekMin,
                        weekMax = weekMax,
                        palette = palette,
                        tempUnit = settings.tempUnit,
                        windUnit = settings.windUnit,
                        expanded = expandedDayIso == day.dateIso,
                        onToggle = {
                            expandedDayIso = if (expandedDayIso == day.dateIso) null else day.dateIso
                        }
                    )
                    if (idx < data.daily.lastIndex) {
                        HorizontalDivider(
                            color = palette.textSecondary.copy(alpha = 0.14f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Clothing Advice Card
        item {
            GlassCard(palette = palette) {
                CardHeader(title = "Что надеть", palette = palette)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = WeatherFormatters.clothingAdvice(
                        feelsLikeC = curr.feelsLikeC,
                        windMs = curr.windSpeedMs,
                        precipProb = today?.precipitationProbMax ?: 0,
                        uv = curr.uvIndex
                    ),
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // Details 2x3 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        title = "Ветер",
                        value = WeatherFormatters.formatWind(curr.windSpeedMs, settings.windUnit),
                        subtitle = "${WeatherFormatters.windDirectionLabel(curr.windDirectionDeg)} • порывы ${WeatherFormatters.formatWind(curr.windGustsMs, settings.windUnit)}",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Влажность",
                        value = "${curr.humidity}%",
                        subtitle = "Точка росы ${WeatherFormatters.formatTemp(curr.dewPointC, settings.tempUnit)}",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        title = "Давление",
                        value = WeatherFormatters.formatPressure(curr.pressureHpa, settings.pressureUnit),
                        subtitle = WeatherFormatters.pressureLabel(curr.pressureHpa),
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "УФ-индекс",
                        value = "${curr.uvIndex.roundToInt()}",
                        subtitle = WeatherFormatters.uvLabel(curr.uvIndex),
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        title = "Видимость",
                        value = "${"%.1f".format(curr.visibilityKm).replace('.', ',')} км",
                        subtitle = if (curr.visibilityKm >= 10) "Отличная" else "Снижена",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Облачность",
                        value = "${curr.cloudCover}%",
                        subtitle = if (curr.precipitationMm > 0) "Осадки ${curr.precipitationMm} мм" else "Сухо",
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Sun Arc Card
        if (today != null) {
            item {
                GlassCard(palette = palette) {
                    CardHeader(title = "Солнце и световой день", palette = palette)
                    Spacer(Modifier.height(8.dp))
                    SunArcChart(
                        sunriseIso = today.sunriseIso,
                        sunsetIso = today.sunsetIso,
                        currentIso = curr.timeIso,
                        palette = palette
                    )
                }
            }
        }

        // Air Quality Card
        data.airQuality?.let { aqi ->
            item {
                GlassCard(palette = palette) {
                    CardHeader(title = "Качество воздуха", subtitle = "EU AQI", palette = palette)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${aqi.europeanAqi}",
                            color = palette.textPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Column {
                            Text(
                                text = aqi.statusTitle,
                                color = palette.accent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "PM2.5: ${"%.1f".format(aqi.pm25)} • PM10: ${"%.1f".format(aqi.pm10)} мкг/м³",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = aqi.advice,
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DayForecastRow(
    day: DailyForecast,
    isToday: Boolean,
    currentTemp: Double?,
    weekMin: Double,
    weekMax: Double,
    palette: WeatherPalette,
    tempUnit: ru.pogodafree.app.data.model.TempUnit,
    windUnit: ru.pogodafree.app.data.model.WindUnit,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val info = WeatherFormatters.wmoInfo(day.weatherCode)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.width(86.dp)) {
                Text(
                    text = day.dayName,
                    color = if (isToday) palette.accent else palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                )
                Text(
                    text = day.dateLabel,
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.width(56.dp)
            ) {
                Text(info.emoji, fontSize = 20.sp)
                if (day.precipitationProbMax >= 20) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${day.precipitationProbMax}%",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = WeatherFormatters.formatTemp(day.tempMinC, tempUnit),
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.width(34.dp),
                    textAlign = TextAlign.End
                )
                TempRangeBar(
                    dayMin = day.tempMinC,
                    dayMax = day.tempMaxC,
                    weekMin = weekMin,
                    weekMax = weekMax,
                    currentTemp = currentTemp
                )
                Text(
                    text = WeatherFormatters.formatTemp(day.tempMaxC, tempUnit),
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(34.dp)
                )
            }

            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.16f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DayPartChip("Утром", day.morningTempC, tempUnit, palette)
                    DayPartChip("Днём", day.dayTempC, tempUnit, palette)
                    DayPartChip("Вечером", day.eveningTempC, tempUnit, palette)
                    DayPartChip("Ночью", day.nightTempC, tempUnit, palette)
                }
                Text(
                    text = "${info.title} • Ветер до ${WeatherFormatters.formatWind(day.windSpeedMaxMs, windUnit)} • Осадки ${"%.1f".format(day.precipitationSumMm)} мм • УФ ${day.uvIndexMax.roundToInt()}",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun DayPartChip(
    label: String,
    tempC: Double?,
    tempUnit: ru.pogodafree.app.data.model.TempUnit,
    palette: WeatherPalette
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = palette.textSecondary, fontSize = 11.sp)
        Text(
            text = tempC?.let { WeatherFormatters.formatTemp(it, tempUnit) } ?: "—",
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

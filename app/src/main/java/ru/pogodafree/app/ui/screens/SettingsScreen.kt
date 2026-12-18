package ru.pogodafree.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pogodafree.app.data.model.AppSettings
import ru.pogodafree.app.data.model.AppThemeMode
import ru.pogodafree.app.data.model.PressureUnit
import ru.pogodafree.app.data.model.TempUnit
import ru.pogodafree.app.data.model.WindUnit
import ru.pogodafree.app.ui.components.CardHeader
import ru.pogodafree.app.ui.components.GlassCard
import ru.pogodafree.app.ui.theme.WeatherPalette

@Composable
fun SettingsScreen(
    settings: AppSettings,
    palette: WeatherPalette,
    onUpdateSettings: (AppSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Настройки",
            color = palette.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        GlassCard(palette = palette) {
            CardHeader(title = "Температура", palette = palette)
            Spacer(Modifier.height(10.dp))
            SegmentedChoiceRow(
                options = TempUnit.entries,
                selected = settings.tempUnit,
                label = { it.label },
                palette = palette,
                onSelect = { onUpdateSettings(settings.copy(tempUnit = it)) }
            )
        }

        GlassCard(palette = palette) {
            CardHeader(title = "Скорость ветра", palette = palette)
            Spacer(Modifier.height(10.dp))
            SegmentedChoiceRow(
                options = WindUnit.entries,
                selected = settings.windUnit,
                label = { it.label },
                palette = palette,
                onSelect = { onUpdateSettings(settings.copy(windUnit = it)) }
            )
        }

        GlassCard(palette = palette) {
            CardHeader(title = "Давление", palette = palette)
            Spacer(Modifier.height(10.dp))
            SegmentedChoiceRow(
                options = PressureUnit.entries,
                selected = settings.pressureUnit,
                label = { it.label },
                palette = palette,
                onSelect = { onUpdateSettings(settings.copy(pressureUnit = it)) }
            )
        }

        GlassCard(palette = palette) {
            CardHeader(title = "Оформление", palette = palette)
            Spacer(Modifier.height(10.dp))
            SegmentedChoiceRow(
                options = AppThemeMode.entries,
                selected = settings.themeMode,
                label = { it.label },
                palette = palette,
                onSelect = { onUpdateSettings(settings.copy(themeMode = it)) }
            )
        }

        GlassCard(palette = palette) {
            CardHeader(title = "О приложении", palette = palette)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Ясная Погода v1.0.0",
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Полностью без рекламы, баннеров, трекеров и подписок. Работает на Android 10+.

Источники данных:
• Прогноз и качество воздуха: Open-Meteo API
• Живой радар осадков: RainViewer API
• Подложка карты: OpenStreetMap / CARTO",
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun <T> SegmentedChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    palette: WeatherPalette,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.16f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) palette.accent else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(item),
                    color = if (isSelected) Color(0xFF0F172A) else palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

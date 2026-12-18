package ru.pogodafree.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import ru.pogodafree.app.data.model.AppThemeMode
import ru.pogodafree.app.data.model.WeatherCategory
import ru.pogodafree.app.util.WeatherFormatters

data class WeatherPalette(
    val backgroundBrush: Brush,
    val cardColor: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val isDark: Boolean
)

fun buildWeatherPalette(
    weatherCode: Int?,
    isDay: Boolean,
    themeMode: AppThemeMode
): WeatherPalette {
    val forceLight = themeMode == AppThemeMode.LIGHT
    val forceDark = themeMode == AppThemeMode.DARK

    val category = weatherCode?.let { WeatherFormatters.wmoInfo(it, isDay).category }
        ?: WeatherCategory.CLEAR

    if (forceLight) {
        return WeatherPalette(
            backgroundBrush = Brush.verticalGradient(
                listOf(Color(0xFF4F8DF7), Color(0xFF8AB8FA), Color(0xFFDCEBFF))
            ),
            cardColor = Color(0xD9FFFFFF),
            cardBorder = Color(0x33000000),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            accent = Color(0xFF2563EB),
            isDark = false
        )
    }

    if (forceDark) {
        return WeatherPalette(
            backgroundBrush = Brush.verticalGradient(
                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF090D16))
            ),
            cardColor = Color(0x331E293B),
            cardBorder = Color(0x28FFFFFF),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xB3CBD5E1),
            accent = Color(0xFF60A5FA),
            isDark = true
        )
    }

    val colors = when {
        !isDay -> listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF2B3A67))
        category == WeatherCategory.CLEAR -> listOf(Color(0xFF1D6FE0), Color(0xFF3E95F7), Color(0xFF75B8FF))
        category == WeatherCategory.PARTLY_CLOUDY -> listOf(Color(0xFF2B6CB0), Color(0xFF4A90D9), Color(0xFF7EADE0))
        category == WeatherCategory.CLOUDY || category == WeatherCategory.FOG ->
            listOf(Color(0xFF3B4A5E), Color(0xFF56687E), Color(0xFF6E8095))
        category == WeatherCategory.RAIN || category == WeatherCategory.DRIZZLE ->
            listOf(Color(0xFF23354D), Color(0xFF354F6B), Color(0xFF4B6B8A))
        category == WeatherCategory.SNOW ->
            listOf(Color(0xFF3F5B78), Color(0xFF6281A0), Color(0xFF8AA6C1))
        category == WeatherCategory.THUNDERSTORM ->
            listOf(Color(0xFF1A1C2C), Color(0xFF2C314E), Color(0xFF3E4569))
        else -> listOf(Color(0xFF1E3A5F), Color(0xFF2E5B8C), Color(0xFF487EB0))
    }

    return WeatherPalette(
        backgroundBrush = Brush.verticalGradient(colors),
        cardColor = Color(0x28FFFFFF),
        cardBorder = Color(0x33FFFFFF),
        textPrimary = Color.White,
        textSecondary = Color(0xC8FFFFFF),
        accent = Color(0xFFFFD43B),
        isDark = true
    )
}

@Composable
fun WeatherAppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF60A5FA),
            secondary = Color(0xFFFFD43B),
            background = Color(0xFF0F172A),
            surface = Color(0xFF1E293B)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2563EB),
            secondary = Color(0xFFF59E0B),
            background = Color(0xFFF8FAFC),
            surface = Color.White
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}

package ru.pogodafree.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import ru.pogodafree.app.ui.WeatherViewModel
import ru.pogodafree.app.ui.screens.CitiesScreen
import ru.pogodafree.app.ui.screens.MainWeatherScreen
import ru.pogodafree.app.ui.screens.RadarMapScreen
import ru.pogodafree.app.ui.screens.SettingsScreen
import ru.pogodafree.app.ui.theme.WeatherAppTheme
import ru.pogodafree.app.ui.theme.buildWeatherPalette

private enum class AppTab(val label: String, val icon: ImageVector) {
    WEATHER("Погода", Icons.Rounded.WbSunny),
    RADAR("Радар", Icons.Rounded.Map),
    CITIES("Города", Icons.Rounded.LocationCity),
    SETTINGS("Настройки", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: WeatherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val context = LocalContext.current
            var activeTab by remember { mutableStateOf(AppTab.WEATHER) }

            val palette = buildWeatherPalette(
                weatherCode = state.weather?.current?.weatherCode,
                isDay = state.weather?.current?.isDay ?: true,
                themeMode = state.settings.themeMode
            )

            @SuppressLint("MissingPermission")
            fun fetchLocationNow() {
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) viewModel.applyGpsLocation(loc)
                }
            }

            val locationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val granted = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
                    perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
                if (granted) fetchLocationNow()
            }

            fun requestGps() {
                val hasFine = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    fetchLocationNow()
                } else {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            }

            WeatherAppTheme(darkTheme = palette.isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.backgroundBrush)
                ) {
                    when (activeTab) {
                        AppTab.WEATHER -> MainWeatherScreen(
                            state = state,
                            palette = palette,
                            onRefresh = { viewModel.refresh() },
                            onOpenCities = { activeTab = AppTab.CITIES },
                            onOpenRadar = { activeTab = AppTab.RADAR },
                            onOpenSettings = { activeTab = AppTab.SETTINGS },
                            onRequestGps = ::requestGps
                        )
                        AppTab.RADAR -> RadarMapScreen(
                            city = state.selectedCity,
                            palette = palette
                        )
                        AppTab.CITIES -> CitiesScreen(
                            state = state,
                            palette = palette,
                            onQueryChange = { viewModel.onSearchQueryChange(it) },
                            onClearSearch = { viewModel.clearSearch() },
                            onSelectCity = {
                                viewModel.selectCity(it)
                                activeTab = AppTab.WEATHER
                            },
                            onRemoveCity = { viewModel.removeCity(it) }
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            settings = state.settings,
                            palette = palette,
                            onUpdateSettings = { viewModel.updateSettings(it) }
                        )
                    }

                    // Bottom Glass Navigation Bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    if (palette.isDark) Color(0xCC0F172A) else Color(0xE6FFFFFF)
                                )
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) palette.accent else palette.textSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = tab.label,
                                        color = if (selected) palette.accent else palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

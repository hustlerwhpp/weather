package ru.pogodafree.app.ui

import android.app.Application
import android.content.Context
import android.location.Geocoder
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.pogodafree.app.data.PreferencesManager
import ru.pogodafree.app.data.model.AppSettings
import ru.pogodafree.app.data.model.SavedCity
import ru.pogodafree.app.data.model.WeatherData
import ru.pogodafree.app.data.repository.WeatherRepository
import ru.pogodafree.app.util.WeatherFormatters
import ru.pogodafree.app.widget.WeatherWidgetProvider
import java.util.Locale

data class WeatherUiState(
    val isLoading: Boolean = false,
    val weather: WeatherData? = null,
    val error: String? = null,
    val savedCities: List<SavedCity> = PreferencesManager.PRESET_CITIES,
    val cityTemps: Map<String, Double> = emptyMap(),
    val selectedCity: SavedCity = PreferencesManager.DEFAULT_CITY,
    val settings: AppSettings = AppSettings(),
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<SavedCity> = emptyList(),
    val searchError: String? = null
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository()
    private val prefs = PreferencesManager(application)

    private val _uiState = MutableStateFlow(WeatherUiState(isLoading = true))
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                prefs.citiesFlow,
                prefs.selectedCityIdFlow,
                prefs.settingsFlow
            ) { cities, selectedId, settings ->
                Triple(cities, selectedId, settings)
            }.collect { (cities, selectedId, settings) ->
                val activeCity = cities.firstOrNull { it.id == selectedId } ?: cities.first()
                val cityChanged = activeCity.id != _uiState.value.selectedCity.id || _uiState.value.weather == null
                _uiState.update {
                    it.copy(
                        savedCities = cities,
                        selectedCity = activeCity,
                        settings = settings
                    )
                }
                if (cityChanged) {
                    loadWeatherFor(activeCity)
                }
            }
        }
    }

    fun refresh() {
        loadWeatherFor(_uiState.value.selectedCity)
    }

    fun loadWeatherFor(city: SavedCity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = repository.fetchWeather(city)
            result.onSuccess { data ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        weather = data,
                        error = null,
                        cityTemps = state.cityTemps + (city.id to data.current.temperatureC)
                    )
                }
                updateHomeWidget(data, _uiState.value.settings)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = err.message ?: "Не удалось загрузить погоду. Проверьте интернет."
                    )
                }
            }
        }
    }

    fun selectCity(city: SavedCity) {
        viewModelScope.launch {
            val existing = _uiState.value.savedCities
            if (existing.none { it.id == city.id }) {
                prefs.saveCities(existing + city)
            }
            prefs.selectCity(city.id)
        }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch {
            val current = _uiState.value.savedCities
            if (current.size <= 1) return@launch
            val updated = current.filterNot { it.id == cityId }
            prefs.saveCities(updated)
            if (_uiState.value.selectedCity.id == cityId) {
                prefs.selectCity(updated.first().id)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            _uiState.update { it.copy(isSearching = true) }
            repository.searchCities(query)
                .onSuccess { list ->
                    _uiState.update { it.copy(searchResults = list, isSearching = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchError = err.message ?: "Ошибка поиска города"
                        )
                    }
                }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), isSearching = false) }
    }

    fun updateSettings(settings: AppSettings) {
        viewModelScope.launch {
            prefs.saveSettings(settings)
            _uiState.value.weather?.let { updateHomeWidget(it, settings) }
        }
    }

    fun applyGpsLocation(location: Location) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    val list = Geocoder(getApplication(), Locale("ru", "RU"))
                        .getFromLocation(location.latitude, location.longitude, 1)
                    list?.firstOrNull()?.locality
                        ?: list?.firstOrNull()?.subAdminArea
                        ?: "Моё место"
                }.getOrDefault("Моё место")
            }
            val gpsCity = SavedCity(
                id = "gps_current",
                name = name,
                region = "По GPS",
                country = "",
                latitude = location.latitude,
                longitude = location.longitude,
                isCurrentLocation = true
            )
            val others = prefs.citiesFlow.first().filterNot { it.id == "gps_current" }
            prefs.saveCities(listOf(gpsCity) + others)
            prefs.selectCity(gpsCity.id)
        }
    }

    private fun updateHomeWidget(data: WeatherData, settings: AppSettings) {
        val ctx = getApplication<Application>()
        val sp = ctx.getSharedPreferences("widget_weather_cache", Context.MODE_PRIVATE)
        val info = WeatherFormatters.wmoInfo(data.current.weatherCode, data.current.isDay)
        sp.edit()
            .putString("city", data.city.name)
            .putString("temp", WeatherFormatters.formatTemp(data.current.temperatureC, settings.tempUnit))
            .putString("condition", "${info.emoji} ${info.title}")
            .putString("feels", "Ощущается как ${WeatherFormatters.formatTemp(data.current.feelsLikeC, settings.tempUnit)}")
            .apply()
        WeatherWidgetProvider.updateAllWidgets(ctx)
    }
}

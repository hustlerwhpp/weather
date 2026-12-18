package ru.pogodafree.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.pogodafree.app.data.model.AppSettings
import ru.pogodafree.app.data.model.SavedCity

private val Context.dataStore by preferencesDataStore(name = "weather_prefs")

class PreferencesManager(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val KEY_CITIES = stringPreferencesKey("saved_cities_json")
        private val KEY_SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        private val KEY_SETTINGS = stringPreferencesKey("app_settings_json")

        val DEFAULT_CITY = SavedCity(
            id = "novosibirsk",
            name = "Новосибирск",
            region = "Новосибирская область",
            country = "Россия",
            latitude = 55.0415,
            longitude = 82.9346
        )

        val PRESET_CITIES = listOf(
            DEFAULT_CITY,
            SavedCity(
                id = "moscow",
                name = "Москва",
                region = "Москва",
                country = "Россия",
                latitude = 55.7558,
                longitude = 37.6173
            )
        )
    }

    val citiesFlow: Flow<List<SavedCity>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_CITIES]
        if (raw.isNullOrBlank()) PRESET_CITIES
        else runCatching { json.decodeFromString<List<SavedCity>>(raw) }
            .getOrDefault(PRESET_CITIES)
            .ifEmpty { PRESET_CITIES }
    }

    val selectedCityIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_CITY_ID] ?: DEFAULT_CITY.id
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_SETTINGS]
        if (raw.isNullOrBlank()) AppSettings()
        else runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    suspend fun saveCities(cities: List<SavedCity>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CITIES] = json.encodeToString(cities)
        }
    }

    suspend fun selectCity(cityId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_CITY_ID] = cityId
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SETTINGS] = json.encodeToString(settings)
        }
    }
}

package ru.pogodafree.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pogodafree.app.data.model.SavedCity
import ru.pogodafree.app.ui.WeatherUiState
import ru.pogodafree.app.ui.components.GlassCard
import ru.pogodafree.app.ui.theme.WeatherPalette
import ru.pogodafree.app.util.WeatherFormatters

@Composable
fun CitiesScreen(
    state: WeatherUiState,
    palette: WeatherPalette,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectCity: (SavedCity) -> Unit,
    onRemoveCity: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Мои города",
            color = palette.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Поиск города (например, Казань)", color = palette.textSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = palette.textSecondary) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = onClearSearch) {
                        Icon(Icons.Rounded.Close, "Очистить", tint = palette.textSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.cardBorder,
                focusedContainerColor = palette.cardColor,
                unfocusedContainerColor = palette.cardColor
            )
        )

        Spacer(Modifier.height(12.dp))

        if (state.isSearching) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = palette.accent,
                    modifier = Modifier
                        .height(18.dp)
                        .width(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Ищем город…", color = palette.textSecondary, fontSize = 13.sp)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.searchQuery.trim().length >= 2) {
                items(state.searchResults, key = { "res_${it.id}" }) { city ->
                    GlassCard(
                        palette = palette,
                        modifier = Modifier.clickable {
                            onSelectCity(city)
                            onClearSearch()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = city.name,
                                    color = palette.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = listOf(city.region, city.country).filter { it.isNotBlank() }.joinToString(", "),
                                    color = palette.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(Icons.Rounded.Add, "Добавить", tint = palette.accent)
                        }
                    }
                }
            } else {
                items(state.savedCities, key = { it.id }) { city ->
                    val isSelected = city.id == state.selectedCity.id
                    val cachedTemp = state.cityTemps[city.id]
                    GlassCard(
                        palette = palette,
                        modifier = Modifier.clickable { onSelectCity(city) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (city.isCurrentLocation || isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = if (isSelected) palette.accent else palette.textSecondary,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = city.name,
                                        color = palette.textPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = listOf(city.region, city.country).filter { it.isNotBlank() }.joinToString(", "),
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (cachedTemp != null) {
                                    Text(
                                        text = WeatherFormatters.formatTemp(cachedTemp, state.settings.tempUnit),
                                        color = palette.textPrimary,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Light,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                if (state.savedCities.size > 1) {
                                    IconButton(onClick = { onRemoveCity(city.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Удалить",
                                            tint = palette.textSecondary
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
}

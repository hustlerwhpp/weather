package ru.pogodafree.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ru.pogodafree.app.data.model.SavedCity
import ru.pogodafree.app.ui.theme.WeatherPalette

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RadarMapScreen(
    city: SavedCity,
    palette: WeatherPalette
) {
    val html = buildRadarHtml(city.latitude, city.longitude, city.name)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Карта осадков",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${city.name} • RainViewer радар в реальном времени",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, bottom = 84.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0F172A))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        loadDataWithBaseURL("https://pogodafree.local/", html, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    webView.evaluateJavascript("if(window.recenter){window.recenter(${city.latitude},${city.longitude});}", null)
                }
            )
        }
    }
}

private fun buildRadarHtml(lat: Double, lon: Double, cityName: String): String = """
<!DOCTYPE html>
<html lang="ru">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
  html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #0f172a; font-family: sans-serif; }
  .controls {
    position: fixed; left: 12px; right: 12px; bottom: 14px; z-index: 999;
    background: rgba(15, 23, 42, 0.88); border: 1px solid rgba(255,255,255,0.16);
    border-radius: 16px; padding: 10px 12px; color: #f8fafc;
    display: flex; align-items: center; gap: 10px; backdrop-filter: blur(8px);
  }
  .btn {
    border: none; border-radius: 999px; background: #ffd43b; color: #0f172a;
    font-weight: 700; padding: 8px 14px; font-size: 13px; cursor: pointer;
  }
  #timeLabel { font-size: 12px; min-width: 72px; color: #e2e8f0; }
  input[type=range] { flex: 1; accent-color: #38bdf8; }
  .badge {
    position: fixed; top: 12px; right: 12px; z-index: 999;
    background: rgba(15,23,42,0.82); color: #e2e8f0; padding: 6px 10px;
    border-radius: 10px; font-size: 11px; border: 1px solid rgba(255,255,255,0.14);
  }
</style>
</head>
<body>
<div id="map"></div>
<div class="badge" id="statusBadge">Загрузка радара…</div>
<div class="controls">
  <button class="btn" id="playBtn">▶</button>
  <input type="range" id="slider" min="0" max="0" value="0" />
  <span id="timeLabel">--:--</span>
</div>
<script>
  const map = L.map('map', { zoomControl: false }).setView([$lat, $lon], 8);
  L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
    attribution: '&copy; OpenStreetMap &copy; CARTO',
    maxZoom: 18
  }).addTo(map);

  const marker = L.circleMarker([$lat, $lon], {
    radius: 7, color: '#ffd43b', fillColor: '#ffd43b', fillOpacity: 0.9
  }).addTo(map).bindTooltip("$cityName");

  window.recenter = function(newLat, newLon) {
    map.setView([newLat, newLon], 8);
    marker.setLatLng([newLat, newLon]);
  };

  let frames = [];
  let layers = {};
  let current = 0;
  let timer = null;

  const slider = document.getElementById('slider');
  const timeLabel = document.getElementById('timeLabel');
  const playBtn = document.getElementById('playBtn');
  const badge = document.getElementById('statusBadge');

  function showFrame(idx) {
    if (!frames.length) return;
    current = (idx + frames.length) % frames.length;
    const f = frames[current];
    Object.values(layers).forEach(l => l.setOpacity(0));
    if (!layers[f.path]) {
      layers[f.path] = L.tileLayer(
        'https://tilecache.rainviewer.com' + f.path + '/256/{z}/{x}/{y}/2/1_1.png',
        { opacity: 0, maxZoom: 12 }
      ).addTo(map);
    }
    layers[f.path].setOpacity(0.68);
    const d = new Date(f.time * 1000);
    const hh = String(d.getHours()).padStart(2, '0');
    const mm = String(d.getMinutes()).padStart(2, '0');
    timeLabel.textContent = (f.nowcast ? 'Прогноз ' : '') + hh + ':' + mm;
    slider.value = current;
  }

  function togglePlay() {
    if (timer) {
      clearInterval(timer);
      timer = null;
      playBtn.textContent = '▶';
    } else {
      playBtn.textContent = '❚❚';
      timer = setInterval(() => showFrame(current + 1), 650);
    }
  }

  playBtn.addEventListener('click', togglePlay);
  slider.addEventListener('input', e => showFrame(parseInt(e.target.value, 10)));

  fetch('https://api.rainviewer.com/public/weather-maps.json')
    .then(r => r.json())
    .then(data => {
      const past = (data.radar && data.radar.past) || [];
      const nowcast = ((data.radar && data.radar.nowcast) || []).map(x => ({...x, nowcast: true}));
      frames = past.concat(nowcast);
      if (!frames.length) {
        badge.textContent = 'Нет данных радара';
        return;
      }
      slider.max = frames.length - 1;
      showFrame(past.length > 0 ? past.length - 1 : 0);
      badge.textContent = 'Радар активен • без рекламы';
    })
    .catch(() => {
      badge.textContent = 'Не удалось загрузить радар';
    });
</script>
</body>
</html>
"""

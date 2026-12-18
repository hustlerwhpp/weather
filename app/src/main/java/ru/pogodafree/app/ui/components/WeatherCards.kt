package ru.pogodafree.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pogodafree.app.ui.theme.WeatherPalette
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassCard(
    palette: WeatherPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.cardColor)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(22.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun CardHeader(title: String, subtitle: String? = null, palette: WeatherPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun NowcastBarChart(
    mmValues: List<Double>,
    palette: WeatherPalette,
    modifier: Modifier = Modifier
) {
    val maxVal = (mmValues.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val count = mmValues.size.coerceAtLeast(1)
            val gap = 8.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val baselineY = size.height - 6.dp.toPx()

            // Baseline
            drawLine(
                color = palette.textSecondary.copy(alpha = 0.35f),
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 2f
            )

            mmValues.forEachIndexed { i, mm ->
                val ratio = (mm / maxVal).toFloat().coerceIn(0f, 1f)
                val barHeight = if (mm >= 0.05) (ratio * (baselineY - 8f)).coerceAtLeast(10f) else 4f
                val x = i * (barWidth + gap)
                val color = if (mm >= 0.05) {
                    Color(0xFF38BDF8)
                } else {
                    palette.textSecondary.copy(alpha = 0.25f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, baselineY - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Сейчас", color = palette.textSecondary, fontSize = 11.sp)
            Text("+1 ч", color = palette.textSecondary, fontSize = 11.sp)
            Text("+2 ч", color = palette.textSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
fun TempRangeBar(
    dayMin: Double,
    dayMax: Double,
    weekMin: Double,
    weekMax: Double,
    currentTemp: Double? = null,
    modifier: Modifier = Modifier
) {
    val span = (weekMax - weekMin).coerceAtLeast(1.0)
    val startFrac = ((dayMin - weekMin) / span).toFloat().coerceIn(0f, 1f)
    val endFrac = ((dayMax - weekMin) / span).toFloat().coerceIn(startFrac + 0.06f, 1f)

    Canvas(
        modifier = modifier
            .height(6.dp)
            .width(96.dp)
    ) {
        // Track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            size = size,
            cornerRadius = CornerRadius(size.height / 2, size.height / 2)
        )
        val xStart = startFrac * size.width
        val xEnd = endFrac * size.width
        val barBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFFFACC15), Color(0xFFFB923C)),
            startX = xStart,
            endX = xEnd
        )
        drawRoundRect(
            brush = barBrush,
            topLeft = Offset(xStart, 0f),
            size = Size((xEnd - xStart).coerceAtLeast(size.height), size.height),
            cornerRadius = CornerRadius(size.height / 2, size.height / 2)
        )
        if (currentTemp != null) {
            val dotFrac = ((currentTemp - weekMin) / span).toFloat().coerceIn(0f, 1f)
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = Offset(dotFrac * size.width, size.height / 2)
            )
        }
    }
}

@Composable
fun SunArcChart(
    sunriseIso: String,
    sunsetIso: String,
    currentIso: String,
    palette: WeatherPalette
) {
    val sunriseMin = parseMinutes(sunriseIso)
    val sunsetMin = parseMinutes(sunsetIso)
    val currentMin = parseMinutes(currentIso)
    val daylight = (sunsetMin - sunriseMin).coerceAtLeast(1)
    val progress = ((currentMin - sunriseMin).toFloat() / daylight.toFloat()).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            val padX = 24.dp.toPx()
            val radius = (size.width - padX * 2) / 2f
            val center = Offset(size.width / 2f, size.height - 10.dp.toPx())
            val effectiveR = radius.coerceAtMost(size.height - 20.dp.toPx())

            // Horizon line
            drawLine(
                color = palette.textSecondary.copy(alpha = 0.3f),
                start = Offset(padX, center.y),
                end = Offset(size.width - padX, center.y),
                strokeWidth = 2f
            )

            // Full arc
            val bgPath = Path()
            for (step in 0..40) {
                val angle = PI - (PI * step / 40.0)
                val x = center.x + effectiveR * cos(angle).toFloat()
                val y = center.y - effectiveR * sin(angle).toFloat()
                if (step == 0) bgPath.moveTo(x, y) else bgPath.lineTo(x, y)
            }
            drawPath(
                path = bgPath,
                color = palette.textSecondary.copy(alpha = 0.28f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Progress arc
            val progPath = Path()
            val maxStep = (progress * 40).toInt().coerceAtLeast(1)
            for (step in 0..maxStep) {
                val angle = PI - (PI * step / 40.0)
                val x = center.x + effectiveR * cos(angle).toFloat()
                val y = center.y - effectiveR * sin(angle).toFloat()
                if (step == 0) progPath.moveTo(x, y) else progPath.lineTo(x, y)
            }
            drawPath(
                path = progPath,
                color = Color(0xFFFACC15),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Sun dot
            val sunAngle = PI - (PI * progress)
            val sunX = center.x + effectiveR * cos(sunAngle).toFloat()
            val sunY = center.y - effectiveR * sin(sunAngle).toFloat()
            drawCircle(
                color = Color(0x44FACC15),
                radius = 12.dp.toPx(),
                center = Offset(sunX, sunY)
            )
            drawCircle(
                color = Color(0xFFFDE047),
                radius = 6.dp.toPx(),
                center = Offset(sunX, sunY)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Восход", color = palette.textSecondary, fontSize = 11.sp)
                Text(
                    sunriseIso.substringAfter("T").take(5),
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            val hours = daylight / 60
            val mins = daylight % 60
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Световой день", color = palette.textSecondary, fontSize = 11.sp)
                Text(
                    "${hours} ч ${mins} мин",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Закат", color = palette.textSecondary, fontSize = 11.sp)
                Text(
                    sunsetIso.substringAfter("T").take(5),
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun parseMinutes(iso: String): Int = runCatching {
    val dt = LocalDateTime.parse(iso.take(16))
    dt.hour * 60 + dt.minute
}.getOrDefault(720)

@Composable
fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    palette: WeatherPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardColor)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title.uppercase(),
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            )
            Text(
                text = value,
                color = palette.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 12.sp,
                maxLines = 2
            )
        }
    }
}

package com.senda.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.senda.launcher.model.AppNotificationItem
import com.senda.launcher.model.ClockScaleMode
import com.senda.launcher.model.LauncherThemeMode
import com.senda.launcher.model.WeatherInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LockScreen(
    theme: LauncherThemeMode,
    clockScale: ClockScaleMode,
    weather: WeatherInfo?,
    showWeather: Boolean,
    weatherFahrenheit: Boolean,
    notifications: List<AppNotificationItem>,
    notificationPermissionGranted: Boolean,
    fingerprintEnabled: Boolean,
    fingerprintHint: String?,
    onOpenNotification: (AppNotificationItem) -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onFingerprintUnlock: () -> Unit,
    onUnlock: () -> Unit,
    onQuickDialer: () -> Unit,
    onQuickCamera: () -> Unit
) {
    val (bgColor, surfaceColor, fgColor, mutedColor) = when (theme) {
        LauncherThemeMode.CLARO -> listOf(Color(0xFFF7F7F3), Color(0xFFFFFFFF), Color(0xFF18181B), Color(0xFF71717A))
        LauncherThemeMode.PIZARRA -> listOf(Color(0xFF111317), Color(0xFF1B1E24), Color(0xFFF4F4F5), Color(0xFF94A3B8))
        LauncherThemeMode.EREADER -> listOf(Color(0xFFF0EEE6), Color(0xFFEAE6D9), Color(0xFF1D1C18), Color(0xFF5C584C))
        LauncherThemeMode.AMOLED -> listOf(Color(0xFF000000), Color(0xFF0E0E10), Color(0xFFF4F4F5), Color(0xFF71717A))
    }
    val fontFamily = if (theme == LauncherThemeMode.EREADER) FontFamily.Serif else FontFamily.SansSerif
    val warmthTint = Color(0xFFD99B3A).copy(alpha = if (theme == LauncherThemeMode.EREADER) 0.11f else 0f)

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale("es")) }
    val now = remember { Date() }

    LaunchedEffect(fingerprintEnabled) {
        if (fingerprintEnabled) {
            onFingerprintUnlock()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeFormat.format(now),
                    color = fgColor,
                    fontSize = clockScale.lockSp.sp,
                    lineHeight = (clockScale.lockSp + 4).sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Light
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dateFormat.format(now).replaceFirstChar { it.uppercase() },
                    color = mutedColor,
                    fontSize = 14.sp,
                    fontFamily = fontFamily
                )
                if (showWeather && weather != null) {
                    val temp = if (weatherFahrenheit) {
                        (weather.tempCelsius * 9.0 / 5.0 + 32.0).roundToInt()
                    } else {
                        weather.tempCelsius
                    }
                    val unit = if (weatherFahrenheit) "°F" else "°C"
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeatherStatusIcon(
                            condition = weather.condition,
                            tint = fgColor.copy(alpha = 0.85f),
                            size = 16.dp
                        )
                        Text(
                            text = "$temp$unit · ${weather.condition} · ${weather.city}",
                            color = mutedColor,
                            fontSize = 13.sp,
                            fontFamily = fontFamily
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Menos pantalla, más foco",
                    color = mutedColor,
                    fontSize = 13.sp,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor, RoundedCornerShape(14.dp))
                    .border(1.dp, mutedColor.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!notificationPermissionGranted) {
                    Text(
                        text = "Toca para activar avisos en bloqueo",
                        color = mutedColor,
                        fontSize = 12.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.clickable(onClick = onRequestNotificationAccess)
                    )
                } else if (notifications.isEmpty()) {
                    Text(
                        text = "Sin notificaciones pendientes",
                        color = mutedColor,
                        fontSize = 12.sp,
                        fontFamily = fontFamily,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Notificaciones (${notifications.size})",
                        color = mutedColor,
                        fontSize = 11.sp,
                        fontFamily = fontFamily
                    )
                    notifications.take(3).forEach { notif ->
                        Text(
                            text = "${notif.appLabel}: ${notif.title}${if (notif.text.isNotEmpty()) " — ${notif.text}" else ""}",
                            color = fgColor,
                            fontSize = 12.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { onOpenNotification(notif) }
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!fingerprintHint.isNullOrBlank()) {
                    Text(
                        text = fingerprintHint,
                        color = mutedColor,
                        fontSize = 12.sp,
                        fontFamily = fontFamily,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Teléfono",
                        color = mutedColor,
                        fontSize = 13.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.clickable(onClick = onQuickDialer).padding(12.dp)
                    )

                    Column(
                        modifier = Modifier
                            .background(surfaceColor, RoundedCornerShape(18.dp))
                            .border(1.dp, mutedColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .clickable(onClick = if (fingerprintEnabled) onFingerprintUnlock else onUnlock)
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (fingerprintEnabled) {
                            FingerprintGlyph(tint = fgColor)
                        }
                        Text(
                            text = if (fingerprintEnabled) "Huella · Desbloquear" else "Desbloquear",
                            color = fgColor,
                            fontSize = 13.sp,
                            fontFamily = fontFamily
                        )
                    }

                    Text(
                        text = "Cámara",
                        color = mutedColor,
                        fontSize = 13.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.clickable(onClick = onQuickCamera).padding(12.dp)
                    )
                }
            }
        }

        if (theme == LauncherThemeMode.EREADER) {
            Box(modifier = Modifier.fillMaxSize().background(warmthTint))
        }
    }
}

@Composable
private fun FingerprintGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.2f
        drawArc(
            color = tint,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.10f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = 185f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(w * 0.27f, h * 0.24f),
            size = Size(w * 0.46f, h * 0.46f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.40f, h * 0.38f),
            size = Size(w * 0.20f, h * 0.26f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w * 0.50f, h * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

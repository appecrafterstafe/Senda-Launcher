package com.senda.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LockScreen(
    isEReaderMode: Boolean,
    onUnlock: () -> Unit,
    onQuickDialer: () -> Unit,
    onQuickCamera: () -> Unit
) {
    val bgColor = if (isEReaderMode) Color(0xFFF0EEE6) else Color(0xFF000000)
    val surfaceColor = if (isEReaderMode) Color(0xFFEAE6D9) else Color(0xFF0E0E10)
    val fgColor = if (isEReaderMode) Color(0xFF1D1C18) else Color(0xFFF4F4F5)
    val mutedColor = if (isEReaderMode) Color(0xFF5C584C) else Color(0xFF71717A)
    val fontFamily = if (isEReaderMode) FontFamily.Serif else FontFamily.SansSerif
    val warmthTint = Color(0xFFD99B3A).copy(alpha = if (isEReaderMode) 0.11f else 0f)

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale("es")) }
    val now = remember { Date() }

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
                modifier = Modifier.padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeFormat.format(now),
                    color = fgColor,
                    fontSize = 64.sp,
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
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Menos pantalla, más foco",
                    color = mutedColor,
                    fontSize = 13.sp,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Resumen discreto activo · Sin alertas intrusivas",
                    color = mutedColor,
                    fontSize = 12.sp,
                    fontFamily = fontFamily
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

                Box(
                    modifier = Modifier
                        .border(1.dp, mutedColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onUnlock)
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Desbloquear",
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

        if (isEReaderMode) {
            Box(modifier = Modifier.fillMaxSize().background(warmthTint))
        }
    }
}

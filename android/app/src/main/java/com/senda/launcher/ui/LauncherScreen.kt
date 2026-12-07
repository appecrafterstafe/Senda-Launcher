package com.senda.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.senda.launcher.model.AppCategory
import com.senda.launcher.model.InstalledApp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherScreen(
    apps: List<InstalledApp>,
    isEReaderMode: Boolean,
    onToggleEReader: () -> Unit,
    onLockNow: () -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val bgColor = if (isEReaderMode) Color(0xFFF0EEE6) else Color(0xFF000000)
    val surfaceColor = if (isEReaderMode) Color(0xFFEAE6D9) else Color(0xFF0E0E10)
    val fgColor = if (isEReaderMode) Color(0xFF1D1C18) else Color(0xFFF4F4F5)
    val mutedColor = if (isEReaderMode) Color(0xFF5C584C) else Color(0xFF71717A)
    val fontFamily = if (isEReaderMode) FontFamily.Serif else FontFamily.SansSerif
    val warmthTint = Color(0xFFD99B3A).copy(alpha = if (isEReaderMode) 0.11f else 0f)

    var query by remember { mutableStateOf("") }
    var expandedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val visibleApps = remember(apps, query) {
        apps.filter { !it.isHidden && (query.isBlank() || it.label.contains(query, ignoreCase = true)) }
    }

    val pinnedApps = remember(visibleApps) { visibleApps.filter { it.isPinned } }
    val groupedByCategory = remember(visibleApps) {
        visibleApps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale("es")) }
    val now = remember { Date() }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = timeFormat.format(now),
                        color = fgColor,
                        fontSize = 44.sp,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = dateFormat.format(now).replaceFirstChar { it.uppercase() },
                        color = mutedColor,
                        fontSize = 14.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.padding(top = 2.dp, bottom = 20.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isEReaderMode) "AMOLED" else "E-Reader",
                        color = mutedColor,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable(onClick = onToggleEReader)
                            .padding(vertical = 6.dp)
                    )
                    Text(
                        text = "Bloquear",
                        color = mutedColor,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable(onClick = onLockNow)
                            .padding(vertical = 6.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (query.isBlank() && pinnedApps.isNotEmpty()) {
                    item {
                        Text(
                            text = "Fijadas",
                            color = mutedColor,
                            fontSize = 12.sp,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(pinnedApps, key = { "pin_${it.packageName}" }) { app ->
                        AppRow(
                            label = app.label,
                            fgColor = fgColor,
                            fontFamily = fontFamily,
                            onClick = { onLaunchApp(app.packageName) }
                        )
                    }
                    item {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = mutedColor.copy(alpha = 0.18f)
                        )
                    }
                }

                if (query.isNotBlank()) {
                    items(visibleApps, key = { "search_${it.packageName}" }) { app ->
                        AppRow(
                            label = app.label,
                            subtitle = app.category.labelEs,
                            fgColor = fgColor,
                            mutedColor = mutedColor,
                            fontFamily = fontFamily,
                            onClick = { onLaunchApp(app.packageName) }
                        )
                    }
                } else {
                    groupedByCategory.forEach { (category, categoryApps) ->
                        val isExpanded = expandedCategory == category
                        item(key = "cat_${category.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedCategory = if (isExpanded) null else category }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = category.labelEs,
                                    color = fgColor,
                                    fontSize = 18.sp,
                                    fontFamily = fontFamily,
                                    fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = "${categoryApps.size}",
                                    color = mutedColor,
                                    fontSize = 13.sp,
                                    fontFamily = fontFamily
                                )
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)) {
                                    categoryApps.forEach { app ->
                                        AppRow(
                                            label = app.label,
                                            fgColor = fgColor.copy(alpha = 0.9f),
                                            fontFamily = fontFamily,
                                            onClick = { onLaunchApp(app.packageName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .background(surfaceColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Buscar aplicación...",
                        color = mutedColor,
                        fontSize = 15.sp,
                        fontFamily = fontFamily
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = fgColor, fontSize = 15.sp, fontFamily = fontFamily),
                    cursorBrush = SolidColor(fgColor),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (isEReaderMode) {
            Box(modifier = Modifier.fillMaxSize().background(warmthTint))
        }
    }
}

@Composable
private fun AppRow(
    label: String,
    subtitle: String? = null,
    fgColor: Color,
    mutedColor: Color = fgColor.copy(alpha = 0.6f),
    fontFamily: FontFamily = FontFamily.SansSerif,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = fgColor, fontSize = 16.sp, fontFamily = fontFamily)
        if (subtitle != null) {
            Text(text = subtitle, color = mutedColor, fontSize = 12.sp, fontFamily = fontFamily)
        }
    }
}

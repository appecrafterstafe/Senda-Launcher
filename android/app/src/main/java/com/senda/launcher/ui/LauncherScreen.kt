package com.senda.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.senda.launcher.model.AppCategory
import com.senda.launcher.model.AppNotificationItem
import com.senda.launcher.model.IconStyleMode
import com.senda.launcher.model.InstalledApp
import com.senda.launcher.model.LauncherSettings
import com.senda.launcher.model.LauncherThemeMode
import com.senda.launcher.model.WeatherInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    apps: List<InstalledApp>,
    recentApps: List<InstalledApp>,
    dockApps: List<InstalledApp>,
    settings: LauncherSettings,
    weather: WeatherInfo?,
    notifications: List<AppNotificationItem>,
    notificationPermissionGranted: Boolean,
    loadIcon: (String) -> ImageBitmap?,
    onOpenSettings: (String) -> Unit,
    onSwapDockSlot: (Int) -> Unit,
    onWeatherClick: () -> Unit,
    onOpenNotification: (AppNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearNotifications: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onLockNow: () -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val (bgColor, surfaceColor, fgColor, mutedColor) = when (settings.theme) {
        LauncherThemeMode.CLARO -> listOf(Color(0xFFF7F7F3), Color(0xFFFFFFFF), Color(0xFF18181B), Color(0xFF71717A))
        LauncherThemeMode.PIZARRA -> listOf(Color(0xFF111317), Color(0xFF1B1E24), Color(0xFFF4F4F5), Color(0xFF94A3B8))
        LauncherThemeMode.EREADER -> listOf(Color(0xFFF0EEE6), Color(0xFFEAE6D9), Color(0xFF1D1C18), Color(0xFF5C584C))
        LauncherThemeMode.AMOLED -> listOf(Color(0xFF000000), Color(0xFF0E0E10), Color(0xFFF4F4F5), Color(0xFF71717A))
    }
    val fontFamily = if (settings.theme == LauncherThemeMode.EREADER) FontFamily.Serif else FontFamily.SansSerif
    val warmthTint = Color(0xFFD99B3A).copy(alpha = if (settings.theme == LauncherThemeMode.EREADER) 0.11f else 0f)

    val itemSp = settings.fontScale.itemSp
    val categorySp = settings.fontScale.categorySp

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
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            // Cabecera: Reloj + Clima + Opciones y Bloquear
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (settings.showWeather) {
                        val weatherLabel = if (weather != null) {
                            val temp = if (settings.weatherFahrenheit) {
                                (weather.tempCelsius * 9.0 / 5.0 + 32.0).roundToInt()
                            } else {
                                weather.tempCelsius
                            }
                            val unit = if (settings.weatherFahrenheit) "°F" else "°C"
                            "$temp$unit · ${weather.condition} · ${weather.city}"
                        } else {
                            "Clima · Toca para abrir o configurar"
                        }
                        Text(
                            text = weatherLabel,
                            color = mutedColor,
                            fontSize = 13.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable(onClick = onWeatherClick)
                                .padding(top = 4.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (settings.lockScreenEnabled) {
                        Box(
                            modifier = Modifier
                                .border(1.dp, mutedColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                .clickable(onClick = onLockNow)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Bloquear",
                                color = mutedColor,
                                fontSize = 12.sp,
                                fontFamily = fontFamily
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(surfaceColor, RoundedCornerShape(10.dp))
                            .border(1.dp, mutedColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .clickable { onOpenSettings("main") }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Opciones",
                            color = fgColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Fijadas + Recientes (2 columnas)
                if (query.isBlank() && (pinnedApps.isNotEmpty() || settings.showRecents)) {
                    item(key = "pinned_and_recents") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Fijadas",
                                        color = mutedColor,
                                        fontSize = 12.sp,
                                        fontFamily = fontFamily
                                    )
                                    Text(
                                        text = "Editar",
                                        color = fgColor.copy(alpha = 0.8f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = fontFamily,
                                        modifier = Modifier
                                            .clickable { onOpenSettings("pinned") }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }

                                if (pinnedApps.isEmpty()) {
                                    Text(
                                        text = "Toca Editar para fijar apps",
                                        color = mutedColor,
                                        fontSize = 13.sp,
                                        fontFamily = fontFamily,
                                        modifier = Modifier
                                            .clickable { onOpenSettings("pinned") }
                                            .padding(vertical = 8.dp)
                                    )
                                } else {
                                    pinnedApps.forEach { app ->
                                        AppRow(
                                            app = app,
                                            itemSp = itemSp,
                                            fgColor = fgColor,
                                            surfaceColor = surfaceColor,
                                            mutedColor = mutedColor,
                                            iconStyle = settings.iconStyle,
                                            fontFamily = fontFamily,
                                            loadIcon = loadIcon,
                                            compact = true,
                                            onClick = { onLaunchApp(app.packageName) }
                                        )
                                    }
                                }
                            }

                            if (settings.showRecents) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Recientes",
                                        color = mutedColor,
                                        fontSize = 12.sp,
                                        fontFamily = fontFamily,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    val recentsToShow = recentApps.take(3)
                                    if (recentsToShow.isEmpty()) {
                                        Text(
                                            text = "Tus últimas 3 apps aparecerán aquí",
                                            color = mutedColor.copy(alpha = 0.75f),
                                            fontSize = 12.sp,
                                            fontFamily = fontFamily,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        recentsToShow.forEach { app ->
                                            AppRow(
                                                app = app,
                                                itemSp = itemSp,
                                                fgColor = fgColor,
                                                surfaceColor = surfaceColor,
                                                mutedColor = mutedColor,
                                                iconStyle = settings.iconStyle,
                                                fontFamily = fontFamily,
                                                loadIcon = loadIcon,
                                                compact = true,
                                                onClick = { onLaunchApp(app.packageName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = mutedColor.copy(alpha = 0.18f)
                        )
                    }
                }

                // Sector aparte de Notificaciones
                if (query.isBlank() && settings.showNotificationsPanel) {
                    item(key = "notifications_sector") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (notificationPermissionGranted) {
                                        "Notificaciones (${notifications.size})"
                                    } else {
                                        "Notificaciones"
                                    },
                                    color = mutedColor,
                                    fontSize = 12.sp,
                                    fontFamily = fontFamily
                                )
                                if (notificationPermissionGranted && notifications.isNotEmpty()) {
                                    Text(
                                        text = "Limpiar",
                                        color = fgColor.copy(alpha = 0.8f),
                                        fontSize = 12.sp,
                                        fontFamily = fontFamily,
                                        modifier = Modifier
                                            .clickable(onClick = onClearNotifications)
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (!notificationPermissionGranted) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(surfaceColor, RoundedCornerShape(12.dp))
                                        .border(1.dp, mutedColor.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                        .clickable(onClick = onRequestNotificationAccess)
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "Activar acceso a notificaciones",
                                            color = fgColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = fontFamily
                                        )
                                        Text(
                                            text = "Ver avisos aquí y tomar datos de Tiempo & Radar. Si Android lo bloquea: Info de la app → ⋮ → Permitir ajustes restringidos.",
                                            color = mutedColor,
                                            fontSize = 12.sp,
                                            fontFamily = fontFamily,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            } else if (notifications.isEmpty()) {
                                Text(
                                    text = "Sin notificaciones pendientes",
                                    color = mutedColor,
                                    fontSize = 13.sp,
                                    fontFamily = fontFamily,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    notifications.take(4).forEach { notif ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(surfaceColor, RoundedCornerShape(10.dp))
                                                .border(1.dp, mutedColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                                .clickable { onOpenNotification(notif) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${notif.appLabel} · ${notif.title}",
                                                    color = fgColor,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = fontFamily,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (notif.text.isNotEmpty()) {
                                                    Text(
                                                        text = notif.text,
                                                        color = mutedColor,
                                                        fontSize = 12.sp,
                                                        fontFamily = fontFamily,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "×",
                                                color = mutedColor,
                                                fontSize = 16.sp,
                                                modifier = Modifier
                                                    .clickable { onDismissNotification(notif.key) }
                                                    .padding(start = 10.dp, end = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = mutedColor.copy(alpha = 0.18f)
                            )
                        }
                    }
                }

                // Resultados de búsqueda o categorías automáticas
                if (query.isNotBlank()) {
                    items(visibleApps, key = { "search_${it.packageName}" }) { app ->
                        AppRow(
                            app = app,
                            subtitle = app.category.labelEs,
                            itemSp = itemSp,
                            fgColor = fgColor,
                            surfaceColor = surfaceColor,
                            mutedColor = mutedColor,
                            iconStyle = settings.iconStyle,
                            fontFamily = fontFamily,
                            loadIcon = loadIcon,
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
                                    fontSize = categorySp.sp,
                                    fontFamily = fontFamily,
                                    fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = "${categoryApps.size}",
                                    color = mutedColor,
                                    fontSize = 14.sp,
                                    fontFamily = fontFamily
                                )
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)) {
                                    categoryApps.forEach { app ->
                                        AppRow(
                                            app = app,
                                            itemSp = itemSp,
                                            fgColor = fgColor.copy(alpha = 0.92f),
                                            surfaceColor = surfaceColor,
                                            mutedColor = mutedColor,
                                            iconStyle = settings.iconStyle,
                                            fontFamily = fontFamily,
                                            loadIcon = loadIcon,
                                            onClick = { onLaunchApp(app.packageName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Búsqueda en zona del pulgar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .background(surfaceColor, RoundedCornerShape(14.dp))
                    .border(1.dp, mutedColor.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Buscar aplicación...",
                        color = mutedColor,
                        fontSize = itemSp.sp,
                        fontFamily = fontFamily
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = fgColor, fontSize = itemSp.sp, fontFamily = fontFamily),
                    cursorBrush = SolidColor(fgColor),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Dock inferior de 3, 4 o 5 iconos (mantener pulsado para cambiar)
            if (settings.dockCount > 0 && dockApps.isNotEmpty()) {
                val dockIconStyle = if (settings.iconStyle == IconStyleMode.ORIGINAL) {
                    IconStyleMode.ORIGINAL
                } else {
                    IconStyleMode.ADAPTADO
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.take(settings.dockCount).forEachIndexed { slotIndex, app ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app.packageName) },
                                    onLongClick = { onSwapDockSlot(slotIndex) }
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LauncherAppIcon(
                                packageName = app.packageName,
                                fallbackInitial = app.label.take(1).uppercase(),
                                iconStyle = dockIconStyle,
                                size = 44.dp,
                                fgColor = fgColor,
                                surfaceColor = surfaceColor,
                                mutedColor = mutedColor,
                                loadIcon = loadIcon
                            )
                        }
                    }
                }
            }
        }

        if (settings.theme == LauncherThemeMode.EREADER) {
            Box(modifier = Modifier.fillMaxSize().background(warmthTint))
        }
    }
}

@Composable
private fun AppRow(
    app: InstalledApp,
    subtitle: String? = null,
    itemSp: Int,
    fgColor: Color,
    surfaceColor: Color,
    mutedColor: Color,
    iconStyle: IconStyleMode,
    fontFamily: FontFamily,
    loadIcon: (String) -> ImageBitmap?,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = if (compact) 7.dp else 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (iconStyle != IconStyleMode.SOLO_TEXTO) {
                LauncherAppIcon(
                    packageName = app.packageName,
                    fallbackInitial = app.label.take(1).uppercase(),
                    iconStyle = iconStyle,
                    size = if (compact) 24.dp else 28.dp,
                    fgColor = fgColor,
                    surfaceColor = surfaceColor,
                    mutedColor = mutedColor,
                    loadIcon = loadIcon
                )
            }
            Text(
                text = app.label,
                color = fgColor,
                fontSize = itemSp.sp,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = mutedColor,
                fontSize = 12.sp,
                fontFamily = fontFamily,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
fun LauncherAppIcon(
    packageName: String,
    fallbackInitial: String,
    iconStyle: IconStyleMode,
    size: Dp,
    fgColor: Color,
    surfaceColor: Color,
    mutedColor: Color,
    loadIcon: (String) -> ImageBitmap?
) {
    val bitmap = remember(packageName) { loadIcon(packageName) }
    val monoFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val shape = RoundedCornerShape(if (size >= 40.dp) 13.dp else 8.dp)

    if (iconStyle == IconStyleMode.ADAPTADO) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(surfaceColor)
                .border(1.dp, mutedColor.copy(alpha = 0.25f), shape)
                .padding(if (size >= 40.dp) 8.dp else 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    colorFilter = monoFilter,
                    alpha = 0.9f,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(text = fallbackInitial, color = fgColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    } else {
        Box(
            modifier = Modifier.size(size).clip(shape),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(text = fallbackInitial, color = fgColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

import type { LauncherApp, LauncherConfig } from '../types/launcher';

export interface AndroidProjectFile {
  path: string;
  title: string;
  language: 'kotlin' | 'xml' | 'gradle' | 'markdown' | 'yaml' | 'properties';
  description: string;
  content: string;
}

export function generateAndroidProjectFiles(
  config: LauncherConfig,
  apps: LauncherApp[]
): AndroidProjectFile[] {
  const pinnedPackages = apps
    .filter((a) => a.pinned)
    .map((a) => `"${a.packageName}"`)
    .join(',\n        ');

  const manualOverrides = apps
    .filter((a) => a.category !== a.autoCategory)
    .map((a) => `"${a.packageName}" to AppCategory.${toKotlinEnum(a.category)}`)
    .join(',\n        ');

  const themeColors =
    config.theme === 'ereader'
      ? { bg: '0xFFF0EEE6', surface: '0xFFEAE6D9', fg: '0xFF1D1C18', muted: '0xFF5C584C' }
      : config.theme === 'amoled'
      ? { bg: '0xFF000000', surface: '0xFF0E0E10', fg: '0xFFF4F4F5', muted: '0xFF71717A' }
      : config.theme === 'paper'
      ? { bg: '0xFFF6F6F3', surface: '0xFFFFFFFF', fg: '0xFF18181B', muted: '0xFF71717A' }
      : { bg: '0xFF111317', surface: '0xFF1B1E24', fg: '0xFFF4F4F5', muted: '0xFF94A3B8' };

  const isEReader = config.theme === 'ereader';
  const warmthAlpha = isEReader ? ((config.readingWarmth / 100) * 0.24).toFixed(2) : '0.00';
  const safeLockMessage = config.lockMessage.replace(/"/g, '\\"');

  const displayTitle = config.launcherName.trim() || 'Senda Launcher';
  const safeXmlTitle = displayTitle.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;');
  const slugBase =
    displayTitle
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .replace(/\blauncher\b/g, '')
      .replace(/[^a-z0-9]/g, '') || 'senda';
  const pkgId = `com.${slugBase}.launcher`;
  const pkgPath = `com/${slugBase}/launcher`;
  const pascalName =
    displayTitle
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-zA-Z0-9]+/g, '') || 'SendaLauncher';

  const manifestXml = `<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Necesario en Android 11+ para listar e indexar las apps instaladas -->
    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />

    <application
        android:allowBackup="false"
        android:label="${safeXmlTitle}"
        android:supportsRtl="true"
        android:theme="@android:style/Theme.DeviceDefault.NoActionBar">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTask"
            android:clearTaskOnLaunch="true"
            android:stateNotNeeded="true"
            android:windowSoftInputMode="adjustResize">

            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.HOME" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
`;

  const gradleFile = `plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "${pkgId}"
    compileSdk = 35

    defaultConfig {
        applicationId = "${pkgId}"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            // Mantiene el APK ultraligero (~2 MB) eliminando código y recursos sin uso
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
}
`;

  const appInfoKt = `package ${pkgId}.model

enum class AppCategory(val labelEs: String) {
    COMUNICACION("Comunicación"),
    PRODUCTIVIDAD("Productividad"),
    FINANZAS("Finanzas"),
    MULTIMEDIA("Multimedia"),
    VIAJES("Viajes"),
    SALUD("Salud"),
    SOCIAL("Social"),
    COMPRAS("Compras"),
    UTILIDADES("Utilidades"),
    JUEGOS("Juegos"),
    SISTEMA("Sistema")
}

data class InstalledApp(
    val label: String,
    val packageName: String,
    val category: AppCategory,
    val matchReason: String,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false
)
`;

  const categorizerKt = `package ${pkgId}.classifier

import android.content.pm.ApplicationInfo
import android.os.Build
import ${pkgId}.model.AppCategory

object AutoCategorizer {

    // Sobrescrituras manuales exportadas desde tu configuración
    private val manualOverrides: Map<String, AppCategory> = mapOf(
        ${manualOverrides || '// Sin sobrescrituras manuales aún'}
    )

    private val packageRules: List<Pair<List<String>, AppCategory>> = listOf(
        listOf("com.whatsapp", "org.telegram", "org.thoughtcrime.securesms", "com.google.android.gm", "com.slack", "com.discord", "com.google.android.dialer") to AppCategory.COMUNICACION,
        listOf("com.bbva", "com.santander", "com.mercadopago", "com.revolut", "com.paypal", "com.nu.", "com.wise") to AppCategory.FINANZAS,
        listOf("notion.id", "com.google.android.keep", "com.google.android.calendar", "com.todoist", "md.obsidian", "com.google.android.apps.docs") to AppCategory.PRODUCTIVIDAD,
        listOf("com.spotify", "com.google.android.youtube", "com.netflix", "au.com.shiftyjelly.pocketcasts", "com.google.android.apps.photos") to AppCategory.MULTIMEDIA,
        listOf("com.google.android.apps.maps", "com.ubercab", "com.waze", "com.cabify", "com.airbnb") to AppCategory.VIAJES,
        listOf("com.strava", "com.xiaomi.hm.health", "com.google.android.apps.fitness", "com.calm") to AppCategory.SALUD,
        listOf("com.instagram", "com.twitter", "com.zhiliaoapp.musically", "com.linkedin", "com.reddit") to AppCategory.SOCIAL,
        listOf("com.amazon.mShop", "com.mercadolibre", "com.wallapop") to AppCategory.COMPRAS,
        listOf("com.android.settings", "com.google.android.deskclock", "com.android.vending") to AppCategory.SISTEMA
    )

    private val keywordRules: List<Pair<List<String>, AppCategory>> = listOf(
        listOf("whatsapp", "telegram", "mail", "correo", "mensajes", "phone", "chat", "zoom") to AppCategory.COMUNICACION,
        listOf("banco", "bank", "wallet", "billetera", "pay", "pago", "finanzas", "cripto") to AppCategory.FINANZAS,
        listOf("nota", "note", "docs", "calendar", "todo", "tarea", "pdf", "office", "agenda") to AppCategory.PRODUCTIVIDAD,
        listOf("music", "música", "podcast", "video", "cámara", "camera", "foto", "radio", "kindle") to AppCategory.MULTIMEDIA,
        listOf("maps", "mapa", "uber", "bus", "metro", "flight", "vuelo", "hotel", "gps") to AppCategory.VIAJES,
        listOf("fit", "salud", "health", "run", "gym", "sleep", "sueño", "medit") to AppCategory.SALUD,
        listOf("social", "instagram", "tiktok", "reddit", "threads", "twitter") to AppCategory.SOCIAL,
        listOf("shop", "tienda", "comprar", "amazon", "delivery", "pedidos") to AppCategory.COMPRAS,
        listOf("game", "juego", "chess", "ajedrez", "puzzle", "sudoku") to AppCategory.JUEGOS
    )

    fun classify(label: String, appInfo: ApplicationInfo): Pair<AppCategory, String> {
        val pkg = appInfo.packageName.lowercase()
        val name = label.lowercase()

        // 1. Preferencia manual del usuario
        manualOverrides[appInfo.packageName]?.let {
            return it to "Preferencia manual"
        }

        // 2. Reglas por prefijo de paquete
        for ((prefixes, category) in packageRules) {
            val match = prefixes.firstOrNull { pkg.startsWith(it) }
            if (match != null) {
                return category to "Paquete: $match"
            }
        }

        // 3. API nativa de Android ApplicationInfo.category (API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val apiCategory = when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> AppCategory.JUEGOS
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MULTIMEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                ApplicationInfo.CATEGORY_NEWS -> AppCategory.PRODUCTIVIDAD
                ApplicationInfo.CATEGORY_MAPS -> AppCategory.VIAJES
                else -> null
            }
            if (apiCategory != null) {
                return apiCategory to "Android API"
            }
        }

        // 4. Palabras clave bilingües (ES/EN)
        for ((keywords, category) in keywordRules) {
            val kw = keywords.firstOrNull { name.contains(it) || pkg.contains(it) }
            if (kw != null) {
                return category to "Palabra clave: $kw"
            }
        }

        return AppCategory.UTILIDADES to "General"
    }
}
`;

  const repositoryKt = `package ${pkgId}.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import ${pkgId}.classifier.AutoCategorizer
import ${pkgId}.model.InstalledApp

class AppRepository(private val context: Context) {

    private val defaultPinned = setOf(
        ${pinnedPackages || '"com.google.android.dialer"'}
    )

    fun loadLaunchableApps(focusMode: Boolean = ${config.focusMode}): List<InstalledApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val ownPackage = context.packageName

        return resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != ownPackage }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                val (category, reason) = AutoCategorizer.classify(label, info.activityInfo.applicationInfo)
                val hideInFocus = focusMode && (category.name == "SOCIAL" || category.name == "JUEGOS")

                InstalledApp(
                    label = label,
                    packageName = pkg,
                    category = category,
                    matchReason = reason,
                    isPinned = defaultPinned.contains(pkg),
                    isHidden = hideInFocus
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launchApp(packageName: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        launchIntent?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(it)
        }
    }
}
`;

  const screenKt = `package ${pkgId}.ui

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
import ${pkgId}.model.AppCategory
import ${pkgId}.model.InstalledApp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherScreen(
    apps: List<InstalledApp>,
    onLaunchApp: (String) -> Unit
) {
    val bgColor = Color(${themeColors.bg})
    val surfaceColor = Color(${themeColors.surface})
    val fgColor = Color(${themeColors.fg})
    val mutedColor = Color(${themeColors.muted})
    val fontFamily = ${isEReader ? 'FontFamily.Serif' : 'FontFamily.SansSerif'}
    val warmthTint = Color(0xFFD99B3A).copy(alpha = ${warmthAlpha}f)

    var query by remember { mutableStateOf("") }
    var expandedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val visibleApps = remember(apps, query) {
        apps.filter { !it.isHidden && (query.isBlank() || it.label.contains(query, ignoreCase = true)) }
    }

    val pinnedApps = remember(visibleApps) { visibleApps.filter { it.isPinned } }
    val groupedByCategory = remember(visibleApps) {
        visibleApps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
    }

    val timeFormat = remember { SimpleDateFormat("${config.clock24h ? 'HH:mm' : 'hh:mm a'}", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale("es")) }
    val now = remember { Date() }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        // Reloj minimalista superior
        Text(
            text = timeFormat.format(now),
            color = fgColor,
            fontSize = 44.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1).sp
        )
        Text(
            text = dateFormat.format(now).replaceFirstChar { it.uppercase() },
            color = mutedColor,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 24.dp)
        )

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
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(pinnedApps, key = { "pin_\${it.packageName}" }) { app ->
                    AppRow(
                        label = app.label,
                        fgColor = fgColor,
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
                items(visibleApps, key = { "search_\${it.packageName}" }) { app ->
                    AppRow(
                        label = app.label,
                        subtitle = app.category.labelEs,
                        fgColor = fgColor,
                        mutedColor = mutedColor,
                        onClick = { onLaunchApp(app.packageName) }
                    )
                }
            } else {
                groupedByCategory.forEach { (category, categoryApps) ->
                    val isExpanded = expandedCategory == category
                    item(key = "cat_\${category.name}") {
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
                                fontWeight = if (isExpanded) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = "\${categoryApps.size}",
                                color = mutedColor,
                                fontSize = 13.sp
                            )
                        }
                        AnimatedVisibility(visible = isExpanded) {
                            Column(modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)) {
                                categoryApps.forEach { app ->
                                    AppRow(
                                        label = app.label,
                                        fgColor = fgColor.copy(alpha = 0.9f),
                                        onClick = { onLaunchApp(app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Búsqueda rápida en zona del pulgar (parte inferior)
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

    ${isEReader ? '// Filtro cálido antirreflejo para cuidado visual en modo E-Reader\n    Box(modifier = Modifier.fillMaxSize().background(warmthTint))' : ''}
    }
}

@Composable
private fun AppRow(
    label: String,
    subtitle: String? = null,
    fgColor: Color,
    mutedColor: Color = fgColor.copy(alpha = 0.6f),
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
        Text(text = label, color = fgColor, fontSize = 16.sp)
        if (subtitle != null) {
            Text(text = subtitle, color = mutedColor, fontSize = 12.sp)
        }
    }
}
`;

  const lockScreenKt = `package ${pkgId}.ui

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
    onUnlock: () -> Unit,
    onQuickDialer: () -> Unit,
    onQuickCamera: () -> Unit
) {
    val bgColor = Color(${themeColors.bg})
    val surfaceColor = Color(${themeColors.surface})
    val fgColor = Color(${themeColors.fg})
    val mutedColor = Color(${themeColors.muted})
    val warmthTint = Color(0xFFD99B3A).copy(alpha = ${warmthAlpha}f)

    val clockStyle = "${config.lockClockStyle}"
    val clockFont = if (clockStyle == "editorial" || ${isEReader}) FontFamily.Serif else FontFamily.SansSerif
    val clockSize = when (clockStyle) {
        "editorial" -> 58.sp
        "compact" -> 38.sp
        else -> 64.sp
    }

    val timeFormat = remember { SimpleDateFormat("${config.clock24h ? 'HH:mm' : 'hh:mm a'}", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale("es")) }
    val now = remember { Date() }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (clockStyle == "compact") Alignment.Start else Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.padding(top = 28.dp),
                horizontalAlignment = if (clockStyle == "compact") Alignment.Start else Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeFormat.format(now),
                    color = fgColor,
                    fontSize = clockSize,
                    fontFamily = clockFont,
                    fontWeight = if (clockStyle == "compact") FontWeight.SemiBold else FontWeight.Light
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dateFormat.format(now).replaceFirstChar { it.uppercase() },
                    color = mutedColor,
                    fontSize = 14.sp
                )
                ${
                  safeLockMessage.trim().length > 0
                    ? `Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "${safeLockMessage}",
                    color = mutedColor,
                    fontSize = 13.sp,
                    textAlign = if (clockStyle == "compact") TextAlign.Start else TextAlign.Center
                )`
                    : ''
                }
            }

            ${
              config.lockShowNotifications
                ? `Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Resumen discreto activo · Sin alertas intrusivas",
                    color = mutedColor,
                    fontSize = 12.sp
                )
            }`
                : ''
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ${
                  config.lockShowQuickActions
                    ? `Text(
                    text = "Teléfono",
                    color = mutedColor,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onQuickDialer).padding(12.dp)
                )`
                    : 'Spacer(modifier = Modifier.width(64.dp))'
                }

                Box(
                    modifier = Modifier
                        .border(1.dp, mutedColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onUnlock)
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text(text = "Desbloquear", color = fgColor, fontSize = 13.sp)
                }

                ${
                  config.lockShowQuickActions
                    ? `Text(
                    text = "Cámara",
                    color = mutedColor,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onQuickCamera).padding(12.dp)
                )`
                    : 'Spacer(modifier = Modifier.width(64.dp))'
                }
            }
        }

        ${isEReader ? 'Box(modifier = Modifier.fillMaxSize().background(warmthTint))' : ''}
    }
}
`;

  const mainActivityKt = `package ${pkgId}

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import ${pkgId}.data.AppRepository
import ${pkgId}.model.InstalledApp
import ${pkgId}.ui.LauncherScreen
import ${pkgId}.ui.LockScreen

class MainActivity : ComponentActivity() {

    private lateinit var repository: AppRepository
    private var appsState by mutableStateOf<List<InstalledApp>>(emptyList())
    private var isLockedState by mutableStateOf(${config.lockScreenEnabled})

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (${config.lockScreenEnabled}) {
                        isLockedState = true
                    }
                }
                else -> appsState = repository.loadLaunchableApps()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (${config.lockScreenEnabled} && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        }

        repository = AppRepository(this)
        appsState = repository.loadLaunchableApps()

        // Evita salir del launcher al pulsar Atrás en la pantalla de inicio
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // No-op intencional en la pantalla Home
            }
        })

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(systemReceiver, pkgFilter)
        registerReceiver(systemReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))

        setContent {
            if (isLockedState && ${config.lockScreenEnabled}) {
                LockScreen(
                    onUnlock = { isLockedState = false },
                    onQuickDialer = {
                        startActivity(Intent(Intent.ACTION_DIAL))
                    },
                    onQuickCamera = {
                        startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                    }
                )
            } else {
                LauncherScreen(
                    apps = appsState,
                    onLaunchApp = { pkg -> repository.launchApp(pkg) }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(systemReceiver)
    }
}
`;

  const rootBuildGradle = `plugins {
    id("com.android.application") version "8.7.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
}
`;

  const settingsGradle = `pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "${pascalName}"
include(":app")
`;

  const gradleProperties = `org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
`;

  const proguardRules = `# Mantiene las clases del modelo y launcher intactas tras la minificación R8
-keep class ${pkgId}.** { *; }
`;

  const githubWorkflowYml = `name: Compilar ${displayTitle} APK

on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Descargar código del repositorio
        uses: actions/checkout@v4

      - name: Configurar Java 17
        uses: actions/setup-java@v5
        with:
          distribution: 'temurin'
          java-version: '17'

      - name: Configurar Android SDK 35
        run: |
          SDKMANAGER=$(find "\${ANDROID_HOME}/cmdline-tools" -name sdkmanager -type f | head -n 1)
          yes | "$SDKMANAGER" --licenses > /dev/null 2>&1 || true
          "$SDKMANAGER" "platforms;android-35" "build-tools;35.0.0"

      - name: Configurar Gradle 8.9
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Compilar APK de prueba (Debug)
        run: gradle assembleDebug --no-daemon

      - name: Subir APK instalable
        uses: actions/upload-artifact@v4
        with:
          name: ${pascalName}-debug
          path: app/build/outputs/apk/debug/app-debug.apk
`;

  const readmeMd = `# ${displayTitle} (Android)

Launcher minimalista y ligero para Android escrito en **Kotlin + Jetpack Compose**, con organización automática por categorías, modo lectura E-Reader y pantalla de bloqueo configurable.

## Opción 1: Compilar el APK en GitHub (sin instalar Android Studio)
1. Crea un repositorio nuevo en GitHub y sube el contenido de esta carpeta (incluyendo \`.github/workflows/build-apk.yml\`).
2. Ve a la pestaña **Actions** de tu repositorio y espera ~2 minutos a que termine el flujo **Compilar ${displayTitle} APK**.
3. Descarga el artefacto **${pascalName}-debug**, pasa el \`app-debug.apk\` a tu teléfono Android e instálalo.

## Opción 2: Compilar localmente en Android Studio
1. Abre esta carpeta directamente en **Android Studio** (Koala o superior).
2. Conecta tu teléfono por USB con **Depuración USB** activada y pulsa **Run**.
3. En tu teléfono, ve a **Ajustes > Aplicaciones > Aplicaciones predeterminadas > App de inicio** y selecciona **${displayTitle}**.
`;

  return [
    {
      path: `app/src/main/java/${pkgPath}/classifier/AutoCategorizer.kt`,
      title: 'AutoCategorizer.kt',
      language: 'kotlin',
      description: 'Motor de clasificación automática en 4 niveles (overrides, prefijos, ApplicationInfo.category y palabras clave).',
      content: categorizerKt,
    },
    {
      path: `app/src/main/java/${pkgPath}/ui/LauncherScreen.kt`,
      title: 'LauncherScreen.kt',
      language: 'kotlin',
      description: 'Interfaz minimalista en Jetpack Compose con soporte para modo E-Reader, categorías desplegables y búsqueda inferior.',
      content: screenKt,
    },
    {
      path: `app/src/main/java/${pkgPath}/ui/LockScreen.kt`,
      title: 'LockScreen.kt',
      language: 'kotlin',
      description: 'Pantalla de bloqueo minimalista con estilos de reloj, nota personal, filtro cálido e-ink y accesos rápidos.',
      content: lockScreenKt,
    },
    {
      path: `app/src/main/java/${pkgPath}/data/AppRepository.kt`,
      title: 'AppRepository.kt',
      language: 'kotlin',
      description: 'Consulta las aplicaciones instaladas mediante PackageManager y filtra distracciones si el modo enfoque está activo.',
      content: repositoryKt,
    },
    {
      path: `app/src/main/java/${pkgPath}/MainActivity.kt`,
      title: 'MainActivity.kt',
      language: 'kotlin',
      description: 'Actividad principal HOME con soporte para pantalla de bloqueo al despertar y actualización automática de apps.',
      content: mainActivityKt,
    },
    {
      path: `app/src/main/java/${pkgPath}/model/AppInfo.kt`,
      title: 'AppInfo.kt',
      language: 'kotlin',
      description: 'Modelo de datos ligero e inmutable para categorías y aplicaciones.',
      content: appInfoKt,
    },
    {
      path: 'app/src/main/AndroidManifest.xml',
      title: 'AndroidManifest.xml',
      language: 'xml',
      description: 'Declara el intent-filter CATEGORY_HOME para que Android reconozca la app como Launcher.',
      content: manifestXml,
    },
    {
      path: '.github/workflows/build-apk.yml',
      title: 'build-apk.yml (GitHub)',
      language: 'yaml',
      description: 'Flujo de GitHub Actions que compila el APK en la nube automáticamente al subir el proyecto.',
      content: githubWorkflowYml,
    },
    {
      path: 'app/build.gradle.kts',
      title: 'app/build.gradle.kts',
      language: 'gradle',
      description: 'Configuración de compilación del módulo app con Compose BOM y minificación R8.',
      content: gradleFile,
    },
    {
      path: 'build.gradle.kts',
      title: 'build.gradle.kts',
      language: 'gradle',
      description: 'Archivo Gradle raíz del proyecto Android.',
      content: rootBuildGradle,
    },
    {
      path: 'settings.gradle.kts',
      title: 'settings.gradle.kts',
      language: 'gradle',
      description: 'Repositorios de Google/Maven y definición del módulo :app.',
      content: settingsGradle,
    },
    {
      path: 'gradle.properties',
      title: 'gradle.properties',
      language: 'properties',
      description: 'Opciones de memoria JVM y AndroidX para Gradle.',
      content: gradleProperties,
    },
    {
      path: 'app/proguard-rules.pro',
      title: 'proguard-rules.pro',
      language: 'properties',
      description: 'Reglas de minificación R8 para mantener el APK compacto.',
      content: proguardRules,
    },
    {
      path: 'README.md',
      title: 'README.md',
      language: 'markdown',
      description: 'Guía rápida para compilar el APK en GitHub Actions o Android Studio.',
      content: readmeMd,
    },
  ];
}

function toKotlinEnum(cat: string): string {
  return cat
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toUpperCase();
}

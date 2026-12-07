package com.senda.launcher

import android.Manifest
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import com.senda.launcher.data.AppRepository
import com.senda.launcher.data.LauncherPrefs
import com.senda.launcher.data.WeatherRepository
import com.senda.launcher.model.AppNotificationItem
import com.senda.launcher.model.InstalledApp
import com.senda.launcher.model.LauncherSettings
import com.senda.launcher.model.WeatherInfo
import com.senda.launcher.model.WeatherSourceMode
import com.senda.launcher.service.NotificationStore
import com.senda.launcher.ui.LauncherScreen
import com.senda.launcher.ui.LockScreen
import com.senda.launcher.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private lateinit var repository: AppRepository
    private lateinit var prefs: LauncherPrefs
    private lateinit var weatherRepository: WeatherRepository

    private var appsState by mutableStateOf<List<InstalledApp>>(emptyList())
    private var settingsState by mutableStateOf(LauncherSettings())
    private var pinnedState by mutableStateOf<Set<String>>(emptySet())
    private var recentPackagesState by mutableStateOf<List<String>>(emptyList())
    private var weatherState by mutableStateOf<WeatherInfo?>(null)
    private var weatherRefreshKey by mutableIntStateOf(0)
    private var notificationAccessGranted by mutableStateOf(false)
    private var settingsPageState by mutableStateOf<String?>(null)
    private var isLockedState by mutableStateOf(false)

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                val updated = settingsState.copy(weatherCity = "")
                settingsState = updated
                prefs.saveSettings(updated)
                weatherRefreshKey++
            }
        }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (settingsState.lockScreenEnabled) {
                        isLockedState = true
                    }
                }
                else -> {
                    appsState = repository.loadLaunchableApps(
                        pinnedPackages = pinnedState,
                        focusMode = settingsState.focusMode
                    )
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        }

        repository = AppRepository(this)
        prefs = LauncherPrefs(this)
        weatherRepository = WeatherRepository(this)

        settingsState = prefs.loadSettings()
        pinnedState = prefs.loadPinnedPackages()
        recentPackagesState = prefs.loadRecentPackages()
        weatherState = prefs.loadCachedWeather()
        notificationAccessGranted = NotificationStore.isPermissionGranted(this)
        appsState = repository.loadLaunchableApps(
            pinnedPackages = pinnedState,
            focusMode = settingsState.focusMode
        )

        if (settingsState.dockPackages.isEmpty() && settingsState.dockCount > 0 && appsState.isNotEmpty()) {
            val initialDock = (appsState.filter { it.isPinned } + appsState)
                .distinctBy { it.packageName }
                .take(settingsState.dockCount)
                .map { it.packageName }
            settingsState = settingsState.copy(dockPackages = initialDock)
            prefs.saveSettings(settingsState)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (settingsPageState != null) {
                    settingsPageState = null
                }
            }
        })

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        val screenOffFilter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(systemReceiver, pkgFilter, Context.RECEIVER_NOT_EXPORTED)
            registerReceiver(systemReceiver, screenOffFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(systemReceiver, pkgFilter)
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(systemReceiver, screenOffFilter)
        }

        setContent {
            LaunchedEffect(
                settingsState.showWeather,
                settingsState.weatherCity,
                settingsState.weatherSource,
                weatherRefreshKey
            ) {
                if (settingsState.showWeather) {
                    val fresh = weatherRepository.fetchWeather(
                        cityQuery = settingsState.weatherCity,
                        source = settingsState.weatherSource
                    )
                    if (fresh != null) {
                        weatherState = fresh
                        prefs.saveCachedWeather(fresh)
                    }
                }
            }

            val effectiveWeather = if (
                settingsState.weatherSource == WeatherSourceMode.AUTO &&
                NotificationStore.weatherFromAppNotification != null
            ) {
                NotificationStore.weatherFromAppNotification
            } else {
                weatherState
            }

            val recentApps = remember(appsState, recentPackagesState) {
                val byPkg = appsState.associateBy { it.packageName }
                recentPackagesState.mapNotNull { byPkg[it] }.take(3)
            }

            val dockApps = remember(appsState, settingsState.dockPackages, settingsState.dockCount) {
                if (settingsState.dockCount <= 0) {
                    emptyList()
                } else {
                    val byPkg = appsState.associateBy { it.packageName }
                    val selected = settingsState.dockPackages.mapNotNull { byPkg[it] }
                    val remaining = appsState.filter { candidate ->
                        selected.none { it.packageName == candidate.packageName }
                    }
                    (selected + remaining).take(settingsState.dockCount)
                }
            }

            if (isLockedState && settingsState.lockScreenEnabled) {
                LockScreen(
                    theme = settingsState.theme,
                    weather = effectiveWeather,
                    showWeather = settingsState.showWeather,
                    weatherFahrenheit = settingsState.weatherFahrenheit,
                    notifications = NotificationStore.notifications,
                    notificationPermissionGranted = notificationAccessGranted,
                    onOpenNotification = { item ->
                        isLockedState = false
                        openNotificationItem(item)
                    },
                    onRequestNotificationAccess = {
                        isLockedState = false
                        NotificationStore.openPermissionSettings(this@MainActivity)
                    },
                    onUnlock = { isLockedState = false },
                    onQuickDialer = {
                        try {
                            startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                        }
                    },
                    onQuickCamera = {
                        try {
                            startActivity(
                                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {
                        }
                    }
                )
            } else if (settingsPageState != null) {
                SettingsScreen(
                    settings = settingsState,
                    apps = appsState,
                    pinnedPackages = pinnedState,
                    dockApps = dockApps,
                    notificationPermissionGranted = notificationAccessGranted,
                    initialPage = settingsPageState ?: "main",
                    onUpdateSettings = { next ->
                        val focusChanged = next.focusMode != settingsState.focusMode
                        settingsState = next
                        prefs.saveSettings(next)
                        if (focusChanged) {
                            appsState = repository.loadLaunchableApps(
                                pinnedPackages = pinnedState,
                                focusMode = next.focusMode
                            )
                        }
                    },
                    onTogglePinned = { pkg ->
                        val updated = if (pinnedState.contains(pkg)) pinnedState - pkg else pinnedState + pkg
                        pinnedState = updated
                        prefs.savePinnedPackages(updated)
                        appsState = repository.loadLaunchableApps(
                            pinnedPackages = updated,
                            focusMode = settingsState.focusMode
                        )
                    },
                    onSwapDockSlot = { slotIndex, newPkg ->
                        val limit = if (settingsState.dockCount <= 0) 4 else settingsState.dockCount
                        val slots = dockApps.map { it.packageName }.toMutableList()
                        while (slots.size < limit) {
                            val nextApp = appsState.firstOrNull { a -> slots.none { it == a.packageName } }
                                ?: break
                            slots.add(nextApp.packageName)
                        }
                        if (slotIndex in slots.indices) {
                            val existingIdx = slots.indexOf(newPkg)
                            if (existingIdx >= 0 && existingIdx != slotIndex) {
                                slots[existingIdx] = slots[slotIndex]
                            }
                            slots[slotIndex] = newPkg
                            val next = settingsState.copy(dockPackages = slots.take(limit))
                            settingsState = next
                            prefs.saveSettings(next)
                        }
                        settingsPageState = null
                    },
                    onRequestWeatherGps = {
                        if (weatherRepository.hasLocationPermission()) {
                            val updated = settingsState.copy(weatherCity = "")
                            settingsState = updated
                            prefs.saveSettings(updated)
                            weatherRefreshKey++
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    onRequestNotificationAccess = {
                        NotificationStore.openPermissionSettings(this@MainActivity)
                    },
                    onOpenRestrictedSettings = {
                        NotificationStore.openAppDetailsSettings(this@MainActivity)
                    },
                    onTestLock = {
                        settingsPageState = null
                        isLockedState = true
                    },
                    onClose = { settingsPageState = null }
                )
            } else {
                LauncherScreen(
                    apps = appsState,
                    recentApps = recentApps,
                    dockApps = dockApps,
                    settings = settingsState,
                    weather = effectiveWeather,
                    notifications = NotificationStore.notifications,
                    notificationPermissionGranted = notificationAccessGranted,
                    loadIcon = { pkg -> repository.getAppIcon(pkg) },
                    onOpenSettings = { page -> settingsPageState = page },
                    onSwapDockSlot = { slotIndex -> settingsPageState = "swap:$slotIndex" },
                    onWeatherClick = { openSelectedWeatherApp() },
                    onOpenNotification = { item -> openNotificationItem(item) },
                    onDismissNotification = { key -> NotificationStore.dismiss(key) },
                    onClearNotifications = { NotificationStore.clearDismissible() },
                    onRequestNotificationAccess = {
                        NotificationStore.openPermissionSettings(this@MainActivity)
                    },
                    onLockNow = { isLockedState = true },
                    onLaunchApp = { pkg ->
                        recentPackagesState = prefs.recordLaunch(pkg)
                        repository.launchApp(pkg)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        notificationAccessGranted = NotificationStore.isPermissionGranted(this)
        if (notificationAccessGranted) {
            NotificationStore.refreshFromListener()
        }
    }

    private fun openSelectedWeatherApp() {
        val candidates = listOf(
            settingsState.weatherAppPackage,
            "de.wetteronline.wetterapp",
            "de.wetteronline.wetterapp.pro"
        ).filter { it.isNotBlank() }.distinct()

        for (pkg in candidates) {
            try {
                val intent = packageManager.getLaunchIntentForPackage(pkg)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    return
                }
            } catch (_: Exception) {
            }
        }
        settingsPageState = "main"
    }

    private fun openNotificationItem(item: AppNotificationItem) {
        try {
            val pi = item.contentIntent
            if (pi != null) {
                pi.send()
                return
            }
        } catch (_: Exception) {
        }
        try {
            repository.launchApp(item.packageName)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(systemReceiver)
        } catch (_: Exception) {
        }
    }
}

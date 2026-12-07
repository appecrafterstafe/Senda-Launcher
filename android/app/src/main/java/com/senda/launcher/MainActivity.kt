package com.senda.launcher

import android.Manifest
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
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

class MainActivity : FragmentActivity() {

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
    private var locationPermissionGranted by mutableStateOf(false)
    private var isDefaultHomeGranted by mutableStateOf(false)
    private var biometricAvailable by mutableStateOf(false)
    private var settingsPageState by mutableStateOf<String?>(null)
    private var isLockedState by mutableStateOf(false)
    private var lockErrorHint by mutableStateOf<String?>(null)

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            locationPermissionGranted = granted
            if (granted) {
                val updated = settingsState.copy(weatherCity = "")
                settingsState = updated
                prefs.saveSettings(updated)
                weatherRefreshKey++
            } else if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                NotificationStore.openAppDetailsSettings(this)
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
                Intent.ACTION_SCREEN_ON -> {
                    if (settingsState.lockScreenEnabled && isLockedState) {
                        try {
                            val showLock = Intent(this@MainActivity, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            startActivity(showLock)
                        } catch (_: Exception) {
                        }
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
        configureShowWhenLocked()

        repository = AppRepository(this)
        prefs = LauncherPrefs(this)
        weatherRepository = WeatherRepository(this)

        settingsState = prefs.loadSettings()
        pinnedState = prefs.loadPinnedPackages()
        recentPackagesState = prefs.loadRecentPackages()
        weatherState = prefs.loadCachedWeather()
        refreshPermissionStates()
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
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(systemReceiver, pkgFilter, Context.RECEIVER_NOT_EXPORTED)
            registerReceiver(systemReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(systemReceiver, pkgFilter)
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(systemReceiver, screenFilter)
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
                    clockScale = settingsState.clockScale,
                    weather = effectiveWeather,
                    showWeather = settingsState.showWeather,
                    weatherFahrenheit = settingsState.weatherFahrenheit,
                    notifications = NotificationStore.notifications,
                    notificationPermissionGranted = notificationAccessGranted,
                    fingerprintEnabled = settingsState.fingerprintUnlock && biometricAvailable,
                    fingerprintHint = lockErrorHint,
                    onOpenNotification = { item ->
                        if (settingsState.fingerprintUnlock && biometricAvailable) {
                            promptFingerprintUnlock {
                                unlockScreen()
                                openNotificationItem(item)
                            }
                        } else {
                            unlockScreen()
                            openNotificationItem(item)
                        }
                    },
                    onRequestNotificationAccess = {
                        unlockScreen()
                        NotificationStore.openPermissionSettings(this@MainActivity)
                    },
                    onFingerprintUnlock = {
                        promptFingerprintUnlock { unlockScreen() }
                    },
                    onUnlock = {
                        if (settingsState.fingerprintUnlock && biometricAvailable) {
                            promptFingerprintUnlock { unlockScreen() }
                        } else {
                            unlockScreen()
                        }
                    },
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
                    locationPermissionGranted = locationPermissionGranted,
                    isDefaultLauncher = isDefaultHomeGranted,
                    biometricAvailable = biometricAvailable,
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
                    onOpenDefaultHomeSettings = {
                        openSettingsIntent(Settings.ACTION_HOME_SETTINGS)
                    },
                    onOpenSecuritySettings = {
                        openSettingsIntent(Settings.ACTION_SECURITY_SETTINGS)
                    },
                    onTestLock = {
                        settingsPageState = null
                        lockErrorHint = null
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
                    onOpenRestrictedSettings = {
                        NotificationStore.openAppDetailsSettings(this@MainActivity)
                    },
                    onLockNow = {
                        lockErrorHint = null
                        isLockedState = true
                    },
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
        val prevLocation = locationPermissionGranted
        refreshPermissionStates()
        if (notificationAccessGranted) {
            NotificationStore.requestRebind(this)
        }
        if (!prevLocation && locationPermissionGranted) {
            weatherRefreshKey++
        }
    }

    @Suppress("DEPRECATION")
    private fun configureShowWhenLocked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun refreshPermissionStates() {
        notificationAccessGranted = NotificationStore.isPermissionGranted(this)
        locationPermissionGranted = weatherRepository.hasLocationPermission()
        isDefaultHomeGranted = checkIsDefaultLauncher()
        biometricAvailable = checkBiometricAvailable()
    }

    private fun checkIsDefaultLauncher(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == packageName
        } catch (_: Exception) {
            false
        }
    }

    private fun checkBiometricAvailable(): Boolean {
        return try {
            val manager = BiometricManager.from(this)
            manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    private fun promptFingerprintUnlock(onUnlocked: () -> Unit) {
        try {
            val executor = ContextCompat.getMainExecutor(this)
            val prompt = BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        lockErrorHint = null
                        onUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                            errorCode == BiometricPrompt.ERROR_USER_CANCELED
                        ) {
                            lockErrorHint = null
                        } else {
                            lockErrorHint = errString.toString()
                        }
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        lockErrorHint = "Huella no reconocida, intenta de nuevo"
                    }
                }
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Senda Launcher")
                .setSubtitle("Desbloquea con tu huella digital")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .setNegativeButtonText("Cancelar")
                .build()
            prompt.authenticate(info)
        } catch (_: Exception) {
            unlockScreen()
        }
    }

    private fun unlockScreen() {
        isLockedState = false
        lockErrorHint = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val km = getSystemService(KeyguardManager::class.java)
                if (km != null && km.isKeyguardLocked && !km.isKeyguardSecure) {
                    km.requestDismissKeyguard(this, null)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun openSettingsIntent(action: String) {
        try {
            startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            NotificationStore.openAppDetailsSettings(this)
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

package com.senda.launcher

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
import com.senda.launcher.data.AppRepository
import com.senda.launcher.model.InstalledApp
import com.senda.launcher.ui.LauncherScreen
import com.senda.launcher.ui.LockScreen

class MainActivity : ComponentActivity() {

    private lateinit var repository: AppRepository
    private var appsState by mutableStateOf<List<InstalledApp>>(emptyList())
    private var isLockedState by mutableStateOf(false)
    private var isEReaderState by mutableStateOf(false)

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> isLockedState = true
                else -> appsState = repository.loadLaunchableApps()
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
        appsState = repository.loadLaunchableApps()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Mantiene al usuario en la pantalla Home del launcher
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
            if (isLockedState) {
                LockScreen(
                    isEReaderMode = isEReaderState,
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
                    isEReaderMode = isEReaderState,
                    onToggleEReader = { isEReaderState = !isEReaderState },
                    onLockNow = { isLockedState = true },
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

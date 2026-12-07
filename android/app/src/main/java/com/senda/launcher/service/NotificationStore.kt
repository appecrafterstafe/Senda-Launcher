package com.senda.launcher.service

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.senda.launcher.model.AppNotificationItem
import com.senda.launcher.model.WeatherInfo
import java.lang.ref.WeakReference

object NotificationStore {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var serviceRef: WeakReference<SendaNotificationListener>? = null

    var notifications by mutableStateOf<List<AppNotificationItem>>(emptyList())
        private set

    var weatherFromAppNotification by mutableStateOf<WeatherInfo?>(null)
        private set

    fun attachService(service: SendaNotificationListener) {
        serviceRef = WeakReference(service)
    }

    fun detachService() {
        serviceRef = null
    }

    fun update(items: List<AppNotificationItem>, weatherInfo: WeatherInfo?) {
        mainHandler.post {
            notifications = items
            weatherFromAppNotification = weatherInfo
        }
    }

    fun dismiss(key: String) {
        try {
            serviceRef?.get()?.cancelNotification(key)
        } catch (_: Exception) {
        }
        mainHandler.post {
            notifications = notifications.filterNot { it.key == key }
        }
    }

    fun clearDismissible() {
        val keys = notifications.map { it.key }
        keys.forEach { key ->
            try {
                serviceRef?.get()?.cancelNotification(key)
            } catch (_: Exception) {
            }
        }
        mainHandler.post {
            notifications = emptyList()
        }
    }

    fun refreshFromListener() {
        serviceRef?.get()?.refreshActive()
    }

    fun isPermissionGranted(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val prefix = "${context.packageName}/"
        return flat.split(":").any { it.startsWith(prefix) || it.contains(context.packageName) }
    }

    fun openPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

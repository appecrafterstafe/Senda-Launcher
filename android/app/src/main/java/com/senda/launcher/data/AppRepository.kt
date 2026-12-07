package com.senda.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.senda.launcher.classifier.AutoCategorizer
import com.senda.launcher.model.InstalledApp

class AppRepository(private val context: Context) {

    private val defaultPinned = setOf(
        "com.google.android.dialer",
        "com.whatsapp",
        "notion.id",
        "com.google.android.calendar",
        "com.spotify.music",
        "com.android.camera2"
    )

    fun loadLaunchableApps(focusMode: Boolean = false): List<InstalledApp> {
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

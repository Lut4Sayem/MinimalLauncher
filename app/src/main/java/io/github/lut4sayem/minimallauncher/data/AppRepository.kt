package io.github.lut4sayem.minimallauncher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import io.github.lut4sayem.minimallauncher.model.AppInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

class AppRepository(
    private val context: Context
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)

    /** Installed launchable apps, re-emitted whenever an app is installed, updated or removed. */
    val installedApps: Flow<List<AppInfo>> = callbackFlow {
        fun reload() {
            trySend(loadApps())
        }

        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
            override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
            override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        }

        reload()
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { launcherApps.unregisterCallback(callback) }
    }.conflate()

    private fun loadApps(): List<AppInfo> {
        val user = Process.myUserHandle()
        return launcherApps.getActivityList(null, user)
            .map { info ->
                AppInfo(
                    name = info.label.toString(),
                    packageName = info.applicationInfo.packageName,
                    component = info.componentName,
                    user = user
                )
            }
            .filter { app -> app.packageName != context.packageName }
            .distinctBy { app -> app.packageName }
            .sortedBy { app -> app.name.lowercase() }
    }
}

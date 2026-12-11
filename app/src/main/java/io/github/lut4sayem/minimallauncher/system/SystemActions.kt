package io.github.lut4sayem.minimallauncher.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import io.github.lut4sayem.minimallauncher.model.AppInfo

fun Context.launchApp(app: AppInfo) {
    try {
        getSystemService(LauncherApps::class.java)
            .startMainActivity(app.component, app.user, null, null)
    } catch (e: Exception) {
        toast("Can't open ${app.name}")
    }
}

fun Context.openAppInfo(app: AppInfo) {
    getSystemService(LauncherApps::class.java)
        .startAppDetailsActivity(app.component, app.user, null, null)
}

fun Context.uninstall(app: AppInfo) {
    safeStart(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")))
}

fun Context.openAlarms() = safeStart(Intent(AlarmClock.ACTION_SHOW_ALARMS))

fun Context.openCalendar() = safeStart(
    Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}"))
)

fun Context.openCamera() = safeStart(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

fun Context.webSearch(query: String) = safeStart(
    Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query)
)

fun Context.openHomeSettings() = safeStart(Intent(Settings.ACTION_HOME_SETTINGS))

fun Context.openSourceCode() = safeStart(
    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Lut4Sayem/MinimalLauncher"))
)

@SuppressLint("WrongConstant")
fun Context.expandNotifications() {
    // No public API for this; StatusBarManager.expandNotificationsPanel works on stock and most OEM builds.
    try {
        val statusBar = getSystemService("statusbar")
        Class.forName("android.app.StatusBarManager")
            .getMethod("expandNotificationsPanel")
            .invoke(statusBar)
    } catch (e: Exception) {
        toast("Can't open notifications on this phone")
    }
}

fun Context.lockScreen() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        toast("Double-tap to lock needs Android 9 or newer")
        return
    }
    val service = LockService.instance
    if (service != null) {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
    } else {
        toast("Turn on \"Minimal: double-tap to lock\" in Accessibility")
        safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
}

fun Context.isDefaultLauncher(): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    return packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName == packageName
}

/** Battery level 0–100, or null if unknown. */
fun Context.batteryLevel(): Int? {
    val status = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    return if (level >= 0 && scale > 0) level * 100 / scale else null
}

fun Context.nextAlarmMillis(): Long? =
    getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime

fun Context.toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

private fun Context.safeStart(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        toast("No app found for this")
    }
}

/** Only used to lock the screen on double-tap (GLOBAL_ACTION_LOCK_SCREEN). It reads no screen content. */
class LockService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        var instance: LockService? = null
            private set
    }
}

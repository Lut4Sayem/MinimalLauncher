package io.github.lut4sayem.minimallauncher.model

import android.content.ComponentName
import android.os.UserHandle

data class AppInfo(
    val name: String,
    val packageName: String,
    val component: ComponentName,
    val user: UserHandle
)

/** One entry on the home screen: an app or a folder of apps. */
sealed interface HomeEntry {
    val label: String

    data class App(val app: AppInfo) : HomeEntry {
        override val label get() = app.name
    }

    data class Folder(val name: String, val apps: List<AppInfo>) : HomeEntry {
        override val label get() = name
    }
}

package io.github.lut4sayem.minimallauncher

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lut4sayem.minimallauncher.data.AppRepository
import io.github.lut4sayem.minimallauncher.data.ArtworkStore
import io.github.lut4sayem.minimallauncher.data.FOLDER_PREFIX
import io.github.lut4sayem.minimallauncher.data.Gesture
import io.github.lut4sayem.minimallauncher.data.GestureAction
import io.github.lut4sayem.minimallauncher.data.LauncherPrefs
import io.github.lut4sayem.minimallauncher.data.LauncherSettings
import io.github.lut4sayem.minimallauncher.model.AppInfo
import io.github.lut4sayem.minimallauncher.model.HomeEntry
import io.github.lut4sayem.minimallauncher.system.expandNotifications
import io.github.lut4sayem.minimallauncher.system.isDefaultLauncher
import io.github.lut4sayem.minimallauncher.system.launchApp
import io.github.lut4sayem.minimallauncher.system.lockScreen
import io.github.lut4sayem.minimallauncher.system.openAlarms
import io.github.lut4sayem.minimallauncher.system.openAppInfo
import io.github.lut4sayem.minimallauncher.system.openCalendar
import io.github.lut4sayem.minimallauncher.system.openCamera
import io.github.lut4sayem.minimallauncher.system.openHomeSettings
import io.github.lut4sayem.minimallauncher.system.openSourceCode
import io.github.lut4sayem.minimallauncher.system.toast
import io.github.lut4sayem.minimallauncher.system.uninstall
import io.github.lut4sayem.minimallauncher.system.webSearch
import io.github.lut4sayem.minimallauncher.ui.AppDrawerScreen
import io.github.lut4sayem.minimallauncher.ui.AppMenu
import io.github.lut4sayem.minimallauncher.ui.AppMenuActions
import io.github.lut4sayem.minimallauncher.ui.ArtworkScreen
import io.github.lut4sayem.minimallauncher.ui.CustomiseActions
import io.github.lut4sayem.minimallauncher.ui.CustomiseScreen
import io.github.lut4sayem.minimallauncher.ui.FirstRunOverlay
import io.github.lut4sayem.minimallauncher.ui.FolderPanel
import io.github.lut4sayem.minimallauncher.ui.FolderPickerDialog
import io.github.lut4sayem.minimallauncher.ui.GesturesScreen
import io.github.lut4sayem.minimallauncher.ui.HiddenAppsScreen
import io.github.lut4sayem.minimallauncher.ui.HomeActions
import io.github.lut4sayem.minimallauncher.ui.HomeScreen
import io.github.lut4sayem.minimallauncher.ui.LocalArtwork
import io.github.lut4sayem.minimallauncher.ui.LocalArtworkTransform
import io.github.lut4sayem.minimallauncher.ui.LocalPalette
import io.github.lut4sayem.minimallauncher.ui.TextInputDialog
import io.github.lut4sayem.minimallauncher.ui.paletteFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, DRAWER, CUSTOMISE, HIDDEN, ARTWORK, GESTURES }

class MainActivity : ComponentActivity() {

    /** Bumped when the Home button is pressed while we're already in front. */
    private var homePresses by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Launcher(homePresses)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePresses++
    }
}

private sealed interface Dialog {
    data class Menu(val app: AppInfo) : Dialog
    data class RenameApp(val app: AppInfo) : Dialog
    data class PickFolder(val app: AppInfo) : Dialog
    data class EditFolder(val name: String) : Dialog
}

@Composable
fun Launcher(homePresses: Int) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val scope = rememberCoroutineScope()

    val appRepository = remember { AppRepository(context) }
    val prefs = remember { LauncherPrefs(context) }
    val artworkStore = remember { ArtworkStore(context) }

    val rawApps by appRepository.installedApps.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by prefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val s = settings ?: return

    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var focusSearch by remember { mutableStateOf(false) }
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<Dialog?>(null) }
    var firstRunDismissed by remember { mutableStateOf(false) }

    // Renames applied, hidden apps split out, sorted by shown name.
    val apps = remember(rawApps, s.renames) {
        rawApps.map { app -> s.renames[app.packageName]?.let { app.copy(name = it) } ?: app }
            .sortedBy { it.name.lowercase() }
    }
    val visibleApps = remember(apps, s.hiddenApps) { apps.filterNot { it.packageName in s.hiddenApps } }
    val hiddenApps = remember(apps, s.hiddenApps) { apps.filter { it.packageName in s.hiddenApps } }
    val byPackage = remember(apps) { apps.associateBy { it.packageName } }
    val homeEntries = remember(s.homeEntries, s.folders, byPackage) { resolveHome(s, byPackage) }

    val artwork by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, s.artworkVersion) {
        value = if (s.artworkVersion == 0L) null else withContext(Dispatchers.IO) {
            artworkStore.load()?.asImageBitmap()
        }
    }

    val palette = paletteFor(s.layout, Color(s.accent))
    LaunchedEffect(palette.isLight) {
        val transparent = AndroidColor.TRANSPARENT
        activity.enableEdgeToEdge(
            statusBarStyle = if (palette.isLight) SystemBarStyle.light(transparent, transparent) else SystemBarStyle.dark(transparent),
            navigationBarStyle = if (palette.isLight) SystemBarStyle.light(transparent, transparent) else SystemBarStyle.dark(transparent)
        )
    }

    fun goHome() {
        screen = Screen.HOME
        openFolder = null
        dialog = null
        focusSearch = false
    }
    LaunchedEffect(homePresses) { if (homePresses > 0) goHome() }
    BackHandler(enabled = screen != Screen.HOME || openFolder != null) {
        when {
            openFolder != null -> openFolder = null
            screen in listOf(Screen.HIDDEN, Screen.ARTWORK, Screen.GESTURES) -> screen = Screen.CUSTOMISE
            else -> goHome()
        }
    }

    fun launch(app: AppInfo) {
        context.launchApp(app)
        goHome()
    }

    fun openDrawer(search: Boolean) {
        focusSearch = search
        screen = Screen.DRAWER
    }

    fun runGesture(gesture: Gesture) {
        when (s.gestures.getValue(gesture)) {
            GestureAction.NONE -> Unit
            GestureAction.DRAWER -> openDrawer(false)
            GestureAction.SEARCH -> openDrawer(true)
            GestureAction.NOTIFICATIONS -> context.expandNotifications()
            GestureAction.CAMERA -> context.openCamera()
            GestureAction.LOCK -> context.lockScreen()
            GestureAction.CUSTOMISE -> screen = Screen.CUSTOMISE
            GestureAction.WEB_SEARCH -> context.webSearch("")
        }
    }

    val pickPicture = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { artworkStore.save(uri) }
            if (ok) {
                prefs.setArtwork(s.artwork.copy(scale = 1f, offsetX = 0f, offsetY = 0f), System.currentTimeMillis())
            } else {
                context.toast("Couldn't read that picture")
            }
        }
    }

    val versionName = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = palette.accent)) {
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalArtwork provides artwork,
            LocalArtworkTransform provides s.artwork
        ) {
            Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        if (targetState == Screen.DRAWER) {
                            slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        } else if (initialState == Screen.DRAWER && targetState == Screen.HOME) {
                            fadeIn(tween(220)) togetherWith slideOutVertically(tween(150)) { it / 3 } + fadeOut(tween(150))
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "screen"
                ) { target ->
                    when (target) {
                        Screen.HOME -> HomeScreen(
                            layout = s.layout,
                            entries = homeEntries,
                            use24h = s.use24h,
                            outlineDigits = s.outlineDigits,
                            actions = HomeActions(
                                openEntry = { entry ->
                                    when (entry) {
                                        is HomeEntry.App -> launch(entry.app)
                                        is HomeEntry.Folder -> openFolder = entry.name
                                    }
                                },
                                openDrawer = ::openDrawer,
                                gesture = ::runGesture,
                                openAlarms = { context.openAlarms() },
                                openCalendar = { context.openCalendar() }
                            )
                        )

                        Screen.DRAWER -> AppDrawerScreen(
                            apps = visibleApps,
                            focusSearch = focusSearch,
                            onLaunch = ::launch,
                            onLongPress = { dialog = Dialog.Menu(it) },
                            onWebSearch = { context.webSearch(it); goHome() }
                        )

                        Screen.CUSTOMISE -> CustomiseScreen(
                            settings = s,
                            homeEntries = homeEntries,
                            versionName = versionName,
                            onBack = ::goHome,
                            actions = CustomiseActions(
                                setLayout = { scope.launch { prefs.setLayout(it) } },
                                setAccent = { scope.launch { prefs.setAccent(it) } },
                                setUse24h = { scope.launch { prefs.setUse24h(it) } },
                                setOutline = { scope.launch { prefs.setOutlineDigits(it) } },
                                setHomeOrder = { scope.launch { prefs.setHomeEntries(it) } },
                                openArtwork = { screen = Screen.ARTWORK },
                                openGestures = { screen = Screen.GESTURES },
                                openHidden = { screen = Screen.HIDDEN },
                                openDefaultSettings = { context.openHomeSettings() },
                                openSource = { context.openSourceCode() }
                            )
                        )

                        Screen.HIDDEN -> HiddenAppsScreen(
                            hidden = hiddenApps,
                            onUnhide = { app -> scope.launch { prefs.setHidden(app.packageName, false) } },
                            onBack = { screen = Screen.CUSTOMISE }
                        )

                        Screen.GESTURES -> GesturesScreen(
                            gestures = s.gestures,
                            onChange = { g, a -> scope.launch { prefs.setGesture(g, a) } },
                            onBack = { screen = Screen.CUSTOMISE }
                        )

                        Screen.ARTWORK -> ArtworkScreen(
                            initial = s.artwork,
                            hasPicture = artwork != null,
                            onPickPicture = {
                                pickPicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onSave = { t ->
                                scope.launch { prefs.setArtwork(t, null) }
                                screen = Screen.CUSTOMISE
                            },
                            onBack = { screen = Screen.CUSTOMISE }
                        )
                    }
                }

                // Folder panel over the home screen.
                val folderName = openFolder
                if (screen == Screen.HOME && folderName != null) {
                    val folderApps = s.folders[folderName].orEmpty().mapNotNull { byPackage[it] }
                    FolderPanel(
                        name = folderName,
                        apps = folderApps,
                        onLaunch = ::launch,
                        onRemove = { app -> scope.launch { prefs.removeFromFolder(folderName, app.packageName) } },
                        onEdit = { dialog = Dialog.EditFolder(folderName) },
                        onDismiss = { openFolder = null }
                    )
                }

                when (val d = dialog) {
                    is Dialog.Menu -> AppMenu(
                        app = d.app,
                        onHome = d.app.packageName in s.homeEntries,
                        actions = AppMenuActions(
                            toggleHome = {
                                if (d.app.packageName !in s.homeEntries && s.homeEntries.size >= 8) {
                                    context.toast("Home holds 8 entries. Remove one in Customise first.")
                                } else {
                                    scope.launch { prefs.toggleHome(d.app.packageName) }
                                }
                            },
                            addToFolder = { dialog = Dialog.PickFolder(d.app) },
                            rename = { dialog = Dialog.RenameApp(d.app) },
                            hide = { scope.launch { prefs.setHidden(d.app.packageName, true) } },
                            appInfo = { context.openAppInfo(d.app) },
                            uninstall = { context.uninstall(d.app) }
                        ),
                        onDismiss = { if (dialog == d) dialog = null }
                    )

                    is Dialog.RenameApp -> TextInputDialog(
                        title = "Rename",
                        initial = d.app.name,
                        confirm = "Save",
                        onConfirm = { name ->
                            val original = rawApps.firstOrNull { it.packageName == d.app.packageName }?.name
                            scope.launch { prefs.rename(d.app.packageName, name.takeIf { it.trim() != original }) }
                            dialog = null
                        },
                        onDismiss = { dialog = null },
                        extraAction = if (d.app.packageName in s.renames) {
                            "Reset" to { scope.launch { prefs.rename(d.app.packageName, null) }; dialog = null }
                        } else null
                    )

                    is Dialog.PickFolder -> FolderPickerDialog(
                        folders = s.folders.keys.sorted(),
                        onPick = { name ->
                            val isNew = name.trim() !in s.folders
                            if (isNew && s.homeEntries.size >= 8) {
                                context.toast("Home holds 8 entries. Remove one in Customise first.")
                            } else {
                                scope.launch { prefs.addToFolder(name, d.app.packageName) }
                            }
                            dialog = null
                        },
                        onDismiss = { dialog = null }
                    )

                    is Dialog.EditFolder -> TextInputDialog(
                        title = "Edit folder",
                        initial = d.name,
                        confirm = "Save",
                        onConfirm = { name ->
                            scope.launch { prefs.renameFolder(d.name, name) }
                            openFolder = null
                            dialog = null
                        },
                        onDismiss = { dialog = null },
                        extraAction = "Delete folder" to {
                            scope.launch { prefs.deleteFolder(d.name) }
                            openFolder = null
                            dialog = null
                        }
                    )

                    null -> Unit
                }

                if (!s.firstRunDone && !firstRunDismissed && !context.isDefaultLauncher()) {
                    FirstRunOverlay(
                        onSetDefault = {
                            firstRunDismissed = true
                            scope.launch { prefs.setFirstRunDone() }
                            context.openHomeSettings()
                        },
                        onLater = {
                            firstRunDismissed = true
                            scope.launch { prefs.setFirstRunDone() }
                        }
                    )
                }
            }
        }
    }
}

/** Home entries in saved order; uninstalled apps drop out. */
private fun resolveHome(s: LauncherSettings, byPackage: Map<String, AppInfo>): List<HomeEntry> =
    s.homeEntries.mapNotNull { key ->
        if (key.startsWith(FOLDER_PREFIX)) {
            val name = key.removePrefix(FOLDER_PREFIX)
            val apps = s.folders[name].orEmpty().mapNotNull { byPackage[it] }
            HomeEntry.Folder(name, apps)
        } else {
            byPackage[key]?.let { HomeEntry.App(it) }
        }
    }


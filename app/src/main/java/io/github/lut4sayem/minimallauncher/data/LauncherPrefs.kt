package io.github.lut4sayem.minimallauncher.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// Same store name as v0.x so existing home favorites survive the update.
private val Context.launcherDataStore by preferencesDataStore(name = "favorites")

enum class PosterLayout { FRAMES, GLASS, EDITORIAL }

enum class Gesture(val label: String) {
    SWIPE_UP("Swipe up"),
    SWIPE_DOWN("Swipe down"),
    SWIPE_LEFT("Swipe left"),
    SWIPE_RIGHT("Swipe right"),
    DOUBLE_TAP("Double-tap"),
    LONG_PRESS("Long-press")
}

enum class GestureAction(val label: String) {
    NONE("Nothing"),
    DRAWER("App drawer"),
    SEARCH("Search"),
    NOTIFICATIONS("Notifications"),
    CAMERA("Camera"),
    LOCK("Lock screen"),
    CUSTOMISE("Customise"),
    WEB_SEARCH("Web search")
}

val DEFAULT_GESTURES = mapOf(
    Gesture.SWIPE_UP to GestureAction.DRAWER,
    Gesture.SWIPE_DOWN to GestureAction.NOTIFICATIONS,
    Gesture.SWIPE_LEFT to GestureAction.CAMERA,
    Gesture.SWIPE_RIGHT to GestureAction.SEARCH,
    Gesture.DOUBLE_TAP to GestureAction.LOCK,
    Gesture.LONG_PRESS to GestureAction.CUSTOMISE
)

const val FOLDER_PREFIX = "folder:"
const val MAX_HOME_ENTRIES = 8
const val DEFAULT_ACCENT = 0xFFF26B1D.toInt()

/** Where the picture sits inside its frame: scale around the centre, then offset as a fraction of the frame. */
data class ArtworkTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val darken: Float = 0.25f
)

data class LauncherSettings(
    /** Package names and "folder:Name" entries, in home-screen order. */
    val homeEntries: List<String> = emptyList(),
    val folders: Map<String, List<String>> = emptyMap(),
    val hiddenApps: Set<String> = emptySet(),
    val renames: Map<String, String> = emptyMap(),
    val layout: PosterLayout = PosterLayout.FRAMES,
    val accent: Int = DEFAULT_ACCENT,
    val use24h: Boolean = true,
    val outlineDigits: Boolean = true,
    /** 0 means no picture chosen; otherwise changes each time a new picture is saved. */
    val artworkVersion: Long = 0L,
    val artwork: ArtworkTransform = ArtworkTransform(),
    val gestures: Map<Gesture, GestureAction> = DEFAULT_GESTURES,
    val firstRunDone: Boolean = false
)

class LauncherPrefs(context: Context) {

    private val dataStore = context.applicationContext.launcherDataStore

    val settings: Flow<LauncherSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map(::read)

    suspend fun edit(block: (MutablePreferences, LauncherSettings) -> Unit) {
        dataStore.edit { prefs -> block(prefs, read(prefs)) }
    }

    suspend fun setHomeEntries(entries: List<String>) = edit { p, _ ->
        p[HOME] = encodeList(entries.distinct().take(MAX_HOME_ENTRIES))
    }

    suspend fun toggleHome(packageName: String) = edit { p, s ->
        val next = if (packageName in s.homeEntries) {
            s.homeEntries - packageName
        } else {
            s.homeEntries + packageName
        }
        p[HOME] = encodeList(next.take(MAX_HOME_ENTRIES))
    }

    suspend fun addToFolder(folder: String, packageName: String) = edit { p, s ->
        val name = cleanFolderName(folder)
        if (name.isEmpty()) return@edit
        val folders = s.folders.toMutableMap()
        folders[name] = (folders[name].orEmpty() + packageName).distinct()
        p[FOLDERS] = encodeFolders(folders)
        val entry = FOLDER_PREFIX + name
        if (entry !in s.homeEntries) {
            p[HOME] = encodeList((s.homeEntries + entry).take(MAX_HOME_ENTRIES))
        }
    }

    suspend fun removeFromFolder(folder: String, packageName: String) = edit { p, s ->
        val folders = s.folders.toMutableMap()
        folders[folder] = folders[folder].orEmpty() - packageName
        p[FOLDERS] = encodeFolders(folders)
    }

    suspend fun renameFolder(old: String, new: String) = edit { p, s ->
        val name = cleanFolderName(new)
        if (name.isEmpty() || name == old) return@edit
        val folders = s.folders.toMutableMap()
        folders[name] = (folders[name].orEmpty() + folders.remove(old).orEmpty()).distinct()
        p[FOLDERS] = encodeFolders(folders)
        p[HOME] = encodeList(
            s.homeEntries.map { if (it == FOLDER_PREFIX + old) FOLDER_PREFIX + name else it }.distinct()
        )
    }

    suspend fun deleteFolder(name: String) = edit { p, s ->
        p[FOLDERS] = encodeFolders(s.folders - name)
        p[HOME] = encodeList(s.homeEntries - (FOLDER_PREFIX + name))
    }

    suspend fun setHidden(packageName: String, hidden: Boolean) = edit { p, s ->
        p[HIDDEN] = if (hidden) s.hiddenApps + packageName else s.hiddenApps - packageName
    }

    suspend fun rename(packageName: String, label: String?) = edit { p, s ->
        val renames = s.renames.toMutableMap()
        if (label.isNullOrBlank()) renames.remove(packageName) else renames[packageName] = label.trim()
        p[RENAMES] = encodeMap(renames)
    }

    suspend fun setLayout(layout: PosterLayout) = edit { p, _ -> p[LAYOUT] = layout.name }
    suspend fun setAccent(color: Int) = edit { p, _ -> p[ACCENT] = color }
    suspend fun setUse24h(value: Boolean) = edit { p, _ -> p[USE_24H] = value }
    suspend fun setOutlineDigits(value: Boolean) = edit { p, _ -> p[OUTLINE] = value }
    suspend fun setFirstRunDone() = edit { p, _ -> p[FIRST_RUN_DONE] = true }

    suspend fun setGesture(gesture: Gesture, action: GestureAction) = edit { p, _ ->
        p[stringPreferencesKey("gesture_${gesture.name}")] = action.name
    }

    suspend fun setArtwork(transform: ArtworkTransform, newVersion: Long?) = edit { p, _ ->
        p[ART_SCALE] = transform.scale
        p[ART_X] = transform.offsetX
        p[ART_Y] = transform.offsetY
        p[ART_DARKEN] = transform.darken
        if (newVersion != null) p[ART_VERSION] = newVersion
    }

    private fun read(p: Preferences) = LauncherSettings(
        homeEntries = decodeList(p[HOME]),
        folders = decodeFolders(p[FOLDERS]),
        hiddenApps = p[HIDDEN].orEmpty(),
        renames = decodeMap(p[RENAMES]),
        layout = p[LAYOUT]?.let { runCatching { PosterLayout.valueOf(it) }.getOrNull() } ?: PosterLayout.FRAMES,
        accent = p[ACCENT] ?: DEFAULT_ACCENT,
        use24h = p[USE_24H] ?: true,
        outlineDigits = p[OUTLINE] ?: true,
        artworkVersion = p[ART_VERSION] ?: 0L,
        artwork = ArtworkTransform(
            scale = p[ART_SCALE] ?: 1f,
            offsetX = p[ART_X] ?: 0f,
            offsetY = p[ART_Y] ?: 0f,
            darken = p[ART_DARKEN] ?: 0.25f
        ),
        gestures = Gesture.entries.associateWith { g ->
            p[stringPreferencesKey("gesture_${g.name}")]
                ?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: DEFAULT_GESTURES.getValue(g)
        },
        firstRunDone = p[FIRST_RUN_DONE] ?: false
    )

    private companion object {
        val HOME = stringPreferencesKey("favorite_packages")
        val FOLDERS = stringPreferencesKey("folders")
        val HIDDEN = stringSetPreferencesKey("hidden_apps")
        val RENAMES = stringPreferencesKey("renames")
        val LAYOUT = stringPreferencesKey("layout")
        val ACCENT = intPreferencesKey("accent")
        val USE_24H = booleanPreferencesKey("use_24h")
        val OUTLINE = booleanPreferencesKey("outline_digits")
        val ART_VERSION = longPreferencesKey("artwork_version")
        val ART_SCALE = floatPreferencesKey("artwork_scale")
        val ART_X = floatPreferencesKey("artwork_x")
        val ART_Y = floatPreferencesKey("artwork_y")
        val ART_DARKEN = floatPreferencesKey("artwork_darken")
        val FIRST_RUN_DONE = booleanPreferencesKey("first_run_done")
    }
}

// Plain-text codecs: one entry per line; key and value split by a tab.
internal fun encodeList(values: List<String>) = values.joinToString("\n")

internal fun decodeList(value: String?): List<String> =
    value?.split("\n")?.filter { it.isNotBlank() }?.distinct().orEmpty()

internal fun encodeMap(map: Map<String, String>) =
    map.entries.joinToString("\n") { (k, v) -> "$k\t${v.replace('\t', ' ').replace('\n', ' ')}" }

internal fun decodeMap(value: String?): Map<String, String> =
    decodeList(value).mapNotNull { line ->
        val parts = line.split("\t", limit = 2)
        if (parts.size == 2) parts[0] to parts[1] else null
    }.toMap()

internal fun encodeFolders(folders: Map<String, List<String>>) =
    encodeMap(folders.mapValues { (_, apps) -> apps.joinToString(",") })

internal fun decodeFolders(value: String?): Map<String, List<String>> =
    decodeMap(value).mapValues { (_, apps) -> apps.split(",").filter { it.isNotBlank() } }

internal fun cleanFolderName(name: String) = name.replace(Regex("[\\t\\n]"), " ").trim().take(24)

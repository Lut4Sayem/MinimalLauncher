package io.github.lut4sayem.minimallauncher

import io.github.lut4sayem.minimallauncher.data.cleanFolderName
import io.github.lut4sayem.minimallauncher.data.decodeFolders
import io.github.lut4sayem.minimallauncher.data.decodeList
import io.github.lut4sayem.minimallauncher.data.decodeMap
import io.github.lut4sayem.minimallauncher.data.encodeFolders
import io.github.lut4sayem.minimallauncher.data.encodeList
import io.github.lut4sayem.minimallauncher.data.encodeMap
import io.github.lut4sayem.minimallauncher.ui.searchApps
import io.github.lut4sayem.minimallauncher.ui.timeInWords
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherLogicTest {

    @Test
    fun timeInWords_readsLikeSpokenTime() {
        assertEquals("TWO FIFTY TWO", timeInWords(14, 52, use24h = false))
        assertEquals("FOURTEEN FIFTY TWO", timeInWords(14, 52, use24h = true))
        assertEquals("NINE OH FIVE", timeInWords(9, 5, use24h = false))
        assertEquals("TWELVE O'CLOCK", timeInWords(0, 0, use24h = false))
        assertEquals("ZERO TWENTY", timeInWords(0, 20, use24h = true))
        assertEquals("ELEVEN FORTY", timeInWords(23, 40, use24h = false))
    }

    @Test
    fun codecs_roundTrip() {
        val list = listOf("com.a", "folder:Tools", "com.b")
        assertEquals(list, decodeList(encodeList(list)))
        assertEquals(emptyList<String>(), decodeList(null))

        val map = mapOf("com.a" to "My App", "com.b" to "Tab\there")
        assertEquals(mapOf("com.a" to "My App", "com.b" to "Tab here"), decodeMap(encodeMap(map)))

        val folders = mapOf("Tools" to listOf("com.a", "com.b"), "Empty" to emptyList())
        assertEquals(folders, decodeFolders(encodeFolders(folders)))
        assertEquals("My Tools", cleanFolderName("  My\tTools \n"))
    }

    @Test
    fun search_ranksPrefixThenWordStartThenContains() {
        val names = listOf("Maps", "Speedtest", "Spotify", "Wispr", "Google Sheets", "Calculator")
        assertEquals(listOf("Speedtest", "Spotify", "Wispr"), searchApps(names, "sp") { it })
        assertEquals(listOf("Google Sheets"), searchApps(names, " shee ") { it })
        assertEquals(names, searchApps(names, "") { it })
    }
}

package io.github.lut4sayem.minimallauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lut4sayem.minimallauncher.data.ArtworkTransform
import io.github.lut4sayem.minimallauncher.data.Gesture
import io.github.lut4sayem.minimallauncher.data.GestureAction
import io.github.lut4sayem.minimallauncher.data.LauncherSettings
import io.github.lut4sayem.minimallauncher.data.PosterLayout
import io.github.lut4sayem.minimallauncher.model.AppInfo
import io.github.lut4sayem.minimallauncher.model.HomeEntry
import kotlin.math.roundToInt

val ACCENTS = listOf(0xFFF26B1D, 0xFFEF4444, 0xFF22D3EE, 0xFFA3E635, 0xFFF4F4F5).map { it.toInt() }

@Composable
private fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    PosterBackground(dim = 0.78f) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(start = 14.dp, end = if (p.layout == PosterLayout.FRAMES) 26.dp else 14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            ScreenHeader(title, onBack, trailing)
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String, trailing: String? = null) {
    val p = LocalPalette.current
    Row(Modifier.padding(top = 18.dp, bottom = 10.dp)) {
        Text(text.uppercase(), style = label(11.sp, p.muted))
        Spacer(Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = label(11.sp, p.accent))
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.panel)
            .border(1.dp, p.border, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun LinkRow(text: String, trailing: String? = null, icon: ImageVector? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = p.fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(text, style = body(16.sp, p.fg), modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = body(14.sp, p.accent, FontWeight.Medium))
        Icon(LineIcons.ChevronRight, null, tint = p.accent, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.clip(RoundedCornerShape(50)).border(1.dp, p.border, RoundedCornerShape(50))
    ) {
        options.forEachIndexed { i, text ->
            Text(
                text.uppercase(),
                style = label(10.sp, if (i == selected) Ink else p.muted).copy(fontWeight = FontWeight.Bold),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (i == selected) p.accent else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

// ---------- Customise ----------

class CustomiseActions(
    val setLayout: (PosterLayout) -> Unit,
    val setAccent: (Int) -> Unit,
    val setUse24h: (Boolean) -> Unit,
    val setOutline: (Boolean) -> Unit,
    val setHomeOrder: (List<String>) -> Unit,
    val openArtwork: () -> Unit,
    val openGestures: () -> Unit,
    val openHidden: () -> Unit,
    val openDefaultSettings: () -> Unit,
    val openSource: () -> Unit
)

@Composable
fun CustomiseScreen(
    settings: LauncherSettings,
    homeEntries: List<HomeEntry>,
    versionName: String,
    onBack: () -> Unit,
    actions: CustomiseActions
) {
    val p = LocalPalette.current
    SettingsPage("Customise", onBack) {
        SectionLabel("Choose layout")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PosterLayout.entries.forEach { layout ->
                val selected = layout == settings.layout
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.border, RoundedCornerShape(14.dp))
                        .clickable { actions.setLayout(layout) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LayoutThumb(layout, Modifier.fillMaxWidth().aspectRatio(0.62f))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when (layout) {
                            PosterLayout.FRAMES -> "FRAMES"
                            PosterLayout.GLASS -> "GLASS PILLAR"
                            PosterLayout.EDITORIAL -> "EDITORIAL"
                        },
                        style = label(9.sp, if (selected) p.accent else p.fg).copy(letterSpacing = 1.sp)
                    )
                }
            }
        }

        SectionLabel("Artwork")
        Card {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (settings.artworkVersion == 0L) "No picture yet" else "Your picture",
                        style = body(15.sp, p.fg)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinePill("Choose picture", icon = LineIcons.Image, onClick = actions.openArtwork)
                }
                Box(Modifier.size(64.dp, 80.dp)) { ArtworkFrames(Modifier.fillMaxSize()) }
            }
        }

        SectionLabel("Accent colour")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ACCENTS.forEach { color ->
                val selected = color == settings.accent
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (selected) p.fg else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color(color))
                        .clickable { actions.setAccent(color) }
                )
            }
        }

        SectionLabel("Clock")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Format", style = body(16.sp, p.fg), modifier = Modifier.weight(1f))
            Segmented(listOf("12h", "24h"), if (settings.use24h) 1 else 0) { actions.setUse24h(it == 1) }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Digits", style = body(16.sp, p.fg), modifier = Modifier.weight(1f))
            Segmented(listOf("Outline", "Solid"), if (settings.outlineDigits) 0 else 1) { actions.setOutline(it == 0) }
        }

        SectionLabel(
            if (settings.layout == PosterLayout.EDITORIAL) "Side dock apps (first 5 show)" else "Home apps",
            "${homeEntries.size} / 8"
        )
        if (homeEntries.isEmpty()) {
            Text("Long-press any app in the drawer and choose Add to Home.", style = body(14.sp, p.muted, FontWeight.Medium))
        } else {
            ReorderList(
                items = homeEntries,
                onMove = { order -> actions.setHomeOrder(order.map(::entryKey)) },
                onRemove = { removed -> actions.setHomeOrder((homeEntries - removed).map(::entryKey)) }
            )
        }

        Spacer(Modifier.height(10.dp))
        LinkRow("Gestures", icon = LineIcons.Gesture, onClick = actions.openGestures)
        LinkRow("Hidden apps", trailing = "${settings.hiddenApps.size}", icon = LineIcons.EyeOff, onClick = actions.openHidden)
        LinkRow("Default home app", icon = LineIcons.Home, onClick = actions.openDefaultSettings)
        LinkRow("About Minimal", trailing = "v$versionName", icon = LineIcons.Info, onClick = actions.openSource)
    }
}

fun entryKey(entry: HomeEntry) = when (entry) {
    is HomeEntry.App -> entry.app.packageName
    is HomeEntry.Folder -> io.github.lut4sayem.minimallauncher.data.FOLDER_PREFIX + entry.name
}

/** Drag the handle to reorder; the X removes the entry from home. Rows have a fixed height. */
@Composable
private fun ReorderList(
    items: List<HomeEntry>,
    onMove: (List<HomeEntry>) -> Unit,
    onRemove: (HomeEntry) -> Unit
) {
    val p = LocalPalette.current
    val rowHeight = 52.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    var dragging by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var order by remember(items) { mutableStateOf(items) }

    Card {
        order.forEachIndexed { index, entry ->
            val isDragged = index == dragging
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .offset { IntOffset(0, if (isDragged) dragOffset.roundToInt() else 0) }
                    .graphicsLayer { if (isDragged) { shadowElevation = 12f; scaleX = 1.02f; scaleY = 1.02f } }
                    .background(if (isDragged) p.panel else Color.Transparent)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    LineIcons.Grip, "Drag to reorder", tint = p.muted,
                    modifier = Modifier
                        .size(22.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { dragging = order.indexOf(entry); dragOffset = 0f },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val target = (dragging + (dragOffset / rowPx).roundToInt()).coerceIn(0, order.lastIndex)
                                    if (target != dragging) {
                                        order = order.toMutableList().apply { add(target, removeAt(dragging)) }
                                        dragOffset -= (target - dragging) * rowPx
                                        dragging = target
                                    }
                                },
                                onDragEnd = { dragging = -1; dragOffset = 0f; onMove(order) },
                                onDragCancel = { dragging = -1; dragOffset = 0f }
                            )
                        }
                )
                Spacer(Modifier.width(12.dp))
                EntryGlyph(entry, p.fg, 18.dp)
                Spacer(Modifier.width(10.dp))
                Text(entry.label, style = body(16.sp, p.fg), modifier = Modifier.weight(1f), maxLines = 1)
                Icon(
                    LineIcons.Close, "Remove ${entry.label} from home", tint = p.muted,
                    modifier = Modifier.clip(CircleShape).clickable { onRemove(entry) }.padding(6.dp).size(16.dp)
                )
            }
            if (index < order.lastIndex) Hairline(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LayoutThumb(layout: PosterLayout, modifier: Modifier) {
    val accent = LocalPalette.current.accent
    Canvas(modifier.clip(RoundedCornerShape(8.dp))) {
        val w = size.width
        val h = size.height
        when (layout) {
            PosterLayout.FRAMES -> {
                drawRect(Ink)
                drawRect(Paper, androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.15f), androidx.compose.ui.geometry.Size(w * 0.22f, h * 0.18f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                drawRect(accent.copy(alpha = 0.7f), androidx.compose.ui.geometry.Offset(w * 0.45f, h * 0.18f), androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.45f))
                drawRect(Paper, androidx.compose.ui.geometry.Offset(w * 0.45f, h * 0.18f), androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.45f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                repeat(5) { i -> drawRect(Paper.copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(w * 0.1f, h * (0.45f + i * 0.08f)), androidx.compose.ui.geometry.Size(w * 0.25f, 3f)) }
                drawRect(accent, androidx.compose.ui.geometry.Offset(w - 6f, 0f), androidx.compose.ui.geometry.Size(3f, h))
            }
            PosterLayout.GLASS -> {
                drawRect(accent.copy(alpha = 0.35f))
                drawRect(Ink.copy(alpha = 0.55f))
                drawRoundRect(Color(0xFF16161A), androidx.compose.ui.geometry.Offset(w * 0.08f, h * 0.05f), androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.9f), androidx.compose.ui.geometry.CornerRadius(w * 0.2f))
                drawRect(accent, androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.12f), androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.07f))
                drawRect(Paper, androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.22f), androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.07f))
                repeat(5) { i -> drawRect(Paper.copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(w * 0.16f, h * (0.45f + i * 0.08f)), androidx.compose.ui.geometry.Size(w * 0.22f, 3f)) }
            }
            PosterLayout.EDITORIAL -> {
                drawRect(Mist)
                drawRect(Ink, androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.08f), androidx.compose.ui.geometry.Size(w * 0.2f, w * 0.2f))
                drawRect(accent, androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.11f), androidx.compose.ui.geometry.Size(w * 0.1f, w * 0.1f))
                repeat(4) { i -> drawRect(Ink, androidx.compose.ui.geometry.Offset(w * 0.78f, h * (0.08f + i * 0.1f)), androidx.compose.ui.geometry.Size(w * 0.12f, w * 0.12f)) }
                drawRect(Color(0xFF7A7A80), androidx.compose.ui.geometry.Offset(w * 0.35f, h * 0.3f), androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.06f))
                drawRect(accent.copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(0f, h * 0.55f), androidx.compose.ui.geometry.Size(w * 0.65f, h * 0.45f))
            }
        }
    }
}

// ---------- Hidden apps ----------

@Composable
fun HiddenAppsScreen(hidden: List<AppInfo>, onUnhide: (AppInfo) -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    SettingsPage("Hidden apps", onBack, trailing = "${hidden.size}") {
        Text("Hidden apps don't show in the drawer or search.", style = body(14.sp, p.muted, FontWeight.Medium))
        Spacer(Modifier.height(14.dp))
        if (hidden.isEmpty()) {
            Text("Nothing hidden. Long-press an app in the drawer and choose Hide app.", style = body(15.sp, p.fg, FontWeight.Medium))
        } else {
            Card {
                hidden.forEachIndexed { i, app ->
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppGlyph(app, p.fg, size = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(app.name, style = body(16.sp, p.fg), modifier = Modifier.weight(1f), maxLines = 1)
                        OutlinePill("Unhide") { onUnhide(app) }
                    }
                    if (i < hidden.lastIndex) Hairline(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

// ---------- Gestures ----------

@Composable
fun GesturesScreen(
    gestures: Map<Gesture, GestureAction>,
    onChange: (Gesture, GestureAction) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalPalette.current
    SettingsPage("Gestures", onBack) {
        Card {
            Gesture.entries.forEachIndexed { i, gesture ->
                var open by remember { mutableStateOf(false) }
                Box {
                    Row(
                        Modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 14.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            when (gesture) {
                                Gesture.SWIPE_UP -> LineIcons.ArrowUp
                                Gesture.SWIPE_DOWN -> LineIcons.ArrowDown
                                Gesture.SWIPE_LEFT -> LineIcons.ArrowLeft
                                Gesture.SWIPE_RIGHT -> LineIcons.ArrowRight
                                Gesture.DOUBLE_TAP -> LineIcons.Target
                                Gesture.LONG_PRESS -> LineIcons.Square
                            },
                            null, tint = p.fg, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(gesture.label, style = body(16.sp, p.fg), modifier = Modifier.weight(1f))
                        Text(gestures.getValue(gesture).label, style = body(15.sp, p.accent, FontWeight.Medium))
                        Icon(LineIcons.ChevronRight, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(open, onDismissRequest = { open = false }, containerColor = Color(0xFF141417)) {
                        GestureAction.entries.forEach { action ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        action.label,
                                        style = body(15.sp, if (action == gestures[gesture]) p.accent else Paper)
                                    )
                                },
                                onClick = { open = false; onChange(gesture, action) }
                            )
                        }
                    }
                }
                if (i < Gesture.entries.lastIndex) Hairline(Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Lock screen uses a small accessibility service that only locks the phone. Android asks you to turn it on the first time.",
            style = body(13.sp, p.muted, FontWeight.Medium)
        )
    }
}

// ---------- Choose artwork ----------

@Composable
fun ArtworkScreen(
    initial: ArtworkTransform,
    hasPicture: Boolean,
    onPickPicture: () -> Unit,
    onSave: (ArtworkTransform) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalPalette.current
    var t by remember(initial) { mutableStateOf(initial) }
    SettingsPage("Choose artwork", onBack) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, p.border, RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        t = t.copy(
                            scale = (t.scale * zoom).coerceIn(1f, 4f),
                            offsetX = (t.offsetX + pan.x / size.width).coerceIn(-1f, 1f),
                            offsetY = (t.offsetY + pan.y / size.height).coerceIn(-1f, 1f)
                        )
                    }
                }
                .padding(24.dp)
        ) {
            CompositionLocalProvider(LocalArtworkTransform provides t) {
                ArtworkFrames(Modifier.fillMaxSize())
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(50))
                    .background(Ink.copy(alpha = 0.7f))
                    .border(1.dp, Paper.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(LineIcons.Hand, null, tint = p.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasPicture) "PINCH OR DRAG" else "NO PICTURE YET", style = label(9.sp, Paper))
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinePill(
            if (hasPicture) "Change picture" else "Choose picture",
            Modifier.align(Alignment.CenterHorizontally), icon = LineIcons.Image, onClick = onPickPicture
        )
        Spacer(Modifier.height(16.dp))
        Card {
            Column(Modifier.padding(14.dp)) {
                Row {
                    Text("DARKEN", style = label(11.sp, p.muted), modifier = Modifier.weight(1f))
                    Text("${(t.darken * 100).roundToInt()}%", style = label(11.sp, p.accent))
                }
                Slider(
                    value = t.darken,
                    onValueChange = { t = t.copy(darken = it) },
                    valueRange = 0f..0.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = Paper, activeTrackColor = p.accent, inactiveTrackColor = p.border
                    )
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinePill("Save", Modifier.fillMaxWidth(), filled = true) { onSave(t) }
    }
}

// ---------- First run ----------

@Composable
fun FirstRunOverlay(onSetDefault: () -> Unit, onLater: () -> Unit) {
    Scrim(onDismiss = {}) {
        PosterPanel(Modifier.padding(horizontal = 24.dp).fillMaxWidth()) {
            Column(Modifier.padding(24.dp)) {
                AccentMarker()
                Spacer(Modifier.height(18.dp))
                Text("YOUR PHONE.\nYOUR POSTER.", style = display(26.sp, Paper).copy(lineHeight = 32.sp))
                Spacer(Modifier.height(12.dp))
                Text(
                    "Curated home apps, a typographic clock and instant search. Set Minimal as your home app to use it.",
                    style = body(15.sp, Paper.copy(alpha = 0.7f), FontWeight.Medium)
                )
                Spacer(Modifier.height(22.dp))
                OutlinePill("Set as home app", Modifier.fillMaxWidth(), filled = true, onClick = onSetDefault)
                Spacer(Modifier.height(6.dp))
                Text(
                    "LATER", style = label(12.sp, Paper.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onLater)
                        .padding(12.dp)
                )
            }
        }
    }
}

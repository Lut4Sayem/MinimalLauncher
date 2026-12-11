package io.github.lut4sayem.minimallauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lut4sayem.minimallauncher.data.Gesture
import io.github.lut4sayem.minimallauncher.data.PosterLayout
import io.github.lut4sayem.minimallauncher.model.HomeEntry
import io.github.lut4sayem.minimallauncher.system.batteryLevel
import io.github.lut4sayem.minimallauncher.system.nextAlarmMillis
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import kotlin.math.abs
import kotlinx.coroutines.delay

/** Everything the three home posters show. */
data class HomeInfo(
    val now: LocalDateTime,
    val battery: Int?,
    val nextAlarm: LocalDateTime?,
    val use24h: Boolean,
    val outlineDigits: Boolean
) {
    val hour: String get() = now.format(DateTimeFormatter.ofPattern(if (use24h) "HH" else "hh"))
    val minute: String get() = now.format(DateTimeFormatter.ofPattern("mm"))
    val day: String get() = now.format(DateTimeFormatter.ofPattern("dd"))
    val weekday: String get() = now.format(DateTimeFormatter.ofPattern("EEEE")).uppercase()
    val month: String get() = now.format(DateTimeFormatter.ofPattern("MMMM")).uppercase()
    val shortMonth: String get() = now.format(DateTimeFormatter.ofPattern("MMM")).uppercase()
    val amPm: String get() = now.format(DateTimeFormatter.ofPattern("a")).uppercase()
    val alarmText: String
        get() = nextAlarm?.let {
            "Next alarm " + it.format(DateTimeFormatter.ofPattern(if (use24h) "EEE HH:mm" else "EEE h:mm a"))
        } ?: "No alarms set"
    val greeting: String
        get() = when (now.hour) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            in 17..20 -> "GOOD EVENING"
            else -> "GOOD NIGHT"
        }
}

class HomeActions(
    val openEntry: (HomeEntry) -> Unit,
    val openDrawer: (search: Boolean) -> Unit,
    val gesture: (Gesture) -> Unit,
    val openAlarms: () -> Unit,
    val openCalendar: () -> Unit
)

@Composable
fun HomeScreen(
    layout: PosterLayout,
    entries: List<HomeEntry>,
    use24h: Boolean,
    outlineDigits: Boolean,
    actions: HomeActions
) {
    val context = LocalContext.current
    var info by remember { mutableStateOf<HomeInfo?>(null) }
    LaunchedEffect(use24h, outlineDigits) {
        while (true) {
            info = HomeInfo(
                now = LocalDateTime.now(),
                battery = context.batteryLevel(),
                nextAlarm = context.nextAlarmMillis()?.let {
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
                },
                use24h = use24h,
                outlineDigits = outlineDigits
            )
            delay(1000)
        }
    }
    val current = info ?: return

    PosterBackground(Modifier.homeGestures(actions.gesture), dim = 0f) {
        when (layout) {
            PosterLayout.FRAMES -> FramesHome(current, entries, actions)
            PosterLayout.GLASS -> GlassHome(current, entries, actions)
            PosterLayout.EDITORIAL -> EditorialHome(current, entries, actions)
        }
    }
}

private fun Modifier.homeGestures(onGesture: (Gesture) -> Unit) = this
    .pointerInput(Unit) {
        detectTapGestures(
            onDoubleTap = { onGesture(Gesture.DOUBLE_TAP) },
            onLongPress = { onGesture(Gesture.LONG_PRESS) }
        )
    }
    .pointerInput(Unit) {
        var total = Offset.Zero
        detectDragGestures(
            onDragStart = { total = Offset.Zero },
            onDrag = { _, amount -> total += amount },
            onDragEnd = {
                val min = 64.dp.toPx()
                when {
                    abs(total.y) > abs(total.x) && total.y < -min -> onGesture(Gesture.SWIPE_UP)
                    abs(total.y) > abs(total.x) && total.y > min -> onGesture(Gesture.SWIPE_DOWN)
                    abs(total.x) > abs(total.y) && total.x < -min -> onGesture(Gesture.SWIPE_LEFT)
                    abs(total.x) > abs(total.y) && total.x > min -> onGesture(Gesture.SWIPE_RIGHT)
                }
            }
        )
    }

// ---------- Poster A: Frames ----------

@Composable
private fun FramesHome(info: HomeInfo, entries: List<HomeEntry>, actions: HomeActions) {
    val p = LocalPalette.current
    BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
        // Artwork panels on the right.
        ArtworkFrames(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 96.dp, end = 26.dp)
                .width(maxWidth * 0.5f)
                .height(maxHeight * 0.5f)
        )

        // Top bar: battery and date.
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 28.dp, top = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(LineIcons.Battery, null, tint = p.accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HudLine(width = 70.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${info.battery ?: "--"}% /// BATTERY",
                        style = label(11.sp, p.fg)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = actions.openCalendar).padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(LineIcons.Calendar, null, tint = p.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(info.day, style = display(20.sp, p.fg))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(info.weekday, style = label(9.sp, p.muted))
                        Text(info.month, style = label(9.sp, p.muted))
                    }
                }
            }
        }

        // Left column: clock, search, apps.
        Column(Modifier.padding(start = 20.dp, top = 120.dp).widthIn(max = maxWidth * 0.38f)) {
            Column(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = actions.openAlarms)) {
                ClockDigits(info.hour, info.outlineDigits, p.fg, 64)
                Box(Modifier.padding(vertical = 6.dp, horizontal = 4.dp).size(28.dp, 2.dp).background(p.accent))
                ClockDigits(info.minute, info.outlineDigits, p.fg, 64)
            }
            Spacer(Modifier.height(18.dp))
            SearchOrb { actions.openDrawer(true) }
            Spacer(Modifier.height(22.dp))
            AppColumn(entries, actions.openEntry)
        }

        DrawerFab(Modifier.align(Alignment.BottomEnd).padding(end = 30.dp, bottom = 24.dp)) {
            actions.openDrawer(false)
        }
    }
}

@Composable
fun ClockDigits(text: String, outline: Boolean, color: Color, size: Int) {
    Text(
        text,
        style = TextStyle(
            fontFamily = Orbitron,
            fontWeight = if (outline) FontWeight.Medium else FontWeight.ExtraBold,
            fontSize = size.sp,
            lineHeight = (size * 0.95f).sp,
            letterSpacing = 2.sp,
            color = color,
            drawStyle = if (outline) Stroke(width = 2.5f) else null
        )
    )
}

@Composable
private fun SearchOrb(onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(p.accent, radius = size.minDimension / 2 - 2f, style = Stroke(3f))
                drawArc(
                    p.accent.copy(alpha = 0.5f), startAngle = 200f, sweepAngle = 120f, useCenter = false,
                    topLeft = Offset(-6f, -6f), size = Size(size.width + 12f, size.height + 12f), style = Stroke(2f)
                )
            }
            Icon(LineIcons.Search, "Search apps", tint = p.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text("SEARCH", style = label(9.sp, p.muted))
    }
}

/** Artwork cut into 3 tilted framed panels, plus accent markers. */
@Composable
fun ArtworkFrames(modifier: Modifier) {
    val p = LocalPalette.current
    val art = LocalArtwork.current
    val t = LocalArtworkTransform.current
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // (left, top, width, height, rotation) as fractions of the area.
            val panels = listOf(
                floatArrayOf(0.00f, 0.12f, 0.34f, 0.62f, -6f),
                floatArrayOf(0.62f, 0.20f, 0.30f, 0.62f, 5f),
                floatArrayOf(0.22f, 0.00f, 0.48f, 0.92f, 3f)
            )
            for (f in panels) {
                val topLeft = Offset(f[0] * w, f[1] * h)
                val panel = Size(f[2] * w, f[3] * h)
                val radius = CornerRadius(14.dp.toPx())
                rotate(f[4], pivot = topLeft + Offset(panel.width / 2, panel.height / 2)) {
                    val clip = Path().apply {
                        addRoundRect(androidx.compose.ui.geometry.RoundRect(topLeft.x, topLeft.y, topLeft.x + panel.width, topLeft.y + panel.height, radius))
                    }
                    clipPath(clip) {
                        drawRect(Ink, topLeft, panel)
                        if (art != null) drawArtwork(art, t, Size(w, h)) else drawPlaceholderArt(p.accent, Size(w, h))
                        drawRect(Color.Black.copy(alpha = t.darken), topLeft, panel)
                    }
                    drawRoundRect(p.fg, topLeft, panel, radius, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        AccentMarker(Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = 0.dp))
        AccentMarker(Modifier.align(Alignment.BottomStart).offset(x = 18.dp, y = 6.dp))
    }
}

@Composable
private fun AppColumn(entries: List<HomeEntry>, onOpen: (HomeEntry) -> Unit) {
    val p = LocalPalette.current
    if (entries.isEmpty()) {
        EmptyHomeHint()
        return
    }
    entries.forEach { entry ->
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onOpen(entry) }
                .padding(vertical = 7.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EntryGlyph(entry, p.fg, 20.dp)
            Spacer(Modifier.width(14.dp))
            Text(entry.label, style = body(17.sp, p.fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun EntryGlyph(entry: HomeEntry, tint: Color, size: androidx.compose.ui.unit.Dp) {
    when (entry) {
        is HomeEntry.App -> AppGlyph(entry.app, tint, size = size)
        is HomeEntry.Folder -> Icon(LineIcons.Folder, null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun EmptyHomeHint() {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .border(
                1.5.dp, p.fg.copy(alpha = 0.4f), RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        AccentMarker(size = 18.dp)
        Spacer(Modifier.height(10.dp))
        Text("Long-press any app in the drawer to add it here", style = body(14.sp, p.muted, FontWeight.Medium))
    }
}

@Composable
private fun DrawerFab(modifier: Modifier, frosted: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (frosted) p.panel else p.accent)
            .then(if (frosted) Modifier.border(1.dp, p.border, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(LineIcons.Bolt, "All apps", tint = if (frosted) p.fg else Ink, modifier = Modifier.size(24.dp))
    }
}

// ---------- Poster B: Glass pillar ----------

@Composable
private fun GlassHome(info: HomeInfo, entries: List<HomeEntry>, actions: HomeActions) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        Column(
            Modifier
                .padding(start = 14.dp, top = 12.dp, bottom = 16.dp)
                .width(176.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(36.dp))
                .background(p.panel)
                .border(1.dp, p.border, RoundedCornerShape(36.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, p.fg.copy(alpha = 0.8f), RoundedCornerShape(22.dp))
                    .clickable(onClick = actions.openAlarms)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ClockDigits(info.hour, info.outlineDigits, p.accent, 52)
                ClockDigits(info.minute, info.outlineDigits, p.fg, 52)
                Spacer(Modifier.height(8.dp))
                Text(info.weekday, style = label(11.sp, p.accent))
                Text(
                    "${info.day} / ${info.shortMonth}", style = label(11.sp, p.fg),
                    modifier = Modifier.clickable(onClick = actions.openCalendar)
                )
            }
            Spacer(Modifier.height(14.dp))
            OutlinePill("Web search", Modifier.fillMaxWidth(), icon = LineIcons.Search) { actions.openDrawer(true) }
            Spacer(Modifier.height(28.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                AppColumn(entries, actions.openEntry)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(26.dp, 2.dp).background(p.accent))
        }
        DrawerFab(Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 24.dp), frosted = true) {
            actions.openDrawer(false)
        }
    }
}

// ---------- Poster C: Editorial light ----------

@Composable
private fun EditorialHome(info: HomeInfo, entries: List<HomeEntry>, actions: HomeActions) {
    val p = LocalPalette.current
    val art = LocalArtwork.current
    val t = LocalArtworkTransform.current
    BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
        // Artwork, bottom left.
        Canvas(
            Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 8.dp)
                .width(maxWidth * 0.68f)
                .height(maxHeight * 0.46f)
        ) {
            if (art != null) {
                drawArtwork(art, t)
                drawRect(Color.Black.copy(alpha = t.darken * 0.5f))
            } else {
                drawPlaceholderArt(p.accent)
            }
        }

        // Vertical poster text, bottom right.
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 24.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                timeInWords(info.now.hour, info.now.minute, info.use24h),
                style = label(11.sp, p.fg).copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.vertical()
            )
            Spacer(Modifier.width(6.dp))
            Box(Modifier.width(1.dp).height(140.dp).background(p.fg))
            Spacer(Modifier.width(6.dp))
            Box {
                Text(
                    "${info.weekday} ${info.month} ${info.now.dayOfMonth}",
                    style = display(16.sp, p.fg).copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.vertical()
                )
                Canvas(Modifier.matchParentSize()) {
                    // Hand-drawn accent scribble across the date.
                    val path = Path().apply {
                        moveTo(size.width * -0.1f, size.height * 0.30f)
                        cubicTo(size.width * 0.4f, size.height * 0.20f, size.width * 0.2f, size.height * 0.40f, size.width * 1.1f, size.height * 0.26f)
                    }
                    drawPath(path, p.accent, style = Stroke(2.dp.toPx()))
                }
            }
        }

        // Right dock of up to 5 apps.
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            entries.take(5).forEach { entry ->
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Ink)
                        .clickable { actions.openEntry(entry) },
                    contentAlignment = Alignment.Center
                ) {
                    EntryGlyph(entry, Paper, 22.dp)
                }
            }
        }

        // Date block, info, clock.
        Column(Modifier.padding(start = 20.dp, top = 20.dp, end = 82.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clickable(onClick = actions.openCalendar)
                ) {
                    Canvas(Modifier.size(76.dp)) {
                        val s = 2.dp.toPx()
                        drawLine(p.accent, Offset(0f, size.height * 0.55f), Offset(0f, 0f), s)
                        drawLine(p.accent, Offset(0f, 0f), Offset(size.width * 0.55f, 0f), s)
                        drawLine(p.accent, Offset(size.width * 0.45f, size.height), Offset(size.width, size.height), s)
                    }
                    Box(
                        Modifier.padding(8.dp).size(60.dp).background(Ink, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(info.day, style = display(26.sp, p.accent).copy(fontWeight = FontWeight.ExtraBold))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    info.month.lowercase().replaceFirstChar { it.uppercase() },
                    style = TextStyle(fontFamily = Caveat, fontWeight = FontWeight.SemiBold, fontSize = 42.sp, color = p.fg)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Today's ${info.weekday.lowercase().replaceFirstChar { it.uppercase() }}",
                style = body(17.sp, p.fg, FontWeight.Bold)
            )
            val dayOfYear = info.now.dayOfYear
            val week = info.now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            listOf(
                "Battery ${info.battery ?: "--"}%",
                info.alarmText,
                "Week $week, day $dayOfYear of ${info.now.toLocalDate().lengthOfYear()}"
            ).forEach { line ->
                Text(line, style = label(11.sp, p.muted).copy(letterSpacing = 0.8.sp))
            }
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier.fillMaxWidth().clickable(onClick = actions.openAlarms),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    "${info.hour}:${info.minute}",
                    style = TextStyle(
                        fontFamily = Rajdhani, fontWeight = FontWeight.Bold, fontSize = 58.sp,
                        letterSpacing = (-1).sp, color = Color(0xFF7A7A80), textAlign = TextAlign.End
                    )
                )
                Text(
                    buildAnnotatedString {
                        append("${info.hour}:${info.minute}")
                        if (!info.use24h) withStyle(SpanStyle(color = p.accent)) { append(info.amPm) }
                    },
                    style = label(11.sp, p.fg).copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(Modifier.height(10.dp))
            Hairline(Modifier.fillMaxWidth(), p.fg.copy(alpha = 0.6f))
            Spacer(Modifier.height(10.dp))
            Text(info.greeting, style = label(11.sp, p.fg).copy(fontWeight = FontWeight.Bold))
            Text(
                if (entries.isEmpty()) "Long-press any app in the drawer to add it here" else info.alarmText,
                style = body(12.sp, p.muted, FontWeight.Medium)
            )
            Spacer(Modifier.height(14.dp))
            OutlinePill("Search", icon = LineIcons.Search) { actions.openDrawer(true) }
        }
    }
}

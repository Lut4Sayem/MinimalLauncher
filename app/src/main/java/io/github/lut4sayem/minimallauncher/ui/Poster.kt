package io.github.lut4sayem.minimallauncher.ui

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lut4sayem.minimallauncher.R
import io.github.lut4sayem.minimallauncher.data.ArtworkTransform
import io.github.lut4sayem.minimallauncher.data.PosterLayout
import io.github.lut4sayem.minimallauncher.model.AppInfo
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------- Type ----------

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun orbitron(weight: Int) = Font(
    R.font.orbitron,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Orbitron = FontFamily(orbitron(500), orbitron(700), orbitron(800))

val Rajdhani = FontFamily(
    Font(R.font.rajdhani_medium, FontWeight.Medium),
    Font(R.font.rajdhani_semibold, FontWeight.SemiBold),
    Font(R.font.rajdhani_bold, FontWeight.Bold)
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Caveat = FontFamily(
    Font(R.font.caveat, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))
)

fun label(size: TextUnit = 12.sp, color: Color) = TextStyle(
    fontFamily = Rajdhani, fontWeight = FontWeight.SemiBold, fontSize = size,
    letterSpacing = 2.sp, color = color
)

fun body(size: TextUnit = 16.sp, color: Color, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
    fontFamily = Rajdhani, fontWeight = weight, fontSize = size, letterSpacing = 0.5.sp, color = color
)

fun display(size: TextUnit, color: Color) = TextStyle(
    fontFamily = Orbitron, fontWeight = FontWeight.Bold, fontSize = size, letterSpacing = 1.5.sp, color = color
)

// ---------- Palette ----------

val Ink = Color(0xFF0E0E10)
val Paper = Color(0xFFF4F4F5)
val Mist = Color(0xFFD9D9DB)

@Immutable
data class Palette(
    val layout: PosterLayout,
    val accent: Color,
    val fg: Color,
    val muted: Color,
    val panel: Color,
    val border: Color,
    val isLight: Boolean
)

fun paletteFor(layout: PosterLayout, accent: Color) = when (layout) {
    PosterLayout.EDITORIAL -> Palette(
        layout, accent, fg = Ink, muted = Color(0xFF52525B),
        panel = Color.White.copy(alpha = 0.45f), border = Ink.copy(alpha = 0.25f), isLight = true
    )
    PosterLayout.GLASS -> Palette(
        layout, accent, fg = Paper, muted = Color(0xFFA1A1AA),
        panel = Color(0xFF16161A).copy(alpha = 0.72f), border = Color.White.copy(alpha = 0.16f), isLight = false
    )
    PosterLayout.FRAMES -> Palette(
        layout, accent, fg = Paper, muted = Color(0xFFA1A1AA),
        panel = Color(0xFF18181B), border = Color(0xFF3F3F46), isLight = false
    )
}

val LocalPalette = staticCompositionLocalOf { paletteFor(PosterLayout.FRAMES, Color(0xFFF26B1D)) }

/** The chosen picture, or null if none yet. */
val LocalArtwork = staticCompositionLocalOf<ImageBitmap?> { null }
val LocalArtworkTransform = staticCompositionLocalOf { ArtworkTransform() }

// ---------- Backgrounds and poster graphics ----------

/** Screen background for the current layout: carbon, darkened artwork, or editorial grey. */
@Composable
fun PosterBackground(
    modifier: Modifier = Modifier,
    dim: Float = 0.55f,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalPalette.current
    val art = LocalArtwork.current
    val transform = LocalArtworkTransform.current
    Box(modifier.fillMaxSize()) {
        when (palette.layout) {
            PosterLayout.FRAMES -> CarbonTexture(Modifier.fillMaxSize())
            PosterLayout.EDITORIAL -> Box(Modifier.fillMaxSize().background(Mist))
            PosterLayout.GLASS -> {
                // Without a picture the system wallpaper shows through the transparent window.
                if (art != null) {
                    Canvas(Modifier.fillMaxSize()) { drawArtwork(art, transform) }
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = maxOf(dim, transform.darken))))
            }
        }
        if (palette.layout == PosterLayout.FRAMES) {
            EdgeStripes(Modifier.align(Alignment.CenterEnd))
        }
        content()
    }
}

@Composable
fun CarbonTexture(modifier: Modifier) {
    Canvas(modifier.background(Ink)) {
        val step = 4.dp.toPx()
        val line = Color.White.copy(alpha = 0.035f)
        var x = -size.height
        while (x < size.width) {
            drawLine(line, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1f)
            x += step
        }
    }
}

/** The 4 vertical stripes down the right edge. */
@Composable
fun EdgeStripes(modifier: Modifier = Modifier) {
    val accent = LocalPalette.current.accent
    Row(modifier.fillMaxHeight().padding(end = 2.dp)) {
        listOf(accent, accent.darken(0.35f), Color(0xFF2A2A2E), accent).forEachIndexed { i, c ->
            Box(Modifier.width(if (i == 1) 3.dp else 2.dp).fillMaxHeight().background(c))
            if (i < 3) Spacer(Modifier.width(3.dp))
        }
    }
}

/** Short HUD line with an angled kink, used next to section titles. */
@Composable
fun HudLine(modifier: Modifier = Modifier, width: Dp = 64.dp, color: Color = LocalPalette.current.fg) {
    Canvas(modifier.size(width, 10.dp)) {
        val s = 1.5.dp.toPx()
        val k = size.width * 0.55f
        drawLine(color, Offset(0f, size.height), Offset(k, size.height), s)
        drawLine(color, Offset(k, size.height), Offset(k + size.height, 0f), s)
        drawLine(color, Offset(k + size.height, 0f), Offset(size.width, 0f), s)
    }
}

/** Outlined square with a solid accent square inside. */
@Composable
fun AccentMarker(modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val p = LocalPalette.current
    Box(
        modifier.size(size).border(1.5.dp, p.fg, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(size * 0.5f).background(p.accent, RoundedCornerShape(3.dp)))
    }
}

/** Draws the picture "cover"-fitted into the whole draw area, then applies the user's scale and offset. */
fun DrawScope.drawArtwork(
    image: ImageBitmap,
    t: ArtworkTransform,
    area: Size = size,
    origin: Offset = Offset.Zero
) {
    val fit = max(area.width / image.width, area.height / image.height) * t.scale
    val w = image.width * fit
    val h = image.height * fit
    val left = origin.x + (area.width - w) / 2 + t.offsetX * area.width
    val top = origin.y + (area.height - h) / 2 + t.offsetY * area.height
    drawImage(
        image,
        dstOffset = androidx.compose.ui.unit.IntOffset(left.toInt(), top.toInt()),
        dstSize = IntSize(w.toInt(), h.toInt())
    )
}

/** Placeholder art when no picture is chosen: accent glow and diagonal lines. */
fun DrawScope.drawPlaceholderArt(accent: Color, area: Size = size, origin: Offset = Offset.Zero) {
    drawRect(
        Brush.linearGradient(
            listOf(accent.copy(alpha = 0.85f), accent.darken(0.6f), Ink),
            start = origin, end = Offset(origin.x + area.width, origin.y + area.height)
        ),
        topLeft = origin, size = area
    )
    clipRect(origin.x, origin.y, origin.x + area.width, origin.y + area.height) {
        var x = origin.x - area.height
        while (x < origin.x + area.width) {
            drawLine(Color.Black.copy(alpha = 0.25f), Offset(x, origin.y + area.height), Offset(x + area.height, origin.y), 2f)
            x += 14.dp.toPx()
        }
    }
}

fun Color.darken(amount: Float) = Color(red * (1 - amount), green * (1 - amount), blue * (1 - amount), alpha)

// ---------- Small components ----------

@Composable
fun OutlinePill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    val content = if (filled) Ink else p.accent
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (filled) Modifier.background(p.accent)
                else Modifier.border(BorderStroke(1.5.dp, p.accent), RoundedCornerShape(50))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text.uppercase(), style = label(12.sp, content).copy(fontWeight = FontWeight.Bold))
    }
}

/** Screen header: back chevron, wide title, HUD line, optional count. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, trailing: String? = null) {
    val p = LocalPalette.current
    Row(
        Modifier.padding(top = 8.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            LineIcons.ChevronLeft, "Back", tint = p.fg,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(8.dp).size(20.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(title.uppercase(), style = display(18.sp, p.fg))
        Spacer(Modifier.width(10.dp))
        HudLine(width = 44.dp)
        Spacer(Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = label(12.sp, p.accent))
    }
}

/** Rotates content 90° and swaps its measured width and height, for vertical poster text. */
fun Modifier.vertical(clockwise: Boolean = false) = this
    .layout { measurable, constraints ->
        val placeable = measurable.measure(
            constraints.copy(
                minWidth = 0, minHeight = 0,
                maxWidth = constraints.maxHeight, maxHeight = constraints.maxWidth
            )
        )
        layout(placeable.height, placeable.width) {
            placeable.placeWithLayer(
                x = -(placeable.width - placeable.height) / 2,
                y = (placeable.width - placeable.height) / 2
            ) { rotationZ = if (clockwise) 90f else -90f }
        }
    }

// ---------- App icons ----------

private val iconCache = LruCache<String, ImageBitmap>(160)

/**
 * The app's Android monochrome (themed) icon, tinted to fit the poster. Apps without one get a letter
 * mark, because full-colour icons break the poster look.
 */
@Composable
fun AppGlyph(app: AppInfo, tint: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val glyph by produceState(iconCache.get(app.packageName), app.packageName) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { loadMonochrome(context, app, px) }
                ?.also { iconCache.put(app.packageName, it) }
        }
    }
    val image = glyph
    if (image != null) {
        Image(
            image, null, modifier.size(size),
            contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(tint)
        )
    } else {
        Box(
            modifier.size(size).border(1.5.dp, tint, RoundedCornerShape(size * 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                app.name.take(1).uppercase(),
                style = TextStyle(fontFamily = Orbitron, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.45f).sp, color = tint)
            )
        }
    }
}

private fun loadMonochrome(context: Context, app: AppInfo, px: Int): ImageBitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    return try {
        val info = context.getSystemService(LauncherApps::class.java)
            .resolveActivity(android.content.Intent().setComponent(app.component), app.user) ?: return null
        val icon = info.getIcon(0) as? AdaptiveIconDrawable ?: return null
        val mono = icon.monochrome ?: return null
        // The adaptive layer is 108dp with the visible 72dp in the middle: oversize the bounds so it fills.
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        mono.setBounds(-px / 4, -px / 4, px + px / 4, px + px / 4)
        mono.draw(canvas)
        bmp.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

// ---------- Line icons (1.5px stroke, 24 grid) ----------

object LineIcons {
    private fun icon(name: String, vararg paths: String) = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()

    private const val CIRCLE = "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z"

    val Search = icon("search", "M11 3a8 8 0 1 0 0 16a8 8 0 1 0 0-16z", "M21 21l-4.3-4.3")
    val ChevronLeft = icon("chevronLeft", "M15 18l-6-6 6-6")
    val ChevronRight = icon("chevronRight", "M9 18l6-6-6-6")
    val Home = icon("home", "M3 10l9-7 9 7v10a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z")
    val Pencil = icon("pencil", "M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4")
    val EyeOff = icon(
        "eyeOff", "M3 3l18 18", "M10.6 5.1A10 10 0 0 1 12 5c5 0 9 4.5 10 7a13 13 0 0 1-2.6 3.6",
        "M6.6 6.6C4.3 8 2.7 10.2 2 12c1 2.5 5 7 10 7a9.8 9.8 0 0 0 5.4-1.6", "M9.9 9.9a3 3 0 0 0 4.2 4.2"
    )
    val Info = icon("info", CIRCLE, "M12 16v-5", "M12 8h.01")
    val Trash = icon("trash", "M3 6h18", "M8 6V4h8v2", "M19 6l-1 14H6L5 6", "M10 11v6", "M14 11v6")
    val Folder = icon("folder", "M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z")
    val ArrowUp = icon("arrowUp", "M12 19V5", "M5 12l7-7 7 7")
    val ArrowDown = icon("arrowDown", "M12 5v14", "M19 12l-7 7-7-7")
    val ArrowLeft = icon("arrowLeft", "M19 12H5", "M12 19l-7-7 7-7")
    val ArrowRight = icon("arrowRight", "M5 12h14", "M12 5l7 7-7 7")
    val Target = icon("target", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z")
    val Square = icon("square", "M5 5h14v14H5z", "M9 9h6v6H9z")
    val Grip = icon("grip", "M5 9h14", "M5 15h14")
    val Plus = icon("plus", "M12 5v14", "M5 12h14")
    val Close = icon("close", "M6 6l12 12", "M18 6L6 18")
    val Image = icon("image", "M3 5h18v14H3z", "M3 16l5-5 5 5", "M14 14l2-2 5 5", "M15 9h.01")
    val Calendar = icon("calendar", "M4 6h16v14H4z", "M4 10h16", "M8 3v4", "M16 3v4")
    val Battery = icon("battery", "M3 8h15v8H3z", "M21 11v2", "M6 11v2")
    val Globe = icon("globe", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M3 12h18", "M12 3a14 14 0 0 1 0 18", "M12 3a14 14 0 0 0 0 18")
    val Hand = icon(
        "hand", "M8 13V5a1.5 1.5 0 0 1 3 0v6", "M11 11V4a1.5 1.5 0 0 1 3 0v7", "M14 11V6a1.5 1.5 0 0 1 3 0v7",
        "M17 13c0 4-2.5 7-6 7-2.5 0-4-1.5-5.5-4l-2-3.5a1.5 1.5 0 0 1 2.6-1.5L8 13"
    )
    val Bolt = icon("glyph", "M4 16l5-8 4 6 3-4 4 6")
    val Gesture = icon("gesture", "M4 15c2-6 5-9 8-9s4 3 2 6-4 5-2 6 4-1 8-6")
    val Lock = icon("lock", "M6 11h12v10H6z", "M8 11V8a4 4 0 0 1 8 0v3")
    val Clock = icon("clock", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M12 7v5l3 2")
}

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = LocalPalette.current.border) {
    Box(modifier.height(1.dp).background(color))
}

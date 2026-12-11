package io.github.lut4sayem.minimallauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lut4sayem.minimallauncher.model.AppInfo
import kotlinx.coroutines.launch

private sealed interface DrawerRow {
    data class Header(val letter: Char) : DrawerRow
    data class Item(val app: AppInfo) : DrawerRow
}

private fun AppInfo.indexLetter(): Char =
    name.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<AppInfo>,
    focusSearch: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onWebSearch: (String) -> Unit
) {
    val p = LocalPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(apps, query) { searchApps(apps, query) { it.name } }
    val searching = query.isNotBlank()

    val rows: List<DrawerRow> = remember(results, searching) {
        if (searching) {
            results.map { DrawerRow.Item(it) }
        } else {
            buildList<DrawerRow> {
                var last: Char? = null
                results.forEach { app ->
                    val letter = app.indexLetter()
                    if (letter != last) add(DrawerRow.Header(letter))
                    last = letter
                    add(DrawerRow.Item(app))
                }
            }
        }
    }
    val letters = remember(rows) { rows.filterIsInstance<DrawerRow.Header>().map { it.letter } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusSearch) { if (focusSearch) focus.requestFocus() }

    PosterBackground(dim = 0.72f) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(start = 18.dp, end = if (p.layout == io.github.lut4sayem.minimallauncher.data.PosterLayout.FRAMES) 26.dp else 14.dp)
        ) {
            Row(Modifier.padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (searching) "SEARCH" else "ALL APPS", style = label(12.sp, p.fg).copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.width(10.dp))
                HudLine(width = 70.dp)
            }

            // Search field.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.panel)
                    .border(1.5.dp, p.accent, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(LineIcons.Search, null, tint = p.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = body(17.sp, p.fg),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        val first = results.firstOrNull()
                        when {
                            first != null && searching -> onLaunch(first)
                            searching -> onWebSearch(query.trim())
                        }
                    }),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Search installed apps…", style = body(16.sp, p.muted, FontWeight.Medium))
                        inner()
                    },
                    modifier = Modifier.weight(1f).focusRequester(focus)
                )
                if (searching) {
                    Text("${results.size} HITS", style = label(10.sp, p.muted))
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        LineIcons.Close, "Clear", tint = p.fg,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { query = "" }.padding(2.dp).size(18.dp)
                    )
                } else {
                    Text("${apps.size}", style = label(10.sp, p.muted))
                }
            }

            if (searching && results.isEmpty()) {
                NoResults(query) { onWebSearch(query.trim()) }
                return@Column
            }

            Row(Modifier.fillMaxSize().padding(top = 8.dp)) {
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = listState) {
                    items(rows, key = { row ->
                        when (row) {
                            is DrawerRow.Header -> "h_${row.letter}"
                            is DrawerRow.Item -> row.app.packageName
                        }
                    }) { row ->
                        when (row) {
                            is DrawerRow.Header -> Text(
                                row.letter.toString(),
                                style = label(11.sp, p.accent).copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
                            )
                            is DrawerRow.Item -> DrawerItem(
                                app = row.app,
                                query = query.trim(),
                                highlighted = searching && row.app == results.firstOrNull(),
                                onClick = { onLaunch(row.app) },
                                onLongClick = { onLongPress(row.app) }
                            )
                        }
                    }
                }
                if (!searching && letters.size > 1) {
                    LetterIndex(letters) { letter ->
                        val index = rows.indexOfFirst { it is DrawerRow.Header && it.letter == letter }
                        if (index >= 0) scope.launch { listState.scrollToItem(index) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerItem(
    app: AppInfo,
    query: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(shape)
            .then(if (highlighted) Modifier.border(1.5.dp, p.fg, shape).background(p.panel) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = if (highlighted) 12.dp else 2.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppGlyph(app, if (highlighted) p.accent else p.fg, size = 20.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            highlightMatch(app.name, query, p.accent),
            style = body(17.sp, p.fg),
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        if (highlighted) Text("↵ OPEN", style = label(10.sp, p.accent))
    }
}

private fun highlightMatch(name: String, query: String, accent: Color) = buildAnnotatedString {
    val start = if (query.isEmpty()) -1 else name.indexOf(query, ignoreCase = true)
    if (start < 0) {
        append(name)
    } else {
        append(name.substring(0, start))
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) {
            append(name.substring(start, start + query.length))
        }
        append(name.substring(start + query.length))
    }
}

/** Thin A–Z strip: tap or drag along it to jump. */
@Composable
private fun LetterIndex(letters: List<Char>, onLetter: (Char) -> Unit) {
    val p = LocalPalette.current
    var height by remember { mutableStateOf(1) }
    fun pick(y: Float) {
        val i = (y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)
        onLetter(letters[i])
    }
    Column(
        Modifier
            .width(22.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) { detectTapGestures { pick(it.y) } }
            .pointerInput(letters) { detectVerticalDragGestures { change, _ -> pick(change.position.y) } },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
    ) {
        letters.forEach { Text(it.toString(), style = label(9.sp, p.muted).copy(letterSpacing = 0.sp)) }
    }
}

@Composable
private fun NoResults(query: String, onWebSearch: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AccentMarker(size = 44.dp)
            Spacer(Modifier.height(18.dp))
            Text("NO APPS FOUND", style = display(18.sp, p.fg))
            Spacer(Modifier.height(6.dp))
            Text("Nothing installed matches \"$query\"", style = body(15.sp, p.muted, FontWeight.Medium))
            Spacer(Modifier.height(18.dp))
            OutlinePill("Search the web for ${query.take(18)}", icon = LineIcons.Search, onClick = onWebSearch)
        }
    }
}

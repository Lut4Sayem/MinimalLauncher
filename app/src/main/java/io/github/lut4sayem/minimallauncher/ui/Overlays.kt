package io.github.lut4sayem.minimallauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.lut4sayem.minimallauncher.model.AppInfo

private val MenuRed = Color(0xFFFF6B5A)

/** Dimmed full-screen layer that closes when tapped outside its content. */
@Composable
fun Scrim(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** A panel that swallows taps so they don't reach the scrim behind it. */
@Composable
fun PosterPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (p.isLight) Ink else Color(0xFF141417))
            .border(1.5.dp, Paper.copy(alpha = 0.85f), shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(p.accent))
        content()
    }
}

class AppMenuActions(
    val toggleHome: () -> Unit,
    val addToFolder: () -> Unit,
    val rename: () -> Unit,
    val hide: () -> Unit,
    val appInfo: () -> Unit,
    val uninstall: () -> Unit
)

@Composable
fun AppMenu(app: AppInfo, onHome: Boolean, actions: AppMenuActions, onDismiss: () -> Unit) {
    val accent = LocalPalette.current.accent
    Scrim(onDismiss) {
        PosterPanel(Modifier.padding(horizontal = 28.dp).fillMaxWidth()) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                AppGlyph(app, accent, size = 22.dp)
                Spacer(Modifier.width(12.dp))
                Text(app.name, style = body(18.sp, Paper, FontWeight.Bold), maxLines = 1)
            }
            Hairline(Modifier.fillMaxWidth(), Paper.copy(alpha = 0.12f))
            fun pick(action: () -> Unit) = { onDismiss(); action() }
            MenuRow(LineIcons.Home, if (onHome) "Remove from Home" else "Add to Home", onClick = pick(actions.toggleHome))
            MenuRow(LineIcons.Folder, "Add to folder", onClick = pick(actions.addToFolder))
            MenuRow(LineIcons.Pencil, "Rename", onClick = pick(actions.rename))
            MenuRow(LineIcons.EyeOff, "Hide app", onClick = pick(actions.hide))
            MenuRow(LineIcons.Info, "App info", onClick = pick(actions.appInfo))
            MenuRow(LineIcons.Trash, "Uninstall", tint = MenuRed, onClick = pick(actions.uninstall))
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, text: String, tint: Color = Paper, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, style = body(16.sp, tint))
    }
}

/** Single text field dialog (rename an app or a folder, name a new folder). */
@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    extraAction: Pair<String, () -> Unit>? = null
) {
    val p = LocalPalette.current
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Dialog(onDismissRequest = onDismiss) {
        PosterPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text(title.uppercase(), style = display(15.sp, Paper))
                Spacer(Modifier.height(16.dp))
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(30) },
                    singleLine = true,
                    textStyle = body(18.sp, Paper),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onConfirm(text) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, p.accent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .focusRequester(focus)
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (extraAction != null) {
                        Text(
                            extraAction.first.uppercase(), style = label(12.sp, MenuRed).copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { extraAction.second() }.padding(8.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "CANCEL", style = label(12.sp, Paper.copy(alpha = 0.7f)),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDismiss).padding(8.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinePill(confirm, filled = true) { onConfirm(text) }
                }
            }
        }
    }
}

/** Pick an existing folder or name a new one. */
@Composable
fun FolderPickerDialog(folders: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var creating by remember { mutableStateOf(folders.isEmpty()) }
    if (creating) {
        TextInputDialog("New folder", "", "Create", onConfirm = onPick, onDismiss = onDismiss)
        return
    }
    Dialog(onDismissRequest = onDismiss) {
        PosterPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 12.dp)) {
                Text("ADD TO FOLDER", style = display(15.sp, Paper), modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                folders.forEach { name -> MenuRow(LineIcons.Folder, name) { onPick(name) } }
                MenuRow(LineIcons.Plus, "New folder", tint = LocalPalette.current.accent) { creating = true }
            }
        }
    }
}

/** An open home-screen folder: framed grid of its apps. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderPanel(
    name: String,
    apps: List<AppInfo>,
    onLaunch: (AppInfo) -> Unit,
    onRemove: (AppInfo) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalPalette.current
    Scrim(onDismiss) {
        Box(Modifier.padding(horizontal = 24.dp)) {
            PosterPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name.uppercase(), style = display(18.sp, Paper))
                        Spacer(Modifier.width(10.dp))
                        HudLine(width = 44.dp, color = Paper)
                        Spacer(Modifier.weight(1f))
                        Text("${apps.size} APPS", style = label(11.sp, p.accent))
                    }
                    Spacer(Modifier.height(12.dp))
                    Hairline(Modifier.fillMaxWidth(), Paper.copy(alpha = 0.12f))
                    Spacer(Modifier.height(8.dp))
                    if (apps.isEmpty()) {
                        Text(
                            "Empty. Long-press an app in the drawer and choose Add to folder.",
                            style = body(14.sp, Paper.copy(alpha = 0.6f), FontWeight.Medium),
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                    apps.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { app ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(onClick = { onLaunch(app) }, onLongClick = { onRemove(app) })
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppGlyph(app, Paper, size = 26.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(app.name, style = label(11.sp, Paper).copy(letterSpacing = 0.5.sp), maxLines = 1)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Long-press an app to take it out",
                        style = label(10.sp, Paper.copy(alpha = 0.5f)).copy(letterSpacing = 0.5.sp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinePill("Edit", Modifier.align(Alignment.CenterHorizontally), onClick = onEdit)
                }
            }
        }
    }
}

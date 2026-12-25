package io.github.anmirror.phone.controls

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COLUMNS = 4
private val CardShape = RoundedCornerShape(24.dp)
private val TileShape = RoundedCornerShape(20.dp)

/**
 * The Mac controls: sound, the shortcuts of one app, and the user's own grid of shortcuts. While
 * the Mac can't take keys ([open] false) the buttons are dimmed and [status] says why.
 */
@Composable
fun ControlsScreen(
    macName: String?,
    open: Boolean,
    status: String?,
    buttons: List<ControlButton>,
    onPress: (ControlButton) -> Unit,
    onButtons: (List<ControlButton>) -> Unit,
    newId: () -> String,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (editing) "Edit buttons" else "Mac controls",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.semantics { heading() },
                )
                val line = if (editing) "Move, switch off or add your own" else status ?: macName
                if (line != null) {
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            TextButton(onClick = { editing = !editing }) {
                Text(if (editing) "Done" else "Edit", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (editing) {
            EditButtons(buttons, onButtons, newId)
        } else {
            Panel(open, buttons, onPress)
        }
    }
}

@Composable
private fun Panel(open: Boolean, buttons: List<ControlButton>, onPress: (ControlButton) -> Unit) {
    var app by rememberSaveable { mutableIntStateOf(0) }
    Column(
        modifier = Modifier.alpha(if (open) 1f else 0.45f),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().clip(CardShape).background(MaterialTheme.colorScheme.surface).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoundKey(MacControls.volumeDown, open, repeats = true, filled = true, onPress, Modifier.weight(1f))
                SoundKey(MacControls.mute, open, repeats = false, filled = true, onPress, Modifier.weight(1f))
                SoundKey(MacControls.volumeUp, open, repeats = true, filled = true, onPress, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoundKey(MacControls.previous, open, repeats = false, filled = false, onPress, Modifier.weight(1f))
                SoundKey(MacControls.playPause, open, repeats = false, filled = false, onPress, Modifier.weight(1f))
                SoundKey(MacControls.next, open, repeats = false, filled = false, onPress, Modifier.weight(1f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MacControls.apps.forEachIndexed { i, a ->
                FilterChip(selected = i == app, onClick = { app = i }, label = { Text(a.name) })
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacControls.apps[app.coerceIn(MacControls.apps.indices)].buttons.forEach { b ->
                Tile(onClick = { onPress(b) }, enabled = open, modifier = Modifier.weight(1f).height(60.dp)) {
                    Text(
                        b.name,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            buttons.filter { it.on }.chunked(COLUMNS).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { b ->
                        Tile(onClick = { onPress(b) }, enabled = open, modifier = Modifier.weight(1f).heightIn(min = 108.dp)) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PathIcon(b.icon, MaterialTheme.colorScheme.primary, 30.dp)
                                Text(
                                    b.name,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Tile(onClick: () -> Unit, enabled: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    val view = LocalView.current
    Surface(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        },
        enabled = enabled,
        shape = TileShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/** A sound key. Held down, it repeats like a key on the Mac when [repeats]. */
@Composable
private fun SoundKey(
    button: ControlButton,
    enabled: Boolean,
    repeats: Boolean,
    filled: Boolean,
    onPress: (ControlButton) -> Unit,
    modifier: Modifier,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val press by rememberUpdatedState(onPress)
    var down by remember { mutableStateOf(false) }
    val base = if (filled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(TileShape)
            .background(base)
            .alpha(if (down) 0.5f else 1f)
            .semantics {
                contentDescription = button.name
                role = Role.Button
                onClick {
                    if (enabled) press(button)
                    enabled
                }
            }
            .pointerInput(enabled, button) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown()
                    down = true
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    val job = scope.launch {
                        press(button)
                        if (repeats) {
                            delay(400)
                            while (true) {
                                press(button)
                                delay(110)
                            }
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        job.cancel()
                        down = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        PathIcon(
            button.icon,
            if (filled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            28.dp,
        )
    }
}

@Composable
private fun EditButtons(buttons: List<ControlButton>, onButtons: (List<ControlButton>) -> Unit, newId: () -> String) {
    var adding by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().clip(CardShape).background(MaterialTheme.colorScheme.surface)) {
        buttons.forEachIndexed { i, b ->
            Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(b.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.alpha(if (b.on) 1f else 0.6f))
                        if (b.custom) {
                            Text(
                                "Delete",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .semantics { role = Role.Button }
                                    .pointerInput(buttons, b) {
                                        awaitEachGesture {
                                            awaitFirstDown()
                                            if (waitForUpOrCancellation() != null) onButtons(buttons - b)
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                            )
                        }
                    }
                    MoveButton("Move ${b.name} up", "M6 14l6-6 6 6", enabled = i > 0) { onButtons(MacControls.move(buttons, i, -1)) }
                    MoveButton("Move ${b.name} down", "M6 10l6 6 6-6", enabled = i < buttons.lastIndex) {
                        onButtons(MacControls.move(buttons, i, 1))
                    }
                    Spacer(Modifier.size(4.dp))
                    Switch(
                        checked = b.on,
                        onCheckedChange = { on -> onButtons(buttons.map { if (it.id == b.id) it.copy(on = on) else it }) },
                        modifier = Modifier.semantics { contentDescription = b.name },
                    )
                }
                if (i < buttons.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
    Button(onClick = { adding = true }, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().height(54.dp)) {
        Text("Add a button", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
    TextButton(onClick = { onButtons(MacControls.builtIn) }, modifier = Modifier.fillMaxWidth()) { Text("Back to the original buttons") }
    if (adding) {
        AddDialog(
            onAdd = { name, key, modifiers ->
                val made = MacControls.custom(newId(), name, key, modifiers)
                if (made != null) {
                    onButtons(buttons + made)
                    adding = false
                }
                made != null
            },
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun MoveButton(label: String, icon: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = Modifier.size(44.dp).semantics { contentDescription = label },
    ) {
        PathIcon(icon, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.3f), 20.dp)
    }
}

@Composable
private fun AddDialog(onAdd: (name: String, key: String, modifiers: Int) -> Boolean, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    var modifiers by rememberSaveable { mutableIntStateOf(Mods.COMMAND) }
    var refused by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a button") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "⌘ Cmd" to Mods.COMMAND, "⇧ Shift" to Mods.SHIFT, "⌥ Option" to Mods.OPTION,
                        "⌃ Control" to Mods.CONTROL, "fn" to Mods.FN,
                    ).forEach { (label, bit) ->
                        FilterChip(
                            selected = modifiers and bit != 0,
                            onClick = { modifiers = modifiers xor bit },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = key,
                    onValueChange = {
                        key = it
                        refused = false
                    },
                    label = { Text("Key") },
                    supportingText = {
                        Text(if (refused) "Enter a name and one key, like N or space" else "One key, like N, 4, space, return or left")
                    },
                    isError = refused,
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { refused = !onAdd(name, key, modifiers) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** SVG path data on a 24 × 24 grid, drawn as a round 1.8-wide line. */
@Composable
private fun PathIcon(data: String, color: Color, size: Dp) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier = Modifier.size(size)) {
        val factor = this.size.minDimension / 24f
        scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, color, style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

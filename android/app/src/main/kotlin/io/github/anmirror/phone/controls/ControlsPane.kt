package io.github.anmirror.phone.controls

import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.anmirror.connection.PhoneConnectionState
import io.github.anmirror.feature.input.InputSender
import io.github.anmirror.phone.AppGraph
import io.github.anmirror.phone.TAG
import io.github.anmirror.phone.inputOpen
import io.github.anmirror.phone.keyboardShared
import io.github.anmirror.phone.trackpadLine
import java.util.UUID

/**
 * [ControlsScreen] wired to the app. Every button is one `input.keycode` (SPEC 23), so it needs
 * what the phone's Mac keyboard needs: a Mac that shares `keyboard.v1` and allows pointer control.
 */
@Composable
fun ControlsPane(graph: AppGraph) {
    val state by graph.manager.state.collectAsStateWithLifecycle()
    val mac by graph.macInputAvailability.collectAsStateWithLifecycle()
    val buttons by graph.controlButtons.collectAsStateWithLifecycle()
    val sender = remember {
        InputSender(
            scope = graph.scope,
            send = graph::sendInput,
            clock = SystemClock::uptimeMillis,
            log = { Log.w(TAG, it) },
        )
    }
    DisposableEffect(sender) { onDispose { sender.close() } }
    val open = inputOpen(state, mac) && keyboardShared(state)
    val line = trackpadLine(state, mac)?.let { stringResource(it) }
    ControlsScreen(
        macName = (state as? PhoneConnectionState.Connected)?.mac?.name,
        open = open,
        status = if (open) null else line ?: "Waiting for your Mac",
        buttons = buttons,
        onPress = { b -> sender.keyCode(b.code, b.modifiers) },
        onButtons = graph::setControlButtons,
        newId = { "custom-" + UUID.randomUUID() },
    )
}

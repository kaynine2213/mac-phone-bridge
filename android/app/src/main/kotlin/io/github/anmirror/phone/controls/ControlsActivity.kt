package io.github.anmirror.phone.controls

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.anmirror.connection.PhoneConnectionState
import io.github.anmirror.feature.input.InputSender
import io.github.anmirror.phone.AppGraph
import io.github.anmirror.phone.AppTheme
import io.github.anmirror.phone.TAG
import io.github.anmirror.phone.inputOpen
import io.github.anmirror.phone.keyboardShared
import io.github.anmirror.phone.trackpadLine
import java.util.UUID

/**
 * The phone as a panel of Mac shortcuts, opened from Home or its Quick Settings tile. Every button
 * is one `input.keycode` (SPEC 23), so it needs what the phone's Mac keyboard needs: a Mac that
 * shares `keyboard.v1` and allows pointer control. It stays open through a lost connection.
 */
class ControlsActivity : ComponentActivity() {
    private lateinit var graph: AppGraph
    private var sender: InputSender? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        graph = AppGraph.get(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AppTheme {
                val state by graph.manager.state.collectAsStateWithLifecycle()
                val mac by graph.macInputAvailability.collectAsStateWithLifecycle()
                val buttons by graph.controlButtons.collectAsStateWithLifecycle()
                val open = inputOpen(state, mac) && keyboardShared(state)
                val line = trackpadLine(state, mac)?.let { stringResource(it) }
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ControlsScreen(
                        macName = (state as? PhoneConnectionState.Connected)?.mac?.name,
                        open = open,
                        status = if (open) null else line ?: "Waiting for your Mac",
                        buttons = buttons,
                        onPress = { b -> sender?.keyCode(b.code, b.modifiers) },
                        onButtons = graph::setControlButtons,
                        newId = { "custom-" + UUID.randomUUID() },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        sender = InputSender(
            scope = graph.scope,
            send = graph::sendInput,
            clock = SystemClock::uptimeMillis,
            log = { Log.w(TAG, it) },
        )
    }

    override fun onStop() {
        sender?.close()
        sender = null
        super.onStop()
    }
}

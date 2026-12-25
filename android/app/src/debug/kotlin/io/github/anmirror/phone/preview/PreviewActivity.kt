package io.github.anmirror.phone.preview

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.anmirror.connection.PairedMac
import io.github.anmirror.connection.PhoneConnectionState
import io.github.anmirror.feature.proximity.AdvertiserState
import io.github.anmirror.phone.AppTheme
import io.github.anmirror.phone.MediaAccess
import io.github.anmirror.phone.controls.ControlsScreen
import io.github.anmirror.phone.controls.MacControls
import io.github.anmirror.phone.ui.HomeScreen
import io.github.anmirror.phone.update.UpdateCardContent
import io.github.anmirror.phone.update.UpdateInfo
import io.github.anmirror.phone.update.UpdateState

/** The home screen and the Mac controls with made-up state; `--ez offline true` for no connection. */
class PreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val offline = intent.getBooleanExtra("offline", false)
        val mac = PairedMac(
            id = "preview", name = "MacBook Pro", fingerprintHex = "00", discoveryKey = ByteArray(32),
            lastHost = null, lastPort = null, lastConnectedAt = 0,
        )
        setContent {
            AppTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var buttons by remember { mutableStateOf(MacControls.builtIn) }
                    HomeScreen(
                        mac = mac,
                        state = if (offline) PhoneConnectionState.Unreachable(mac) else PhoneConnectionState.Connected(mac, emptySet()),
                        ringing = false, onStopRing = {}, onRetry = {}, keepPrompt = false, onKeepFix = {},
                        notifyOn = true, notifyAccess = true, onNotifyToggle = {},
                        mediaControlOn = true, onMediaControlToggle = {},
                        dndSyncOn = false, dndAccess = false, macDnd = null, onDndSyncToggle = {},
                        proximityOn = false, proximityGranted = false, proximityAdapter = AdvertiserState.READY,
                        onProximityToggle = {}, onProximityPermissionResult = {},
                        mirrorOn = false, mirrorLine = null, mirrorShownOn = null, onMirrorToggle = {}, onSetUpFullMode = {}, onReEnableFullMode = {},
                        trackpadShown = !offline, trackpadOpen = !offline, trackpadLine = null, onOpenTrackpad = {},
                        onSendClipboard = {},
                        controls = {
                            ControlsScreen(
                                macName = mac.name, open = !offline, status = if (offline) "Waiting for your Mac" else null,
                                buttons = buttons, onPress = {}, onButtons = { buttons = it }, newId = { "x" + buttons.size },
                            )
                        },
                        updateCard = {
                            if (intent.getBooleanExtra("update", false)) {
                                val info = UpdateInfo(1, "0.2.20", "", "", 1, listOf("Volume slider for your Mac", "Buttons change with the app you're in"))
                                UpdateCardContent(info, UpdateState.Ready(info), onInstall = {})
                            }
                        },
                        updateRow = {},
                        contactsOn = true, contactsGranted = true, onContactsToggle = {}, onContactsPermissionResult = {},
                        callsOn = true, callsGranted = true, onCallsToggle = {}, onCallsPermissionResult = {},
                        clipboardOn = true, onClipboardToggle = {},
                        screenshotsOn = false, mediaAccess = MediaAccess.FULL, onScreenshotsToggle = {}, onMediaPermissionResult = {},
                        photosOn = false, photosAccess = MediaAccess.FULL, onPhotosToggle = {},
                        browseOn = false, allFilesOffered = true, allFilesAccess = false, pickedFolders = emptyList(),
                        onBrowseToggle = {}, onFolderPicked = {}, onRemoveFolder = {}, onForget = {}, onPairAgain = {},
                    )
                }
            }
        }
    }
}

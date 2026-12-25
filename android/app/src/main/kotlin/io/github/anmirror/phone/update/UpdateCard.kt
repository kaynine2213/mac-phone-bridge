package io.github.anmirror.phone.update

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.anmirror.phone.BuildConfig
import io.github.anmirror.phone.ui.IconBadge
import io.github.anmirror.phone.ui.PocketColors

private const val DOWN_ARROW = "M12 4v11M7 10l5 5 5-5M5 20h14"

/** "An update is ready", its progress, or what went wrong; nothing at all otherwise. */
@Composable
fun UpdateCard(updater: PocketUpdater) {
    val state by updater.state.collectAsStateWithLifecycle()
    val install = installWithPermission(updater)
    val s = state
    val info = when (s) {
        is UpdateState.Ready -> s.info
        is UpdateState.Downloading -> s.info
        is UpdateState.Installing -> s.info
        is UpdateState.Failed -> s.info
        else -> null
    } ?: return
    UpdateCardContent(info, s, onInstall = { install(info) })
}

@Composable
fun UpdateCardContent(info: UpdateInfo, state: UpdateState, onInstall: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(DOWN_ARROW, PocketColors.Green, 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(if (state is UpdateState.Ready) "Update ready" else "Updating Pocket", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Pocket ${info.version}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state is UpdateState.Ready || state is UpdateState.Failed) {
                Button(onClick = onInstall) { Text(if (state is UpdateState.Ready) "Update" else "Try again", fontWeight = FontWeight.SemiBold) }
            }
        }
        when (state) {
            is UpdateState.Ready -> if (info.notes.isNotEmpty()) {
                Text(info.notes.joinToString("\n") { "• $it" }, fontSize = 14.sp, lineHeight = 20.sp)
            }
            is UpdateState.Downloading -> LinearProgressIndicator(progress = { state.fraction }, modifier = Modifier.fillMaxWidth())
            is UpdateState.Installing -> Text("Installing. Pocket will close for a few seconds.", fontSize = 14.sp)
            is UpdateState.Failed -> Text(state.message, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
            else -> Unit
        }
    }
}

/** The Settings row: the version, and a way to look now. */
@Composable
fun UpdateRow(updater: PocketUpdater) {
    val state by updater.state.collectAsStateWithLifecycle()
    val s = state
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Pocket ${BuildConfig.VERSION_NAME}", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            val line = when (s) {
                UpdateState.Checking -> "Checking…"
                UpdateState.UpToDate -> "You have the latest version"
                is UpdateState.Ready -> "Version ${s.info.version} is ready on the Home tab"
                is UpdateState.Failed -> s.message
                else -> "Checks GitHub for updates when you open Pocket"
            }
            Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { updater.check() }, enabled = s != UpdateState.Checking) { Text("Check") }
    }
}

/** Installs, first sending the user to Android's "Install unknown apps" switch when it is still off. */
@Composable
private fun installWithPermission(updater: PocketUpdater): (UpdateInfo) -> Unit {
    val launcher = rememberLauncherForActivityResult(AllowInstalls(updater)) { }
    return { info -> if (updater.canInstall()) updater.install(info) else launcher.launch(Unit) }
}

private class AllowInstalls(private val updater: PocketUpdater) : androidx.activity.result.contract.ActivityResultContract<Unit, Unit>() {
    override fun createIntent(context: Context, input: Unit) = updater.allowIntent()
    override fun parseResult(resultCode: Int, intent: android.content.Intent?) = Unit
}

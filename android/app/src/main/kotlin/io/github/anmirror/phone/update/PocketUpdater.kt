package io.github.anmirror.phone.update

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import io.github.anmirror.phone.AppGraph
import io.github.anmirror.phone.BuildConfig
import io.github.anmirror.phone.TAG
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Ready(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val fraction: Float) : UpdateState
    data class Installing(val info: UpdateInfo) : UpdateState

    /** [info] is null when the check itself failed. */
    data class Failed(val info: UpdateInfo?, val message: String) : UpdateState
}

/**
 * Pocket updating itself from the `updates` branch of its own repository. The update file is signed
 * with Pocket's key ([UpdateManifest]), the APK must match its SHA-256, and Android itself only
 * takes an APK signed with the installed app's key. Checks when the app is opened, at most every
 * [CHECK_EVERY_MS]; never in the background, so it costs no battery.
 */
class PocketUpdater(private val app: Context, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    @Volatile
    private var lastCheck = 0L

    /** The app came to the front. */
    fun opened() {
        val now = SystemClock.elapsedRealtime()
        if (lastCheck != 0L && now - lastCheck < CHECK_EVERY_MS) return
        when (_state.value) {
            is UpdateState.Downloading, is UpdateState.Installing, UpdateState.Checking -> return
            else -> check(quiet = true)
        }
    }

    /** [quiet]: a failed check says nothing (no internet is not worth a message at every start). */
    fun check(quiet: Boolean = false) {
        lastCheck = SystemClock.elapsedRealtime()
        _state.value = UpdateState.Checking
        scope.launch(Dispatchers.IO) {
            _state.value = try {
                val text = open(UpdateManifest.URL).use { it.readBytes(MAX_MANIFEST) }.decodeToString()
                val info = UpdateManifest.parse(text)
                when {
                    info == null -> if (quiet) UpdateState.Idle else UpdateState.Failed(null, "The update file couldn't be trusted, so nothing was installed.")
                    info.code > BuildConfig.VERSION_CODE -> UpdateState.Ready(info)
                    else -> UpdateState.UpToDate
                }
            } catch (e: IOException) {
                Log.w(TAG, "update check failed: ${e.javaClass.simpleName}")
                if (quiet) UpdateState.Idle else UpdateState.Failed(null, "Couldn't check for updates. Is the internet on?")
            }
        }
    }

    fun canInstall(): Boolean = app.packageManager.canRequestPackageInstalls()

    /** Where Android lets the user allow Pocket to install its updates. */
    fun allowIntent(): Intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${app.packageName}".toUri())

    fun install(info: UpdateInfo) {
        if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Installing) return
        _state.value = UpdateState.Downloading(info, 0f)
        scope.launch(Dispatchers.IO) {
            val file = File(app.cacheDir, "pocket-update.apk")
            try {
                download(info, file)
                _state.value = UpdateState.Installing(info)
                commit(info, file)
            } catch (e: IOException) {
                Log.w(TAG, "update failed: ${e.javaClass.simpleName}")
                _state.value = UpdateState.Failed(info, if (e is BadDownload) e.message.orEmpty() else "The download stopped. Try again.")
            } catch (e: SecurityException) {
                Log.w(TAG, "update refused: ${e.javaClass.simpleName}")
                _state.value = UpdateState.Failed(info, "Android didn't allow the update. If Auto Blocker is on, turn it off and try again.")
            } finally {
                file.delete()
            }
        }
    }

    private class BadDownload(message: String) : IOException(message)

    private fun download(info: UpdateInfo, file: File) {
        val digest = MessageDigest.getInstance("SHA-256")
        var done = 0L
        open(info.url).use { input ->
            file.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    done += n
                    if (done > info.size) throw BadDownload("The download didn't match, so it wasn't installed.")
                    digest.update(buffer, 0, n)
                    out.write(buffer, 0, n)
                    _state.value = UpdateState.Downloading(info, done.toFloat() / info.size)
                }
            }
        }
        val got = digest.digest().joinToString("") { "%02x".format(it) }
        if (done != info.size || got != info.sha256) throw BadDownload("The download didn't match, so it wasn't installed.")
    }

    @SuppressLint("RequestInstallPackagesPolicy")
    private fun commit(info: UpdateInfo, file: File) {
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            setSize(info.size)
            // An app may update itself without the confirmation once it is its own installer.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("pocket", 0, info.size).use { out ->
                file.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val result = PendingIntent.getBroadcast(
                app, id, Intent(app, InstallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutable,
            )
            session.commit(result.intentSender)
        }
    }

    /** What Android said about the install; success ends this process, so it is not seen here. */
    internal fun installAnswer(intent: Intent) {
        val info = (_state.value as? UpdateState.Installing)?.info
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java) ?: return
                app.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> _state.value = UpdateState.UpToDate
            PackageInstaller.STATUS_FAILURE_ABORTED -> _state.value = if (info != null) UpdateState.Ready(info) else UpdateState.Idle
            else -> {
                Log.w(TAG, "install failed: $status")
                val message = if (status == PackageInstaller.STATUS_FAILURE_BLOCKED) {
                    "Your phone blocked the update. Turn off Auto Blocker and try again."
                } else {
                    "Android couldn't install the update. Try again."
                }
                _state.value = UpdateState.Failed(info, message)
            }
        }
    }

    private fun open(url: String): InputStream {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.useCaches = false
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            connection.disconnect()
            throw IOException("HTTP ${connection.responseCode}")
        }
        return connection.inputStream
    }

    private fun InputStream.readBytes(max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) return out.toByteArray()
            out.write(buffer, 0, n)
            if (out.size() > max) throw IOException("update file too long")
        }
    }

    private companion object {
        const val CHECK_EVERY_MS = 6L * 60 * 60 * 1000
        const val TIMEOUT_MS = 20_000
        const val MAX_MANIFEST = 64 * 1024
    }
}

/** Android's answers about [PocketUpdater]'s install session. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = AppGraph.get(context).updater.installAnswer(intent)
}

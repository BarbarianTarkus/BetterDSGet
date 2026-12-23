package dev.betterdsget

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.data.AppPreferences
import dev.betterdsget.data.ThemeMode
import dev.betterdsget.ui.BetterDSGetRoot
import dev.betterdsget.ui.browser.isDownloadLink
import dev.betterdsget.ui.tasks.PendingUpload
import dev.betterdsget.ui.theme.BetterDSGetTheme
import kotlin.concurrent.thread

class MainActivity : FragmentActivity() {

    /** Task to open, set from a notification tap. */
    private val taskToOpen = mutableStateOf<String?>(null)

    /** Link shared from another app or opened from a torrent/nzb file. */
    private val incomingLink = mutableStateOf<String?>(null)

    /** Torrent/NZB file opened from another app, read so it can be uploaded. */
    private val incomingFile = mutableStateOf<PendingUpload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        taskToOpen.value = intent?.getStringExtra(EXTRA_TASK_ID)
        incomingLink.value = linkFrom(intent)
        readOpenedFile(intent)
        setContent {
            val prefs by (application as BetterDSGetApplication).container.preferences.preferences
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            BetterDSGetTheme(
                darkTheme = darkTheme,
                oledMode = prefs.oledMode,
            ) {
                BetterDSGetRoot(
                    initialTaskId = taskToOpen.value,
                    initialLink = incomingLink.value,
                    initialFile = incomingFile.value,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        taskToOpen.value = intent.getStringExtra(EXTRA_TASK_ID)
        incomingLink.value = linkFrom(intent)
        readOpenedFile(intent)
    }

    private fun linkFrom(intent: Intent?): String? =
        externalLink(intent?.action, intent?.dataString, intent?.getStringExtra(Intent.EXTRA_TEXT))

    /** Reads a torrent/NZB opened from a file manager; the NAS cannot fetch a content:// address. */
    private fun readOpenedFile(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri: Uri = intent.data ?: return
        if (uri.scheme != "content" && uri.scheme != "file") return
        val mime = intent.type.orEmpty()
        thread {
            val name = runCatching {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: return@thread
            val wanted = name.endsWith(".torrent", true) ||
                name.endsWith(".nzb", true) ||
                mime.contains("bittorrent") ||
                mime.contains("nzb")
            if (!wanted) return@thread
            val bytes = runCatching {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull() ?: return@thread
            runOnUiThread { incomingFile.value = PendingUpload(name, bytes) }
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "task_id"
    }
}

/** Text shared from another app, or the address of a link the user opened. */
internal fun externalLink(action: String?, data: String?, sharedText: String?): String? = when (action) {
    Intent.ACTION_SEND -> sharedText?.trim()?.ifBlank { null }
    Intent.ACTION_VIEW -> data?.takeIf { url ->
        val scheme = url.substringBefore(':').lowercase()
        scheme != "content" && scheme != "file" &&
            (scheme in setOf("http", "https", "ftp") || isDownloadLink(url))
    }
    else -> null
}

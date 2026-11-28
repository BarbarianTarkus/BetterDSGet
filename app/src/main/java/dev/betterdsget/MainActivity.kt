package dev.betterdsget

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import dev.betterdsget.ui.BetterDSGetRoot
import dev.betterdsget.ui.theme.BetterDSGetTheme

class MainActivity : FragmentActivity() {

    /** Task to open, set from a notification tap. */
    private val taskToOpen = mutableStateOf<String?>(null)

    /** Link shared from another app or opened from a torrent/nzb file. */
    private val incomingLink = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        taskToOpen.value = intent?.getStringExtra(EXTRA_TASK_ID)
        incomingLink.value = linkFrom(intent)
        setContent {
            BetterDSGetTheme {
                BetterDSGetRoot(
                    initialTaskId = taskToOpen.value,
                    initialLink = incomingLink.value,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        taskToOpen.value = intent.getStringExtra(EXTRA_TASK_ID)
        incomingLink.value = linkFrom(intent)
    }

    /** Text shared from another app, or the address of a torrent/nzb the user opened. */
    private fun linkFrom(intent: Intent?): String? = when (intent?.action) {
        Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.ifBlank { null }
        Intent.ACTION_VIEW -> intent.dataString
        else -> null
    }

    companion object {
        const val EXTRA_TASK_ID = "task_id"
    }
}

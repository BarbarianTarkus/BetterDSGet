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

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        taskToOpen.value = intent?.getStringExtra(EXTRA_TASK_ID)
        setContent {
            BetterDSGetTheme {
                BetterDSGetRoot(initialTaskId = taskToOpen.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        taskToOpen.value = intent.getStringExtra(EXTRA_TASK_ID)
    }

    companion object {
        const val EXTRA_TASK_ID = "task_id"
    }
}
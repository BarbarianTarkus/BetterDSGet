package dev.betterdsget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.betterdsget.ui.BetterDSGetRoot
import dev.betterdsget.ui.theme.BetterDSGetTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BetterDSGetTheme {
                BetterDSGetRoot()
            }
        }
    }
}

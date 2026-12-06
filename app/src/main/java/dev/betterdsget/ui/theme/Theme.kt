package dev.betterdsget.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle

/** Semantic colors Material 3 does not define. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

private val LightExtendedColors = ExtendedColors(
    success = Color(0xFF006C49),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFF8CF7C3),
    onSuccessContainer = Color(0xFF002114),
    warning = Color(0xFF855300),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFDDB8),
    onWarningContainer = Color(0xFF2A1800),
)

private val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF6FDBA8),
    onSuccess = Color(0xFF003825),
    successContainer = Color(0xFF005236),
    onSuccessContainer = Color(0xFF8CF7C3),
    warning = Color(0xFFFFB95F),
    onWarning = Color(0xFF472A00),
    warningContainer = Color(0xFF653E00),
    onWarningContainer = Color(0xFFFFDDB8),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** Lining figures for columns of numbers. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Dynamic color on Android 12+, otherwise the Material expressive light scheme.
 * There is no dark expressive scheme, so dark falls back to [darkColorScheme].
 */
private fun colorScheme(darkTheme: Boolean, context: Context): ColorScheme {
    val dynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return when {
        dynamic && darkTheme -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme()
        else -> expressiveLightColorScheme()
    }
}

@Composable
fun BetterDSGetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    oledMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val base = colorScheme(darkTheme, context)
    val colorScheme = if (!oledMode) {
        base
    } else {
        base.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF101010),
            surfaceContainerHigh = Color(0xFF161616),
            surfaceContainerHighest = Color(0xFF1E1E1E),
        )
    }
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

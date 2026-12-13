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
import androidx.compose.material3.lightColorScheme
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

/** Generated in Material Theme Builder from seed #FFDE3F for devices without dynamic color. */
private val BrandLightScheme = lightColorScheme(
    primary = Color(0xFF6D5E0F), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF8E287), onPrimaryContainer = Color(0xFF534600),
    inversePrimary = Color(0xFFDBC66E), surfaceTint = Color(0xFF6D5E0F),
    secondary = Color(0xFF665E40), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEE2BC), onSecondaryContainer = Color(0xFF4E472A),
    tertiary = Color(0xFF43664E), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC5ECCE), onTertiaryContainer = Color(0xFF2C4E38),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFFF9EE), onBackground = Color(0xFF1E1B13),
    surface = Color(0xFFFFF9EE), onSurface = Color(0xFF1E1B13),
    surfaceVariant = Color(0xFFEAE2D0), onSurfaceVariant = Color(0xFF4B4739),
    outline = Color(0xFF7C7767), outlineVariant = Color(0xFFCDC6B4),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF333027), inverseOnSurface = Color(0xFFF7F0E2),
    surfaceBright = Color(0xFFFFF9EE), surfaceDim = Color(0xFFE0D9CC),
    surfaceContainer = Color(0xFFF4EDDF), surfaceContainerHigh = Color(0xFFEEE8DA),
    surfaceContainerHighest = Color(0xFFE8E2D4), surfaceContainerLow = Color(0xFFFAF3E5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    primaryFixed = Color(0xFFF8E287), onPrimaryFixed = Color(0xFF221B00),
    primaryFixedDim = Color(0xFFDBC66E), onPrimaryFixedVariant = Color(0xFF534600),
    secondaryFixed = Color(0xFFEEE2BC), onSecondaryFixed = Color(0xFF211B04),
    secondaryFixedDim = Color(0xFFD1C6A1), onSecondaryFixedVariant = Color(0xFF4E472A),
    tertiaryFixed = Color(0xFFC5ECCE), onTertiaryFixed = Color(0xFF00210F),
    tertiaryFixedDim = Color(0xFFA9D0B3), onTertiaryFixedVariant = Color(0xFF2C4E38),
)

/** Counterpart of [BrandLightScheme]. */
private val BrandDarkScheme = darkColorScheme(
    primary = Color(0xFFDBC66E), onPrimary = Color(0xFF3A3000),
    primaryContainer = Color(0xFF534600), onPrimaryContainer = Color(0xFFF8E287),
    inversePrimary = Color(0xFF6D5E0F), surfaceTint = Color(0xFFDBC66E),
    secondary = Color(0xFFD1C6A1), onSecondary = Color(0xFF363016),
    secondaryContainer = Color(0xFF4E472A), onSecondaryContainer = Color(0xFFEEE2BC),
    tertiary = Color(0xFFA9D0B3), onTertiary = Color(0xFF143723),
    tertiaryContainer = Color(0xFF2C4E38), onTertiaryContainer = Color(0xFFC5ECCE),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF15130B), onBackground = Color(0xFFE8E2D4),
    surface = Color(0xFF15130B), onSurface = Color(0xFFE8E2D4),
    surfaceVariant = Color(0xFF4B4739), onSurfaceVariant = Color(0xFFCDC6B4),
    outline = Color(0xFF969080), outlineVariant = Color(0xFF4B4739),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE8E2D4), inverseOnSurface = Color(0xFF333027),
    surfaceBright = Color(0xFF3C3930), surfaceDim = Color(0xFF15130B),
    surfaceContainer = Color(0xFF222017), surfaceContainerHigh = Color(0xFF2D2A21),
    surfaceContainerHighest = Color(0xFF38352B), surfaceContainerLow = Color(0xFF1E1B13),
    surfaceContainerLowest = Color(0xFF100E07),
    primaryFixed = Color(0xFFF8E287), onPrimaryFixed = Color(0xFF221B00),
    primaryFixedDim = Color(0xFFDBC66E), onPrimaryFixedVariant = Color(0xFF534600),
    secondaryFixed = Color(0xFFEEE2BC), onSecondaryFixed = Color(0xFF211B04),
    secondaryFixedDim = Color(0xFFD1C6A1), onSecondaryFixedVariant = Color(0xFF4E472A),
    tertiaryFixed = Color(0xFFC5ECCE), onTertiaryFixed = Color(0xFF00210F),
    tertiaryFixedDim = Color(0xFFA9D0B3), onTertiaryFixedVariant = Color(0xFF2C4E38),
)

/** Dynamic color on Android 12+, otherwise the generated brand scheme. */
private fun colorScheme(darkTheme: Boolean, context: Context, dynamicColor: Boolean): ColorScheme {
    val dynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return when {
        dynamic && darkTheme -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        darkTheme -> BrandDarkScheme
        else -> BrandLightScheme
    }
}

/** Previews pass [dynamicColor] off to see the brand scheme instead of the wallpaper colors. */
@Composable
fun BetterDSGetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    oledMode: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val base = colorScheme(darkTheme, context, dynamicColor)
    val colorScheme = if (!oledMode || !darkTheme) {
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

package dev.betterdsget.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import dev.betterdsget.data.ThemeAccent

// Fallback palettes for API < 31, where Monet is unavailable. Seed: #4E9F86.
private val BrandDarkScheme = darkColorScheme(
    primary = Color(0xFFA0D1BB),
    onPrimary = Color(0xFF194838),
    primaryContainer = Color(0xFF2D5B49),
    onPrimaryContainer = Color(0xFFBDEED7),
    secondary = Color(0xFFB3CCBF),
    onSecondary = Color(0xFF1E352B),
    secondaryContainer = Color(0xFF294036),
    onSecondaryContainer = Color(0xFFCEE9DB),
    tertiary = Color(0xFFEDFCFF),
    onTertiary = Color(0xFF05343B),
    tertiaryContainer = Color(0xFFBCF5FF),
    onTertiaryContainer = Color(0xFF07343B),
    error = Color(0xFFFA746F),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF871F21),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B0F0D),
    onBackground = Color(0xFFDDE8E1),
    surface = Color(0xFF0B0F0D),
    onSurface = Color(0xFFDDE8E1),
    surfaceVariant = Color(0xFF1E2823),
    onSurfaceVariant = Color(0xFFA3AEA7),
    surfaceDim = Color(0xFF0B0F0D),
    surfaceBright = Color(0xFF252E2A),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0F1512),
    surfaceContainer = Color(0xFF141B18),
    surfaceContainerHigh = Color(0xFF19211D),
    surfaceContainerHighest = Color(0xFF1E2823),
    outline = Color(0xFF6D7872),
    outlineVariant = Color(0xFF404A45),
    inverseSurface = Color(0xFFF6FAF6),
    inverseOnSurface = Color(0xFF2B3530),
    inversePrimary = Color(0xFF3A6856),
)

private val BrandLightScheme = lightColorScheme(
    primary = Color(0xFF2B6A54),
    onPrimary = Color(0xFFE5FFF1),
    primaryContainer = Color(0xFFAFF0D4),
    onPrimaryContainer = Color(0xFF1A5C47),
    secondary = Color(0xFF4D6459),
    onSecondary = Color(0xFFE5FFF1),
    secondaryContainer = Color(0xFFCEE9DB),
    onSecondaryContainer = Color(0xFF0B2118),
    tertiary = Color(0xFF2E6770),
    onTertiary = Color(0xFFE5FCFF),
    tertiaryContainer = Color(0xFFBCF5FF),
    onTertiaryContainer = Color(0xFF07343B),
    error = Color(0xFFA83836),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFA746F),
    onErrorContainer = Color(0xFF3B0908),
    background = Color(0xFFF6FAF6),
    onBackground = Color(0xFF2B3530),
    surface = Color(0xFFF6FAF6),
    onSurface = Color(0xFF2B3530),
    surfaceVariant = Color(0xFFDAE5DE),
    onSurfaceVariant = Color(0xFF57615C),
    surfaceDim = Color(0xFFD2DDD5),
    surfaceBright = Color(0xFFF6FAF6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F0),
    surfaceContainer = Color(0xFFE8F0EA),
    surfaceContainerHigh = Color(0xFFE2EAE4),
    surfaceContainerHighest = Color(0xFFDAE5DE),
    outline = Color(0xFF737D77),
    outlineVariant = Color(0xFFAAB4AE),
    inverseSurface = Color(0xFF0B0F0D),
    inverseOnSurface = Color(0xFFDDE8E1),
    inversePrimary = Color(0xFFBDFFE2),
)

private val LavenderDarkScheme = darkColorScheme(
    primary = Color(0xFFCDBCFF),
    onPrimary = Color(0xFF342362),
    primaryContainer = Color(0xFF4B3A7A),
    onPrimaryContainer = Color(0xFFE8DDFF),
    secondary = Color(0xFFCBC3DC),
    onSecondary = Color(0xFF322E41),
    secondaryContainer = Color(0xFF494458),
    onSecondaryContainer = Color(0xFFE7DFF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD9E3),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF48454F),
    onSurfaceVariant = Color(0xFFC9C5D0),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1C1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF48454F),
)

private val LavenderLightScheme = lightColorScheme(
    primary = Color(0xFF635193),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8DDFF),
    onPrimaryContainer = Color(0xFF1F0B4C),
    secondary = Color(0xFF615B71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7DFF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD9E3),
    onTertiaryContainer = Color(0xFF31101D),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDF8FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFDF8FF),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFE6E0EC),
    onSurfaceVariant = Color(0xFF48454F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF1ECF4),
    surfaceContainerHigh = Color(0xFFEBE6EE),
    surfaceContainerHighest = Color(0xFFE6E1E9),
    outline = Color(0xFF79757F),
    outlineVariant = Color(0xFFC9C5D0),
)

private val BlueDarkScheme = darkColorScheme(
    primary = Color(0xFF9ACBFB),
    onPrimary = Color(0xFF003355),
    primaryContainer = Color(0xFF0A4A74),
    onPrimaryContainer = Color(0xFFCFE5FF),
    secondary = Color(0xFFB8C8DA),
    onSecondary = Color(0xFF233240),
    secondaryContainer = Color(0xFF394857),
    onSecondaryContainer = Color(0xFFD4E4F6),
    tertiary = Color(0xFFD2BFE7),
    onTertiary = Color(0xFF372A4A),
    tertiaryContainer = Color(0xFF4E4062),
    onTertiaryContainer = Color(0xFFEDDCFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101418),
    onBackground = Color(0xFFE0E2E8),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFE0E2E8),
    surfaceVariant = Color(0xFF42474E),
    onSurfaceVariant = Color(0xFFC2C7CE),
    surfaceContainerLowest = Color(0xFF0B0F12),
    surfaceContainerLow = Color(0xFF181C20),
    surfaceContainer = Color(0xFF1C2024),
    surfaceContainerHigh = Color(0xFF272A2F),
    surfaceContainerHighest = Color(0xFF31353A),
    outline = Color(0xFF8C9198),
    outlineVariant = Color(0xFF42474E),
)

private val BlueLightScheme = lightColorScheme(
    primary = Color(0xFF2B638C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFE5FF),
    onPrimaryContainer = Color(0xFF001D33),
    secondary = Color(0xFF51606F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD4E4F6),
    onSecondaryContainer = Color(0xFF0D1D2A),
    tertiary = Color(0xFF66587B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDDCFF),
    onTertiaryContainer = Color(0xFF221534),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F9FF),
    onBackground = Color(0xFF181C20),
    surface = Color(0xFFF7F9FF),
    onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDEE3EB),
    onSurfaceVariant = Color(0xFF42474E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4FA),
    surfaceContainer = Color(0xFFEBEEF4),
    surfaceContainerHigh = Color(0xFFE6E8EE),
    surfaceContainerHighest = Color(0xFFE0E2E8),
    outline = Color(0xFF72777F),
    outlineVariant = Color(0xFFC2C7CE),
)

private val AmberDarkScheme = darkColorScheme(
    primary = Color(0xFFF6BE48),
    onPrimary = Color(0xFF412D00),
    primaryContainer = Color(0xFF5E4200),
    onPrimaryContainer = Color(0xFFFFDEA4),
    secondary = Color(0xFFD9C4A0),
    onSecondary = Color(0xFF3B2F15),
    secondaryContainer = Color(0xFF53452A),
    onSecondaryContainer = Color(0xFFF6E0BB),
    tertiary = Color(0xFFB3CEAA),
    onTertiary = Color(0xFF1F361C),
    tertiaryContainer = Color(0xFF354D31),
    onTertiaryContainer = Color(0xFFCEEBC5),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF17130B),
    onBackground = Color(0xFFEBE1D4),
    surface = Color(0xFF17130B),
    onSurface = Color(0xFFEBE1D4),
    surfaceVariant = Color(0xFF4D4639),
    onSurfaceVariant = Color(0xFFD0C5B4),
    surfaceContainerLowest = Color(0xFF110E07),
    surfaceContainerLow = Color(0xFF1F1B13),
    surfaceContainer = Color(0xFF241F17),
    surfaceContainerHigh = Color(0xFF2E2921),
    surfaceContainerHighest = Color(0xFF39342B),
    outline = Color(0xFF999080),
    outlineVariant = Color(0xFF4D4639),
)

private val AmberLightScheme = lightColorScheme(
    primary = Color(0xFF7C5800),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDEA4),
    onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF6C5C3F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E0BB),
    onSecondaryContainer = Color(0xFF251A04),
    tertiary = Color(0xFF4C6547),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCEEBC5),
    onTertiaryContainer = Color(0xFF0A2008),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F2),
    onBackground = Color(0xFF1F1B13),
    surface = Color(0xFFFFF8F2),
    onSurface = Color(0xFF1F1B13),
    surfaceVariant = Color(0xFFECE1CF),
    onSurfaceVariant = Color(0xFF4D4639),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF2E6),
    surfaceContainer = Color(0xFFF4ECE0),
    surfaceContainerHigh = Color(0xFFEEE7DA),
    surfaceContainerHighest = Color(0xFFE9E1D5),
    outline = Color(0xFF7F7667),
    outlineVariant = Color(0xFFD0C5B4),
)


/** Semantic colors the Material 3 scheme does not carry. */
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

/** Returns a copy of this [TextStyle] with tabular numerals (`tnum`) enabled. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetterDSGetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    oledMode: Boolean = false,
    accent: ThemeAccent = ThemeAccent.DYNAMIC,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme: ColorScheme = if (accent == ThemeAccent.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        when (accent) {
            ThemeAccent.DYNAMIC, ThemeAccent.SAGE -> if (darkTheme) BrandDarkScheme else BrandLightScheme
            ThemeAccent.LAVENDER -> if (darkTheme) LavenderDarkScheme else LavenderLightScheme
            ThemeAccent.BLUE -> if (darkTheme) BlueDarkScheme else BlueLightScheme
            ThemeAccent.AMBER -> if (darkTheme) AmberDarkScheme else AmberLightScheme
        }
    }

    val colorScheme = if (darkTheme && oledMode) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF101010),
            surfaceContainerHigh = Color(0xFF161616),
            surfaceContainerHighest = Color(0xFF1E1E1E),
        )
    } else {
        baseScheme
    }

    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = ExpressiveShapes,
            typography = ExpressiveTypography,
            content = content,
        )
    }
}

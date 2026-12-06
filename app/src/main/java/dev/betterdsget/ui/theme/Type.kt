package dev.betterdsget.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.betterdsget.R

private fun flex(weight: FontWeight) = Font(
    resId = R.font.roboto_flex,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Roboto Flex, bundled so display and body text match the Stitch design. */
val RobotoFlex = FontFamily(
    flex(FontWeight.Normal),
    flex(FontWeight.Medium),
    flex(FontWeight.SemiBold),
    flex(FontWeight.Bold),
)

private fun mono(weight: FontWeight) = Font(
    resId = R.font.roboto_mono,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Tabular companion for speeds, sizes and percentages. */
val RobotoMono = FontFamily(
    mono(FontWeight.Normal),
    mono(FontWeight.Medium),
)

private fun style(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
    family: FontFamily = RobotoFlex,
    letterSpacing: Double = 0.0,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

val ExpressiveTypography = Typography(
    displayLarge = style(44, 52, FontWeight.Bold, letterSpacing = -0.5),
    displayMedium = style(40, 48, FontWeight.Bold, letterSpacing = -0.5),
    displaySmall = style(32, 40, FontWeight.Bold),
    headlineLarge = style(32, 40, FontWeight.Bold, letterSpacing = -0.25),
    headlineMedium = style(28, 36, FontWeight.Bold),
    headlineSmall = style(24, 32, FontWeight.SemiBold),
    titleLarge = style(20, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
)

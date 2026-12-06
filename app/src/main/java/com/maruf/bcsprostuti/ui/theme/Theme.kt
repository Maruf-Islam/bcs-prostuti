package com.maruf.bcsprostuti.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.maruf.bcsprostuti.R

// ---- Palettes: "Poster Riso" (light) and "Dark Blue" (dark) ----
object Palette {
    // Poster Riso (light)
    val Cream = Color(0xFFF4EFE2)
    val PaperLow = Color(0xFFFCFAF3)
    val Paper = Color(0xFFEAE2CF)
    val Highlight = Color(0xFFFFF3B0)
    val Ink = Color(0xFF14213D)
    val InkSoft = Color(0xFF3B4764)
    val Rule = Color(0xFFC6BEA9)
    val Crimson = Color(0xFFB81D24)
    val Gold = Color(0xFFE8A825)
    val Navy = Color(0xFF1B4965)
    val BurntOrange = Color(0xFFD95D18)
    val Green = Color(0xFF1B6B3A)
    val GreenContainer = Color(0xFFDFF3E6)
    val Red = Color(0xFFA61920)
    val RedContainer = Color(0xFFFBE2E3)

    // Dark Blue
    val Midnight = Color(0xFF0D1526)
    val MidLow = Color(0xFF152238)
    val Mid = Color(0xFF1B2C47)
    val MidHigh = Color(0xFF1F3557)
    val Frost = Color(0xFFF4F7FB)
    val FrostSoft = Color(0xFFB8C7E0)
    val BlueRule = Color(0xFF5B8DEF)
    val BlueRuleSoft = Color(0xFF2C436B)
    val Sky = Color(0xFF4DA3FF)
    val SkyInk = Color(0xFF091322)
    val GoldBright = Color(0xFFF5C451)
    val Coral = Color(0xFFFF6B6B)
    val Amber = Color(0xFFFF9F43)
    val Mint = Color(0xFF5CE096)
    val MintContainer = Color(0xFF133827)
    val CoralContainer = Color(0xFF3E1920)
}

/** Extra semantic colours not covered by Material: success, the 3 warning levels, poster ink/shadow and the dot canvas. */
@Immutable
data class BcsColors(
    val success: Color,
    val successContainer: Color,
    val amber: Color,
    val orange: Color,
    val red: Color,
    /** Hard offset shadow behind poster cards / primary buttons. */
    val shadow: Color,
    /** Solid card border. */
    val ink: Color,
    /** Halftone dots on the background canvas. */
    val dots: Color,
    val highlight: Color,
    // kept for older call sites
    val stitch: Color = ink,
    val ornament: Color = shadow,
    val ornamentAccent: Color = amber,
)

private val LightBcs = BcsColors(
    success = Palette.Green, successContainer = Palette.GreenContainer, amber = Palette.Gold, orange = Palette.BurntOrange,
    red = Palette.Red, shadow = Palette.Ink, ink = Palette.Ink, dots = Palette.Ink.copy(alpha = 0.045f), highlight = Palette.Highlight,
    ornament = Palette.Crimson, ornamentAccent = Palette.Gold,
)

private val DarkBcs = BcsColors(
    success = Palette.Mint, successContainer = Palette.MintContainer, amber = Palette.GoldBright, orange = Palette.Amber,
    red = Palette.Coral, shadow = Palette.BlueRule.copy(alpha = 0.55f), ink = Palette.BlueRule, dots = Palette.Frost.copy(alpha = 0.05f),
    highlight = Palette.MidHigh, ornament = Palette.Sky, ornamentAccent = Palette.GoldBright,
)

val LocalBcsColors = staticCompositionLocalOf { LightBcs }

private val LightScheme = lightColorScheme(
    primary = Palette.Crimson,
    onPrimary = Palette.PaperLow,
    primaryContainer = Palette.Gold,
    onPrimaryContainer = Palette.Ink,
    secondary = Palette.Navy,
    onSecondary = Palette.PaperLow,
    secondaryContainer = Color(0xFFD5E2EC),
    onSecondaryContainer = Palette.Ink,
    tertiary = Palette.BurntOrange,
    onTertiary = Palette.PaperLow,
    tertiaryContainer = Color(0xFFF9DCC8),
    onTertiaryContainer = Palette.Ink,
    background = Palette.Cream,
    onBackground = Palette.Ink,
    surface = Palette.Cream,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.Paper,
    onSurfaceVariant = Palette.InkSoft,
    surfaceContainerLowest = Palette.PaperLow,
    surfaceContainerLow = Palette.PaperLow,
    surfaceContainer = Palette.Paper,
    surfaceContainerHigh = Palette.Highlight,
    surfaceContainerHighest = Palette.Paper,
    outline = Palette.Ink,
    outlineVariant = Palette.Rule,
    error = Palette.Red,
    errorContainer = Palette.RedContainer,
    onErrorContainer = Palette.Red,
)

private val DarkScheme = darkColorScheme(
    primary = Palette.Sky,
    onPrimary = Palette.SkyInk,
    primaryContainer = Palette.GoldBright,
    onPrimaryContainer = Palette.Midnight,
    secondary = Palette.Coral,
    onSecondary = Palette.Midnight,
    secondaryContainer = Palette.CoralContainer,
    onSecondaryContainer = Palette.Frost,
    tertiary = Palette.Amber,
    onTertiary = Palette.Midnight,
    tertiaryContainer = Color(0xFF3D2A12),
    onTertiaryContainer = Palette.Frost,
    background = Palette.Midnight,
    onBackground = Palette.Frost,
    surface = Palette.Midnight,
    onSurface = Palette.Frost,
    surfaceVariant = Palette.Mid,
    onSurfaceVariant = Palette.FrostSoft,
    surfaceContainerLowest = Palette.MidLow,
    surfaceContainerLow = Palette.MidLow,
    surfaceContainer = Palette.Mid,
    surfaceContainerHigh = Palette.MidHigh,
    surfaceContainerHighest = Palette.MidHigh,
    outline = Palette.BlueRule,
    outlineVariant = Palette.BlueRuleSoft,
    error = Palette.Coral,
    errorContainer = Palette.CoralContainer,
    onErrorContainer = Palette.Coral,
)

// ---- Type: Hind Siliguri everywhere (clean Latin sans + Bangla that never clips); bold display titles ----
val TiroBangla = FontFamily(Font(R.font.tiro_bangla_regular, FontWeight.Normal))
val HindSiliguri = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold),
)

// includeFontPadding + untrimmed line height: Hind Siliguri's ১ and conjuncts reach above the ascent and were clipped.
private val Untrimmed = androidx.compose.ui.text.style.LineHeightStyle(
    androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
)
private val Padded = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true)
private fun heading(size: Int, line: Int) =
    TextStyle(fontFamily = HindSiliguri, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (line + 4).sp, platformStyle = Padded,
        lineHeightStyle = Untrimmed, letterSpacing = (-0.2).sp)
private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = HindSiliguri, fontSize = size.sp, lineHeight = (line + 3).sp, fontWeight = weight, platformStyle = Padded, lineHeightStyle = Untrimmed)

val BcsTypography = Typography(
    displayLarge = heading(48, 60),
    displayMedium = heading(40, 52),
    displaySmall = heading(34, 44),
    headlineLarge = heading(30, 40),
    headlineMedium = heading(26, 36),
    headlineSmall = heading(23, 32),
    titleLarge = heading(21, 30),
    titleMedium = body(17, 26, FontWeight.SemiBold),
    titleSmall = body(15, 22, FontWeight.SemiBold),
    bodyLarge = body(17, 27),
    bodyMedium = body(15, 23),
    bodySmall = body(13, 19),
    labelLarge = body(15, 21, FontWeight.Medium),
    labelMedium = body(13, 18, FontWeight.Medium),
    labelSmall = body(12, 16, FontWeight.Medium),
)

@Composable
fun BcsTheme(themeSetting: String = "system", content: @Composable () -> Unit) {
    // "light" = Poster Riso, "dark" = Dark Blue
    val dark = when (themeSetting) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(LocalBcsColors provides if (dark) DarkBcs else LightBcs) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = BcsTypography,
            content = content,
        )
    }
}

object BcsTheme {
    val colors: BcsColors @Composable get() = LocalBcsColors.current
}

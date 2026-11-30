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

// ---- Palette (Section 7) ----
object Palette {
    val Khadi = Color(0xFFF7F2E8)
    val KhadiDeep = Color(0xFFEFE7D6)
    val Ink = Color(0xFF2B2118)
    val Neel = Color(0xFF2E3F7F)
    val Terracotta = Color(0xFFB5532F)
    val Mustard = Color(0xFFD9A33A)
    val Leaf = Color(0xFF3F7D4E)

    // Dark: deep indigo-charcoal
    val Night = Color(0xFF161A2B)
    val NightSurface = Color(0xFF1F2438)
    val NightHigh = Color(0xFF2A3049)
    val NightInk = Color(0xFFEDE6D6)
    val NeelLight = Color(0xFFA9B6F2)
    val TerracottaLight = Color(0xFFE59573)
    val MustardLight = Color(0xFFEBC56E)
    val LeafLight = Color(0xFF8BC79A)
}

/** Extra semantic colours not covered by Material: success and the 3 বকেয়া warning levels. */
@Immutable
data class BcsColors(
    val success: Color,
    val amber: Color,
    val orange: Color,
    val red: Color,
    val stitch: Color,
    val ornament: Color,
    val ornamentAccent: Color,
)

private val LightBcs = BcsColors(
    success = Palette.Leaf,
    amber = Palette.Mustard,
    orange = Color(0xFFD9752B),
    red = Color(0xFFB3261E),
    stitch = Palette.Terracotta.copy(alpha = 0.45f),
    ornament = Palette.Terracotta,
    ornamentAccent = Palette.Mustard,
)

private val DarkBcs = BcsColors(
    success = Palette.LeafLight,
    amber = Palette.MustardLight,
    orange = Color(0xFFF0A066),
    red = Color(0xFFF2B8B5),
    stitch = Palette.TerracottaLight.copy(alpha = 0.45f),
    ornament = Palette.TerracottaLight,
    ornamentAccent = Palette.MustardLight,
)

val LocalBcsColors = staticCompositionLocalOf { LightBcs }

private val LightScheme = lightColorScheme(
    primary = Palette.Neel,
    onPrimary = Palette.Khadi,
    primaryContainer = Color(0xFFDCE1F6),
    onPrimaryContainer = Color(0xFF16214A),
    secondary = Palette.Terracotta,
    onSecondary = Palette.Khadi,
    secondaryContainer = Color(0xFFF6DED3),
    onSecondaryContainer = Color(0xFF4A1E0E),
    tertiary = Palette.Mustard,
    onTertiary = Palette.Ink,
    tertiaryContainer = Color(0xFFF6E6BF),
    onTertiaryContainer = Color(0xFF3F2E05),
    background = Palette.Khadi,
    onBackground = Palette.Ink,
    surface = Palette.Khadi,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.KhadiDeep,
    onSurfaceVariant = Color(0xFF5C5044),
    surfaceContainerLowest = Color(0xFFFFFCF6),
    surfaceContainerLow = Color(0xFFFBF6EC),
    surfaceContainer = Color(0xFFF3EDE1),
    surfaceContainerHigh = Color(0xFFEEE7D9),
    surfaceContainerHighest = Color(0xFFE8E0D0),
    outline = Color(0xFF8C7F70),
    outlineVariant = Color(0xFFD8CDBB),
    error = Color(0xFFB3261E),
)

private val DarkScheme = darkColorScheme(
    primary = Palette.NeelLight,
    onPrimary = Color(0xFF14204A),
    primaryContainer = Color(0xFF34457F),
    onPrimaryContainer = Color(0xFFDCE1F6),
    secondary = Palette.TerracottaLight,
    onSecondary = Color(0xFF4A1E0E),
    secondaryContainer = Color(0xFF6B3320),
    onSecondaryContainer = Color(0xFFF6DED3),
    tertiary = Palette.MustardLight,
    onTertiary = Color(0xFF3F2E05),
    tertiaryContainer = Color(0xFF5C4512),
    onTertiaryContainer = Color(0xFFF6E6BF),
    background = Palette.Night,
    onBackground = Palette.NightInk,
    surface = Palette.Night,
    onSurface = Palette.NightInk,
    surfaceVariant = Palette.NightHigh,
    onSurfaceVariant = Color(0xFFC9C0B0),
    surfaceContainerLowest = Color(0xFF111423),
    surfaceContainerLow = Color(0xFF1A1E31),
    surfaceContainer = Palette.NightSurface,
    surfaceContainerHigh = Color(0xFF252A40),
    surfaceContainerHighest = Palette.NightHigh,
    outline = Color(0xFF948A7C),
    outlineVariant = Color(0xFF45495E),
    error = Color(0xFFF2B8B5),
)

// ---- Type: Tiro Bangla headings, Hind Siliguri body (bundled, offline) ----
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
    TextStyle(fontFamily = TiroBangla, fontSize = size.sp, lineHeight = (line + 4).sp, platformStyle = Padded, lineHeightStyle = Untrimmed)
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

package com.ajit.odishabookslibrary.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ReaderColors(
    val border: Color,
    val primaryTint: Color,
    val primaryBorder: Color,
    val actionAccent: Color,
    val actionTint: Color,
    val offlineGreen: Color,
    val offlineTint: Color,
    val pdfCrimson: Color,
    val pdfTint: Color,
    val textMuted: Color
)

private val LightReaderColors = ReaderColors(
    border = StoneBorder,
    primaryTint = IndigoSlateTint,
    primaryBorder = IndigoSlateBorder,
    actionAccent = TerracottaAccent,
    actionTint = TerracottaTint,
    offlineGreen = ForestOffline,
    offlineTint = ForestOfflineTint,
    pdfCrimson = CrimsonPdf,
    pdfTint = CrimsonPdfTint,
    textMuted = InkMuted
)

private val DarkReaderColors = ReaderColors(
    border = CharcoalBorder,
    primaryTint = SkySlateDarkTint,
    primaryBorder = SkySlateDarkBorder,
    actionAccent = AmberDarkAccent,
    actionTint = AmberDarkTint,
    offlineGreen = ForestDarkOffline,
    offlineTint = ForestDarkTint,
    pdfCrimson = CrimsonDarkPdf,
    pdfTint = CrimsonDarkTint,
    textMuted = DarkMutedText
)

val LocalReaderColors = staticCompositionLocalOf { LightReaderColors }

private val LightColorScheme = lightColorScheme(
    primary = IndigoSlatePrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoSlateTint,
    onPrimaryContainer = IndigoSlatePrimary,
    secondary = TerracottaAccent,
    onSecondary = Color.White,
    secondaryContainer = TerracottaTint,
    onSecondaryContainer = TerracottaAccent,
    tertiary = ForestOffline,
    onTertiary = Color.White,
    background = ParchmentCanvas,
    onBackground = InkPrimary,
    surface = CrispWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = InkSecondary,
    outline = StoneBorder,
    outlineVariant = StoneBorder,
    error = CrimsonPdf,
    onError = Color.White,
    errorContainer = CrimsonPdfTint,
    onErrorContainer = CrimsonPdf
)

private val DarkColorScheme = darkColorScheme(
    primary = SkySlateDarkPrimary,
    onPrimary = Color(0xFF0A2233),
    primaryContainer = SkySlateDarkTint,
    onPrimaryContainer = SkySlateDarkPrimary,
    secondary = AmberDarkAccent,
    onSecondary = Color(0xFF2B1B04),
    secondaryContainer = AmberDarkTint,
    onSecondaryContainer = AmberDarkAccent,
    tertiary = ForestDarkOffline,
    onTertiary = Color(0xFF062814),
    background = CharcoalCanvas,
    onBackground = OffWhiteText,
    surface = CharcoalSurface,
    onSurface = OffWhiteText,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = DarkSecondaryText,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorder,
    error = CrimsonDarkPdf,
    onError = Color(0xFF3E0A0E),
    errorContainer = CrimsonDarkTint,
    onErrorContainer = CrimsonDarkPdf
)

val ReaderShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun OdishaReaderTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val readerColors = if (darkTheme) DarkReaderColors else LightReaderColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalReaderColors provides readerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ReaderTypography,
            shapes = ReaderShapes,
            content = content
        )
    }
}

object ReaderTheme {
    val colors: ReaderColors
        @Composable
        get() = LocalReaderColors.current
}

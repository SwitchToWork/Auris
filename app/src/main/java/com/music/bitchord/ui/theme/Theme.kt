package com.music.bitchord.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.music.bitchord.ui.pebble.PebblePalette
import com.music.bitchord.ui.pebble.ProvidePebblePal
import com.music.bitchord.ui.pebble.Sage
import com.music.bitchord.ui.pebble.SageDark
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.music.bitchord.R

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

private val DarkColors = darkColorScheme(
    primary = SageDark.accent,
    onPrimary = Color(0xFF151515),
    primaryContainer = SageDark.soft,
    onPrimaryContainer = SageDark.accentDeep,
    background = SageDark.bg,
    onBackground = SageDark.ink,
    surface = SageDark.card,
    onSurface = SageDark.ink,
    surfaceVariant = SageDark.panel,
    onSurfaceVariant = SageDark.muted,
    surfaceContainerLowest = SageDark.bg,
    surfaceContainerLow = SageDark.card,
    surfaceContainer = SageDark.card,
    surfaceContainerHigh = SageDark.card,
    surfaceContainerHighest = SageDark.panel,
    outline = SageDark.hair,
    outlineVariant = SageDark.hair,
    error = SageDark.danger,
    onError = Color.White,
)

private val LightColors = lightColorScheme(
    primary = Sage.accent,
    onPrimary = Color.White,
    primaryContainer = Sage.soft,
    onPrimaryContainer = Sage.accentDeep,
    background = Sage.bg,
    onBackground = Sage.ink,
    surface = Sage.card,
    onSurface = Sage.ink,
    surfaceVariant = Sage.panel,
    onSurfaceVariant = Sage.muted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Sage.card,
    surfaceContainer = Sage.card,
    surfaceContainerHigh = Sage.card,
    surfaceContainerHighest = Sage.panel,
    outline = Sage.hair,
    outlineVariant = Sage.hair,
    error = Sage.danger,
    onError = Color.White,
)

/**
 * SF Pro Display, the face Apple Music itself is set in. Only the weights the
 * type scale actually asks for are bundled; Compose synthesises nothing, so a
 * missing weight would silently fall back to the nearest one shipped.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

/**
 * Pebble's type scale, stated in Material's names: heavy and tight headings,
 * 15/14 body, and the largest sizes reserved for numbers.
 */
/**
 * OneGitSans — one variable font carrying every weight, so each step of the
 * scale asks for its weight by variation rather than by a separate file. The
 * weights the scale names are the ones declared, which is also what stops
 * Compose from synthesising a fake bold.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val PebbleSans = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(
            resId = R.font.onegit_sans,
            weight = FontWeight(w),
            variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                androidx.compose.ui.text.font.FontVariation.weight(w),
            ),
        )
    },
)

private val BitChordTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 34.sp, letterSpacing = (-0.9).sp, lineHeight = 38.sp),
    displayMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 30.sp, letterSpacing = (-0.7).sp, lineHeight = 34.sp),
    displaySmall = TextStyle(fontWeight = FontWeight.W700, fontSize = 26.sp, letterSpacing = (-0.5).sp, lineHeight = 30.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 28.sp, letterSpacing = (-0.6).sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp, lineHeight = 25.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 18.sp, letterSpacing = (-0.2).sp, lineHeight = 23.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 18.sp, letterSpacing = (-0.2).sp, lineHeight = 23.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = (-0.1).sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.W400, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 13.sp, letterSpacing = 0.1.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, letterSpacing = 0.2.sp, lineHeight = 16.sp),
).withFamily(PebbleSans)

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BitChordTypography,
    ) {
        // Pebble's roles on top of the Material scheme: every surface that is
        // not about a song wears the sage palette, and a page with a sleeve
        // replaces it with the sleeve's own.
        ProvidePebblePal(PebblePalette.sage(darkTheme), content)
    }
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}


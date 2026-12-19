package dev.divehub.android.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A tile's elevation and shadow colours from the approved kit (CSS box-shadow), in both schemes. The kit draws a
 * soft lift on the light background and a dark lift with a 1 px inset highlight in the dark.
 */
data class TileShadow(
    val elevation: Dp,
    val ambient: Color,
    val spot: Color,
    val insetHighlight: Color,
)

/** Every colour in the Android palette (mockup values, Q4; K0 light accent), read by the theme and the contrast test. */
internal data class DiveHubPalette(
    val accent: Color,
    val onAccent: Color,
    val data: Color,
    val info: Color,
    val infoBg: Color,
    val good: Color,
    val goodBg: Color,
    val warn: Color,
    val warnBg: Color,
    val warnBgLoud: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerBgLoud: Color,
    val onDanger: Color,
    val borderStrong: Color,
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val skeleton: Color,
    val scrim: Color,
    val disabledBg: Color,
    val disabledFg: Color,
    val press: Color,
    val focus: Color,
    val onInk: Color,
    val accentSoft: Color,
    val sunken: Color,
    val brandFlag: Color,
    val depthShallow: Color,
    val depthDeep: Color,
    val ascent1: Color,
    val ascent2: Color,
    val ascent3: Color,
    val tileShadow: TileShadow,
)

internal val LightPalette = DiveHubPalette(
    accent = Color(0xFF1B6FA8),           // --accent (K0 light accent; the mockup's #1f78b4 failed 4.5:1 on bg)
    onAccent = Color(0xFFFFFFFF),         // --on-accent
    data = Color(0xFF2A8F86),             // --data
    info = Color(0xFF3F5A70),             // --info
    infoBg = Color(0xFFEAEFF3),           // --info-bg
    good = Color(0xFF1F7A4A),             // --good
    goodBg = Color(0xFFE4F4EB),           // --good-bg
    warn = Color(0xFF8A5300),             // --warn
    warnBg = Color(0xFFFFF1D6),           // --warn-bg
    warnBgLoud = Color(0xFFFFD98A),       // --warn-bg-loud
    danger = Color(0xFFB3122B),           // --danger
    dangerBg = Color(0xFFFDEAED),         // --danger-bg
    dangerBgLoud = Color(0xFFF9C3CB),     // --danger-bg-loud
    onDanger = Color(0xFFFFFFFF),         // --on-danger
    borderStrong = Color(0xFF6E8497),     // --border-strong
    background = Color(0xFFF2F4F6),       // --bg
    card = Color(0xFFFFFFFF),             // --card
    text = Color(0xFF141A1F),             // --text
    muted = Color(0xFF5D6B76),            // --muted
    line = Color(0xFFE3E8EC),             // --line
    skeleton = Color(0xFFE3E8EC),         // --skeleton
    scrim = Color(0x800A1016),            // --scrim: rgba(10,16,22,.5)
    disabledBg = Color(0xFFE9EDF0),       // --dis-bg
    disabledFg = Color(0xFF5D6B76),       // --dis-fg
    press = Color(0x1A000000),            // --press: rgba(0,0,0,.10)
    focus = Color(0xFF1F78B4),            // --focus (kit sheet)
    onInk = Color(0xFFFFFFFF),            // --on-ink
    accentSoft = Color(0xFFE1EEF6),       // --color-accent-soft (not in the mockup; kept from the web token)
    sunken = Color(0xFFF4F7F9),           // --color-surface-sunken (not in the mockup; kept from the web token)
    brandFlag = Color(0xFFC8102E),        // --color-brand-flag: the Waypoint mark only, never a UI accent
    depthShallow = Color(0xFF8FD3E8),     // web data token: the water column's shallow end
    depthDeep = Color(0xFF0F5E8C),        // web data token: the water column's deep end
    ascent1 = Color(0xFF9A7400),          // web data token: ascent 4-9 m/min
    ascent2 = Color(0xFFC2570C),          // web data token: ascent 9-18 m/min
    ascent3 = Color(0xFF8A2F0A),          // web data token: ascent above 18 m/min
    tileShadow = TileShadow(
        elevation = 8.dp,
        ambient = Color(0x0F101828),      // rgba(16,24,40,.06)
        spot = Color(0x12101828),         // rgba(16,24,40,.07)
        insetHighlight = Color.Transparent,
    ),
)

internal val DarkPalette = DiveHubPalette(
    accent = Color(0xFF5EAEE0),           // --accent
    onAccent = Color(0xFF08141D),         // --on-accent
    data = Color(0xFF4FBDB2),             // --data
    info = Color(0xFFAEBDC9),             // --info
    infoBg = Color(0xFF252F38),           // --info-bg
    good = Color(0xFF5FC58A),             // --good
    goodBg = Color(0xFF14301F),           // --good-bg
    warn = Color(0xFFF2B44A),             // --warn
    warnBg = Color(0xFF3A2B10),           // --warn-bg
    warnBgLoud = Color(0xFF5E4207),       // --warn-bg-loud
    danger = Color(0xFFFF8A97),           // --danger
    dangerBg = Color(0xFF3D151C),         // --danger-bg
    dangerBgLoud = Color(0xFF661A26),     // --danger-bg-loud
    onDanger = Color(0xFF3D151C),         // --on-danger
    borderStrong = Color(0xFF7D8E9C),     // --border-strong
    background = Color(0xFF12171B),       // --bg
    card = Color(0xFF1B2229),             // --card
    text = Color(0xFFEAEFF2),             // --text
    muted = Color(0xFF9AA8B3),            // --muted
    line = Color(0xFF2A333B),             // --line
    skeleton = Color(0xFF2C363F),         // --skeleton
    scrim = Color(0x99000000),            // --scrim: rgba(0,0,0,.6)
    disabledBg = Color(0xFF242C33),       // --dis-bg
    disabledFg = Color(0xFF9AA8B3),       // --dis-fg
    press = Color(0x1FFFFFFF),            // --press: rgba(255,255,255,.12)
    focus = Color(0xFF5EAEE0),            // --focus (kit sheet)
    onInk = Color(0xFF12171B),            // --on-ink
    accentSoft = Color(0xFF14303F),       // --color-accent-soft (not in the mockup; kept from the web token)
    sunken = Color(0xFF1A1E22),           // --color-surface-sunken (not in the mockup; kept from the web token)
    brandFlag = Color(0xFFC8102E),        // --color-brand-flag: the Waypoint mark only, never a UI accent
    depthShallow = Color(0xFF62B6E6),     // web data token: the water column's shallow end
    depthDeep = Color(0xFF1B4867),        // web data token: the water column's deep end
    ascent1 = Color(0xFFE6C04A),          // web data token: ascent 4-9 m/min
    ascent2 = Color(0xFFF29A4A),          // web data token: ascent 9-18 m/min
    ascent3 = Color(0xFFFFB9A3),          // web data token: ascent above 18 m/min
    tileShadow = TileShadow(
        elevation = 10.dp,
        ambient = Color.Transparent,
        spot = Color(0x66000000),         // rgba(0,0,0,.4)
        insetHighlight = Color(0x0AFFFFFF), // rgba(255,255,255,.04)
    ),
)

private fun paletteFor(dark: Boolean): DiveHubPalette = if (dark) DarkPalette else LightPalette

// The approved kit palette (ADR 0064; Q4 values, K0 light accent).
private val LightColors = lightColorScheme(
    primary = LightPalette.accent,
    onPrimary = LightPalette.onAccent,
    primaryContainer = LightPalette.accentSoft,
    secondaryContainer = LightPalette.accentSoft,
    tertiary = LightPalette.brandFlag,
    onSecondaryContainer = LightPalette.text,
    onPrimaryContainer = LightPalette.text,
    background = LightPalette.background,
    onBackground = LightPalette.text,
    surface = LightPalette.card,
    onSurface = LightPalette.text,
    surfaceVariant = LightPalette.sunken,
    onSurfaceVariant = LightPalette.muted,
    outline = LightPalette.borderStrong,
    error = LightPalette.danger,
    onError = LightPalette.onDanger,
    errorContainer = LightPalette.dangerBg,
    onErrorContainer = LightPalette.danger,
)

private val DarkColors = darkColorScheme(
    primary = DarkPalette.accent,
    onPrimary = DarkPalette.onAccent,
    primaryContainer = DarkPalette.accentSoft,
    secondaryContainer = DarkPalette.accentSoft,
    tertiary = DarkPalette.brandFlag,
    onSecondaryContainer = DarkPalette.text,
    onPrimaryContainer = DarkPalette.text,
    background = DarkPalette.background,
    onBackground = DarkPalette.text,
    surface = DarkPalette.card,
    onSurface = DarkPalette.text,
    surfaceVariant = DarkPalette.sunken,
    onSurfaceVariant = DarkPalette.muted,
    outline = DarkPalette.borderStrong,
    error = DarkPalette.danger,
    onError = DarkPalette.onDanger,
    errorContainer = DarkPalette.dangerBg,
    onErrorContainer = DarkPalette.danger,
)

@Composable
fun DiveHubTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DiveHubTypography,
        content = content,
    )
}

/** The design system's success colour (kelp); Material 3 has no success slot, so it follows the background's scheme. */
@Composable
internal fun successColor(): Color = scheme().good

@Composable
private fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
private fun scheme(): DiveHubPalette = paletteFor(isDarkScheme())

/**
 * Semantic colours Material 3 has no role for. They follow the scheme the theme is painting, so a component reads the
 * same name in light and dark. The depth and ascent values are the web's data tokens, not new colours.
 */
object DiveHubColors {
    /** The decorative hairline (1 dp of `line`), never a control boundary. */
    val border: Color
        @Composable get() = scheme().line

    /** The ink primary button: text-ink in the light, its inverse in the dark. */
    val ink: Color
        @Composable get() = scheme().text

    /** The text on the ink button. */
    val onInk: Color
        @Composable get() = scheme().onInk

    /** The success-soft tone: one of the three avatar tones, and a success badge's tint. */
    val successSoft: Color
        @Composable get() = scheme().goodBg

    /** The profile line's single data tone, never the accent. */
    val data: Color
        @Composable get() = scheme().data

    /** The info notice and icon tone. */
    val info: Color
        @Composable get() = scheme().info

    val infoBg: Color
        @Composable get() = scheme().infoBg

    /** The good (success) notice and icon tone. */
    val good: Color
        @Composable get() = scheme().good

    val goodBg: Color
        @Composable get() = scheme().goodBg

    /** The warning notice, icon and limit-line tone. */
    val warn: Color
        @Composable get() = scheme().warn

    val warnBg: Color
        @Composable get() = scheme().warnBg

    /** The loud warning element's fill (the one loud element on a tile). */
    val warnBgLoud: Color
        @Composable get() = scheme().warnBgLoud

    /** The danger notice, icon and form-error tone. */
    val danger: Color
        @Composable get() = scheme().danger

    val dangerBg: Color
        @Composable get() = scheme().dangerBg

    /** The loud danger element's fill. */
    val dangerBgLoud: Color
        @Composable get() = scheme().dangerBgLoud

    /** The focus ring on every scheme. */
    val focus: Color
        @Composable get() = scheme().focus

    /** Disabled content: `disabledFg` on `disabledBg`, at 4.5:1 plus a stated reason (Q7). */
    val disabledBg: Color
        @Composable get() = scheme().disabledBg

    val disabledFg: Color
        @Composable get() = scheme().disabledFg

    /** The pressed-state overlay. */
    val press: Color
        @Composable get() = scheme().press

    /** Skeleton bars while a screen loads. */
    val skeleton: Color
        @Composable get() = scheme().skeleton

    /** Scrims behind dialogs and bottom sheets. */
    val scrim: Color
        @Composable get() = scheme().scrim

    /** The tile's soft shadow token (elevation and colours). */
    val tileShadow: TileShadow
        @Composable get() = scheme().tileShadow

    /** The water column's shallow end in the profile sketch. */
    val depthShallow: Color
        @Composable get() = scheme().depthShallow

    /** The water column's deep end in the profile sketch. */
    val depthDeep: Color
        @Composable get() = scheme().depthDeep

    /** Ascent by speed, slowest band first; faster is also drawn thicker. */
    val ascent1: Color
        @Composable get() = scheme().ascent1

    val ascent2: Color
        @Composable get() = scheme().ascent2

    val ascent3: Color
        @Composable get() = scheme().ascent3
}

/**
 * The camera chrome's tones are scheme-independent on purpose: they sit over the preview, not over the app's surface.
 * Naming them here keeps the white guide and its dark under-stroke together, and out of the screens.
 */
internal object CameraChrome {
    val Scene = Color.Black
    val Ink = Color.White
    val HintScrim = Color.Black.copy(alpha = 0.55f)
    val CloseScrim = Color.Black.copy(alpha = 0.5f)
    val Guide = Color.White
    val GuideUnder = Color.Black.copy(alpha = 0.65f)
}

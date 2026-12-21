package dev.divehub.android.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.divehub.android.R

/** The one UI typeface token: every type role in [DiveHubText] references it, and no screen names a family. */
val DiveHubFont = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
)

/** The separate figure role (option C): tabular figures for the profile table and the scrub readout only. */
val DiveHubFigures = FontFamily(
    Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
)

/** The design system's type scale: [DiveHubFont] at 400, 500 and 600, from the web's six sizes plus the meta pair. */
object DiveHubText {
    private val largeHeadingTracking = (-0.01f).em

    private fun style(
        size: Int,
        lineHeight: Int,
        weight: FontWeight,
        letterSpacing: TextUnit = TextUnit.Unspecified,
        family: FontFamily = DiveHubFont,
    ): TextStyle = TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = weight,
        letterSpacing = letterSpacing,
    )

    /** A Dive's headline facts, a screen's one big number. */
    val hero = style(32, 40, FontWeight.SemiBold, largeHeadingTracking)

    /** A screen title where there is no top app bar; an empty-state title. */
    val title = style(28, 36, FontWeight.SemiBold, largeHeadingTracking)

    /** A section heading. */
    val section = style(20, 28, FontWeight.SemiBold, largeHeadingTracking)

    /** A top app bar title (kit row 3, approved frames): 20 sp / 500, no tracking. */
    val topBarTitle = style(20, 24, FontWeight.Medium)

    /** Body, inputs, fact values. */
    val body = style(16, 24, FontWeight.Normal)

    /** A row title, an emphasised value. */
    val bodyStrong = style(16, 24, FontWeight.Medium)

    /** Buttons, field labels, chips. */
    val label = style(14, 20, FontWeight.Medium)

    /** The summary card's figure label (Q5): uppercase and letter-spaced, 12 sp; summary card only. */
    val labelCaps = style(12, 16, FontWeight.Normal, 0.06f.em)

    /** Counts, badges, a short state. */
    val metaStrong = style(12, 16, FontWeight.Medium)

    /** Dates, supporting text, secondary detail. */
    val meta = style(12, 16, FontWeight.Normal)

    /** Profile-table cells in the figure role ([DiveHubFigures]); used only by the profile table. */
    val figure = style(12, 16, FontWeight.Normal, family = DiveHubFigures)

    /** Scrub-readout values in the figure role ([DiveHubFigures]); used only by the scrub readout. */
    val figureStrong = style(16, 24, FontWeight.Medium, family = DiveHubFigures)
}

/** Every Material slot is set from the semantic scale, so no slot falls back to a Material default. */
val DiveHubTypography = Typography(
    displayLarge = DiveHubText.hero,
    displayMedium = DiveHubText.hero,
    displaySmall = DiveHubText.hero,
    headlineLarge = DiveHubText.title,
    headlineMedium = DiveHubText.title,
    headlineSmall = DiveHubText.section,
    titleLarge = DiveHubText.section,
    titleMedium = DiveHubText.bodyStrong,
    titleSmall = DiveHubText.bodyStrong,
    bodyLarge = DiveHubText.body,
    bodyMedium = DiveHubText.body,
    bodySmall = DiveHubText.meta,
    labelLarge = DiveHubText.label,
    labelMedium = DiveHubText.metaStrong,
    labelSmall = DiveHubText.meta,
)

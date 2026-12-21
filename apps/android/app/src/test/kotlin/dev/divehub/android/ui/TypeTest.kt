package dev.divehub.android.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** The type token rule (FAH-752, option C): one UI token, a separate figure role, and the summary-card label role. */
class TypeTest {
    @Test
    fun `every non-figure type role uses the one UI face token`() {
        val roles = mapOf(
            "hero" to DiveHubText.hero,
            "title" to DiveHubText.title,
            "section" to DiveHubText.section,
            "topBarTitle" to DiveHubText.topBarTitle,
            "body" to DiveHubText.body,
            "bodyStrong" to DiveHubText.bodyStrong,
            "label" to DiveHubText.label,
            "labelCaps" to DiveHubText.labelCaps,
            "metaStrong" to DiveHubText.metaStrong,
            "meta" to DiveHubText.meta,
        )
        roles.forEach { (name, style) ->
            assertSame("$name uses the UI face token", DiveHubFont, style.fontFamily)
        }
    }

    @Test
    fun `the figure styles use the separate figure role`() {
        assertSame(DiveHubFigures, DiveHubText.figure.fontFamily)
        assertSame(DiveHubFigures, DiveHubText.figureStrong.fontFamily)
    }

    @Test
    fun `the summary label role is 12 sp, letter-spaced and regular`() {
        val label = DiveHubText.labelCaps
        assertEquals(12.sp, label.fontSize)
        assertEquals(0.06.em, label.letterSpacing)
        assertEquals(FontWeight.Normal, label.fontWeight)
    }
}

package dev.divehub.android.ui

import androidx.compose.ui.text.VerbatimTtsAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenTextTest {
    @Test
    fun `ppO2 keeps its subscript on screen and gives TalkBack a plain reading`() {
        val spoken = spokenPpo2("Working ppO₂ and contingency ppO₂")

        assertEquals("Working ppO₂ and contingency ppO₂", spoken.text)
        val annotations = spoken.getTtsAnnotations(0, spoken.length)
        assertEquals(2, annotations.size)
        annotations.forEach { range ->
            assertEquals(VerbatimTtsAnnotation("ppO2"), range.item)
            assertEquals("ppO₂", spoken.text.substring(range.start, range.end))
        }
    }

    @Test
    fun `other text is unchanged`() {
        val plain = spokenPpo2("No gas formula here.")
        assertEquals("No gas formula here.", plain.text)
        assertTrue(plain.getTtsAnnotations(0, plain.length).isEmpty())
    }

    @Test
    fun `a plain TalkBack name reads ppO2 without the subscript`() {
        assertEquals("Working ppO2 bar", spokenPpo2Plain("Working ppO₂ bar"))
    }
}

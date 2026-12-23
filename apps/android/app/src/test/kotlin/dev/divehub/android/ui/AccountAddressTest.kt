package dev.divehub.android.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Break opportunities in the account-menu address lines (FAH-877): at `@`, `.` and `-`, never mid-word. */
class AccountAddressTest {
    private val zwsp = '\u200B'

    @Test
    fun `an e-mail offers breaks after at, dot and hyphen`() {
        assertEquals(
            "mira.${zwsp}tester-${zwsp}hartmann@${zwsp}tauchclub-${zwsp}rotes-${zwsp}meer.${zwsp}example.${zwsp}org",
            breakableAddress("mira.tester-hartmann@tauchclub-rotes-meer.example.org"),
        )
    }

    @Test
    fun `an over-long local part gets no break inside it`() {
        assertEquals(
            "averyveryverylonglocalpartwithoutbreaks@${zwsp}example.${zwsp}org",
            breakableAddress("averyveryverylonglocalpartwithoutbreaks@example.org"),
        )
    }

    @Test
    fun `a host name offers breaks at hyphens and dots but not after a trailing one`() {
        assertEquals(
            "https://dive-${zwsp}hub.${zwsp}example.${zwsp}org",
            breakableAddress("https://dive-hub.example.org"),
        )
    }

    @Test
    fun `plain text is unchanged`() {
        assertEquals("Mira Tester", breakableAddress("Mira Tester"))
    }
}

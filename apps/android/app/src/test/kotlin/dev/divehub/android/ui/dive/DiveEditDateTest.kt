package dev.divehub.android.ui.dive

import android.content.Context
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DiveEditDateTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `date text keeps january and day one`() {
        val local = LocalDateTime(2026, 1, 1, 8, 5)

        assertEquals("1 Jan 2026", dateText(local, context))
        assertEquals("08:05", timeText(local, context))
    }

    @Test
    fun `date text keeps december and day thirty-one`() {
        val local = LocalDateTime(2026, 12, 31, 23, 59)

        assertEquals("31 Dec 2026", dateText(local, context))
        assertEquals("23:59", timeText(local, context))
    }

    @Test
    fun `date headline reads both ends of the year`() {
        val jan1 = epochMillis(2026, 1, 1, 0, 0)
        val dec31 = epochMillis(2026, 12, 31, 0, 0)

        assertEquals("Thu, 1 Jan 2026", dateHeadline(jan1, context))
        assertEquals("Thu, 31 Dec 2026", dateHeadline(dec31, context))
    }

    @Test
    fun `picked date keeps month and day with the time already set`() {
        val jan1 = epochMillis(2026, 1, 1, 0, 0)
        val dec31 = epochMillis(2026, 12, 31, 0, 0)

        assertEquals(
            LocalDateTime(2026, 1, 1, 8, 5),
            pickedDate(jan1, LocalDateTime(2026, 4, 2, 8, 5)),
        )
        assertEquals(
            LocalDateTime(2026, 12, 31, 23, 59),
            pickedDate(dec31, LocalDateTime(2026, 4, 2, 23, 59)),
        )
    }

    @Test
    fun `time edit keeps month and day at both ends of the year`() {
        assertEquals(
            LocalDateTime(2026, 1, 1, 23, 59),
            localWithTime(LocalDateTime(2026, 1, 1, 8, 5), 23, 59),
        )
        assertEquals(
            LocalDateTime(2026, 12, 31, 0, 0),
            localWithTime(LocalDateTime(2026, 12, 31, 8, 5), 0, 0),
        )
    }

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        java.time.LocalDateTime.of(year, month, day, hour, minute)
            .toInstant(java.time.ZoneOffset.UTC)
            .toEpochMilli()
}

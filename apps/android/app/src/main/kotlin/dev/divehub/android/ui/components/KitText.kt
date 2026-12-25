package dev.divehub.android.ui.components

import android.content.Context
import dev.divehub.android.R
import dev.divehub.android.ui.Formats
import dev.divehub.shared.logbook.durationMinutes
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Figure and date text for the kit's rows and summary card, over the units every page says the same way ([Formats]). */
internal object KitText {
    /** A depth split for a figure: the number and its unit, as the summary card draws them. */
    fun depthFigure(context: Context, metres: Double, locale: Locale, imperial: Boolean): Pair<String, String> {
        val text = Formats.depth(context, metres, locale, imperial)
        val split = text.lastIndexOfAny(charArrayOf(' ', '\u00A0'))
        return if (split <= 0) text to "" else text.substring(0, split) to text.substring(split + 1)
    }

    /** The total time under water as a figure: minutes under an hour, hours above it. */
    fun waterFigure(context: Context, seconds: Double, locale: Locale): Pair<String, String> {
        val minutes = durationMinutes(seconds)
        if (minutes < 60) {
            return Formats.number(locale, minutes.toInt()) to context.getString(R.string.logbook_unit_minutes)
        }
        val hours = minutes / 60
        val rest = minutes % 60
        val value = if (rest == 0L) {
            Formats.number(locale, hours.toInt())
        } else {
            Formats.decimal(locale, hours + rest / 60.0, 1)
        }
        return value to context.getString(R.string.logbook_unit_hours)
    }

    /** The last Dive's short day and month, as the summary card's fourth figure ("12 Dec"). */
    fun lastDive(context: Context, iso: String?, locale: Locale): String {
        val instant = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return "–"
        val pattern = context.getString(R.string.logbook_last_dive_pattern)
        return instant.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    /**
     * A row's day and local time, "Thu 2 Apr, 09:00". An offset of null uses the device's zone, except where the time
     * was logged without a zone (`unknown`): then it is the wall-clock time as stored (ADR 0030).
     */
    fun diveDay(context: Context, iso: String, utcOffsetSeconds: Int?, utcOffsetSource: String, locale: Locale): String {
        val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return iso
        val local = when {
            utcOffsetSeconds != null -> instant.atOffset(ZoneOffset.ofTotalSeconds(utcOffsetSeconds)).toLocalDateTime()
            utcOffsetSource == "unknown" -> instant.atOffset(ZoneOffset.UTC).toLocalDateTime()
            else -> instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
        }
        return local.format(DateTimeFormatter.ofPattern(context.getString(R.string.logbook_day_pattern), locale))
    }
}

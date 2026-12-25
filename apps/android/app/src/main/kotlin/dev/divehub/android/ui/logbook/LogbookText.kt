package dev.divehub.android.ui.logbook

import android.content.Context
import dev.divehub.android.R
import dev.divehub.shared.logbook.LogbookFilter
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The logbook's own date and filter text. */
internal object LogbookText {
    /** "April 2026" for a local month "2026-04". */
    fun month(context: Context, month: String, locale: Locale): String =
        YearMonth.parse(month).atDay(1).format(DateTimeFormatter.ofPattern(context.getString(R.string.logbook_month_pattern), locale))

    fun filterName(context: Context, filter: LogbookFilter, connected: List<String>): String = when (filter) {
        LogbookFilter.NO_RECORDING -> context.getString(R.string.logbook_only_no_recording)
        LogbookFilter.NO_SITE -> context.getString(R.string.logbook_only_no_site)
        LogbookFilter.WITH_FINDINGS -> context.getString(R.string.logbook_only_with_findings)
        LogbookFilter.NOT_AT_PROVIDER -> context.getString(
            R.string.logbook_only_not_at_provider,
            connected.ifEmpty { listOf(context.getString(R.string.provider_some_service)) }.joinToString(", "),
        )
        LogbookFilter.CHANGED_SINCE_SENT -> context.getString(R.string.logbook_only_changed_since_sent)
    }
}

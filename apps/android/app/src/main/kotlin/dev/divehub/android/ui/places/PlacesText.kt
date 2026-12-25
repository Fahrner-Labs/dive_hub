package dev.divehub.android.ui.places

import dev.divehub.shared.store.SitePlace
import java.util.Locale

/** A site's or centre's place line: the localized country name and the water body, when the store carries them. */
internal fun placeText(place: SitePlace?, locale: Locale): String? =
    listOfNotNull(countryName(place?.country, locale), place?.waterBody)
        .joinToString(" · ")
        .ifEmpty { null }

private fun countryName(code: String?, locale: Locale): String? {
    val value = code?.takeIf { it.isNotBlank() } ?: return null
    if (value.length != 2) return value
    val display = runCatching {
        Locale.Builder().setRegion(value.uppercase(Locale.ROOT)).build().getDisplayCountry(locale)
    }.getOrNull()
    return display?.takeIf { it.isNotBlank() } ?: value
}

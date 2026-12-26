package dev.divehub.android.ui.places

import dev.divehub.shared.places.PlaceAttribution
import dev.divehub.shared.places.PlaceCentre
import dev.divehub.shared.places.PlaceSite
import dev.divehub.shared.store.SitePlace

internal const val PLACES_ATTRIBUTION_TEXT = "© OpenStreetMap contributors"
internal const val PLACES_ATTRIBUTION_URL = "https://www.openstreetmap.org/copyright"

internal fun placesSites(): List<PlaceSite> = listOf(
    PlaceSite(
        id = "site-1",
        name = "Blue Hole",
        place = SitePlace("EG", "Red Sea"),
        diveCount = 31,
        attribution = PlaceAttribution(PLACES_ATTRIBUTION_TEXT, PLACES_ATTRIBUTION_URL),
    ),
    PlaceSite("site-2", "Canyon", SitePlace("EG", "Red Sea"), 24, null),
    PlaceSite("site-3", "Ras Mohammed", SitePlace("EG", "South Sinai"), 12, null),
    PlaceSite("site-4", "Thistlegorm", SitePlace("EG", "Red Sea"), 6, null),
    PlaceSite("site-5", "Shark Reef", SitePlace("EG", "Red Sea"), 9, null),
    PlaceSite("site-6", "House Reef", SitePlace("EG", "Red Sea"), 0, null),
)

internal fun placesCentres(): List<PlaceCentre> = listOf(
    PlaceCentre("centre-1", "Red Sea Divers", SitePlace("EG", "Red Sea"), 4),
    PlaceCentre("centre-2", "Blue Lagoon Dive Centre", SitePlace("EG", "South Sinai"), 2),
    PlaceCentre("centre-3", "Reef Academy", SitePlace("EG", "Red Sea"), 1),
    PlaceCentre("centre-4", "Coral Garden Divers", SitePlace("EG", "South Sinai"), 0),
)

internal fun placesState(
    segment: PlacesSegment = PlacesSegment.Sites,
    query: String = "",
    sites: List<PlaceSite> = placesSites(),
    centres: List<PlaceCentre> = placesCentres(),
) = PlacesUiState(
    loading = false,
    sites = sites,
    centres = centres,
    syncedAt = "2026-12-19T13:02:00Z",
    segment = segment,
    query = query,
)

package dev.divehub.shared.places

import dev.divehub.api.models.CentreView
import dev.divehub.api.models.SiteView
import dev.divehub.shared.store.DiveCentre
import dev.divehub.shared.store.DiveSite
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.SitePlace
import dev.divehub.shared.store.place
import kotlinx.serialization.json.Json

/** A Source's licence attribution for site data, as the API sends it (never hard-coded by the client). */
data class PlaceAttribution(
    val text: String,
    val url: String,
)

/** One Dive site as the Places list draws it: name, place, the User's dive count, and any required attribution. */
data class PlaceSite(
    val id: String,
    val name: String,
    val place: SitePlace?,
    val diveCount: Int?,
    val attribution: PlaceAttribution?,
)

/** One Dive centre as Places draws it: display name, linked-site count, and the first linked site's place. */
data class PlaceCentre(
    val id: String,
    val displayName: String,
    val place: SitePlace?,
    val siteCount: Int,
)

data class PlacesSnapshot(
    val sites: List<PlaceSite>,
    val centres: List<PlaceCentre>,
)

/** The Places read from the offline store, with each list's sync stamp and whether its sync finished. */
data class PlacesRead(
    val snapshot: PlacesSnapshot,
    val sitesSyncedAt: String?,
    val centresSyncedAt: String?,
    val sitesDone: Boolean,
    val centresDone: Boolean,
)

/**
 * The Places screen's read side over the shared read store (ADR 0075, A-20): Dive sites and Dive centres, cached in
 * the full sync and served online or offline with no API request.
 */
class StorePlaces(private val store: DiveStore) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun read(): PlacesRead {
        val sites = store.diveSites().map { it.toPlaceSite() }
        val placesById = sites.associate { it.id to it.place }
        val centres = store.diveCentres().map { it.toPlaceCentre(placesById) }
        val sitesCheckpoint = store.checkpoint(ENTITIES_SITES, PHASE_META)
        val centresCheckpoint = store.checkpoint(ENTITIES_CENTRES, PHASE_META)
        return PlacesRead(
            snapshot = PlacesSnapshot(sites = sites, centres = centres),
            sitesSyncedAt = sitesCheckpoint?.updatedAt,
            centresSyncedAt = centresCheckpoint?.updatedAt,
            sitesDone = sitesCheckpoint?.done == true,
            centresDone = centresCheckpoint?.done == true,
        )
    }

    private fun DiveSite.toPlaceSite(): PlaceSite {
        val view = decode<SiteView>(payloadJson)
        val attribution = view?.externalIds
            ?.firstNotNullOfOrNull { id ->
                id.attribution?.let { attribution ->
                    attribution.takeIf { it.text.isNotBlank() && it.url.isNotBlank() }
                }
            }
            ?.let { PlaceAttribution(text = it.text, url = it.url) }
        return PlaceSite(
            id = id,
            name = name,
            place = place(),
            diveCount = view?.diveCount,
            attribution = attribution,
        )
    }

    private fun DiveCentre.toPlaceCentre(placesById: Map<String, SitePlace?>): PlaceCentre {
        val view = decode<CentreView>(payloadJson)
        val linkedPlace = view?.sites?.firstNotNullOfOrNull { site -> placesById[site.id] }
        return PlaceCentre(
            id = id,
            displayName = displayName,
            place = linkedPlace,
            siteCount = view?.sites?.size ?: 0,
        )
    }

    private inline fun <reified T> decode(payloadJson: String): T? =
        runCatching { json.decodeFromString<T>(payloadJson) }.getOrNull()

    private companion object {
        const val ENTITIES_SITES = "dive_sites"
        const val ENTITIES_CENTRES = "dive_centres"
        const val PHASE_META = "meta"
    }
}

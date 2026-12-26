package dev.divehub.shared.places

import dev.divehub.api.models.CentreView
import dev.divehub.api.models.SiteView
import dev.divehub.shared.store.DiveCentre
import dev.divehub.shared.store.DiveSite
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.SitePlace
import dev.divehub.shared.store.SyncCheckpointNames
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

    fun read(): PlacesRead = store.transaction {
        val divesDone = checkpoint(SyncCheckpointNames.ENTITY_DIVES, SyncCheckpointNames.PHASE_META)?.done == true
        val liveCounts = if (divesDone) liveDiveCountsBySite() else emptyMap()
        val sites = diveSites().map { site ->
            site.toPlaceSite(if (divesDone) liveCounts[site.id] ?: 0 else null)
        }
        val placesById = sites.associate { it.id to it.place }
        val centres = diveCentres().map { it.toPlaceCentre(placesById) }
        val sitesCheckpoint = checkpoint(SyncCheckpointNames.ENTITY_DIVE_SITES, SyncCheckpointNames.PHASE_META)
        val centresCheckpoint = checkpoint(SyncCheckpointNames.ENTITY_DIVE_CENTRES, SyncCheckpointNames.PHASE_META)
        PlacesRead(
            snapshot = PlacesSnapshot(sites = sites, centres = centres),
            sitesSyncedAt = sitesCheckpoint?.updatedAt,
            centresSyncedAt = centresCheckpoint?.updatedAt,
            sitesDone = sitesCheckpoint?.done == true,
            centresDone = centresCheckpoint?.done == true,
        )
    }

    private fun DiveSite.toPlaceSite(liveDiveCount: Int?): PlaceSite {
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
            diveCount = liveDiveCount ?: view?.diveCount,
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
}

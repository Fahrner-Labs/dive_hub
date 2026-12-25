package dev.divehub.shared.places

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.divehub.shared.store.Dive
import dev.divehub.shared.store.DiveCentre
import dev.divehub.shared.store.DiveSite
import dev.divehub.shared.store.DiveStore
import dev.divehub.shared.store.SitePlace
import dev.divehub.shared.store.SyncCheckpoint
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StorePlacesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val store: DiveStore = DiveStore.create(driver)

    @AfterTest
    fun close() = driver.close()

    private fun site(
        id: String,
        name: String,
        country: String = "EG",
        waterBody: String = "Red Sea",
        diveCount: Int = 3,
        externalIds: String = "[]",
        deletedAt: String? = null,
    ) = DiveSite(
        id = id,
        version = 1,
        name = name,
        countryCode = country,
        deletedAt = deletedAt,
        payloadJson = """{"id":"$id","name":"$name","position":null,"country":"$country",
            "waterBody":"$waterBody","description":null,"maxDepthM":30,"waterType":"salt",
            "externalIds":$externalIds,"version":1,"diveCount":$diveCount,"inUse":true,
            "canDelete":false,"mergedInto":null}""",
    )

    private fun centre(id: String, name: String, displayName: String, siteIds: List<String>) = DiveCentre(
        id = id,
        version = 1,
        name = name,
        displayName = displayName,
        payloadJson = """{"id":"$id","name":"$name","displayName":"$displayName","externalIds":[],
            "sites":[${siteIds.joinToString(",") { """{"id":"$it","name":"Site"}""" }}],
            "verificationCode":null,"version":1,"canDelete":false}""",
    )

    @Test
    fun `reads sites and centres with place, counts, attribution and sync stamps`() {
        store.upsertDiveSite(
            site(
                id = "site-1",
                name = "Blue Hole",
                diveCount = 31,
                externalIds = """[{"source":"osm","name":"OpenStreetMap","externalId":"node/1",
                    "url":"https://www.openstreetmap.org/node/1","providesData":true,
                    "attribution":{"text":"© OpenStreetMap contributors","url":"https://www.openstreetmap.org/copyright"},
                    "offered":null,"privateTo":null}]""",
            ),
        )
        store.upsertDiveSite(site(id = "site-2", name = "Canyon", diveCount = 0))
        store.upsertDiveCentre(centre("centre-1", "Reef Divers, Dahab", "Reef Divers", listOf("site-2", "site-1")))
        store.upsertDiveCentre(centre("centre-2", "Empty Centre", "Empty Centre", emptyList()))
        store.upsertDiveCentre(centre("centre-3", "Gone, Dahab", "Gone", listOf("site-1")).copy(deletedAt = "2026-12-20T00:00:00Z"))
        store.saveCheckpoint(SyncCheckpoint("dive_sites", "meta", done = true, updatedAt = "2026-12-19T13:02:00Z"))
        store.saveCheckpoint(SyncCheckpoint("dive_centres", "meta", done = false, updatedAt = "2026-12-19T13:03:00Z"))

        val read = StorePlaces(store).read()

        val sites = read.snapshot.sites
        assertEquals(listOf("Blue Hole", "Canyon"), sites.map { it.name })
        assertEquals(SitePlace(country = "EG", waterBody = "Red Sea"), sites[0].place)
        assertEquals(31, sites[0].diveCount)
        assertEquals(PlaceAttribution("© OpenStreetMap contributors", "https://www.openstreetmap.org/copyright"), sites[0].attribution)
        assertNull(sites[1].attribution)

        val centres = read.snapshot.centres
        assertEquals(listOf("Empty Centre", "Reef Divers"), centres.map { it.displayName })
        assertEquals(0, centres[0].siteCount)
        assertNull(centres[0].place)
        assertEquals(2, centres[1].siteCount)
        assertEquals(SitePlace("EG", "Red Sea"), centres[1].place)

        assertEquals("2026-12-19T13:02:00Z", read.sitesSyncedAt)
        assertEquals(true, read.sitesDone)
        assertEquals("2026-12-19T13:03:00Z", read.centresSyncedAt)
        assertEquals(false, read.centresDone)
    }

    @Test
    fun `counts live stored dives per site once the dives phase has synced`() {
        store.upsertDiveSite(site(id = "site-1", name = "Blue Hole", diveCount = 31))
        store.upsertDiveSite(site(id = "site-2", name = "Canyon", diveCount = 5))
        store.upsertDive(Dive(id = "dive-1", diverId = "diver-1", startsAt = "2026-12-19T10:00:00Z", siteId = "site-1"))
        store.upsertDive(Dive(id = "dive-2", diverId = "diver-1", startsAt = "2026-12-19T11:00:00Z", siteId = "site-1"))
        store.upsertDive(
            Dive(
                id = "dive-3",
                diverId = "diver-1",
                startsAt = "2026-12-19T12:00:00Z",
                siteId = "site-1",
                deletedAt = "2026-12-20T00:00:00Z",
            ),
        )
        store.saveCheckpoint(SyncCheckpoint("dives", "meta", done = true, updatedAt = "2026-12-19T13:02:00Z"))

        val sites = StorePlaces(store).read().snapshot.sites

        assertEquals(2, sites.first { it.id == "site-1" }.diveCount)
        assertEquals(0, sites.first { it.id == "site-2" }.diveCount)
    }

    @Test
    fun `falls back to the row columns when a stored payload cannot be decoded`() {
        store.upsertDiveSite(DiveSite(id = "site-1", version = 1, name = "Old Reef", countryCode = "DE", payloadJson = "{}"))
        store.upsertDiveCentre(
            DiveCentre(id = "centre-1", version = 1, name = "Reef, Kiel", displayName = "Reef", payloadJson = "{}"),
        )

        val read = StorePlaces(store).read()

        assertEquals("Old Reef", read.snapshot.sites.single().name)
        assertEquals(SitePlace("DE", null), read.snapshot.sites.single().place)
        assertNull(read.snapshot.sites.single().diveCount)
        assertEquals("Reef", read.snapshot.centres.single().displayName)
        assertEquals(0, read.snapshot.centres.single().siteCount)
    }
}

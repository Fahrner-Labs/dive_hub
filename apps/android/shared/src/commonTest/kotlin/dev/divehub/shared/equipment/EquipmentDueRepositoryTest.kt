package dev.divehub.shared.equipment

import dev.divehub.shared.ApiClient
import dev.divehub.shared.DiveHubException
import dev.divehub.shared.ErrorCodes
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

private const val DUE_JSON = """[{
  "itemId":"item-1","itemName":"Regulator","category":"regulator","diverId":"diver-1","diverName":"Mara",
  "scheduleId":"schedule-1","scheduleName":"service",
  "due":{"anchor":"2026-01-01","state":"due_soon","reason":"8 dives to go",
    "months":{"dueDate":"2027-01-15","remainingDays":20,"state":"due_soon"},
    "dives":{"used":92,"remaining":8,"state":"due_soon"},"hours":null}
}]"""

class EquipmentDueRepositoryTest {
    private fun repository(handler: suspend (String) -> Pair<String, HttpStatusCode>): EquipmentDueRepository {
        val api = ApiClient(
            engine = MockEngine { request ->
                val (body, status) = handler(request.url.encodedPath)
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            },
            versionName = "0.1.0-dev",
            token = { "token" },
            onUnauthorized = {},
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
        ).apply { baseUrl = "https://dive.example" }
        return EquipmentDueRepository(api)
    }

    @Test
    fun `reads the due schedules with their reason and dimensions`() = runTest {
        var path: String? = null
        val repository = repository { requested -> path = requested; DUE_JSON to HttpStatusCode.OK }

        val due = repository.due()

        assertEquals("/api/equipment/due", path)
        assertEquals(1, due.size)
        val entry = due.single()
        assertEquals("Regulator", entry.itemName)
        assertEquals("due_soon", entry.due.state)
        assertEquals("8 dives to go", entry.due.reason)
        assertEquals(20, entry.due.months?.remainingDays)
        assertEquals(8, entry.due.dives?.remaining)
        assertNull(entry.due.hours)
    }

    @Test
    fun `a refusal keeps the server's problem code`() = runTest {
        val repository = repository { """{"code":"sign_in_required"}""" to HttpStatusCode.Unauthorized }

        val error = assertFailsWith<DiveHubException> { repository.due() }

        assertEquals(ErrorCodes.SIGN_IN_REQUIRED, error.code)
    }
}

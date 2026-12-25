package dev.divehub.shared.equipment

import dev.divehub.api.models.EquipmentDue
import dev.divehub.shared.ApiClient
import io.ktor.http.isSuccess

/** The schedules that need attention across the User's Divers, worst first (`GET /api/equipment/due`, ADR 0034). */
class EquipmentDueRepository(private val api: ApiClient) {
    suspend fun due(): List<EquipmentDue> {
        val response = api.get("/api/equipment/due")
        if (!response.status.isSuccess()) throw api.failure(response)
        return api.decode(response)
    }
}

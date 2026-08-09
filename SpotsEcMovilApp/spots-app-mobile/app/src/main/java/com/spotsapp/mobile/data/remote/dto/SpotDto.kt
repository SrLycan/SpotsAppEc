package com.spotsapp.mobile.data.remote.dto

/**
 * Espejo de com.spotsapp.dto.spot.SpotResponse (backend).
 * createdAt/updatedAt se dejan como String (ISO-8601 tal cual los serializa Jackson) — no se
 * necesita parsearlos a un tipo fecha en el mapa/detalle de esta fase, y así se evita configurar
 * un TypeAdapter de Gson para java.time.Instant.
 */
data class SpotDto(
    val id: Long,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val categoryId: Long,
    val categoryName: String,
    val ownerUsername: String,
    val status: SpotStatus,
    val rarity: Rarity?,
    val pointsReward: Int?,
    val rejectionReason: String?,
    val createdAt: String,
    val updatedAt: String
)

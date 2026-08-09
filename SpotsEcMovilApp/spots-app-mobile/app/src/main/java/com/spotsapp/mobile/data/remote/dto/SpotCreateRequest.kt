package com.spotsapp.mobile.data.remote.dto

data class SpotCreateRequest(
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val categoryId: Long
)

data class SpotUpdateRequest(
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val categoryId: Long
)

data class SpotApproveRequest(
    val rarity: Rarity,
    val pointsReward: Int
)

data class SpotRejectRequest(
    val rejectionReason: String
)

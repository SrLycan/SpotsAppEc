package com.spotsapp.mobile.data.remote.dto

data class MediaDto(
    val id: Long,
    val spotId: Long,
    val url: String,
    val type: MediaType,
    val uploadedByUsername: String,
    val createdAt: String
)

enum class MediaType { IMAGE, VIDEO }

package com.spotsapp.mobile.data.remote.dto

data class ReviewDto(
    val id: Long,
    val spotId: Long,
    val username: String,
    val rating: Int,
    val comment: String?,
    val createdAt: String,
    val updatedAt: String
)

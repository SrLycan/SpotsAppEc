package com.spotsapp.mobile.data.remote.dto

data class ReviewCreateRequest(
    val spotId: Long,
    val rating: Int,
    val comment: String? = null
)

data class ReviewUpdateRequest(
    val rating: Int,
    val comment: String? = null
)

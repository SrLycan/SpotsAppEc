package com.spotsapp.mobile.data.remote.dto

data class MediaPresignRequest(
    val fileName: String,
    val contentType: String,
    val type: MediaType
)

data class MediaPresignResponse(
    val uploadUrl: String,
    val publicUrl: String,
    val expiresInSeconds: Long
)

data class MediaConfirmRequest(
    val url: String,
    val type: MediaType
)

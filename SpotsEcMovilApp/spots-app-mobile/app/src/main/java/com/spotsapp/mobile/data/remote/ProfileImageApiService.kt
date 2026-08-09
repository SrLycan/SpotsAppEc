package com.spotsapp.mobile.data.remote

import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.PUT
import retrofit2.http.Part

/**
 * Espejo de ProfileImageController (backend). A diferencia de la media de spots (S3 vía
 * presign/confirm), avatar y banner se guardan directo en Postgres — por eso acá es un solo
 * PUT multipart, sin paso previo de presign.
 */
interface ProfileImageApiService {

    @Multipart
    @PUT("profile/me/avatar")
    suspend fun uploadAvatar(@Part file: MultipartBody.Part)

    @Multipart
    @PUT("profile/me/banner")
    suspend fun uploadBanner(@Part file: MultipartBody.Part)
}

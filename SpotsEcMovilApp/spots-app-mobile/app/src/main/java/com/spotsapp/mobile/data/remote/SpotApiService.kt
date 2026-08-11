package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.data.remote.dto.MediaConfirmRequest
import com.spotsapp.mobile.data.remote.dto.MediaDto
import com.spotsapp.mobile.data.remote.dto.MediaPresignRequest
import com.spotsapp.mobile.data.remote.dto.MediaPresignResponse
import com.spotsapp.mobile.data.remote.dto.PageResponse
import com.spotsapp.mobile.data.remote.dto.Rarity
import com.spotsapp.mobile.data.remote.dto.ReviewDto
import com.spotsapp.mobile.data.remote.dto.SpotApproveRequest
import com.spotsapp.mobile.data.remote.dto.SpotCreateRequest
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.remote.dto.SpotRejectRequest
import com.spotsapp.mobile.data.remote.dto.SpotUpdateRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Espejo de SpotController (backend, Fase 7) — ver docs/matriz-endpoints.md. */
interface SpotApiService {

    /** Público — solo spots APPROVED. Paso 10.1 (mapa) y filtros de rareza/categoría. */
    @GET("spots")
    suspend fun listApproved(
        @Query("categoryId") categoryId: Long? = null,
        @Query("rarity") rarity: Rarity? = null,
        @Query("size") size: Int = 100,
        @Query("page") page: Int = 0
    ): PageResponse<SpotDto>

    /** USER/ADMIN — spots propios. Fase 10.4 (perfil). */
    @GET("spots/me")
    suspend fun listMine(
        @Query("size") size: Int = 100,
        @Query("page") page: Int = 0
    ): PageResponse<SpotDto>

    /** ADMIN — spots PENDING para moderar. Fase 10.7. */
    @GET("spots/pending")
    suspend fun listPending(
        @Query("size") size: Int = 100,
        @Query("page") page: Int = 0
    ): PageResponse<SpotDto>

    /** USER/ADMIN — feed de usuarios seguidos. Fase 10.6. */
    @GET("feed")
    suspend fun getFeed(
        @Query("size") size: Int = 100,
        @Query("page") page: Int = 0
    ): PageResponse<SpotDto>

    /** Público — detalle de un spot (Paso 10.2). */
    @GET("spots/{id}")
    suspend fun getById(@Path("id") id: Long): SpotDto

    /** USER/ADMIN — crear spot (nace PENDING). Fase 10.3. */
    @POST("spots")
    suspend fun create(@Body request: SpotCreateRequest): SpotDto

    /** USER/ADMIN + propiedad — actualizar spot. */
    @PUT("spots/{id}")
    suspend fun update(@Path("id") id: Long, @Body request: SpotUpdateRequest): SpotDto

    /** USER/ADMIN + propiedad — borrar spot. */
    @DELETE("spots/{id}")
    suspend fun delete(@Path("id") id: Long)

    /** ADMIN — aprobar spot (asigna rarity + pointsReward). Fase 10.7. */
    @PATCH("spots/{id}/approve")
    suspend fun approve(@Path("id") id: Long, @Body request: SpotApproveRequest): SpotDto

    /** ADMIN — rechazar spot. Fase 10.7. */
    @PATCH("spots/{id}/reject")
    suspend fun reject(@Path("id") id: Long, @Body request: SpotRejectRequest): SpotDto

    /** Público — multimedia de un spot. */
    @GET("spots/{spotId}/media")
    suspend fun getMedia(@Path("spotId") spotId: Long): List<MediaDto>

    /** USER/ADMIN + propiedad — paso 1: pedir URL prefirmada. */
    @POST("spots/{spotId}/media/presign")
    suspend fun presignMedia(
        @Path("spotId") spotId: Long,
        @Body request: MediaPresignRequest
    ): MediaPresignResponse

    /** USER/ADMIN + propiedad — paso 2: confirmar subida. */
    @POST("spots/{spotId}/media/confirm")
    suspend fun confirmMedia(
        @Path("spotId") spotId: Long,
        @Body request: MediaConfirmRequest
    ): MediaDto

    /** USER/ADMIN + propiedad — borrar media. */
    @DELETE("media/{id}")
    suspend fun deleteMedia(@Path("id") id: Long)

    /** Público — reseñas de un spot. */
    @GET("spots/{spotId}/reviews")
    suspend fun getReviews(@Path("spotId") spotId: Long): List<ReviewDto>
}

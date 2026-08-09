package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.data.remote.dto.ReviewCreateRequest
import com.spotsapp.mobile.data.remote.dto.ReviewDto
import com.spotsapp.mobile.data.remote.dto.ReviewUpdateRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ReviewApiService {
    @GET("spots/{spotId}/reviews")
    suspend fun listBySpot(@Path("spotId") spotId: Long): List<ReviewDto>

    @POST("reviews")
    suspend fun create(@Body request: ReviewCreateRequest): ReviewDto

    @PUT("reviews/{id}")
    suspend fun update(@Path("id") id: Long, @Body request: ReviewUpdateRequest): ReviewDto

    @DELETE("reviews/{id}")
    suspend fun delete(@Path("id") id: Long)
}

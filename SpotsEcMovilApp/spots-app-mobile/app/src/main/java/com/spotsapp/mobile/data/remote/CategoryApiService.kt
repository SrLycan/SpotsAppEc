package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.data.remote.dto.CategoryCreateRequest
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface CategoryApiService {
    @GET("categories")
    suspend fun listAll(): List<CategoryResponse>

    /** Solo ADMIN — el backend lo valida igual, esto es solo el cliente Retrofit. */
    @POST("categories")
    suspend fun create(@Body request: CategoryCreateRequest): CategoryResponse

    /** Solo ADMIN. */
    @DELETE("categories/{id}")
    suspend fun delete(@Path("id") id: Long)
}

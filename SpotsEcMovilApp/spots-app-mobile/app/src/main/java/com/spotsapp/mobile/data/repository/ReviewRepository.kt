package com.spotsapp.mobile.data.repository

import com.spotsapp.mobile.data.remote.ReviewApiService
import com.spotsapp.mobile.data.remote.dto.ReviewCreateRequest
import com.spotsapp.mobile.data.remote.dto.ReviewDto
import com.spotsapp.mobile.data.remote.dto.ReviewUpdateRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class ReviewRepository(private val reviewApiService: ReviewApiService) {

    suspend fun getReviews(spotId: Long): ApiResult<List<ReviewDto>> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(reviewApiService.listBySpot(spotId))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun create(request: ReviewCreateRequest): ApiResult<ReviewDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(reviewApiService.create(request))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun update(id: Long, request: ReviewUpdateRequest): ApiResult<ReviewDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(reviewApiService.update(id, request))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun delete(id: Long): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            reviewApiService.delete(id)
            ApiResult.Success(Unit)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    private fun mapHttpError(e: HttpException): String = when (e.code()) {
        404 -> "El recurso ya no existe."
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
        403 -> "No tienes permiso para esta acción."
        409 -> "Ya has reseñado este spot."
        else -> "Error del servidor (${e.code()}). Intenta de nuevo."
    }
}

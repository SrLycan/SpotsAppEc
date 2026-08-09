package com.spotsapp.mobile.data.repository

import com.spotsapp.mobile.data.remote.CategoryApiService
import com.spotsapp.mobile.data.remote.dto.CategoryCreateRequest
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class CategoryRepository(private val categoryApiService: CategoryApiService) {

    suspend fun listAll(): ApiResult<List<CategoryResponse>> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(categoryApiService.listAll())
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun create(name: String, description: String?): ApiResult<CategoryResponse> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(categoryApiService.create(CategoryCreateRequest(name, description)))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun delete(id: Long): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            categoryApiService.delete(id)
            ApiResult.Success(Unit)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    private fun mapHttpError(e: HttpException): String = when (e.code()) {
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
        403 -> "No tienes permiso para realizar esta acción."
        409 -> "Ya existe una categoría con ese nombre."
        else -> "Error del servidor (${e.code()}). Intenta de nuevo."
    }
}

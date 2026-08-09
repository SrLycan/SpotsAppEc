package com.spotsapp.mobile.data.repository

import com.spotsapp.mobile.data.remote.FollowApiService
import com.spotsapp.mobile.data.remote.dto.FollowResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class FollowRepository(private val followApiService: FollowApiService) {

    suspend fun follow(username: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            followApiService.follow(username)
            ApiResult.Success(Unit)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun unfollow(username: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            followApiService.unfollow(username)
            ApiResult.Success(Unit)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun getFollowing(): ApiResult<List<FollowResponse>> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(followApiService.getFollowing())
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    suspend fun getFollowers(): ApiResult<List<FollowResponse>> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(followApiService.getFollowers())
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    private fun mapHttpError(e: HttpException): String = when (e.code()) {
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
        403 -> "No tienes permiso para esta acción."
        409 -> "Conflicto: ya sigues a este usuario o no puedes seguirte a ti mismo."
        404 -> "Usuario no encontrado."
        else -> "Error del servidor (${e.code()}). Intenta de nuevo."
    }
}

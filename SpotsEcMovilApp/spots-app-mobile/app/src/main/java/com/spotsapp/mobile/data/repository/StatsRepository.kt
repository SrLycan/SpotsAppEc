package com.spotsapp.mobile.data.repository

import com.spotsapp.mobile.data.remote.StatsApiService
import com.spotsapp.mobile.data.remote.dto.StatsResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class StatsRepository(private val statsApiService: StatsApiService) {

    suspend fun getStats(username: String): ApiResult<StatsResponse> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(statsApiService.getStats(username))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    private fun mapHttpError(e: HttpException): String = when (e.code()) {
        404 -> "Usuario no encontrado."
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
        else -> "Error del servidor (${e.code()}). Intenta de nuevo."
    }
}

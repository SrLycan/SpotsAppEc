package com.spotsapp.mobile.data.repository

import android.content.Context
import android.net.Uri
import com.spotsapp.mobile.data.remote.ProfileImageApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

/**
 * Sube la foto de perfil/banner elegida por el usuario (Uri del selector de galería) al
 * ProfileImageController del backend, que la guarda en Postgres (no en S3).
 */
class ProfileImageRepository(
    private val profileImageApiService: ProfileImageApiService,
    private val appContext: Context
) {

    suspend fun uploadAvatar(uri: Uri): ApiResult<Unit> = upload(uri) { part -> profileImageApiService.uploadAvatar(part) }

    suspend fun uploadBanner(uri: Uri): ApiResult<Unit> = upload(uri) { part -> profileImageApiService.uploadBanner(part) }

    private suspend fun upload(uri: Uri, call: suspend (MultipartBody.Part) -> Unit): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = appContext.contentResolver
                val mimeType = resolver.getType(uri) ?: "image/jpeg"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext ApiResult.Error("No se pudo leer la imagen seleccionada.")

                val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
                val fileName = "profile." + (mimeType.substringAfterLast("/").ifBlank { "jpg" })
                val part = MultipartBody.Part.createFormData("file", fileName, requestBody)

                call(part)
                ApiResult.Success(Unit)
            } catch (e: HttpException) {
                ApiResult.Error(mapHttpError(e))
            } catch (e: IOException) {
                ApiResult.Error("No se pudo subir la imagen. Revisa tu conexión.")
            }
        }

    private fun mapHttpError(e: HttpException): String = when (e.code()) {
        400 -> "Imagen inválida: revisa el formato (JPEG/PNG/WEBP) y que pese menos de 5 MB."
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
        else -> "Error del servidor (${e.code()}). Intenta de nuevo."
    }
}

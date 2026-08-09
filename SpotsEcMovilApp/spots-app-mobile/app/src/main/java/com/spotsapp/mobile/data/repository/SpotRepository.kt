package com.spotsapp.mobile.data.repository

import com.spotsapp.mobile.data.remote.SpotApiService
import com.spotsapp.mobile.data.remote.dto.MediaConfirmRequest
import com.spotsapp.mobile.data.remote.dto.MediaDto
import com.spotsapp.mobile.data.remote.dto.MediaPresignRequest
import com.spotsapp.mobile.data.remote.dto.MediaPresignResponse
import com.spotsapp.mobile.data.remote.dto.MediaType
import com.spotsapp.mobile.data.remote.dto.Rarity
import com.spotsapp.mobile.data.remote.dto.ReviewDto
import com.spotsapp.mobile.data.remote.dto.SpotApproveRequest
import com.spotsapp.mobile.data.remote.dto.SpotCreateRequest
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.remote.dto.SpotRejectRequest
import com.spotsapp.mobile.data.remote.dto.SpotUpdateRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.File
import java.io.IOException

class SpotRepository(private val spotApiService: SpotApiService) {

    private val httpClient = OkHttpClient()

    /** GET /spots — público, solo APPROVED. Usado por el mapa (Paso 10.1). */
    suspend fun listApproved(rarity: Rarity? = null, categoryId: Long? = null): ApiResult<List<SpotDto>> =
        withContext(Dispatchers.IO) {
            try {
                val page = spotApiService.listApproved(categoryId = categoryId, rarity = rarity)
                ApiResult.Success(page.content)
            } catch (e: HttpException) {
                ApiResult.Error(mapHttpError(e))
            } catch (e: IOException) {
                ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
            }
        }

    /** GET /spots/{id} — detalle público (Paso 10.2). */
    suspend fun getById(id: Long): ApiResult<SpotDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(spotApiService.getById(id))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** GET /spots/me — spots propios (Fase 10.4). */
    suspend fun listMine(): ApiResult<List<SpotDto>> = withContext(Dispatchers.IO) {
        try {
            val page = spotApiService.listMine()
            ApiResult.Success(page.content)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /**
     * Spots PUBLICADOS (APPROVED) de un usuario concreto. El backend no expone un endpoint
     * "spots por usuario", así que se reutiliza GET /spots (público, solo APPROVED — el mismo
     * criterio del mapa) filtrando por ownerUsername. Compartido por el perfil ajeno y por
     * "Ver todos" de ese perfil.
     *
     * TODO(backend): agregar GET /spots?owner={username} para soportar listas con más de 100 spots.
     */
    suspend fun listPublishedBy(username: String): ApiResult<List<SpotDto>> = withContext(Dispatchers.IO) {
        try {
            val page = spotApiService.listApproved()
            ApiResult.Success(page.content.filter { it.ownerUsername == username })
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** GET /spots/pending — spots PENDING para admin (Fase 10.7). */
    suspend fun listPending(): ApiResult<List<SpotDto>> = withContext(Dispatchers.IO) {
        try {
            val page = spotApiService.listPending()
            ApiResult.Success(page.content)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** GET /feed — actividad de usuarios seguidos (Fase 10.6). */
    suspend fun getFeed(): ApiResult<List<SpotDto>> = withContext(Dispatchers.IO) {
        try {
            val page = spotApiService.getFeed()
            ApiResult.Success(page.content)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** POST /spots — crear spot (Fase 10.3). */
    suspend fun create(request: SpotCreateRequest): ApiResult<SpotDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(spotApiService.create(request))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** PUT /spots/{id} — actualizar spot. */
    suspend fun update(id: Long, request: SpotUpdateRequest): ApiResult<SpotDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(spotApiService.update(id, request))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** DELETE /spots/{id} — borrar spot. */
    suspend fun delete(id: Long): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            spotApiService.delete(id)
            ApiResult.Success(Unit)
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** PATCH /spots/{id}/approve — admin aprueba spot (Fase 10.7). */
    suspend fun approve(id: Long, request: SpotApproveRequest): ApiResult<SpotDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(spotApiService.approve(id, request))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** PATCH /spots/{id}/reject — admin rechaza spot (Fase 10.7). */
    suspend fun reject(id: Long, request: SpotRejectRequest): ApiResult<SpotDto> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(spotApiService.reject(id, request))
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /** POST /spots/{id}/media/presign — paso 1 de subida de media. */
    suspend fun presignMedia(spotId: Long, request: MediaPresignRequest): ApiResult<MediaPresignResponse> =
        withContext(Dispatchers.IO) {
            try {
                ApiResult.Success(spotApiService.presignMedia(spotId, request))
            } catch (e: HttpException) {
                ApiResult.Error(mapHttpError(e))
            } catch (e: IOException) {
                ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
            }
        }

    /** POST /spots/{id}/media/confirm — paso 2 de subida de media. */
    suspend fun confirmMedia(spotId: Long, request: MediaConfirmRequest): ApiResult<MediaDto> =
        withContext(Dispatchers.IO) {
            try {
                ApiResult.Success(spotApiService.confirmMedia(spotId, request))
            } catch (e: HttpException) {
                ApiResult.Error(mapHttpError(e))
            } catch (e: IOException) {
                ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
            }
        }

    /**
     * Subir archivo multimedia a S3 via presigned URL y confirmar.
     * Combina presign + upload HTTP + confirm en un solo paso.
     */
    suspend fun uploadMedia(spotId: Long, file: File, contentType: String): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                // Solo se suben IMÁGENES: la rama de videos se eliminó por pedido (el picker ya
                // no permite seleccionar videos y la validación MIME los rechaza antes de llegar acá).
                val mediaType = MediaType.IMAGE
                val presignResult = spotApiService.presignMedia(
                    spotId,
                    MediaPresignRequest(file.name, contentType, mediaType)
                )

                // Subir archivo a la URL prefirmada
                val uploadBody = file.readBytes().toRequestBody(contentType.toMediaTypeOrNull())
                val uploadRequest = Request.Builder()
                    .url(presignResult.uploadUrl)
                    .put(uploadBody)
                    .build()
                httpClient.newCall(uploadRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        // Errores de la subida a la URL prefirmada (S3): un 403 casi siempre es
                        // una URL que expiró; el resto se reporta con su código para no dejar
                        // un mensaje genérico.
                        return@withContext ApiResult.Error(
                            when (response.code) {
                                403 -> "La URL de subida expiró. Vuelve a intentar crear el spot."
                                else -> "No se pudo subir la imagen al servidor (${response.code}). Inténtalo de nuevo."
                            }
                        )
                    }
                }

                // Confirmar subida
                spotApiService.confirmMedia(
                    spotId,
                    MediaConfirmRequest(url = presignResult.publicUrl, type = mediaType)
                )
                ApiResult.Success(Unit)
            } catch (e: HttpException) {
                ApiResult.Error(mapHttpError(e))
            } catch (e: IOException) {
                ApiResult.Error("No se pudo subir el archivo. Revisa tu conexión.")
            } catch (e: Exception) {
                ApiResult.Error("Ocurrió un error inesperado al subir la imagen. Inténtalo de nuevo.")
            }
        }

    suspend fun getMedia(spotId: Long): ApiResult<List<MediaDto>> = getResource {
        spotApiService.getMedia(spotId)
    }

    /**
     * Trae la primera imagen (IMAGE) de cada spot en paralelo. Se usa para pintar miniaturas
     * en listados (perfil, "Mis Spots", "Ver todos") sin tener que abrir el detalle de cada uno.
     * Si un spot falla o no tiene media, simplemente no aparece en el mapa (no rompe el resto).
     */
    suspend fun getThumbnails(spotIds: List<Long>): Map<Long, String> = withContext(Dispatchers.IO) {
        coroutineScope {
            spotIds.map { id ->
                async {
                    try {
                        val url = spotApiService.getMedia(id).firstOrNull { it.type == MediaType.IMAGE }?.url
                        id to url
                    } catch (e: Exception) {
                        id to null
                    }
                }
            }.mapNotNull { deferred ->
                val (id, url) = deferred.await()
                if (url != null) id to url else null
            }.toMap()
        }
    }

    suspend fun getReviews(spotId: Long): ApiResult<List<ReviewDto>> = getResource {
        spotApiService.getReviews(spotId)
    }

    private suspend fun <T> getResource(call: suspend () -> T): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            ApiResult.Success(call())
        } catch (e: HttpException) {
            ApiResult.Error(mapHttpError(e))
        } catch (e: IOException) {
            ApiResult.Error("No se pudo conectar con el servidor. Revisa tu conexión.")
        }
    }

    /**
     * Mapea códigos HTTP a mensajes claros y accionables. Antes los 500 (y cualquier código
     * no contemplado) caían en un genérico "Error del servidor (500)" — ahora cada error
     * común tiene su mensaje específico y los 5xx se explican como error interno temporal.
     *
     * El 400 agrupa varios casos: se lee el cuerpo de la respuesta para distinguir el más
     * común — "ya existe un spot en esta ubicación" — del resto de datos inválidos, y mostrar
     * un mensaje que le diga al usuario qué pasó de verdad.
     */
    private fun mapHttpError(e: HttpException): String {
        val code = e.code()
        if (code == 400) {
            val body = errorBodyText(e)
            // El backend (GlobalExceptionHandler) SIEMPRE responde 400 con un mensaje claro en
            // el campo "message" del ErrorResponse — por ejemplo, para spot duplicado:
            //   "Ya tienes un spot pendiente o aprobado a menos de 20m de esa ubicación"
            // Se prefiere ese mensaje real al genérico para que el usuario sepa qué pasó.
            backendMessage(body)?.let { return it }
            if (isDuplicateLocationText(body)) {
                return "Ya existe un spot en esta ubicación. No se pueden publicar dos spots en el mismo lugar."
            }
            return "Solicitud inválida: revisa los datos del spot."
        }
        return when (code) {
            401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
            403 -> "No tienes permiso para esta acción."
            404 -> "El spot ya no existe."
            409 -> "Conflicto: ya existe un recurso con estos datos."
            413 -> "La imagen es demasiado grande para subirse."
            415 -> "Formato de imagen no soportado. Usa JPG, PNG o WEBP."
            422 -> "No se pudo procesar la solicitud. Revisa los campos e inténtalo de nuevo."
            429 -> "Demasiadas solicitudes. Espera un momento y vuelve a intentarlo."
            500, 502, 503, 504 -> "Error interno del servidor. Inténtalo de nuevo en unos minutos."
            else -> "Error inesperado ($code). Inténtalo de nuevo."
        }
    }

    /** Lee el cuerpo del error una sola vez (errorBody solo se puede consumir una vez). */
    private fun errorBodyText(e: HttpException): String = try {
        e.response()?.errorBody()?.string().orEmpty()
    } catch (ex: Exception) {
        ""
    }

    /** Extrae el campo "message" del ErrorResponse JSON del backend (p. ej. el de spot duplicado). */
    private fun backendMessage(body: String): String? = try {
        JsonParser.parseString(body).asJsonObject["message"]?.asString?.takeIf { it.isNotBlank() }
    } catch (ex: Exception) {
        null
    }

    /**
     * Respaldo (si el body no es JSON o no trae message): detecta el spot duplicado por texto,
     * cubriendo los mensajes reales del backend (SpotService):
     *   "Ya tienes un spot pendiente o aprobado a menos de 20m de esa ubicación" (create)
     *   "Ya tienes otro spot pendiente o aprobado a menos de 20m de esa ubicación" (update)
     */
    private fun isDuplicateLocationText(text: String): Boolean {
        val lower = text.lowercase()
        if (lower.isBlank()) return false
        if (listOf("ya tienes un spot", "ya tienes otro spot", "ya existe un spot").any { lower.contains(it) }) {
            return true
        }
        // La rama combinada exige SPOT + LUGAR + duplicado para no confundir otros endpoints.
        val mentionsSpot = lower.contains("spot")
        val mentionsLocation = listOf("ubicaci", "lugar", "location", "place").any { lower.contains(it) }
        val mentionsDuplicate = listOf(
            "already exists", "same place", "same location", "duplicad", "existente", "pendiente o aprobado"
        ).any { lower.contains(it) }
        return mentionsSpot && mentionsLocation && mentionsDuplicate
    }
}

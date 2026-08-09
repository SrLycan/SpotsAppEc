package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Paso 9.4 — AuthInterceptor: agrega el token automáticamente.
 *
 * Lee el access token de TokenManager (Paso 9.3) y lo agrega como
 * "Authorization: Bearer <token>" a cada request saliente.
 *
 * Los endpoints públicos (GET /spots, GET /categories, etc. — ver matriz-endpoints.md)
 * no lo necesitan, pero el backend simplemente ignora el header si no hace falta,
 * así que agregarlo siempre que exista sesión es más simple que mantener una lista
 * de rutas públicas en el cliente.
 */
class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenManager.getAccessToken()

        val requestWithAuth = if (token != null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }

        return chain.proceed(requestWithAuth)
    }
}

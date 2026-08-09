package com.spotsapp.mobile.util

import android.util.Base64
import org.json.JSONObject

/**
 * Decodifica el payload de un JWT (sin verificar la firma — eso ya lo hizo el backend en cada
 * request; acá solo necesitamos leer el claim "cognito:groups" para decidir qué mostrar en la UI).
 *
 * Arreglo del bug "el ícono de Admin se le muestra a cualquier usuario logueado": antes no había
 * ninguna forma de saber el rol en el cliente. Con esto, ExploreMapScreen puede preguntar
 * "¿el usuario actual es admin de verdad?" en vez de asumirlo.
 */
object JwtUtils {

    fun getCognitoGroups(accessToken: String?): List<String> {
        if (accessToken.isNullOrBlank()) return emptyList()
        return try {
            val parts = accessToken.split(".")
            if (parts.size < 2) return emptyList()
            val payloadJson = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            val payload = JSONObject(payloadJson)
            val groupsArray = payload.optJSONArray("cognito:groups") ?: return emptyList()
            (0 until groupsArray.length()).map { groupsArray.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun isAdmin(accessToken: String?): Boolean = getCognitoGroups(accessToken).contains("ADMIN")
}

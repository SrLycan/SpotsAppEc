package com.spotsapp.mobile.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.spotsapp.mobile.util.JwtUtils

/**
 * Paso 9.3 — Guardar JWT con EncryptedSharedPreferences.
 *
 * Amplify ya persiste la sesión de Cognito internamente, pero guardamos aquí una copia
 * del access token (el que viaja en el header Authorization contra el backend, Fase 6/7)
 * cifrada en disco, para que AuthInterceptor (Paso 9.4) pueda leerlo de forma síncrona
 * sin depender de una llamada suspendida a Amplify en cada request.
 *
 * "JWT" en este archivo se refiere siempre al access token de Cognito (el que el
 * SecurityConfig del backend valida contra su issuer-uri), no al id token.
 */
class TokenManager(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveAccessToken(token: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, token).apply()
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    fun saveUsername(username: String) {
        prefs.edit().putString(KEY_USERNAME, username).apply()
    }

    fun getUsername(): String? = prefs.getString(KEY_USERNAME, null)

    fun hasSession(): Boolean = getAccessToken() != null

    /** Rol real leído del JWT — arregla el bug de mostrar "Admin" a cualquier usuario logueado. */
    fun isAdmin(): Boolean = JwtUtils.isAdmin(getAccessToken())

    /** Se llama al hacer logout, o si el backend responde 401 con un token que ya no es válido. */
    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_FILE_NAME = "spotsapp_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_USERNAME = "username"
    }
}

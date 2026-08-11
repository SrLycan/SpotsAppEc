package com.spotsapp.mobile

import android.app.Application
import android.util.Log
import com.amplifyframework.auth.cognito.AWSCognitoAuthPlugin
import com.amplifyframework.core.Amplify
import com.google.android.libraries.places.api.Places
import com.spotsapp.mobile.BuildConfig

/**
 * Paso 9.2 — Integrar AWS Amplify SDK para login con Cognito.
 *
 * Amplify se configura una sola vez, al arrancar el proceso, ANTES de que cualquier
 * pantalla intente usar Auth.* — por eso vive en Application.onCreate() y no en una Activity.
 *
 * Requiere que app/src/main/res/raw/amplifyconfiguration.json tenga los valores reales
 * del User Pool (PoolId, AppClientId, Region) — ver la plantilla en ese archivo.
 */
class SpotsApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        try {
            Amplify.addPlugin(AWSCognitoAuthPlugin())
            Amplify.configure(applicationContext)
            Log.i(TAG, "Amplify configurado correctamente (Cognito Auth plugin)")
        } catch (e: Exception) {
            // No tumbar la app si falta configurar amplifyconfiguration.json todavía;
            // las pantallas de auth mostrarán el error al intentar iniciar sesión.
            Log.e(TAG, "No se pudo inicializar Amplify: ${e.message}", e)
        }

        try {
            if (!Places.isInitialized() && BuildConfig.MAPS_API_KEY.isNotBlank() && BuildConfig.MAPS_API_KEY != "REPLACE_ME") {
                Places.initialize(applicationContext, BuildConfig.MAPS_API_KEY)
                Log.i(TAG, "Places SDK inicializado correctamente")
            } else if (BuildConfig.MAPS_API_KEY.isBlank() || BuildConfig.MAPS_API_KEY == "REPLACE_ME") {
                Log.w(TAG, "MAPS_API_KEY no configurada en local.properties: autocompletar de dirección no funcionará")
            }
        } catch (e: Exception) {
            // Mismo criterio que Amplify: no tumbar la app si Places no pudo inicializarse;
            // la pantalla de Crear Spot mostrará el campo de dirección sin sugerencias.
            Log.e(TAG, "No se pudo inicializar Places SDK: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "SpotsApplication"
    }
}

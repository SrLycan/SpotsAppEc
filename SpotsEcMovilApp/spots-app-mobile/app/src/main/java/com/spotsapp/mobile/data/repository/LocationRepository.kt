package com.spotsapp.mobile.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

data class AddressPrediction(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String
)

data class PlaceLocation(
    val address: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Arreglo del punto 3 pedido: integra Google Places Autocomplete (dirección con sugerencias)
 * y Fused Location Provider ("Usar mi ubicación actual") en la pantalla de Crear Spot, que
 * antes pedía escribir latitud/longitud a mano.
 *
 * Requiere que Places.initialize() ya se haya llamado (SpotsApplication.onCreate) y que
 * MAPS_API_KEY (local.properties) tenga habilitadas "Places API" y "Maps SDK for Android"
 * en el mismo proyecto de Google Cloud.
 */
class LocationRepository(context: Context) {

    private val appContext = context.applicationContext

    // Lazy + nullable a propósito: si no hay MAPS_API_KEY configurada, SpotsApplication se
    // salta Places.initialize() para no crashear la app entera — Places.createClient() explota
    // con IllegalStateException si se llama sin haber inicializado antes, así que acá evaluamos
    // Places.isInitialized() recién cuando de verdad se necesita el cliente, no en el constructor
    // (que se ejecuta en MainActivity.onCreate, para TODA la app, la use o no la pantalla actual).
    private val placesClient: PlacesClient? by lazy {
        if (Places.isInitialized()) Places.createClient(appContext) else null
    }
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)

    // Un session token agrupa las búsquedas de autocompletado de una misma "sesión" de
    // usuario (desde que empieza a tipear hasta que elige un resultado) para que Google
    // las facture como una sola sesión en vez de por request — se renueva tras cada fetchPlace.
    private var sessionToken = AutocompleteSessionToken.newInstance()

    suspend fun autocomplete(query: String): List<AddressPrediction> {
        val client = placesClient ?: return emptyList()
        if (query.isBlank()) return emptyList()
        return withContext(Dispatchers.IO) {
            try {
                val request = FindAutocompletePredictionsRequest.builder()
                    .setSessionToken(sessionToken)
                    .setQuery(query)
                    .build()
                val response = client.findAutocompletePredictions(request).await()
                response.autocompletePredictions.map { prediction ->
                    AddressPrediction(
                        placeId = prediction.placeId,
                        primaryText = prediction.getPrimaryText(null).toString(),
                        secondaryText = prediction.getSecondaryText(null).toString()
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Autocomplete falló para \"$query\": ${e.message}", e)
                emptyList()
            }
        }
    }

    suspend fun fetchPlace(placeId: String): PlaceLocation? {
        val client = placesClient ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val fields = listOf(Place.Field.LAT_LNG, Place.Field.ADDRESS, Place.Field.NAME)
                val request = FetchPlaceRequest.newInstance(placeId, fields)
                val place = client.fetchPlace(request).await().place
                val latLng = place.latLng ?: return@withContext null
                sessionToken = AutocompleteSessionToken.newInstance()
                PlaceLocation(
                    address = place.address ?: place.name.orEmpty(),
                    latitude = latLng.latitude,
                    longitude = latLng.longitude
                )
            } catch (e: Exception) {
                Log.e(TAG, "fetchPlace falló para $placeId: ${e.message}", e)
                null
            }
        }
    }

    /** El caller (CreateSpotScreen) debe haber verificado el permiso ACCESS_FINE_LOCATION antes. */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): PlaceLocation? = withContext(Dispatchers.IO) {
        try {
            val location = fusedLocationClient.lastLocation.await() ?: return@withContext null
            val address = reverseGeocode(location.latitude, location.longitude)
            PlaceLocation(
                address = address ?: "",
                latitude = location.latitude,
                longitude = location.longitude
            )
        } catch (e: Exception) {
            Log.e(TAG, "getCurrentLocation falló: ${e.message}", e)
            null
        }
    }

    /** Reverse geocoding con el Geocoder nativo de Android — no consume cuota de Places. */
    private fun reverseGeocode(latitude: Double, longitude: Double): String? {
        return try {
            @Suppress("DEPRECATION")
            val geocoder = Geocoder(appContext, Locale.getDefault())
            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocation(latitude, longitude, 1)
            results?.firstOrNull()?.getAddressLine(0)
        } catch (e: Exception) {
            Log.w(TAG, "Reverse geocoding falló: ${e.message}")
            null
        }
    }

    /**
     * Versión pública del reverse geocoding, usada cuando el usuario toca o arrastra el pin
     * directamente sobre el mapa en Crear Spot (a diferencia de elegir una sugerencia de
     * Places o usar el GPS, que ya traen la dirección resuelta). Así el campo de dirección se
     * autorellena con la dirección que "da" el propio mapa, igual que hace Google Maps.
     */
    suspend fun reverseGeocodeAddress(latitude: Double, longitude: Double): String? =
        withContext(Dispatchers.IO) { reverseGeocode(latitude, longitude) }

    companion object {
        private const val TAG = "LocationRepository"
    }
}

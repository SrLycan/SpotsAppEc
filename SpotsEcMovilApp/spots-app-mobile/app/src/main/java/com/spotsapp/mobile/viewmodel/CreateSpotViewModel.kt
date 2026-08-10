package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import com.spotsapp.mobile.data.remote.dto.SpotCreateRequest
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.AddressPrediction
import com.spotsapp.mobile.data.repository.CategoryRepository
import com.spotsapp.mobile.data.repository.LocationRepository
import com.spotsapp.mobile.data.repository.PlaceLocation
import com.spotsapp.mobile.data.repository.SpotRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class CreateSpotUiState {
    data object Idle : CreateSpotUiState()
    data object Loading : CreateSpotUiState()
    data class CategoriesLoaded(val categories: List<CategoryResponse>) : CreateSpotUiState()
    data class Success(val spotId: Long) : CreateSpotUiState()
    data class Error(val message: String) : CreateSpotUiState()
}

/** Estado de la ubicación elegida (por autocompletado de Places, GPS, o arrastrando el pin del mapa). */
data class SelectedLocation(
    val address: String,
    val latitude: Double,
    val longitude: Double
)

class CreateSpotViewModel(
    private val spotRepository: SpotRepository,
    private val categoryRepository: CategoryRepository,
    private val locationRepository: LocationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<CreateSpotUiState>(CreateSpotUiState.Idle)
    val uiState: StateFlow<CreateSpotUiState> = _uiState.asStateFlow()

    private val _addressPredictions = MutableStateFlow<List<AddressPrediction>>(emptyList())
    val addressPredictions: StateFlow<List<AddressPrediction>> = _addressPredictions.asStateFlow()

    private val _selectedLocation = MutableStateFlow<SelectedLocation?>(null)
    val selectedLocation: StateFlow<SelectedLocation?> = _selectedLocation.asStateFlow()

    private val _locationLoading = MutableStateFlow(false)
    val locationLoading: StateFlow<Boolean> = _locationLoading.asStateFlow()

    private var autocompleteJob: Job? = null

    init {
        loadCategories()
    }

    private fun loadCategories() {
        _uiState.value = CreateSpotUiState.Loading
        viewModelScope.launch {
            when (val result = categoryRepository.listAll()) {
                is ApiResult.Success -> _uiState.value = CreateSpotUiState.CategoriesLoaded(result.data)
                is ApiResult.Error -> _uiState.value = CreateSpotUiState.Error(result.message)
            }
        }
    }

    /** Se llama en cada cambio del campo de dirección; hace debounce para no saturar la API. */
    fun onAddressQueryChanged(query: String) {
        autocompleteJob?.cancel()
        if (query.length < 3) {
            _addressPredictions.value = emptyList()
            return
        }
        autocompleteJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            _addressPredictions.value = locationRepository.autocomplete(query)
        }
    }

    fun onPredictionSelected(prediction: AddressPrediction) {
        _addressPredictions.value = emptyList()
        viewModelScope.launch {
            locationRepository.fetchPlace(prediction.placeId)?.let { place ->
                _selectedLocation.value = SelectedLocation(place.address, place.latitude, place.longitude)
            }
        }
    }

    /** El caller ya debe haber verificado/pedido el permiso ACCESS_FINE_LOCATION. */
    fun onUseCurrentLocation() {
        _locationLoading.value = true
        viewModelScope.launch {
            val place: PlaceLocation? = locationRepository.getCurrentLocation()
            _locationLoading.value = false
            if (place != null) {
                _selectedLocation.value = SelectedLocation(place.address, place.latitude, place.longitude)
            } else {
                _uiState.value = CreateSpotUiState.Error(
                    "No se pudo obtener tu ubicación. Verifica que el GPS esté activado y vuelve a intentar."
                )
            }
        }
    }

    /**
     * El mapa (tocar o arrastrar el pin) también fija la ubicación manualmente. Cuando no
     * viene una dirección ya resuelta (es decir, el usuario tocó el mapa directamente en vez
     * de elegir una sugerencia de Places), hacemos reverse geocoding del punto para
     * autocompletar la dirección con la que "da" el propio mapa — igual que hace Google Maps —
     * en vez de dejar el campo vacío o con la dirección anterior.
     */
    fun onMapLocationPicked(latitude: Double, longitude: Double, address: String? = null) {
        // Actualiza la posición de inmediato (para que el mapa/marcador respondan sin esperar
        // red), conservando la dirección anterior mientras se resuelve la nueva si aplica.
        _selectedLocation.value = SelectedLocation(
            address = address ?: _selectedLocation.value?.address.orEmpty(),
            latitude = latitude,
            longitude = longitude
        )

        if (address == null) {
            viewModelScope.launch {
                val resolvedAddress = locationRepository.reverseGeocodeAddress(latitude, longitude)
                if (resolvedAddress != null) {
                    // Solo aplicamos el resultado si el pin no se movió de nuevo mientras se
                    // resolvía la dirección (evita pisar una ubicación más reciente con una
                    // respuesta tardía de una consulta anterior).
                    val current = _selectedLocation.value
                    if (current != null && current.latitude == latitude && current.longitude == longitude) {
                        _selectedLocation.value = current.copy(address = resolvedAddress)
                    }
                }
            }
        }
    }

    fun createSpot(
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        address: String,
        categoryId: Long,
        mediaFile: File?,
        mediaContentType: String?
    ) {
        _uiState.value = CreateSpotUiState.Loading
        viewModelScope.launch {
            val request = SpotCreateRequest(
                name = name,
                description = description,
                latitude = latitude,
                longitude = longitude,
                address = address,
                categoryId = categoryId
            )

            when (val result = spotRepository.create(request)) {
                is ApiResult.Error -> _uiState.value = CreateSpotUiState.Error(result.message)
                is ApiResult.Success -> {
                    val spotId = result.data.id

                    // Si hay archivo multimedia, subirlo via presigned URL
                    if (mediaFile != null && mediaContentType != null) {
                        when (val uploadResult = spotRepository.uploadMedia(spotId, mediaFile, mediaContentType)) {
                            is ApiResult.Error -> {
                                _uiState.value = CreateSpotUiState.Error(
                                    "El spot se creó, pero no se pudo subir la imagen: ${uploadResult.message}"
                                )
                                return@launch
                            }
                            is ApiResult.Success -> { /* multimedia subido correctamente */ }
                        }
                    }

                    _uiState.value = CreateSpotUiState.Success(spotId)
                }
            }
        }
    }

    fun resetState() {
        _uiState.value = CreateSpotUiState.Idle
    }

    companion object {
        private const val DEBOUNCE_MS = 350L
    }
}

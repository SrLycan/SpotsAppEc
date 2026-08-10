package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import com.spotsapp.mobile.data.remote.dto.Rarity
import com.spotsapp.mobile.data.remote.dto.ReviewDto
import com.spotsapp.mobile.data.remote.dto.SpotApproveRequest
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.remote.dto.SpotRejectRequest
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.CategoryRepository
import com.spotsapp.mobile.data.repository.ReviewRepository
import com.spotsapp.mobile.data.repository.SpotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AdminUiState {
    data object Loading : AdminUiState()
    data class Success(val pendingSpots: List<SpotDto>) : AdminUiState()
    data class ActionSuccess(val message: String) : AdminUiState()
    data class Error(val message: String) : AdminUiState()
}

/**
 * Punto pedido: además de aprobar/rechazar (ya existía), el panel de Admin ahora también
 * cubre eliminar spots ya publicados, crear/eliminar categorías, y eliminar reseñas — todo
 * lo que el backend ya reservaba para ADMIN pero no tenía ningún lugar en la app para usarse.
 *
 * Se mantiene el StateFlow de "pendientes" (uiState) intacto, sin tocar su lógica — las
 * pestañas nuevas usan sus propios StateFlow independientes para no arriesgar ese flujo ya
 * probado.
 */
class AdminViewModel(
    private val spotRepository: SpotRepository,
    private val categoryRepository: CategoryRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    // ---------------------------------------------------------------------------------------
    // Pendientes (sin cambios de comportamiento respecto a antes)
    // ---------------------------------------------------------------------------------------
    private val _uiState = MutableStateFlow<AdminUiState>(AdminUiState.Loading)
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        loadPendingSpots()
    }

    fun loadPendingSpots() {
        _uiState.value = AdminUiState.Loading
        viewModelScope.launch {
            when (val result = spotRepository.listPending()) {
                is ApiResult.Success -> _uiState.value = AdminUiState.Success(result.data)
                is ApiResult.Error -> _uiState.value = AdminUiState.Error(result.message)
            }
        }
    }

    fun approveSpot(spotId: Long, rarity: Rarity, pointsReward: Int) {
        viewModelScope.launch {
            _uiState.value = AdminUiState.Loading
            val request = SpotApproveRequest(rarity = rarity, pointsReward = pointsReward)
            when (val result = spotRepository.approve(spotId, request)) {
                is ApiResult.Success -> {
                    _uiState.value = AdminUiState.ActionSuccess("Spot aprobado exitosamente")
                    loadPendingSpots()
                }
                is ApiResult.Error -> _uiState.value = AdminUiState.Error(result.message)
            }
        }
    }

    fun rejectSpot(spotId: Long, reason: String) {
        viewModelScope.launch {
            _uiState.value = AdminUiState.Loading
            val request = SpotRejectRequest(rejectionReason = reason)
            when (val result = spotRepository.reject(spotId, request)) {
                is ApiResult.Success -> {
                    _uiState.value = AdminUiState.ActionSuccess("Spot rechazado")
                    loadPendingSpots()
                }
                is ApiResult.Error -> _uiState.value = AdminUiState.Error(result.message)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Spots publicados — eliminar (nuevo). Reutiliza GET /spots (públicos, ya aprobados);
    // no existe un endpoint "todos los spots sin importar estado" en el backend actual.
    // ---------------------------------------------------------------------------------------
    private val _publishedSpots = MutableStateFlow<List<SpotDto>>(emptyList())
    val publishedSpots: StateFlow<List<SpotDto>> = _publishedSpots.asStateFlow()

    private val _publishedSpotsLoading = MutableStateFlow(false)
    val publishedSpotsLoading: StateFlow<Boolean> = _publishedSpotsLoading.asStateFlow()

    fun loadPublishedSpots() {
        _publishedSpotsLoading.value = true
        viewModelScope.launch {
            when (val result = spotRepository.listApproved(rarity = null, categoryId = null)) {
                is ApiResult.Success -> _publishedSpots.value = result.data
                is ApiResult.Error -> Unit // se deja la lista anterior; el error puntual se puede reintentar con el refresh
            }
            _publishedSpotsLoading.value = false
        }
    }

    fun deleteSpot(spotId: Long, onResult: (errorMessage: String?) -> Unit) {
        viewModelScope.launch {
            when (val result = spotRepository.delete(spotId)) {
                is ApiResult.Success -> {
                    _publishedSpots.value = _publishedSpots.value.filterNot { it.id == spotId }
                    onResult(null)
                }
                is ApiResult.Error -> onResult(result.message)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Categorías — crear/eliminar (nuevo)
    // ---------------------------------------------------------------------------------------
    private val _categories = MutableStateFlow<List<CategoryResponse>>(emptyList())
    val categories: StateFlow<List<CategoryResponse>> = _categories.asStateFlow()

    private val _categoriesLoading = MutableStateFlow(false)
    val categoriesLoading: StateFlow<Boolean> = _categoriesLoading.asStateFlow()

    fun loadCategories() {
        _categoriesLoading.value = true
        viewModelScope.launch {
            when (val result = categoryRepository.listAll()) {
                is ApiResult.Success -> _categories.value = result.data
                is ApiResult.Error -> Unit
            }
            _categoriesLoading.value = false
        }
    }

    fun createCategory(name: String, description: String?, onResult: (errorMessage: String?) -> Unit) {
        viewModelScope.launch {
            when (val result = categoryRepository.create(name, description)) {
                is ApiResult.Success -> {
                    _categories.value = _categories.value + result.data
                    onResult(null)
                }
                is ApiResult.Error -> onResult(result.message)
            }
        }
    }

    fun deleteCategory(categoryId: Long, onResult: (errorMessage: String?) -> Unit) {
        viewModelScope.launch {
            when (val result = categoryRepository.delete(categoryId)) {
                is ApiResult.Success -> {
                    _categories.value = _categories.value.filterNot { it.id == categoryId }
                    onResult(null)
                }
                is ApiResult.Error -> onResult(result.message)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Reseñas de un spot — ver/eliminar (nuevo). No hay endpoint "todas las reseñas" en el
    // backend, así que se navega spot -> sus reseñas (ver AdminScreen, botón en cada spot).
    // ---------------------------------------------------------------------------------------
    private val _reviewsForSpot = MutableStateFlow<List<ReviewDto>>(emptyList())
    val reviewsForSpot: StateFlow<List<ReviewDto>> = _reviewsForSpot.asStateFlow()

    private val _reviewsLoading = MutableStateFlow(false)
    val reviewsLoading: StateFlow<Boolean> = _reviewsLoading.asStateFlow()

    fun loadReviewsForSpot(spotId: Long) {
        _reviewsLoading.value = true
        viewModelScope.launch {
            when (val result = reviewRepository.getReviews(spotId)) {
                is ApiResult.Success -> _reviewsForSpot.value = result.data
                is ApiResult.Error -> Unit
            }
            _reviewsLoading.value = false
        }
    }

    fun deleteReview(reviewId: Long, onResult: (errorMessage: String?) -> Unit) {
        viewModelScope.launch {
            when (val result = reviewRepository.delete(reviewId)) {
                is ApiResult.Success -> {
                    _reviewsForSpot.value = _reviewsForSpot.value.filterNot { it.id == reviewId }
                    onResult(null)
                }
                is ApiResult.Error -> onResult(result.message)
            }
        }
    }

    fun clearReviews() {
        _reviewsForSpot.value = emptyList()
    }
}

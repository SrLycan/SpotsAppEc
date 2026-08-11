package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import com.spotsapp.mobile.data.remote.dto.MediaDto
import com.spotsapp.mobile.data.remote.dto.MediaType
import com.spotsapp.mobile.data.remote.dto.Rarity
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.CategoryRepository
import com.spotsapp.mobile.data.repository.SpotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class ExploreUiState {
    data object Loading : ExploreUiState()
    data class Success(val spots: List<SpotDto>) : ExploreUiState()
    data class Error(val message: String) : ExploreUiState()
}

class ExploreViewModel(
    private val spotRepository: SpotRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ExploreUiState>(ExploreUiState.Loading)
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private val _selectedRarity = MutableStateFlow<Rarity?>(null)
    val selectedRarity: StateFlow<Rarity?> = _selectedRarity.asStateFlow()

    // Punto 3 pedido: filtro por categoría (las que haya creado el admin), con el mismo
    // trato que el filtro de rareza — ambos se mandan juntos al backend (punto 4 pedido:
    // "filtro global" por categoría + nivel), que ya soporta los dos query params a la vez
    // (GET /spots?categoryId=&rarity=).
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryResponse>>(emptyList())
    val categories: StateFlow<List<CategoryResponse>> = _categories.asStateFlow()

    init {
        loadCategories()
        loadSpots()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            when (val result = categoryRepository.listAll()) {
                is ApiResult.Success -> _categories.value = result.data
                is ApiResult.Error -> Unit // el filtro de categorías simplemente no aparece; no es un error bloqueante
            }
        }
    }

    fun onRarityFilterChanged(rarity: Rarity?) {
        _selectedRarity.value = rarity
        loadSpots()
    }

    fun onCategoryFilterChanged(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
        loadSpots()
    }

    fun clearFilters() {
        _selectedRarity.value = null
        _selectedCategoryId.value = null
        loadSpots()
    }

    fun loadSpots() {
        _uiState.value = ExploreUiState.Loading
        viewModelScope.launch {
            when (
                val result = spotRepository.listApproved(
                    rarity = _selectedRarity.value,
                    categoryId = _selectedCategoryId.value
                )
            ) {
                is ApiResult.Success -> _uiState.value = ExploreUiState.Success(result.data)
                is ApiResult.Error -> _uiState.value = ExploreUiState.Error(result.message)
            }
        }
    }

    /** Punto 5 pedido: primera imagen de un spot, para la vista previa al tocar un marcador. */
    suspend fun fetchFirstImageUrl(spotId: Long): String? {
        return when (val result = spotRepository.getMedia(spotId)) {
            is ApiResult.Success -> result.data.firstOrNull { it.type == MediaType.IMAGE }?.url
            is ApiResult.Error -> null
        }
    }
}

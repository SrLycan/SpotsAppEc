package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.SpotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class FeedUiState {
    data object Loading : FeedUiState()
    data class Success(val spots: List<SpotDto>, val thumbnails: Map<Long, String>) : FeedUiState()
    data class Error(val message: String) : FeedUiState()
}

class FeedViewModel(private val spotRepository: SpotRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    init {
        loadFeed()
    }

    fun loadFeed() {
        _uiState.value = FeedUiState.Loading
        viewModelScope.launch {
            when (val result = spotRepository.getFeed()) {
                is ApiResult.Success -> {
                    // Trae la miniatura (primera imagen) de cada spot del feed en paralelo,
                    // igual que ya se hace en "Mis Spots"/"Ver todos", para que el feed
                    // muestre la foto real que subió cada usuario en vez de un placeholder.
                    val thumbnails = spotRepository.getThumbnails(result.data.map { it.id })
                    _uiState.value = FeedUiState.Success(result.data, thumbnails)
                }
                is ApiResult.Error -> _uiState.value = FeedUiState.Error(result.message)
            }
        }
    }
}

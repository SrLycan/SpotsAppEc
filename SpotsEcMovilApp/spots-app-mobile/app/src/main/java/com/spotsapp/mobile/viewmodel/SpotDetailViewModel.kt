package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.MediaDto
import com.spotsapp.mobile.data.remote.dto.ReviewCreateRequest
import com.spotsapp.mobile.data.remote.dto.ReviewDto
import com.spotsapp.mobile.data.remote.dto.ReviewUpdateRequest
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.ReviewRepository
import com.spotsapp.mobile.data.repository.SpotRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SpotDetailUiState {
    data object Loading : SpotDetailUiState()
    data class Success(val spot: SpotDto, val media: List<MediaDto>, val reviews: List<ReviewDto>) : SpotDetailUiState()
    data class Error(val message: String) : SpotDetailUiState()
}

/** Estado del borrado del spot actual, independiente de [SpotDetailUiState] (que es de carga). */
sealed class SpotDeleteState {
    data object Idle : SpotDeleteState()
    data object Deleting : SpotDeleteState()
    data object Deleted : SpotDeleteState()
    data class Error(val message: String) : SpotDeleteState()
}

/** Estado de crear/editar/borrar UNA reseña (la del usuario logueado sobre este spot). */
sealed class ReviewActionState {
    data object Idle : ReviewActionState()
    data object Submitting : ReviewActionState()
    data object Success : ReviewActionState()
    data class Error(val message: String) : ReviewActionState()
}

class SpotDetailViewModel(
    private val spotRepository: SpotRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<SpotDetailUiState>(SpotDetailUiState.Loading)
    val uiState: StateFlow<SpotDetailUiState> = _uiState.asStateFlow()

    private val _deleteState = MutableStateFlow<SpotDeleteState>(SpotDeleteState.Idle)
    val deleteState: StateFlow<SpotDeleteState> = _deleteState.asStateFlow()

    private val _reviewActionState = MutableStateFlow<ReviewActionState>(ReviewActionState.Idle)
    val reviewActionState: StateFlow<ReviewActionState> = _reviewActionState.asStateFlow()

    fun load(spotId: Long) {
        _uiState.value = SpotDetailUiState.Loading
        viewModelScope.launch {
            val spot = async { spotRepository.getById(spotId) }
            val media = async { spotRepository.getMedia(spotId) }
            val reviews = async { spotRepository.getReviews(spotId) }
            when (val spotResult = spot.await()) {
                is ApiResult.Error -> _uiState.value = SpotDetailUiState.Error(spotResult.message)
                is ApiResult.Success -> {
                    val mediaResult = media.await()
                    val reviewResult = reviews.await()
                    if (mediaResult is ApiResult.Error) _uiState.value = SpotDetailUiState.Error(mediaResult.message)
                    else if (reviewResult is ApiResult.Error) _uiState.value = SpotDetailUiState.Error(reviewResult.message)
                    else _uiState.value = SpotDetailUiState.Success(
                        spotResult.data,
                        (mediaResult as ApiResult.Success).data,
                        (reviewResult as ApiResult.Success).data
                    )
                }
            }
        }
    }

    /** Borra el spot actual (solo debe invocarse cuando el usuario logueado es el dueño). */
    fun delete(spotId: Long) {
        _deleteState.value = SpotDeleteState.Deleting
        viewModelScope.launch {
            when (val result = spotRepository.delete(spotId)) {
                is ApiResult.Success -> _deleteState.value = SpotDeleteState.Deleted
                is ApiResult.Error -> _deleteState.value = SpotDeleteState.Error(result.message)
            }
        }
    }

    /** Limpia el error de borrado tras mostrarlo, sin tocar el resto del estado. */
    fun clearDeleteError() {
        if (_deleteState.value is SpotDeleteState.Error) {
            _deleteState.value = SpotDeleteState.Idle
        }
    }

    /**
     * Crea una reseña nueva, o actualiza la existente si [existingReviewId] no es null (edición
     * de "mi reseña"). Al terminar con éxito, recarga el spot completo para que la lista de
     * reseñas en pantalla se actualice sin tener que salir y volver a entrar al detalle.
     */
    fun submitReview(spotId: Long, existingReviewId: Long?, rating: Int, comment: String?) {
        _reviewActionState.value = ReviewActionState.Submitting
        viewModelScope.launch {
            val result = if (existingReviewId != null) {
                reviewRepository.update(existingReviewId, ReviewUpdateRequest(rating = rating, comment = comment))
            } else {
                reviewRepository.create(ReviewCreateRequest(spotId = spotId, rating = rating, comment = comment))
            }
            when (result) {
                is ApiResult.Success -> {
                    _reviewActionState.value = ReviewActionState.Success
                    load(spotId)
                }
                is ApiResult.Error -> _reviewActionState.value = ReviewActionState.Error(result.message)
            }
        }
    }

    /** Borra "mi reseña" y recarga el spot para reflejar el cambio en la lista. */
    fun deleteReview(spotId: Long, reviewId: Long) {
        _reviewActionState.value = ReviewActionState.Submitting
        viewModelScope.launch {
            when (val result = reviewRepository.delete(reviewId)) {
                is ApiResult.Success -> {
                    _reviewActionState.value = ReviewActionState.Success
                    load(spotId)
                }
                is ApiResult.Error -> _reviewActionState.value = ReviewActionState.Error(result.message)
            }
        }
    }

    /** Vuelve el estado de la acción de reseña a Idle (tras cerrar el diálogo o el error). */
    fun clearReviewActionState() {
        _reviewActionState.value = ReviewActionState.Idle
    }
}

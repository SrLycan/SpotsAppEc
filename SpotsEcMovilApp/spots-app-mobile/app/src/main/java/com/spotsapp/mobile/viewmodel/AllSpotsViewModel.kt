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

sealed class AllSpotsUiState {
    data object Loading : AllSpotsUiState()
    data class Success(
        val spots: List<SpotDto>,
        val thumbnails: Map<Long, String>,
        // true = es "mi perfil" (se permite eliminar con swipe); false = perfil ajeno (solo lectura).
        val isOwnProfile: Boolean
    ) : AllSpotsUiState()
    data class Error(val message: String) : AllSpotsUiState()
}

/**
 * Pantalla "Ver todos" del perfil.
 *
 * - Perfil propio: reutiliza GET /spots/me (mismo endpoint que ya usa ProfileViewModel para
 *   "Mis Spots").
 * - Perfil ajeno: el backend no expone "spots por usuario", así que se filtran los APPROVED
 *   de GET /spots (público, el mismo criterio del mapa) por ownerUsername.
 */
class AllSpotsViewModel(
    private val spotRepository: SpotRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AllSpotsUiState>(AllSpotsUiState.Loading)
    val uiState: StateFlow<AllSpotsUiState> = _uiState.asStateFlow()

    private var currentUsername: String = ""
    private var currentIsOwnProfile: Boolean = true

    fun loadSpots(username: String, isOwnProfile: Boolean = true) {
        currentUsername = username
        currentIsOwnProfile = isOwnProfile
        _uiState.value = AllSpotsUiState.Loading
        viewModelScope.launch {
            val result = if (isOwnProfile) {
                spotRepository.listMine()
            } else {
                spotRepository.listPublishedBy(username)
            }
            when (result) {
                is ApiResult.Success -> {
                    val thumbnails = spotRepository.getThumbnails(result.data.map { it.id })
                    _uiState.value = AllSpotsUiState.Success(result.data, thumbnails, isOwnProfile)
                }
                is ApiResult.Error -> {
                    _uiState.value = AllSpotsUiState.Error(result.message)
                }
            }
        }
    }

    /**
     * Elimina un spot propio (swipe para borrar en "Ver todos"). Al terminar, sea cual sea
     * el resultado, se vuelve a pedir la lista completa al backend (en vez de solo quitar el
     * item en memoria) para que la pantalla quede 100% sincronizada con el servidor y no se
     * arrastren datos viejos si algo más cambió entre tanto.
     */
    fun deleteSpot(id: Long, onResult: (success: Boolean, errorMessage: String?) -> Unit) {
        viewModelScope.launch {
            when (val result = spotRepository.delete(id)) {
                is ApiResult.Success -> {
                    onResult(true, null)
                    loadSpots(currentUsername, currentIsOwnProfile)
                }
                is ApiResult.Error -> {
                    onResult(false, result.message)
                    // Recargamos igual: si el borrado falló por 404 (ya no existe) u otra causa,
                    // esto refresca la vista para que no quede desalineada con el backend.
                    loadSpots(currentUsername, currentIsOwnProfile)
                }
            }
        }
    }
}

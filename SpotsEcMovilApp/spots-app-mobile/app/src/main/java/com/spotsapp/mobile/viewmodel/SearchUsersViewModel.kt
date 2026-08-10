package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.StatsResponse
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.FollowRepository
import com.spotsapp.mobile.data.repository.StatsRepository
import com.spotsapp.mobile.util.resolveImageUrl
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SearchUsersUiState {
    data object Idle : SearchUsersUiState()
    data object Loading : SearchUsersUiState()
    data class UserFound(val stats: StatsResponse, val isFollowing: Boolean) : SearchUsersUiState()
    data class Error(val message: String) : SearchUsersUiState()
}

/**
 * Buscador de usuarios (Fase 10.5).
 *
 * - Al buscar se traen EN PARALELO las stats del usuario y la lista "a quién sigo"
 *   (GET /follows/me/following) para saber si ya lo sigo y pintar UN solo botón
 *   (Seguir o Dejar de seguir), nunca los dos juntos.
 * - stats.avatarUrl viene como ruta relativa ("/profile/{user}/avatar"); se combina con la
 *   base URL del cliente (la misma que ya usa Retrofit) para que Coil pueda cargar la foto.
 * - Seguir / dejar de seguir ya no reemplaza la tarjeta con un mensaje: actualiza el estado
 *   de seguimiento en su lugar y avisa por snackbar vía [followMessage].
 */
class SearchUsersViewModel(
    private val statsRepository: StatsRepository,
    private val followRepository: FollowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SearchUsersUiState>(SearchUsersUiState.Idle)
    val uiState: StateFlow<SearchUsersUiState> = _uiState.asStateFlow()

    /** Mensajes efímeros (seguir/dejar de seguir, con su error si lo hay) para el Snackbar. */
    private val _followMessage = MutableStateFlow<String?>(null)
    val followMessage: StateFlow<String?> = _followMessage.asStateFlow()

    /** Evita que un doble toque dispare dos follow/unfollow seguidos (409/404 en el segundo). */
    private var followActionInProgress = false

    fun searchUser(username: String) {
        if (username.isBlank()) {
            _uiState.value = SearchUsersUiState.Error("Ingresa un nombre de usuario")
            return
        }
        _uiState.value = SearchUsersUiState.Loading
        viewModelScope.launch {
            val target = username.trim()
            val statsDeferred = async { statsRepository.getStats(target) }
            // Sin sesión (o token vencido) getFollowing falla con 401: en ese caso se asume
            // "no lo sigues" — seguir sin sesión mostrará su propio error en el snackbar.
            val followingDeferred = async { followRepository.getFollowing() }

            when (val statsResult = statsDeferred.await()) {
                is ApiResult.Success -> {
                    val following = (followingDeferred.await() as? ApiResult.Success)?.data ?: emptyList()
                    val stats = statsResult.data.copy(
                        avatarUrl = resolveImageUrl(statsResult.data.avatarUrl),
                        bannerUrl = resolveImageUrl(statsResult.data.bannerUrl)
                    )
                    _uiState.value = SearchUsersUiState.UserFound(
                        stats = stats,
                        isFollowing = following.any { it.username == stats.username }
                    )
                }
                is ApiResult.Error -> _uiState.value = SearchUsersUiState.Error(statsResult.message)
            }
        }
    }

    fun followUser(username: String) {
        if (followActionInProgress) return
        followActionInProgress = true
        viewModelScope.launch {
            try {
                when (val result = followRepository.follow(username)) {
                    is ApiResult.Success -> {
                        updateIsFollowing(username, isFollowing = true)
                        _followMessage.value = "Ahora sigues a $username"
                    }
                    is ApiResult.Error -> _followMessage.value = result.message
                }
            } finally {
                followActionInProgress = false
            }
        }
    }

    fun unfollowUser(username: String) {
        if (followActionInProgress) return
        followActionInProgress = true
        viewModelScope.launch {
            try {
                when (val result = followRepository.unfollow(username)) {
                    is ApiResult.Success -> {
                        updateIsFollowing(username, isFollowing = false)
                        _followMessage.value = "Has dejado de seguir a $username."
                    }
                    is ApiResult.Error -> _followMessage.value = result.message
                }
            } finally {
                followActionInProgress = false
            }
        }
    }

    /**
     * Re-consulta el estado de seguimiento del usuario mostrado. Se llama al volver a esta
     * pantalla (ON_RESUME): si se siguió/dejó de seguir al usuario desde su perfil, la tarjeta
     * no debe quedar desactualizada.
     */
    fun refreshFollowState() {
        val current = _uiState.value
        if (current !is SearchUsersUiState.UserFound) return
        viewModelScope.launch {
            val following = (followRepository.getFollowing() as? ApiResult.Success)?.data ?: emptyList()
            val isFollowing = following.any { it.username == current.stats.username }
            if (isFollowing != current.isFollowing) {
                _uiState.value = current.copy(isFollowing = isFollowing)
            }
        }
    }

    private fun updateIsFollowing(username: String, isFollowing: Boolean) {
        val current = _uiState.value
        if (current is SearchUsersUiState.UserFound && current.stats.username == username) {
            _uiState.value = current.copy(isFollowing = isFollowing)
        }
    }

    fun clearFollowMessage() {
        _followMessage.value = null
    }

    fun resetState() {
        _uiState.value = SearchUsersUiState.Idle
    }
}

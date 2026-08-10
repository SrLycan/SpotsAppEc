package com.spotsapp.mobile.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.remote.dto.FollowResponse
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.remote.dto.StatsResponse
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.FollowRepository
import com.spotsapp.mobile.data.repository.ProfileImageRepository
import com.spotsapp.mobile.data.repository.SpotRepository
import com.spotsapp.mobile.data.repository.StatsRepository
import com.spotsapp.mobile.util.resolveImageUrl
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileData(
    val stats: StatsResponse? = null,
    val mySpots: List<SpotDto> = emptyList(),
    val followers: List<FollowResponse> = emptyList(),
    val following: List<FollowResponse> = emptyList(),
    // spotId -> URL de la primera imagen del spot (para que la lista de spots muestre miniatura
    // sin tener que entrar al detalle de cada uno).
    val spotThumbnails: Map<Long, String> = emptyMap(),
    // Solo tiene sentido en el perfil de OTRO usuario: true si el usuario logueado ya lo sigue
    // (para pintar un único botón Seguir / Dejar de seguir).
    val isFollowing: Boolean = false
)

sealed class ProfileUiState {
    data object Loading : ProfileUiState()
    data class Success(val data: ProfileData) : ProfileUiState()
    data class Error(val message: String) : ProfileUiState()
}

class ProfileViewModel(
    private val spotRepository: SpotRepository,
    private val statsRepository: StatsRepository,
    private val followRepository: FollowRepository,
    private val profileImageRepository: ProfileImageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    /** Errores de seguir/dejar de seguir en el perfil ajeno (se muestran en el mismo Snackbar). */
    private val _followError = MutableStateFlow<String?>(null)
    val followError: StateFlow<String?> = _followError.asStateFlow()

    private var currentUsername: String = ""

    /** Evita que un doble toque dispare dos follow/unfollow seguidos (409/404 en el segundo). */
    private var followActionInProgress = false

    /** Sube la nueva foto de perfil y, si el backend la acepta, recarga el perfil para
     *  reflejar la URL real (ya no la vista previa local). */
    fun uploadAvatar(uri: Uri) {
        viewModelScope.launch {
            when (val result = profileImageRepository.uploadAvatar(uri)) {
                is ApiResult.Success -> loadProfile(currentUsername)
                is ApiResult.Error -> _uploadError.value = result.message
            }
        }
    }

    fun uploadBanner(uri: Uri) {
        viewModelScope.launch {
            when (val result = profileImageRepository.uploadBanner(uri)) {
                is ApiResult.Success -> loadProfile(currentUsername)
                is ApiResult.Error -> _uploadError.value = result.message
            }
        }
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun clearFollowError() {
        _followError.value = null
    }

    /**
     * Carga el perfil indicado.
     *
     * - Perfil PROPIO ([isOwnProfile] = true): spots vía GET /spots/me y contadores de
     *   seguidores/seguidos vía los endpoints "me" (los únicos que existen).
     * - Perfil de OTRO usuario: el backend no expone "spots por usuario", así que los spots
     *   publicados se obtienen filtrando GET /spots (público, solo APPROVED — el mismo criterio
     *   del mapa) por ownerUsername. Los contadores ajenos no se muestran.
     * - En perfiles ajenos también se consulta /follows/me/following para saber si ya se sigue
     *   a ese usuario y pintar el botón correcto.
     */
    fun loadProfile(username: String, isOwnProfile: Boolean = true) {
        currentUsername = username
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            val statsDeferred = async { statsRepository.getStats(username) }
            val spotsDeferred = async {
                if (isOwnProfile) spotRepository.listMine()
                else spotRepository.listPublishedBy(username)
            }
            val followersDeferred = async {
                if (isOwnProfile) followRepository.getFollowers()
                else ApiResult.Success(emptyList<FollowResponse>())
            }
            val followingDeferred = async {
                if (isOwnProfile) followRepository.getFollowing()
                else ApiResult.Success(emptyList<FollowResponse>())
            }
            val isFollowingDeferred = async {
                if (isOwnProfile) {
                    false
                } else {
                    (followRepository.getFollowing() as? ApiResult.Success)?.data?.any { it.username == username } ?: false
                }
            }

            val statsResult = statsDeferred.await()
            val spotsResult = spotsDeferred.await()
            val followersResult = followersDeferred.await()
            val followingResult = followingDeferred.await()
            val isFollowing = isFollowingDeferred.await()

            val errors = listOfNotNull(
                statsResult.takeIf { it is ApiResult.Error }?.let { (it as ApiResult.Error).message },
                spotsResult.takeIf { it is ApiResult.Error }?.let { (it as ApiResult.Error).message },
                followersResult.takeIf { it is ApiResult.Error }?.let { (it as ApiResult.Error).message },
                followingResult.takeIf { it is ApiResult.Error }?.let { (it as ApiResult.Error).message }
            )

            if (errors.isNotEmpty()) {
                _uiState.value = ProfileUiState.Error(errors.first())
            } else {
                val mySpots = (spotsResult as ApiResult.Success).data
                // Miniaturas de los spots, para que la lista no dependa de entrar al detalle
                // de cada spot para ver su imagen.
                val thumbnails = spotRepository.getThumbnails(mySpots.map { it.id })

                val stats = (statsResult as ApiResult.Success).data
                val statsWithAbsoluteUrls = stats.copy(
                    avatarUrl = resolveImageUrl(stats.avatarUrl),
                    bannerUrl = resolveImageUrl(stats.bannerUrl)
                )

                _uiState.value = ProfileUiState.Success(
                    ProfileData(
                        stats = statsWithAbsoluteUrls,
                        mySpots = mySpots,
                        followers = (followersResult as ApiResult.Success).data,
                        following = (followingResult as ApiResult.Success).data,
                        spotThumbnails = thumbnails,
                        isFollowing = isFollowing
                    )
                )
            }
        }
    }

    fun followUser(username: String) {
        if (followActionInProgress) return
        followActionInProgress = true
        viewModelScope.launch {
            try {
                when (val result = followRepository.follow(username)) {
                    is ApiResult.Success -> setFollowing(username, isFollowing = true)
                    is ApiResult.Error -> _followError.value = result.message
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
                    is ApiResult.Success -> setFollowing(username, isFollowing = false)
                    is ApiResult.Error -> _followError.value = result.message
                }
            } finally {
                followActionInProgress = false
            }
        }
    }

    private fun setFollowing(username: String, isFollowing: Boolean) {
        val current = _uiState.value
        if (current is ProfileUiState.Success && current.data.stats?.username == username) {
            _uiState.value = current.copy(data = current.data.copy(isFollowing = isFollowing))
        }
    }
}

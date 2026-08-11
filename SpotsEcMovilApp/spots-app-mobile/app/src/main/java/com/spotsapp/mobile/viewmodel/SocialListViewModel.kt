package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.repository.ApiResult
import com.spotsapp.mobile.data.repository.FollowRepository
import com.spotsapp.mobile.data.repository.StatsRepository
import com.spotsapp.mobile.util.resolveImageUrl
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Qué lista se está mostrando: quién te sigue (FOLLOWERS) o a quién sigues (FOLLOWING). */
enum class SocialListType { FOLLOWERS, FOLLOWING }

data class SocialListEntry(
    val username: String,
    /** Fecha (ISO-8601) en que se siguió a este usuario. */
    val followedAt: String? = null,
    /** URL absoluta del avatar (null si el usuario no tiene foto o falló la consulta). */
    val avatarUrl: String? = null,
    /** true si el usuario logueado ya sigue a esta persona — en "Seguidores" permite seguir de vuelta. */
    val isFollowing: Boolean = false
)

sealed class SocialListUiState {
    data object Loading : SocialListUiState()
    data class Success(val entries: List<SocialListEntry>) : SocialListUiState()
    data class Error(val message: String) : SocialListUiState()
}

/**
 * Lista de "Seguidores" / "Seguidos" del perfil propio (las tarjetas sociales del perfil antes
 * no hacían nada). Trae la lista desde /follows/me/followers o /follows/me/following, y en
 * paralelo:
 * - La lista de "a quién sigo", para saber (en la pestaña Seguidores) si ya se sigue de vuelta
 *   a esa persona y mostrar el botón correcto (Seguir / Dejar de seguir).
 * - Los avatares (stats por usuario) para que la lista se vea como el resto de la app.
 */
class SocialListViewModel(
    private val followRepository: FollowRepository,
    private val statsRepository: StatsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SocialListUiState>(SocialListUiState.Loading)
    val uiState: StateFlow<SocialListUiState> = _uiState.asStateFlow()

    /** Mensajes efímeros (seguir/dejar de seguir y sus errores) para el Snackbar. */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Usuarios con una acción (seguir/dejar de seguir) en vuelo — evita el doble toque. */
    private val _pendingActions = MutableStateFlow<Set<String>>(emptySet())
    val pendingActions: StateFlow<Set<String>> = _pendingActions.asStateFlow()

    private var currentType: SocialListType = SocialListType.FOLLOWERS

    fun load(type: SocialListType) {
        currentType = type
        _uiState.value = SocialListUiState.Loading
        viewModelScope.launch {
            val listDeferred = async {
                when (type) {
                    SocialListType.FOLLOWERS -> followRepository.getFollowers()
                    SocialListType.FOLLOWING -> followRepository.getFollowing()
                }
            }
            // Mi lista de seguidos: solo hace falta en "Seguidores" para saber a quién ya sigo
            // de vuelta. En "Seguidos" la lista YA es mi lista de seguidos (todos isFollowing=true),
            // así que se evita una segunda llamada idéntica al mismo endpoint.
            val followingDeferred = async {
                if (type == SocialListType.FOLLOWING) {
                    emptyList()
                } else {
                    (followRepository.getFollowing() as? ApiResult.Success)?.data ?: emptyList()
                }
            }

            val listResult = listDeferred.await()
            val following = followingDeferred.await()

            when (listResult) {
                is ApiResult.Error -> _uiState.value = SocialListUiState.Error(listResult.message)
                is ApiResult.Success -> {
                    val baseEntries = listResult.data.map { fb ->
                        SocialListEntry(
                            username = fb.username,
                            followedAt = fb.followedAt,
                            isFollowing = when (type) {
                                SocialListType.FOLLOWING -> true
                                SocialListType.FOLLOWERS -> following.any { it.username == fb.username }
                            }
                        )
                    }
                    // Avatares SOLO de los primeros usuarios: evita disparar cientos de requests
                    // en listas grandes (el resto se muestra con el icono genérico).
                    val avatars = fetchAvatars(baseEntries.take(AVATAR_FETCH_LIMIT).map { it.username })
                    _uiState.value = SocialListUiState.Success(
                        baseEntries.map { it.copy(avatarUrl = avatars[it.username]) }
                    )
                }
            }
        }
    }

    /** Avatares (una consulta de stats por usuario) en paralelo; si una falla, queda sin foto. */
    private suspend fun fetchAvatars(usernames: List<String>): Map<String, String> = coroutineScope {
        usernames.map { username -> async { username to fetchAvatar(username) } }
            .map { it.await() }
            .mapNotNull { (username, url) -> if (url != null) username to url else null }
            .toMap()
    }

    private suspend fun fetchAvatar(username: String): String? {
        val stats = statsRepository.getStats(username)
        return (stats as? ApiResult.Success)?.data?.avatarUrl?.let { resolveImageUrl(it) }
    }

    /** Seguir / dejar de seguir desde la lista. En "Seguidos", al dejar de seguir la persona
     *  desaparece de la lista; en "Seguidores" solo cambia el botón (seguir de vuelta). */
    fun toggleFollow(entry: SocialListEntry) {
        if (entry.username in _pendingActions.value) return
        _pendingActions.value = _pendingActions.value + entry.username
        viewModelScope.launch {
            try {
                val result = if (entry.isFollowing) {
                    followRepository.unfollow(entry.username)
                } else {
                    followRepository.follow(entry.username)
                }
                when (result) {
                    is ApiResult.Success -> {
                        if (currentType == SocialListType.FOLLOWING && entry.isFollowing) {
                            removeEntry(entry.username)
                            _message.value = "Has dejado de seguir a ${entry.username}."
                        } else {
                            updateIsFollowing(entry.username, !entry.isFollowing)
                            _message.value = if (entry.isFollowing) {
                                "Has dejado de seguir a ${entry.username}."
                            } else {
                                "Ahora sigues a ${entry.username}"
                            }
                        }
                    }
                    is ApiResult.Error -> _message.value = result.message
                }
            } finally {
                _pendingActions.value = _pendingActions.value - entry.username
            }
        }
    }

    private fun removeEntry(username: String) {
        val current = _uiState.value
        if (current is SocialListUiState.Success) {
            _uiState.value = current.copy(entries = current.entries.filterNot { it.username == username })
        }
    }

    private fun updateIsFollowing(username: String, isFollowing: Boolean) {
        val current = _uiState.value
        if (current is SocialListUiState.Success) {
            _uiState.value = current.copy(
                entries = current.entries.map {
                    if (it.username == username) it.copy(isFollowing = isFollowing) else it
                }
            )
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    private companion object {
        private const val AVATAR_FETCH_LIMIT = 20
    }
}

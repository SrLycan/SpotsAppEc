package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.spotsapp.mobile.data.repository.AuthRepository
import com.spotsapp.mobile.data.repository.CategoryRepository
import com.spotsapp.mobile.data.repository.FollowRepository
import com.spotsapp.mobile.data.repository.LocationRepository
import com.spotsapp.mobile.data.repository.ProfileImageRepository
import com.spotsapp.mobile.data.repository.ReviewRepository
import com.spotsapp.mobile.data.repository.SpotRepository
import com.spotsapp.mobile.data.repository.StatsRepository

/**
 * Fábrica manual de ViewModels. Todos los repositorios se inyectan a través del constructor
 * — si el árbol de dependencias sigue creciendo, vale la pena migrar a Hilt.
 */
class ViewModelFactory(
    private val authRepository: AuthRepository,
    private val spotRepository: SpotRepository,
    private val categoryRepository: CategoryRepository,
    private val reviewRepository: ReviewRepository,
    private val followRepository: FollowRepository,
    private val statsRepository: StatsRepository,
    private val locationRepository: LocationRepository,
    private val profileImageRepository: ProfileImageRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(authRepository) as T
            modelClass.isAssignableFrom(ExploreViewModel::class.java) -> ExploreViewModel(spotRepository, categoryRepository) as T
            modelClass.isAssignableFrom(SpotDetailViewModel::class.java) -> SpotDetailViewModel(spotRepository, reviewRepository) as T
            modelClass.isAssignableFrom(CreateSpotViewModel::class.java) -> CreateSpotViewModel(spotRepository, categoryRepository, locationRepository) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> ProfileViewModel(spotRepository, statsRepository, followRepository, profileImageRepository) as T
            modelClass.isAssignableFrom(AllSpotsViewModel::class.java) -> AllSpotsViewModel(spotRepository) as T
            modelClass.isAssignableFrom(SearchUsersViewModel::class.java) -> SearchUsersViewModel(statsRepository, followRepository) as T
            modelClass.isAssignableFrom(SocialListViewModel::class.java) -> SocialListViewModel(followRepository, statsRepository) as T
            modelClass.isAssignableFrom(FeedViewModel::class.java) -> FeedViewModel(spotRepository) as T
            modelClass.isAssignableFrom(AdminViewModel::class.java) -> AdminViewModel(spotRepository, categoryRepository, reviewRepository) as T
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
    }
}

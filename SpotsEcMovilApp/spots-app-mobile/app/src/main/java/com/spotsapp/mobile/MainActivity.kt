package com.spotsapp.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.spotsapp.mobile.data.local.TokenManager
import com.spotsapp.mobile.data.remote.CategoryApiService
import com.spotsapp.mobile.data.remote.FollowApiService
import com.spotsapp.mobile.data.remote.ProfileImageApiService
import com.spotsapp.mobile.data.remote.RetrofitClient
import com.spotsapp.mobile.data.remote.ReviewApiService
import com.spotsapp.mobile.data.remote.SpotApiService
import com.spotsapp.mobile.data.remote.StatsApiService
import com.spotsapp.mobile.data.repository.AuthRepository
import com.spotsapp.mobile.data.repository.CategoryRepository
import com.spotsapp.mobile.data.repository.FollowRepository
import com.spotsapp.mobile.data.repository.LocationRepository
import com.spotsapp.mobile.data.repository.ProfileImageRepository
import com.spotsapp.mobile.data.repository.ReviewRepository
import com.spotsapp.mobile.data.repository.SpotRepository
import com.spotsapp.mobile.data.repository.StatsRepository
import com.spotsapp.mobile.ui.navigation.SpotsNavGraph
import com.spotsapp.mobile.ui.theme.SpotsAppTheme
import com.spotsapp.mobile.viewmodel.ViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Composición manual de dependencias (Fase 9-10): TokenManager persiste el JWT,
        // RetrofitClient lo usa vía AuthInterceptor, los *ApiService se crean sobre ese
        // mismo cliente y cada Repository envuelve su ApiService correspondiente.
        val tokenManager = TokenManager(applicationContext)
        RetrofitClient.init(tokenManager)
        val authRepository = AuthRepository(tokenManager)

        // API Services (creados desde un solo RetrofitClient)
        val spotApiService = RetrofitClient.retrofit.create(SpotApiService::class.java)
        val categoryApiService = RetrofitClient.retrofit.create(CategoryApiService::class.java)
        val reviewApiService = RetrofitClient.retrofit.create(ReviewApiService::class.java)
        val followApiService = RetrofitClient.retrofit.create(FollowApiService::class.java)
        val statsApiService = RetrofitClient.retrofit.create(StatsApiService::class.java)
        val profileImageApiService = RetrofitClient.retrofit.create(ProfileImageApiService::class.java)

        // Repositories
        val spotRepository = SpotRepository(spotApiService)
        val categoryRepository = CategoryRepository(categoryApiService)
        val reviewRepository = ReviewRepository(reviewApiService)
        val followRepository = FollowRepository(followApiService)
        val statsRepository = StatsRepository(statsApiService)
        val locationRepository = LocationRepository(applicationContext)
        val profileImageRepository = ProfileImageRepository(profileImageApiService, applicationContext)

        val viewModelFactory = ViewModelFactory(
            authRepository = authRepository,
            spotRepository = spotRepository,
            categoryRepository = categoryRepository,
            reviewRepository = reviewRepository,
            followRepository = followRepository,
            statsRepository = statsRepository,
            locationRepository = locationRepository,
            profileImageRepository = profileImageRepository
        )

        val currentUsername = tokenManager.getUsername() ?: ""

        setContent {
            SpotsAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SpotsNavGraph(
                        viewModelFactory = viewModelFactory,
                        currentUsername = currentUsername
                    )
                }
            }
        }
    }
}

package com.spotsapp.mobile.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.spotsapp.mobile.ui.admin.AdminScreen
import com.spotsapp.mobile.ui.auth.LoginScreen
import com.spotsapp.mobile.ui.auth.SplashScreen
import com.spotsapp.mobile.ui.explore.CreateSpotScreen
import com.spotsapp.mobile.ui.explore.ExploreMapScreen
import com.spotsapp.mobile.ui.explore.SpotDetailScreen
import com.spotsapp.mobile.ui.feed.FeedScreen
import com.spotsapp.mobile.ui.profile.AllSpotsScreen
import com.spotsapp.mobile.ui.profile.ProfileScreen
import com.spotsapp.mobile.ui.social.SearchUsersScreen
import com.spotsapp.mobile.ui.social.SocialListScreen
import com.spotsapp.mobile.viewmodel.AdminViewModel
import com.spotsapp.mobile.viewmodel.AllSpotsViewModel
import com.spotsapp.mobile.viewmodel.AuthViewModel
import com.spotsapp.mobile.viewmodel.CreateSpotViewModel
import com.spotsapp.mobile.viewmodel.ExploreViewModel
import com.spotsapp.mobile.viewmodel.FeedViewModel
import com.spotsapp.mobile.viewmodel.LoginUiState
import com.spotsapp.mobile.viewmodel.ProfileViewModel
import com.spotsapp.mobile.viewmodel.SearchUsersViewModel
import com.spotsapp.mobile.viewmodel.SessionCheckState
import com.spotsapp.mobile.viewmodel.SocialListType
import com.spotsapp.mobile.viewmodel.SocialListViewModel
import com.spotsapp.mobile.viewmodel.SpotDetailViewModel
import com.spotsapp.mobile.viewmodel.ViewModelFactory

@Composable
fun SpotsNavGraph(
    viewModelFactory: ViewModelFactory,
    currentUsername: String,
    navController: NavHostController = rememberNavController()
) {
    val authViewModel: AuthViewModel = viewModel(factory = viewModelFactory)
    val sessionState by authViewModel.sessionState.collectAsState()
    val isAdmin by authViewModel.isAdmin.collectAsState()
    val loginState by authViewModel.loginState.collectAsState()
    val hasSession = sessionState is SessionCheckState.HasSession

    // Punto 1 pedido: el username inicial se captura una sola vez al arrancar el proceso
    // (MainActivity lee TokenManager en frío). Si el usuario inicia sesión DURANTE esta
    // misma ejecución de la app (ahora posible desde Perfil en modo anónimo), este valor
    // se actualiza para que "Mi perfil" navegue al usuario correcto sin reiniciar la app.
    var activeUsername by remember { mutableStateOf(currentUsername) }
    LaunchedEffect(loginState) {
        val state = loginState
        if (state is LoginUiState.Success) {
            activeUsername = state.username
        }
    }

    NavHost(navController = navController, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(
                authViewModel = authViewModel,
                // Punto 1 pedido: SIEMPRE se entra directo al mapa, con o sin sesión — los
                // endpoints de spots/categorías son públicos. El valor de hasSession ya no
                // decide la pantalla inicial, solo queda disponible para el resto de la app
                // vía authViewModel.sessionState.
                onSessionResolved = {
                    navController.navigate(Routes.EXPLORE) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                authViewModel = authViewModel,
                onLoginSuccess = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.EXPLORE) {
            val exploreViewModel: ExploreViewModel = viewModel(factory = viewModelFactory)
            ExploreMapScreen(
                exploreViewModel = exploreViewModel,
                authViewModel = authViewModel,
                onSpotClick = { spot ->
                    navController.navigate(Routes.spotDetail(spot.id))
                },
                // Puntos 1 y 2 pedidos: crear spot, ver el feed y el panel de admin sí
                // requieren sesión — si el usuario es anónimo, lo mandamos a Login (que ya
                // vuelve acá mismo con popBackStack). Ver también el mapa es 100% libre.
                onCreateSpot = {
                    if (hasSession) navController.navigate(Routes.CREATE_SPOT) else navController.navigate(Routes.LOGIN)
                },
                onProfile = {
                    navController.navigate(Routes.profile(if (hasSession) activeUsername else null))
                },
                onSearchUsers = {
                    navController.navigate(Routes.SEARCH_USERS)
                },
                onFeed = {
                    if (hasSession) navController.navigate(Routes.FEED) else navController.navigate(Routes.LOGIN)
                },
                onAdmin = {
                    // El botón de Admin ni siquiera se muestra si isAdmin es false (ver
                    // ExploreMapScreen) — este chequeo es solo una segunda capa de defensa.
                    if (hasSession && isAdmin) navController.navigate(Routes.ADMIN)
                },
                onLogin = { navController.navigate(Routes.LOGIN) },
                onLogout = {
                    authViewModel.logout()
                }
            )
        }

        composable(
            route = Routes.SPOT_DETAIL,
            arguments = listOf(navArgument("spotId") { type = NavType.LongType })
        ) { backStackEntry ->
            val spotId = backStackEntry.arguments?.getLong("spotId") ?: 0L
            val detailViewModel: SpotDetailViewModel = viewModel(factory = viewModelFactory)
            SpotDetailScreen(
                spotId = spotId,
                viewModel = detailViewModel,
                // Solo se usa para decidir si se muestra el botón de eliminar (dueño del spot).
                // Si no hay sesión, activeUsername no se usa como "mío" en ningún lado más.
                currentUsername = activeUsername.takeIf { hasSession },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CREATE_SPOT) {
            val createSpotViewModel: CreateSpotViewModel = viewModel(factory = viewModelFactory)
            CreateSpotScreen(
                viewModel = createSpotViewModel,
                onBack = { navController.popBackStack() },
                onSpotCreated = { spotId ->
                    navController.navigate(Routes.spotDetail(spotId)) {
                        popUpTo(Routes.CREATE_SPOT) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.PROFILE,
            arguments = listOf(navArgument("username") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val profileViewModel: ProfileViewModel = viewModel(factory = viewModelFactory)
            val requestedUsername = backStackEntry.arguments?.getString("username")
            val profileUsername = requestedUsername ?: activeUsername.takeIf { hasSession }
            // Perfil propio solo si el username de la ruta coincide con el de la sesión (o no
            // vino username y hay sesión). Cualquier otro caso es el perfil PÚBLICO de alguien
            // (se muestran sus spots publicados y un botón de seguir, sin edición).
            val isOwnProfile = profileUsername != null && profileUsername == activeUsername
            ProfileScreen(
                viewModel = profileViewModel,
                // Punto 2 pedido: si no vino username en la ruta Y tampoco hay sesión, no hay
                // "mi perfil" que mostrar — ProfileScreen detecta este caso (username == null)
                // y muestra el prompt de login/registro en vez de intentar cargar datos.
                username = profileUsername,
                isOwnProfile = isOwnProfile,
                isLoggedIn = hasSession,
                onBack = { navController.popBackStack() },
                onSpotClick = { spotId ->
                    navController.navigate(Routes.spotDetail(spotId))
                },
                onCreateSpot = {
                    if (hasSession) navController.navigate(Routes.CREATE_SPOT) else navController.navigate(Routes.LOGIN)
                },
                onLoginClick = { navController.navigate(Routes.LOGIN) },
                onViewAllSpots = { username ->
                    navController.navigate(Routes.allSpots(username))
                },
                // Tarjetas sociales: abren la lista de seguidores / seguidos.
                onFollowersClick = { navController.navigate(Routes.socialList("followers")) },
                onFollowingClick = { navController.navigate(Routes.socialList("following")) }
            )
        }

        composable(
            route = Routes.SOCIAL_LIST,
            arguments = listOf(navArgument("type") { type = NavType.StringType })
        ) { backStackEntry ->
            val type = when (backStackEntry.arguments?.getString("type")) {
                "following" -> SocialListType.FOLLOWING
                else -> SocialListType.FOLLOWERS
            }
            val socialListViewModel: SocialListViewModel = viewModel(factory = viewModelFactory)
            SocialListScreen(
                viewModel = socialListViewModel,
                type = type,
                onBack = { navController.popBackStack() },
                onUserClick = { username ->
                    navController.navigate(Routes.profile(username))
                }
            )
        }

        composable(
            route = Routes.ALL_SPOTS,
            arguments = listOf(navArgument("username") { type = NavType.StringType })
        ) { backStackEntry ->
            val allSpotsViewModel: AllSpotsViewModel = viewModel(factory = viewModelFactory)
            val allSpotsUsername = backStackEntry.arguments?.getString("username") ?: activeUsername
            AllSpotsScreen(
                viewModel = allSpotsViewModel,
                username = allSpotsUsername,
                isOwnProfile = allSpotsUsername == activeUsername,
                onBack = { navController.popBackStack() },
                onSpotClick = { spotId ->
                    navController.navigate(Routes.spotDetail(spotId))
                }
            )
        }

        composable(Routes.SEARCH_USERS) {
            val searchUsersViewModel: SearchUsersViewModel = viewModel(factory = viewModelFactory)
            SearchUsersScreen(
                viewModel = searchUsersViewModel,
                // Se usa para ocultar el botón de seguir cuando te buscas a ti mismo y para
                // no ofrecer seguir sin sesión.
                currentUsername = activeUsername.takeIf { hasSession },
                onBack = { navController.popBackStack() },
                onViewProfile = { username ->
                    navController.navigate(Routes.profile(username))
                }
            )
        }

        composable(Routes.FEED) {
            val feedViewModel: FeedViewModel = viewModel(factory = viewModelFactory)
            FeedScreen(
                viewModel = feedViewModel,
                onSpotClick = { spotId ->
                    navController.navigate(Routes.spotDetail(spotId))
                }
            )
        }

        composable(Routes.ADMIN) {
            val adminViewModel: AdminViewModel = viewModel(factory = viewModelFactory)
            AdminScreen(
                viewModel = adminViewModel,
                onBack = { navController.popBackStack() },
                onSpotClick = { spotId ->
                    navController.navigate(Routes.spotDetail(spotId))
                }
            )
        }
    }
}

package com.spotsapp.mobile.ui.social

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.spotsapp.mobile.data.remote.dto.StatsResponse
import com.spotsapp.mobile.ui.theme.SpotsBackground
import com.spotsapp.mobile.ui.theme.SpotsBlack
import com.spotsapp.mobile.ui.theme.SpotsBorder
import com.spotsapp.mobile.ui.theme.SpotsRadius
import com.spotsapp.mobile.ui.theme.SpotsSpacing
import com.spotsapp.mobile.ui.theme.SpotsSurface
import com.spotsapp.mobile.ui.theme.SpotsSurfaceSoft
import com.spotsapp.mobile.ui.theme.SpotsTextOnBlack
import com.spotsapp.mobile.ui.theme.SpotsTextPrimary
import com.spotsapp.mobile.ui.theme.SpotsTextSecondary
import com.spotsapp.mobile.viewmodel.SearchUsersUiState
import com.spotsapp.mobile.viewmodel.SearchUsersViewModel

// =================================================================================================
// SEARCH USERS — Rediseño visual (Fase 5) + mejoras pedidas:
// - La tarjeta muestra la foto de perfil REAL del usuario (stats.avatarUrl, ya como URL
//   absoluta desde el ViewModel) con fallback al icono genérico si no tiene avatar.
// - Un solo botón según el estado real de seguimiento (se consulta /follows/me/following):
//   "Seguir" si no lo sigues, "Dejar de seguir" si ya lo sigues. Nunca los dos juntos.
// - Tocar la tarjeta abre el perfil público del usuario (sus spots publicados).
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchUsersScreen(
    viewModel: SearchUsersViewModel,
    currentUsername: String?,
    onBack: () -> Unit,
    onViewProfile: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val followMessage by viewModel.followMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var searchQuery by remember { mutableStateOf("") }

    // Al volver de ver el perfil del usuario (seguir/dejar de seguir desde allá), re-consulta
    // el estado de seguimiento para que la tarjeta no quede desactualizada.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshFollowState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(followMessage) {
        followMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFollowMessage()
        }
    }

    Scaffold(
        containerColor = SpotsBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Buscar personas",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = SpotsTextPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SpotsBackground),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.resetState()
                            onBack()
                        },
                        modifier = Modifier
                            .padding(start = SpotsSpacing.sm)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SpotsSurface)
                            .border(1.dp, SpotsBorder, CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = SpotsBlack, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SpotsSpacing.lg)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nombre de usuario...", color = SpotsTextSecondary.copy(alpha = 0.6f)) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = SpotsTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(SpotsRadius.input),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.searchUser(searchQuery) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SpotsSurface,
                    unfocusedContainerColor = SpotsSurface,
                    focusedBorderColor = SpotsBlack,
                    unfocusedBorderColor = SpotsBorder,
                    cursorColor = SpotsBlack
                )
            )

            // Results Area
            Box(modifier = Modifier.fillMaxSize()) {
                when (uiState) {
                    is SearchUsersUiState.Loading -> {
                        CircularProgressIndicator(color = SpotsBlack, modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp))
                    }
                    is SearchUsersUiState.Error -> {
                        Text(
                            (uiState as SearchUsersUiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                    is SearchUsersUiState.UserFound -> {
                        val state = uiState as SearchUsersUiState.UserFound
                        UserResultCard(
                            stats = state.stats,
                            isFollowing = state.isFollowing,
                            isCurrentUser = state.stats.username == currentUsername,
                            isLoggedIn = currentUsername != null,
                            onFollow = { viewModel.followUser(state.stats.username) },
                            onUnfollow = { viewModel.unfollowUser(state.stats.username) },
                            onViewProfile = { onViewProfile(state.stats.username) }
                        )
                    }
                    is SearchUsersUiState.Idle -> {
                        Text(
                            "Busca a tus amigos para descubrir los lugares que han visitado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpotsTextSecondary,
                            modifier = Modifier.padding(top = 20.dp)
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
private fun UserResultCard(
    stats: StatsResponse,
    isFollowing: Boolean,
    isCurrentUser: Boolean,
    isLoggedIn: Boolean,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onViewProfile: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(stats.username) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { 20 }
    ) {
        Card(
            onClick = onViewProfile,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(SpotsRadius.card),
            colors = CardDefaults.cardColors(containerColor = SpotsSurface),
            border = BorderStroke(1.dp, SpotsBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(SpotsSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar real del usuario (stats.avatarUrl ya viene como URL absoluta); si no
                // tiene foto de perfil se muestra el icono genérico como fallback.
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = SpotsSurfaceSoft,
                    border = BorderStroke(1.dp, SpotsBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (stats.avatarUrl != null) {
                            AsyncImage(
                                model = stats.avatarUrl,
                                contentDescription = "Foto de perfil de ${stats.username}",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Filled.Person, null, modifier = Modifier.size(36.dp), tint = SpotsTextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(SpotsSpacing.md))

                Text(
                    stats.username,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SpotsTextPrimary
                )

                Text(
                    "Nivel ${stats.level} · ${stats.badge}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotsTextSecondary
                )

                Spacer(modifier = Modifier.height(SpotsSpacing.lg))

                when {
                    isCurrentUser -> {
                        Text(
                            "Este eres tú",
                            style = MaterialTheme.typography.labelLarge,
                            color = SpotsTextSecondary
                        )
                    }
                    !isLoggedIn -> {
                        Text(
                            "Inicia sesión para seguir a este usuario",
                            style = MaterialTheme.typography.labelLarge,
                            color = SpotsTextSecondary
                        )
                    }
                    isFollowing -> {
                        OutlinedButton(
                            onClick = onUnfollow,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(SpotsRadius.button),
                            border = BorderStroke(1.dp, SpotsBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SpotsTextPrimary)
                        ) {
                            Text("Dejar de seguir", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onFollow,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack, contentColor = SpotsTextOnBlack),
                            shape = RoundedCornerShape(SpotsRadius.button)
                        ) {
                            Text("Seguir", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Affordance para abrir el perfil público (la tarjeta completa es tocable).
                Spacer(modifier = Modifier.height(SpotsSpacing.md))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Ver perfil",
                        style = MaterialTheme.typography.labelLarge,
                        color = SpotsBlack,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(Icons.Filled.ChevronRight, null, modifier = Modifier.size(16.dp), tint = SpotsBlack)
                }
            }
        }
    }
}

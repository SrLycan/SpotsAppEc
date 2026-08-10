package com.spotsapp.mobile.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.data.remote.dto.StatsResponse
import com.spotsapp.mobile.ui.theme.SpotsBackground
import com.spotsapp.mobile.ui.theme.SpotsBlack
import com.spotsapp.mobile.ui.theme.SpotsBorder
import com.spotsapp.mobile.ui.theme.SpotsRadius
import com.spotsapp.mobile.ui.theme.SpotsSpacing
import com.spotsapp.mobile.ui.theme.SpotsSurface
import com.spotsapp.mobile.ui.theme.SpotsSurfaceSoft
import com.spotsapp.mobile.ui.theme.SpotsTextPrimary
import com.spotsapp.mobile.ui.theme.SpotsTextSecondary
import com.spotsapp.mobile.viewmodel.ProfileData
import com.spotsapp.mobile.viewmodel.ProfileUiState
import com.spotsapp.mobile.viewmodel.ProfileViewModel

// =================================================================================================
// PROFILE — Rediseño visual "Monochrome Premium" (Sección 1-20 del brief).
// Estética minimalista, elegante y profesional. Uso exclusivo de Blanco, Negro y Grises.
// Banner hero, avatar superpuesto y cards de estadísticas limpias.
//
// Punto 2 pedido: si no hay sesión (o no se pidió un username específico), esta pantalla ya
// no intenta cargar "mi perfil" con un username vacío (eso daba un Error genérico) — muestra
// un prompt para iniciar sesión o registrarse, en vez de la ficha de perfil.
//
// Avatar/banner: se guardan en Postgres vía ProfileImageController (backend) — el lápiz abre
// un diálogo para elegir cuál de los dos se quiere cambiar.
// =================================================================================================

/** Qué imagen se está editando cuando el usuario toca el lápiz del avatar. */
private enum class ImageEditTarget { AVATAR, BANNER }

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    username: String?,
    isOwnProfile: Boolean = true,
    isLoggedIn: Boolean = true,
    onBack: () -> Unit,
    onSpotClick: (Long) -> Unit,
    onCreateSpot: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onViewAllSpots: (String) -> Unit = {},
    // Tarjetas sociales: abren la lista de seguidores / seguidos (antes no hacían nada).
    onFollowersClick: () -> Unit = {},
    onFollowingClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val uploadError by viewModel.uploadError.collectAsState()
    val followError by viewModel.followError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Vista previa optimista mientras la imagen se sube al backend (Postgres, ver
    // ProfileImageController). En cuanto loadProfile() vuelve a traer el perfil, stats.avatarUrl/
    // bannerUrl ya apuntan a la imagen real y estas variables dejan de usarse hasta la próxima edición.
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var bannerUri by remember { mutableStateOf<Uri?>(null) }
    var showEditChooser by remember { mutableStateOf(false) }
    var pendingTarget by remember { mutableStateOf<ImageEditTarget?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            when (pendingTarget) {
                ImageEditTarget.AVATAR -> {
                    avatarUri = it
                    viewModel.uploadAvatar(it)
                }
                ImageEditTarget.BANNER -> {
                    bannerUri = it
                    viewModel.uploadBanner(it)
                }
                null -> Unit
            }
        }
        pendingTarget = null
    }

    fun launchPickerFor(target: ImageEditTarget) {
        pendingTarget = target
        imagePickerLauncher.launch("image/*")
    }

    if (showEditChooser) {
        EditImageChooserDialog(
            onDismiss = { showEditChooser = false },
            onPickAvatar = {
                showEditChooser = false
                launchPickerFor(ImageEditTarget.AVATAR)
            },
            onPickBanner = {
                showEditChooser = false
                launchPickerFor(ImageEditTarget.BANNER)
            }
        )
    }

    LaunchedEffect(uploadError) {
        uploadError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearUploadError()
        }
    }

    LaunchedEffect(followError) {
        followError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFollowError()
        }
    }

    LaunchedEffect(username) {
        username?.let { viewModel.loadProfile(it, isOwnProfile) }
    }

    Scaffold(
        containerColor = SpotsBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ProfileHeader(username ?: "Perfil", onBack)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (username == null) {
            ProfileLoggedOutPrompt(modifier = Modifier.padding(padding), onLoginClick = onLoginClick)
            return@Scaffold
        }
        when (val state = uiState) {
            is ProfileUiState.Loading -> {
                ProfileLoading(modifier = Modifier.padding(padding))
            }
            is ProfileUiState.Error -> {
                ProfileError(message = state.message, modifier = Modifier.padding(padding))
            }
            is ProfileUiState.Success -> {
                ProfileContent(
                    data = state.data,
                    avatarUri = avatarUri,
                    bannerUri = bannerUri,
                    isOwnProfile = isOwnProfile,
                    isLoggedIn = isLoggedIn,
                    onEditImage = { showEditChooser = true },
                    onFollow = { username?.let(viewModel::followUser) },
                    onUnfollow = { username?.let(viewModel::unfollowUser) },
                    onSpotClick = onSpotClick,
                    onCreateSpot = onCreateSpot,
                    onViewAllSpots = { onViewAllSpots(username) },
                    onFollowersClick = onFollowersClick,
                    onFollowingClick = onFollowingClick,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun EditImageChooserDialog(
    onDismiss: () -> Unit,
    onPickAvatar: () -> Unit,
    onPickBanner: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar imagen", fontWeight = FontWeight.Bold, color = SpotsTextPrimary) },
        text = { Text("¿Qué te gustaría cambiar?", color = SpotsTextSecondary) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onPickAvatar) {
                    Icon(Icons.Filled.Person, null, modifier = Modifier.size(18.dp), tint = SpotsBlack)
                    Spacer(Modifier.width(8.dp))
                    Text("Foto de Perfil", color = SpotsBlack, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onPickBanner) {
                    Icon(Icons.Filled.Image, null, modifier = Modifier.size(18.dp), tint = SpotsBlack)
                    Spacer(Modifier.width(8.dp))
                    Text("Editar Banner", color = SpotsBlack, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = SpotsTextSecondary)
            }
        },
        containerColor = SpotsSurface
    )
}

@Composable
private fun ProfileLoggedOutPrompt(modifier: Modifier = Modifier, onLoginClick: () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(SpotsSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(96.dp).clip(CircleShape).background(SpotsSurfaceSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Person, null, modifier = Modifier.size(44.dp), tint = SpotsTextSecondary.copy(alpha = 0.5f))
        }
        Spacer(Modifier.height(SpotsSpacing.lg))
        Text(
            "Inicia sesión para ver tu perfil",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SpotsTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(SpotsSpacing.xs))
        Text(
            "Puedes seguir explorando spots sin cuenta — solo hace falta iniciar sesión para crear los tuyos, ver tu perfil o registrarte si no tienes cuenta todavía.",
            style = MaterialTheme.typography.bodyMedium,
            color = SpotsTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(SpotsSpacing.xl))
        Button(
            onClick = onLoginClick,
            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack, contentColor = Color.White),
            shape = RoundedCornerShape(SpotsRadius.button),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Iniciar sesión o registrarme", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileHeader(username: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SpotsSurface)
                .border(1.dp, SpotsBorder, CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", modifier = Modifier.size(20.dp), tint = SpotsBlack)
        }

        Text(
            text = username,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = SpotsTextPrimary
        )

        // Espaciador simétrico al botón de "Volver" para mantener el título centrado
        // (antes había un botón de Configuración que no hacía nada; se quitó por pedido).
        Spacer(modifier = Modifier.size(40.dp))
    }
}

@Composable
private fun ProfileContent(
    data: ProfileData,
    avatarUri: Uri?,
    bannerUri: Uri?,
    isOwnProfile: Boolean,
    isLoggedIn: Boolean,
    onEditImage: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSpotClick: (Long) -> Unit,
    onCreateSpot: () -> Unit,
    onViewAllSpots: () -> Unit,
    onFollowersClick: () -> Unit,
    onFollowingClick: () -> Unit,
    modifier: Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            ProfileHero(
                stats = data.stats,
                avatarUri = avatarUri,
                bannerUri = bannerUri,
                isOwnProfile = isOwnProfile,
                isLoggedIn = isLoggedIn,
                isFollowing = data.isFollowing,
                onEditImage = onEditImage,
                onFollow = onFollow,
                onUnfollow = onUnfollow
            )
        }

        // Los contadores de seguidores/seguidos solo existen para el perfil propio (endpoints
        // "me"); en perfiles ajenos el backend no expone esos datos, así que no se muestran.
        if (isOwnProfile) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SpotsSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
                ) {
                    SocialCard(
                        label = "Seguidores",
                        count = data.followers.size,
                        description = "Personas que te siguen",
                        onClick = onFollowersClick,
                        modifier = Modifier.weight(1f)
                    )
                    SocialCard(
                        label = "Seguidos",
                        count = data.following.size,
                        description = "Personas que sigues",
                        onClick = onFollowingClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isOwnProfile) "Mis Spots (${data.mySpots.size})" else "Spots publicados (${data.mySpots.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SpotsTextPrimary
                )
                if (data.mySpots.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onViewAllSpots() }
                    ) {
                        Text("Ver todos", style = MaterialTheme.typography.labelLarge, color = SpotsBlack, fontWeight = FontWeight.Bold)
                        Icon(Icons.Filled.ChevronRight, null, modifier = Modifier.size(16.dp), tint = SpotsBlack)
                    }
                }
            }
        }

        if (data.mySpots.isEmpty()) {
            item {
                EmptySpotsState(onCreateSpot = onCreateSpot, isOwnProfile = isOwnProfile)
            }
        } else {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = SpotsSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
                ) {
                    items(data.mySpots) { spot ->
                        CompactSpotCard(
                            spot = spot,
                            thumbnailUrl = data.spotThumbnails[spot.id],
                            onClick = { onSpotClick(spot.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHero(
    stats: StatsResponse?,
    avatarUri: Uri?,
    bannerUri: Uri?,
    isOwnProfile: Boolean,
    isLoggedIn: Boolean,
    isFollowing: Boolean,
    onEditImage: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 40.dp)
    ) {
        // Banner (Grayscale Landscape). bannerUri es la vista previa local mientras se sube;
        // stats?.bannerUrl es la imagen ya guardada en el backend (Postgres).
        AsyncImage(
            model = bannerUri ?: stats?.bannerUrl ?: "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?q=80&w=1000&auto=format&fit=crop",
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)),
            contentScale = ContentScale.Crop
        )
        // Overlay banner gris sutil
        Box(modifier = Modifier.fillMaxWidth().height(180.dp).background(Color.Black.copy(alpha = 0.1f)))

        // Botón para editar el banner directamente desde la esquina de la foto de portada.
        // Solo en el perfil propio: no puedes editar el banner de otro usuario.
        if (isOwnProfile) {
            Surface(
                onClick = onEditImage,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(SpotsSpacing.md)
                    .size(36.dp),
                shape = CircleShape,
                color = SpotsBlack.copy(alpha = 0.6f)
            ) {
                Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.padding(8.dp), tint = Color.White)
            }
        }

        // Main Profile Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 100.dp)
                .padding(horizontal = SpotsSpacing.lg),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SpotsSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 50.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stats?.username ?: "Usuario",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = SpotsTextPrimary
                )

                Spacer(modifier = Modifier.height(SpotsSpacing.xs))

                // Badge Monochrome
                Surface(
                    color = SpotsSurfaceSoft,
                    shape = RoundedCornerShape(SpotsRadius.chip),
                    border = BorderStroke(1.dp, SpotsBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.EmojiEvents, null, modifier = Modifier.size(14.dp), tint = SpotsBlack)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stats?.badge ?: "Explorador",
                            style = MaterialTheme.typography.labelLarge,
                            color = SpotsBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(SpotsSpacing.xl))

                // Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem(icon = Icons.Filled.Star, label = "Puntos", value = stats?.totalPoints?.toString() ?: "0")
                    StatItem(icon = Icons.Filled.TrendingUp, label = "Nivel", value = stats?.level?.toString() ?: "1")
                    StatItem(icon = Icons.Filled.EmojiEvents, label = "Insignia", value = stats?.badge ?: "N/A")
                    StatItem(icon = Icons.Filled.RateReview, label = "Reseñas", value = stats?.spotsReviewed?.toString() ?: "0")
                }

                // En el perfil de OTRO usuario: botón único de seguimiento según el estado real
                // (si ya lo sigues solo se ofrece "Dejar de seguir").
                if (!isOwnProfile) {
                    Spacer(modifier = Modifier.height(SpotsSpacing.lg))
                    when {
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = SpotsSpacing.xl),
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = SpotsSpacing.xl),
                                colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack, contentColor = Color.White),
                                shape = RoundedCornerShape(SpotsRadius.button)
                            ) {
                                Text("Seguir", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Overlapping Avatar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (100 - 45).dp)
        ) {
            Surface(
                modifier = Modifier.size(90.dp),
                shape = CircleShape,
                color = SpotsSurface,
                shadowElevation = 4.dp,
                border = BorderStroke(2.dp, SpotsSurface)
            ) {
                Box(modifier = Modifier.padding(2.dp)) {
                    AsyncImage(
                        model = avatarUri ?: stats?.avatarUrl ?: "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?q=80&w=200&auto=format&fit=crop",
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            // Edit button monochrome — solo en el perfil propio.
            if (isOwnProfile) {
                Surface(
                    onClick = onEditImage,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp),
                    shape = CircleShape,
                    color = SpotsBlack,
                    border = BorderStroke(2.dp, SpotsSurface)
                ) {
                    Icon(Icons.Filled.Edit, null, modifier = Modifier.padding(6.dp), tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StatItem(icon: ImageVector, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, modifier = Modifier.size(22.dp), tint = SpotsBlack)
        Spacer(Modifier.height(4.dp))
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = SpotsTextPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary)
    }
}

@Composable
private fun SocialCard(
    label: String,
    count: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder)
    ) {
        Row(
            modifier = Modifier.padding(SpotsSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = SpotsSurfaceSoft
                ) {
                    Icon(Icons.Filled.Groups, null, modifier = Modifier.padding(8.dp), tint = SpotsBlack)
                }
                Spacer(Modifier.height(SpotsSpacing.md))
                Text(count.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
                Text(description, style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary, lineHeight = 12.sp)
            }
            Icon(Icons.Filled.ChevronRight, null, modifier = Modifier.size(18.dp), tint = SpotsTextSecondary)
        }
    }
}

@Composable
private fun EmptySpotsState(onCreateSpot: () -> Unit, isOwnProfile: Boolean = true) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SpotsSpacing.lg),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(SpotsSurfaceSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(60.dp), tint = SpotsTextSecondary.copy(alpha = 0.4f))
            }

            Spacer(Modifier.height(SpotsSpacing.lg))

            Text(
                if (isOwnProfile) "Aún no has creado ningún spot." else "Este usuario todavía no ha publicado spots.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SpotsTextPrimary,
                textAlign = TextAlign.Center
            )

            if (isOwnProfile) {
                Text(
                    "¡Comparte tus lugares favoritos con la comunidad!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotsTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = SpotsSpacing.sm)
                )

                Spacer(Modifier.height(SpotsSpacing.md))

                Button(
                    onClick = onCreateSpot,
                    colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                    shape = RoundedCornerShape(SpotsRadius.button),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Crear mi primer spot", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CompactSpotCard(spot: SpotDto, thumbnailUrl: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(SpotsSurfaceSoft)
            ) {
                if (thumbnailUrl != null) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Filled.LocationOn, null, modifier = Modifier.align(Alignment.Center), tint = SpotsTextSecondary.copy(alpha = 0.3f))
                }
            }
            Column(Modifier.padding(SpotsSpacing.md)) {
                Text(spot.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, color = SpotsTextPrimary)
                Text(spot.categoryName, style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary)
            }
        }
    }
}

@Composable
private fun ProfileLoading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SpotsBlack)
    }
}

@Composable
private fun ProfileError(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(SpotsSpacing.xxl), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.ErrorOutline, null, modifier = Modifier.size(48.dp), tint = SpotsTextSecondary.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(SpotsSpacing.md))
            Text(message, textAlign = TextAlign.Center, color = SpotsTextSecondary)
        }
    }
}

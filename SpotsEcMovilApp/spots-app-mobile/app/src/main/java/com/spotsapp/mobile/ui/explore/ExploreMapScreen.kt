package com.spotsapp.mobile.ui.explore

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import com.spotsapp.mobile.data.remote.dto.Rarity
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.ui.theme.SpotsBackground
import com.spotsapp.mobile.ui.theme.SpotsBlack
import com.spotsapp.mobile.ui.theme.SpotsBorder
import com.spotsapp.mobile.ui.theme.SpotsError
import com.spotsapp.mobile.ui.theme.SpotsRadius
import com.spotsapp.mobile.ui.theme.SpotsSpacing
import com.spotsapp.mobile.ui.theme.SpotsSurface
import com.spotsapp.mobile.ui.theme.SpotsSurfaceSoft
import com.spotsapp.mobile.ui.theme.SpotsTextOnBlack
import com.spotsapp.mobile.ui.theme.SpotsTextPrimary
import com.spotsapp.mobile.ui.theme.SpotsTextSecondary
import com.spotsapp.mobile.viewmodel.AuthViewModel
import com.spotsapp.mobile.viewmodel.ExploreUiState
import com.spotsapp.mobile.viewmodel.ExploreViewModel
import com.spotsapp.mobile.viewmodel.SessionCheckState
import kotlinx.coroutines.launch

private val DEFAULT_CAMERA_CENTER = LatLng(-0.1807, -78.4678)
private const val DEFAULT_ZOOM = 14f

// =================================================================================================
// EXPLORE — Rediseño UI/UX Premium (Fase 3), + ajustes pedidos sobre ese rediseño:
// 1) Los 4 recuadros de acciones (Nuevo/Feed/Gente/Admin) se quitaron de arriba — ya viven
//    solo en la barra inferior, y Admin además solo aparece ahí si el usuario es admin de
//    verdad (JwtUtils, no una suposición).
// 2) Arriba (donde estaban esos recuadros) ahora están los filtros: rareza primero,
//    categorías después, mismo estilo de chip que ya existía.
// 3) El overlay de "Ubicación actual" (que era texto fijo, no una ubicación real) se
//    reemplazó por un resumen de filtros activos + cantidad de resultados.
// 4) La vista previa al tocar un spot es un ModalBottomSheet real (no un Dialog casero) y
//    muestra la foto del spot si tiene una subida.
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreMapScreen(
    exploreViewModel: ExploreViewModel,
    authViewModel: AuthViewModel,
    onSpotClick: (SpotDto) -> Unit,
    onCreateSpot: () -> Unit = {},
    onProfile: () -> Unit = {},
    onSearchUsers: () -> Unit = {},
    onFeed: () -> Unit = {},
    onAdmin: () -> Unit = {},
    onLogin: () -> Unit = {},
    onLogout: () -> Unit
) {
    val uiState by exploreViewModel.uiState.collectAsState()
    val selectedRarity by exploreViewModel.selectedRarity.collectAsState()
    val selectedCategoryId by exploreViewModel.selectedCategoryId.collectAsState()
    val categories by exploreViewModel.categories.collectAsState()
    val sessionState by authViewModel.sessionState.collectAsState()
    val isAdmin by authViewModel.isAdmin.collectAsState()
    val isLoggedIn = sessionState is SessionCheckState.HasSession

    var selectedSpot by remember { mutableStateOf<SpotDto?>(null) }
    var recenterRequestId by remember { mutableStateOf(0) }
    // Confirmación de cerrar sesión: un toque en el ícono abre el diálogo (antes cerraba
    // directo y sin feedback, por eso parecía que había que tocar dos veces).
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = SpotsBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            ExploreBottomNavigation(
                currentRoute = "explorar",
                isAdmin = isAdmin,
                onNavigate = { route ->
                    when (route) {
                        "explorar" -> recenterRequestId++
                        "buscar" -> onSearchUsers()
                        "crear" -> onCreateSpot()
                        "actividad" -> onFeed()
                        "perfil" -> onProfile()
                        "admin" -> onAdmin()
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            ExploreHeader(
                isLoggedIn = isLoggedIn,
                onProfile = onProfile,
                onLogin = onLogin,
                onLogout = { showLogoutDialog = true }
            )

            // Filtros (antes acá estaban los 4 recuadros de acciones — ver nota arriba)
            RarityFilterRow(
                selected = selectedRarity,
                onSelected = { exploreViewModel.onRarityFilterChanged(it) }
            )

            Spacer(modifier = Modifier.height(SpotsSpacing.sm))

            CategoryFilterRow(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                onSelected = { exploreViewModel.onCategoryFilterChanged(it) }
            )

            Spacer(modifier = Modifier.height(SpotsSpacing.md))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.xs)
            ) {
                ExploreMapWindow(
                    uiState = uiState,
                    recenterRequestId = recenterRequestId,
                    onMarkerClick = { spot -> selectedSpot = spot },
                    onRetry = { exploreViewModel.loadSpots() }
                )

                MapFloatingControls(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(SpotsSpacing.md),
                    onRecenter = { recenterRequestId++ }
                )

                // Filtro global (punto 4 pedido): resume cuántos spots hay con los filtros
                // actuales, y permite limpiarlos — reemplaza el texto fijo "Ubicación actual /
                // Explorando Quito" que antes no reflejaba nada real.
                ActiveFiltersOverlay(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = SpotsSpacing.md),
                    uiState = uiState,
                    selectedRarity = selectedRarity,
                    selectedCategoryName = categories.firstOrNull { it.id == selectedCategoryId }?.name,
                    hasActiveFilters = selectedRarity != null || selectedCategoryId != null,
                    onClearFilters = { exploreViewModel.clearFilters() }
                )
            }

            DiscoveryCard(modifier = Modifier.padding(SpotsSpacing.lg))
        }
    }

    selectedSpot?.let { spot ->
        SpotBottomSheet(
            spot = spot,
            exploreViewModel = exploreViewModel,
            onDismiss = { selectedSpot = null },
            onViewDetails = {
                selectedSpot = null
                onSpotClick(spot)
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Cerrar sesión", fontWeight = FontWeight.Bold, color = SpotsTextPrimary) },
            text = { Text("¿Deseas cerrar sesión?", color = SpotsTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text("Cerrar sesión", color = SpotsError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = SpotsTextSecondary)
                }
            },
            containerColor = SpotsSurface
        )
    }
}

@Composable
private fun ExploreHeader(isLoggedIn: Boolean, onProfile: () -> Unit, onLogin: () -> Unit, onLogout: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Explorar",
                style = MaterialTheme.typography.headlineLarge,
                color = SpotsTextPrimary,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Descubre lugares increíbles",
                style = MaterialTheme.typography.bodySmall,
                color = SpotsTextSecondary
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.sm)) {
            HeaderIconButton(icon = Icons.Filled.Person, onClick = onProfile)
            // Punto 1 pedido: sin sesión no tiene sentido un botón de "cerrar sesión" — se
            // muestra "iniciar sesión" en su lugar, y solo aparece Logout si de verdad hay sesión.
            if (isLoggedIn) {
                HeaderIconButton(icon = Icons.AutoMirrored.Filled.Logout, onClick = onLogout)
            } else {
                HeaderIconButton(icon = Icons.Filled.Login, onClick = onLogin)
            }
        }
    }
}

@Composable
private fun HeaderIconButton(icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = SpotsSurface,
        border = BorderStroke(1.dp, SpotsBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, modifier = Modifier.size(18.dp), tint = SpotsBlack)
        }
    }
}

@Composable
private fun RarityFilterRow(
    selected: Rarity?,
    onSelected: (Rarity?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = SpotsSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            FilterChipPremium(label = "Todas", icon = Icons.Filled.Apps, isSelected = selected == null, onClick = { onSelected(null) })
        }
        items(Rarity.entries.toList()) { rarity ->
            FilterChipPremium(label = rarityLabel(rarity), icon = rarityIcon(rarity), isSelected = selected == rarity, onClick = { onSelected(rarity) })
        }
    }
}

/** Punto 3 pedido: mismo estilo de chip que la fila de rareza, con las categorías que haya creado el admin. */
@Composable
private fun CategoryFilterRow(
    categories: List<CategoryResponse>,
    selectedCategoryId: Long?,
    onSelected: (Long?) -> Unit
) {
    if (categories.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = SpotsSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            FilterChipPremium(label = "Todas las categorías", icon = Icons.Filled.Apps, isSelected = selectedCategoryId == null, onClick = { onSelected(null) })
        }
        items(categories, key = { it.id }) { category ->
            FilterChipPremium(label = category.name, icon = Icons.Filled.Place, isSelected = selectedCategoryId == category.id, onClick = { onSelected(category.id) })
        }
    }
}

@Composable
private fun FilterChipPremium(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isSelected) SpotsBlack else SpotsSurface,
        border = if (isSelected) null else BorderStroke(1.dp, SpotsBorder),
        modifier = Modifier.height(34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) SpotsTextOnBlack else SpotsBlack,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) SpotsTextOnBlack else SpotsBlack
            )
        }
    }
}

@Composable
private fun ExploreMapWindow(
    uiState: ExploreUiState,
    recenterRequestId: Int,
    onMarkerClick: (SpotDto) -> Unit,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, SpotsBorder),
        shadowElevation = 4.dp,
        color = SpotsSurfaceSoft
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is ExploreUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpotsBlack, strokeWidth = 2.dp)
                    }
                }
                is ExploreUiState.Error -> {
                    MapErrorContent(state.message, onRetry)
                }
                is ExploreUiState.Success -> {
                    ExploreMapContent(
                        spots = state.spots,
                        recenterRequestId = recenterRequestId,
                        onMarkerClick = onMarkerClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreMapContent(
    spots: List<SpotDto>,
    recenterRequestId: Int,
    onMarkerClick: (SpotDto) -> Unit
) {
    val initialCenter = spots.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: DEFAULT_CAMERA_CENTER
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.builder()
            .target(initialCenter)
            .zoom(16f)
            .tilt(60f)
            .bearing(10f)
            .build()
    }
    val scope = rememberCoroutineScope()

    val mapStyle = remember {
        MapStyleOptions("""
            [
              { "featureType": "all", "elementType": "geometry", "stylers": [ { "color": "#111111" } ] },
              { "featureType": "all", "elementType": "labels.text.fill", "stylers": [ { "color": "#ffffff" } ] },
              { "featureType": "all", "elementType": "labels.text.stroke", "stylers": [ { "visibility": "off" } ] },
              { "featureType": "landscape", "elementType": "geometry", "stylers": [ { "color": "#1a1a1a" } ] },
              { "featureType": "poi", "stylers": [ { "visibility": "off" } ] },
              { "featureType": "road", "elementType": "geometry", "stylers": [ { "color": "#333333" } ] },
              { "featureType": "road", "elementType": "labels.icon", "stylers": [ { "visibility": "off" } ] },
              { "featureType": "road.highway", "elementType": "geometry", "stylers": [ { "color": "#444444" } ] },
              { "featureType": "road.highway", "elementType": "labels.text.fill", "stylers": [ { "color": "#888888" } ] },
              { "featureType": "transit", "stylers": [ { "visibility": "off" } ] },
              { "featureType": "water", "elementType": "geometry", "stylers": [ { "color": "#000000" } ] },
              { "featureType": "building", "elementType": "geometry", "stylers": [ { "color": "#222222" } ] }
            ]
        """.trimIndent())
    }

    LaunchedEffect(recenterRequestId) {
        if (recenterRequestId > 0) {
            scope.launch {
                cameraPositionState.animate(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.builder()
                            .target(initialCenter)
                            .zoom(16f)
                            .tilt(60f)
                            .build()
                    )
                )
            }
        }
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            mapStyleOptions = mapStyle,
            isBuildingEnabled = true,
            isMyLocationEnabled = false
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            rotationGesturesEnabled = true,
            tiltGesturesEnabled = true,
            compassEnabled = false
        )
    ) {
        spots.forEach { spot ->
            Marker(
                state = MarkerState(position = LatLng(spot.latitude, spot.longitude)),
                title = spot.name,
                icon = BitmapDescriptorFactory.defaultMarker(rarityMarkerHue(spot.rarity)),
                onClick = { onMarkerClick(spot); true }
            )
        }
    }
}

@Composable
private fun MapFloatingControls(modifier: Modifier = Modifier, onRecenter: () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SpotsSpacing.sm)) {
        MapControlButton(icon = Icons.Filled.MyLocation, onClick = onRecenter)
        MapControlButton(icon = Icons.Filled.FilterList, onClick = { /* Filtros ya están arriba de la pantalla */ })
    }
}

@Composable
private fun MapControlButton(icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = SpotsSurface,
        border = BorderStroke(1.dp, SpotsBorder),
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, modifier = Modifier.size(20.dp), tint = SpotsBlack)
        }
    }
}

@Composable
private fun ActiveFiltersOverlay(
    modifier: Modifier = Modifier,
    uiState: ExploreUiState,
    selectedRarity: Rarity?,
    selectedCategoryName: String?,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit
) {
    val resultCount = (uiState as? ExploreUiState.Success)?.spots?.size
    val filterLabel = listOfNotNull(selectedCategoryName, selectedRarity?.let { rarityLabel(it) })
        .joinToString(" · ")
        .ifBlank { "Todos los spots" }

    Surface(
        modifier = modifier
            .fillMaxWidth(0.85f)
            .height(50.dp)
            .let { if (hasActiveFilters) it.clickable(onClick = onClearFilters) else it },
        shape = RoundedCornerShape(14.dp),
        color = SpotsSurface,
        border = BorderStroke(1.dp, SpotsBorder),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SpotsSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.FilterList, null, tint = SpotsBlack, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(SpotsSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = filterLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SpotsBlack,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = resultCount?.let { "$it spot${if (it == 1) "" else "s"} encontrado${if (it == 1) "" else "s"}" } ?: "Buscando...",
                    style = MaterialTheme.typography.labelSmall,
                    color = SpotsTextSecondary,
                    fontSize = 9.sp
                )
            }
            if (hasActiveFilters) {
                Icon(Icons.Filled.Close, null, tint = SpotsTextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun DiscoveryCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpotsBlack),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(SpotsSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Descubre nuevos spots", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SpotsTextOnBlack)
                Text("Encuentra lugares únicos compartidos por la comunidad.", style = MaterialTheme.typography.bodySmall, color = SpotsTextOnBlack.copy(alpha = 0.6f), fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.width(SpotsSpacing.md))
            Icon(Icons.Filled.Landscape, null, modifier = Modifier.size(40.dp), tint = SpotsTextOnBlack.copy(alpha = 0.2f))
        }
    }
}

@Composable
private fun ExploreBottomNavigation(currentRoute: String, isAdmin: Boolean, onNavigate: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        color = SpotsSurface
    ) {
        Column {
            HorizontalDivider(color = SpotsBorder, thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem("explorar", Icons.Filled.Explore, "Explorar", currentRoute == "explorar", onNavigate)
                BottomNavItem("buscar", Icons.Filled.Search, "Buscar", false, onNavigate)

                Box(
                    modifier = Modifier.offset(y = (-10).dp).size(52.dp).clip(CircleShape).background(SpotsBlack).clickable { onNavigate("crear") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, null, tint = SpotsTextOnBlack, modifier = Modifier.size(26.dp))
                }

                BottomNavItem("actividad", Icons.Filled.RssFeed, "Actividad", false, onNavigate)
                BottomNavItem("perfil", Icons.Filled.Person, "Perfil", false, onNavigate)

                // Punto 3 pedido: Admin solo aparece si el usuario es admin de verdad
                // (JwtUtils.isAdmin, leído del JWT — no una suposición por estar logueado).
                if (isAdmin) {
                    BottomNavItem("admin", Icons.Filled.AdminPanelSettings, "Admin", false, onNavigate)
                }
            }
        }
    }
}

@Composable
private fun BottomNavItem(route: String, icon: ImageVector, label: String, isActive: Boolean, onClick: (String) -> Unit) {
    Column(
        modifier = Modifier.width(56.dp).clickable { onClick(route) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = if (isActive) SpotsBlack else SpotsTextSecondary, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium, color = if (isActive) SpotsBlack else SpotsTextSecondary, fontSize = 9.sp)
    }
}

@Composable
private fun MapErrorContent(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(SpotsSpacing.lg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.ErrorOutline, null, tint = SpotsTextSecondary, modifier = Modifier.size(40.dp))
        Spacer(modifier = Modifier.height(SpotsSpacing.sm))
        Text(message, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = SpotsTextSecondary, style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(SpotsSpacing.md))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack), shape = RoundedCornerShape(12.dp)) {
            Text("Reintentar", fontSize = 12.sp)
        }
    }
}

/**
 * Punto 5 pedido, dos arreglos:
 * 1) Antes era un Dialog casero (Box + AnimatedVisibility) que en algunos tamaños de pantalla
 *    quedaba con el botón "Ver detalles" cortado/inalcanzable. ModalBottomSheet es el
 *    componente de Material3 hecho específicamente para esto — maneja los insets del sistema
 *    y el tamaño correctamente en vez de simularlo a mano.
 * 2) Antes solo mostraba un ícono de pin fijo. Ahora busca la primera foto del spot (si subió
 *    alguna) y la muestra — mientras carga o si no hay foto, se ve el ícono de respaldo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotBottomSheet(
    spot: SpotDto,
    exploreViewModel: ExploreViewModel,
    onDismiss: () -> Unit,
    onViewDetails: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var imageUrl by remember(spot.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(spot.id) {
        imageUrl = exploreViewModel.fetchFirstImageUrl(spot.id)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpotsSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.padding(SpotsSpacing.xl)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SpotsSurfaceSoft,
                    border = BorderStroke(1.dp, SpotsBorder)
                ) {
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Imagen de ${spot.name}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Filled.Place, null, tint = SpotsTextSecondary, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.width(SpotsSpacing.lg))
                Column(modifier = Modifier.weight(1f)) {
                    Text(spot.name, style = MaterialTheme.typography.titleLarge, color = SpotsTextPrimary, fontWeight = FontWeight.Bold)
                    Text(spot.categoryName, style = MaterialTheme.typography.bodyMedium, color = SpotsTextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(SpotsSpacing.md))
            Text(spot.description, style = MaterialTheme.typography.bodySmall, color = SpotsTextSecondary, maxLines = 3)
            Spacer(modifier = Modifier.height(SpotsSpacing.xl))
            Button(
                onClick = onViewDetails,
                modifier = Modifier.fillMaxWidth().height(52.dp).navigationBarsPadding(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack, contentColor = SpotsTextOnBlack)
            ) {
                Text("Ver detalles", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun rarityMarkerHue(rarity: Rarity?): Float = when (rarity) {
    Rarity.COMMON -> BitmapDescriptorFactory.HUE_CYAN
    Rarity.RARE -> BitmapDescriptorFactory.HUE_AZURE
    Rarity.EPIC -> BitmapDescriptorFactory.HUE_VIOLET
    Rarity.LEGENDARY -> BitmapDescriptorFactory.HUE_YELLOW
    null -> BitmapDescriptorFactory.HUE_RED
}

private fun rarityIcon(rarity: Rarity?): ImageVector = when (rarity) {
    Rarity.COMMON -> Icons.Filled.Eco
    Rarity.RARE -> Icons.Filled.Diamond
    Rarity.EPIC -> Icons.Filled.AutoAwesome
    Rarity.LEGENDARY -> Icons.Filled.WorkspacePremium
    null -> Icons.Filled.Star
}

private fun rarityLabel(rarity: Rarity?): String = when (rarity) {
    Rarity.COMMON -> "Común"
    Rarity.RARE -> "Raro"
    Rarity.EPIC -> "Épico"
    Rarity.LEGENDARY -> "Legendario"
    null -> "Especial"
}

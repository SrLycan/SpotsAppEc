package com.spotsapp.mobile.ui.profile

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.spotsapp.mobile.data.remote.dto.SpotDto
import com.spotsapp.mobile.ui.theme.SpotsBackground
import com.spotsapp.mobile.ui.theme.SpotsBlack
import com.spotsapp.mobile.ui.theme.SpotsBorder
import com.spotsapp.mobile.ui.theme.SpotsError
import com.spotsapp.mobile.ui.theme.SpotsSpacing
import com.spotsapp.mobile.ui.theme.SpotsSurface
import com.spotsapp.mobile.ui.theme.SpotsSurfaceSoft
import com.spotsapp.mobile.ui.theme.SpotsTextOnBlack
import com.spotsapp.mobile.ui.theme.SpotsTextPrimary
import com.spotsapp.mobile.ui.theme.SpotsTextSecondary
import com.spotsapp.mobile.viewmodel.AllSpotsUiState
import com.spotsapp.mobile.viewmodel.AllSpotsViewModel
import kotlinx.coroutines.launch

/**
 * Pantalla "Ver todos" — lista completa de los spots del usuario (perfil propio: GET /spots/me;
 * perfil ajeno: APPROVED de GET /spots filtrados por ownerUsername). Sin límite de scroll.
 * En el perfil propio los spots se pueden eliminar con swipe; en el ajeno la lista es de solo
 * lectura.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllSpotsScreen(
    viewModel: AllSpotsViewModel,
    username: String,
    isOwnProfile: Boolean = true,
    onBack: () -> Unit,
    onSpotClick: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Spot pendiente de confirmación de borrado (swipe hacia la izquierda). Null = sin diálogo.
    var spotPendingDelete by remember { mutableStateOf<SpotDto?>(null) }
    var deleteErrorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(username) {
        viewModel.loadSpots(username, isOwnProfile)
    }

    Scaffold(
        containerColor = SpotsBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
                verticalAlignment = Alignment.CenterVertically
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
                Spacer(Modifier.width(SpotsSpacing.md))
                Text(
                    text = "Spots de $username",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SpotsTextPrimary
                )
            }
        }
    ) { padding ->
        when (val state = uiState) {
            is AllSpotsUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpotsBlack)
                }
            }
            is AllSpotsUiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(SpotsSpacing.xxl), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ErrorOutline, null, modifier = Modifier.size(48.dp), tint = SpotsTextSecondary.copy(alpha = 0.5f))
                        Spacer(Modifier.height(SpotsSpacing.md))
                        Text(state.message, textAlign = TextAlign.Center, color = SpotsTextSecondary)
                    }
                }
            }
            is AllSpotsUiState.Success -> {
                if (state.spots.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding).padding(SpotsSpacing.xxl), contentAlignment = Alignment.Center) {
                        Text(
                            if (state.isOwnProfile) "Todavía no tienes spots." else "Este usuario todavía no ha publicado spots.",
                            textAlign = TextAlign.Center,
                            color = SpotsTextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
                    ) {
                        items(state.spots, key = { it.id }) { spot ->
                            // El swipe para eliminar solo aplica a los spots propios; en el
                            // perfil ajeno la lista es de solo lectura.
                            if (state.isOwnProfile) {
                                SwipeToDeleteSpotRow(
                                    spot = spot,
                                    thumbnailUrl = state.thumbnails[spot.id],
                                    onClick = { onSpotClick(spot.id) },
                                    onSwipeToDelete = { spotPendingDelete = spot }
                                )
                            } else {
                                FullSpotRow(
                                    spot = spot,
                                    thumbnailUrl = state.thumbnails[spot.id],
                                    onClick = { onSpotClick(spot.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Confirmación antes de borrar — el swipe por sí solo no elimina nada.
        spotPendingDelete?.let { spot ->
            AlertDialog(
                onDismissRequest = { spotPendingDelete = null },
                title = { Text("¿Eliminar spot?", fontWeight = FontWeight.Bold) },
                text = { Text("Se eliminará \"${spot.name}\" permanentemente. Esta acción no se puede deshacer.") },
                confirmButton = {
                    TextButton(onClick = {
                        spotPendingDelete = null
                        viewModel.deleteSpot(spot.id) { success, error ->
                            if (!success) deleteErrorMessage = error
                        }
                    }) {
                        Text("Eliminar", color = SpotsError, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { spotPendingDelete = null }) {
                        Text("Cancelar", color = SpotsTextSecondary)
                    }
                },
                containerColor = SpotsSurface
            )
        }

        // Error simple del borrado (ej. sin conexión) — la lista igual se refresca sola.
        deleteErrorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = { deleteErrorMessage = null },
                title = { Text("No se pudo eliminar", fontWeight = FontWeight.Bold) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { deleteErrorMessage = null }) {
                        Text("Entendido")
                    }
                },
                containerColor = SpotsSurface
            )
        }
    }
}

/**
 * Fila con swipe hacia la izquierda para revelar la acción de eliminar. El swipe NO borra
 * directamente: solo dispara [onSwipeToDelete] para pedir confirmación, y siempre se
 * "resetea" visualmente después (con o sin confirmación) para que la fila vuelva a su lugar
 * en vez de quedar descolgada mientras se espera la respuesta del usuario/backend.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteSpotRow(
    spot: SpotDto,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onSwipeToDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onSwipeToDelete()
            }
            // Nunca confirmamos el dismiss automáticamente: la fila se resetea y solo
            // desaparece de verdad cuando loadSpots() la quita tras el borrado confirmado.
            false
        }
    )

    // Si el swipe queda "a medias" (por ejemplo el usuario cancela el diálogo), lo regresamos
    // suavemente a su posición original.
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            scope.launch { dismissState.reset() }
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SpotsError),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Eliminar",
                    tint = SpotsTextOnBlack,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = SpotsSpacing.lg)
                        .size(24.dp)
                )
            }
        }
    ) {
        FullSpotRow(spot, thumbnailUrl, onClick = onClick)
    }
}

@Composable
private fun FullSpotRow(spot: SpotDto, thumbnailUrl: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder)
    ) {
        Row(
            modifier = Modifier.padding(SpotsSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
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
                    Icon(
                        Icons.Filled.LocationOn,
                        null,
                        modifier = Modifier.align(Alignment.Center),
                        tint = SpotsTextSecondary.copy(alpha = 0.3f)
                    )
                }
            }

            Spacer(Modifier.width(SpotsSpacing.md))

            Column(Modifier.weight(1f)) {
                Text(spot.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, color = SpotsTextPrimary)
                Text(spot.categoryName, style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary)
                Spacer(Modifier.height(SpotsSpacing.xs))
                Text(spot.address, style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary, maxLines = 1)
            }

            Spacer(Modifier.width(SpotsSpacing.sm))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, modifier = Modifier.size(14.dp), tint = SpotsBlack)
                Spacer(Modifier.width(2.dp))
                Text(spot.status.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SpotsBlack)
            }
        }
    }
}

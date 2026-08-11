package com.spotsapp.mobile.ui.feed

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.spotsapp.mobile.data.remote.dto.SpotDto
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
import com.spotsapp.mobile.viewmodel.FeedUiState
import com.spotsapp.mobile.viewmodel.FeedViewModel

// =================================================================================================
// FEED — Rediseño visual "Social Premium" (Fase 5).
// Las fotografías de los spots son las protagonistas. Tarjetas limpias y tipografía elegante.
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    onSpotClick: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = SpotsBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Actividad",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = SpotsTextPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SpotsBackground),
                actions = {
                    IconButton(
                        onClick = { viewModel.loadFeed() },
                        modifier = Modifier
                            .padding(end = SpotsSpacing.sm)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SpotsSurface)
                            .border(1.dp, SpotsBorder, CircleShape)
                    ) {
                        Icon(Icons.Filled.Refresh, "Recargar", tint = SpotsBlack, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is FeedUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpotsBlack)
                }
            }
            is FeedUiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = { viewModel.loadFeed() },
                            modifier = Modifier.padding(top = SpotsSpacing.md),
                            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                            shape = RoundedCornerShape(SpotsRadius.button)
                        ) {
                            Text("Reintentar")
                        }
                    }
                }
            }
            is FeedUiState.Success -> {
                if (state.spots.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(SpotsSpacing.xxl)
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                null,
                                modifier = Modifier.size(48.dp),
                                tint = SpotsTextSecondary.copy(alpha = 0.3f)
                            )
                            Spacer(Modifier.height(SpotsSpacing.md))
                            Text(
                                "No hay actividad reciente",
                                style = MaterialTheme.typography.titleMedium,
                                color = SpotsTextPrimary
                            )
                            Text(
                                "Sigue a otros usuarios para ver sus descubrimientos.",
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotsTextSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp, top = padding.calculateTopPadding()),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        items(state.spots, key = { it.id }) { spot ->
                            FeedSpotCard(
                                spot = spot,
                                imageUrl = state.thumbnails[spot.id],
                                onClick = { onSpotClick(spot.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedSpotCard(spot: SpotDto, imageUrl: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpotsSurface)
            .clickable(onClick = onClick)
    ) {
        // User Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = SpotsSurfaceSoft,
                border = BorderStroke(1.dp, SpotsBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, null, modifier = Modifier.size(18.dp), tint = SpotsTextSecondary)
                }
            }
            Spacer(Modifier.width(SpotsSpacing.md))
            Text(
                spot.ownerUsername,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge,
                color = SpotsTextPrimary
            )
        }

        // Imagen del spot: si el spot tiene una foto subida, se muestra aquí (igual que en
        // "Mis Spots"/"Ver todos" del perfil). Si no tiene media, se mantiene el placeholder.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(SpotsSurfaceSoft)
        ) {
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Foto de ${spot.name}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Filled.LocationOn,
                    null,
                    modifier = Modifier.size(64.dp).align(Alignment.Center),
                    tint = SpotsTextSecondary.copy(alpha = 0.2f)
                )
            }
            
            // Category Badge Overlay
            Surface(
                modifier = Modifier
                    .padding(SpotsSpacing.md)
                    .align(Alignment.BottomStart),
                color = SpotsBlack.copy(alpha = 0.7f),
                shape = RoundedCornerShape(SpotsRadius.chip)
            ) {
                Text(
                    spot.categoryName,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = SpotsTextOnBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpotsSpacing.lg)
        ) {
            Text(
                spot.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SpotsTextPrimary
            )
            Spacer(Modifier.height(SpotsSpacing.xs))
            Text(
                spot.description,
                style = MaterialTheme.typography.bodyMedium,
                color = SpotsTextSecondary,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            
            Spacer(Modifier.height(SpotsSpacing.md))
            
            // Minimal action indicator
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(14.dp), tint = SpotsTextSecondary)
                Spacer(Modifier.width(SpotsSpacing.xs))
                Text(
                    "Ver ubicación",
                    style = MaterialTheme.typography.labelMedium,
                    color = SpotsTextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        
        // Separator
        Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(SpotsBackground))
    }
}

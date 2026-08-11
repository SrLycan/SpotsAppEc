package com.spotsapp.mobile.ui.social

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
import com.spotsapp.mobile.viewmodel.SocialListEntry
import com.spotsapp.mobile.viewmodel.SocialListType
import com.spotsapp.mobile.viewmodel.SocialListUiState
import com.spotsapp.mobile.viewmodel.SocialListViewModel
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// =================================================================================================
// SOCIAL LIST — Seguidores / Seguidos del perfil.
// Antes las tarjetas "Seguidores" y "Seguidos" del perfil no hacían nada; ahora abren esta
// pantalla con la lista real del endpoint (/follows/me/followers o /follows/me/following):
// avatar, fecha desde la que se sigue y botón de seguir/dejar de seguir según corresponda.
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialListScreen(
    viewModel: SocialListViewModel,
    type: SocialListType,
    onBack: () -> Unit,
    onUserClick: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val pendingActions by viewModel.pendingActions.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(type) { viewModel.load(type) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val title = when (type) {
        SocialListType.FOLLOWERS -> "Seguidores"
        SocialListType.FOLLOWING -> "Seguidos"
    }

    Scaffold(
        containerColor = SpotsBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SpotsTextPrimary
                )
            }
        }
    ) { padding ->
        when (val state = uiState) {
            is SocialListUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpotsBlack)
                }
            }
            is SocialListUiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(SpotsSpacing.xxl), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            state.message,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { viewModel.load(type) },
                            modifier = Modifier.padding(top = SpotsSpacing.md),
                            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                            shape = RoundedCornerShape(SpotsRadius.button)
                        ) {
                            Text("Reintentar")
                        }
                    }
                }
            }
            is SocialListUiState.Success -> {
                if (state.entries.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.Groups,
                                null,
                                modifier = Modifier.size(48.dp),
                                tint = SpotsTextSecondary.copy(alpha = 0.4f)
                            )
                            Spacer(Modifier.height(SpotsSpacing.md))
                            Text(
                                if (type == SocialListType.FOLLOWERS) {
                                    "Todavía no tienes seguidores."
                                } else {
                                    "Todavía no sigues a nadie."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotsTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
                    ) {
                        items(state.entries, key = { it.username }) { entry ->
                            SocialUserRow(
                                entry = entry,
                                actionPending = entry.username in pendingActions,
                                onToggle = { viewModel.toggleFollow(entry) },
                                onClick = { onUserClick(entry.username) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialUserRow(
    entry: SocialListEntry,
    actionPending: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(SpotsSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar real (o icono genérico si no tiene foto).
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = SpotsSurfaceSoft,
                border = BorderStroke(1.dp, SpotsBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (entry.avatarUrl != null) {
                        AsyncImage(
                            model = entry.avatarUrl,
                            contentDescription = "Foto de ${entry.username}",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Filled.Person, null, modifier = Modifier.size(24.dp), tint = SpotsTextSecondary)
                    }
                }
            }

            Spacer(Modifier.width(SpotsSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.username,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SpotsTextPrimary,
                    maxLines = 1
                )
                entry.followedAt?.let {
                    Text(
                        "Desde ${formatFollowedAt(it)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpotsTextSecondary
                    )
                }
            }

            Spacer(Modifier.width(SpotsSpacing.sm))

            // Botón único según el estado real: en "Seguidos" siempre es "Dejar de seguir";
            // en "Seguidores" permite seguir de vuelta (Seguir / Dejar de seguir).
            if (entry.isFollowing) {
                OutlinedButton(
                    onClick = onToggle,
                    enabled = !actionPending,
                    shape = RoundedCornerShape(SpotsRadius.button),
                    border = BorderStroke(1.dp, SpotsBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SpotsTextPrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (actionPending) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SpotsBlack, strokeWidth = 2.dp)
                    } else {
                        Text("Dejar de seguir", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                Button(
                    onClick = onToggle,
                    enabled = !actionPending,
                    shape = RoundedCornerShape(SpotsRadius.button),
                    colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack, contentColor = SpotsTextOnBlack),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    if (actionPending) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SpotsTextOnBlack, strokeWidth = 2.dp)
                    } else {
                        Text("Seguir", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

/** followedAt llega como ISO-8601 (con "Z" o con offset, p. ej. "2025-03-12T10:00:00Z"); se
 *  muestra como fecha legible. Si el formato no se puede parsear, se deja el texto original. */
private fun formatFollowedAt(iso: String): String = try {
    DateTimeFormatter.ofPattern("dd/MM/yyyy")
        .withZone(ZoneId.systemDefault())
        .format(OffsetDateTime.parse(iso).toInstant())
} catch (e: Exception) {
    iso
}

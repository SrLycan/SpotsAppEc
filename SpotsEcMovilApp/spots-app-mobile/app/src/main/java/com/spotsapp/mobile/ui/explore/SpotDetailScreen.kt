package com.spotsapp.mobile.ui.explore

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.spotsapp.mobile.data.remote.dto.MediaDto
import com.spotsapp.mobile.data.remote.dto.MediaType
import com.spotsapp.mobile.data.remote.dto.ReviewDto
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
import com.spotsapp.mobile.viewmodel.ReviewActionState
import com.spotsapp.mobile.viewmodel.SpotDeleteState
import com.spotsapp.mobile.viewmodel.SpotDetailUiState
import com.spotsapp.mobile.viewmodel.SpotDetailViewModel

// =================================================================================================
// SPOT DETAIL — rediseño visual (Fase 4).
// Diseño premium enfocado en la fotografía. Blanco, Negro y Grises.
// Jerarquía: Imagen > Nombre > Ubicación > Categoría > Descripción > Botón Acción > Reviews.
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotDetailScreen(
    spotId: Long,
    viewModel: SpotDetailViewModel,
    currentUsername: String?,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()
    val reviewActionState by viewModel.reviewActionState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Reseña que se está creando/editando en el diálogo. Null = diálogo cerrado.
    // Un ReviewDto no-null significa "editando esta reseña mía"; ReviewDialogTarget.New
    // significa "creando una reseña nueva".
    var reviewDialogTarget by remember { mutableStateOf<ReviewDialogTarget?>(null) }
    var reviewPendingDelete by remember { mutableStateOf<ReviewDto?>(null) }

    LaunchedEffect(spotId) { viewModel.load(spotId) }

    // Cuando el borrado termina con éxito, volvemos atrás automáticamente — la lista de
    // origen (perfil/feed/mapa) se refresca por su cuenta la próxima vez que se muestre.
    LaunchedEffect(deleteState) {
        if (deleteState is SpotDeleteState.Deleted) onBack()
    }

    // Cuando la reseña se envía/borra con éxito, cerramos el diálogo (el spot ya se recargó
    // dentro del ViewModel) y dejamos el estado listo para la próxima acción.
    LaunchedEffect(reviewActionState) {
        if (reviewActionState is ReviewActionState.Success) {
            reviewDialogTarget = null
            reviewPendingDelete = null
            viewModel.clearReviewActionState()
        }
    }

    Scaffold(containerColor = SpotsBackground) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val current = state) {
                SpotDetailUiState.Loading -> Loading(Modifier.fillMaxSize())
                is SpotDetailUiState.Error -> Error(current.message, { viewModel.load(spotId) }, Modifier.fillMaxSize())
                is SpotDetailUiState.Success -> {
                    val myReview = currentUsername?.let { username -> current.reviews.firstOrNull { it.username == username } }

                    Content(
                        spot = current.spot,
                        media = current.media,
                        reviews = current.reviews,
                        currentUsername = currentUsername,
                        myReview = myReview,
                        onAddOrEditReview = {
                            reviewDialogTarget = if (myReview != null) ReviewDialogTarget.Edit(myReview) else ReviewDialogTarget.New
                        },
                        onDeleteReview = { review -> reviewPendingDelete = review },
                        modifier = Modifier.fillMaxSize()
                    )

                    val isOwner = currentUsername != null && currentUsername == current.spot.ownerUsername
                    if (isOwner) {
                        DeleteButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(SpotsSpacing.lg)
                        )
                    }
                }
            }
            BackButton(onBack, Modifier.padding(SpotsSpacing.lg))
        }
    }

    if (showDeleteConfirm) {
        val spotName = (state as? SpotDetailUiState.Success)?.spot?.name.orEmpty()
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar spot?", fontWeight = FontWeight.Bold) },
            text = { Text("Se eliminará \"$spotName\" permanentemente. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(spotId)
                }) {
                    Text("Eliminar", color = SpotsError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = SpotsTextSecondary)
                }
            },
            containerColor = SpotsSurface
        )
    }

    if (deleteState is SpotDeleteState.Error) {
        AlertDialog(
            onDismissRequest = { viewModel.clearDeleteError() },
            title = { Text("No se pudo eliminar", fontWeight = FontWeight.Bold) },
            text = { Text((deleteState as SpotDeleteState.Error).message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearDeleteError() }) {
                    Text("Entendido")
                }
            },
            containerColor = SpotsSurface
        )
    }

    // Diálogo para dar/editar reseña.
    reviewDialogTarget?.let { target ->
        val existingReview = (target as? ReviewDialogTarget.Edit)?.review
        ReviewDialog(
            initialRating = existingReview?.rating ?: 5,
            initialComment = existingReview?.comment.orEmpty(),
            isEditing = existingReview != null,
            isSubmitting = reviewActionState is ReviewActionState.Submitting,
            onDismiss = {
                if (reviewActionState !is ReviewActionState.Submitting) reviewDialogTarget = null
            },
            onSubmit = { rating, comment ->
                viewModel.submitReview(spotId, existingReview?.id, rating, comment.ifBlank { null })
            }
        )
    }

    // Confirmación antes de borrar mi reseña.
    reviewPendingDelete?.let { review ->
        AlertDialog(
            onDismissRequest = { reviewPendingDelete = null },
            title = { Text("¿Eliminar tu reseña?", fontWeight = FontWeight.Bold) },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteReview(spotId, review.id) }) {
                    Text("Eliminar", color = SpotsError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewPendingDelete = null }) {
                    Text("Cancelar", color = SpotsTextSecondary)
                }
            },
            containerColor = SpotsSurface
        )
    }

    if (reviewActionState is ReviewActionState.Error) {
        AlertDialog(
            onDismissRequest = { viewModel.clearReviewActionState() },
            title = { Text("No se pudo completar la acción", fontWeight = FontWeight.Bold) },
            text = { Text((reviewActionState as ReviewActionState.Error).message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearReviewActionState() }) {
                    Text("Entendido")
                }
            },
            containerColor = SpotsSurface
        )
    }
}

/** Qué está pasando con el diálogo de reseña: nada abierto, creando una nueva, o editando la mía. */
private sealed class ReviewDialogTarget {
    data object New : ReviewDialogTarget()
    data class Edit(val review: ReviewDto) : ReviewDialogTarget()
}

@Composable
private fun Content(
    spot: SpotDto,
    media: List<MediaDto>,
    reviews: List<ReviewDto>,
    currentUsername: String?,
    myReview: ReviewDto?,
    onAddOrEditReview: () -> Unit,
    onDeleteReview: (ReviewDto) -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val heroImage = media.firstOrNull { it.type == MediaType.IMAGE }

    LazyColumn(modifier.fillMaxSize()) {
        item { HeroImage(heroImage) }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(SpotsSpacing.sm)
            ) {
                Text(
                    spot.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = SpotsTextPrimary,
                    fontWeight = FontWeight.Bold
                )

                CategoryPill(spot.categoryName)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = SpotsTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(SpotsSpacing.xs))
                    Text(
                        spot.address,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpotsTextSecondary
                    )
                }

                Spacer(Modifier.height(SpotsSpacing.md))

                Text(
                    spot.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SpotsTextPrimary,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.1f
                )

                Spacer(Modifier.height(SpotsSpacing.lg))

                Button(
                    onClick = {
                        val mapsUrl = "https://www.google.com/maps/dir/?api=1&destination=${spot.latitude},${spot.longitude}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)))
                    },
                    shape = RoundedCornerShape(SpotsRadius.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpotsBlack,
                        contentColor = SpotsTextOnBlack
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(SpotsSpacing.sm))
                    Text("Cómo llegar", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        // Multimedia adicional
        if (media.size > 1 || (media.size == 1 && heroImage == null)) {
            item {
                SectionTitle("Galería", Modifier.padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.sm))
            }
            val rest = media.filter { it.id != heroImage?.id }
            items(rest, key = { it.id }) {
                MediaCard(it, Modifier.padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.xs))
            }
        }

        // Reseñas
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md)
                    .padding(top = SpotsSpacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("Experiencias (${reviews.size})", Modifier.weight(1f))

                // Solo con sesión iniciada se puede dar/editar reseña. Un usuario solo puede
                // tener una reseña por spot (lo valida el backend), así que si ya la tiene el
                // botón pasa a "Editar" en vez de dejarlo crear una segunda.
                if (currentUsername != null) {
                    TextButton(onClick = onAddOrEditReview) {
                        Icon(
                            if (myReview != null) Icons.Filled.Edit else Icons.Filled.RateReview,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = SpotsBlack
                        )
                        Spacer(Modifier.width(SpotsSpacing.xs))
                        Text(
                            if (myReview != null) "Editar reseña" else "Dar reseña",
                            color = SpotsBlack,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        if (reviews.isEmpty()) {
            item {
                EmptyStateText(
                    "Todavía no hay reseñas. ¡Sé el primero en compartir!",
                    Modifier.padding(horizontal = SpotsSpacing.lg)
                )
            }
        }
        items(reviews, key = { it.id }) { review ->
            ReviewCard(
                review = review,
                isMine = currentUsername != null && review.username == currentUsername,
                onEdit = onAddOrEditReview,
                onDelete = { onDeleteReview(review) },
                modifier = Modifier.padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.xs)
            )
        }

        item { Spacer(Modifier.height(48.dp)) }
    }
}

@Composable
private fun HeroImage(image: MediaDto?) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(320.dp)
            .background(SpotsSurfaceSoft)
    ) {
        if (image != null) {
            AsyncImage(
                model = image.url,
                contentDescription = "Imagen del spot",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            // Gradiente sutil para que el botón de volver resalte
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent)
                        )
                    )
            )
        } else {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = SpotsTextSecondary.copy(alpha = 0.3f),
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun CategoryPill(category: String) {
    Surface(
        shape = RoundedCornerShape(SpotsRadius.chip),
        color = SpotsSurface,
        border = BorderStroke(1.dp, SpotsBorder),
        modifier = Modifier.padding(vertical = SpotsSpacing.xs)
    ) {
        Text(
            category,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            color = SpotsBlack,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = SpotsTextPrimary,
        fontWeight = FontWeight.Bold,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun EmptyStateText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = SpotsTextSecondary,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun MediaCard(media: MediaDto, modifier: Modifier = Modifier) = Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(SpotsRadius.card),
    colors = CardDefaults.cardColors(containerColor = SpotsSurface),
    border = BorderStroke(1.dp, SpotsBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
) {
    if (media.type == MediaType.IMAGE) {
        AsyncImage(
            model = media.url,
            contentDescription = "Imagen del spot",
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentScale = ContentScale.Crop
        )
    } else {
        Row(
            Modifier.padding(SpotsSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = SpotsBlack, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(SpotsSpacing.md))
            Column {
                Text("Video de la comunidad", fontWeight = FontWeight.Bold, color = SpotsTextPrimary, style = MaterialTheme.typography.bodyMedium)
                Text(media.url, maxLines = 1, overflow = TextOverflow.Ellipsis, color = SpotsTextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ReviewCard(
    review: ReviewDto,
    isMine: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) = Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(SpotsRadius.card),
    colors = CardDefaults.cardColors(containerColor = SpotsSurface),
    border = BorderStroke(1.dp, SpotsBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
) {
    Column(Modifier.padding(SpotsSpacing.lg), verticalArrangement = Arrangement.spacedBy(SpotsSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(review.username, fontWeight = FontWeight.Bold, color = SpotsTextPrimary, style = MaterialTheme.typography.bodyMedium)
                if (isMine) {
                    Spacer(Modifier.width(SpotsSpacing.xs))
                    Surface(
                        shape = RoundedCornerShape(SpotsRadius.chip),
                        color = SpotsSurfaceSoft
                    ) {
                        Text(
                            "Tú",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = SpotsTextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(5) { index ->
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (index < review.rating) SpotsBlack else SpotsBorder,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (isMine) {
                    Spacer(Modifier.width(SpotsSpacing.xs))
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar mi reseña", tint = SpotsTextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar mi reseña", tint = SpotsError, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        review.comment?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(SpotsSpacing.xs))
            Text(
                it,
                color = SpotsTextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.1f
            )
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onBack,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(SpotsSurface.copy(alpha = 0.8f)),
        colors = IconButtonDefaults.iconButtonColors(contentColor = SpotsTextPrimary)
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
    }
}

/** Botón flotante arriba a la derecha, solo visible cuando el spot es del usuario logueado. */
@Composable
private fun DeleteButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(SpotsSurface.copy(alpha = 0.8f)),
        colors = IconButtonDefaults.iconButtonColors(contentColor = SpotsError)
    ) {
        Icon(Icons.Filled.Delete, contentDescription = "Eliminar spot")
    }
}

@Composable
private fun Loading(modifier: Modifier) = Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    CircularProgressIndicator(color = SpotsBlack)
}

@Composable
private fun Error(message: String, retry: () -> Unit, modifier: Modifier) = Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
        Text(message, color = SpotsError, style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = retry,
            shape = RoundedCornerShape(SpotsRadius.button),
            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack)
        ) {
            Text("Reintentar")
        }
    }
}

/** Diálogo para crear o editar "mi reseña": estrellas tocables (1 a 5) + comentario opcional. */
@Composable
private fun ReviewDialog(
    initialRating: Int,
    initialComment: String,
    isEditing: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, comment: String) -> Unit
) {
    var rating by remember { mutableStateOf(initialRating) }
    var comment by remember { mutableStateOf(initialComment) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotsSurface,
        title = {
            Text(if (isEditing) "Editar mi reseña" else "Danos tu opinión", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(5) { index ->
                        val starValue = index + 1
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "$starValue estrellas",
                            tint = if (starValue <= rating) SpotsBlack else SpotsBorder,
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(enabled = !isSubmitting) { rating = starValue }
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comentario (opcional)") },
                    placeholder = { Text("Cuéntanos tu experiencia en este spot...") },
                    enabled = !isSubmitting,
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(SpotsRadius.input),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotsBlack,
                        unfocusedBorderColor = SpotsBorder,
                        cursorColor = SpotsBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = { onSubmit(rating, comment.trim()) }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SpotsBlack, strokeWidth = 2.dp)
                } else {
                    Text(if (isEditing) "Guardar" else "Publicar", fontWeight = FontWeight.Bold, color = SpotsBlack)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancelar", color = SpotsTextSecondary)
            }
        }
    )
}

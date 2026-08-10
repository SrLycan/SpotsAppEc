package com.spotsapp.mobile.ui.admin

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spotsapp.mobile.data.remote.dto.CategoryResponse
import com.spotsapp.mobile.data.remote.dto.Rarity
import com.spotsapp.mobile.data.remote.dto.ReviewDto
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
import com.spotsapp.mobile.viewmodel.AdminUiState
import com.spotsapp.mobile.viewmodel.AdminViewModel

// =================================================================================================
// ADMIN — Rediseño visual (Fase 6) + 3 pestañas nuevas pedidas: el backend ya reservaba estas
// acciones para ADMIN (eliminar spots, crear/eliminar categorías, eliminar reseñas) pero no
// había ningún lugar en la app para usarlas. "Pendientes" es exactamente igual que antes.
// =================================================================================================
private enum class AdminTab(val label: String) {
    PENDING("Pendientes"),
    PUBLISHED("Publicados"),
    CATEGORIES("Categorías")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit,
    onSpotClick: (Long) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = AdminTab.entries.toList()

    Scaffold(
        containerColor = SpotsBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text("Moderación", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SpotsBackground),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.padding(start = SpotsSpacing.sm).size(40.dp).clip(CircleShape)
                                .background(SpotsSurface).border(1.dp, SpotsBorder, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = SpotsBlack, modifier = Modifier.size(20.dp))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                when (tabs[selectedTab]) {
                                    AdminTab.PENDING -> viewModel.loadPendingSpots()
                                    AdminTab.PUBLISHED -> viewModel.loadPublishedSpots()
                                    AdminTab.CATEGORIES -> viewModel.loadCategories()
                                }
                            },
                            modifier = Modifier.padding(end = SpotsSpacing.sm).size(40.dp).clip(CircleShape)
                                .background(SpotsSurface).border(1.dp, SpotsBorder, CircleShape)
                        ) {
                            Icon(Icons.Filled.Refresh, "Recargar", tint = SpotsBlack, modifier = Modifier.size(20.dp))
                        }
                    }
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = SpotsBackground,
                    contentColor = SpotsBlack
                ) {
                    tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(tab.label, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when (tabs[selectedTab]) {
            AdminTab.PENDING -> PendingTab(viewModel = viewModel, onSpotClick = onSpotClick, modifier = Modifier.padding(padding))
            AdminTab.PUBLISHED -> PublishedSpotsTab(viewModel = viewModel, onSpotClick = onSpotClick, modifier = Modifier.padding(padding))
            AdminTab.CATEGORIES -> CategoriesTab(viewModel = viewModel, modifier = Modifier.padding(padding))
        }
    }
}

// =================================================================================================
// TAB 1: Pendientes — idéntico al comportamiento original (aprobar / rechazar)
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PendingTab(viewModel: AdminViewModel, onSpotClick: (Long) -> Unit, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsState()

    var showApproveDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var selectedSpot by remember { mutableStateOf<SpotDto?>(null) }
    var selectedRarity by remember { mutableStateOf(Rarity.COMMON) }
    var pointsReward by remember { mutableStateOf("50") }
    var rejectionReason by remember { mutableStateOf("") }
    var rarityExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        when (val state = uiState) {
            is AdminUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SpotsBlack)
                }
            }
            is AdminUiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = { viewModel.loadPendingSpots() },
                            modifier = Modifier.padding(top = SpotsSpacing.md),
                            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack)
                        ) { Text("Reintentar") }
                    }
                }
            }
            is AdminUiState.ActionSuccess -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.size(64.dp), tint = SpotsBlack)
                        Spacer(Modifier.height(SpotsSpacing.md))
                        Text(state.message, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { viewModel.loadPendingSpots() },
                            modifier = Modifier.padding(top = SpotsSpacing.lg),
                            colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                            shape = RoundedCornerShape(SpotsRadius.button)
                        ) { Text("Continuar") }
                    }
                }
            }
            is AdminUiState.Success -> {
                val pendingSpots = state.pendingSpots
                if (pendingSpots.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.CheckCircle, null, Modifier.size(48.dp), tint = SpotsTextSecondary.copy(alpha = 0.2f))
                            Spacer(Modifier.height(SpotsSpacing.md))
                            Text("Todo al día", style = MaterialTheme.typography.titleMedium, color = SpotsTextPrimary, fontWeight = FontWeight.Bold)
                            Text("No hay spots pendientes de revisión.", style = MaterialTheme.typography.bodyMedium, color = SpotsTextSecondary)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
                    ) {
                        item {
                            Text("${pendingSpots.size} spot(s) pendiente(s)", style = MaterialTheme.typography.labelLarge, color = SpotsTextSecondary)
                        }
                        items(pendingSpots, key = { it.id }) { spot ->
                            PendingSpotCard(
                                spot = spot,
                                onApprove = { selectedSpot = spot; showApproveDialog = true },
                                onReject = { selectedSpot = spot; rejectionReason = ""; showRejectDialog = true },
                                onViewDetail = { onSpotClick(spot.id) }
                            )
                        }
                    }
                }
            }
        }

        if (showApproveDialog && selectedSpot != null) {
            AlertDialog(
                onDismissRequest = { showApproveDialog = false },
                containerColor = SpotsSurface,
                title = { Text("Aprobar Spot", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                        Text(selectedSpot!!.name, style = MaterialTheme.typography.bodyLarge, color = SpotsTextPrimary)
                        ExposedDropdownMenuBox(expanded = rarityExpanded, onExpandedChange = { rarityExpanded = !rarityExpanded }) {
                            OutlinedTextField(
                                value = selectedRarity.name,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Rareza") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rarityExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                shape = RoundedCornerShape(SpotsRadius.input),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotsBlack, cursorColor = SpotsBlack)
                            )
                            ExposedDropdownMenu(expanded = rarityExpanded, onDismissRequest = { rarityExpanded = false }) {
                                Rarity.entries.forEach { rarity ->
                                    DropdownMenuItem(text = { Text(rarity.name) }, onClick = { selectedRarity = rarity; rarityExpanded = false })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = pointsReward,
                            onValueChange = { pointsReward = it },
                            label = { Text("Puntos") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(SpotsRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotsBlack, cursorColor = SpotsBlack)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val points = pointsReward.toIntOrNull() ?: 50
                            viewModel.approveSpot(selectedSpot!!.id, selectedRarity, points)
                            showApproveDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                        shape = RoundedCornerShape(SpotsRadius.button)
                    ) { Text("Aprobar") }
                },
                dismissButton = { TextButton(onClick = { showApproveDialog = false }) { Text("Cancelar", color = SpotsTextSecondary) } }
            )
        }

        if (showRejectDialog && selectedSpot != null) {
            AlertDialog(
                onDismissRequest = { showRejectDialog = false },
                containerColor = SpotsSurface,
                title = { Text("Rechazar Spot", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                        Text(selectedSpot!!.name, style = MaterialTheme.typography.bodyLarge, color = SpotsTextPrimary)
                        OutlinedTextField(
                            value = rejectionReason,
                            onValueChange = { rejectionReason = it },
                            label = { Text("Motivo del rechazo") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(SpotsRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotsBlack, cursorColor = SpotsBlack)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.rejectSpot(selectedSpot!!.id, rejectionReason); showRejectDialog = false },
                        enabled = rejectionReason.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(SpotsRadius.button)
                    ) { Text("Confirmar Rechazo") }
                },
                dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text("Cancelar", color = SpotsTextSecondary) } }
            )
        }
    }
}

// =================================================================================================
// TAB 2: Publicados — eliminar spots ya creados/aprobados, y ver/eliminar sus reseñas
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublishedSpotsTab(viewModel: AdminViewModel, onSpotClick: (Long) -> Unit, modifier: Modifier = Modifier) {
    val spots by viewModel.publishedSpots.collectAsState()
    val loading by viewModel.publishedSpotsLoading.collectAsState()
    var spotPendingDelete by remember { mutableStateOf<SpotDto?>(null) }
    var spotForReviews by remember { mutableStateOf<SpotDto?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadPublishedSpots() }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            loading && spots.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SpotsBlack) }
            }
            spots.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay spots publicados todavía.", color = SpotsTextSecondary)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
                ) {
                    item { Text("${spots.size} spot(s) publicado(s)", style = MaterialTheme.typography.labelLarge, color = SpotsTextSecondary) }
                    items(spots, key = { it.id }) { spot ->
                        PublishedSpotCard(
                            spot = spot,
                            onViewDetail = { onSpotClick(spot.id) },
                            onViewReviews = { spotForReviews = spot; viewModel.loadReviewsForSpot(spot.id) },
                            onDelete = { spotPendingDelete = spot }
                        )
                    }
                }
            }
        }

        errorMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { errorMessage = null },
                containerColor = SpotsSurface,
                title = { Text("No se pudo completar", fontWeight = FontWeight.Bold) },
                text = { Text(msg, color = SpotsTextSecondary) },
                confirmButton = { TextButton(onClick = { errorMessage = null }) { Text("Entendido") } }
            )
        }

        spotPendingDelete?.let { spot ->
            AlertDialog(
                onDismissRequest = { spotPendingDelete = null },
                containerColor = SpotsSurface,
                title = { Text("Eliminar spot", fontWeight = FontWeight.Bold) },
                text = { Text("Esto elimina \"${spot.name}\" permanentemente, junto con sus fotos y reseñas. ¿Continuar?", color = SpotsTextSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteSpot(spot.id) { error -> errorMessage = error }
                            spotPendingDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(SpotsRadius.button)
                    ) { Text("Eliminar") }
                },
                dismissButton = { TextButton(onClick = { spotPendingDelete = null }) { Text("Cancelar", color = SpotsTextSecondary) } }
            )
        }
    }

    spotForReviews?.let { spot ->
        ReviewsBottomSheet(
            spot = spot,
            viewModel = viewModel,
            onDismiss = { spotForReviews = null; viewModel.clearReviews() }
        )
    }
}

@Composable
private fun PublishedSpotCard(spot: SpotDto, onViewDetail: () -> Unit, onViewReviews: () -> Unit, onDelete: () -> Unit) {
    Card(
        onClick = onViewDetail,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotsRadius.card),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(SpotsSpacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(32.dp), shape = RoundedCornerShape(SpotsRadius.input), color = SpotsSurfaceSoft) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(16.dp), tint = SpotsTextSecondary) }
                }
                Spacer(Modifier.width(SpotsSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(spot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
                    Text("Por ${spot.ownerUsername} · ${spot.categoryName}", style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary)
                }
            }
            Spacer(Modifier.height(SpotsSpacing.md))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.sm)) {
                OutlinedButton(
                    onClick = onViewReviews,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SpotsRadius.button),
                    border = BorderStroke(1.dp, SpotsBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SpotsBlack)
                ) {
                    Icon(Icons.Filled.RateReview, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reseñas")
                }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SpotsRadius.button),
                    border = BorderStroke(1.dp, SpotsBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Filled.Delete, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewsBottomSheet(spot: SpotDto, viewModel: AdminViewModel, onDismiss: () -> Unit) {
    val reviews by viewModel.reviewsForSpot.collectAsState()
    val loading by viewModel.reviewsLoading.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpotsSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.padding(horizontal = SpotsSpacing.xl).navigationBarsPadding()) {
            Text("Reseñas de \"${spot.name}\"", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
            Spacer(Modifier.height(SpotsSpacing.lg))
            when {
                loading -> {
                    Box(Modifier.fillMaxWidth().padding(vertical = SpotsSpacing.xl), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SpotsBlack)
                    }
                }
                reviews.isEmpty() -> {
                    Text("Este spot todavía no tiene reseñas.", color = SpotsTextSecondary, modifier = Modifier.padding(bottom = SpotsSpacing.xl))
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                        reviews.forEach { review ->
                            ReviewRow(review = review, onDelete = { viewModel.deleteReview(review.id) {} })
                        }
                    }
                    Spacer(Modifier.height(SpotsSpacing.xl))
                }
            }
        }
    }
}

@Composable
private fun ReviewRow(review: ReviewDto, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(review.username, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
                Spacer(Modifier.width(SpotsSpacing.sm))
                Text("★".repeat(review.rating), style = MaterialTheme.typography.labelSmall, color = SpotsBlack)
            }
            review.comment?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = SpotsTextSecondary)
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, "Eliminar reseña", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        }
    }
}

// =================================================================================================
// TAB 3: Categorías — crear / eliminar
// =================================================================================================
@Composable
private fun CategoriesTab(viewModel: AdminViewModel, modifier: Modifier = Modifier) {
    val categories by viewModel.categories.collectAsState()
    val loading by viewModel.categoriesLoading.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var categoryPendingDelete by remember { mutableStateOf<CategoryResponse?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadCategories() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(SpotsSpacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${categories.size} categoría(s)", style = MaterialTheme.typography.labelLarge, color = SpotsTextSecondary)
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                    shape = RoundedCornerShape(SpotsRadius.button)
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nueva")
                }
            }
            when {
                loading && categories.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SpotsBlack) }
                }
                categories.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Todavía no hay categorías creadas.", color = SpotsTextSecondary)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SpotsSpacing.sm)
                    ) {
                        items(categories, key = { it.id }) { category ->
                            CategoryRow(category = category, onDelete = { categoryPendingDelete = category })
                        }
                    }
                }
            }
        }

        errorMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { errorMessage = null },
                containerColor = SpotsSurface,
                title = { Text("No se pudo completar", fontWeight = FontWeight.Bold) },
                text = { Text(msg, color = SpotsTextSecondary) },
                confirmButton = { TextButton(onClick = { errorMessage = null }) { Text("Entendido") } }
            )
        }

        categoryPendingDelete?.let { category ->
            AlertDialog(
                onDismissRequest = { categoryPendingDelete = null },
                containerColor = SpotsSurface,
                title = { Text("Eliminar categoría", fontWeight = FontWeight.Bold) },
                text = { Text("¿Eliminar \"${category.name}\"? Los spots que ya la usan podrían verse afectados.", color = SpotsTextSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteCategory(category.id) { error -> errorMessage = error }
                            categoryPendingDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(SpotsRadius.button)
                    ) { Text("Eliminar") }
                },
                dismissButton = { TextButton(onClick = { categoryPendingDelete = null }) { Text("Cancelar", color = SpotsTextSecondary) } }
            )
        }

        if (showCreateDialog) {
            CreateCategoryDialog(
                onDismiss = { showCreateDialog = false },
                onCreate = { name, description ->
                    viewModel.createCategory(name, description) { error -> errorMessage = error }
                    showCreateDialog = false
                }
            )
        }
    }
}

@Composable
private fun CategoryRow(category: CategoryResponse, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotsRadius.card),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.padding(SpotsSpacing.md).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(category.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SpotsTextPrimary)
                category.description?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = SpotsTextSecondary, maxLines = 1)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, "Eliminar categoría", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CreateCategoryDialog(onDismiss: () -> Unit, onCreate: (name: String, description: String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotsSurface,
        title = { Text("Nueva categoría", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(SpotsRadius.input),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotsBlack, cursorColor = SpotsBlack)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(SpotsRadius.input),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SpotsBlack, cursorColor = SpotsBlack)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description.ifBlank { null }) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                shape = RoundedCornerShape(SpotsRadius.button)
            ) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = SpotsTextSecondary) } }
    )
}

@Composable
private fun PendingSpotCard(
    spot: SpotDto,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onViewDetail: () -> Unit
) {
    Card(
        onClick = onViewDetail,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpotsRadius.card),
        colors = CardDefaults.cardColors(containerColor = SpotsSurface),
        border = BorderStroke(1.dp, SpotsBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(SpotsSpacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(SpotsRadius.input),
                    color = SpotsSurfaceSoft
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(16.dp), tint = SpotsTextSecondary)
                    }
                }
                Spacer(Modifier.width(SpotsSpacing.md))
                Text(spot.name, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = SpotsTextPrimary)
            }
            Spacer(Modifier.height(SpotsSpacing.md))
            Text(spot.description, style = MaterialTheme.typography.bodyMedium,
                maxLines = 2, color = SpotsTextSecondary)
            Spacer(Modifier.height(SpotsSpacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Por: ", style = MaterialTheme.typography.labelSmall, color = SpotsTextSecondary)
                Text(spot.ownerUsername, style = MaterialTheme.typography.labelSmall, color = SpotsTextPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(SpotsSpacing.sm))
                Surface(color = SpotsSurfaceSoft, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        spot.categoryName,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = SpotsTextSecondary
                    )
                }
            }
            Spacer(Modifier.height(SpotsSpacing.lg))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpotsSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(SpotsRadius.button),
                    border = BorderStroke(1.dp, SpotsBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Filled.Cancel, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rechazar")
                }
                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SpotsBlack),
                    shape = RoundedCornerShape(SpotsRadius.button)
                ) {
                    Icon(Icons.Filled.CheckCircle, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Aprobar")
                }
            }
        }
    }
}
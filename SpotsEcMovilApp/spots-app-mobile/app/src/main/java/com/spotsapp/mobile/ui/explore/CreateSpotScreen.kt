package com.spotsapp.mobile.ui.explore

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.spotsapp.mobile.data.repository.AddressPrediction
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
import com.spotsapp.mobile.viewmodel.CreateSpotUiState
import com.spotsapp.mobile.viewmodel.CreateSpotViewModel
import java.io.File
import java.io.FileOutputStream

// Mismo centro por defecto que ExploreMapScreen (Quito) para cuando el usuario todavía no
// eligió ninguna ubicación.
private val DEFAULT_MAP_CENTER = LatLng(-0.1807, -78.4678)
private const val DEFAULT_MAP_ZOOM = 14f

// =================================================================================================
// CREATE SPOT — rediseño visual (Fase 4). Mismo flujo funcional que antes: mismos campos, mismo
// ViewModel, mismo autocompletado de Places, mismo GPS, mismo mapa arrastrable, misma validación
// y el mismo fix ya existente de `displayedError` (error del ViewModel visible además del de
// validación local). Solo cambia la capa visual: inputs, labels, botones y estados siguiendo el
// Design System de Fase 1 (sección 16 del brief).
// =================================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSpotScreen(
    viewModel: CreateSpotViewModel,
    onBack: () -> Unit,
    onSpotCreated: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val addressPredictions by viewModel.addressPredictions.collectAsState()
    val selectedLocation by viewModel.selectedLocation.collectAsState()
    val locationLoading by viewModel.locationLoading.collectAsState()

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var addressQuery by remember { mutableStateOf("") }
    var showPredictions by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf(-1L) }
    var selectedCategoryIndex by remember { mutableIntStateOf(-1) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var mediaContentType by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var categories by remember { mutableStateOf<List<com.spotsapp.mobile.data.remote.dto.CategoryResponse>>(emptyList()) }

    val context = LocalContext.current

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }

    // Mensaje de error a mostrar: el de validación local de formulario, o el que venga del
    // ViewModel (creación de spot / subida de multimedia) — antes este segundo caso nunca se
    // mostraba (bug: el Error del ViewModel quedaba oculto detrás de `errorMessage?.let`).
    val displayedError = (uiState as? CreateSpotUiState.Error)?.message ?: validationError

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            // Solo se permiten IMÁGENES. El selector ya filtra con "image/*", pero algunos
            // proveedores de contenido pueden devolver un tipo distinto — se valida igual y se
            // rechaza con un mensaje claro (los videos no están soportados).
            val type = context.contentResolver.getType(it) ?: "image/jpeg"
            if (!type.startsWith("image/")) {
                selectedFileUri = null
                selectedFileName = ""
                mediaContentType = ""
                validationError = "Solo se permiten imágenes (JPG, PNG o WEBP). Los videos no están soportados."
            } else {
                selectedFileUri = it
                selectedFileName = it.lastPathSegment?.substringAfterLast('/') ?: "archivo"
                mediaContentType = type
                validationError = null
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onUseCurrentLocation()
        } else {
            validationError = "Se necesita permiso de ubicación para usar tu posición actual."
        }
    }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is CreateSpotUiState.CategoriesLoaded -> {
                categories = state.categories
                if (categories.isNotEmpty()) {
                    selectedCategoryId = categories[0].id
                    selectedCategoryIndex = 0
                }
            }
            is CreateSpotUiState.Success -> {
                onSpotCreated(state.spotId)
                viewModel.resetState()
            }
            else -> {}
        }
    }

    // Cuando el ViewModel resuelve una ubicación (autocompletado, GPS, o arrastrar el pin),
    // sincroniza el texto de dirección visible.
    LaunchedEffect(selectedLocation) {
        selectedLocation?.let { addressQuery = it.address }
    }

    Scaffold(
        containerColor = SpotsBackground,
        topBar = {
            CreateSpotTopBar(onBack)
        }
    ) { padding ->
        if (uiState is CreateSpotUiState.Loading && categories.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SpotsBlack)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = SpotsSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)
            ) {
                Spacer(Modifier.height(SpotsSpacing.sm))

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 4 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                        SectionLabel("Información del spot")

                        SpotsField(
                            value = name,
                            onValueChange = { name = it },
                            label = "Nombre del spot *",
                            placeholder = "Ej. Mirador del Guápulo",
                            leadingIcon = Icons.Filled.Edit,
                            singleLine = true
                        )

                        SpotsField(
                            value = description,
                            onValueChange = { description = it },
                            label = "Descripción *",
                            placeholder = "Cuéntanos por qué este lugar es especial...",
                            leadingIcon = Icons.Filled.Description,
                            minLines = 3,
                            maxLines = 5
                        )
                    }
                }

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(500, delayMillis = 100)) + slideInVertically(tween(500, delayMillis = 100)) { it / 4 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                        SectionLabel("Ubicación")

                        // Dirección con autocompletado de Google Places
                        ExposedDropdownMenuBox(
                            expanded = showPredictions && addressPredictions.isNotEmpty(),
                            onExpandedChange = { showPredictions = it }
                        ) {
                            SpotsField(
                                value = addressQuery,
                                onValueChange = {
                                    addressQuery = it
                                    showPredictions = true
                                    viewModel.onAddressQueryChanged(it)
                                },
                                label = "Buscar dirección *",
                                placeholder = "Ej. Av. Amazonas y Naciones Unidas",
                                leadingIcon = Icons.Filled.Search,
                                singleLine = true,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = showPredictions && addressPredictions.isNotEmpty(),
                                onDismissRequest = { showPredictions = false }
                            ) {
                                addressPredictions.forEach { prediction: AddressPrediction ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    prediction.primaryText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = SpotsTextPrimary
                                                )
                                                Text(
                                                    prediction.secondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SpotsTextSecondary
                                                )
                                            }
                                        },
                                        onClick = {
                                            showPredictions = false
                                            viewModel.onPredictionSelected(prediction)
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    viewModel.onUseCurrentLocation()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                            },
                            enabled = !locationLoading,
                            shape = RoundedCornerShape(SpotsRadius.button),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SpotsTextPrimary),
                            border = BorderStroke(1.dp, SpotsBorder),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (locationLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.height(18.dp).width(18.dp),
                                    color = SpotsBlack,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(SpotsSpacing.sm))
                            Text("Usar mi ubicación actual")
                        }
                    }
                }

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(500, delayMillis = 200)) + slideInVertically(tween(500, delayMillis = 200)) { it / 4 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.sm)) {
                        // Mapa
                        val mapCenter = selectedLocation?.let { LatLng(it.latitude, it.longitude) } ?: DEFAULT_MAP_CENTER
                        val cameraPositionState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(mapCenter, DEFAULT_MAP_ZOOM)
                        }
                        LaunchedEffect(selectedLocation) {
                            selectedLocation?.let {
                                cameraPositionState.position = CameraPosition.fromLatLngZoom(
                                    LatLng(it.latitude, it.longitude), DEFAULT_MAP_ZOOM
                                )
                            }
                        }

                        val markerState = remember { MarkerState(position = mapCenter) }
                        LaunchedEffect(selectedLocation) {
                            selectedLocation?.let { markerState.position = LatLng(it.latitude, it.longitude) }
                        }
                        LaunchedEffect(markerState) {
                            snapshotFlow { markerState.position }.collect { pos ->
                                if (selectedLocation == null ||
                                    pos.latitude != selectedLocation!!.latitude ||
                                    pos.longitude != selectedLocation!!.longitude
                                ) {
                                    viewModel.onMapLocationPicked(pos.latitude, pos.longitude, address = null)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                            shape = RoundedCornerShape(SpotsRadius.card),
                            colors = CardDefaults.cardColors(containerColor = SpotsSurfaceSoft),
                            border = BorderStroke(1.dp, SpotsBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            GoogleMap(
                                modifier = Modifier.fillMaxSize(),
                                cameraPositionState = cameraPositionState,
                                onMapClick = { latLng -> markerState.position = latLng }
                            ) {
                                if (selectedLocation != null) {
                                    Marker(
                                        state = markerState,
                                        draggable = true,
                                        onClick = { false }
                                    )
                                }
                            }
                        }

                        selectedLocation?.let { loc ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = SpotsTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(SpotsSpacing.xs))
                                Text(
                                    "%.5f, %.5f".format(loc.latitude, loc.longitude),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SpotsTextSecondary
                                )
                            }
                        } ?: Text(
                            "Toca el mapa para elegir el punto exacto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SpotsTextSecondary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(500, delayMillis = 300)) + slideInVertically(tween(500, delayMillis = 300)) { it / 4 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                        // Categoría
                        ExposedDropdownMenuBox(
                            expanded = categoryExpanded,
                            onExpandedChange = { categoryExpanded = !categoryExpanded }
                        ) {
                            SpotsField(
                                value = if (selectedCategoryIndex >= 0) categories[selectedCategoryIndex].name else "",
                                onValueChange = {},
                                readOnly = true,
                                label = "Categoría *",
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false }
                            ) {
                                categories.forEachIndexed { index, category ->
                                    DropdownMenuItem(
                                        text = { Text(category.name, color = SpotsTextPrimary) },
                                        onClick = {
                                            selectedCategoryId = category.id
                                            selectedCategoryIndex = index
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Multimedia — obligatoria y SOLO imágenes (los videos no se ven bien en
                        // la app y se deshabilitaron por pedido).
                        SectionLabel("Imagen del spot *")
                        OutlinedButton(
                            onClick = { filePickerLauncher.launch(arrayOf("image/*")) },
                            shape = RoundedCornerShape(SpotsRadius.button),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SpotsTextPrimary),
                            border = BorderStroke(1.dp, SpotsBorder),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(SpotsSpacing.sm))
                            Text(if (selectedFileUri != null) selectedFileName else "Seleccionar imagen (JPG, PNG, WEBP)")
                        }

                        // Mensaje de error
                        displayedError?.let {
                            Text(
                                text = it,
                                color = SpotsError,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(Modifier.height(SpotsSpacing.xs))

                        // Botón crear
                        PrimaryButton(
                            text = "Crear Spot",
                            onClick = {
                                validationError = null
                                val loc = selectedLocation
                                when {
                                    name.isBlank() || description.isBlank() -> {
                                        validationError = "Completa todos los campos obligatorios (*)"
                                        return@PrimaryButton
                                    }
                                    loc == null -> {
                                        validationError = "Selecciona una ubicación: busca una dirección, usa tu ubicación actual o toca el mapa."
                                        return@PrimaryButton
                                    }
                                    selectedCategoryId < 0 -> {
                                        validationError = "Selecciona una categoría"
                                        return@PrimaryButton
                                    }
                                    selectedFileUri == null -> {
                                        validationError = "Sube una imagen del spot (obligatoria)"
                                        return@PrimaryButton
                                    }
                                }

                                val file: File? = selectedFileUri?.let { uri ->
                                    try {
                                        context.contentResolver.openInputStream(uri)?.use { stream ->
                                            val safeName = selectedFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                            val tempFile = File(context.cacheDir, "upload_$safeName")
                                            FileOutputStream(tempFile).use { out -> stream.copyTo(out) }
                                            tempFile
                                        }
                                    } catch (e: Exception) {
                                        validationError = "No se pudo leer el archivo seleccionado: ${e.message}"
                                        null
                                    }
                                }

                                viewModel.createSpot(
                                    name = name, description = description,
                                    latitude = loc!!.latitude, longitude = loc.longitude,
                                    address = addressQuery.ifBlank { loc.address }, categoryId = selectedCategoryId,
                                    mediaFile = file, mediaContentType = if (file != null) mediaContentType else null
                                )
                            },
                            enabled = uiState !is CreateSpotUiState.Loading,
                            loading = uiState is CreateSpotUiState.Loading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(SpotsSpacing.lg))
            }
        }
    }
}

/** TopBar minimalista: mismo `onBack` de siempre, botón de volver circular en vez del ícono
 * suelto por defecto del CenterAlignedTopAppBar de Material. */
@Composable
private fun CreateSpotTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpotsBackground)
            .padding(horizontal = SpotsSpacing.lg, vertical = SpotsSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(SpotsSurface),
            colors = IconButtonDefaults.iconButtonColors(contentColor = SpotsTextPrimary)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Spacer(Modifier.width(SpotsSpacing.md))
        Text(
            "Nuevo Spot",
            style = MaterialTheme.typography.headlineSmall,
            color = SpotsTextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = SpotsTextPrimary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = SpotsSpacing.xs)
    )
}

/** Input del Design System: fondo blanco, borde gris, borde negro al enfocar (sección 7 del
 * brief). Envuelve OutlinedTextField para que todos los campos del formulario compartan estilo. */
@Composable
private fun SpotsField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = false,
    readOnly: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = SpotsTextSecondary.copy(alpha = 0.7f)) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        singleLine = singleLine,
        readOnly = readOnly,
        minLines = minLines,
        maxLines = maxLines,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(SpotsRadius.input),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SpotsBlack,
            unfocusedBorderColor = SpotsBorder,
            focusedLabelColor = SpotsBlack,
            unfocusedLabelColor = SpotsTextSecondary,
            cursorColor = SpotsBlack,
            focusedContainerColor = SpotsSurface,
            unfocusedContainerColor = SpotsSurface,
            focusedTextColor = SpotsTextPrimary,
            unfocusedTextColor = SpotsTextPrimary,
            focusedLeadingIconColor = SpotsBlack,
            unfocusedLeadingIconColor = SpotsTextSecondary,
            focusedTrailingIconColor = SpotsBlack,
            unfocusedTrailingIconColor = SpotsTextSecondary
        )
    )
}

/** Botón principal: negro sólido, texto blanco, escala al presionar (sección 6 del brief).
 * Copiado del diseño de Login para consistencia. */
@Composable
private fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "buttonScale"
    )

    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(SpotsRadius.button),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SpotsBlack,
            contentColor = SpotsTextOnBlack,
            disabledContainerColor = SpotsBorder,
            disabledContentColor = SpotsTextSecondary
        ),
        modifier = modifier.scale(scale)
    ) {
        AnimatedContent(targetState = loading, label = "buttonContent") { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = SpotsTextOnBlack,
                    strokeWidth = 2.dp
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

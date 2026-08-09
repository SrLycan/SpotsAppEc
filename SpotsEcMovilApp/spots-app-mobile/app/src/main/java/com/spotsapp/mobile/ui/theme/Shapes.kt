package com.spotsapp.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Sistema de esquinas centralizado (Fase 1, sección 5 del brief).
// Úsalo en vez de RoundedCornerShape(N.dp) suelto para mantener consistencia visual.
object SpotsRadius {
    val input = 12.dp
    val button = 12.dp
    val card = 16.dp
    val chip = 20.dp
    val bottomSheet = 24.dp
    val dialog = 20.dp
}

val SpotsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(SpotsRadius.input),
    medium = RoundedCornerShape(SpotsRadius.card),
    large = RoundedCornerShape(SpotsRadius.dialog),
    extraLarge = RoundedCornerShape(SpotsRadius.bottomSheet)
)

// Espaciado centralizado (sección 21 del brief): múltiplos de 4dp.
object SpotsSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}
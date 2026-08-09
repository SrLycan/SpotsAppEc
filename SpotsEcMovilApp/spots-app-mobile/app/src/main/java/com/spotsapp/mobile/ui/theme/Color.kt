package com.spotsapp.mobile.ui.theme

import androidx.compose.ui.graphics.Color

// =================================================================================================
// DESIGN SYSTEM — SpotsApp "Monochrome Premium" (Fase 1)
// Paleta única para toda la app: blanco + negro + grises. Fuente de verdad para Theme.kt y
// para todas las pantallas rediseñadas. No introducir colores fuertes fuera de aquí.
// =================================================================================================

// Fondos
val SpotsBackground = Color(0xFFF7F7F5)      // Fondo principal de pantallas
val SpotsSurface = Color(0xFFFFFFFF)         // Cards, sheets, superficies elevadas
val SpotsSurfaceSoft = Color(0xFFF0F0EE)     // Gris suave: chips no seleccionados, placeholders

// Negros
val SpotsBlack = Color(0xFF111111)           // Negro principal: texto, botones primarios
val SpotsBlackSecondary = Color(0xFF2A2A2A)  // Negro secundario: variantes / estados pressed

// Texto
val SpotsTextPrimary = Color(0xFF111111)
val SpotsTextSecondary = Color(0xFF707070)
val SpotsTextDisabled = Color(0xFFA0A0A0)
val SpotsTextOnBlack = Color(0xFFFFFFFF)

// Bordes
val SpotsBorder = Color(0xFFE5E5E5)

// Overlay (scrim de dialogs / bottom sheets)
val SpotsOverlay = Color(0xFF000000)

// Semántico — uso puntual (errores, confirmaciones), no decorativo
val SpotsError = Color(0xFFB3261E)
val SpotsSuccess = Color(0xFF2E7D32)

// ---------------------------------------------------------------------------------------------
// LEGACY — paleta "Premium Dark" (verde/morado/glow). Se mantiene SOLO porque ProfileScreen.kt
// todavía depende de estos nombres y esa pantalla se rediseña en FASE 5.
// NO USAR estos tokens en pantallas nuevas. Se eliminan al completar la Fase 5.
// ---------------------------------------------------------------------------------------------
val ExploreBlack = Color(0xFF0B0B0B)
val ExploreSurface = Color(0xFF151515)
val ExploreSurfaceElevated = Color(0xFF1E1E1E)
val ExploreGreen = Color(0xFF22C55E)
val ExploreGreenBright = Color(0xFF16F07A)
val ExplorePurple = Color(0xFF7C3AED)
val ExplorePurpleBright = Color(0xFFA855F7)
val ExploreTextPrimary = Color(0xFFFFFFFF)
val ExploreTextSecondary = Color(0xFFB3B3B3)
val ExploreGlassStroke = Color(0x33FFFFFF)
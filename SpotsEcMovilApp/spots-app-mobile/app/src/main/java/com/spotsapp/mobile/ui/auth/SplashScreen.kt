package com.spotsapp.mobile.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spotsapp.mobile.ui.theme.SpotsBlack
import com.spotsapp.mobile.ui.theme.SpotsTextOnBlack
import com.spotsapp.mobile.ui.theme.SpotsSpacing
import com.spotsapp.mobile.viewmodel.AuthViewModel
import com.spotsapp.mobile.viewmodel.SessionCheckState

/**
 * Pantalla inicial: intenta refrescar la sesión de Amplify/Cognito guardada en el
 * dispositivo. Si hay una sesión válida, salta el login (Paso 9.3: el JWT persistido
 * evita pedir usuario/contraseña en cada apertura de la app).
 *
 * Rediseño visual (Fase 3): fondo negro sólido + logo blanco, minimalista, sin
 * funcionalidad nueva. La lógica de sesión es exactamente la misma que antes.
 */
@Composable
fun SplashScreen(
    authViewModel: AuthViewModel,
    onSessionResolved: (hasSession: Boolean) -> Unit
) {
    val sessionState by authViewModel.sessionState.collectAsState()

    LaunchedEffect(Unit) {
        authViewModel.checkExistingSession()
    }

    LaunchedEffect(sessionState) {
        when (sessionState) {
            is SessionCheckState.HasSession -> onSessionResolved(true)
            is SessionCheckState.NoSession -> onSessionResolved(false)
            is SessionCheckState.Checking -> Unit
        }
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotsBlack),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(500)) + scaleIn(initialScale = 0.85f, animationSpec = tween(500, easing = FastOutSlowInEasing))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(SpotsTextOnBlack.copy(alpha = 0.05f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "SpotsApp",
                        tint = SpotsTextOnBlack,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(SpotsSpacing.lg))

                Text(
                    text = "SpotsApp",
                    color = SpotsTextOnBlack,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(48.dp))

                CircularProgressIndicator(
                    color = SpotsTextOnBlack,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
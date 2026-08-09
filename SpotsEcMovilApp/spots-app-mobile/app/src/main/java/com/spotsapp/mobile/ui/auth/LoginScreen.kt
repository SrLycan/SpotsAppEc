package com.spotsapp.mobile.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.spotsapp.mobile.ui.theme.SpotsBackground
import com.spotsapp.mobile.ui.theme.SpotsBlack
import com.spotsapp.mobile.ui.theme.SpotsBorder
import com.spotsapp.mobile.ui.theme.SpotsError
import com.spotsapp.mobile.ui.theme.SpotsRadius
import com.spotsapp.mobile.ui.theme.SpotsSpacing
import com.spotsapp.mobile.ui.theme.SpotsSurface
import com.spotsapp.mobile.ui.theme.SpotsSuccess
import com.spotsapp.mobile.ui.theme.SpotsTextOnBlack
import com.spotsapp.mobile.ui.theme.SpotsTextPrimary
import com.spotsapp.mobile.ui.theme.SpotsTextSecondary
import com.spotsapp.mobile.viewmodel.AuthViewModel
import com.spotsapp.mobile.viewmodel.LoginUiState
import com.spotsapp.mobile.viewmodel.SignUpUiState

// =================================================================================================
// LOGIN / REGISTRO — mismo lenguaje visual "Monochrome Premium" de la Fase 3, extendido con
// registro propio (punto 2 pedido): antes solo existía login, no había forma de crear una cuenta
// desde la app. Ahora es una sola pantalla con 3 modos: Login <-> Registro -> Confirmar código.
// =================================================================================================
private enum class AuthMode { LOGIN, REGISTER, CONFIRM }

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit = {}
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var confirmedUsername by remember { mutableStateOf<String?>(null) }

    val loginState by authViewModel.loginState.collectAsState()
    val signUpState by authViewModel.signUpState.collectAsState()

    LaunchedEffect(loginState) {
        if (loginState is LoginUiState.Success) {
            onLoginSuccess()
            authViewModel.resetLoginState()
        }
    }

    LaunchedEffect(signUpState) {
        when (val state = signUpState) {
            is SignUpUiState.AwaitingConfirmation -> {
                confirmedUsername = state.username
                mode = AuthMode.CONFIRM
            }
            is SignUpUiState.Confirmed -> {
                // Cuenta confirmada: la dejamos en modo Login con el usuario ya cargado,
                // solo falta que escriba la contraseña de nuevo (Cognito no la reenvía).
                mode = AuthMode.LOGIN
                username = confirmedUsername.orEmpty()
                password = ""
                authViewModel.resetSignUpState()
            }
            else -> Unit
        }
    }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotsBackground)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(SpotsSpacing.lg)
                .size(40.dp)
                .clip(CircleShape)
                .background(SpotsSurface)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = SpotsBlack)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(100.dp))

            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(600)) + scaleIn(initialScale = 0.8f, animationSpec = tween(600, easing = FastOutSlowInEasing))
            ) {
                LogoMark()
            }

            Spacer(Modifier.height(SpotsSpacing.xl))

            AnimatedContent(targetState = mode, label = "authHeader", transitionSpec = { fadeIn() togetherWith fadeOut() }) { currentMode ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when (currentMode) {
                            AuthMode.LOGIN -> "SpotsApp"
                            AuthMode.REGISTER -> "Crear cuenta"
                            AuthMode.CONFIRM -> "Revisa tu correo"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = SpotsTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(SpotsSpacing.xs))
                    Text(
                        text = when (currentMode) {
                            AuthMode.LOGIN -> "Descubre lugares increíbles"
                            AuthMode.REGISTER -> "Únete a la comunidad de SpotsApp"
                            AuthMode.CONFIRM -> "Te enviamos un código de 6 dígitos a $email"
                        },
                        color = SpotsTextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(56.dp))

            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(600, delayMillis = 300)) + slideInVertically(tween(600, delayMillis = 300)) { it / 2 }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SpotsSpacing.md)) {
                    when (mode) {
                        AuthMode.LOGIN -> {
                            SpotsTextField(
                                value = username, onValueChange = { username = it },
                                label = "Usuario", placeholder = "Tu nombre de usuario",
                                leadingIcon = Icons.Filled.Person, imeAction = ImeAction.Next,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SpotsTextField(
                                value = password, onValueChange = { password = it },
                                label = "Contraseña", placeholder = "Tu contraseña",
                                leadingIcon = Icons.Filled.Lock, isPassword = true,
                                keyboardType = KeyboardType.Password, imeAction = ImeAction.Done,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AuthMode.REGISTER -> {
                            SpotsTextField(
                                value = username, onValueChange = { username = it },
                                label = "Usuario", placeholder = "Elige un nombre de usuario",
                                leadingIcon = Icons.Filled.Person, imeAction = ImeAction.Next,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SpotsTextField(
                                value = email, onValueChange = { email = it },
                                label = "Correo", placeholder = "tu@correo.com",
                                leadingIcon = Icons.Filled.Email, keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next, modifier = Modifier.fillMaxWidth()
                            )
                            SpotsTextField(
                                value = password, onValueChange = { password = it },
                                label = "Contraseña", placeholder = "Mínimo 8 caracteres",
                                leadingIcon = Icons.Filled.Lock, isPassword = true,
                                keyboardType = KeyboardType.Password, imeAction = ImeAction.Done,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AuthMode.CONFIRM -> {
                            SpotsTextField(
                                value = code, onValueChange = { code = it },
                                label = "Código de verificación", placeholder = "123456",
                                leadingIcon = Icons.Filled.MarkEmailRead, keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done, modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = loginState is LoginUiState.Error || signUpState is SignUpUiState.Error,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = (loginState as? LoginUiState.Error)?.message
                        ?: (signUpState as? SignUpUiState.Error)?.message.orEmpty(),
                    color = SpotsError,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(top = SpotsSpacing.md)
                )
            }

            Spacer(Modifier.height(32.dp))

            val isLoading = loginState is LoginUiState.Loading || signUpState is SignUpUiState.Loading
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(600, delayMillis = 450)) + slideInVertically(tween(600, delayMillis = 450)) { it / 2 }
            ) {
                PrimaryButton(
                    text = when (mode) {
                        AuthMode.LOGIN -> "Ingresar"
                        AuthMode.REGISTER -> "Crear cuenta"
                        AuthMode.CONFIRM -> "Confirmar código"
                    },
                    onClick = {
                        when (mode) {
                            AuthMode.LOGIN -> authViewModel.login(username, password)
                            AuthMode.REGISTER -> authViewModel.signUp(username, password, email)
                            AuthMode.CONFIRM -> authViewModel.confirmSignUp(confirmedUsername.orEmpty(), code)
                        }
                    },
                    enabled = !isLoading,
                    loading = isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(SpotsSpacing.lg))

            when (mode) {
                AuthMode.LOGIN -> AuthModeSwitchLink(
                    prompt = "¿No tienes cuenta?", action = "Regístrate",
                    onClick = { mode = AuthMode.REGISTER; authViewModel.resetSignUpState() }
                )
                AuthMode.REGISTER -> AuthModeSwitchLink(
                    prompt = "¿Ya tienes cuenta?", action = "Inicia sesión",
                    onClick = { mode = AuthMode.LOGIN; authViewModel.resetSignUpState() }
                )
                AuthMode.CONFIRM -> AuthModeSwitchLink(
                    prompt = "¿No te llegó el código?", action = "Volver a registrarte",
                    onClick = { mode = AuthMode.REGISTER; authViewModel.resetSignUpState() }
                )
            }

            Spacer(Modifier.height(48.dp))
        }
    }
}

@Composable
private fun AuthModeSwitchLink(prompt: String, action: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(prompt, color = SpotsTextSecondary, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(SpotsSpacing.xs))
        Text(
            action,
            color = SpotsBlack,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.clickable(onClick = onClick)
        )
    }
}

@Composable
private fun LogoMark() {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(SpotsBlack),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = "SpotsApp",
            tint = SpotsTextOnBlack,
            modifier = Modifier.size(42.dp)
        )
    }
}

@Composable
private fun SpotsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        interactionSource = interactionSource,
        singleLine = true,
        shape = RoundedCornerShape(SpotsRadius.input),
        label = { Text(label) },
        placeholder = { Text(placeholder, color = SpotsTextSecondary.copy(alpha = 0.6f)) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Ocultar" else "Mostrar"
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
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
        contentPadding = PaddingValues(vertical = 18.dp),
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
                    Text(text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(SpotsSpacing.sm))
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

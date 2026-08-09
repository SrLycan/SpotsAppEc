package com.spotsapp.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotsapp.mobile.data.repository.AuthRepository
import com.spotsapp.mobile.data.repository.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class LoginUiState {
    data object Idle : LoginUiState()
    data object Loading : LoginUiState()
    data class Success(val username: String) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

sealed class SessionCheckState {
    data object Checking : SessionCheckState()
    data object HasSession : SessionCheckState()
    data object NoSession : SessionCheckState()
}

/** Registro (punto 2 pedido): dos pasos — crear cuenta, luego confirmar el código del email. */
sealed class SignUpUiState {
    data object Idle : SignUpUiState()
    data object Loading : SignUpUiState()
    data class AwaitingConfirmation(val username: String) : SignUpUiState()
    data object Confirmed : SignUpUiState()
    data class Error(val message: String) : SignUpUiState()
}

/**
 * ViewModel de login/registro (Fase 9) y del splash que decide si hay que refrescar sesión.
 * También es la fuente de verdad de "¿hay sesión?" / "¿es admin?" para el resto de la app
 * (Explore, Profile) — antes cada pantalla asumía sesión por su cuenta; ahora todas preguntan
 * acá, así el modo anónimo (punto 1 pedido) y el rol real de admin (punto 3) son consistentes
 * en toda la navegación sin tener que recalcularlos en cada pantalla.
 */
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _loginState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _signUpState = MutableStateFlow<SignUpUiState>(SignUpUiState.Idle)
    val signUpState: StateFlow<SignUpUiState> = _signUpState.asStateFlow()

    private val _sessionState = MutableStateFlow<SessionCheckState>(SessionCheckState.Checking)
    val sessionState: StateFlow<SessionCheckState> = _sessionState.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _loginState.value = LoginUiState.Error("Usuario y contraseña son obligatorios")
            return
        }

        _loginState.value = LoginUiState.Loading
        viewModelScope.launch {
            when (val result = authRepository.signIn(username.trim(), password)) {
                is AuthResult.Success -> {
                    _isAdmin.value = authRepository.isAdmin()
                    _sessionState.value = SessionCheckState.HasSession
                    _loginState.value = LoginUiState.Success(result.username)
                }
                is AuthResult.Error -> _loginState.value = LoginUiState.Error(result.message)
            }
        }
    }

    fun signUp(username: String, password: String, email: String) {
        if (username.isBlank() || password.isBlank() || email.isBlank()) {
            _signUpState.value = SignUpUiState.Error("Completa todos los campos")
            return
        }
        _signUpState.value = SignUpUiState.Loading
        viewModelScope.launch {
            when (val result = authRepository.signUp(username.trim(), password, email.trim())) {
                is AuthResult.Success -> _signUpState.value = SignUpUiState.AwaitingConfirmation(result.username)
                is AuthResult.Error -> _signUpState.value = SignUpUiState.Error(result.message)
            }
        }
    }

    fun confirmSignUp(username: String, code: String) {
        if (code.isBlank()) {
            _signUpState.value = SignUpUiState.Error("Ingresa el código que te llegó por correo")
            return
        }
        _signUpState.value = SignUpUiState.Loading
        viewModelScope.launch {
            when (val result = authRepository.confirmSignUp(username.trim(), code.trim())) {
                is AuthResult.Success -> _signUpState.value = SignUpUiState.Confirmed
                is AuthResult.Error -> _signUpState.value = SignUpUiState.Error(result.message)
            }
        }
    }

    fun resetSignUpState() {
        _signUpState.value = SignUpUiState.Idle
    }

    fun checkExistingSession() {
        viewModelScope.launch {
            _sessionState.value = SessionCheckState.Checking
            val hasSession = authRepository.refreshSessionIfNeeded()
            _isAdmin.value = if (hasSession) authRepository.isAdmin() else false
            _sessionState.value = if (hasSession) SessionCheckState.HasSession else SessionCheckState.NoSession
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
            _isAdmin.value = false
            _sessionState.value = SessionCheckState.NoSession
            _loginState.value = LoginUiState.Idle
        }
    }

    fun resetLoginState() {
        _loginState.value = LoginUiState.Idle
    }
}

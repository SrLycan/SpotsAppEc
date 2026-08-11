package com.spotsapp.mobile.data.repository

import com.amplifyframework.auth.AuthException
import com.amplifyframework.auth.AuthUserAttributeKey
import com.amplifyframework.auth.cognito.AWSCognitoAuthSession
import com.amplifyframework.auth.cognito.exceptions.invalidstate.SignedInException
import com.amplifyframework.auth.cognito.exceptions.service.AliasExistsException
import com.amplifyframework.auth.cognito.exceptions.service.CodeDeliveryFailureException
import com.amplifyframework.auth.cognito.exceptions.service.CodeExpiredException
import com.amplifyframework.auth.cognito.exceptions.service.CodeMismatchException
import com.amplifyframework.auth.cognito.exceptions.service.FailedAttemptsLimitExceededException
import com.amplifyframework.auth.cognito.exceptions.service.InvalidPasswordException
import com.amplifyframework.auth.cognito.exceptions.service.LimitExceededException
import com.amplifyframework.auth.cognito.exceptions.service.PasswordResetRequiredException
import com.amplifyframework.auth.cognito.exceptions.service.TooManyRequestsException
import com.amplifyframework.auth.cognito.exceptions.service.UserNotConfirmedException
import com.amplifyframework.auth.cognito.exceptions.service.UserNotFoundException
import com.amplifyframework.auth.cognito.exceptions.service.UsernameExistsException
import com.amplifyframework.auth.exceptions.InvalidStateException
import com.amplifyframework.auth.exceptions.NotAuthorizedException
import com.amplifyframework.auth.exceptions.ServiceException
import com.amplifyframework.auth.exceptions.SignedOutException
import com.amplifyframework.auth.options.AuthSignUpOptions
import com.amplifyframework.auth.result.step.AuthSignInStep
import com.amplifyframework.core.Amplify
import android.util.Log
import com.spotsapp.mobile.data.local.TokenManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Resultado de un intento de login. Modelado como sealed class (en vez de lanzar
 * excepciones hacia la UI) para que AuthViewModel pueda mapearlo directo a un
 * estado Loading/Success/Error sin try/catch en la capa de presentación.
 */
sealed class AuthResult {
    data class Success(val username: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/**
 * Envuelve las llamadas de Amplify.Auth (basadas en callbacks) como funciones suspend,
 * y sincroniza el resultado con TokenManager (Paso 9.3) para que el resto de la app
 * (AuthInterceptor incluido) no necesite conocer a Amplify directamente.
 */
class AuthRepository(private val tokenManager: TokenManager) {

    /**
     * Registro (punto 2 pedido): crea el usuario en Cognito y dispara el envío del código
     * de verificación al correo. Requiere que el App Client tenga habilitado el self-service
     * sign-up (Cognito console -> User pool -> Sign-up experience) — si no, Cognito devuelve
     * un error que se muestra tal cual via mapAuthError().
     */
    suspend fun signUp(username: String, password: String, email: String): AuthResult =
        suspendCancellableCoroutine { continuation ->
            val options = AuthSignUpOptions.builder()
                .userAttribute(AuthUserAttributeKey.email(), email)
                .build()
            Amplify.Auth.signUp(
                username,
                password,
                options,
                { continuation.resume(AuthResult.Success(username)) },
                { error -> continuation.resume(AuthResult.Error(mapAuthError(error))) }
            )
        }

    /** Segundo paso del registro: confirma el código de 6 dígitos que Cognito mandó por email. */
    suspend fun confirmSignUp(username: String, code: String): AuthResult =
        suspendCancellableCoroutine { continuation ->
            Amplify.Auth.confirmSignUp(
                username,
                code,
                { continuation.resume(AuthResult.Success(username)) },
                { error -> continuation.resume(AuthResult.Error(mapAuthError(error))) }
            )
        }

    suspend fun signIn(username: String, password: String): AuthResult {
        // Amplify persiste su propia sesión de Cognito en el dispositivo, aparte de
        // TokenManager. Si quedó una sesión residual de una prueba anterior (reinstalos,
        // cierres abruptos a medio login, etc.), Amplify.Auth.signIn() falla con
        // "There's already a signed in user" aunque TokenManager no tenga nada guardado.
        // Por eso, antes de cada intento, nos aseguramos de partir de un estado limpio.
        ensureSignedOut()

        return suspendCancellableCoroutine { continuation ->
            Amplify.Auth.signIn(
                username,
                password,
                { result ->
                    if (result.isSignedIn) {
                        // Login OK: ahora sí pedimos la sesión para sacar el access token real.
                        fetchAndPersistSession(
                            username = username,
                            onSuccess = { continuation.resume(AuthResult.Success(username)) },
                            onError = { message -> continuation.resume(AuthResult.Error(message)) }
                        )
                    } else {
                        // Cognito pide un paso adicional (MFA, NEW_PASSWORD_REQUIRED, etc.). La
                        // app no implementa esos flujos todavía — se avisa con un mensaje claro
                        // en español en vez del nombre crudo del paso del SDK.
                        continuation.resume(AuthResult.Error(mapSignInStep(result.nextStep.signInStep)))
                    }
                },
                { error -> continuation.resume(AuthResult.Error(mapAuthError(error))) }
            )
        }
    }

    /** Cierra cualquier sesión de Cognito que Amplify tenga guardada localmente, si la hay,
     *  para que signIn() nunca falle por "there's already a signed in user". Si el chequeo
     *  mismo falla, no bloqueamos el login — se deja que signIn() reporte su propio error. */
    private suspend fun ensureSignedOut() = suspendCancellableCoroutine<Unit> { continuation ->
        Amplify.Auth.fetchAuthSession(
            { session ->
                if (session.isSignedIn) {
                    Amplify.Auth.signOut { continuation.resume(Unit) }
                } else {
                    continuation.resume(Unit)
                }
            },
            { continuation.resume(Unit) }
        )
    }

    private fun fetchAndPersistSession(
        username: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        Amplify.Auth.fetchAuthSession(
            { session ->
                val cognitoSession = session as? AWSCognitoAuthSession
                val accessToken = cognitoSession
                    ?.userPoolTokensResult
                    ?.value
                    ?.accessToken

                if (accessToken != null) {
                    tokenManager.saveAccessToken(accessToken)
                    tokenManager.saveUsername(username)
                    onSuccess()
                } else {
                    onError("No se pudo obtener el access token de la sesión de Cognito")
                }
            },
            { error -> onError(mapAuthError(error)) }
        )
    }

    /** Refresca el access token guardado, usando la sesión persistida por Amplify. Se usa
     *  al abrir la app (splash) para saber si ya hay sesión válida sin pedir login de nuevo. */
    suspend fun refreshSessionIfNeeded(): Boolean = suspendCancellableCoroutine { continuation ->
        Amplify.Auth.fetchAuthSession(
            { session ->
                if (!session.isSignedIn) {
                    tokenManager.clear()
                    continuation.resume(false)
                    return@fetchAuthSession
                }
                val cognitoSession = session as? AWSCognitoAuthSession
                val accessToken = cognitoSession?.userPoolTokensResult?.value?.accessToken
                if (accessToken != null) {
                    tokenManager.saveAccessToken(accessToken)
                    continuation.resume(true)
                } else {
                    continuation.resume(false)
                }
            },
            {
                continuation.resume(false)
            }
        )
    }

    fun isAdmin(): Boolean = tokenManager.isAdmin()

    /** Traduce el paso adicional de Cognito (MFA, cambio de contraseña, etc.) a un mensaje claro. */
    private fun mapSignInStep(step: AuthSignInStep): String = when (step) {
        AuthSignInStep.CONFIRM_SIGN_IN_WITH_SMS_MFA_CODE ->
            "Se requiere verificación adicional: ingresa el código que te enviamos por SMS."
        AuthSignInStep.CONFIRM_SIGN_IN_WITH_TOTP_CODE,
        AuthSignInStep.CONTINUE_SIGN_IN_WITH_TOTP_SETUP ->
            "Se requiere verificación adicional: ingresa el código de tu aplicación de autenticación."
        AuthSignInStep.CONFIRM_SIGN_IN_WITH_CUSTOM_CHALLENGE ->
            "Se requiere verificación adicional: responde el desafío que se te solicitó."
        AuthSignInStep.CONFIRM_SIGN_IN_WITH_NEW_PASSWORD ->
            "Debes establecer una nueva contraseña para continuar."
        AuthSignInStep.RESET_PASSWORD ->
            "Debes restablecer tu contraseña antes de iniciar sesión."
        AuthSignInStep.CONFIRM_SIGN_UP ->
            "Debes confirmar tu registro antes de iniciar sesión."
        AuthSignInStep.CONTINUE_SIGN_IN_WITH_MFA_SELECTION ->
            "Se requiere verificación adicional: elige tu método de verificación."
        AuthSignInStep.DONE ->
            "La sesión se inició correctamente."
    }

    /**
     * Cierra la sesión SIN depender de la red:
     * 1) Primero se limpia el token local (TokenManager) para que la app quede sin sesión al
     *    instante. Antes el sign-out remoto de Cognito podía tardar (o su callback no llegar),
     *    la UI no cambiaba y parecía que el botón no respondía — obligando a tocar dos veces.
     * 2) Después se intenta el sign-out remoto de Cognito con un tope de tiempo; si Amplify
     *    no responde, la sesión igual ya quedó cerrada localmente.
     */
    suspend fun signOut() {
        tokenManager.clear()
        try {
            withTimeoutOrNull(SIGN_OUT_TIMEOUT_MS) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    Amplify.Auth.signOut { _ -> continuation.resume(Unit) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // El sign-out remoto falló o lanzó de forma síncrona: la sesión local ya quedó
            // cerrada arriba, así que el logout se considera completado igual.
        }
    }

    /**
     * Convierte las excepciones de Amplify/Cognito en mensajes claros y en español. Antes se
     * mostraba el mensaje crudo del SDK (p. ej. "failed since user is not authorized"), que no
     * le dice nada al usuario.
     *
     * Primero se evalúan los patrones de TEXTO del mensaje (con prioridad): el SDK a veces
     * entrega el error envuelto en un tipo genérico (InvalidState/Service) y solo el texto
     * revela la causa real — "not authorized" no debe mostrarse como "ya hay una sesión activa".
     * Después se resuelve por tipo, de lo más específico a lo más general.
     */
    private fun mapAuthError(error: AuthException): String {
        Log.w(TAG, "Error de autenticación: ${error.message}", error.cause)
        val text = listOfNotNull(error.message, error.cause?.message).joinToString(" ").lowercase()
        return when {
            // --- Patrones de texto (prioridad) ---
            text.contains("not authorized") || text.contains("incorrect username or password") ->
                "Usuario o contraseña incorrectos."
            text.contains("user not found") || text.contains("user does not exist") ->
                "El usuario no existe."
            text.contains("not confirmed") ->
                "Confirma tu correo antes de iniciar sesión."
            text.contains("username exists") || text.contains("user already exists") ->
                "Ese nombre de usuario ya está registrado."
            text.contains("code mismatch") || text.contains("invalid verification code") ->
                "El código de verificación es incorrecto."
            text.contains("code expired") || text.contains("expired code") ->
                "El código expiró. Solicita uno nuevo."
            text.contains("too many") || text.contains("attempts exceeded") || text.contains("limit exceeded") ->
                "Demasiados intentos. Espera un momento y vuelve a intentarlo."
            text.contains("password reset") ->
                "Debes restablecer tu contraseña antes de iniciar sesión."
            text.contains("network") || text.contains("connection") ||
                text.contains("timed out") || text.contains("timeout") ->
                "No se pudo conectar. Revisa tu conexión e inténtalo de nuevo."
            // --- Por tipo (de lo más específico a lo más general) ---
            error is UserNotFoundException ->
                "El usuario no existe. Revisa el nombre e inténtalo de nuevo."
            error is UserNotConfirmedException ->
                "Aún no confirmas tu correo. Revisa tu bandeja de entrada y confirma el código."
            error is UsernameExistsException ->
                "Ese nombre de usuario ya está registrado. Prueba con otro."
            error is AliasExistsException ->
                "Ese correo ya está registrado con otra cuenta."
            error is InvalidPasswordException ->
                "La contraseña no cumple los requisitos (mínimo 8 caracteres)."
            error is CodeMismatchException ->
                "El código de verificación es incorrecto. Revísalo e inténtalo de nuevo."
            error is CodeExpiredException ->
                "El código de verificación expiró. Solicita uno nuevo."
            error is CodeDeliveryFailureException ->
                "No se pudo enviar el código de verificación. Inténtalo de nuevo."
            error is TooManyRequestsException ||
                error is FailedAttemptsLimitExceededException ||
                error is LimitExceededException ->
                "Demasiados intentos. Espera un momento y vuelve a intentarlo."
            error is PasswordResetRequiredException ->
                "Debes restablecer tu contraseña antes de iniciar sesión."
            error is NotAuthorizedException ->
                "Usuario o contraseña incorrectos."
            error is SignedInException || error is InvalidStateException ->
                "Ya hay una sesión activa. Cierra sesión e inténtalo de nuevo."
            error is SignedOutException ->
                "La sesión ya estaba cerrada. Vuelve a iniciar sesión."
            error is ServiceException ->
                "El servicio de autenticación no está disponible. Inténtalo de nuevo."
            else -> "No se pudo completar la acción. Inténtalo de nuevo."
        }
    }

    private companion object {
        private const val TAG = "AuthRepository"
        private const val SIGN_OUT_TIMEOUT_MS = 5_000L
    }
}

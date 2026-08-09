package com.spotsapp.mobile.data.repository

/** Wrapper genérico de resultado de red, reutilizado por todos los repositories a partir de Fase 10. */
sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String) : ApiResult<Nothing>()
}

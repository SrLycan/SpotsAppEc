package com.spotsapp.mobile.data.remote.dto

/**
 * Espejo del JSON que produce org.springframework.data.domain.Page<T> (Jackson), usado por
 * GET /spots, GET /spots/me, etc. (ver SpotController, Fase 7). Solo se listan los campos que
 * el cliente móvil realmente usa — Gson ignora el resto de las claves del JSON sin problema.
 */
data class PageResponse<T>(
    val content: List<T>,
    val totalElements: Long,
    val totalPages: Int,
    val number: Int,
    val size: Int,
    val last: Boolean
)

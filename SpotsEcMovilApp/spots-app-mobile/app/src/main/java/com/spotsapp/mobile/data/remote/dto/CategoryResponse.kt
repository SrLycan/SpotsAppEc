package com.spotsapp.mobile.data.remote.dto

data class CategoryResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val createdAt: String
)

/** Punto pedido: crear categorías desde el panel de Admin (antes solo se podían leer). */
data class CategoryCreateRequest(
    val name: String,
    val description: String?
)

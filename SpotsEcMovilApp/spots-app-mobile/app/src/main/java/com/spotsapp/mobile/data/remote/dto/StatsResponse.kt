package com.spotsapp.mobile.data.remote.dto

data class StatsResponse(
    val username: String,
    val totalPoints: Int,
    val spotsReviewed: Int,
    val level: Int,
    val badge: String,
    // Rutas relativas hacia ProfileImageController (backend), ej. "/profile/dennys/avatar".
    // null si el usuario no ha subido avatar/banner todavía.
    val avatarUrl: String? = null,
    val bannerUrl: String? = null
)

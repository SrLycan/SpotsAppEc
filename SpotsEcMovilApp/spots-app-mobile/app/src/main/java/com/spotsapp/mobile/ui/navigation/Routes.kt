package com.spotsapp.mobile.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val EXPLORE = "explore"

    // Fase 10.2 — Detalle de spot
    const val SPOT_DETAIL = "spot_detail/{spotId}"
    fun spotDetail(spotId: Long) = "spot_detail/$spotId"

    // Fase 10.3 — Crear nuevo spot
    const val CREATE_SPOT = "create_spot"

    // Fase 10.4 — Perfil (mío o de otro usuario)
    const val PROFILE = "profile?username={username}"
    fun profile(username: String? = null) =
        if (username != null) "profile?username=$username" else "profile"

    // Fase 10.5 — Buscar y seguir usuarios
    const val SEARCH_USERS = "search_users"

    // Feed de actividad
    const val FEED = "feed"

    // Perfil — "Ver todos" los spots del usuario
    const val ALL_SPOTS = "all_spots/{username}"
    fun allSpots(username: String) = "all_spots/$username"

    // Perfil — lista de seguidores ("followers") o seguidos ("following") de la tarjeta social
    const val SOCIAL_LIST = "social_list?type={type}"
    fun socialList(type: String) = "social_list?type=$type"

    // Fase 10.7 — Panel de moderación (ADMIN)
    const val ADMIN = "admin"

    // Navegación bottom bar (agrupada bajo EXPLORE)
    const val HOME = "home"
}

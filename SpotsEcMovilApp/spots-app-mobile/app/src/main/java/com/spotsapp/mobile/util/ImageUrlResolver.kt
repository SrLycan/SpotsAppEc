package com.spotsapp.mobile.util

import com.spotsapp.mobile.data.remote.RetrofitClient

/**
 * El backend devuelve rutas relativas para avatar/banner ("/profile/{user}/avatar") en
 * [com.spotsapp.mobile.data.remote.dto.StatsResponse]. Coil necesita una URL completa, así que
 * se combinan con la base URL del cliente (la misma que ya usa Retrofit) — usada por el perfil
 * y el buscador de usuarios.
 */
fun resolveImageUrl(relativePath: String?): String? {
    if (relativePath.isNullOrBlank()) return null
    val base = RetrofitClient.retrofit.baseUrl().toString().trimEnd('/')
    return base + relativePath
}

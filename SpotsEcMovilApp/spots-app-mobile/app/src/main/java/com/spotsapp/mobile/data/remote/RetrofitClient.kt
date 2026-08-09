package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.BuildConfig
import com.spotsapp.mobile.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Paso 9.4 — Configurar Retrofit + AuthInterceptor + HttpLoggingInterceptor.
 *
 * BASE_URL viene de BuildConfig (definido por build type en app/build.gradle.kts):
 * en debug apunta a http://10.0.2.2:8080/ (el backend Dockerizado de la Fase 8,
 * visto desde el emulador), en release al dominio real detrás del ALB.
 *
 * Los ApiService de las Fases 10+ (SpotService, ReviewService, etc.) se crean con
 * `RetrofitClient.retrofit.create(XxxApiService::class.java)`.
 */
object RetrofitClient {

    private lateinit var tokenManager: TokenManager

    /** Se llama una vez desde MainActivity/Application con el contexto de la app. */
    fun init(tokenManager: TokenManager) {
        this.tokenManager = tokenManager
    }

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            // BODY en debug ayuda a depurar contra el backend local; en release solo headers,
            // para no filtrar tokens/payloads completos en logcat de producción.
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.BASIC
            }
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}

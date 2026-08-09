package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.data.remote.dto.StatsResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface StatsApiService {
    @GET("profile/{username}/stats")
    suspend fun getStats(@Path("username") username: String): StatsResponse
}

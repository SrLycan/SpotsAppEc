package com.spotsapp.mobile.data.remote

import com.spotsapp.mobile.data.remote.dto.FollowResponse
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface FollowApiService {
    @POST("follows/{username}")
    suspend fun follow(@Path("username") username: String)

    @DELETE("follows/{username}")
    suspend fun unfollow(@Path("username") username: String)

    @GET("follows/me/following")
    suspend fun getFollowing(): List<FollowResponse>

    @GET("follows/me/followers")
    suspend fun getFollowers(): List<FollowResponse>
}

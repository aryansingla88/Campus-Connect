package com.example.campusconnect.feature.appupdate.data.remote

import com.example.campusconnect.core.network.ApiResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AppUpdateApi {
    @GET("app/version")
    suspend fun getVersion(
        @Query("channel") channel: String = "BETA"
    ): Response<ApiResponse<AppVersionResponse>>
}

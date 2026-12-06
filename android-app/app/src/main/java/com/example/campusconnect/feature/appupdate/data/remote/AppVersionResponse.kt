package com.example.campusconnect.feature.appupdate.data.remote

import com.google.gson.annotations.SerializedName

data class AppVersionResponse(
    @SerializedName("channel") val channel: String,
    @SerializedName("latestVersionCode") val latestVersionCode: Int,
    @SerializedName("latestVersionName") val latestVersionName: String,
    @SerializedName("minimumSupportedVersionCode") val minimumSupportedVersionCode: Int,
    @SerializedName("downloadUrl") val downloadUrl: String?,
    @SerializedName("releaseNotes") val releaseNotes: String?,
    @SerializedName("updatedAt") val updatedAt: String?
)

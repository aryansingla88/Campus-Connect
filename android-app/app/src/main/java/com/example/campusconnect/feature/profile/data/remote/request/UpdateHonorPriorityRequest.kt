
package com.example.campusconnect.feature.profile.data.remote.request

import com.google.gson.annotations.SerializedName

data class UpdateHonorPriorityRequest(
    @SerializedName("honorId")
    val honorId: Int,

    @SerializedName("priority")
    val priority: Int
)

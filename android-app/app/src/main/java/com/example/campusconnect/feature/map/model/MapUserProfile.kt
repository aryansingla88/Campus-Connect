package com.example.campusconnect.feature.map.model

import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.profile.model.ProfileHonor

data class MapUserProfile(
    val id: Int,
    val fullName: String,
    val course: String,
    val batch: String,
    val description: String,
    val badges: List<ProfileHonor>,
    val medals: List<ProfileHonor>,
    val mutualFriendsCount: Int,
    val avatarUrl: String? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.NOT_CONNECTED
)

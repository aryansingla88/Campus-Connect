package com.example.campusconnect.feature.profile.model

enum class HonorType {
    BADGE,
    GOLD,
    SILVER,
    BRONZE
}

data class ProfileHonor(
    val honorId: Int,
    val type: HonorType,
    val title: String,
    val subtitle: String?,
    val iconUrl: String?,
    val priority: Int
)

data class ProfileHonors(
    val honorRank: Int,
    val badges: List<ProfileHonor>,
    val medals: List<ProfileHonor>
)

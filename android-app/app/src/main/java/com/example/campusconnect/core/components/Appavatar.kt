
package com.example.campusconnect.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.campusconnect.core.network.ApiConfig
import com.example.campusconnect.core.utils.toInitials

object ApiUrlResolver {

    fun resolve(path: String?): String? {
        if (path.isNullOrBlank()) return null

        if (path.startsWith("http://") || path.startsWith("https://")) {
            return path
        }

        return ApiConfig.BASE_URL.trimEnd('/') +
                "/" +
                path.trimStart('/')
    }
}

enum class AvatarShape {
    CIRCLE,
    ROUNDED
}

enum class AvatarHonorType {
    BADGE,
    GOLD,
    SILVER,
    BRONZE
}

@Composable
fun AppAvatar(
    entityId: Int?,
    displayName: String,
    imageUrl: String? = null,
    size: Dp = 40.dp,
    shape: AvatarShape = AvatarShape.CIRCLE,
    showBorder: Boolean = false,
    borderWidth: Dp = 2.dp,
    fontSize: TextUnit = (size.value * 0.35f).sp,
    imageModel: Any? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    honorType: AvatarHonorType? = null,
) {
    val colors = avatarColorsFor(entityId ?: displayName.hashCode())
    val initials = displayName.toInitials().ifBlank { "?" }

    val clipShape: Shape = when (shape) {
        AvatarShape.CIRCLE -> CircleShape
        AvatarShape.ROUNDED -> RoundedCornerShape((size.value * 0.25f).dp)
    }

    val avatarModifier = modifier
        .size(size)
        .clip(clipShape)
        .then(
            if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
        .then(
            if (showBorder) {
                Modifier.border(borderWidth, colors.foreground, clipShape)
            } else {
                Modifier
            }
        )

    val resolvedImageUrl = remember(imageUrl) {
        ApiUrlResolver.resolve(imageUrl)
    }

    // CENTRALIZED HONOR RENDERING
    if (honorType != null) {

        when (honorType) {

            // BADGE
            AvatarHonorType.BADGE -> {

                if (resolvedImageUrl.isNullOrBlank()) {

                    Box(
                        modifier = avatarModifier
                            .background(Color(0xFFFFB74D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = BadgeVector,
                            contentDescription = displayName,
                            tint = Color.Unspecified,
                            modifier = Modifier.fillMaxSize(0.72f)
                        )
                    }

                } else {

                    SubcomposeAsyncImage(
                        model = resolvedImageUrl,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = avatarModifier,
                        loading = {
                            BadgeFallback()
                        },
                        error = {
                            BadgeFallback()
                        },
                        success = {
                            SubcomposeAsyncImageContent()
                        }
                    )
                }
            }

            // MEDALS
            AvatarHonorType.GOLD,
            AvatarHonorType.SILVER,
            AvatarHonorType.BRONZE -> {

                val emoji = when (honorType) {
                    AvatarHonorType.GOLD -> "🥇"
                    AvatarHonorType.SILVER -> "🥈"
                    AvatarHonorType.BRONZE -> "🥉"
                    else -> ""
                }

                Box(
                    modifier = avatarModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emoji,
                        fontSize = (size.value * 0.9f).sp,
                        lineHeight = (size.value * 1.1f).sp
                    )
                }
            }
        }

        return
    }

    // NORMAL AVATAR RENDERING
    val requestModel = imageModel ?: resolvedImageUrl

    if (requestModel != null) {

        SubcomposeAsyncImage(
            model = requestModel,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = avatarModifier,
            loading = {
                AvatarFallback(
                    initials = initials,
                    colors = colors,
                    fontSize = fontSize
                )
            },
            error = {
                AvatarFallback(
                    initials = initials,
                    colors = colors,
                    fontSize = fontSize
                )
            },
            success = {
                SubcomposeAsyncImageContent()
            }
        )

    } else {

        Box(
            modifier = avatarModifier
                .background(colors.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = colors.foreground
            )
        }
    }
}

@Composable
private fun AvatarFallback(
    initials: String,
    colors: AvatarColors,
    fontSize: TextUnit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = colors.foreground
        )
    }
}

// BADGE IMAGE FALLBACK
@Composable
private fun BadgeFallback() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(Color(0xFFFFB74D)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = BadgeVector,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.72f),
            tint = Color.Unspecified
        )
    }
}

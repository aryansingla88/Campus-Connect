package com.example.campusconnect.feature.profile.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource

@Composable
private fun SkeletonBlock(
    modifier: Modifier = Modifier,
    circle: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "profile_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "profile_skeleton_pulse"
    )
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .clip(if (circle) CircleShape else RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    )
}

@Composable
fun ProfileSkeleton(
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    showBody: Boolean = true
) {
    Column(
        modifier = modifier.then(
            if (showBody) Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            else Modifier.fillMaxWidth()
        ).padding(horizontal = if (showBody) 12.dp else 0.dp, vertical = if (showBody) 8.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showHeader) {
        // ProfileHeader proportions with the app's static campus banner.
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                .background(Color.White),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().height(115.dp)) {
                Image(
                    painter = painterResource(com.example.campusconnect.R.drawable.bg_campus_header),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                SkeletonBlock(
                    Modifier.align(Alignment.BottomCenter)
                        .offset(y = 25.dp)
                        .size(90.dp)
                        .border(2.dp, Color(0xFF07558A), CircleShape),
                    circle = true
                )
            }
            Spacer(Modifier.height(25.dp))
            SkeletonBlock(Modifier.width(160.dp).height(26.dp))
            Spacer(Modifier.height(5.dp))
            SkeletonBlock(Modifier.width(105.dp).height(17.dp))
            Spacer(Modifier.height(7.dp))
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 42.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SkeletonBlock(Modifier.fillMaxWidth().height(13.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.68f).height(13.dp))
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkeletonBlock(Modifier.width(43.dp).height(10.dp))
                Spacer(Modifier.width(7.dp))
                repeat(3) { index ->
                    if (index > 0) Spacer(Modifier.width(4.dp))
                    SkeletonBlock(Modifier.size(18.dp), circle = true)
                }
                Spacer(Modifier.width(12.dp))
                SkeletonBlock(Modifier.width(42.dp).height(10.dp))
                Spacer(Modifier.width(7.dp))
                repeat(2) { index ->
                    if (index > 0) Spacer(Modifier.width(4.dp))
                    SkeletonBlock(Modifier.size(18.dp), circle = true)
                }
            }
            // The avatar is offset 25dp beyond the banner's measured bounds.
            Spacer(Modifier.height(25.dp))
            Spacer(Modifier.height(12.dp))
        }
        }

        if (showBody) {
        // Basic Information card, shaped like the existing InfoRow layout.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(top = 18.dp, bottom = 8.dp)) {
                Text(
                    text = "Basic Information",
                    fontSize = 18.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.padding(start = 16.dp, bottom = 4.dp)
                )
                repeat(5) { index ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SkeletonBlock(Modifier.size(32.dp), circle = true)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            SkeletonBlock(Modifier.width(if (index % 2 == 0) 82.dp else 58.dp).height(10.dp))
                            SkeletonBlock(Modifier.width(if (index % 2 == 0) 150.dp else 112.dp).height(15.dp))
                        }
                    }
                    if (index < 4) {
                        SkeletonBlock(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp))
                    }
                }
            }
        }
        }
    }
}

@Composable
fun ProfileStatsSkeleton(modifier: Modifier = Modifier) {
    Column(modifier) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                val stats = listOf(
                    Icons.Outlined.People to 76.dp,
                    Icons.Outlined.EmojiEvents to 36.dp,
                    Icons.Outlined.Shield to 34.dp,
                    Icons.Outlined.Star to 48.dp
                )
                stats.forEachIndexed { index, (icon, labelWidth) ->
                    Column(
                        Modifier.weight(1f).padding(vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            modifier = Modifier.size(22.dp)
                        )
                        SkeletonBlock(Modifier.width(26.dp).height(22.dp))
                        SkeletonBlock(Modifier.width(labelWidth).height(11.dp))
                    }
                    if (index < stats.lastIndex) {
                        Box(Modifier.width(1.dp).fillMaxHeight().background(DividerColor))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun ProfileLoadError(
    message: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = message ?: "Couldn't load profile data.",
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = onRetry) { Text("Retry") }
        }
    }
}

package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.campusconnect.core.ui.theme.*
import com.example.campusconnect.feature.posts.models.PostTag

@Composable
fun TopicChip(
    tag: PostTag,
    postCount: Long?,
    isCountLoading: Boolean = false,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    TopicChipContent(
        name = tag.name,
        postCount = postCount,
        showCount = true,
        isCountLoading = isCountLoading,
        isSelected = isSelected,
        onClick = onClick
    )
}

@Composable
fun TopicChip(
    name: String,
    postCount: Long?,
    isCountLoading: Boolean = false,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    TopicChipContent(name, postCount, showCount = true, isCountLoading, isSelected, onClick)
}

/** Name-only chip used for the leading "General" (all topics) entry. */
@Composable
fun AllTopicsChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    TopicChipContent(
        name = label,
        postCount = null,
        showCount = false,
        isCountLoading = false,
        isSelected = isSelected,
        onClick = onClick
    )
}

@Composable
private fun TopicChipContent(
    name: String,
    postCount: Long?,
    showCount: Boolean,
    isCountLoading: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            // Soft shadow on unselected chips, like the reference.
            .shadow(if (isSelected) 0.dp else 3.dp, shape, clip = false)
            .background(color = if (isSelected) FeedAccentOrange else Color.White, shape = shape)
            .clickable { onClick() }
            .padding(
                start = 16.dp,
                end = if (showCount) 6.dp else 16.dp,
                top = if (showCount) 7.dp else 10.dp,
                bottom = if (showCount) 7.dp else 10.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            color = if (isSelected) Color.White else Color.Black,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )

        if (showCount) {
            // Count sits in a small peach badge, as in the reference.
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                    .background(
                        color = if (isSelected) Color.White.copy(alpha = 0.25f) else OrangeLight,
                        shape = CircleShape
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isCountLoading) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(12.dp)
                            .background(
                                color = if (isSelected) Color.White.copy(alpha = 0.48f) else OrangePrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                } else {
                    Text(
                        text = postCount?.toString() ?: "…",
                        color = if (isSelected) Color.White else FeedAccentOrange,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp

import com.example.campusconnect.core.ui.theme.*

data class TopicFilterOption(val id: Int, val name: String, val postCount: Long?)

@Composable
fun FeedTopicFilterRow(
    options: List<TopicFilterOption>,
    isLoading: Boolean,
    selectedTopic: Int?,
    trendingSelected: Boolean,
    onTrendingSelected: () -> Unit,
    onTopicSelected: (Int?) -> Unit,
    allTopicsLabel: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Pinned Trending chip - first
        // Pinned Trending chip - first
        Box(
            modifier = Modifier
                .offset(x = 8.dp)
                .size(36.dp)
                .zIndex(1f)
                .background(color = if (trendingSelected) FeedAccentOrange else OrangeLight, shape = CircleShape)
                .clickable(onClick = onTrendingSelected),
            contentAlignment = Alignment.Center
        ) {
            Text("🔥")
        }

        // Pinned General chip - second
        AllTopicsChip(label = allTopicsLabel, isSelected = selectedTopic == null && !trendingSelected,
            onClick = { onTopicSelected(null) })

        // Remaining tags scroll independently
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 16.dp)
        ) {
            if (isLoading && options.isEmpty()) {
                items(listOf(96.dp, 128.dp, 104.dp, 120.dp, 88.dp)) { chipWidth ->
                    TopicChipGhost(width = chipWidth)
                }
            } else {
                items(options, key = { it.id }) { option ->
                    TopicChip(
                        name = option.name,
                        postCount = option.postCount,
                        isCountLoading = false,
                        isSelected = selectedTopic == option.id,
                        onClick = { onTopicSelected(option.id) }
                    )
                }
            }
        }
    }

}

package com.example.campusconnect.feature.posts.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.campusconnect.core.ui.theme.HintColor
import com.example.campusconnect.core.ui.theme.OrangeBg
import com.example.campusconnect.feature.posts.utils.highlightPostSearchMatches
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

@Composable
internal fun EventInfoCell(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    marqueeEnabled: Boolean,
    searchHighlightQuery: String = ""
) {
    Column(
        modifier = modifier
            .background(OrangeBg, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Text(
                text = label,
                modifier = Modifier.padding(start = 5.dp).weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = HintColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
        Spacer(Modifier.height(4.dp))
        EventInfoMarqueeValue(
            value = value,
            enabled = marqueeEnabled,
            searchHighlightQuery = searchHighlightQuery
        )
    }
}

@Composable
private fun EventInfoMarqueeValue(
    value: String,
    enabled: Boolean,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    searchHighlightQuery: String
) {
    val scrollState = remember(value) { ScrollState(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    LaunchedEffect(enabled, value, scrollState) {
        if (!enabled) {
            scrollState.scrollTo(0)
            return@LaunchedEffect
        }

        val maxScroll = snapshotFlow { scrollState.maxValue }
            .first { it in 1 until Int.MAX_VALUE }
        val durationMillis = with(density) {
            ((maxScroll.toDp().value / 32f) * 1_000f).roundToInt().coerceAtLeast(1)
        }

        scrollState.scrollTo(0)
        while (true) {
            scrollState.animateScrollTo(
                value = scrollState.maxValue,
                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
            )
            delay(900)
            scrollState.scrollTo(0)
            delay(900)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .horizontalScroll(scrollState, enabled = false)
    ) {
        Text(
            text = highlightPostSearchMatches(value, searchHighlightQuery),
            style = style,
            color = Color.Black,
            maxLines = 1,
            softWrap = false
        )
    }
}

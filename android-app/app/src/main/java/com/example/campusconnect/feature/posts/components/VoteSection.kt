package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.core.ui.theme.OrangeLight
import com.example.campusconnect.core.ui.theme.OrangePrimary
import com.example.campusconnect.feature.posts.models.VoteType

/** Idle (unselected) arrow / count colour on the white pills. */
private val VoteIdleColor = Color(0xFF535353)

@Composable
fun VoteSection(
    upvotes: Int,
    downvotes: Int,
    userVote: VoteType?,
    onUpvoteClick: () -> Unit,
    onDownvoteClick: () -> Unit,
    enabled: Boolean = true
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VoteButton(
            count = upvotes,
            isUpvote = true,
            contentDescription = "Upvote",
            selected = userVote == VoteType.UPVOTE,
            enabled = enabled,
            onClick = onUpvoteClick
        )
        VoteButton(
            count = downvotes,
            isUpvote = false,
            contentDescription = "Downvote",
            selected = userVote == VoteType.DOWNVOTE,
            enabled = enabled,
            onClick = onDownvoteClick
        )
    }
}

@Composable
fun ActionRowSeparator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFE9EAEC))
    )
}

@Composable
fun CommentCountButton(commentCount: Int) {
    val shape = RoundedCornerShape(50)
    val contentColor = if (commentCount > 0) OrangePrimary else VoteIdleColor
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$commentCount comments"
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 56.dp)
                .height(34.dp)
                .shadow(3.dp, shape, clip = false)
                .clip(shape)
                .background(Color.White)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = commentCount.toString(),
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VoteButton(
    count: Int,
    isUpvote: Boolean,
    contentDescription: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val active = enabled && selected
    val activeColor = if (active) OrangePrimary else VoteIdleColor

    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 56.dp)
                .height(34.dp)
                .shadow(if (active) 0.dp else 3.dp, shape, clip = false)
                .clip(shape)
                .background(if (active) OrangeLight else Color.White)
                .then(if (active) Modifier.border(1.dp, OrangePrimary, shape) else Modifier)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(19.dp)
                    .semantics { this.contentDescription = contentDescription }
            ) {
                val width = size.width
                val height = size.height
                fun point(x: Float, y: Float) = Offset(
                    x = width * x / 24f,
                    y = height * (if (isUpvote) y else 24f - y) / 24f
                )
                val arrow = Path()
                with(arrow) {
                    var currentX = 12f
                    var currentY = 1.5f
                    fun line(x: Float, y: Float) {
                        point(x, y).let { arrow.lineTo(it.x, it.y) }
                        currentX = x
                        currentY = y
                    }
                    fun curve(controlX: Float, controlY: Float, x: Float, y: Float) {
                        val firstControl = point(
                            currentX + (controlX - currentX) * (2f / 3f),
                            currentY + (controlY - currentY) * (2f / 3f)
                        )
                        val secondControl = point(
                            x + (controlX - x) * (2f / 3f),
                            y + (controlY - y) * (2f / 3f)
                        )
                        val end = point(x, y)
                        arrow.cubicTo(
                            firstControl.x, firstControl.y,
                            secondControl.x, secondControl.y,
                            end.x, end.y
                        )
                        currentX = x
                        currentY = y
                    }

                    point(12f, 1.5f).let { arrow.moveTo(it.x, it.y) }
                    curve(11f, 1.5f, 10.5f, 2f)
                    line(2.5f, 10.3f)
                    curve(1.5f, 11.4f, 2.7f, 12.5f)
                    line(7.3f, 12.5f)
                    line(7.3f, 21f)
                    curve(6.8f, 22f, 7.8f, 22f)
                    line(16.2f, 22f)
                    curve(17.2f, 22f, 16.7f, 21f)
                    line(16.7f, 12.5f)
                    line(21.3f, 12.5f)
                    curve(22.5f, 11.4f, 21.3f, 10.3f)
                    line(13.5f, 2f)
                    curve(13f, 1.5f, 12f, 1.5f)
                    arrow.close()
                }
                drawPath(path = arrow, color = activeColor)
            }
            Text(
                text = count.toString(),
                color = activeColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


package com.example.campusconnect.feature.posts.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.core.ui.theme.*
import com.example.campusconnect.feature.posts.models.Post
import com.example.campusconnect.feature.posts.utils.resolvePostImageUrl
import com.example.campusconnect.feature.posts.utils.formatPostTimestamp
import com.example.campusconnect.feature.posts.utils.highlightPostSearchMatches

@Composable
fun PostCard(
    post: Post,
    commentCount: Int,
    isVoting: Boolean = false,
    onClick: () -> Unit,
    onUpvoteClick: () -> Unit,
    onDownvoteClick: () -> Unit,
    onDeleteClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onAuthorClick: (Int) -> Unit = {},
    searchHighlightQuery: String = ""
) {
    var showMenu by remember(post.id) { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 3.dp,
            pressedElevation = 5.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(
                start = 14.dp,
                top = 12.dp,
                end = 14.dp,
                bottom = 4.dp
            )
        ) {

            /*
            ---------------- HEADER ----------------
            */

            val topicName = post.tags.firstOrNull()?.name?.takeIf(String::isNotBlank)

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    // Updated avatar: uses shared AppAvatar component
                    val authorDisplayName = post.authorDisplayName
                        ?.takeIf(String::isNotBlank)
                        ?: post.username

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .border(1.5.dp, OrangePrimary, CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .clickable(enabled = post.authorId != null) {
                                post.authorId?.let(onAuthorClick)
                            }
                    ) {
                        AppAvatar(
                            entityId = post.authorId,
                            displayName = authorDisplayName,
                            imageUrl = post.authorAvatarUrl,
                            size = 40.dp
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp, end = 4.dp)
                    ) {
                        Text(
                            text = highlightPostSearchMatches(post.username, searchHighlightQuery),
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = LabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = formatPostTimestamp(post.createdAt),
                            modifier = Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = HintColor,
                            maxLines = 1
                        )

                        if (post.isEdited) {
                            Text(
                                text = "Edited",
                                style = MaterialTheme.typography.labelSmall,
                                color = HintColor
                            )
                        }
                    }

                    if (topicName != null) {
                        Surface(
                            color = OrangeLight,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                text = topicName,
                                modifier = Modifier
                                    .widthIn(max = 120.dp)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                color = OrangePrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Kebab is always visible; only the author can open Edit/Delete,
                    // for everyone else it opens the post.
                    if (post.canDelete) {
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    Icons.Outlined.MoreVert,
                                    contentDescription = "Post options",
                                    tint = Color.Black
                                )
                            }

                            if (showMenu) {
                                PostActionsMenu(
                                    expanded = showMenu,
                                    onDismiss = { showMenu = false },
                                    onEdit = onEditClick,
                                    onDelete = onDeleteClick
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            /*
            ---------------- TITLE ----------------
            */

            Text(
                text = highlightPostSearchMatches(post.title, searchHighlightQuery),
                style = MaterialTheme.typography.titleMedium,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = LabelColor
            )

            /*
            ---------------- IMAGE ----------------
            */

            val resolvedImageUrl = resolvePostImageUrl(post.imageUrl)

            if (resolvedImageUrl != null) {
                Log.d("POST_IMAGE", "Image URL = ${post.imageUrl}")

                Spacer(modifier = Modifier.height(10.dp))

                AsyncImage(
                    model = resolvedImageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            /*
            ---------------- BODY ----------------
            */

            Text(
                text = highlightPostSearchMatches(post.body, searchHighlightQuery),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 16.sp,
                color = LabelColor.copy(alpha = 0.85f),
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(4.dp))
            ActionRowSeparator()
            Spacer(modifier = Modifier.height(4.dp))

            /*
            ---------------- ACTION ROW ----------------
            */

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                VoteSection(
                    upvotes = post.upvotes,
                    downvotes = post.downvotes,
                    userVote = post.userVote,
                    enabled = !isVoting,
                    onUpvoteClick = onUpvoteClick,
                    onDownvoteClick = onDownvoteClick
                )

                CommentCountButton(commentCount)
            }
        }
    }
}

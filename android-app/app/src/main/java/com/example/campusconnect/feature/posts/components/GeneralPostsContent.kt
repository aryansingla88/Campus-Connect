package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campusconnect.core.ui.theme.ErrorRed
import com.example.campusconnect.core.ui.theme.HintColor
import com.example.campusconnect.feature.posts.models.Post

@Composable
fun GeneralPostsContent(
    posts: List<Post>, searchResults: List<Post>,
    isLoading: Boolean, error: String?, isSearching: Boolean, searchError: String?,
    searchVisible: Boolean, searchQuery: String, selectedTopicId: Int?, isTrending: Boolean,
    listState: LazyListState, profileUserId: Int?, voteError: String?,
    votingPostIds: Set<Int>,
    onPostClick: (Post) -> Unit, onUpvote: (Post) -> Unit,
    onDownvote: (Post) -> Unit, onEdit: (Post) -> Unit, onDelete: (Post) -> Unit,
    onAuthorClick: (Int) -> Unit
) {
    val sourcePosts = if (searchVisible) searchResults else posts
    val filteredPosts = sourcePosts.filter { selectedTopicId == null || it.tags.any { tag -> tag.id == selectedTopicId } }
        .let { if (isTrending) it.rankTrending(Post::upvotes, Post::downvotes, Post::commentCount) else it }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), state = listState,
        verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp)
    ) {
        voteError?.let { message -> item(key = "vote-error") { Text(message, color = ErrorRed) } }
        if (searchVisible) {
            item(key = "search-result-summary") {
                val query = searchQuery.trim()
                when {
                    query.length < 2 -> Text("Enter at least 2 characters to search.", color = HintColor)
                    isSearching -> Text("Searching…", color = HintColor)
                    searchError != null -> Text(searchError, color = ErrorRed)
                    else -> Text("${filteredPosts.size} ${if (filteredPosts.size == 1) "result" else "results"} for “$query”", color = HintColor)
                }
            }
            if (searchQuery.trim().length >= 2 && !isSearching && searchError == null && searchResults.isEmpty()) {
                item(key = "search-no-results") { Text("No matching posts found.", color = HintColor) }
            }
            if (searchQuery.trim().length >= 2 && !isSearching && searchError == null && filteredPosts.isEmpty() && searchResults.isNotEmpty()) {
                item(key = "search-filter-empty") { Text("No posts match this filter.", color = HintColor) }
            }
            items(filteredPosts, key = { "search-post-${it.id}" }) { post ->
                PostCard(post = post, commentCount = post.commentCount, isVoting = post.id in votingPostIds, searchHighlightQuery = searchQuery,
                    onClick = { onPostClick(post) }, onUpvoteClick = { onUpvote(post) }, onDownvoteClick = { onDownvote(post) },
                    onDeleteClick = { onDelete(post) }, onEditClick = { onEdit(post) }, onAuthorClick = onAuthorClick)
            }
        } else if (isLoading && posts.isEmpty()) {
            items(3, key = { "post-ghost-$it" }) { index -> PostCardGhost(showImage = index != 0) }
        } else if (error != null && posts.isEmpty()) {
            item { Text(error, color = ErrorRed) }
        } else if (filteredPosts.isEmpty()) {
            item { Text(if (selectedTopicId == null) if (profileUserId == null) "No posts yet." else "No posts for this user." else "No posts for this topic.", color = HintColor) }
        } else {
            items(filteredPosts) { post ->
                PostCard(post = post, commentCount = post.commentCount, isVoting = post.id in votingPostIds, onClick = { onPostClick(post) },
                    onUpvoteClick = { onUpvote(post) }, onDownvoteClick = { onDownvote(post) },
                    onDeleteClick = { onDelete(post) }, onEditClick = { onEdit(post) }, onAuthorClick = onAuthorClick)
            }
        }
    }
}

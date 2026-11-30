package com.example.campusconnect.feature.posts.data.repo


import android.net.Uri

import com.example.campusconnect.feature.posts.models.Comment
import com.example.campusconnect.feature.posts.models.CommentDeleteResponse
import com.example.campusconnect.feature.posts.models.Post
import com.example.campusconnect.feature.posts.models.PostTag
import com.example.campusconnect.feature.posts.models.PostTagCount
import com.example.campusconnect.feature.posts.models.PostEvent
import com.example.campusconnect.feature.posts.models.PostEventCategory
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope

interface PostsRepository {

    // Feed -------------------------------------------------------------

    suspend fun getPosts(query: String? = null): Result<List<Post>>

    suspend fun getCustomPosts(query: String? = null): Result<List<Post>>

    suspend fun getTags(): Result<List<PostTag>>

    suspend fun getGeneralTagCounts(): Result<List<PostTagCount>>


    suspend fun getEventsAvailableForPost(): Result<List<PostEvent>>

    suspend fun getEventCategories(): Result<List<PostEventCategory>>

    suspend fun getEventPosts(query: String? = null): Result<List<PostEvent>>

    suspend fun getPost(
        postId: Int
    ): Result<Post>


    // Posts -------------------------------------------------------------

    suspend fun createPost(
        title: String,
        body: String,
        tags: List<PostTag>,
        image: Uri?,
        eventId: Int? = null,
        eventCategoryId: Int? = null,
        visibilityConfiguration: VisibilityApiConfiguration = VisibilityApiConfiguration(VisibilityScope.PUBLIC)
    ): Result<Post>

    suspend fun updatePost(

        postId: Int,

        body : String,

        tags: List<PostTag>,

        image: Uri?,

        eventCategoryId: Int? = null,

        removeImage: Boolean = false
    ): Result<Post>

    suspend fun deletePost(
        postId: Int
    ): Result<Unit>

    // In kotlin suspend functions Result<Unit> is the generic return type,
    //that returns a successful execution with no return type
    // or a failure containing a throwable exception.


    // Comments -------------------------------------------------------------

    suspend fun getComments(
        postId: Int
    ): Result<List<Comment>>

    suspend fun createComment(

        postId: Int,

        body : String
    ): Result<Comment>

    suspend fun createReply(

        postId: Int,

        parentCommentId: Int,

        body: String
    ): Result<Comment>

    suspend fun updateComment(

        commentId: Int,

        body : String
    ): Result<Comment>

    suspend fun deleteComment(
        commentId: Int
    ): Result<CommentDeleteResponse>


    // Voting -------------------------------------------------------------

    suspend fun upvotePost(
        postId: Int
    ): Result<Unit>

    suspend fun downvotePost(
        postId: Int
    ): Result<Unit>

    suspend fun removePostVote(
        postId: Int
    ): Result<Unit>
}

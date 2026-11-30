package com.example.campusconnect.feature.posts.components

/** Shared feed ranking used whenever the Discussions Trending filter is active. */
fun <T> List<T>.rankTrending(
    upvotes: (T) -> Int,
    downvotes: (T) -> Int,
    comments: (T) -> Int
): List<T> = sortedWith(
    compareByDescending<T> { upvotes(it) - downvotes(it) }
        .thenByDescending(comments)
)

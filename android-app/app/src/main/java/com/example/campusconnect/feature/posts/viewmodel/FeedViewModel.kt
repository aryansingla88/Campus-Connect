package com.example.campusconnect.feature.posts.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.feature.posts.data.repo.ApiPostsRepository
import com.example.campusconnect.feature.posts.data.repo.PostsRepository
import com.example.campusconnect.feature.posts.data.remote.PostApiException
import com.example.campusconnect.feature.posts.models.Post
import com.example.campusconnect.feature.posts.models.PostEvent
import com.example.campusconnect.feature.posts.models.PostTag
import com.example.campusconnect.feature.posts.models.PostTagCount
import com.example.campusconnect.feature.posts.models.PostEventCategory
import com.example.campusconnect.feature.posts.models.VoteType
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FeedUiState(
    //these lists will be populated once the data is fetched from the backend
    val posts: List<Post> = emptyList(),
    val customPosts: List<Post> = emptyList(),
    val eventPosts: List<PostEvent> = emptyList(),
    val tags: List<PostTag> = emptyList(),
    //tagCounts is a class with id, name, postcount, this list contains the post-tag-counts for each tag.
    val tagCounts: List<PostTagCount>? = null,
    //This variable isLoadingPosts: Boolean is set to be true by default so that when the general feed screen
    //loads and apis are being called then circular progress indicator is displayed and
    // when the loading gets completed then we set isLoadigPosts to be false.
    val isLoadingPosts: Boolean = true,
    //postsError writes- "failed to load posts" when the backend posts response is failure.
    val postsError: String? = null,
    val isLoadingCustomPosts: Boolean = true,
    val customPostsError: String? = null,
    val isLoadingEvents: Boolean = true,
    val eventsError: String? = null,
    
    val isLoadingTags: Boolean = true,
    val tagsError: String? = null,
    val isLoadingTagCounts: Boolean = true,
    val tagCountsError: String? = null,
    val eventCategories: List<PostEventCategory> = emptyList(),
    val eventCategoriesError: String? = null,
    val isLoadingEventCategories: Boolean = true,
    val generalSearchResults: List<Post> = emptyList(),
    val customSearchResults: List<Post> = emptyList(),
    val eventSearchResults: List<PostEvent> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val voteError: String? = null,
    val votingPostKeys: Set<String> = emptySet(),
    val votingEventPostIds: Set<Int> = emptySet(),
    val isDeletingPost: Boolean = false,
    val deletePostError: String? = null,
    val isDeletingEventPost: Boolean = false,
    val deleteEventPostError: String? = null,
    val currentUserDisplayName: String = "Current user",
    val currentUserAvatarUrl: String? = null
)

private enum class VoteFeed { GENERAL, CUSTOM, EVENTS }

private data class PendingVote(
    val previousVote: VoteType?,
    val targetVote: VoteType?
)

private data class CommittedVote(
    val vote: VoteType?,
    val throughFeedGeneration: Int,
    val throughSearchGeneration: Int
)

private data class VoteOverride(val vote: VoteType?)

class FeedViewModel(
    private val repository: PostsRepository = ApiPostsRepository()
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(FeedUiState())
    val uiState = mutableUiState.asStateFlow()
    private var searchJob: Job? = null
    private var searchGeneration = 0
    private var feedGeneration = 0
    private val feedJobs = mutableMapOf<VoteFeed, Job>()
    private val feedJobProfiles = mutableMapOf<VoteFeed, Int?>()
    private val feedGenerations = mutableMapOf(VoteFeed.GENERAL to 0, VoteFeed.CUSTOM to 0, VoteFeed.EVENTS to 0)
    private val loadedFeeds = mutableSetOf<VoteFeed>()
    private val loadedProfileIds = mutableMapOf<VoteFeed, Int?>()
    private val tagsMutex = Mutex()
    private val tagCountsMutex = Mutex()
    private val eventCategoriesMutex = Mutex()
    private var tagsLoaded = false
    private var tagCountsLoaded = false
    private var eventCategoriesLoaded = false
    private val voteLock = Any()
    private val pendingVotes = mutableMapOf<Pair<VoteFeed, Int>, PendingVote>()
    private val committedVotes = mutableMapOf<Pair<VoteFeed, Int>, CommittedVote>()

    fun loadFeed(profileUserId: Int?, tab: Int, forceRefresh: Boolean = false) {
        val feed = when (tab) {
            1 -> VoteFeed.EVENTS
            2 -> VoteFeed.CUSTOM
            else -> VoteFeed.GENERAL
        }
        val profileMatches = feed in loadedFeeds && loadedProfileIds[feed] == profileUserId
        val metadataReady = when (feed) {
            VoteFeed.GENERAL -> tagsLoaded && tagCountsLoaded
            VoteFeed.CUSTOM -> tagsLoaded
            VoteFeed.EVENTS -> eventCategoriesLoaded
        }
        if (!forceRefresh && profileMatches && metadataReady) return

        val activeJob = feedJobs[feed]
        if (activeJob?.isActive == true) {
            if (feedJobProfiles[feed] == profileUserId && !forceRefresh) return
            activeJob.cancel()
        }

        val shouldFetchFeed = forceRefresh || !profileMatches
        val generation = (feedGenerations[feed] ?: 0) + 1
        feedGenerations[feed] = generation
        val responseGeneration = ++feedGeneration
        feedJobProfiles[feed] = profileUserId
        setFeedLoading(feed, shouldFetchFeed, true)

        feedJobs[feed] = viewModelScope.launch {
            try {
                when (feed) {
                    VoteFeed.GENERAL -> loadGeneralFeed(profileUserId, generation, responseGeneration, shouldFetchFeed, forceRefresh)
                    VoteFeed.CUSTOM -> loadCustomFeed(profileUserId, generation, responseGeneration, shouldFetchFeed)
                    VoteFeed.EVENTS -> loadEventFeed(profileUserId, generation, responseGeneration, shouldFetchFeed, forceRefresh)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (feedGenerations[feed] == generation) setFeedError(feed, error.message ?: "Failed to load feed.")
            } finally {
                if (feedGenerations[feed] == generation) {
                    setFeedLoading(feed, shouldFetchFeed, false)
                    feedJobs.remove(feed)
                    feedJobProfiles.remove(feed)
                }
            }
        }
    }

    suspend fun refreshFeed(profileUserId: Int?, tab: Int) {
        val feed = when (tab) {
            1 -> VoteFeed.EVENTS
            2 -> VoteFeed.CUSTOM
            else -> VoteFeed.GENERAL
        }
        val existing = feedJobs[feed]
        if (existing?.isActive == true) {
            existing.join()
            return
        }
        loadFeed(profileUserId, tab, forceRefresh = true)
        feedJobs[feed]?.join()
    }

    private suspend fun loadGeneralFeed(
        profileUserId: Int?, generation: Int, responseGeneration: Int, shouldFetchFeed: Boolean, forceRefresh: Boolean
    ) = kotlinx.coroutines.coroutineScope {
        val postsRequest = if (shouldFetchFeed) async { repository.getPosts() } else null
        val tagsRequest = async { loadTags(refresh = forceRefresh) }
        val countsRequest = async { loadTagCounts(refresh = forceRefresh) }
        val posts = postsRequest?.await()
        tagsRequest.await()
        countsRequest.await()
        if (feedGenerations[VoteFeed.GENERAL] != generation || posts == null) return@coroutineScope
        mutableUiState.update { state -> state.copy(
            posts = posts.getOrElse { state.posts }.filter { profileUserId == null || it.authorId == profileUserId }
                .map { applyVoteState(VoteFeed.GENERAL, it.id, it, responseGeneration, isFeedResponse = true) },
            postsError = posts.exceptionOrNull()?.message?.takeIf { posts.isFailure }
                ?: if (posts.isFailure) "Failed to load posts." else null
        ) }
        if (posts.isSuccess) {
            loadedFeeds += VoteFeed.GENERAL
            loadedProfileIds[VoteFeed.GENERAL] = profileUserId
        }
    }

    private suspend fun loadCustomFeed(
        profileUserId: Int?, generation: Int, responseGeneration: Int, shouldFetchFeed: Boolean
    ) = kotlinx.coroutines.coroutineScope {
        val postsRequest = if (shouldFetchFeed) async { repository.getCustomPosts() } else null
        val tagsRequest = async { loadTags(refresh = false) }
        val posts = postsRequest?.await()
        tagsRequest.await()
        if (feedGenerations[VoteFeed.CUSTOM] != generation || posts == null) return@coroutineScope
        mutableUiState.update { state -> state.copy(
            customPosts = posts.getOrElse { state.customPosts }.filter { profileUserId == null || it.authorId == profileUserId }
                .map { applyVoteState(VoteFeed.CUSTOM, it.id, it, responseGeneration, isFeedResponse = true) },
            customPostsError = posts.exceptionOrNull()?.message?.takeIf { posts.isFailure }
                ?: if (posts.isFailure) "Failed to load custom posts." else null
        ) }
        if (posts.isSuccess) {
            loadedFeeds += VoteFeed.CUSTOM
            loadedProfileIds[VoteFeed.CUSTOM] = profileUserId
        }
    }

    private suspend fun loadEventFeed(
        profileUserId: Int?, generation: Int, responseGeneration: Int, shouldFetchFeed: Boolean, forceRefresh: Boolean
    ) = kotlinx.coroutines.coroutineScope {
        val postsRequest = if (shouldFetchFeed) async { repository.getEventPosts() } else null
        val categoriesRequest = async { loadEventCategories(refresh = forceRefresh) }
        val posts = postsRequest?.await()
        categoriesRequest.await()
        if (feedGenerations[VoteFeed.EVENTS] != generation || posts == null) return@coroutineScope
        mutableUiState.update { state -> state.copy(
            eventPosts = posts.getOrElse { state.eventPosts }.filter { profileUserId == null || it.organizerUserId == profileUserId }
                .map { event -> event.postId?.let { applyVoteState(VoteFeed.EVENTS, it, event, responseGeneration, isFeedResponse = true) } ?: event },
            eventsError = posts.exceptionOrNull()?.message?.takeIf { posts.isFailure }
                ?: if (posts.isFailure) "Failed to load event posts." else null
        ) }
        if (posts.isSuccess) {
            loadedFeeds += VoteFeed.EVENTS
            loadedProfileIds[VoteFeed.EVENTS] = profileUserId
        }
    }

    private fun setFeedLoading(feed: VoteFeed, fetchFeed: Boolean, loading: Boolean) {
        mutableUiState.update { state -> when (feed) {
            VoteFeed.GENERAL -> state.copy(isLoadingPosts = fetchFeed && loading, postsError = if (loading && fetchFeed) null else state.postsError)
            VoteFeed.CUSTOM -> state.copy(isLoadingCustomPosts = fetchFeed && loading, customPostsError = if (loading && fetchFeed) null else state.customPostsError)
            VoteFeed.EVENTS -> state.copy(isLoadingEvents = fetchFeed && loading, eventsError = if (loading && fetchFeed) null else state.eventsError)
        } }
    }

    private fun setFeedError(feed: VoteFeed, message: String) {
        mutableUiState.update { state -> when (feed) {
            VoteFeed.GENERAL -> state.copy(postsError = message)
            VoteFeed.CUSTOM -> state.copy(customPostsError = message)
            VoteFeed.EVENTS -> state.copy(eventsError = message)
        } }
    }

    private suspend fun loadTags(refresh: Boolean): Result<List<PostTag>> = tagsMutex.withLock {
        if (tagsLoaded && !refresh) return@withLock Result.success(mutableUiState.value.tags)
        mutableUiState.update { it.copy(isLoadingTags = true, tagsError = null) }
        try {
            repository.getTags().also { result ->
                mutableUiState.update { state -> state.copy(
                    tags = result.getOrElse { state.tags },
                    tagsError = result.exceptionOrNull()?.message?.takeIf { result.isFailure },
                    isLoadingTags = false
                ) }
                if (result.isSuccess) tagsLoaded = true
            }
        } catch (cancelled: CancellationException) {
            mutableUiState.update { it.copy(isLoadingTags = false) }
            throw cancelled
        } catch (error: Exception) {
            mutableUiState.update { it.copy(isLoadingTags = false, tagsError = error.message ?: "Failed to load tags.") }
            Result.failure(error)
        }
    }

    private suspend fun loadTagCounts(refresh: Boolean): Result<List<PostTagCount>> = tagCountsMutex.withLock {
        if (tagCountsLoaded && !refresh) return@withLock Result.success(mutableUiState.value.tagCounts.orEmpty())
        mutableUiState.update { it.copy(isLoadingTagCounts = true, tagCountsError = null) }
        try {
            repository.getGeneralTagCounts().also { result ->
                mutableUiState.update { state -> state.copy(
                    tagCounts = result.getOrElse { state.tagCounts },
                    tagCountsError = result.exceptionOrNull()?.message?.takeIf { result.isFailure },
                    isLoadingTagCounts = false
                ) }
                if (result.isSuccess) tagCountsLoaded = true
            }
        } catch (cancelled: CancellationException) {
            mutableUiState.update { it.copy(isLoadingTagCounts = false) }
            throw cancelled
        } catch (error: Exception) {
            mutableUiState.update { it.copy(isLoadingTagCounts = false, tagCountsError = error.message ?: "Failed to load tag counts.") }
            Result.failure(error)
        }
    }

    private suspend fun loadEventCategories(refresh: Boolean): Result<List<PostEventCategory>> = eventCategoriesMutex.withLock {
        if (eventCategoriesLoaded && !refresh) return@withLock Result.success(mutableUiState.value.eventCategories)
        mutableUiState.update { it.copy(isLoadingEventCategories = true, eventCategoriesError = null) }
        try {
            repository.getEventCategories().also { result ->
                mutableUiState.update { state -> state.copy(
                    eventCategories = result.getOrElse { state.eventCategories },
                    eventCategoriesError = result.exceptionOrNull()?.message?.takeIf { result.isFailure },
                    isLoadingEventCategories = false
                ) }
                if (result.isSuccess) eventCategoriesLoaded = true
            }
        } catch (cancelled: CancellationException) {
            mutableUiState.update { it.copy(isLoadingEventCategories = false) }
            throw cancelled
        } catch (error: Exception) {
            mutableUiState.update { it.copy(isLoadingEventCategories = false, eventCategoriesError = error.message ?: "Failed to load event categories.") }
            Result.failure(error)
        }
    }
    fun loadCurrentUserProfile() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.profileApi.getMyProfile()
                val profile = if (response.isSuccessful) response.body()?.data else null
                mutableUiState.update { it.copy(
                    currentUserDisplayName = profile?.fullName?.takeIf(String::isNotBlank)
                        ?: profile?.username?.takeIf(String::isNotBlank) ?: "Current user",
                    currentUserAvatarUrl = profile?.avatarUrl
                ) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Initials remain available if profile data cannot be loaded.
            }
        }
    }

    fun clearSearch() {
        searchGeneration++
        searchJob?.cancel()
        searchJob = null
        mutableUiState.update { it.copy(generalSearchResults = emptyList(), customSearchResults = emptyList(), eventSearchResults = emptyList(), isSearching = false, searchError = null) }
    }

    fun prepareSearch(query: String, tab: Int) {
        searchGeneration++
        searchJob?.cancel()
        searchJob = null
        mutableUiState.update { state -> when (tab) {
            1 -> state.copy(eventSearchResults = emptyList(), isSearching = query.trim().length >= 2, searchError = null)
            2 -> state.copy(customSearchResults = emptyList(), isSearching = query.trim().length >= 2, searchError = null)
            else -> state.copy(generalSearchResults = emptyList(), isSearching = query.trim().length >= 2, searchError = null)
        } }
    }

    fun search(query: String, tab: Int, profileUserId: Int?) {
        searchGeneration++
        val generation = searchGeneration
        searchJob?.cancel()
        if (query.trim().length < 2) {
            mutableUiState.update { it.copy(generalSearchResults = emptyList(), customSearchResults = emptyList(), eventSearchResults = emptyList(), isSearching = false, searchError = null) }
            return
        }
        mutableUiState.update { it.copy(isSearching = true, searchError = null) }
        searchJob = viewModelScope.launch {
            try {
                if (tab == 1) {
                    val result = repository.getEventPosts(query.trim())
                    if (generation != searchGeneration) return@launch
                    mutableUiState.update { it.copy(eventSearchResults = result.getOrElse { emptyList() }
                        .filter { profileUserId == null || it.organizerUserId == profileUserId }
                        .map { event -> event.postId?.let { applyVoteState(VoteFeed.EVENTS, it, event, generation, isFeedResponse = false) } ?: event },
                        searchError = result.exceptionOrNull()?.message, isSearching = false) }
                } else if (tab == 2) {
                    val result = repository.getCustomPosts(query.trim())
                    if (generation != searchGeneration) return@launch
                    mutableUiState.update { it.copy(customSearchResults = result.getOrElse { emptyList() }
                        .filter { profileUserId == null || it.authorId == profileUserId }
                        .map { applyVoteState(VoteFeed.CUSTOM, it.id, it, generation, isFeedResponse = false) },
                        searchError = result.exceptionOrNull()?.message, isSearching = false) }
                } else {
                    val result = repository.getPosts(query.trim())
                    if (generation != searchGeneration) return@launch
                    mutableUiState.update { it.copy(generalSearchResults = result.getOrElse { emptyList() }
                        .filter { profileUserId == null || it.authorId == profileUserId }
                        .map { applyVoteState(VoteFeed.GENERAL, it.id, it, generation, isFeedResponse = false) },
                        searchError = result.exceptionOrNull()?.message, isSearching = false) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == searchGeneration) mutableUiState.update {
                    it.copy(searchError = error.message ?: "Search failed.", isSearching = false)
                }
            }
        }
    }

    suspend fun voteGeneralPost(post: Post, vote: VoteType, custom: Boolean = false) {
        val feed = if (custom) VoteFeed.CUSTOM else VoteFeed.GENERAL
        val key = feed to post.id
        val previousVote = synchronized(voteLock) {
            if (key in pendingVotes) return
            val previous = findPostVote(post.id, custom)?.userVote ?: post.userVote
            committedVotes.remove(key)
            pendingVotes[key] = PendingVote(previous, if (previous == vote) null else vote)
            previous
        }
        beginVote(feed, post.id)
        val nextVote = if (previousVote == vote) null else vote
        var resolvedVote = nextVote
        updatePostVotes(feed, post.id, previousVote, nextVote)
        try {
            submitVote(post.id, previousVote, vote).onFailure { error ->
                resolvedVote = previousVote
                updatePostVotes(feed, post.id, nextVote, previousVote)
                handleVoteFailure(post.id, error, custom)
            }
        } catch (cancelled: CancellationException) {
            resolvedVote = previousVote
            updatePostVotes(feed, post.id, nextVote, previousVote)
            throw cancelled
        } catch (error: Exception) {
            resolvedVote = previousVote
            updatePostVotes(feed, post.id, nextVote, previousVote)
            handleVoteFailure(post.id, error, custom)
        } finally {
            synchronized(voteLock) {
                val pending = pendingVotes.remove(key)
                if (pending != null) committedVotes[key] = CommittedVote(resolvedVote, feedGeneration, searchGeneration)
            }
            endVote(feed, post.id)
        }
    }

    suspend fun voteEventPost(event: PostEvent, requested: VoteType) {
        val postId = event.postId ?: return
        val feed = VoteFeed.EVENTS
        val key = feed to postId
        val previousVote = synchronized(voteLock) {
            if (key in pendingVotes) return
            val previous = findEventVote(postId)?.userVote ?: event.userVote
            committedVotes.remove(key)
            pendingVotes[key] = PendingVote(previous, if (previous == requested) null else requested)
            previous
        }
        beginVote(feed, postId)
        val nextVote = if (previousVote == requested) null else requested
        var resolvedVote = nextVote
        updateEventVotes(postId, previousVote, nextVote)
        try {
            submitVote(postId, previousVote, requested).onFailure { error ->
                resolvedVote = previousVote
                updateEventVotes(postId, nextVote, previousVote)
                mutableUiState.update { it.copy(voteError = error.message ?: "Couldn't update your vote.") }
            }
        } catch (cancelled: CancellationException) {
            resolvedVote = previousVote
            updateEventVotes(postId, nextVote, previousVote)
            throw cancelled
        } catch (error: Exception) {
            resolvedVote = previousVote
            updateEventVotes(postId, nextVote, previousVote)
            mutableUiState.update { it.copy(voteError = error.message ?: "Couldn't update your vote.") }
        } finally {
            synchronized(voteLock) {
                val pending = pendingVotes.remove(key)
                if (pending != null) committedVotes[key] = CommittedVote(resolvedVote, feedGeneration, searchGeneration)
            }
            endVote(feed, postId)
        }
    }

    private fun updateEventVotes(postId: Int, from: VoteType?, to: VoteType?) {
        fun PostEvent.changed() = if (this.postId != postId) this else copy(
            upvotes = (upvotes - (if (from == VoteType.UPVOTE) 1 else 0) + (if (to == VoteType.UPVOTE) 1 else 0)).coerceAtLeast(0),
            downvotes = (downvotes - (if (from == VoteType.DOWNVOTE) 1 else 0) + (if (to == VoteType.DOWNVOTE) 1 else 0)).coerceAtLeast(0), userVote = to)
        mutableUiState.update { it.copy(eventPosts = it.eventPosts.map { event -> event.changed() }, eventSearchResults = it.eventSearchResults.map { event -> event.changed() }) }
    }

    private fun beginVote(feed: VoteFeed, postId: Int) {
        mutableUiState.update { state -> state.copy(voteError = null,
            votingPostKeys = state.votingPostKeys + "${feed.name.lowercase()}:$postId",
            votingEventPostIds = if (feed == VoteFeed.EVENTS) state.votingEventPostIds + postId else state.votingEventPostIds) }
    }

    private fun endVote(feed: VoteFeed, postId: Int) {
        mutableUiState.update { state -> state.copy(
            votingPostKeys = state.votingPostKeys - "${feed.name.lowercase()}:$postId",
            votingEventPostIds = if (feed == VoteFeed.EVENTS) state.votingEventPostIds - postId else state.votingEventPostIds) }
    }

    private suspend fun submitVote(postId: Int, previous: VoteType?, requested: VoteType) = when {
        previous == requested -> repository.removePostVote(postId)
        requested == VoteType.UPVOTE -> repository.upvotePost(postId)
        else -> repository.downvotePost(postId)
    }

    private fun findPostVote(postId: Int, custom: Boolean): Post? =
        (if (custom) mutableUiState.value.customPosts else mutableUiState.value.posts).firstOrNull { it.id == postId }

    private fun findEventVote(postId: Int): PostEvent? = mutableUiState.value.eventPosts.firstOrNull { it.postId == postId }

    private fun updatePostVotes(feed: VoteFeed, postId: Int, from: VoteType?, to: VoteType?) {
        fun Post.changed() = if (id != postId) this else copy(
            upvotes = (upvotes - (if (from == VoteType.UPVOTE) 1 else 0) + (if (to == VoteType.UPVOTE) 1 else 0)).coerceAtLeast(0),
            downvotes = (downvotes - (if (from == VoteType.DOWNVOTE) 1 else 0) + (if (to == VoteType.DOWNVOTE) 1 else 0)).coerceAtLeast(0),
            userVote = to
        )
        mutableUiState.update { state -> when (feed) {
            VoteFeed.GENERAL -> state.copy(posts = state.posts.map { it.changed() }, generalSearchResults = state.generalSearchResults.map { it.changed() })
            VoteFeed.CUSTOM -> state.copy(customPosts = state.customPosts.map { it.changed() }, customSearchResults = state.customSearchResults.map { it.changed() })
            VoteFeed.EVENTS -> state
        } }
    }

    private fun applyVoteState(feed: VoteFeed, postId: Int, item: Post, responseGeneration: Int, isFeedResponse: Boolean): Post {
        val override = synchronized(voteLock) {
            val key = feed to postId
            pendingVotes[key]?.let { VoteOverride(it.targetVote) }
                ?: committedVotes[key]?.takeIf { committed ->
                    responseGeneration <= if (isFeedResponse) committed.throughFeedGeneration else committed.throughSearchGeneration
                }?.let { VoteOverride(it.vote) }
        } ?: return item
        return item.withVote(override.vote)
    }

    private fun applyVoteState(feed: VoteFeed, postId: Int, item: PostEvent, responseGeneration: Int, isFeedResponse: Boolean): PostEvent {
        val override = synchronized(voteLock) {
            val key = feed to postId
            pendingVotes[key]?.let { VoteOverride(it.targetVote) }
                ?: committedVotes[key]?.takeIf { committed ->
                    responseGeneration <= if (isFeedResponse) committed.throughFeedGeneration else committed.throughSearchGeneration
                }?.let { VoteOverride(it.vote) }
        } ?: return item
        return item.withVote(override.vote)
    }

    private fun Post.withVote(target: VoteType?): Post = copy(
        upvotes = (upvotes - (if (userVote == VoteType.UPVOTE) 1 else 0) + (if (target == VoteType.UPVOTE) 1 else 0)).coerceAtLeast(0),
        downvotes = (downvotes - (if (userVote == VoteType.DOWNVOTE) 1 else 0) + (if (target == VoteType.DOWNVOTE) 1 else 0)).coerceAtLeast(0),
        userVote = target
    )

    private fun PostEvent.withVote(target: VoteType?): PostEvent = copy(
        upvotes = (upvotes - (if (userVote == VoteType.UPVOTE) 1 else 0) + (if (target == VoteType.UPVOTE) 1 else 0)).coerceAtLeast(0),
        downvotes = (downvotes - (if (userVote == VoteType.DOWNVOTE) 1 else 0) + (if (target == VoteType.DOWNVOTE) 1 else 0)).coerceAtLeast(0),
        userVote = target
    )

    private fun handleVoteFailure(postId: Int, error: Throwable, custom: Boolean) {
        if (custom && (error as? PostApiException)?.statusCode == 404) mutableUiState.update { state -> state.copy(
            customPosts = state.customPosts.filterNot { it.id == postId }, customSearchResults = state.customSearchResults.filterNot { it.id == postId }) }
        mutableUiState.update { it.copy(voteError = error.message ?: "Couldn't update your vote.") }
    }

    suspend fun deleteGeneralPost(postId: Int, custom: Boolean = false): Result<Unit> {
        mutableUiState.update { it.copy(isDeletingPost = true, deletePostError = null) }
        return try {
            val result = repository.deletePost(postId)
            result.onSuccess {
                mutableUiState.update { state ->
                    if (custom) state.copy(
                        customPosts = state.customPosts.filterNot { post -> post.id == postId },
                        customSearchResults = state.customSearchResults.filterNot { post -> post.id == postId }
                    ) else state.copy(
                        posts = state.posts.filterNot { post -> post.id == postId },
                        generalSearchResults = state.generalSearchResults.filterNot { post -> post.id == postId }
                    )
                }
                if (!custom) {
                    mutableUiState.update { it.copy(isLoadingTagCounts = true, tagCountsError = null) }
                    val counts = repository.getGeneralTagCounts()
                    mutableUiState.update { state ->
                        state.copy(tagCounts = counts.getOrElse { state.tagCounts }, tagCountsError = counts.exceptionOrNull()?.message, isLoadingTagCounts = false)
                    }
                }
            }.onFailure { error ->
                if (custom && (error as? PostApiException)?.statusCode == 404) {
                    mutableUiState.update { state -> state.copy(
                        customPosts = state.customPosts.filterNot { it.id == postId },
                        customSearchResults = state.customSearchResults.filterNot { it.id == postId }
                    ) }
                }
                mutableUiState.update { it.copy(deletePostError = error.message ?: "Couldn't delete the post.") }
            }
            result
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure<Unit>(error).also { mutableUiState.update { it.copy(deletePostError = error.message ?: "Couldn't delete the post.") } }
        } finally {
            mutableUiState.update { it.copy(isDeletingPost = false) }
        }
    }

    suspend fun deleteEventPost(postId: Int): Result<Unit> {
        mutableUiState.update { it.copy(isDeletingEventPost = true, deleteEventPostError = null) }
        return try {
            val result = repository.deletePost(postId)
            result.onSuccess { mutableUiState.update { it.copy(eventPosts = it.eventPosts.filterNot { event -> event.postId == postId }, eventSearchResults = it.eventSearchResults.filterNot { event -> event.postId == postId }) } }
                .onFailure { error -> mutableUiState.update { it.copy(deleteEventPostError = error.message ?: "Couldn’t delete the event post.") } }
            result
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure<Unit>(error).also { mutableUiState.update { it.copy(deleteEventPostError = error.message ?: "Couldn’t delete the event post.") } }
        } finally {
            mutableUiState.update { it.copy(isDeletingEventPost = false) }
        }
    }

    fun clearDeleteErrors() { mutableUiState.update { it.copy(deletePostError = null, deleteEventPostError = null) } }

    suspend fun getPosts(query: String? = null): Result<List<Post>> = repository.getPosts(query)
    suspend fun getCustomPosts(query: String? = null): Result<List<Post>> = repository.getCustomPosts(query)
    suspend fun getPost(postId: Int): Result<Post> = repository.getPost(postId)
    suspend fun getTags(): Result<List<PostTag>> = repository.getTags()
    suspend fun getGeneralTagCounts(): Result<List<PostTagCount>> = repository.getGeneralTagCounts()
    suspend fun getEventsAvailableForPost() = repository.getEventsAvailableForPost()
    suspend fun getEventCategories(): Result<List<PostEventCategory>> = repository.getEventCategories()
    suspend fun getEventPosts(query: String? = null) = repository.getEventPosts(query)
    suspend fun createPost(title: String, body: String, tags: List<PostTag>, image: Uri?, eventId: Int? = null, eventCategoryId: Int? = null, visibilityConfiguration: VisibilityApiConfiguration = VisibilityApiConfiguration(VisibilityScope.PUBLIC)): Result<Post> = repository.createPost(title, body, tags, image, eventId, eventCategoryId, visibilityConfiguration)
    suspend fun updatePost(postId: Int, body: String, tags: List<PostTag>, image: Uri?, eventCategoryId: Int? = null, removeImage: Boolean = false): Result<Post> = repository.updatePost(postId, body, tags, image, eventCategoryId, removeImage)
    suspend fun upvotePost(postId: Int): Result<Unit> = repository.upvotePost(postId)
    suspend fun downvotePost(postId: Int): Result<Unit> = repository.downvotePost(postId)
    suspend fun removePostVote(postId: Int): Result<Unit> = repository.removePostVote(postId)
    suspend fun deletePost(postId: Int): Result<Unit> = repository.deletePost(postId)
}

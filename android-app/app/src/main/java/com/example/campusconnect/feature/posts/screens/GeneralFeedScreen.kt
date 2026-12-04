package com.example.campusconnect.feature.posts.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
// this "scaffold" function is responsible for the top ribbon
// and the bottom navigation tabs-> general, evens, custom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
//LaunchedEffect in androidx.compose.runtime is used to perform side effects inside a Composable function using a coroutine.
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.view.WindowCompat
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.core.ui.LegacyRefreshOverlay
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope
import com.example.campusconnect.feature.posts.components.EventPostsContent
import com.example.campusconnect.feature.posts.components.FloatingFeedTabBar
import com.example.campusconnect.feature.posts.components.GradientCreatePostFab
import com.example.campusconnect.feature.posts.components.FeedDeleteDialogs
import com.example.campusconnect.feature.posts.components.FeedSearchBar
import com.example.campusconnect.feature.posts.components.FeedTopBar
import com.example.campusconnect.feature.posts.components.FeedTopicFilterRow
import com.example.campusconnect.feature.posts.components.TopicFilterOption
import com.example.campusconnect.feature.posts.components.FeedWarmSurfaceColor
import com.example.campusconnect.feature.posts.components.FeedWaveBackground
import com.example.campusconnect.feature.posts.components.GeneralPostsContent
import com.example.campusconnect.feature.posts.components.CustomPostsContent
import com.example.campusconnect.feature.posts.components.CustomPostVisibilityDialog
import com.example.campusconnect.feature.posts.models.Post
import com.example.campusconnect.feature.posts.models.PostEvent
import com.example.campusconnect.feature.posts.models.PostTagCount
import com.example.campusconnect.feature.posts.models.VoteType
import com.example.campusconnect.feature.posts.viewmodel.FeedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterialApi::class)
fun GeneralFeedScreen(
    initialTab: Int = 0,
    profileUserId: Int? = null,
    onPostClick: (Int, String) -> Unit,
    onCreatePostClick: (postType: String, visibility: VisibilityApiConfiguration) -> Unit,
    onRegisterEventClick: (Int) -> Unit,
    onEditPostClick: (Int) -> Unit = {},
    onUserProfileClick: (Int) -> Unit = {},
    onBackClick: () -> Unit = {},
    refreshTrigger: Int = 0,
    viewModel: FeedViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val localView = LocalView.current
    val window = LocalContext.current.findActivity()?.window
    val currentUserId = remember { SessionManager.getAuthenticatedUserId() }
    val scope = rememberCoroutineScope()
    var isPullRefreshing by remember { mutableStateOf(false) }

    // The reference feed uses the warm surface behind its status icons. Scope
    // this styling to the Posts feed and restore the app theme on navigation away.
    DisposableEffect(window, localView) {
        val previousStatusColor = window?.statusBarColor
        val insetsController = window?.let { WindowCompat.getInsetsController(it, localView) }
        val previousLightStatusBar = insetsController?.isAppearanceLightStatusBars
        window?.statusBarColor = FeedWarmSurfaceColor.toArgb()
        insetsController?.isAppearanceLightStatusBars = true
        onDispose {
            if (window != null && previousStatusColor != null) window.statusBarColor = previousStatusColor
            if (previousLightStatusBar != null) insetsController.isAppearanceLightStatusBars = previousLightStatusBar
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showCustomVisibilityDialog by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTopicId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedCustomTopicId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedEventCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var isTrendingSelected by rememberSaveable { mutableStateOf(false) }
    var topicRowVisible by rememberSaveable { mutableStateOf(true) }
    var selectedPostForDelete by remember { mutableStateOf<Post?>(null) }
    var selectedEventForDelete by remember { mutableStateOf<PostEvent?>(null) }
    val generalListState = rememberLazyListState()
    val eventListState = rememberLazyListState()
    val customListState = rememberLazyListState()
    val selectedListState = when (selectedTab) {
        1 -> eventListState
        2 -> customListState
        else -> generalListState
    }
    var observedRefreshTrigger by remember(profileUserId) { mutableIntStateOf(refreshTrigger) }

    LaunchedEffect(refreshTrigger, profileUserId, selectedTab) {
        val forceRefresh = observedRefreshTrigger != refreshTrigger
        observedRefreshTrigger = refreshTrigger
        viewModel.loadFeed(profileUserId, selectedTab, forceRefresh)
    }
    LaunchedEffect(currentUserId) { if (currentUserId != null) viewModel.loadCurrentUserProfile() }
    LaunchedEffect(selectedTab, selectedListState) {
        topicRowVisible = true
        var previousIndex = selectedListState.firstVisibleItemIndex
        var previousOffset = selectedListState.firstVisibleItemScrollOffset
        snapshotFlow {
            Triple(selectedListState.firstVisibleItemIndex, selectedListState.firstVisibleItemScrollOffset, selectedListState.isScrollInProgress)
        }.collect { (index, offset, scrolling) ->
            if (scrolling) when {
                index > previousIndex || (index == previousIndex && offset > previousOffset) -> topicRowVisible = false
                index < previousIndex || (index == previousIndex && offset < previousOffset) -> topicRowVisible = true
            }
            previousIndex = index
            previousOffset = offset
        }
    }
    LaunchedEffect(showSearch, searchQuery, selectedTab, profileUserId) {
        viewModel.prepareSearch(searchQuery, selectedTab)
        val query = searchQuery.trim()
        if (!showSearch || query.length < 2 || selectedTab !in 0..2) return@LaunchedEffect
        delay(300)
        viewModel.search(query, tab = selectedTab, profileUserId = profileUserId)
    }

    fun closeSearch() {
        showSearch = false
        searchQuery = ""
        viewModel.clearSearch()
    }

    Scaffold(
        containerColor = FeedWarmSurfaceColor,
        floatingActionButton = {
            if (profileUserId == null && !showSearch) {
                GradientCreatePostFab(onClick = {
                    when (selectedTab) {
                        2 -> showCustomVisibilityDialog = true
                        1 -> onCreatePostClick("EVENTS", VisibilityApiConfiguration(scope = null, value = null))
                        else -> onCreatePostClick("GENERAL", VisibilityApiConfiguration(VisibilityScope.PUBLIC))
                    }
                })
            }
        },
        bottomBar = {
            if (!showSearch) {
                FloatingFeedTabBar(selectedTab = selectedTab, onTabSelected = { closeSearch(); selectedTab = it })
            }
        }
    ) { padding ->
        val pullRefreshState = rememberPullRefreshState(isPullRefreshing, {
            if (!isPullRefreshing) scope.launch {
                isPullRefreshing = true
                try { viewModel.refreshFeed(profileUserId, selectedTab) }
                finally { isPullRefreshing = false }
            }
        })
        Box(Modifier.fillMaxSize().background(FeedWarmSurfaceColor)) {
          Box(Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
            FeedWaveBackground()
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().padding(padding)) {
                if (showSearch) {
                    FeedSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onBack = ::closeSearch,
                        placeholder = when (selectedTab) {
                            1 -> "Search events"
                            2 -> "Search custom posts"
                            else -> "Search general posts"
                        }
                    )
                } else {
                    FeedTopBar(
                        onSearchClick = { showSearch = true },
                        onBackClick = onBackClick.takeIf { profileUserId != null },
                        showSearchButton = true,
                        currentUserId = currentUserId,
                        currentUserDisplayName = uiState.currentUserDisplayName,
                        currentUserAvatarUrl = uiState.currentUserAvatarUrl,
                        onCurrentUserClick = { currentUserId?.let(onUserProfileClick) }
                    )
                }

                val options = when (selectedTab) {
                        1 -> uiState.eventCategories.map { category ->
                            TopicFilterOption(
                                category.id, category.name,
                                uiState.eventPosts.count { it.categoryId == category.id }.toLong()
                            )
                        }
                        2 -> uiState.tags.map { tag ->
                            TopicFilterOption(
                                tag.id, tag.name,
                                uiState.customPosts.count { post -> post.tags.any { it.id == tag.id } }.toLong()
                            )
                        }
                        else -> {
                            val counts = uiState.tagCounts.orEmpty().associateBy(PostTagCount::id)
                            uiState.tags.map { tag ->
                                TopicFilterOption(
                                    tag.id, tag.name, counts[tag.id]?.postCount
                                )
                            }
                        }
                }
                val selectedFilter = when (selectedTab) {
                        1 -> selectedEventCategoryId
                        2 -> selectedCustomTopicId
                        else -> selectedTopicId
                }
                AnimatedVisibility(
                    visible = topicRowVisible && !showSearch,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    androidx.compose.foundation.layout.Column {
                        FeedTopicFilterRow(
                            options = options,
                            isLoading = if (selectedTab == 1) uiState.isLoadingEventCategories else uiState.isLoadingTags,
                            selectedTopic = selectedFilter,
                            trendingSelected = isTrendingSelected,
                            onTrendingSelected = { isTrendingSelected = !isTrendingSelected },
                            onTopicSelected = { id ->
                                if (id == null) isTrendingSelected = false
                                when (selectedTab) {
                                    1 -> selectedEventCategoryId = id
                                    2 -> selectedCustomTopicId = id
                                    else -> selectedTopicId = id
                                }
                            },
                            allTopicsLabel = when (selectedTab) { 1 -> "Events"; 2 -> "Custom"; else -> "General" }
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.55f to FeedWarmSurfaceColor.copy(alpha = 0.18f),
                                        1f to FeedWarmSurfaceColor.copy(alpha = 0.72f)
                                    )
                                )
                        )
                    }
                }

                when (selectedTab) {
                    0 -> GeneralPostsContent(
                        posts = uiState.posts, searchResults = uiState.generalSearchResults,
                        isLoading = uiState.isLoadingPosts, error = uiState.postsError,
                        isSearching = uiState.isSearching, searchError = uiState.searchError,
                        searchVisible = showSearch, searchQuery = searchQuery,
                        selectedTopicId = selectedTopicId, isTrending = isTrendingSelected,
                        listState = generalListState, profileUserId = profileUserId, voteError = uiState.voteError,
                        votingPostIds = uiState.votingPostKeys.filter { it.startsWith("general:") }.mapNotNull { it.substringAfter(':').toIntOrNull() }.toSet(),
                        onPostClick = { post -> if (showSearch) closeSearch(); onPostClick(post.id, "GENERAL") },
                        onUpvote = { post -> scope.launch { viewModel.voteGeneralPost(post, VoteType.UPVOTE) } },
                        onDownvote = { post -> scope.launch { viewModel.voteGeneralPost(post, VoteType.DOWNVOTE) } },
                        onEdit = { onEditPostClick(it.id) }, onDelete = { selectedPostForDelete = it; viewModel.clearDeleteErrors() },
                        onAuthorClick = onUserProfileClick
                    )
                    1 -> EventPostsContent(
                        events = uiState.eventPosts, searchResults = uiState.eventSearchResults,
                        isLoading = uiState.isLoadingEvents, error = uiState.eventsError,
                        searchVisible = showSearch, searchQuery = searchQuery, isSearching = uiState.isSearching,
                        searchError = uiState.searchError, votingPostIds = uiState.votingEventPostIds, voteError = uiState.voteError,
                        selectedCategoryId = selectedEventCategoryId, isTrending = isTrendingSelected,
                        listState = eventListState,
                        profileUserId = profileUserId, onRegister = { onRegisterEventClick(it.id) },
                        onOpen = { event -> event.postId?.let { if (showSearch) closeSearch(); onPostClick(it, "EVENTS") } },
                        onEdit = { it.postId?.let(onEditPostClick) }, onDelete = { selectedEventForDelete = it; viewModel.clearDeleteErrors() },
                        onUpvote = { event -> scope.launch { viewModel.voteEventPost(event, VoteType.UPVOTE) } },
                        onDownvote = { event -> scope.launch { viewModel.voteEventPost(event, VoteType.DOWNVOTE) } },
                        onOrganizerClick = onUserProfileClick
                    )
                    else -> CustomPostsContent(
                        posts = uiState.customPosts, searchResults = uiState.customSearchResults,
                        isLoading = uiState.isLoadingCustomPosts, error = uiState.customPostsError,
                        searchVisible = showSearch, searchQuery = searchQuery, isSearching = uiState.isSearching,
                        searchError = uiState.searchError, profileUserId = profileUserId, voteError = uiState.voteError,
                        votingPostIds = uiState.votingPostKeys.filter { it.startsWith("custom:") }.mapNotNull { it.substringAfter(':').toIntOrNull() }.toSet(),
                        selectedTopicId = selectedCustomTopicId, isTrending = isTrendingSelected,
                        listState = customListState,
                        onPostClick = { post -> if (showSearch) closeSearch(); onPostClick(post.id, "CUSTOM") },
                        onUpvote = { post -> scope.launch { viewModel.voteGeneralPost(post, VoteType.UPVOTE, custom = true) } },
                        onDownvote = { post -> scope.launch { viewModel.voteGeneralPost(post, VoteType.DOWNVOTE, custom = true) } },
                        onEdit = { onEditPostClick(it.id) },
                        onDelete = { selectedPostForDelete = it; viewModel.clearDeleteErrors() },
                        onAuthorClick = onUserProfileClick
                    )
                }
            }
          }
          LegacyRefreshOverlay(visible = isPullRefreshing)
        }
    }

    FeedDeleteDialogs(
        post = selectedPostForDelete, eventPost = selectedEventForDelete,
        isDeletingPost = uiState.isDeletingPost, postError = uiState.deletePostError,
        isDeletingEventPost = uiState.isDeletingEventPost, eventPostError = uiState.deleteEventPostError,
        onDismissPost = { selectedPostForDelete = null },
        onConfirmPost = { post -> scope.launch {
            if (viewModel.deleteGeneralPost(post.id, custom = post.postType.equals("CUSTOM", ignoreCase = true)).isSuccess) {
                selectedPostForDelete = null
            }
        } },
        onDismissEventPost = { selectedEventForDelete = null },
        onConfirmEventPost = { event -> event.postId?.let { postId -> scope.launch { if (viewModel.deleteEventPost(postId).isSuccess) selectedEventForDelete = null } } },
        onDismissErrors = { viewModel.clearDeleteErrors(); selectedPostForDelete = null; selectedEventForDelete = null }
    )

    if (showCustomVisibilityDialog) {
        CustomPostVisibilityDialog(
            onDismiss = { showCustomVisibilityDialog = false },
            onConfirm = { visibility ->
                showCustomVisibilityDialog = false
                onCreatePostClick("CUSTOM", visibility)
            }
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

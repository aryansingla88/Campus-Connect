package com.example.campusconnect.feature.posts.navigation

import android.net.Uri
import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.feature.registrations.ui.components.FlowLoadingScreen
import com.example.campusconnect.feature.registrations.ui.components.EventRegistrationNoticeDialog
import androidx.compose.runtime.collectAsState
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.feature.posts.screens.CreatePostScreen
import com.example.campusconnect.feature.posts.screens.GeneralFeedScreen
import com.example.campusconnect.feature.posts.screens.PostDetailScreen
import com.example.campusconnect.feature.profile.navigateToUserProfile
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope

const val POSTS_FEED_ROUTE = "posts"
const val EVENTS_FEED_ROUTE = "posts/events"
const val USER_POSTS_ROUTE = "posts/user/{userId}"
const val POST_DETAIL_ROUTE = "post_detail/{postId}/{postType}"
const val CREATE_POST_ROUTE = "create_post/{postType}?visibilityScope={visibilityScope}&visibilityValue={visibilityValue}&initialEventId={initialEventId}"
private const val EDIT_POST_ROUTE = "edit_post/{postId}"
private const val REGISTRATION_BOOTSTRAP_ROUTE = "registration_bootstrap/{eventId}"

private const val CREATE_POST_ROUTE_BASE = "create_post"
private const val POST_REFRESH_KEY = "post_refresh"

fun userPostsRoute(userId: Int) = "posts/user/$userId"

fun NavGraphBuilder.postNav(navController: NavController) {
    feedDestination(
        route = POSTS_FEED_ROUTE,
        initialTab = 0,
        navController = navController
    )

    feedDestination(
        route = EVENTS_FEED_ROUTE,
        initialTab = 1,
        navController = navController
    )

    feedDestination(
        route = USER_POSTS_ROUTE,
        initialTab = 0,
        navController = navController,
        profileUserIdArgument = "userId"
    )

    composable(
        route = REGISTRATION_BOOTSTRAP_ROUTE,
        arguments = listOf(navArgument("eventId") { type = NavType.IntType }),
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        val context = LocalContext.current
        var notice by remember(backStackEntry) { mutableStateOf<Pair<String, String>?>(null) }
        var requestFinished by remember(backStackEntry) { mutableStateOf(false) }

        LaunchedEffect(eventId) {
            runCatching { RetrofitClient.mapApi.getRegistrationBootstrap(eventId) }
                .fold(
                    onSuccess = { response ->
                        if (!response.success || response.data == null) {
                            notice = "Unable to open registration" to
                                (response.message ?: "We couldn't load this event's registration options. Please try again.")
                            requestFinished = true
                        } else {
                            when (response.data.registrationType.trim().uppercase()) {
                                "THROUGH_APP" -> {
                                    runCatching { RetrofitClient.registrationApi.getParticipantRegistration(eventId) }
                                        .fold(
                                            onSuccess = { existingResponse ->
                                                val existing = existingResponse.body()
                                                if (!existingResponse.isSuccessful || existing?.success != true || existing.data == null) {
                                                    notice = "Unable to load registration" to
                                                        (existing?.message ?: "We couldn't check your existing registration. Please try again.")
                                                    requestFinished = true
                                                } else {
                                                    val registration = existing.data
                                                    val destination = if (registration.registrationId != null && registration.canResume != true) {
                                                        "existing_registration_success/$eventId"
                                                    } else {
                                                        "user_registration/$eventId"
                                                    }
                                                    navController.popBackStack()
                                                    navController.navigate(destination)
                                                }
                                            },
                                            onFailure = { error ->
                                                notice = "Unable to load registration" to
                                                    (error.message ?: "We couldn't check your existing registration. Please try again.")
                                                requestFinished = true
                                            },
                                        )
                                }
                                "THROUGH_LINK" -> {
                                    val link = response.data.registrationLink?.trim().orEmpty()
                                    if (link.startsWith("https://", true) || link.startsWith("http://", true)) {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                                            .onFailure {
                                                notice = "Unable to open registration" to "We couldn't open the external registration link. Please try again."
                                                requestFinished = true
                                            }
                                        if (notice == null) navController.popBackStack()
                                    } else {
                                        notice = "Registration link unavailable" to "The host hasn't provided a valid external registration link."
                                        requestFinished = true
                                    }
                                }
                                "NONE" -> {
                                    notice = "Open Entry" to "This event has open entry. No registration is required."
                                    requestFinished = true
                                }
                                else -> {
                                    notice = "Unable to open registration" to "This event has an unsupported registration type. Please contact the event host."
                                    requestFinished = true
                                }
                            }
                        }
                    },
                    onFailure = { error ->
                        notice = "Unable to open registration" to
                            (error.message ?: "We couldn't load this event's registration options. Please try again.")
                        requestFinished = true
                    },
                )
        }

        FlowLoadingScreen(
            step = 1,
            onBack = { navController.popBackStack() },
            onExitModule = { navController.popBackStack() },
            title = "Event Registration",
            loadingLabel = "Checking registration options",
        )
        if (requestFinished && notice != null) {
            EventRegistrationNoticeDialog(
                title = notice!!.first,
                message = notice!!.second,
                onDismiss = { navController.popBackStack() },
            )
        }
    }

    composable(
        route = CREATE_POST_ROUTE,
        arguments = listOf(
            navArgument("postType") {
                type = NavType.StringType
            },
            navArgument("visibilityScope") {
                type = NavType.StringType
                defaultValue = VisibilityScope.PUBLIC.name
            },
            navArgument("visibilityValue") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("initialEventId") {
                type = NavType.IntType
                defaultValue = -1
            }
        )
    ) { backStackEntry ->
        val initialPostType =
            backStackEntry.arguments?.getString("postType") ?: "GENERAL"
        val rawVisibilityScope = backStackEntry.arguments?.getString("visibilityScope")
        val visibilityScope = when {
            rawVisibilityScope == null -> VisibilityScope.PUBLIC
            rawVisibilityScope.isBlank() -> null
            else -> runCatching { VisibilityScope.valueOf(rawVisibilityScope) }
                .getOrDefault(VisibilityScope.PUBLIC)
        }
        val visibilityValue = backStackEntry.arguments?.getString("visibilityValue")?.takeIf(String::isNotBlank)
        val initialEventId = backStackEntry.arguments?.getInt("initialEventId")?.takeIf { it > 0 }

        CreatePostScreen(
            initialPostType = initialPostType,
            initialEventId = initialEventId,
            visibilityConfiguration = VisibilityApiConfiguration(visibilityScope, visibilityValue),
            onBackClick = { navController.popBackStack() },
            onPostCreated = {
                navController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.let { state ->
                        state[POST_REFRESH_KEY] =
                            (state.get<Int>(POST_REFRESH_KEY) ?: 0) + 1
                    }

                navController.popBackStack()
            }
        )
    }

    composable(
        route = EDIT_POST_ROUTE,
        arguments = listOf(navArgument("postId") { type = NavType.IntType })
    ) { backStackEntry ->
        val postId = backStackEntry.arguments?.getInt("postId")
        if (postId != null) {
            CreatePostScreen(
                editPostId = postId,
                onBackClick = { navController.popBackStack() },
                onPostCreated = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.let { state ->
                            state[POST_REFRESH_KEY] = (state.get<Int>(POST_REFRESH_KEY) ?: 0) + 1
                        }
                    navController.popBackStack()
                }
            )
        }
    }

    composable(
        route = POST_DETAIL_ROUTE,
        arguments = listOf(navArgument("postType") { type = NavType.StringType })
    ) { backStackEntry ->
        val refreshTrigger by backStackEntry.savedStateHandle
            .getStateFlow(POST_REFRESH_KEY, 0)
            .collectAsState()
        val postId = backStackEntry.arguments
            ?.getString("postId")
            ?.toIntOrNull()
        val postType = backStackEntry.arguments?.getString("postType") ?: "GENERAL"

        if (postId != null) {
            PostDetailScreen(
                postId = postId,
                initialPostType = postType,
                refreshTrigger = refreshTrigger,
                onBackClick = {
                    navController.previousBackStackEntry?.savedStateHandle?.let { state ->
                        state[POST_REFRESH_KEY] = (state.get<Int>(POST_REFRESH_KEY) ?: 0) + 1
                    }
                    navController.popBackStack()
                },
                onEditPost = { id -> navController.navigate("edit_post/$id") },
                onCurrentUserProfileClick = {
                    SessionManager.getAuthenticatedUserId()?.let { userId ->
                        navController.navigateToUserProfile(userId)
                    }
                },
                onUserProfileClick = { userId -> navController.navigateToUserProfile(userId) }
            )
        }
    }
}

private fun NavGraphBuilder.feedDestination(
    route: String,
    initialTab: Int,
    navController: NavController,
    profileUserIdArgument: String? = null
) {
    composable(
        route = route,
        arguments = profileUserIdArgument?.let { argumentName ->
            listOf(navArgument(argumentName) { type = NavType.IntType })
        } ?: emptyList()
    ) { backStackEntry ->
        val profileUserId = profileUserIdArgument?.let { argumentName ->
            backStackEntry.arguments?.getInt(argumentName)
        }
        val refreshTrigger by backStackEntry.savedStateHandle
            .getStateFlow(POST_REFRESH_KEY, 0)
            .collectAsState()
        val registrationClosed by backStackEntry.savedStateHandle
            .getStateFlow(com.example.campusconnect.feature.map.REGISTRATION_CLOSED_RESULT_KEY, false)
            .collectAsState()

        GeneralFeedScreen(
            initialTab = initialTab,
            profileUserId = profileUserId,
            refreshTrigger = refreshTrigger,
            onBackClick = { navController.popBackStack() },
            onPostClick = { postId, postType ->
                navController.navigate("post_detail/$postId/$postType")
            },
            onCreatePostClick = { postType, visibility ->
                val encodedValue = Uri.encode(visibility.value.orEmpty())
                navController.navigate(
                    "$CREATE_POST_ROUTE_BASE/$postType?visibilityScope=${visibility.scope?.name.orEmpty()}&visibilityValue=$encodedValue"
                )
            },
            onRegisterEventClick = { eventId ->
                navController.navigate("registration_bootstrap/$eventId")
            },
            onEditPostClick = { postId -> navController.navigate("edit_post/$postId") },
            onUserProfileClick = { userId -> navController.navigateToUserProfile(userId) }
        )
        if (registrationClosed) {
            EventRegistrationNoticeDialog(
                title = "Registration Closed",
                message = "Registration for this event has ended. You can no longer register.",
                onDismiss = {
                    backStackEntry.savedStateHandle[com.example.campusconnect.feature.map.REGISTRATION_CLOSED_RESULT_KEY] = false
                },
            )
        }
    }
}

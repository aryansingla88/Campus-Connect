package com.example.campusconnect.feature.registrations

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campusconnect.feature.registrations.model.RegistrationQuickFields
import com.example.campusconnect.feature.registrations.model.RegistrationSession
import com.example.campusconnect.feature.registrations.model.ParticipationMode
import com.example.campusconnect.feature.registrations.model.UserRegistrationStep
import com.example.campusconnect.feature.registrations.model.RegistrationResponseItem
import com.example.campusconnect.feature.registrations.model.RegistrationResponseType
import com.example.campusconnect.feature.registrations.model.RegistrationResponseStatus
import com.example.campusconnect.feature.registrations.model.SubmissionReceipt
import com.example.campusconnect.feature.registrations.ui.screens.RegistrationSuccessScreen
import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.feature.registrations.viewmodel.PortalState
import com.example.campusconnect.feature.registrations.ui.screens.TeamPortalScreen
import com.example.campusconnect.feature.registrations.ui.screens.RegistrationResponseDetailScreen
import com.example.campusconnect.feature.registrations.viewmodel.RegistrationFormViewModel
import com.example.campusconnect.feature.registrations.viewmodel.RegistrationResponsesViewModel
import com.example.campusconnect.feature.registrations.viewmodel.RegistrationConfigViewModel
import com.example.campusconnect.feature.registrations.viewmodel.OrganizerRegistrationWorkflowViewModel
import com.example.campusconnect.feature.registrations.ui.screens.FormBuilderScreen
import com.example.campusconnect.feature.registrations.ui.screens.RegistrationSetupScreen
import com.example.campusconnect.feature.registrations.ui.screens.RegistrationResponsesScreen
import com.example.campusconnect.feature.registrations.ui.screens.TeamQuestionsScreen
import com.example.campusconnect.feature.registrations.model.QuestionScope
import com.example.campusconnect.feature.profile.navigateToUserProfile
import com.example.campusconnect.feature.registrations.ui.flows.UserRegistrationFlow

fun NavGraphBuilder.RegistrationNav(
    navController: NavController,
) {

    // Participant entry point from event previews. Keep registration state scoped to
    // the selected event while switching between the details and submission stages.
    composable(
        route = "user_registration/{eventId}",
        arguments = listOf(navArgument("eventId") { type = NavType.IntType }),
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        val registrationViewModel: com.example.campusconnect.feature.registrations.viewmodel.ParticipantRegistrationViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.userRegistrationViewModelFactory,
        )
        ParticipantRegistrationHost(
            eventId = eventId,
            navController = navController,
            viewModel = registrationViewModel,
        )
    }

    // Existing submitted registration: reuse the standard success screen and its actions.
    composable(
        route = "existing_registration_success/{eventId}",
        arguments = listOf(navArgument("eventId") { type = NavType.IntType }),
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        var loading by remember(backStackEntry) { mutableStateOf(true) }
        var error by remember(backStackEntry) { mutableStateOf<String?>(null) }
        var receipt by remember(backStackEntry) { mutableStateOf<SubmissionReceipt?>(null) }
        var hasTeam by remember(backStackEntry) { mutableStateOf(false) }

        LaunchedEffect(eventId) {
            runCatching { RetrofitClient.registrationApi.getParticipantRegistration(eventId) }
                .fold(
                    onSuccess = { response ->
                        val body = response.body()
                        val data = body?.data
                        if (response.isSuccessful && body?.success == true && data?.registrationId != null && data.canResume != true) {
                            val displayStatus = when (data.status?.uppercase()) {
                                "CONFIRMED" -> "Confirmed"
                                "WAITLISTED" -> "Pending Review"
                                "REJECTED" -> "Rejected"
                                else -> data.status ?: "Submitted"
                            }
                            receipt = SubmissionReceipt("#${data.registrationId}", displayStatus, data.registrationId)
                            hasTeam = data.teamId != null
                        } else {
                            error = body?.message ?: "Your submitted registration could not be found."
                        }
                        loading = false
                    },
                    onFailure = { throwable ->
                        error = throwable.message ?: "Could not load your registration."
                        loading = false
                    },
                )
        }

        when {
            loading -> androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            }
            error != null -> androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    androidx.compose.material3.Text(error!!)
                    androidx.compose.material3.TextButton(onClick = { navController.popBackStack() }) {
                        androidx.compose.material3.Text("Back to event")
                    }
                }
            }
            receipt != null -> RegistrationSuccessScreen(
                eventName = "Event #$eventId",
                receipt = receipt!!,
                onViewRegistration = { navController.navigate("my_registration_detail/$eventId") },
                onViewTeamPortal = if (hasTeam) ({ navController.navigate("registered_team_portal/$eventId") }) else null,
                onBackToEvent = { navController.popBackStack() },
            )
        }
    }

    // Participant's own full response, opened from the event preview Check action.
    composable(
        route = "my_registration_detail/{eventId}",
        arguments = listOf(navArgument("eventId") { type = NavType.IntType }),
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        val responseViewModel: RegistrationResponsesViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.registrationResponsesViewModelFactory,
        )
        val responseState by responseViewModel.listState.collectAsState()
        var registrationId by remember(backStackEntry) { mutableStateOf<Int?>(null) }
        var loadingError by remember(backStackEntry) { mutableStateOf<String?>(null) }
        var loading by remember(backStackEntry) { mutableStateOf(true) }

        LaunchedEffect(eventId) {
            RegistrationDependencies.registrationRepository.getRegistration(eventId).fold(
                onSuccess = { snapshot ->
                    val id = snapshot.registrationId
                    val status = when (snapshot.status?.uppercase()) {
                        "CONFIRMED" -> RegistrationResponseStatus.CONFIRMED
                        "WAITLISTED" -> RegistrationResponseStatus.WAITLISTED
                        else -> RegistrationResponseStatus.UNKNOWN
                    }
                    if (id == null || status == RegistrationResponseStatus.UNKNOWN) {
                        loadingError = "Your completed registration could not be found."
                    } else {
                        registrationId = id
                        if (snapshot.teamId == null) {
                            responseViewModel.loadOwnSoloRegistration(eventId, id, status)
                        } else {
                            responseViewModel.loadOwnTeamRegistration(eventId, id, status)
                        }
                    }
                    loading = false
                },
                onFailure = { error ->
                    loadingError = error.message ?: "Could not load your registration."
                    loading = false
                },
            )
        }

        when {
            loading -> androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { androidx.compose.material3.CircularProgressIndicator() }
            }
            loadingError != null -> androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    androidx.compose.material3.Text(loadingError!!)
                    androidx.compose.material3.TextButton(onClick = { navController.popBackStack() }) {
                        androidx.compose.material3.Text("Back")
                    }
                }
            }
            registrationId != null -> RegistrationResponseDetailScreen(
                eventId = eventId,
                registrationId = registrationId!!,
                response = responseState.registrations.firstOrNull(),
                viewModel = responseViewModel,
                onBack = { navController.popBackStack() },
                loadDetailsOnEnter = false,
                onNavigateToProfile = { userId -> navController.navigateToUserProfile(userId) },
            )
        }
    }

    // Existing participant registration entry. Reuse the same host so the
    // ViewModel initializes through the supported registration flow API.
    composable(
        route = "registered_team_portal/{eventId}",
        arguments = listOf(navArgument("eventId") { type = NavType.IntType }),
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        val responseViewModel: RegistrationResponsesViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.registrationResponsesViewModelFactory,
        )
        val teamViewModel: com.example.campusconnect.feature.registrations.viewmodel.TeamPortalViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.teamPortalViewModelFactory,
        )
        val teamState by teamViewModel.state.collectAsState()
        val responseList by responseViewModel.listState.collectAsState()
        var registrationId by remember(backStackEntry) { mutableStateOf<Int?>(null) }
        var teamMode by remember(backStackEntry) { mutableStateOf(false) }
        var loadingError by remember(backStackEntry) { mutableStateOf<String?>(null) }
        var loading by remember(backStackEntry) { mutableStateOf(true) }

        LaunchedEffect(eventId) {
            RegistrationDependencies.registrationRepository.getRegistration(eventId).fold(
                onSuccess = { snapshot ->
                    val id = snapshot.registrationId
                    if (id == null || snapshot.status != "CONFIRMED") {
                        loadingError = "Your confirmed registration could not be found."
                    } else {
                        registrationId = id
                        if (snapshot.teamId == null) {
                            teamMode = false
                            responseViewModel.loadOwnSoloRegistration(eventId, id)
                        } else {
                            teamMode = true
                            teamViewModel.open(
                                RegistrationSession(
                                    eventId = eventId,
                                    registrationId = id,
                                    mode = ParticipationMode.CREATE_TEAM,
                                    teamId = snapshot.teamId,
                                    progress = UserRegistrationStep.TEAM_PORTAL,
                                )
                            )
                        }
                    }
                    loading = false
                },
                onFailure = { error ->
                    loadingError = error.message ?: "Could not load your registration."
                    loading = false
                },
            )
        }

        when {
            loading -> androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { androidx.compose.material3.CircularProgressIndicator() }
            }
            loadingError != null -> androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Column(
                    androidx.compose.ui.Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    androidx.compose.material3.Text(loadingError!!)
                    androidx.compose.material3.TextButton(onClick = { navController.popBackStack() }) {
                        androidx.compose.material3.Text("Back to event")
                    }
                }
            }
            !teamMode && registrationId != null -> RegistrationResponseDetailScreen(
                eventId = eventId,
                registrationId = registrationId!!,
                response = responseList.registrations.firstOrNull(),
                viewModel = responseViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToProfile = { userId -> navController.navigateToUserProfile(userId) },
            )
            teamMode -> TeamPortalScreen(
                portal = teamState.portal,
                query = teamState.query,
                onQueryChange = teamViewModel::onQueryChange,
                tagFilter = teamState.tagFilter,
                onTagFilterChange = teamViewModel::onTagFilterChange,
                requestedTeamIds = teamState.requestedTeamIds,
                pendingTeamIds = teamState.pendingTeamIds,
                respondedInviteIds = teamState.respondedInviteIds,
                pendingInviteIds = teamState.pendingInviteIds,
                pendingJoinRequestIds = teamState.pendingJoinRequestIds,
                pendingInviteSendIds = teamState.pendingInviteSendIds,
                inviteCandidateQuery = teamState.inviteCandidateQuery,
                searchingInviteCandidates = teamState.searchingInviteCandidates,
                onInviteCandidateQueryChange = teamViewModel::onInviteCandidateQueryChange,
                onRequestToJoin = { team -> teamViewModel.requestToJoin(team) },
                onInviteResponse = { invite, accept -> teamViewModel.respondToInvite(invite, accept) },
                onJoinRequestResponse = { request, accept -> teamViewModel.respondToJoinRequest(request.requestId, accept) },
                onInviteCandidate = { candidate -> teamViewModel.inviteParticipant(candidate.registrationId) },
                onContinueWithTeam = {},
                onRetry = teamViewModel::refresh,
                transientError = teamState.transientError,
                onErrorShown = teamViewModel::consumeError,
                onBack = { navController.popBackStack() },
                onExitModule = { navController.popBackStack() },
                onGoToMap = { navController.popBackStack() },
                onDeleteTeam = {},
                onViewProfile = { userId -> navController.navigateToUserProfile(userId) },
                onViewTeamResponse = {
                    val id = registrationId
                    if (id != null) navController.navigate("team_registration_response/$eventId/$id")
                },
                cancellingTeamRequestIds = teamState.cancellingTeamRequestIds,
                onCancelJoinRequest = { team ->
                    teamViewModel.cancelJoinRequest(team.id)
                },
            )
        }
    }

    composable(
        route = "registration_setup/{eventId}",
        arguments = listOf(
            navArgument("eventId") {
                type = NavType.IntType
            }
        ),
    ) { backStackEntry ->

        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        val eventName = navController.previousBackStackEntry
            ?.savedStateHandle?.get<String>("registration_event_name") ?: "Event #$eventId"
        val eventPublished = navController.previousBackStackEntry
            ?.savedStateHandle?.get<Boolean>("registration_event_published") ?: false
        backStackEntry.savedStateHandle.set("registration_event_name", eventName)
        backStackEntry.savedStateHandle.set("registration_event_published", eventPublished)
        val configViewModel: RegistrationConfigViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.registrationConfigViewModelFactory,
        )
        val formViewModel = rememberFormViewModel(navController, backStackEntry)
        val configState by configViewModel.state.collectAsState()
        val formState by formViewModel.builderState.collectAsState()
        val workflow: OrganizerRegistrationWorkflowViewModel = viewModel(
            viewModelStoreOwner = remember(backStackEntry) {
                runCatching { navController.getBackStackEntry("registration_setup/{eventId}") }.getOrDefault(backStackEntry)
            },
            factory = RegistrationDependencies.organizerRegistrationWorkflowViewModelFactory,
        )
        val workflowState by workflow.state.collectAsState()
        LaunchedEffect(eventId) {
            configViewModel.load(eventId)
            formViewModel.load(eventId)
        }

        RegistrationSetupScreen(
            eventName = eventName,
            isPublished = eventPublished,
            initialSettings = configState.settings,
            isLoading = configState.loading,
            isSaving = configState.saving || configState.publishing || workflowState.saving,
            publishError = workflowState.error ?: configState.publishError ?: configState.error ?: formState.error,
            loadFailed = configState.loadFailed || (!formState.loaded && formState.error != null),
            publishSucceeded = workflowState.saved && configState.publishSucceeded,
            questionsLoaded = formState.loaded,
            hasRegistrationQuestions = formState.questions.isNotEmpty(),
            questionsLoading = formState.loading,
            onRetryLoad = {
                if (configState.loadFailed) configViewModel.retryLoad()
                if (!formState.loaded && formState.error != null) formViewModel.load(eventId)
            },
            onSettingsChange = configViewModel::updateSettings,

            onBack = {
                navController.popBackStack()
            },

            onContinue = { settings ->
                configViewModel.updateSettings(settings)
                navController.navigateToFormBuilder(eventId)
            },

            onPublish = { settings ->
                configViewModel.updateSettings(settings)
                workflow.publishAfterSave(configViewModel, formViewModel, eventId) { saved ->
                    if (saved) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            "registration_setup_published_event_id", eventId
                        )
                        navController.popBackStack()
                    } else {
                        configViewModel.markPublishedSaveFailed()
                    }
                }
            },


            onTeamQuestions = { settings ->
                configViewModel.updateSettings(settings)
                navController.navigateToTeamQuestions(eventId)
            },

            onViewResponses = {
                navController.navigateToRegistrationResponses(eventId)
            },
        )
    }


    composable(
        route = "team_questions/{eventId}",
        arguments = listOf(
            navArgument("eventId") {
                type = NavType.IntType
            }
        ),
    ) { backStackEntry ->

        val eventId =
            backStackEntry.arguments?.getInt("eventId")
                ?: return@composable

        val header = registrationHeader(navController, backStackEntry, eventId)

        val formViewModel = rememberFormViewModel(navController, backStackEntry)
        val formsState by formViewModel.state.collectAsState()
        val teamFields by formViewModel.teamFields.collectAsState()
        val individualFields by formViewModel.individualFields.collectAsState()
        val configViewModel = rememberRegistrationConfigViewModel(navController, backStackEntry)
        val configState by configViewModel.state.collectAsState()
        val workflow: OrganizerRegistrationWorkflowViewModel = viewModel(
            viewModelStoreOwner = remember(backStackEntry) {
                runCatching { navController.getBackStackEntry("registration_setup/{eventId}") }.getOrDefault(backStackEntry)
            },
            factory = RegistrationDependencies.organizerRegistrationWorkflowViewModelFactory,
        )
        val workflowState by workflow.state.collectAsState()
        val formState by formViewModel.builderState.collectAsState()
        LaunchedEffect(eventId) { formViewModel.load(eventId) }
        TeamQuestionsScreen(
            eventName = header.eventName,
            isPublished = header.isPublished,
            fields = teamFields.filter { it.scope == QuestionScope.TEAM },
            onFieldsChange = formViewModel::setTeamFields,
            movableQuestions = individualFields.filter { it.scope == QuestionScope.INDIVIDUAL },
            onMoveQuestions = formViewModel::moveToTeam,
            onPublish = { _ -> workflow.saveFormChanges(configViewModel, formViewModel, eventId) },
            onBack = { navController.popBackStack() },
            isLoading = formsState.loading || configState.loading,
            isLoaded = formsState.loaded,
            isSaving = formsState.saving || configState.saving || workflowState.saving,
            saveError = workflowState.error ?: formState.error ?: configState.error ?: formsState.error,
            saveSucceeded = workflowState.saved,
            onRetry = {
                when {
                    configState.loadFailed -> configViewModel.retryLoad()
                    !formsState.loaded -> formViewModel.retry(eventId)
                    else -> workflow.saveFormChanges(configViewModel, formViewModel, eventId)
                }
            },
        )
    }

    composable(
        route = "registration_responses/{eventId}",
        arguments = listOf(
            navArgument("eventId") {
                type = NavType.IntType
            }
        ),
    ) { backStackEntry ->

        val eventId =
            backStackEntry.arguments?.getInt("eventId")
                ?: return@composable

        val header = registrationHeader(navController, backStackEntry, eventId)
        val responsesViewModel: RegistrationResponsesViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.registrationResponsesViewModelFactory,
        )
        RegistrationResponsesScreen(
            eventId = eventId,
            eventName = header.eventName,
            isPublished = header.isPublished,
            viewModel = responsesViewModel,
            onRefresh = { responsesViewModel.loadRegistrations(eventId, force = true) },
            onBack = { navController.popBackStack() },
            onNavigateToProfile = { userId -> navController.navigateToUserProfile(userId) },
            onFullResponse = { response ->
                navController.navigateToRegistrationResponseDetail(eventId, response.id)
            },
        )
    }

    composable(
        route = "registration_response_detail/{eventId}/{registrationId}",
        arguments = listOf(
            navArgument("eventId") { type = NavType.IntType },
            navArgument("registrationId") { type = NavType.IntType },
        ),
    ) { backStackEntry ->

        val registrationId =
            backStackEntry.arguments?.getInt("registrationId")
                ?: return@composable
        val eventId = backStackEntry.arguments?.getInt("eventId")
            ?: return@composable

        // Reuse list state when opened from the responses list. Participants can
        // also open this destination directly, in which case the detail owns its
        // ViewModel and loads the same response data without inserting the list.
        val listEntry = remember(backStackEntry, eventId) {
            runCatching {
                navController.getBackStackEntry("registration_responses/{eventId}")
            }.getOrNull()?.takeIf { entry ->
                entry.arguments?.getInt("eventId") == eventId
            }
        }
        val viewModel: RegistrationResponsesViewModel = viewModel(
            viewModelStoreOwner = listEntry ?: backStackEntry,
            factory = RegistrationDependencies.registrationResponsesViewModelFactory,
        )
        LaunchedEffect(eventId, listEntry) {
            if (listEntry == null) viewModel.loadRegistrations(eventId)
        }
        val listState by viewModel.listState.collectAsState()
        val response = listState.registrations.firstOrNull { it.id == registrationId }

        RegistrationResponseDetailScreen(
            eventId = eventId,
            registrationId = registrationId,
            response = response,
            viewModel = viewModel,
            onBack = { navController.popBackStack() },
            onNavigateToProfile = { userId -> navController.navigateToUserProfile(userId) },
        )
    }

    composable(
        route = "team_registration_response/{eventId}/{registrationId}",
        arguments = listOf(
            navArgument("eventId") { type = NavType.IntType },
            navArgument("registrationId") { type = NavType.IntType },
        ),
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getInt("eventId") ?: return@composable
        val registrationId = backStackEntry.arguments?.getInt("registrationId") ?: return@composable
        val responseViewModel: RegistrationResponsesViewModel = viewModel(
            viewModelStoreOwner = backStackEntry,
            factory = RegistrationDependencies.registrationResponsesViewModelFactory,
        )
        LaunchedEffect(eventId, registrationId) {
            responseViewModel.loadOwnTeamRegistration(eventId, registrationId)
        }
        val responseState by responseViewModel.listState.collectAsState()
        RegistrationResponseDetailScreen(
            eventId = eventId,
            registrationId = registrationId,
            response = responseState.registrations.firstOrNull(),
            viewModel = responseViewModel,
            onBack = { navController.popBackStack() },
            loadDetailsOnEnter = false,
            onNavigateToProfile = { userId -> navController.navigateToUserProfile(userId) },
        )
    }

    composable(
        route = "form_builder/{eventId}",
        arguments = listOf(
            navArgument("eventId") {
                type = NavType.IntType
            }
        ),
    ) { backStackEntry ->

        val eventId =
            backStackEntry.arguments?.getInt("eventId")
                ?: return@composable

        val header = registrationHeader(navController, backStackEntry, eventId)

        val formViewModel = rememberFormViewModel(navController, backStackEntry)
        val formsState by formViewModel.state.collectAsState()
        val fields by formViewModel.individualFields.collectAsState()
        val configViewModel = rememberRegistrationConfigViewModel(navController, backStackEntry)
        val configState by configViewModel.state.collectAsState()
        LaunchedEffect(eventId) { formViewModel.load(eventId) }
        val workflow: OrganizerRegistrationWorkflowViewModel = viewModel(
            viewModelStoreOwner = remember(backStackEntry) {
                runCatching { navController.getBackStackEntry("registration_setup/{eventId}") }.getOrDefault(backStackEntry)
            },
            factory = RegistrationDependencies.organizerRegistrationWorkflowViewModelFactory,
        )
        val workflowState by workflow.state.collectAsState()
        val formState by formViewModel.builderState.collectAsState()
        FormBuilderScreen(
            eventId = eventId,
            eventName = header.eventName,
            isPublished = header.isPublished,
            fields = fields.filter { it.scope == QuestionScope.INDIVIDUAL },
            onFieldsChange = formViewModel::setIndividualFields,

            onPublish = { _ -> workflow.saveFormChanges(configViewModel, formViewModel, eventId) },

            isLoading = formsState.loading || configState.loading,
            isLoaded = formsState.loaded,
            isSaving = formsState.saving || configState.saving || workflowState.saving,
            saveError = workflowState.error ?: formState.error ?: configState.error ?: formsState.error,
            saveSucceeded = workflowState.saved,
            initialQuickFieldIds = RegistrationQuickFields.ids(configState.settings.quickFieldMask),
            onQuickFieldsChanged = { ids -> configViewModel.updateQuickFields(RegistrationQuickFields.mask(ids)) },
            onRetry = {
                when {
                    configState.loadFailed -> configViewModel.retryLoad()
                    !formsState.loaded -> formViewModel.retry(eventId)
                    else -> workflow.saveFormChanges(configViewModel, formViewModel, eventId)
                }
            },

            onBack = {
                navController.popBackStack()
            },
        )
    }
}

@Composable
private fun ParticipantRegistrationHost(
    eventId: Int,
    navController: NavController,
    viewModel: com.example.campusconnect.feature.registrations.viewmodel.ParticipantRegistrationViewModel,
) {
    val leaveFlow: () -> Unit = { navController.popBackStack() }
    UserRegistrationFlow(
        eventId = eventId,
        onExit = leaveFlow,
        onRegistrationClosed = {
            navController.previousBackStackEntry?.savedStateHandle?.set(
                com.example.campusconnect.feature.map.REGISTRATION_CLOSED_RESULT_KEY,
                true
            )
            leaveFlow()
        },
        viewModel = viewModel,
        onViewRegistration = { viewModel.resumeSubmission(); leaveFlow() },
        onViewProfile = { userId -> navController.navigateToUserProfile(userId) },
        onViewTeamResponse = {
            val teamRegistrationId = viewModel.state.value.session?.registrationId
            if (teamRegistrationId != null) navController.navigate("team_registration_response/$eventId/$teamRegistrationId")
        },
        onBackToEvent = leaveFlow,
        onGoToMap = leaveFlow,
    )
}

/**
 * Both builders share one [RegistrationFormViewModel], scoped to the setup screen's
 * back-stack entry (falling back to the current entry if setup isn't on the stack).
 */
@Composable
private fun rememberFormViewModel(
    navController: NavController,
    entry: NavBackStackEntry,
): RegistrationFormViewModel {
    val owner = remember(entry) {
        runCatching { navController.getBackStackEntry("registration_setup/{eventId}") }.getOrDefault(entry)
    }
    return viewModel(
        viewModelStoreOwner = owner,
        factory = RegistrationDependencies.registrationFormViewModelFactory,
    )
}

private data class RegistrationHeader(val eventName: String, val isPublished: Boolean)

private fun registrationHeader(
    navController: NavController,
    entry: NavBackStackEntry,
    eventId: Int,
): RegistrationHeader {
    val owner = runCatching { navController.getBackStackEntry("registration_setup/{eventId}") }
        .getOrDefault(entry)
    return RegistrationHeader(
        eventName = owner.savedStateHandle.get<String>("registration_event_name") ?: "Event #$eventId",
        isPublished = owner.savedStateHandle.get<Boolean>("registration_event_published") ?: false,
    )
}

@Composable
private fun rememberRegistrationConfigViewModel(
    navController: NavController,
    entry: NavBackStackEntry,
): RegistrationConfigViewModel {
    val owner = remember(entry) {
        runCatching { navController.getBackStackEntry("registration_setup/{eventId}") }.getOrDefault(entry)
    }
    return viewModel(
        viewModelStoreOwner = owner,
        factory = RegistrationDependencies.registrationConfigViewModelFactory,
    )
}

fun NavController.navigateToRegistrationSetup(eventId: Int) {
    navigate("registration_setup/$eventId")
}

fun NavController.navigateToFormBuilder(eventId: Int) {
    navigate("form_builder/$eventId")
}

fun NavController.navigateToTeamQuestions(eventId: Int) {
    navigate("team_questions/$eventId")
}

fun NavController.navigateToRegistrationResponses(eventId: Int) {
    navigate("registration_responses/$eventId")
}

fun NavController.navigateToRegistrationResponseDetail(eventId: Int, registrationId: Int) {
    navigate("registration_response_detail/$eventId/$registrationId")
}


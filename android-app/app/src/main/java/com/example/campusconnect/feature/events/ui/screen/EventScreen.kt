package com.example.campusconnect.feature.events.ui.screen

import android.os.Build
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusconnect.feature.events.model.Event
import com.example.campusconnect.feature.events.model.EventFilter
import com.example.campusconnect.feature.events.model.EventStatus
import com.example.campusconnect.feature.events.ui.components.BackButton
import com.example.campusconnect.feature.events.ui.components.CreateEventButton
import com.example.campusconnect.feature.events.ui.components.MapViewButton
import com.example.campusconnect.feature.events.ui.components.ModeToggle
import com.example.campusconnect.feature.events.ui.dialog.DeleteEventDialog
import com.example.campusconnect.feature.events.ui.dialog.EventAccessDialog
import com.example.campusconnect.feature.events.ui.dialog.EventCreateDialog
import com.example.campusconnect.feature.events.ui.drawer.EventHistoryDrawer
import com.example.campusconnect.feature.events.ui.drawer.EventParticipantsDrawer
import com.example.campusconnect.feature.events.ui.preview.EventPreviewSheet
import com.example.campusconnect.feature.events.viewmodel.EventViewModel
import com.example.campusconnect.feature.map.mapengine.MapCalibration
import com.example.campusconnect.feature.map.mapengine.MapView
import com.example.campusconnect.feature.map.mapengine.model.MapMarkerItem
import com.example.campusconnect.feature.map.mapengine.model.MarkerType
import com.example.campusconnect.feature.map.mapengine.rendering.MarkerCanvasPainter
import com.example.campusconnect.feature.map.mapengine.rendering.StandardMarkerPainter
import com.example.campusconnect.feature.map.mapengine.viewport.DEFAULT_ZOOM
import com.example.campusconnect.feature.map.mapengine.viewport.MAP_IMAGE_HEIGHT
import com.example.campusconnect.feature.map.mapengine.viewport.MAP_IMAGE_WIDTH
import com.example.campusconnect.feature.map.mapengine.viewport.rememberMapViewportState
import kotlinx.coroutines.delay

private data class EventMapMarker(
    override val id: String,
    override val x: Float,
    override val y: Float,
    override val label: String,
    override val isSelected: Boolean,
    val priority: Int,
    val isPendingPublication: Boolean
) : MapMarkerItem {
    override val type: MarkerType = MarkerType.EVENT
}

private object ManageEventMarkerPainter : MarkerCanvasPainter<EventMapMarker> {
    override fun DrawScope.drawMarker(
        marker: EventMapMarker,
        screenX: Float,
        screenY: Float,
        zoom: Float,
        showLabel: Boolean
    ) {
        with(StandardMarkerPainter) {
            drawMarker(marker, screenX, screenY, zoom, showLabel)
        }

        if (marker.isPendingPublication) {
            val badgeRadius = 10.dp.toPx()
            val badgeCenter = Offset(
                // Sit over the pin's upper-right shoulder, overlapping the pin
                // instead of appearing as a separate floating marker.
                x = screenX + 13.dp.toPx(),
                y = screenY - 16.dp.toPx()
            )

            // White ring + red fill
            drawCircle(Color.White, radius = badgeRadius + 2.dp.toPx(), center = badgeCenter)
            drawCircle(Color(0xFFD32F2F), radius = badgeRadius, center = badgeCenter)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 14.dp.toPx()
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            // True vertical centring
            val fm = textPaint.fontMetrics
            val baseline = badgeCenter.y - (fm.ascent + fm.descent) / 2f
            drawContext.canvas.nativeCanvas.drawText("!", badgeCenter.x, baseline, textPaint)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.N)
@Composable
fun EventScreen(
    onBack: () -> Unit,
    onRegistration: (Event) -> Unit = {},
    onParticipantResponseClick: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToProfile: (Int) -> Unit = {},
    restoreAccessDialogEventId: Int? = null,
    onAccessDialogEventIdChange: (Int?) -> Unit = {},
    posterModeOpen: Boolean = false,
    onPosterModeOpenChange: (Boolean) -> Unit = {},
    isScreenVisible: Boolean = true,
    onChat: (Event) -> Unit = {},
) {


    val viewModel: EventViewModel = viewModel()

    val state by viewModel.uiState.collectAsState()
    val events by viewModel.displayedEvents.collectAsState()
    val eventFilter by viewModel.eventFilter.collectAsState()
    val liveHistory by viewModel.liveHistory.collectAsState()
    val upcomingHistory by viewModel.upcomingHistory.collectAsState()
    val pastHistory by viewModel.pastHistory.collectAsState()
    val medalCandidates by viewModel.medalCandidates.collectAsState()
    val activeIndex        by viewModel.activeEventIndex.collectAsState()
    val showPreview        by viewModel.showPreview.collectAsState()
    val isEditMode         by viewModel.isEditMode.collectAsState()
    val pendingDeleteEvent by viewModel.pendingDeleteEvent.collectAsState()

    var dialogKey           by remember { mutableStateOf(0) }
    var showDialog          by remember { mutableStateOf(false) }
    var isSelectingLocation by remember { mutableStateOf(false) }
    var wasEditMode         by remember { mutableStateOf(false) }

    var showAccessDialog    by remember { mutableStateOf(false) }
    var accessEvent         by remember { mutableStateOf<Event?>(null) }

    LaunchedEffect(restoreAccessDialogEventId, events, isScreenVisible) {
        if (!isScreenVisible) return@LaunchedEffect
        val eventId = restoreAccessDialogEventId ?: return@LaunchedEffect
        val restoredEvent = events.firstOrNull { it.id == eventId } ?: return@LaunchedEffect
        accessEvent = restoredEvent
        showAccessDialog = true
        // Promote a restored dialog ID back to the active state. Otherwise a
        // second profile visit has no active ID to save before navigating.
        onAccessDialogEventIdChange(eventId)
        viewModel.prefetchAccessUsers(eventId)
    }

    var showParticipants    by remember { mutableStateOf(false) }
    var showHistoryDrawer   by remember { mutableStateOf(false) }
    var previewBackRequest  by remember { mutableStateOf(0) }

    var toastMessage        by remember { mutableStateOf<String?>(null) }

    val mapViewportState = rememberMapViewportState(initialZoom = DEFAULT_ZOOM)

    val clubs by viewModel.clubs.collectAsState()
    val myClubs by viewModel.myClubs.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val eventPreviews by viewModel.eventPreviews.collectAsState()
    val accessUsersByEvent by viewModel.accessUsersByEvent.collectAsState()
    val participantTeams by viewModel.teams.collectAsState()
    val participantSolo by viewModel.soloParticipants.collectAsState()
    val participantsCount by viewModel.participantsCount.collectAsState()

    LaunchedEffect(showDialog) {
        if (showDialog) viewModel.loadMyClubs()
    }

    val eventMapMarkers = remember(events, activeIndex) {
        events.mapIndexedNotNull { index, event ->
            if (event.status == EventStatus.PAST) {
                return@mapIndexedNotNull null
            }

            val point = MapCalibration.converter.latLngToPoint(
                lat = event.latitude,
                lng = event.longitude
            )

            EventMapMarker(
                id = event.id.toString(),
                x = point.x,
                y = point.y,
                label = event.title,
                isSelected = index == activeIndex,
                priority = if (index == activeIndex) 2 else 0,
                isPendingPublication = event.isPendingPublication
            )
        }
    }


    // Only non-past events appear in the preview pager
    val filteredEvents = remember(events) {
        events.filter { it.status != EventStatus.PAST }
    }


    val filteredActiveIndex = remember(activeIndex, filteredEvents, events) {
        val activeEvent = events.getOrNull(activeIndex)
        if (activeEvent != null) filteredEvents.indexOf(activeEvent).coerceAtLeast(0)
        else 0
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) { delay(2000); toastMessage = null }
    }

    LaunchedEffect(showPreview, filteredEvents.getOrNull(filteredActiveIndex)?.id) {
        if (showPreview) {
            filteredEvents.getOrNull(filteredActiveIndex)?.let { event ->
                viewModel.prefetchAccessUsers(event.id)
            }
        }
    }

    LaunchedEffect(state.success) {
        if (state.success) {
            showDialog = false
            viewModel.resetForm()
            toastMessage = if (wasEditMode) "Event Updated Successfully"
            else             "Event Created Successfully"
        }
    }

    val deleteSuccess by viewModel.deleteSuccess.collectAsState()
    LaunchedEffect(deleteSuccess) {
        if (deleteSuccess) {
            toastMessage = "Event Deleted Successfully"
            viewModel.clearDeleteSuccess()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        MapView(
            modifier = Modifier.fillMaxSize(),
            viewportState = mapViewportState,
            markers = eventMapMarkers,
            markerPriority = { marker -> marker.priority },
            markerPainter = ManageEventMarkerPainter,
            initialFocusPosition = Offset(
                MAP_IMAGE_WIDTH / 2f,
                MAP_IMAGE_HEIGHT / 2f
            ),
            initialZoom = DEFAULT_ZOOM,
            onMarkerClick = { markerId ->
                if (!isSelectingLocation) {
                    val index = events.indexOfFirst { it.id.toString() == markerId }
                    if (index >= 0 && events[index].status != EventStatus.PAST) {
                        viewModel.onMarkerTapped(index)
                    }
                }
            },
            onMapTap = { mapX, mapY ->
                if (isSelectingLocation) {
                    val (latitude, longitude) =
                        MapCalibration.converter.pointToLatLng(mapX, mapY)

                    viewModel.setLocation(
                        lat = latitude,
                        lng = longitude
                    )

                    isSelectingLocation = false
                    showDialog = true
                }
            }
        )

        // ── TAP ANYWHERE HINT ─────────────────────────────────────────────────
        if (isSelectingLocation) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
                    .background(Color(0xFFFFF3E0), RoundedCornerShape(20.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    "Tap anywhere to place event",
                    color      = Color(0xFF2A2A2A),
                    fontWeight = FontWeight.Medium,
                    fontSize   = 16.sp
                )
            }
        }

        // ── TOP BAR ───────────────────────────────────────────────────────────
        if (!isSelectingLocation) {
            // Self / Shared toggles — centered
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .shadow(
                        elevation = 5.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color.Black.copy(alpha = 0.20f),
                        spotColor = Color.Black.copy(alpha = 0.20f)
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                ModeToggle(
                    text = "Mine",
                    icon = Icons.Default.Person,
                    selected = eventFilter == EventFilter.SELF,
                    onClick = {
                        viewModel.setEventFilter(EventFilter.SELF)
                    }
                )

                ModeToggle(
                    text = "Shared",
                    icon = Icons.Default.Group,
                    selected = eventFilter == EventFilter.SHARED,
                    onClick = {
                        viewModel.setEventFilter(EventFilter.SHARED)
                    }
                )
            }

            // Keep history available while the event preview is open.
            if (!showHistoryDrawer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 16.dp, end = 16.dp)
                        .size(46.dp)
                        .background(
                            color = Color(0xFFFF6F00),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            indication = null,
                            interactionSource = remember {
                                MutableInteractionSource()
                            }
                        ) {
                            viewModel.loadEventHistory()
                            showHistoryDrawer = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(2.dp)
                                    .background(Color.White, RoundedCornerShape(1.dp))
                            )
                        }
                    }
                }
            }
        }

        if (!isSelectingLocation) {
            BackButton (
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        // ── BOTTOM LEFT — View mode button ────────────────────────────────────
        if (!isSelectingLocation) {
            MapViewButton(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp),
                onClick = {
                    onPosterModeOpenChange(true)
                }
            )
        }

        // ── BOTTOM RIGHT — Create event button ────────────────────────────────
        if (!isSelectingLocation) {
            CreateEventButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                onClick = {
                    isSelectingLocation = true
                }
            )
        }

        // ── PREVIEW SHEET ─────────────────────────────────────────────────────
        if (showPreview && filteredEvents.isNotEmpty() && !isSelectingLocation) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
            ) {
                EventPreviewSheet(
                    events        = filteredEvents,
                    activeIndex   = filteredActiveIndex,
                    backRequest   = previewBackRequest,
                    onPageChanged = { index ->
                        val globalIndex = events.indexOf(filteredEvents.getOrNull(index))
                        if (globalIndex >= 0) viewModel.onPreviewPageChanged(globalIndex)
                        filteredEvents.getOrNull(index)?.let { event ->
                            viewModel.prefetchAccessUsers(event.id)
                        }
                        showParticipants = false
                    },
                    onClose       = {
                        showParticipants = false
                        viewModel.closePreview()
                    },
                    onEdit        = { event ->
                        viewModel.loadEventForEdit(event)
                        wasEditMode = true
                        dialogKey++
                        showDialog = true
                    },
                    onRegistration = { event ->
                        // Clear the high-z preview overlay before navigating so the
                        // participant registration loading state can render above it.
                        viewModel.closePreview()
                        onRegistration(event)
                    },
                    onChat         = onChat,
                    onAccess       = { event ->
                        accessEvent = event
                        onAccessDialogEventIdChange(event.id)
                        viewModel.prefetchAccessUsers(event.id)
                        showAccessDialog = true
                    },
                    onDelete       = { event -> viewModel.requestDelete(event) },
                    participantsOpen = showParticipants,
                    onParticipants = {
                        filteredEvents.getOrNull(filteredActiveIndex)?.let { event ->
                            viewModel.loadParticipants(event.id)
                            showParticipants = true
                        }
                    }
                )
            }
        }

        // ── PARTICIPANTS DRAWER ───────────────────────────────────────────────
        // Same window as the preview sheet (no Dialog) and always composed so the exit
        // animation plays. When closed it has no pointer handlers, so the sheet's
        // Edit / Access / Delete stay fully tappable.
        filteredEvents.getOrNull(filteredActiveIndex)?.let { currentEvent ->
            if (!isSelectingLocation && !showDialog) {
                Box(modifier = Modifier.fillMaxSize().zIndex(1.5f)) {
                    EventParticipantsDrawer(
                        event    = currentEvent,
                        teams    = participantTeams,
                        solo     = participantSolo,
                        total    = participantsCount,
                        isOpen   = showPreview && showParticipants,
                        onToggle = { showParticipants = false },
                        onUserClick = onNavigateToProfile,
                        onResponseClick = { registrationId ->
                            onParticipantResponseClick(currentEvent.id, registrationId)
                        }
                    )
                }
            }
        }

        // ── HISTORY DRAWER ────────────────────────────────────────────────────
        if (!isSelectingLocation && !showDialog) {
            Box(modifier = Modifier.fillMaxSize().zIndex(2f)) {
                EventHistoryDrawer(
                    isOpen = showHistoryDrawer,
                    onDismiss = { showHistoryDrawer = false },

                    liveEvents = liveHistory,
                    upcomingEvents = upcomingHistory,
                    pastEvents = pastHistory,

                    medals = viewModel.medals.collectAsState().value,

                    teams = viewModel.teams.collectAsState().value,

                    soloParticipants =
                        viewModel.soloParticipants.collectAsState().value,

                    medalCandidates =
                        medalCandidates,

                    onLoadMedals = { eventId: Int ->
                        viewModel.loadMedals(eventId)
                    },

                    onLoadParticipants = {
                        viewModel.loadParticipants(it)
                    },

                    onLoadMedalCandidates = {
                        viewModel.loadMedalCandidates(it)
                    },

                    onAwardMedal = { award ->
                        viewModel.awardMedal(award)
                    },

                    onRemoveMedal = { eventId, medalType ->
                        viewModel.removeMedal(
                            eventId,
                            medalType
                        )
                    },
                    onUserProfileClick = { userId ->
                        showHistoryDrawer = false
                        onNavigateToProfile(userId)
                    },
                )
            }
        }

        // ── TOAST ─────────────────────────────────────────────────────────────
        toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(3f)
                    .padding(bottom = 320.dp)
                    .background(Color(0xFFFFF3E0), RoundedCornerShape(20.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(msg, color = Color(0xFF2A2A2A), fontWeight = FontWeight.Medium, fontSize = 16.sp)
            }
        }

        // ── DELETE CONFIRMATION ───────────────────────────────────────────────
        pendingDeleteEvent?.let { event ->
            DeleteEventDialog(
                event     = event,
                onConfirm = viewModel::confirmDelete,
                onCancel  = viewModel::cancelDelete
            )
        }

        // Keep one back path for in-window overlays and the Events destination.
        // Modal dialogs still handle Back in their own platform window.
        BackHandler(
            enabled = isScreenVisible
        ) {
            when {
                posterModeOpen -> onPosterModeOpenChange(false)
                showHistoryDrawer -> showHistoryDrawer = false
                showPreview && showParticipants -> showParticipants = false
                showPreview -> previewBackRequest++
                else -> onBack()
            }
        }

        // ── ACCESS DIALOG ─────────────────────────────────────────────────────
        if (showAccessDialog && accessEvent != null) {
            EventAccessDialog(
                event = accessEvent!!,
                currentUserId = viewModel.currentUserId.collectAsState().value,
                onNavigateToProfile = onNavigateToProfile,

                users = accessEvent?.let { accessUsersByEvent[it.id] }.orEmpty(),

                searchResults = viewModel.searchResults.collectAsState().value,

                onSearch = { query ->
                    viewModel.searchAccessUsers(
                        accessEvent!!.id,
                        query
                    )
                },

                onGrantAccess = { userId ->
                    viewModel.grantAccess(
                        eventId = accessEvent!!.id,
                        userId = userId
                    )
                },

                onRevokeAccess = { userId ->
                    viewModel.revokeAccess(
                        eventId = accessEvent!!.id,
                        userId = userId
                    )
                },

                onDismiss = {
                    showAccessDialog = false
                    accessEvent = null
                    onAccessDialogEventIdChange(null)
                }
            )
        }

        // ── CREATE / EDIT DIALOG ──────────────────────────────────────────────
        if (showDialog) {
            Box(modifier = Modifier.zIndex(4f)) {
                key(dialogKey) {
                    EventCreateDialog(
                        state      = state,
                        isEditMode = isEditMode,
                        onTitleChange            = viewModel::updateTitle,
                        onDescriptionChange      = viewModel::updateDescription,
                        onDateChange             = viewModel::updateDate,
                        onVenueChange            = viewModel::updateVenue,
                        onStartTimeChange        = viewModel::updateStartTime,
                        onEndTimeChange          = viewModel::updateEndTime,
                        onPosterToggle           = viewModel::updatePosterEnabled,
                        onPosterImagePicked      = viewModel::updatePosterImage,
                        onClubChange             = viewModel::updateClub,
                        clubOptions = myClubs,
                        categoryOptions = categories,
                        onCategoryChange         = { name, id -> viewModel.updateCategory(name, id) },
                        onVisibilityConfigurationChange = viewModel::updateVisibilityConfiguration,
                        onRegistrationTypeChange = viewModel::updateRegistrationType,
                        onRegistrationLinkChange = viewModel::updateRegistrationLink,
                        onEditLocation = { showDialog = false; isSelectingLocation = true },
                        onDismiss = { wasEditMode = false; viewModel.resetForm(); showDialog = false },
                        onCreate  = { wasEditMode = false; viewModel.createEvent(createdBy = 1) },
                        onUpdate  = { wasEditMode = true; viewModel.updateEvent() }
                    )
                }

            }
        }

        // ── VIEW MODE OVERLAY ─────────────────────────────────────────────────  ← ADD HERE
        if (posterModeOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f)
            ) {
                PosterModeScreen(
                    events       = filteredEvents,
                    onBack       = { onPosterModeOpenChange(false) },
                    onRegister   = { },
                    onNotify     = { },
                    onOpenDetail = { onPosterModeOpenChange(false) },
                    showActionButtons = false,
                    categories = categories,
                    clubs = clubs,
                    eventPreviews = eventPreviews,
                    onLoadEventPreview = viewModel::loadEventPreview,
                    onHostClick = onNavigateToProfile,
                    stateKey = "manage_poster_mode"
                )
            }
        }
    }
}

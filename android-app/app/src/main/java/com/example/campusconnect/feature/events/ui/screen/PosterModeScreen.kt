@file:OptIn(ExperimentalFoundationApi::class)

package com.example.campusconnect.feature.events.ui.screen

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.core.session.AppAccessPolicy
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.feature.events.model.Event
import com.example.campusconnect.feature.map.model.MapEventInfo
import com.example.campusconnect.feature.map.model.HostInfo
import com.example.campusconnect.feature.metadata.clubs.Club
import com.example.campusconnect.feature.metadata.eventcategories.EventCategory
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

// ─── Theme ────────────────────────────────────────────────────────────────────
private val Orange       = Color(0xFFFF6F00)
private val OrangeLight  = Color(0xFFFFF3E0)
private val TextDark     = Color(0xFF1A1A1A)
private val TextMuted    = Color(0xFF888888)

// ─── PosterModeScreen ──────────────────────────────────────────────────────

/**
 * Full-screen poster mode triggered when the user taps the Visibility button.
 *
 * Features:
 *  • Circular fan-style HorizontalPager: right of the last poster wraps to the
 *    first, left of the first wraps to the last.
 *  • Overlapping cards: the active (center) poster visually overlaps the
 *    left/right neighbours via negative page spacing + zIndex stacking.
 *  • Blurred version of the same poster covers the map background
 *  • Search bar + filter icon at top
 *  • Register Now (orange filled) + Notify Me (outlined) at bottom
 *  • Expand/fullscreen button bottom-right (square icon, no info icon)
 *  • Registered / Notified states shown as filled light variants
 *  • Handles portrait and landscape posters: blurred bg fills gaps
 *
 * @param events         All live events to browse
 * @param onBack         Back arrow pressed
 * @param onRegister     Register Now tapped; [isRegistered] tracks state
 * @param onNotify       Notify Me tapped; [isNotified] tracks state
 * @param onOpenDetail   Expand/fullscreen square button tapped
 */
@Composable
fun PosterModeScreen(
    events: List<Event>,
    onBack: () -> Unit,
    onRegister: (Event) -> Unit = {},
    onNotify: (Event) -> Unit = {},
    onOpenDetail: (Event) -> Unit = {},
    showActionButtons: Boolean = true,
    categories: List<EventCategory> = emptyList(),
    clubs: List<Club> = emptyList(),
    eventPreviews: Map<Int, MapEventInfo> = emptyMap(),
    onLoadEventPreview: (Int) -> Unit = {},
    onHostClick: (Int) -> Unit = {},
    initialSelectedEventId: Int? = null,
    onSelectedEventIdChange: (Int?) -> Unit = {},
    stateKey: String = "poster_mode",
) {
    if (events.isEmpty()) {
        EmptyPosterMode(onBack)
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var showFilter  by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedClub by remember { mutableStateOf<String?>(null) }
    var detailsEventId by rememberSaveable(stateKey) {
        mutableStateOf<Int?>(initialSelectedEventId)
    }

    // Notification state remains local until its backend flow is connected.
    var notifiedIds   by remember { mutableStateOf(setOf<Int>()) }

    val filtered = remember(searchQuery, selectedCategory, selectedClub, events) {
        events.filter { event ->
            val matchesSearch = searchQuery.isBlank() ||
                event.title.contains(searchQuery, ignoreCase = true) ||
                event.clubName.contains(searchQuery, ignoreCase = true) ||
                event.category.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == null ||
                event.category.equals(selectedCategory, ignoreCase = true)
            val matchesClub = selectedClub == null ||
                event.clubName.equals(selectedClub, ignoreCase = true)
            matchesSearch && matchesCategory && matchesClub
        }
    }

    // Virtual page count = 999 * events so swiping either direction feels infinite.
    // Start in the middle so both prev and next always exist. The actual event
    // shown for any virtual page is `page % filtered.size`, which is what makes
    // this wrap seamlessly: swipe past the last real event and you land back on
    // the first one (and vice-versa going backwards).
    val isCircular = filtered.size >= 2

    val virtualCount = when {
        filtered.isEmpty() -> 1
        isCircular -> filtered.size * 999
        else -> filtered.size
    }

    val startPage = when {
        filtered.isEmpty() -> 0
        isCircular -> filtered.size * 499
        else -> 0
    }

    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { virtualCount }
    )

    var lastObservedPagerPage by rememberSaveable(stateKey) {
        mutableIntStateOf(pagerState.currentPage)
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != lastObservedPagerPage) {
            detailsEventId = null
            onSelectedEventIdChange(null)
            lastObservedPagerPage = pagerState.currentPage
        }
    }

    val currentEvent = filtered.getOrNull(
        if (filtered.isNotEmpty()) {
            if (isCircular) {
                pagerState.currentPage % filtered.size
            } else {
                pagerState.currentPage.coerceIn(0, filtered.lastIndex)
            }
        } else {
            0
        }
    )

    LaunchedEffect(currentEvent?.id) {
        currentEvent?.id?.let(onLoadEventPreview)
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // ── BLURRED MAP / POSTER BACKGROUND ──────────────────────────────────
        // Layer 1: light map placeholder (white/grey — represents the light map)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF0EFE9))  // light map tone
        )

        // Layer 2: blurred poster of current event bleeds into bg
        currentEvent?.let { event ->
            PosterBlurredBackground(event = event)
        }

        Column(modifier = Modifier.fillMaxSize()) {

            // ── TOP BAR ───────────────────────────────────────────────────────
            TopBar(
                searchQuery   = searchQuery,
                onQueryChange = { searchQuery = it },
                onBack        = onBack,
                onFilter      = { showFilter = !showFilter }
            )

            Spacer(Modifier.height(8.dp))

            // ── POSTER CAROUSEL (circular + overlapping) ────────────────────────
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (filtered.isEmpty()) {

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {

                            // Search icon
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(
                                        color = Color(0xFFFFE4D6),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = Color(0xFFFF4D00),
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Spacer(Modifier.height(20.dp))

                            Text(
                                text = "No events found",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A1A1A),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "We couldn't find any events matching",
                                fontSize = 14.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = "\"$searchQuery\"",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFF4D00),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(Modifier.height(18.dp))

                            Text(
                                text = "Try searching for another event, club or category.",
                                fontSize = 12.sp,
                                color = TextMuted.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }

                } else {
                    HorizontalPager(
                        state          = pagerState,
                        // Larger horizontal padding narrows each page slot so
                        // neighbours peek in from both edges.
                        // NEGATIVE spacing is what actually creates the overlap:
                        // it pulls adjacent page slots closer than their own
                        // width, so their drawn content overlaps in the shared
                        // region. zIndex below then decides who's on top.
                        contentPadding = PaddingValues(
                            horizontal = if (isCircular) 72.dp else 24.dp
                        ),
                        pageSpacing = if (isCircular) (-52).dp else 0.dp,
                        modifier       = Modifier.fillMaxSize()
                    ) { page ->
                        val pageOffset = (pagerState.currentPage - page) +
                                pagerState.currentPageOffsetFraction
                        val distance = pageOffset.absoluteValue.coerceIn(0f, 1f)

                        // Side cards shrink...
                        val scale by animateFloatAsState(
                            targetValue   = 1f - 0.28f * distance,
                            animationSpec = tween(200),
                            label         = "poster_scale_$page"
                        )
                        // ...and dim...
                        val alpha by animateFloatAsState(
                            targetValue   = 1f - 0.35f * distance,
                            animationSpec = tween(200),
                            label         = "poster_alpha_$page"
                        )

                        val actualIndex = if (isCircular) {
                            page % filtered.size
                        } else {
                            page
                        }
                        val isSelectedPage = page == pagerState.currentPage

                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.78f)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                    translationY = if (showActionButtons) 0f else 36.dp.toPx()
                                    // Pull side cards IN, under the center card.
                                    // pageOffset is negative for the right
                                    // neighbour and positive for the left one,
                                    // so translating by +pageOffset (no extra
                                    // negation) moves each neighbour back
                                    // toward the center rather than away from
                                    // it — this is what previously had the
                                    // wrong sign and cancelled the overlap.
                                    if (isCircular) {
                                        translationX = pageOffset * size.width * 0.34f
                                    }
                                }
                                // Center card (distance ~0) always paints last,
                                // i.e. on top of both neighbours.
                                .zIndex(if (isSelectedPage) 10f else 1f - distance)
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            // `page % filtered.size` is the wraparound: this is
                            // what makes the poster to the right of the last
                            // event be the first event again.
                            val cardEvent = filtered[actualIndex]
                            val showingDetails = detailsEventId == cardEvent.id
                            val flipRotation by animateFloatAsState(
                                targetValue = if (showingDetails) 180f else 0f,
                                animationSpec = tween(420),
                                label = "poster_flip_$page"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationY = flipRotation
                                        cameraDistance = 12f * density
                                    }
                                    .then(
                                        if (isSelectedPage) {
                                            Modifier.clickable {
                                                detailsEventId = if (showingDetails) null else cardEvent.id
                                                onSelectedEventIdChange(detailsEventId)
                                            }
                                        } else Modifier
                                    )
                            ) {
                                if (flipRotation <= 90f) {
                                    PosterCard(event = cardEvent)
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { rotationY = 180f }
                                    ) {
                                        EventDetailsCard(
                                            event = cardEvent,
                                            preview = eventPreviews[cardEvent.id],
                                            clubName = clubs.firstOrNull { it.clubId == cardEvent.clubId }?.name
                                                ?: cardEvent.clubName,
                                            onHostClick = onHostClick
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── BOTTOM ACTIONS ────────────────────────────────────────────────
            if (showActionButtons) currentEvent?.let { event ->
                BottomActions(
                    event = event,
                    registrationStatus = eventPreviews[event.id]?.registrationStatus,
                    isNotified = event.id in notifiedIds,
                    showingDetails = detailsEventId == event.id,

                    onRegister = { onRegister(event) },

                    onNotify = {
                        notifiedIds =
                            if (event.id in notifiedIds) {
                                notifiedIds - event.id
                            } else {
                                notifiedIds + event.id
                            }

                        onNotify(event)
                    },

                    onExpand = {
                        detailsEventId = if (detailsEventId == event.id) null else event.id
                        onSelectedEventIdChange(detailsEventId)
                    }
                )
            }

            // Keep the carousel's available height unchanged when the event
            // screen hides the action buttons, so posters do not grow taller.
            Spacer(Modifier.height(if (showActionButtons) 24.dp else 132.dp))
        }
    }

    // ── FILTER BOTTOM SHEET (simple) ──────────────────────────────────────────
    if (showFilter) {
        FilterSheet(
            categories = categories,
            clubs = clubs,
            selectedCategory = selectedCategory,
            selectedClub = selectedClub,
            onApply = { category, club ->
                selectedCategory = category
                selectedClub = club
                showFilter = false
            },
            onDismiss = { showFilter = false }
        )
    }
}

// ─── PosterBlurredBackground ──────────────────────────────────────────────────
// Blurred version of the current event's poster fills the screen background.
// If no posterUrl, falls back to a solid orange-tinted gradient.

@Composable
private fun PosterBlurredBackground(event: Event) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .blur(radius = 4.dp)              // subtle blur keeps the poster recognizable
            .graphicsLayer { alpha = 0.55f }
    ) {
        if (!event.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model             = event.posterUrl,
                contentDescription = null,
                contentScale      = ContentScale.Crop,
                modifier          = Modifier.fillMaxSize()
            )
        } else {
            // Colour-coded fallback from category
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                categoryAccent(event.category).copy(alpha = 0.6f),
                                Color(0xFFF0EFE9)
                            )
                        )
                    )
            )
        }
    }
}

// ─── PosterCard ───────────────────────────────────────────────────────────────
// The main poster cell. Handles any aspect ratio:
// • Blurred version of the same image fills the full card area first
// • Then the actual image is rendered centred at its natural aspect ratio
// • This avoids cropping while still filling the card edge-to-edge

@Composable
private fun PosterCard(event: Event) {
    Box(
        modifier         = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (!event.posterUrl.isNullOrBlank()) {
            // Layer 1: blurred fill (handles odd aspect ratios)
            AsyncImage(
                model              = event.posterUrl,
                contentDescription = null,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier
                    .fillMaxSize()
                    .blur(12.dp)
            )

            // Layer 2: actual poster, fitted (no crop)
            AsyncImage(
                model              = event.posterUrl,
                contentDescription = event.title,
                contentScale       = ContentScale.Fit,
                modifier           = Modifier.fillMaxSize()
            )
        } else {
            // Fallback placeholder
            Box(
                modifier         = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A1A2E), categoryAccent(event.category))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text       = event.title.split(" ").take(2)
                            .joinToString("\n") { it.uppercase() },
                        fontSize   = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color      = Color.White,
                        textAlign  = TextAlign.Center,
                        lineHeight = 38.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text       = event.date,
                        fontSize   = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color      = categoryAccent(event.category)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text     = event.venue,
                        fontSize = 12.sp,
                        color    = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Gradient overlay at bottom for readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.35f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xCC000000))
                    )
                )
        )

        // Event name at bottom of card
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(
                text       = event.title,
                fontSize   = 18.sp,
                fontWeight = FontWeight.Bold,
                color      = Color.White,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.CalendarToday, null,
                    tint     = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(12.dp)
                )
                Text(event.date, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                Text("·", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                Icon(
                    Icons.Default.LocationOn, null,
                    tint     = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    event.venue,
                    fontSize = 12.sp,
                    color    = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Live badge if applicable
            if (event.status.name == "LIVE") {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .background(Color(0xFFD32F2F), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("LIVE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun EventDetailsCard(
    event: Event,
    preview: MapEventInfo?,
    clubName: String,
    onHostClick: (Int) -> Unit
) {
    val aboutScrollState = rememberScrollState()
    val hostsListState = rememberLazyListState()
    val hasClub = event.clubId != null
    val hostByline = if (hasClub) {
        preview?.subtitle?.takeIf(String::isNotBlank)
    } else {
        event.creatorName.ifBlank { "Event creator" }
    }
    val hosts = preview?.hosts.orEmpty()
        .filter { host ->
            hasClub || host.role.orEmpty().contains("CREATOR", ignoreCase = true) ||
                host.role.orEmpty().contains("ADMIN", ignoreCase = true)
        }
        .toMutableList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(82.dp)
                    .height(108.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A1A2E)),
                contentAlignment = Alignment.Center
            ) {
                if (!event.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = event.posterUrl,
                        contentDescription = "${event.title} poster",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        event.title.take(2).uppercase(),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Orange
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    event.title,
                    fontSize = 21.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 2,
                    modifier = Modifier.heightIn(min = 46.dp),
                    overflow = TextOverflow.Ellipsis
                )
                hostByline?.let { subtitle -> Text(
                    "By $subtitle",
                    fontSize = 14.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                ) }
                EventMetaLine(Icons.Default.CalendarToday, event.date.ifBlank { "Date TBD" })
                EventMetaLine(
                    Icons.Default.AccessTime,
                    buildString {
                        append(event.startTime.ifBlank { "Time TBD" })
                        event.endTime?.takeIf(String::isNotBlank)?.let { append(" – $it") }
                    }
                )
                EventMetaLine(Icons.Default.LocationOn, event.venue.ifBlank { "Venue TBD" })
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFFFE0D2), RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EventDetailsSectionTitle("About")
            Row(
                modifier = Modifier.fillMaxWidth().height(100.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    event.description?.takeIf(String::isNotBlank) ?: "Event description unavailable.",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(aboutScrollState),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = TextMuted
                )
                if (aboutScrollState.maxValue > 0) {
                    VerticalScrollIndicator(aboutScrollState, Modifier.fillMaxHeight())
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFFFE0D2), RoundedCornerShape(16.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(start = 4.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(32.dp).background(OrangeLight, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Group, null, tint = Orange, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(preview?.registrationCount?.toString() ?: "—", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Participants", fontSize = 10.sp, color = TextMuted, maxLines = 1)
                }
            }
            Box(Modifier.width(1.dp).height(42.dp).background(Color(0xFFFFD8C8)))
            Row(
                modifier = Modifier.weight(1f).padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(32.dp).background(OrangeLight, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocalOffer, null, tint = Orange, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        event.category.ifBlank { "Event" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("Category", fontSize = 10.sp, color = TextMuted)
                }
            }
        }

        if (hosts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFFFE0D2), RoundedCornerShape(16.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EventDetailsSectionTitle("Hosts")
                LazyRow(
                    state = hostsListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(hosts.distinctBy { it.id }, key = { it.id }) { host ->
                        EventHostAvatar(host, onClick = { onHostClick(host.id) })
                    }
                }
                if (hostsListState.canScrollBackward || hostsListState.canScrollForward) {
                    HorizontalScrollIndicator(hostsListState, hosts.distinctBy { it.id }.size)
                }
            }
        }
        }
    }
}

@Composable
private fun VerticalScrollIndicator(state: ScrollState, modifier: Modifier = Modifier) {
    val viewport = state.viewportSize.toFloat()
    val content = (state.viewportSize + state.maxValue).toFloat().coerceAtLeast(1f)
    val thumbFraction = (viewport / content).coerceIn(0.12f, 1f)
    val progress = if (state.maxValue == 0) 0f else state.value.toFloat() / state.maxValue
    BoxWithConstraints(
        modifier = modifier
            .width(4.dp)
            .clip(CircleShape)
            .background(OrangeLight)
    ) {
        val thumbHeight = maxHeight * thumbFraction
        Box(
            Modifier
                .fillMaxWidth()
                .height(thumbHeight)
                .offset(y = (maxHeight - thumbHeight) * progress)
                .clip(CircleShape)
                .background(Orange.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun HorizontalScrollIndicator(state: LazyListState, itemCount: Int) {
    val visibleItems = state.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
    val thumbFraction = (visibleItems.toFloat() / itemCount.coerceAtLeast(1)).coerceIn(0.12f, 1f)
    val maxFirstIndex = (itemCount - visibleItems).coerceAtLeast(1)
    val progress = (state.firstVisibleItemIndex.toFloat() / maxFirstIndex).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(OrangeLight)
    ) {
        val thumbWidth = maxWidth * thumbFraction
        Box(
            Modifier
                .fillMaxHeight()
                .width(thumbWidth)
                .offset(x = (maxWidth - thumbWidth) * progress)
                .clip(CircleShape)
                .background(Orange.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun EventDetailsSectionTitle(title: String) {
    Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
}

@Composable
private fun EventHostAvatar(host: HostInfo, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(58.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppAvatar(
            entityId = host.id,
            displayName = host.name,
            imageUrl = host.avatarUrl,
            size = 42.dp,
            fontSize = 13.sp,
        )
        Text(
            host.name,
            fontSize = 10.sp,
            color = TextDark,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )
        host.role?.takeIf(String::isNotBlank)?.let { role ->
            Text(
                role,
                fontSize = 9.sp,
                color = TextMuted,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EventMetaLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = Orange, modifier = Modifier.size(16.dp))
        Text(text, fontSize = 12.sp, color = Color(0xFF444444), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DetailPill(label: String) {
    Text(
        label,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(OrangeLight)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Orange,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

// ─── TopBar ───────────────────────────────────────────────────────────────────

@SuppressLint("ResourceAsColor")
@Composable
private fun TopBar(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onFilter: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        // Back button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Orange)
                .border(
                    1.dp,
                    Orange,
                    CircleShape
                )
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        // Search bar
        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(
                    1.dp,
                    Color.White,
                    RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = Orange,
                    modifier = Modifier.size(18.dp)
                )

                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            color = TextDark
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search events...",
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                            }
                            inner()
                        }
                    )
                }

                if (searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF0F0F0))
                            .clickable {
                                onQueryChange("")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = Orange,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Filter button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Orange)
                .border(
                    1.dp,
                    Orange,
                    CircleShape
                )
                .clickable { onFilter() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Filter",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun BottomActions(
    event: Event,
    registrationStatus: String?,
    isNotified: Boolean,
    showingDetails: Boolean,
    onRegister: () -> Unit,
    onNotify: () -> Unit,
    onExpand: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // Top row: Notify + View Details
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            NotifyMeButton(
                isNotified = isNotified,
                onClick = onNotify,
                modifier = Modifier.weight(1f)
            )

            ViewDetailsButton(
                showingDetails = showingDetails,
                onClick = onExpand,
                modifier = Modifier.weight(1f)
            )
        }

        // Register button
        RegisterActionButton(
            registrationStatus = registrationStatus,
            onClick = onRegister,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ─── FilterSheet ─────────────────────────────────────────────────────────────

@Composable
private fun FilterSheet(
    categories: List<EventCategory>,
    clubs: List<Club>,
    selectedCategory: String?,
    selectedClub: String?,
    onApply: (String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var showingClubs by remember { mutableStateOf(false) }
    var categorySelection by remember(selectedCategory) { mutableStateOf(selectedCategory) }
    var clubSelection by remember(selectedClub) { mutableStateOf(selectedClub) }
    val scope = rememberCoroutineScope()
    var sheetVisible by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { sheetVisible = true }

    val dismissSheet = {
        if (!dismissing) {
            dismissing = true
            scope.launch {
                sheetVisible = false
                delay(320)
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = dismissSheet,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            // The dialog's platform dim stacks with the custom scrim and makes
            // the background much darker than the preview bottom sheet.
            dialogWindow?.setDimAmount(0f)
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            AnimatedVisibility(
                visible = sheetVisible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(300)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = dismissSheet
                        )
                )
            }

            AnimatedVisibility(
                visible = sheetVisible,
                enter = slideInVertically(tween(240)) { it } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(300)) { it } + fadeOut(tween(300)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = Color.White,
                    tonalElevation = 0.dp
                ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .pointerInput(Unit) {
                            var dragDistance = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragDistance = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    dragDistance += dragAmount
                                    change.consume()
                                },
                                onDragEnd = {
                                    if (dragDistance >= 48.dp.toPx()) dismissSheet()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFE0E0E0))
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Filter events", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
                Spacer(Modifier.height(16.dp))

                // Keep the mode switch and sheet actions fixed while only the
                // available options scroll.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF4F4F4))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Category", "Clubs").forEachIndexed { index, label ->
                        val selected = showingClubs == (index == 1)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) Orange else Color.Transparent)
                                .clickable { showingClubs = index == 1 }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (selected) Color.White else TextMuted,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        if (showingClubs) "CLUB" else "CATEGORY",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(10.dp))

                    val options: List<Pair<String?, String>> = if (showingClubs) {
                        listOf(null to "All clubs") + clubs.map { it.name to it.name }
                    } else {
                        listOf(null to "All categories") + categories.map { it.name to it.name }
                    }
                    val activeSelection = if (showingClubs) clubSelection else categorySelection
                    options.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (value, label) ->
                                val isSelected = activeSelection == value
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isSelected) OrangeLight else Color(0xFFF7F7F7))
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) Orange else Color(0xFFE8E8E8),
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable {
                                            if (showingClubs) clubSelection = value
                                            else categorySelection = value
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) Orange else TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    val optionsAreEmpty = if (showingClubs) clubs.isEmpty() else categories.isEmpty()
                    if (optionsAreEmpty) {
                        Text(
                            if (showingClubs) "No clubs are available right now."
                            else "No event categories are available right now.",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick  = { onApply(categorySelection, clubSelection) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape    = RoundedCornerShape(14.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Orange)
                ) {
                    Text("Apply", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
        }
                }
            }
        }
    }
}

// ─── EmptyPosterMode ────────────────────────────────────────────────────────────

@Composable
private fun EmptyPosterMode(onBack: () -> Unit) {
    Box(
        modifier         = Modifier.fillMaxSize().background(Color(0xFFF0EFE9)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.EventBusy, null,
                tint     = TextMuted,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text("No events to show", fontSize = 16.sp, color = TextMuted)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onBack,
                shape   = RoundedCornerShape(12.dp),
                colors  = ButtonDefaults.buttonColors(containerColor = Orange)
            ) {
                Text("Go Back", color = Color.White)
            }
        }
    }
}

@Composable
private fun NotifyMeButton(
    isNotified: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accountRole by SessionManager.accountRole.collectAsState()
    val notificationsEnabled = AppAccessPolicy.canUseNotifications(accountRole)
    val bellRotation = remember { Animatable(0f) }

    LaunchedEffect(isNotified) {
        if (isNotified) {
            bellRotation.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 450

                    0f at 0
                    -25f at 90
                    20f at 180
                    -15f at 270
                    8f at 360
                    0f at 450
                }
            )
        }
    }

    val backgroundColor =
        if (isNotified) Orange else Color.White

    val contentColor =
        if (isNotified) Color.White else Orange

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .then(
                if (!isNotified) {
                    Modifier.border(
                        1.dp,
                        Orange,
                        RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(enabled = notificationsEnabled) {
                onClick()
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = if (isNotified) {
                "Notified"
            } else {
                "Notify me"
            },
            tint = contentColor,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    rotationZ = bellRotation.value
                }
        )

        Spacer(Modifier.width(6.dp))

        Text(
            text = if (isNotified) "Notified" else "Notify Me",
            color = contentColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RegisterActionButton(
    registrationStatus: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = registrationStatus?.uppercase()
    val confirmed = status == "CONFIRMED"
    val waiting = status == "WAITLISTED"
    val rejected = status == "REJECTED"
    val draft = status == "PENDING"
    val label = when {
        confirmed -> "Registered"
        waiting -> "Waiting for review"
        rejected -> "Rejected"
        draft -> "Continue"
        else -> "Register"
    }
    val foreground = when {
        confirmed -> Color(0xFF18864B)
        waiting -> Color(0xFF7653A6)
        rejected -> Color(0xFFC62828)
        else -> Orange
    }
    val disabled = confirmed || waiting || rejected
    val backgroundColor = if (disabled) Color.White else Orange
    val contentColor = if (disabled) foreground else Color.White

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .then(
                if (disabled) {
                    Modifier.border(
                        1.dp,
                        foreground,
                        RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(enabled = !disabled) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = when {
                confirmed -> Icons.Default.Check
                rejected -> Icons.Default.Close
                waiting || draft -> Icons.Default.AccessTime
                else -> Icons.Default.PersonAdd
            },
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )

        Spacer(Modifier.width(6.dp))

        Text(
            text = label,
            color = contentColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ViewDetailsButton(
    showingDetails: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(
                width = 1.dp,
                color = Orange,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable {
                onClick()
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (showingDetails) Icons.Default.ArrowBack else Icons.Default.Info,
            contentDescription = if (showingDetails) "View Poster" else "View Details",
            tint = Orange,
            modifier = Modifier.size(18.dp)
        )

        Spacer(Modifier.width(6.dp))

        Text(
            text = if (showingDetails) "View Poster" else "View Details",
            color = Orange,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun categoryAccent(category: String): Color = when (category.lowercase()) {
    "technology", "tech" -> Color(0xFFFF6F00)
    "cultural", "music"  -> Color(0xFF7B3FC4)
    "sports", "sport"    -> Color(0xFF1A7FC1)
    "academic"           -> Color(0xFF1D9E75)
    "workshop"           -> Color(0xFFE89B10)
    else                 -> Color(0xFFFF6F00)
}

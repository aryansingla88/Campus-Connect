package com.example.campusconnect.feature.map.ui.components.events

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.campusconnect.R
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.core.session.AppAccessPolicy
import com.example.campusconnect.feature.map.model.MapEventInfo
import com.example.campusconnect.feature.map.ui.util.formatEventDate
import com.example.campusconnect.feature.map.ui.util.formatEventTimeRange
import kotlin.math.roundToInt


// ============================================================================
// SHARED BUTTON STYLE
// ============================================================================

private val ActionButtonShape = RoundedCornerShape(16.dp)
private val ActionButtonHeight = 46.dp
private val ActionButtonBorder = 2.dp
private val OrangeTint = Color(0xFFFFF4EC)


// ============================================================================
// NOTIFY BUTTON
// ============================================================================

@Composable
internal fun NotifyMeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    val accountRole by SessionManager.accountRole.collectAsState()
    val notificationsEnabled = AppAccessPolicy.canUseNotifications(accountRole)
    var isNotified by remember { mutableStateOf(false) }

    val bellRotation = remember {
        Animatable(0f)
    }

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

    // Keep the restriction visible as well as functional for STUDENT accounts.
    val backgroundColor = when {
        !notificationsEnabled -> Color(0xFFF0F0F0)
        isNotified -> OrangePrimary
        else -> OrangeTint
    }

    val contentColor = when {
        !notificationsEnabled -> Color(0xFF8A8A8A)
        isNotified -> Color.White
        else -> OrangePrimary
    }

    val borderColor = if (notificationsEnabled) OrangePrimary else Color(0xFFCCCCCC)

    Row(
        modifier = modifier
            .height(ActionButtonHeight)
            .clip(ActionButtonShape)
            .background(backgroundColor)
            .border(
                width = ActionButtonBorder,
                color = borderColor,
                shape = ActionButtonShape
            )
            .clickable(enabled = notificationsEnabled) {
                // Re-check at the action boundary so a restricted account can
                // never invoke the notification callback.
                if (notificationsEnabled) {
                    isNotified = !isNotified
                    onClick()
                }
            },
        horizontalArrangement =
            Arrangement.Center,
        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Icon(
            imageVector =
                Icons.Default.Notifications,
            contentDescription = when {
                !notificationsEnabled -> "Notifications unavailable for this account"
                isNotified -> "Notified"
                else -> "Notify me"
            },
            tint = contentColor,
            modifier = Modifier
                .size(17.dp)
                .graphicsLayer {
                    rotationZ =
                        bellRotation.value
                }
        )

        Spacer(
            modifier = Modifier.width(8.dp)
        )

        Text(
            text =
                if (isNotified) {
                    "Notified"
                } else {
                    "Notify Me"
                },
            color = contentColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}


// ============================================================================
// DISCUSSION BUTTON
// ============================================================================

@Composable
internal fun DiscussionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.ChatBubbleOutline
) {
    Row(
        modifier = modifier
            .height(ActionButtonHeight)
            .clip(ActionButtonShape)
            .background(Color.White)
            .border(
                width = ActionButtonBorder,
                color = OrangePrimary,
                shape = ActionButtonShape
            )
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Discussion",
            tint = OrangePrimary,
            modifier = Modifier.size(17.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "Discussion",
            color = OrangePrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
// ============================================================================
// REGISTER BUTTON
// ============================================================================

@Composable
internal fun RegisterActionButton(
    registrationStatus: String?,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showCheck: Boolean = false,
    onCheckClick: () -> Unit = {},
) {
    val status = registrationStatus?.uppercase()
    val registered = status == "CONFIRMED"
    val waitingReview = status == "WAITLISTED"
    val rejected = status == "REJECTED"
    val draft = status == "PENDING"
    val displayLabel = when {
        registered -> "Registered"
        waitingReview -> "Waiting for review"
        rejected -> "Rejected"
        draft -> "Continue"
        else -> label
    }
    val displayIcon = when {
        registered -> Icons.Default.Check
        rejected -> Icons.Default.Close
        waitingReview || draft -> Icons.Default.AccessTime
        else -> Icons.Default.PersonAdd
    }

    val accentColor: Color? = when {
        registered -> Color(0xFF18864B)
        waitingReview -> Color(0xFF7B61A8)
        rejected -> Color(0xFFC62828)
        else -> null
    }

    val backgroundColor = when {
        registered -> Color(0xFFEDF9F1)
        waitingReview -> Color(0xFFF4F0FA)
        rejected -> Color(0xFFFDEEEE)
        !enabled -> Color(0xFFE5E5E5)
        else -> OrangePrimary
    }
    val contentColor = when {
        accentColor != null -> accentColor
        !enabled -> Color(0xFF777777)
        else -> Color.White
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (registered && showCheck) 50.dp else 42.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .align(Alignment.BottomCenter)
                .clip(ActionButtonShape)
                .background(backgroundColor)
                .then(
                    if (accentColor != null) {
                        Modifier.border(
                            width = ActionButtonBorder,
                            color = accentColor,
                            shape = ActionButtonShape
                        )
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (registered) Modifier
                    else Modifier.clickable(
                        enabled = enabled && !waitingReview && !rejected,
                        onClick = onClick
                    )
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = displayIcon,
                contentDescription = displayLabel,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )

            Spacer(Modifier.width(8.dp))

            Text(
                text = displayLabel,
                color = contentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (registered && showCheck) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (-1).dp, x = 2.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF18864B))
                    .clickable(onClick = onCheckClick)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Check",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

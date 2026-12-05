package com.example.campusconnect.feature.registrations.ui.screens

import com.example.campusconnect.feature.registrations.ui.components.*

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.feature.registrations.ui.components.CardBg
import com.example.campusconnect.feature.registrations.ui.components.OrangeBorder
import com.example.campusconnect.feature.registrations.ui.components.OrangeLight
import com.example.campusconnect.feature.registrations.ui.components.OrangePrimary
import com.example.campusconnect.feature.registrations.ui.components.OrangeSurface
import com.example.campusconnect.feature.registrations.ui.components.TextPrimary
import com.example.campusconnect.feature.registrations.ui.components.TextSecondary
import com.example.campusconnect.feature.registrations.model.ParticipationMode
import com.example.campusconnect.feature.registrations.model.UserRegistrationStep

private val JoinBg = Color(0xFFEDEBFC)
private val JoinFg = Color(0xFF6C4CF1)
private val SoloBg = Color(0xFFDDF6EA)
private val SoloFg = Color(0xFF12A05C)
private val CardOutline = Color(0xFFE6E8EC)
private val BackBg = Color(0xFFF1F1F3)
private val StatusHeaderBg = Color(0xFFFFF4E5)
private val StatusChipBg = Color(0xFFFFE7CC)
private val StatusChipFg = Color(0xFF7A3E00)
private val ActionHeaderBg = Color(0xFFF4F2FE)
private val ActionChipBg = Color(0xFFE9E5FD)
private val ActionChipFg = Color(0xFF2A1A8C)
private val DangerBg = Color(0xFFFFEFEF)
private val DangerFg = Color(0xFFD7262E)
private val NextGradient = Brush.horizontalGradient(listOf(Color(0xFFFF6A1A), Color(0xFFFF4D00)))

/** "How would you like to participate?" — create a team, join one, or go solo. */
@Composable
fun ParticipationChoiceScreen(
    allowSolo: Boolean,
    selected: ParticipationMode?,
    assignedTeamName: String? = null,
    assignedTeamRole: String? = null,
    onDeleteAssignedTeam: () -> Unit = {},
    teamName: String,
    teamNameAvailable: Boolean?,
    checkingTeamName: Boolean,
    creatingTeam: Boolean,
    transientError: String?,
    onTeamNameChange: (String) -> Unit,
    onCheckTeamName: () -> Unit,
    onSelect: (ParticipationMode) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onExitModule: () -> Unit = onBack,
    deletingTeam: Boolean = false,
    hasActiveJoinRequests: Boolean = false,
    checkingJoinRequests: Boolean = false,
    clearingJoinRequests: Boolean = false,
    onClearJoinRequests: () -> Unit = {},
) {
    val participationChoicesBlocked =
        checkingJoinRequests || hasActiveJoinRequests || clearingJoinRequests
    val continueToTeamPortal = assignedTeamName == null && hasActiveJoinRequests
    val nextEnabled = when {
        assignedTeamName != null -> true
        continueToTeamPortal -> !checkingJoinRequests && !clearingJoinRequests
        else -> !participationChoicesBlocked && selected != null &&
                (selected != ParticipationMode.CREATE_TEAM || teamNameAvailable == true) &&
                !checkingTeamName
    }

    Scaffold(
        modifier = Modifier.flowPageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            FlowTopBar(
                title = "Event Registration",
                onBack = onExitModule,
                step = UserRegistrationStep.PARTICIPATION.progress,
            )
        },
        bottomBar = {
            ChoiceBottomBar(
                onBack = onBack,
                onNext = onNext,
                nextEnabled = nextEnabled &&
                        !deletingTeam &&
                        !clearingJoinRequests &&
                        !checkingJoinRequests,
                backEnabled = !deletingTeam && !clearingJoinRequests,
                loading = creatingTeam,
                continueToTeamPortal = continueToTeamPortal,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StepHeader(
                icon = Icons.Outlined.Groups,
                title = "Team Registration",
                subtitle = "How would you like to participate?",
            )
            Spacer(Modifier.height(2.dp))

            AnimatedVisibility(
                visible = deletingTeam || clearingJoinRequests || checkingJoinRequests
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OrangeLight)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = OrangePrimary,
                    )
                    Text(
                        text = when {
                            checkingJoinRequests -> "Checking existing join requests..."
                            clearingJoinRequests -> "Clearing join requests..."
                            else -> "Deleting team..."
                        },
                    )
                }
            }

            if (assignedTeamName != null) {
                AssignedTeamCard(
                    teamName = assignedTeamName,
                    role = assignedTeamRole,
                    onDeleteTeam = onDeleteAssignedTeam,
                    deleting = deletingTeam,
                )
            } else if (hasActiveJoinRequests) {
                ActiveJoinRequestNotice(
                    clearing = clearingJoinRequests,
                    onClearRequests = onClearJoinRequests,
                )
            } else {
                AnimatedVisibility(visible = !participationChoicesBlocked) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ParticipationOptionCard(
                            icon = Icons.Outlined.GroupAdd,
                            iconBackground = OrangeLight,
                            iconTint = OrangePrimary,
                            title = "Create a new team",
                            description = "Become a team leader and invite others later.",
                            selected = selected == ParticipationMode.CREATE_TEAM,
                            onClick = { onSelect(ParticipationMode.CREATE_TEAM) },
                        )
                        ParticipationOptionCard(
                            icon = Icons.Outlined.PersonSearch,
                            iconBackground = JoinBg,
                            iconTint = JoinFg,
                            title = "Join an existing team",
                            description = "Browse and request to join available teams.",
                            selected = selected == ParticipationMode.JOIN_TEAM,
                            onClick = { onSelect(ParticipationMode.JOIN_TEAM) },
                        )
                        if (allowSolo) {
                            ParticipationOptionCard(
                                icon = Icons.Outlined.Person,
                                iconBackground = SoloBg,
                                iconTint = SoloFg,
                                title = "Continue solo",
                                description = "Participate individually in this event.",
                                note = "(Solo registration is allowed (min 1 member).)",
                                selected = selected == ParticipationMode.SOLO,
                                onClick = { onSelect(ParticipationMode.SOLO) },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = assignedTeamName == null &&
                    !participationChoicesBlocked &&
                    selected == ParticipationMode.CREATE_TEAM
            ) {
                TeamNameSection(
                    teamName = teamName,
                    teamNameAvailable = teamNameAvailable,
                    checking = checkingTeamName,
                    creating = creatingTeam,
                    error = transientError,
                    onTeamNameChange = onTeamNameChange,
                    onCheck = onCheckTeamName,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ActiveJoinRequestNotice(
    clearing: Boolean,
    onClearRequests: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            headerBg = StatusHeaderBg,
            chipBg = StatusChipBg,
            chipIcon = Icons.Outlined.Info,
            chipIconTint = OrangePrimary,
            chipText = "Current status",
            chipTextColor = StatusChipFg,
        ) {
            Text("Active join request in a team", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "You have one or more pending requests to join a team. You can change your participation mode after clearing them.",
                fontSize = 14.sp,
                color = TextSecondary,
            )
        }
        SectionCard(
            headerBg = ActionHeaderBg,
            chipBg = ActionChipBg,
            chipIcon = Icons.Outlined.EditNote,
            chipIconTint = ActionChipFg,
            chipText = "What can you do?",
            chipTextColor = ActionChipFg,
        ) {
            Text("Clear all requests to change your mode of participation OR Continue.", fontSize = 14.sp, color = TextPrimary)
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onClearRequests,
                enabled = !clearing,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DangerFg),
            ) {
                if (clearing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                else Text("Clear all requests", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Back + Next buttons for this screen. */
@Composable
private fun ChoiceBottomBar(
    onBack: () -> Unit,
    onNext: () -> Unit,
    nextEnabled: Boolean,
    backEnabled: Boolean,
    loading: Boolean,
    continueToTeamPortal: Boolean,
) {
    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onBack,
                enabled = backEnabled && !loading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BackBg,
                    contentColor = TextPrimary,
                ),
                elevation = null,
                modifier = Modifier.weight(0.38f).height(56.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Back", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            val nextActive = nextEnabled && !loading
            Surface(
                onClick = onNext,
                enabled = nextActive,
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier.weight(0.62f).height(56.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .background(NextGradient, alpha = if (nextActive || loading) 1f else 0.4f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (loading) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    } else if (continueToTeamPortal) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                "Continue",
                                fontSize = 16.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                "(Team Portal)",
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    } else {
                        Text("Next", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignedTeamCard(
    teamName: String,
    role: String?,
    onDeleteTeam: () -> Unit,
    deleting: Boolean,
) {
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val isLeader = role == "leader"

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Card 1: Current status
        SectionCard(
            headerBg = StatusHeaderBg,
            chipBg = StatusChipBg,
            chipIcon = Icons.Outlined.Info,
            chipIconTint = OrangePrimary,
            chipText = "Current status",
            chipTextColor = StatusChipFg,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(OrangeLight),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isLeader) {
                            Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(14.dp))
                        }
                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(32.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (isLeader) "You're already the leader of" else "You're already a member of",
                        fontSize = 14.sp,
                        color = TextSecondary,
                    )
                    Text(teamName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        "Your team choice is saved. Continue to complete your registration.",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = TextSecondary,
                    )
                }
            }
        }

        // Card 2: What can you do? (leaders only)
        if (isLeader) {
            SectionCard(
                headerBg = ActionHeaderBg,
                chipBg = ActionChipBg,
                chipIcon = Icons.Outlined.Bolt,
                chipIconTint = JoinFg,
                chipText = "What can you do?",
                chipTextColor = ActionChipFg,
            ) {
                Text(
                    "If you want to participate in a different way, you can delete this team and choose another option (e.g., create a new team, join a team, or register solo).",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    onClick = { showDeleteConfirmation = true },
                    enabled = !deleting,
                    shape = RoundedCornerShape(16.dp),
                    color = DangerBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DangerFg, modifier = Modifier.size(24.dp))
                        Text(
                            "Delete team to change option",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DangerFg,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = DangerFg, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete team?") },
            text = { Text("This will remove your team so you can choose another registration option. You can only delete it while no other participants are assigned.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirmation = false; onDeleteTeam() }) {
                    Text("Delete team", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Keep team") }
            },
        )
    }
}

/** White card with a tinted header strip holding a pill chip. */
@Composable
private fun SectionCard(
    headerBg: Color,
    chipBg: Color,
    chipIcon: ImageVector,
    chipIconTint: Color,
    chipText: String,
    chipTextColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardOutline),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().background(headerBg).padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(chipBg).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(chipIcon, contentDescription = null, tint = chipIconTint, modifier = Modifier.size(18.dp))
                    Text(chipText, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = chipTextColor)
                }
            }
            Column(Modifier.padding(18.dp), content = content)
        }
    }
}

@Composable
private fun TeamNameSection(
    teamName: String,
    teamNameAvailable: Boolean?,
    checking: Boolean,
    creating: Boolean,
    error: String?,
    onTeamNameChange: (String) -> Unit,
    onCheck: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(color = CardOutline, modifier = Modifier.padding(vertical = 4.dp))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(OrangeLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.EditNote, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(24.dp))
            }
            Column {
                Text("Team Setup", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Set a unique name for your team.", fontSize = 14.sp, color = TextSecondary)
            }
        }

        FlowTextInput(
            value = teamName,
            onValueChange = onTeamNameChange,
            placeholder = "Team name",
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
            enabled = !creating,
            isError = teamNameAvailable == false,
            leadingIcon = Icons.Outlined.Groups,
        )

        val validNameLength = teamName.trim().length in 3..100
        val checkEnabled = !checking && !creating && validNameLength
        Surface(
            onClick = onCheck,
            enabled = checkEnabled,
            shape = RoundedCornerShape(14.dp),
            color = OrangeSurface,
            border = BorderStroke(1.dp, OrangeBorder),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (checking) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OrangePrimary)
                } else {
                    Icon(
                        Icons.Outlined.CheckCircle, contentDescription = null,
                        tint = if (checkEnabled) OrangePrimary else TextSecondary, modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    if (checking) "Checking..." else if (teamNameAvailable == true) "Check again" else "Check name availability",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (checkEnabled || checking) TextPrimary else TextSecondary,
                )
            }
        }

        when {
            teamName.isNotBlank() && !validNameLength -> Text(
                "Team name must be between 3 and 100 characters.",
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
            )
            error != null -> Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            teamNameAvailable == true -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SoloFg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("This team name is available. Press Next to create the team.", color = SoloFg, fontSize = 13.sp)
            }
            teamNameAvailable == false -> Text(
                "This team name is unavailable. Choose another name.",
                color = MaterialTheme.colorScheme.error, fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun ParticipationOptionCard(
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    note: String? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) OrangeSurface else CardBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) OrangePrimary else CardOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(iconBackground),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(description, fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary)
                if (note != null) Text(note, fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
            }
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = OrangePrimary,
                    unselectedColor = TextSecondary,
                ),
            )
        }
    }
}
package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope
import com.example.campusconnect.core.visibility.VisibilitySelection
import com.example.campusconnect.core.visibility.VisibilitySelectionValue
import com.example.campusconnect.core.visibility.VisibilityDefinitions
import com.example.campusconnect.core.visibility.VisibilityValueKind
import com.example.campusconnect.feature.metadata.courses.CourseRepositoryProvider
import com.example.campusconnect.feature.metadata.hostels.HostelRepositoryProvider
import com.example.campusconnect.feature.profile.data.repo.ApiProfileRepository
import com.example.campusconnect.feature.profile.model.ClubStatus

private data class VisibilityOption(val id: Int, val label: String)

private val VisibilityOrange = Color(0xFFFF6F00)
private val VisibilityOrangeLight = Color(0xFFFFF3E0)
private val VisibilityOrangeBorder = Color(0xFFFFD6B0)

@Composable
fun CustomPostVisibilityDialog(
    onDismiss: () -> Unit,
    onConfirm: (VisibilityApiConfiguration) -> Unit,
    initialConfiguration: VisibilityApiConfiguration? = null,
    includePublic: Boolean = false,
    title: String = "Choose who can see your post"
) {
    val context = LocalContext.current
    var selectedScope by remember(initialConfiguration) { mutableStateOf(initialConfiguration?.scope) }
    var selectedValue by remember(initialConfiguration) {
        mutableStateOf(initialConfiguration?.toSelection()?.value)
    }
    var retryKey by remember { mutableIntStateOf(0) }

    var clubs by remember { mutableStateOf<List<VisibilityOption>>(emptyList()) }
    var hostels by remember { mutableStateOf<List<VisibilityOption>>(emptyList()) }
    var courses by remember { mutableStateOf<List<VisibilityOption>>(emptyList()) }
    var clubsLoading by remember { mutableStateOf(true) }
    var hostelsLoading by remember { mutableStateOf(true) }
    var coursesLoading by remember { mutableStateOf(true) }
    var clubsError by remember { mutableStateOf<String?>(null) }
    var hostelsError by remember { mutableStateOf<String?>(null) }
    var coursesError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(retryKey) {
        clubsLoading = true
        clubsError = null
        val result = ApiProfileRepository(
            courseRepository = CourseRepositoryProvider.getRepository(context)
        ).getMyClubs()
        result.onSuccess { joined ->
            clubs = joined.filter { it.status == ClubStatus.JOINED || it.status == ClubStatus.LEAD }
                .map { VisibilityOption(it.clubId, it.name) }
        }.onFailure { clubsError = it.message ?: "Couldn't load your clubs." }
        clubsLoading = false
    }

    LaunchedEffect(retryKey) {
        hostelsLoading = true
        hostelsError = null
        val repository = HostelRepositoryProvider.getRepository(context)
        val cached = repository.getAllHostels()
        hostels = cached.map { VisibilityOption(it.id, it.displayLabel()) }
        val refreshed = repository.ensureHostelsCached()
        if (refreshed.isSuccess) {
            hostels = repository.getAllHostels().map { VisibilityOption(it.id, it.displayLabel()) }
        } else if (hostels.isEmpty()) {
            hostelsError = refreshed.exceptionOrNull()?.message ?: "Couldn't load hostels."
        }
        hostelsLoading = false
    }

    LaunchedEffect(retryKey) {
        coursesLoading = true
        coursesError = null
        val repository = CourseRepositoryProvider.getRepository(context)
        courses = repository.getAllCourses().map {
            VisibilityOption(it.courseId, listOfNotNull(it.degree, it.programName).filter(String::isNotBlank).joinToString(" — "))
        }
        val refreshed = repository.ensureCoursesCached()
        if (refreshed.isSuccess) {
            courses = repository.getAllCourses().map {
                VisibilityOption(it.courseId, listOfNotNull(it.degree, it.programName).filter(String::isNotBlank).joinToString(" — "))
            }
        } else if (courses.isEmpty()) {
            coursesError = refreshed.exceptionOrNull()?.message ?: "Couldn't load courses."
        }
        coursesLoading = false
    }

    val requiresValue = selectedScope?.valueKind?.let { it != VisibilityValueKind.NONE } ?: false
    val batchConfigured = selectedScope?.valueKind != VisibilityValueKind.COURSE_AND_ACADEMIC_YEAR
    val valueIsValid = when (selectedScope?.valueKind) {
        null -> false
        VisibilityValueKind.NONE -> selectedValue == null
        VisibilityValueKind.JOINED_CLUB -> selectedValue is VisibilitySelectionValue.ClubId
        VisibilityValueKind.HOSTEL_METADATA -> selectedValue is VisibilitySelectionValue.HostelId
        VisibilityValueKind.COURSE_METADATA -> selectedValue is VisibilitySelectionValue.CourseId
        VisibilityValueKind.ACADEMIC_YEAR -> selectedValue is VisibilitySelectionValue.AcademicYear
        VisibilityValueKind.COURSE_AND_ACADEMIC_YEAR -> false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AudienceIconTile(Icons.Default.Event, Modifier.size(58.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val accentPhrase = when {
                            title.contains("this event", ignoreCase = true) -> "this event"
                            title.contains("your post", ignoreCase = true) -> "your post"
                            else -> null
                        }
                        val styledTitle = buildAnnotatedString {
                            if (accentPhrase == null) {
                                append(title)
                            } else {
                                val start = title.indexOf(accentPhrase, ignoreCase = true)
                                append(title.substring(0, start))
                                withStyle(SpanStyle(color = VisibilityOrange)) {
                                    append(title.substring(start))
                                }
                            }
                        }
                        Text(
                            text = styledTitle,
                            color = Color(0xFF171717),
                            fontSize = 25.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (title.contains("event", ignoreCase = true)) {
                                "Control your event visibility"
                            } else {
                                "Control who can see your post"
                            },
                            color = Color(0xFF777783),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    VisibilityScope.entries.filter {
                        it != VisibilityScope.BATCH && (includePublic || it != VisibilityScope.PUBLIC)
                    }.forEach { scope ->
                        AudienceOptionRow(
                            scope = scope,
                            selected = selectedScope == scope,
                            onClick = {
                                selectedScope = scope
                                selectedValue = null
                            }
                        )
                    }

                    if (requiresValue) {
                        Spacer(Modifier.height(4.dp))
                        val selectedLabel = selectedScope?.label.orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = selectedScope?.let(::scopeIcon) ?: Icons.Default.Public,
                                contentDescription = null,
                                tint = VisibilityOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                selectedLabel,
                                color = VisibilityOrange,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = VisibilityOrangeBorder
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        when (selectedScope?.valueKind) {
                            null -> Unit
                            VisibilityValueKind.JOINED_CLUB -> OptionsSection(
                                label = "Club",
                                options = clubs,
                                selectedId = (selectedValue as? VisibilitySelectionValue.ClubId)?.id,
                                loading = clubsLoading,
                                error = clubsError,
                                emptyMessage = "You haven't joined any clubs yet.",
                                onRetry = { retryKey++ },
                                onSelect = { selectedValue = VisibilitySelectionValue.ClubId(it) }
                            )
                            VisibilityValueKind.HOSTEL_METADATA -> OptionsSection(
                                label = "Hostel",
                                options = hostels,
                                selectedId = (selectedValue as? VisibilitySelectionValue.HostelId)?.id,
                                loading = hostelsLoading,
                                error = hostelsError,
                                emptyMessage = "No hostels are available.",
                                onRetry = { retryKey++ },
                                onSelect = { selectedValue = VisibilitySelectionValue.HostelId(it) }
                            )
                            VisibilityValueKind.COURSE_METADATA -> OptionsSection(
                                label = "Course",
                                options = courses,
                                selectedId = (selectedValue as? VisibilitySelectionValue.CourseId)?.id,
                                loading = coursesLoading,
                                error = coursesError,
                                emptyMessage = "No courses are available.",
                                onRetry = { retryKey++ },
                                onSelect = { selectedValue = VisibilitySelectionValue.CourseId(it) }
                            )
                            VisibilityValueKind.ACADEMIC_YEAR -> {
                                val choices = VisibilityDefinitions.academicYearChoices
                                OptionsSection(
                                    label = "Academic year",
                                    options = choices.mapIndexed { index, choice ->
                                        VisibilityOption(index + 1, choice.label)
                                    },
                                    selectedId = (selectedValue as? VisibilitySelectionValue.AcademicYear)?.let { value ->
                                        choices.indexOf(value.choice).takeIf { it >= 0 }?.plus(1)
                                    },
                                    loading = false,
                                    error = null,
                                    emptyMessage = "No academic years are available.",
                                    onRetry = {},
                                    onSelect = { id ->
                                        selectedValue = VisibilitySelectionValue.AcademicYear(choices[id - 1])
                                    }
                                )
                            }
                            VisibilityValueKind.COURSE_AND_ACADEMIC_YEAR -> Text(
                                "Batch selection is unavailable because the app has no defined course/year matching rule yet.",
                                color = Color(0xFF777783),
                                style = MaterialTheme.typography.bodySmall
                            )
                            VisibilityValueKind.NONE -> Unit
                        }
                    }
                    if (!batchConfigured) {
                        Text(
                            "Choose another audience to continue.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.5.dp, VisibilityOrange),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = VisibilityOrange
                        )
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        enabled = valueIsValid && batchConfigured,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VisibilityOrange,
                            contentColor = Color.White
                        ),
                        onClick = {
                            val scope = selectedScope ?: return@Button
                            val selection = VisibilitySelection(scope, selectedValue)
                            runCatching { selection.toApiConfiguration() }
                                .onSuccess(onConfirm)
                        }
                    ) {
                        Text("Continue", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.size(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AudienceOptionRow(
    scope: VisibilityScope,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(shape)
            .background(if (selected) VisibilityOrangeLight else Color.White, shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) VisibilityOrange else Color(0xFFF4E8E2),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AudienceIconTile(scopeIcon(scope), Modifier.size(52.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = scope.label,
                color = Color(0xFF171717),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = scope.description,
                color = Color(0xFF777783),
                fontSize = 12.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(26.dp)
                .border(
                    width = if (selected) 2.dp else 1.5.dp,
                    color = if (selected) VisibilityOrange else Color(0xFFE4C7B8),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(VisibilityOrange, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun AudienceIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(VisibilityOrangeLight),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VisibilityOrange,
            modifier = Modifier.size(28.dp)
        )
    }
}

private fun scopeIcon(scope: VisibilityScope): ImageVector = when (scope) {
    VisibilityScope.PUBLIC -> Icons.Default.Public
    VisibilityScope.CONNECTIONS -> Icons.Default.Group
    VisibilityScope.CLUB -> Icons.Default.Groups
    VisibilityScope.HOSTEL -> Icons.Default.Home
    VisibilityScope.COURSE -> Icons.Default.School
    VisibilityScope.ACADEMIC_YEAR -> Icons.Default.AccountBalance
    VisibilityScope.BATCH -> Icons.Default.Groups
}

@Composable
private fun OptionsSection(
    label: String,
    options: List<VisibilityOption>,
    selectedId: Int?,
    loading: Boolean,
    error: String?,
    emptyMessage: String,
    onRetry: () -> Unit,
    onSelect: (Int) -> Unit
) {
    when {
        loading -> CircularProgressIndicator(
            modifier = Modifier.padding(12.dp),
            color = VisibilityOrange
        )
        error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(error, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(contentColor = VisibilityOrange)
            ) { Text("Retry") }
        }
        options.isEmpty() -> Text(emptyMessage, style = MaterialTheme.typography.bodySmall)
        else -> OptionDropdown(
            label = "Select $label",
            options = options,
            selectedId = selectedId,
            onSelect = onSelect
        )
    }
}

@Composable
private fun OptionDropdown(
    label: String,
    options: List<VisibilityOption>,
    selectedId: Int?,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.id == selectedId }?.label ?: label
    androidx.compose.foundation.layout.Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VisibilityOrangeBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = VisibilityOrange
            )
        ) {
            Text(selectedLabel, modifier = Modifier.weight(1f), maxLines = 1)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(1.dp, VisibilityOrange, RoundedCornerShape(12.dp))
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option.label,
                            color = if (option.id == selectedId) VisibilityOrange else Color(0xFF292929)
                        )
                    },
                    modifier = Modifier.background(
                        if (option.id == selectedId) VisibilityOrangeLight else Color.White
                    ),
                    onClick = {
                        expanded = false
                        onSelect(option.id)
                    }
                )
            }
        }
    }
}

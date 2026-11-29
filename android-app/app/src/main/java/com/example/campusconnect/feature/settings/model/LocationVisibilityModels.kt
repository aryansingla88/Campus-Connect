package com.example.campusconnect.feature.settings.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.campusconnect.core.visibility.VisibilityScope
import com.example.campusconnect.feature.settings.ui.components.*

enum class LocationVisibilityId {
    PUBLIC, HIDDEN, CONNECTIONS_ONLY, CLUB, HOSTEL, COURSE, ACADEMIC_YEAR
}

data class LocationVisibilityOption(
    val id: LocationVisibilityId,
    val scope: VisibilityScope?,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBackground: Color
)

data class SelectableClub(
    val id: Int,
    val name: String,
    val isSelected: Boolean
)

object LocationVisibilityDefaults {

    fun options(): List<LocationVisibilityOption> = listOf(
        LocationVisibilityOption(
            id = LocationVisibilityId.PUBLIC,
            scope = VisibilityScope.PUBLIC,
            label = "Public",
            subtitle = "Anyone on campus can see your location",
            icon = Icons.Outlined.Public,
            iconTint = IconGreen,
            iconBackground = IconGreenBg
        ),
        LocationVisibilityOption(
            id = LocationVisibilityId.HIDDEN,
            scope = null,
            label = "Hidden",
            subtitle = "Your location is not visible to others",
            icon = Icons.Outlined.VisibilityOff,
            iconTint = Color(0xFF6B7280),
            iconBackground = Color(0xFFF1F2F4)
        ),
        LocationVisibilityOption(
            id = LocationVisibilityId.CONNECTIONS_ONLY,
            scope = VisibilityScope.CONNECTIONS,
            label = "Connections Only",
            subtitle = "Only your connections can see your location",
            icon = Icons.Outlined.People,
            iconTint = IconPurple,
            iconBackground = IconPurpleBg
        ),
        LocationVisibilityOption(
            id = LocationVisibilityId.CLUB,
            scope = VisibilityScope.CLUB,
            label = "Clubs",
            subtitle = "Only members of selected clubs can see",
            icon = Icons.Outlined.Groups,
            iconTint = IconOrange,
            iconBackground = IconOrangeBg
        ),
        LocationVisibilityOption(
            id = LocationVisibilityId.HOSTEL,
            scope = VisibilityScope.HOSTEL,
            label = "Hostel",
            subtitle = "Only students assigned to a selected hostel",
            icon = Icons.Outlined.House,
            iconTint = IconBlue,
            iconBackground = IconBlueBg
        ),
        LocationVisibilityOption(
            id = LocationVisibilityId.COURSE,
            scope = VisibilityScope.COURSE,
            label = "Course",
            subtitle = "Only students in a selected course",
            icon = Icons.Outlined.MenuBook,
            iconTint = IconTeal,
            iconBackground = IconTealBg
        ),
        LocationVisibilityOption(
            id = LocationVisibilityId.ACADEMIC_YEAR,
            scope = VisibilityScope.ACADEMIC_YEAR,
            label = "Academic year",
            subtitle = "Only students in a selected year or alumni",
            icon = Icons.Outlined.CalendarToday,
            iconTint = IconBlue,
            iconBackground = IconBlueBg
        )
    )
}

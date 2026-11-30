package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.core.ui.theme.OrangeLight
import com.example.campusconnect.core.ui.theme.OrangePrimary

/** Deeper red-orange used for the selected chip, brand mark and create button. */
internal val FeedAccentOrange = Color(0xFFFF5A0A)

/** Filled house with a square window. */
private val HomeWithWindowIcon: ImageVector = ImageVector.Builder(
    name = "HomeWithWindow",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
    moveTo(12f, 2.8f)
    lineTo(20.2f, 9.4f)
    lineTo(20.2f, 18.5f)
    quadTo(20.2f, 21f, 17.7f, 21f)
    lineTo(6.3f, 21f)
    quadTo(3.8f, 21f, 3.8f, 18.5f)
    lineTo(3.8f, 9.4f)
    close()
    moveTo(9.4f, 11.4f)
    lineTo(14.6f, 11.4f)
    lineTo(14.6f, 16.6f)
    lineTo(9.4f, 16.6f)
    close()
}.build()

private data class FloatingTabItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val floatingTabItems = listOf(
    FloatingTabItem("General", Icons.Outlined.Home, Icons.Outlined.Home),
    FloatingTabItem("Events", Icons.Outlined.CalendarMonth, Icons.Outlined.CalendarMonth),
    FloatingTabItem("Custom", Icons.Outlined.GridView, Icons.Outlined.GridView)
)

/**
 * Edge-attached bottom navigation.
 * Minimal selected state with orange icon, label and underline.
 */
@Composable
fun FloatingFeedTabBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                floatingTabItems.forEachIndexed { index, tab ->
                    val selected = selectedTab == index
                    val iconTint = if (selected) OrangePrimary else Color.Black
                    val labelTint = if (selected) OrangePrimary else Color(0xFF474747)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onTabSelected(index)
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(26.dp)
                        )

                        Text(
                            text = tab.label,
                            color = labelTint,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )

                        Box(
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(width = 28.dp, height = 3.dp)
                                .background(
                                    if (selected) OrangePrimary else Color.Transparent,
                                    RoundedCornerShape(50.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}

/** Orange gradient rounded-square create-post button. */
@Composable
fun GradientCreatePostFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(52.dp),
        shape = shape,
        containerColor = Color.Transparent,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFF7A1F),
                            FeedAccentOrange,
                            Color(0xFFF04400)
                        )
                    ),
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = "Create post",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
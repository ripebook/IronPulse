package com.example.gym.core.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gym.core.navigation.Screen
import com.example.gym.core.theme.*
import com.example.gym.core.util.LocalStrings

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun GymBottomBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val localizedNavItems = remember(strings) {
        listOf(
            BottomNavItem(
                screen = Screen.Dashboard,
                label = strings.navHome,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home
            ),
            BottomNavItem(
                screen = Screen.Calendar,
                label = strings.navCalendar,
                selectedIcon = Icons.Filled.DateRange,
                unselectedIcon = Icons.Outlined.DateRange
            ),
            BottomNavItem(
                screen = Screen.Settings,
                label = strings.navSettings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings
            )
        )
    }

    val selectedIndex = remember(currentRoute, localizedNavItems) {
        localizedNavItems.indexOfFirst { it.screen.route == currentRoute }.coerceAtLeast(0)
    }

    val dimensions = LocalGymDimensions.current
    Surface(
        modifier = modifier
            .widthIn(max = dimensions.bottomBarMaxWidth) 
            .padding(bottom = 16.dp)
            .navigationBarsPadding(),
        shape = androidx.compose.ui.graphics.RectangleShape,
        color = DarkSurface,
        contentColor = GymGreen,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, GymGreen)
    ) {
        val transition = updateTransition(targetState = selectedIndex, label = "GymBottomBarTransition")
        val animatedIndicatorOffset by transition.animateFloat(
            transitionSpec = {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            },
            label = "indicatorOffset"
        ) { state ->
            state.toFloat()
        }

        val tabCount = localizedNavItems.size
        val horizontalPadding = 12.dp
        val indicatorWidth = 20.dp

        Layout(
            content = {

                Box(
                    modifier = Modifier
                        .height(3.dp)
                        .width(indicatorWidth)
                        .background(
                            color = GymGreen,
                            shape = androidx.compose.ui.graphics.RectangleShape
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    localizedNavItems.forEach { item ->
                        val isSelected = currentRoute == item.screen.route
                        BottomNavItemButton(
                            item = item,
                            isSelected = isSelected,
                            onClick = { onNavigate(item.screen) }
                        )
                    }
                }

            },
            modifier = Modifier.fillMaxWidth()
        ) { measurables, constraints ->
            val indicatorMeasurable = measurables[0]
            val rowMeasurable = measurables[1]

            val rowPlaceable = rowMeasurable.measure(constraints)
            val containerWidth = rowPlaceable.width
            val indicatorPlaceable = indicatorMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0))

            layout(width = containerWidth, height = rowPlaceable.height) {
                rowPlaceable.placeRelative(0, 0)

                val horizontalPaddingPx = horizontalPadding.roundToPx()
                val rowWidthPx = containerWidth - (horizontalPaddingPx * 2)
                val tabWidthPx = rowWidthPx / tabCount
                val indicatorWidthPx = indicatorPlaceable.width

                val animatedOffset = animatedIndicatorOffset
                val indicatorX = horizontalPaddingPx + (tabWidthPx * animatedOffset) + (tabWidthPx - indicatorWidthPx) / 2

                indicatorPlaceable.placeRelative(indicatorX.toInt(), 0)
            }
        }
    }
}

@Composable
fun RowScope.BottomNavItemButton(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val transition = updateTransition(targetState = isSelected, label = "ButtonTransition_${item.label}")
    val iconScale by transition.animateFloat(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "iconScale"
    ) { selected ->
        if (selected) 1.15f else 1.0f
    }
    val contentColor by transition.animateColor(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "contentColor"
    ) { selected ->
        if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        }
    }

    Column(
        modifier = Modifier
            .weight(1f)
            .clickable(
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.label,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            tint = contentColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp.toNonScalingSp(),
            color = contentColor,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

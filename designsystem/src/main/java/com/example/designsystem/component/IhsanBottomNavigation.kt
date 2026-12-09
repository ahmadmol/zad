package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanMotion
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.rememberIhsanMotionEnabled

@Immutable
data class IhsanBottomNavDestination(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

@Composable
fun IhsanBottomNavigation(
    destinations: List<IhsanBottomNavDestination>, selectedIndex: Int,
    onDestinationSelected: (Int) -> Unit, modifier: Modifier = Modifier
) {
    require(selectedIndex in destinations.indices)
    val minHeight = IhsanTheme.dimens.bottomNavigationMinHeight * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Surface(modifier.semantics { testTag = "ihsan_bottom_navigation" }, color = IhsanTheme.colors.navigationSurface) {
        Column {
            HorizontalDivider(color = IhsanTheme.colors.navigationOutline)
            Row(
                Modifier.fillMaxWidth().selectableGroup().heightIn(min = minHeight).height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val fraction by animateFloatAsState(
                        if (selected) 1f else 0f,
                        animationSpec = tween(if (rememberIhsanMotionEnabled()) IhsanMotion.Standard else 0),
                        label = "navigationSelection"
                    )
                    IhsanBottomNavigationItem(fraction, selected, { onDestinationSelected(index) },
                        item.icon, item.selectedIcon, item.label, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
fun IhsanNavigationRail(
    destinations: List<IhsanBottomNavDestination>,
    selectedIndex: Int,
    onDestinationSelected: (Int) -> Unit
) {
    val colors = IhsanTheme.colors
    Surface(color = colors.navigationSurface, border = BorderStroke(1.dp, colors.navigationOutline)) {
        Column(
            Modifier.fillMaxHeight().widthIn(min = 80.dp, max = 120.dp)
                .statusBarsPadding().navigationBarsPadding().width(IntrinsicSize.Max)
                .padding(vertical = 12.dp).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            destinations.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val fraction by animateFloatAsState(
                    if (selected) 1f else 0f,
                    animationSpec = tween(if (rememberIhsanMotionEnabled()) IhsanMotion.Standard else 0),
                    label = "railSelection"
                )
                IhsanBottomNavigationItem(fraction, selected, { onDestinationSelected(index) },
                    item.icon, item.selectedIcon, item.label, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun IhsanBottomNavigationItem(selectionFraction: Float, selected: Boolean, onClick: () -> Unit,
    icon: ImageVector, selectedIcon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val tokens = IhsanTheme.colors
    val color = lerp(tokens.unselectedContent, tokens.navigationIndicator, selectionFraction)
    Column(modifier.heightIn(min = IhsanTheme.dimens.minTouchTarget)
        .selectable(selected = selected, role = Role.Tab, interactionSource = remember { MutableInteractionSource() },
            indication = null, onClick = onClick)
        .semantics { contentDescription = label }
        .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            Modifier.widthIn(max = 60.dp).fillMaxWidth().height(32.dp)
                .background(tokens.navigationIconHalo.copy(alpha = selectionFraction), RoundedCornerShape(50))
                .semantics { if (selected) testTag = "ihsan_bottom_nav_indicator" },
            contentAlignment = Alignment.Center
        ) {
            Icon(if (selected) selectedIcon else icon, null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        BottomNavigationLabel(label, selectionFraction, Modifier.clearAndSetSemantics {})
    }
}

@Composable
internal fun BottomNavigationLabel(text: String, selectionFraction: Float, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        fontWeight = if (selectionFraction > .5f) FontWeight.Bold else FontWeight.Medium,
        color = lerp(IhsanTheme.colors.unselectedContent, IhsanTheme.colors.navigationIndicator, selectionFraction))
}

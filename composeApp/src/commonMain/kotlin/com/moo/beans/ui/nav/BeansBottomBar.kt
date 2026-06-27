package com.moo.beans.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.moo.beans.ui.Screen

val BeansBarHeight = 72.dp
val BeansFabSize = 56.dp

/** A tab is selected for its own route and any drill-down route nested under it, e.g. "settings/x". */
private fun isRouteSelected(currentRoute: String?, tabRoute: String): Boolean =
    currentRoute == tabRoute || currentRoute?.startsWith("$tabRoute/") == true

/**
 * Five-slot bottom navigation: four tabs flanking a centered circular FAB.
 * The FAB sits inside the bar (not docked above it).
 */
@Composable
fun BeansBottomBar(
    tabs: List<Screen>,
    currentRoute: String?,
    onTabSelected: (Screen) -> Unit,
) {
    Surface(tonalElevation = 0.dp, shadowElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(BeansBarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.take(2).forEach { screen ->
                BarItem(screen, isRouteSelected(currentRoute, screen.route)) { onTabSelected(screen) }
            }
            // Reserve the center slot. The + FAB is drawn as a persistent overlay above the bar
            // (see MainScreen) so its +→× rotation is continuous, never a swap; tapping it opens the
            // AddReceiptSheet modal bottom sheet.
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(BeansFabSize))
            }
            tabs.drop(2).forEach { screen ->
                BarItem(screen, isRouteSelected(currentRoute, screen.route)) { onTabSelected(screen) }
            }
        }
    }
}

@Composable
private fun RowScope.BarItem(
    screen: Screen,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val color by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "barItemColor",
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 44.dp),
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(screen.icon, contentDescription = screen.label, tint = color)
        Spacer(Modifier.height(4.dp))
        Text(screen.label, color = color, style = MaterialTheme.typography.labelMedium)
    }
}

/** The centered circular `+` action button. Shared by the bottom bar and the speed-dial overlay. */
@Composable
fun BeansFab(onClick: () -> Unit, expanded: Boolean) {
    // A 45° rotation turns the "+" into an "×" while the add menu is open.
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(),
        label = "fabRotation",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.size(BeansFabSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Filled.Add,
                contentDescription = if (expanded) "Close menu" else "Add receipt",
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

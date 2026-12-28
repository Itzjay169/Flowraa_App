package com.flowra.flowra.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.flowra.flowra.ui.motion.GsapEase
import kotlin.math.abs
import kotlin.math.min
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.LocalAstryxTheme

data class FooterNavItem(
    val icon: ImageVector,
    val activeIcon: ImageVector,
    val label: String,
    val tooltip: String,
)

object AppFooterConfig {
    val items: List<FooterNavItem> = listOf(
        FooterNavItem(
            icon = Icons.Outlined.Home,
            activeIcon = Icons.Rounded.Home,
            label = "Home",
            tooltip = "Home Dashboard",
        ),
        FooterNavItem(
            icon = Icons.Outlined.CalendarMonth,
            activeIcon = Icons.Rounded.CalendarMonth,
            label = "Timetable",
            tooltip = "Timetable & Tasks",
        ),
        FooterNavItem(
            icon = Icons.Outlined.AccountBalanceWallet,
            activeIcon = Icons.Rounded.AccountBalanceWallet,
            label = "Expenses",
            tooltip = "Expenses & Budget",
        ),
        FooterNavItem(
            icon = Icons.Outlined.BarChart,
            activeIcon = Icons.Rounded.BarChart,
            label = "Reports",
            tooltip = "Reports & Analytics",
        ),
        FooterNavItem(
            icon = Icons.Outlined.Settings,
            activeIcon = Icons.Rounded.Settings,
            label = "Settings",
            tooltip = "Settings & Notifications",
        ),
    )
}

@Composable
fun AppFooter(
    currentIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ax = LocalAstryxTheme.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ax.bgSurface),
    ) {
        AstryxDivider()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = navBottom)
                .height(60.dp),
        ) {
            val tabWidth = maxWidth / AppFooterConfig.items.size
            // Like React Bits' GooeyNav: the leading edge moves faster than the trailing one.
            val target = currentIndex.toFloat()
            val lead by animateFloatAsState(target, spring(dampingRatio = 0.8f, stiffness = 600f), label = "tabLead")
            val trail by animateFloatAsState(target, spring(dampingRatio = 0.9f, stiffness = 220f), label = "tabTrail")
            val pillWidth = 56.dp
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((tabWidth * min(lead, trail) + (tabWidth - pillWidth) / 2).roundToPx(), 5.dp.roundToPx())
                    }
                    .width(pillWidth + tabWidth * abs(lead - trail))
                    .height(30.dp)
                    .background(ax.accentMuted, RoundedCornerShape(AstryxRadius.full)),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                AppFooterConfig.items.forEachIndexed { index, item ->
                    val isSelected = index == currentIndex
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) ax.accent else ax.textSecondary,
                        animationSpec = tween(AstryxMotion.FAST_MS, easing = AstryxMotion.standardEasing),
                        label = "tabColor",
                    )
                    val pop = remember { Animatable(1f) }
                    LaunchedEffect(isSelected) {
                        if (isSelected) {
                            pop.snapTo(0.7f)
                            pop.animateTo(1f, tween(AstryxMotion.MEDIUM_MS, easing = GsapEase.backOut))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(AstryxRadius.element))
                            .semantics { contentDescription = item.tooltip }
                            .clickable(role = Role.Tab) { onTabSelected(index) }
                            .padding(top = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(modifier = Modifier.height(30.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSelected) item.activeIcon else item.icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = pop.value
                                        scaleY = pop.value
                                    },
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = fg,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

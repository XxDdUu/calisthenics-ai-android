package com.calisthenics.ai.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.R
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Elevated
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.MutedText
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.theme.SubtleBorder

val LocalOpenNavigationSidebar = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun SidebarMenuIconButton(
    tint: Color = PrimaryText,
    modifier: Modifier = Modifier
) {
    val openSidebar = LocalOpenNavigationSidebar.current ?: return
    IconButton(onClick = openSidebar, modifier = modifier) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = stringResource(R.string.open_navigation_menu),
            tint = tint
        )
    }
}

enum class SidebarSection(@StringRes val titleRes: Int) {
    MAIN(R.string.sidebar_section_main),
    TOOLS(R.string.sidebar_section_tools),
    COMMUNITY(R.string.sidebar_section_community),
    ACCOUNT(R.string.sidebar_section_account),
    ADMIN(R.string.sidebar_section_admin)
}

data class SidebarDestination(
    val route: String,
    val matchRouteTemplate: String,
    @StringRes val labelRes: Int,
    val section: SidebarSection,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isTopLevelTab: Boolean = false,
    val badgeCount: Int = 0
)

internal fun buildHomeSidebarDestinations(
    isAdmin: Boolean,
    coachingBadgeCount: Int = 0
): List<SidebarDestination> {
    val base = listOf(
        // MAIN
        SidebarDestination(
            route = Screen.Home.route,
            matchRouteTemplate = Screen.Home.route,
            labelRes = R.string.nav_home,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            isTopLevelTab = true
        ),
        SidebarDestination(
            route = Screen.Training.route,
            matchRouteTemplate = Screen.Training.route,
            labelRes = R.string.loc_workout_plans_title,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.FitnessCenter,
            unselectedIcon = Icons.Outlined.FitnessCenter,
            isTopLevelTab = true
        ),
        SidebarDestination(
            route = Screen.ExerciseTrees.route,
            matchRouteTemplate = Screen.ExerciseTrees.route,
            labelRes = R.string.nav_exercise_trees,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.AccountTree,
            unselectedIcon = Icons.Outlined.AccountTree
        ),
        SidebarDestination(
            route = Screen.WorkoutHistory.route,
            matchRouteTemplate = Screen.WorkoutHistory.route,
            labelRes = R.string.workout_history,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.History,
            unselectedIcon = Icons.Outlined.History
        ),
        SidebarDestination(
            route = Screen.PersonalRecords.route,
            matchRouteTemplate = Screen.PersonalRecords.route,
            labelRes = R.string.personal_records,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents
        ),
        SidebarDestination(
            route = Screen.BodyMetrics.route,
            matchRouteTemplate = Screen.BodyMetrics.route,
            labelRes = R.string.body_metrics,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.MonitorWeight,
            unselectedIcon = Icons.Outlined.MonitorWeight
        ),
        SidebarDestination(
            route = Screen.Recovery.route,
            matchRouteTemplate = Screen.Recovery.route,
            labelRes = R.string.nav_recovery,
            section = SidebarSection.MAIN,
            selectedIcon = Icons.Filled.HealthAndSafety,
            unselectedIcon = Icons.Outlined.HealthAndSafety
        ),
        // TOOLS
        SidebarDestination(
            route = Screen.Analysis.route,
            matchRouteTemplate = Screen.Analysis.route,
            labelRes = R.string.nav_analysis,
            section = SidebarSection.TOOLS,
            selectedIcon = Icons.Filled.AutoGraph,
            unselectedIcon = Icons.Outlined.AutoGraph,
            isTopLevelTab = true
        ),
        SidebarDestination(
            route = Screen.LiveAnalysis.createRoute("SQUAT"),
            matchRouteTemplate = Screen.LiveAnalysis.route,
            labelRes = R.string.nav_live_analysis,
            section = SidebarSection.TOOLS,
            selectedIcon = Icons.Filled.Videocam,
            unselectedIcon = Icons.Outlined.Videocam
        ),
        SidebarDestination(
            route = Screen.LiveAnalysisHistory.route,
            matchRouteTemplate = Screen.LiveAnalysisHistory.route,
            labelRes = R.string.live_analysis_history,
            section = SidebarSection.TOOLS,
            selectedIcon = Icons.Filled.VideoLibrary,
            unselectedIcon = Icons.Outlined.VideoLibrary
        ),
        SidebarDestination(
            route = Screen.AiWorkoutPlanner.createRoute(),
            matchRouteTemplate = Screen.AiWorkoutPlanner.route,
            labelRes = R.string.ai_workout_planner_title,
            section = SidebarSection.TOOLS,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome
        ),
        SidebarDestination(
            route = Screen.TrainingAnalytics.route,
            matchRouteTemplate = Screen.TrainingAnalytics.route,
            labelRes = R.string.loc_training_analytics,
            section = SidebarSection.TOOLS,
            selectedIcon = Icons.Filled.BarChart,
            unselectedIcon = Icons.Outlined.BarChart
        ),
        SidebarDestination(
            route = Screen.AiChat.createRoute(),
            matchRouteTemplate = Screen.AiChat.route,
            labelRes = R.string.nav_ai_coach,
            section = SidebarSection.TOOLS,
            selectedIcon = Icons.Filled.Psychology,
            unselectedIcon = Icons.Outlined.Psychology
        ),
        // COMMUNITY
        SidebarDestination(
            route = Screen.Coach.route,
            matchRouteTemplate = Screen.Coach.route,
            labelRes = R.string.nav_coaching,
            section = SidebarSection.COMMUNITY,
            selectedIcon = Icons.Filled.Groups,
            unselectedIcon = Icons.Outlined.Groups,
            isTopLevelTab = true,
            badgeCount = coachingBadgeCount
        ),
        SidebarDestination(
            route = Screen.Chat.route,
            matchRouteTemplate = Screen.Chat.route,
            labelRes = R.string.messages,
            section = SidebarSection.COMMUNITY,
            selectedIcon = Icons.Filled.ChatBubble,
            unselectedIcon = Icons.Outlined.ChatBubbleOutline,
            isTopLevelTab = true
        ),
        // ACCOUNT
        SidebarDestination(
            route = Screen.Notifications.route,
            matchRouteTemplate = Screen.Notifications.route,
            labelRes = R.string.nav_notifications,
            section = SidebarSection.ACCOUNT,
            selectedIcon = Icons.Filled.Notifications,
            unselectedIcon = Icons.Outlined.Notifications
        ),
        SidebarDestination(
            route = Screen.Profile.route,
            matchRouteTemplate = Screen.Profile.route,
            labelRes = R.string.nav_profile,
            section = SidebarSection.ACCOUNT,
            selectedIcon = Icons.Filled.Person,
            unselectedIcon = Icons.Outlined.Person,
            isTopLevelTab = true
        ),
        SidebarDestination(
            route = Screen.Settings.route,
            matchRouteTemplate = Screen.Settings.route,
            labelRes = R.string.settings,
            section = SidebarSection.ACCOUNT,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings
        ),
        SidebarDestination(
            route = Screen.SwitchAccount.route,
            matchRouteTemplate = Screen.SwitchAccount.route,
            labelRes = R.string.switch_account,
            section = SidebarSection.ACCOUNT,
            selectedIcon = Icons.Filled.SwitchAccount,
            unselectedIcon = Icons.Outlined.SwitchAccount
        )
    )

    return if (isAdmin) {
        base + SidebarDestination(
            route = Screen.AdminDashboard.route,
            matchRouteTemplate = Screen.AdminDashboard.route,
            labelRes = R.string.nav_admin,
            section = SidebarSection.ADMIN,
            selectedIcon = Icons.Filled.AdminPanelSettings,
            unselectedIcon = Icons.Outlined.AdminPanelSettings,
            isTopLevelTab = true
        )
    } else {
        base
    }
}

@Composable
fun HomeSidebarContent(
    currentRoute: String?,
    isAdmin: Boolean,
    coachingBadgeCount: Int,
    onSelectDestination: (SidebarDestination) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val destinations = remember(isAdmin, coachingBadgeCount) {
        buildHomeSidebarDestinations(
            isAdmin = isAdmin,
            coachingBadgeCount = coachingBadgeCount
        )
    }
    val groupedDestinations = remember(destinations) {
        destinations.groupBy { it.section }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Accent.copy(alpha = 0.28f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.sidebar_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Elevated)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close_navigation_menu),
                    tint = SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = SubtleBorder)
        Spacer(modifier = Modifier.height(8.dp))

        // Scrollable sections
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SidebarSection.entries.forEach { section ->
                val sectionItems = groupedDestinations[section].orEmpty()
                if (sectionItems.isNotEmpty()) {
                    if (section != SidebarSection.MAIN) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text(
                        text = stringResource(section.titleRes).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = MutedText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    sectionItems.forEach { destination ->
                        val isActive = currentRoute == destination.matchRouteTemplate ||
                            currentRoute == destination.route
                        HomeSidebarItem(
                            destination = destination,
                            selected = isActive,
                            onClick = { onSelectDestination(destination) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HomeSidebarItem(
    destination: SidebarDestination,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appColors = LocalAppColors.current
    val activeFillAlpha = if (appColors.isDark) 0.13f else 0.10f
    val containerColor = if (selected) Accent.copy(alpha = activeFillAlpha) else Color.Transparent
    val borderColor = if (selected) Accent.copy(alpha = 0.28f) else Color.Transparent
    val iconColor = if (selected) Accent else SecondaryText
    val textColor = if (selected) PrimaryText else PrimaryText.copy(alpha = 0.85f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = if (selected) BorderStroke(1.dp, borderColor) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (selected) Accent else Color.Transparent)
            )
            Icon(
                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(destination.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (destination.badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = Accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (destination.badgeCount > 99) "99+" else destination.badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

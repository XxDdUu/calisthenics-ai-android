package com.calisthenics.ai.ui.main

import com.calisthenics.ai.R

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.calisthenics.ai.domain.model.AnalysisResult
import com.calisthenics.ai.ui.components.DarkCard
import com.calisthenics.ai.ui.components.EmptyState
import com.calisthenics.ai.ui.components.HomeTopBarActions
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.home.GettingStartedCompactBanner
import com.calisthenics.ai.ui.home.GettingStartedOnboardingHost
import com.calisthenics.ai.ui.home.GettingStartedOnboardingModal
import com.calisthenics.ai.ui.home.GettingStartedProgramBottomSheet
import com.calisthenics.ai.ui.home.HomeViewModel
import com.calisthenics.ai.domain.model.WorkoutDayOfWeek
import com.calisthenics.ai.domain.model.WorkoutSession
import com.calisthenics.ai.ui.navigation.FloatingBottomBarDefaults
import com.calisthenics.ai.ui.today.TodayWorkoutSection

@Composable
fun HomeDashboard(
    onAnalysis: () -> Unit,
    onTraining: () -> Unit,
    onHistoryItem: (Long) -> Unit,
    onWorkoutDetails: (Long, WorkoutDayOfWeek) -> Unit,
    onStartWorkout: (Long, Long, String, Long?) -> Unit,
    onWorkoutHistory: () -> Unit,
    onResumeWorkout: (WorkoutSession) -> Unit,
    onAnalytics: (() -> Unit)? = null,
    onOpenBubble: (() -> Unit)? = null,
    onOpenAiPlanner: () -> Unit = {},
    onOpenWorkoutPlans: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    isSidebarOpen: Boolean = false,
    openProgramDetailsSignal: Boolean = false,
    onConsumeOpenProgramDetailsSignal: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUnreadNotificationCount()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openProgramDetailsSignal) {
        if (openProgramDetailsSignal) {
            viewModel.openProgramDetails()
            onConsumeOpenProgramDetailsSignal()
        }
    }

    if (state.showProgramDetails) {
        GettingStartedProgramBottomSheet(
            program = state.publishedProgram,
            onDismiss = viewModel::closeProgramDetails,
            onEnroll = viewModel::requestEnroll,
            isEnrolling = state.isEnrolling,
            onStartDay = { dayNum -> viewModel.startDayWorkout(dayNum, onResumeWorkout) },
            isStartingDay = state.isStartingDaySession,
            enrollmentError = state.enrollmentError,
            onDismissError = viewModel::clearEnrollmentError,
            onExploreAiPlanner = onOpenAiPlanner,
            onCreateWorkoutPlan = onOpenWorkoutPlans
        )
    }

    com.calisthenics.ai.ui.home.GettingStartedEnrollmentDialogs(
        showEnrollChoiceDialog = state.showEnrollChoiceDialog,
        showConflictDialog = state.showConflictDialog,
        conflicts = state.pendingScheduleConflicts,
        isBusy = state.isEnrolling || state.isCheckingConflicts,
        onDismissChoice = viewModel::dismissEnrollChoiceDialog,
        onSelectAddToWorkoutPlan = viewModel::enrollAddToWorkoutPlan,
        onSelectJustStart = viewModel::enrollJustStart,
        onDismissConflict = viewModel::dismissConflictDialog,
        onConfirmConflictAdd = viewModel::confirmConflictEnrollment
    )

    if (state.shouldShowOnboardingModal) {
        GettingStartedOnboardingModal(
            program = state.publishedProgram,
            onViewProgram = {
                viewModel.dismissToCompactBanner()
                viewModel.openProgramDetails()
            },
            onDismiss = viewModel::dismissToCompactBanner
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(
            top = 18.dp,
            bottom = FloatingBottomBarDefaults.ContentBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "home_top_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.loc_calisthenics_ai),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.analyze_form_ai),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HomeTopBarActions(
                    unreadCount = state.unreadNotificationCount,
                    unreadCountAvailable = state.unreadCountAvailable,
                    onNotificationsClick = onNotificationsClick,
                    onProfileClick = onProfileClick,
                    onMenuClick = onMenuClick,
                    isMenuOpen = isSidebarOpen
                )
            }
        }
        if (state.shouldShowCompactBanner) {
            item(key = "getting_started_compact_banner") {
                GettingStartedCompactBanner(
                    program = state.publishedProgram,
                    onViewProgram = viewModel::openProgramDetails,
                    onDismiss = viewModel::permanentlyDismissOnboarding
                )
            }
        }
        item {
            TodayWorkoutSection(
                onViewDetails = onWorkoutDetails,
                onStartWorkout = onStartWorkout,
                onViewPlans = onTraining,
                onViewHistory = onWorkoutHistory,
                onResumeSession = onResumeWorkout,
                onOpenBubble = onOpenBubble
            )
        }
        item(key = "home_quick_tools") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeFeatureCard(
                    title = stringResource(R.string.ai_analysis),
                    description = stringResource(R.string.review_your_form),
                    actionLabel = stringResource(R.string.common_start),
                    icon = Icons.Default.Videocam,
                    isPrimary = true,
                    onClick = onAnalysis,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 164.dp)
                        .testTag("home_card_ai_analysis")
                )
                HomeFeatureCard(
                    title = stringResource(R.string.analytics),
                    description = stringResource(R.string.track_overload_prs),
                    actionLabel = stringResource(R.string.common_view),
                    icon = Icons.Default.AutoGraph,
                    isPrimary = false,
                    onClick = onAnalytics,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 164.dp)
                        .testTag("home_card_analytics")
                )
            }
        }
        item(key = "home_recent_activity_header") {
            Text(
                text = stringResource(R.string.recent_activity),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryText,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        when {
            state.isLoadingHistory -> item { CircularProgressIndicator(Modifier.size(28.dp)) }
            state.error != null -> item {
                EmptyState(stringResource(R.string.history_unavailable), state.error ?: stringResource(R.string.could_not_load_history), stringResource(R.string.common_retry), viewModel::loadHistory)
            }
            state.history.isEmpty() -> item {
                EmptyState(stringResource(R.string.your_history_is_clear), stringResource(R.string.loc_complete_analysis_history))
            }
            else -> items(state.history.take(5), key = { it.id }) { result ->
                RecentAnalysisRow(result, onClick = { onHistoryItem(result.id) })
            }
        }
        item { Spacer(Modifier.size(12.dp)) }
    }
}

@Composable
fun HomeFeatureCard(
    title: String,
    description: String,
    actionLabel: String,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val cardShape = RoundedCornerShape(18.dp)
    val borderColor = if (isPrimary) {
        Accent.copy(alpha = 0.45f)
    } else {
        appColors.subtleBorder
    }
    val iconContainerColor: Color = if (isPrimary) {
        Accent.copy(alpha = 0.16f)
    } else {
        appColors.surfaceVariant
    }
    val iconTint: Color = if (isPrimary) Accent else PrimaryText

    DarkCard(
        modifier = modifier
            .clip(cardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isPrimary) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Accent.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = SecondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentAnalysisRow(result: AnalysisResult, onClick: () -> Unit) {
    DarkCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = result.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = result.createdAt,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            result.overallScore?.let { score ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${score.toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PlaceholderScreen(title: String, body: String) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DarkCard(Modifier.fillMaxWidth()) {
            EmptyState(stringResource(R.string.not_connected_yet), stringResource(R.string.feature_ready_no_data))
        }
    }
}

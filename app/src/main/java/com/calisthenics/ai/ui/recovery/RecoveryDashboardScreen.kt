package com.calisthenics.ai.ui.recovery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.calisthenics.ai.ui.components.EmptyState
import com.calisthenics.ai.ui.components.LoadingView
import com.calisthenics.ai.ui.navigation.SidebarMenuIconButton
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Elevated
import com.calisthenics.ai.ui.theme.Error
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryDashboardScreen(
    onBackClick: () -> Unit,
    onOpenDeloadPreview: (Long) -> Unit,
    viewModel: RecoveryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadDashboard()
    }

    LaunchedEffect(state.pendingNavigateToDeloadId) {
        val adjustmentId = state.pendingNavigateToDeloadId ?: return@LaunchedEffect
        viewModel.consumeNavigateToDeload()
        onOpenDeloadPreview(adjustmentId)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Recovery & Deload",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText
                        )
                        Text(
                            text = "Adaptive readiness & workload balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryText
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadDashboard(isRefresh = true) },
                        enabled = !state.isLoading && !state.isRefreshing
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = PrimaryText
                        )
                    }
                    SidebarMenuIconButton()
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Ink,
                    titleContentColor = PrimaryText
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openCheckinSheet() },
                containerColor = Accent,
                contentColor = Ink,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Check-in", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        if (state.isLoading && state.assessment == null && state.checkins.isEmpty()) {
            LoadingView(
                message = "Loading recovery insights...",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                state.error?.let { err ->
                    item(key = "error_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Error.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearError() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Pain safety banner first when triggered
                if (state.assessment?.isPainSafety == true) {
                    item(key = "pain_safety") {
                        PainSafetyBanner()
                    }
                }

                // Current assessment summary
                item(key = "current_assessment") {
                    RecoveryAssessmentCard(
                        assessment = state.assessment,
                        onLogCheckinClick = { viewModel.openCheckinSheet() }
                    )
                }

                // Active / completed monitoring progress card
                state.monitoringSession?.let { session ->
                    item(key = "monitoring_progress") {
                        MonitoringProgressCard(
                            session = session,
                            isCompleting = state.isCompletingMonitoring,
                            isCancelling = state.isCancellingMonitoring,
                            isCreatingDeload = state.isCreatingDeloadPreview,
                            onLogCheckinClick = { viewModel.openCheckinSheet() },
                            onCompleteClick = { viewModel.completeMonitoring() },
                            onCancelClick = { viewModel.cancelMonitoring() },
                            onCreateDeloadClick = {
                                viewModel.createDeloadPreview(
                                    assessmentId = session.finalAssessment?.id ?: state.assessment?.id,
                                    sessionId = session.id
                                )
                            }
                        )
                    }
                }

                // Deload / monitoring recommendation card (only when non-pain assessment exists)
                state.assessment?.takeIf { !it.isPainSafety }?.let { assessment ->
                    item(key = "recommendation_card") {
                        DeloadRecommendationCard(
                            assessment = assessment,
                            hasActiveMonitoring = state.monitoringSession?.isActive == true,
                            isCreatingDeload = state.isCreatingDeloadPreview,
                            isStartingMonitoring = state.isStartingMonitoring,
                            onCreateDeloadClick = {
                                viewModel.createDeloadPreview(
                                    assessmentId = assessment.id,
                                    sessionId = state.monitoringSession?.id
                                )
                            },
                            onMonitorFirstClick = { viewModel.openMonitoringDialog() }
                        )
                    }
                }

                // Trend chart
                item(key = "trend_chart") {
                    RecoveryTrendCard(
                        trendPoints = state.trendPoints,
                        trendDays = state.trendDays,
                        selectedMetric = state.selectedMetric,
                        onSelectDays = { viewModel.selectTrendDays(it) },
                        onSelectMetric = { viewModel.selectMetric(it) }
                    )
                }

                // History header
                item(key = "history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Check-in History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText
                        )
                        Text(
                            text = "${state.checkins.size} logged",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                    }
                }

                if (state.checkins.isEmpty()) {
                    item(key = "history_empty") {
                        EmptyState(
                            title = "No check-ins yet",
                            body = "Track energy, fatigue, sleep, soreness, or pain in under 15 seconds each day.",
                            action = "Log Today's Check-in",
                            onAction = { viewModel.openCheckinSheet() }
                        )
                    }
                } else {
                    items(
                        items = state.checkins,
                        key = { it.id ?: it.date.orEmpty() }
                    ) { checkin ->
                        RecoveryHistoryItem(checkin = checkin)
                    }
                }
            }
        }
    }

    if (state.isCheckinSheetOpen) {
        RecoveryCheckinSheet(
            draft = state.checkinDraft,
            isSubmitting = state.isSubmittingCheckin,
            onUpdateDraft = { viewModel.updateDraft(it) },
            onSubmit = { viewModel.submitCheckin() },
            onDismiss = { viewModel.closeCheckinSheet() }
        )
    }

    if (state.showMonitoringDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeMonitoringDialog() },
            containerColor = LocalAppColors.current.surface,
            title = {
                Text(
                    text = "Monitor Recovery First",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Your existing training plan will stay unchanged. Choose how many days you'd like to log daily check-ins before re-evaluating:",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 4, 5).forEach { days ->
                            val selected = state.selectedMonitoringDays == days
                            Surface(
                                onClick = { viewModel.selectMonitoringDays(days) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Accent else Elevated,
                                border = BorderStroke(1.dp, if (selected) Accent else Border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$days Days",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Ink else PrimaryText,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.startMonitoring(state.selectedMonitoringDays) },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                ) {
                    Text("Start Monitoring", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeMonitoringDialog() }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }
}

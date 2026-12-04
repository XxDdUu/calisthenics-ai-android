package com.calisthenics.ai.ui.recovery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.calisthenics.ai.domain.model.DeloadAdjustmentStatus
import com.calisthenics.ai.domain.model.DeloadExercise
import com.calisthenics.ai.domain.model.DeloadPlanPreview
import com.calisthenics.ai.domain.model.DeloadPrescription
import com.calisthenics.ai.domain.model.DeloadScheduleDay
import com.calisthenics.ai.ui.components.DarkCard
import com.calisthenics.ai.ui.components.ErrorView
import com.calisthenics.ai.ui.components.LoadingView
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Error
import com.calisthenics.ai.ui.theme.Info
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.MutedText
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.theme.SubtleBorder
import com.calisthenics.ai.ui.theme.Success
import com.calisthenics.ai.ui.theme.Warning
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeloadPlanPreviewScreen(
    adjustmentId: Long,
    onBackClick: () -> Unit,
    onViewPlansClick: () -> Unit,
    viewModel: RecoveryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(adjustmentId) {
        viewModel.loadDeloadPreview(adjustmentId)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val preview = state.activePreview

    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Deload Plan Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText
                        )
                        preview?.sourcePlanName?.let { source ->
                            Text(
                                text = "Based on $source",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Ink,
                    titleContentColor = PrimaryText
                )
            )
        },
        bottomBar = {
            if (preview != null && preview.isPending) {
                Surface(
                    color = LocalAppColors.current.surface,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.rejectDeload() },
                            enabled = !state.isApprovingDeload && !state.isRejectingDeload,
                            border = BorderStroke(1.dp, Border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (state.isRejectingDeload) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PrimaryText)
                            } else {
                                Text("Decline", color = PrimaryText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = { viewModel.openApprovalDialog() },
                            enabled = !state.isApprovingDeload && !state.isRejectingDeload,
                            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.4f)
                        ) {
                            if (state.isApprovingDeload) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Ink)
                            } else {
                                Text("Approve Deload Plan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        when {
            state.isLoadingPreview && preview == null -> {
                LoadingView(
                    message = "Loading deload preview...",
                    modifier = Modifier.padding(padding)
                )
            }
            preview == null -> {
                ErrorView(
                    message = state.error ?: "Unable to load deload preview.",
                    onRetry = { viewModel.loadDeloadPreview(adjustmentId) },
                    modifier = Modifier.padding(padding)
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Status banner if approved or rejected
                    if (preview.status == DeloadAdjustmentStatus.APPROVED) {
                        item(key = "approved_banner") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Success.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Success.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Success)
                                        Text(
                                            text = "Deload Plan Approved",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Success
                                        )
                                    }
                                    Text(
                                        text = "A new deload workout plan has been created. Your original plan is safely preserved.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PrimaryText
                                    )
                                    OutlinedButton(
                                        onClick = onViewPlansClick,
                                        border = BorderStroke(1.dp, Success),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("View Workout Plans", color = Success, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    } else if (preview.status == DeloadAdjustmentStatus.REJECTED) {
                        item(key = "rejected_banner") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LocalAppColors.current.surface,
                                border = BorderStroke(1.dp, Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "This deload proposal was declined. Your existing training plan remains unchanged.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    // Overview & key parameters
                    item(key = "overview") {
                        DeloadOverviewCard(preview = preview)
                    }

                    // Before vs After workload comparison
                    if (preview.workloadBefore != null || preview.workloadAfter != null) {
                        item(key = "workload") {
                            DeloadWorkloadComparisonCard(preview = preview)
                        }
                    }

                    // Rationale
                    if (preview.rationale.isNotEmpty()) {
                        item(key = "rationale") {
                            DarkCard(
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, Border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Why This Deload",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryText
                                    )
                                    preview.rationale.forEach { line ->
                                        Text(
                                            text = "• $line",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Weekly schedule section
                    if (preview.schedule.isNotEmpty()) {
                        item(key = "schedule_header") {
                            Text(
                                text = "Proposed Weekly Schedule",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText
                            )
                        }
                        items(
                            items = preview.schedule,
                            key = { "${it.dayOfWeek}_${it.sessionType}" }
                        ) { day ->
                            DeloadScheduleDayCard(day = day)
                        }
                    }

                    // Return-to-normal schedule
                    if (preview.returnToNormal.isNotEmpty()) {
                        item(key = "return_to_normal") {
                            DarkCard(
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, Info.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Return-to-Normal Schedule",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryText
                                    )
                                    preview.returnToNormal.forEach { step ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Info.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, Info.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = "Week +${step.weekOffset}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Info,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                step.volumePercent?.let { pct ->
                                                    Text(
                                                        text = "$pct% of normal volume",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = PrimaryText
                                                    )
                                                }
                                                step.note?.let { note ->
                                                    Text(
                                                        text = note,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SecondaryText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (state.showApprovalDialog && preview != null) {
        AlertDialog(
            onDismissRequest = { viewModel.closeApprovalDialog() },
            containerColor = LocalAppColors.current.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = Success)
                    Text(
                        text = "Confirm Deload Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Your existing workout plan (${preview.sourcePlanName ?: "current plan"}) is preserved and will NOT be deleted or overwritten.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Text(
                        text = "A separate deload plan will be created so you can return to your original program whenever you are ready.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    HorizontalDivider(color = SubtleBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Activate deload plan now",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Text(
                                text = "Otherwise saved as an inactive plan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                        }
                        Switch(
                            checked = state.activateOnApprove,
                            onCheckedChange = { viewModel.setActivateOnApprove(it) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.approveDeload() },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                ) {
                    Text("Create Deload Plan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeApprovalDialog() }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeloadOverviewCard(preview: DeloadPlanPreview) {
    DarkCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Deload Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = preview.status.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                preview.durationDays?.let { d -> OverviewChip("Duration", "$d days") }
                preview.volumeTargetPercent?.let { v -> OverviewChip("Volume Target", "$v%") }
                preview.intensity?.let { i -> OverviewChip("Intensity", i) }
                if (preview.avoidFailure) {
                    OverviewChip("Safety", "Avoid Failure (RPE ≤ 7)")
                }
            }
        }
    }
}

@Composable
private fun OverviewChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = LocalAppColors.current.surface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedText)
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PrimaryText)
        }
    }
}

@Composable
private fun DeloadWorkloadComparisonCard(preview: DeloadPlanPreview) {
    DarkCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Before vs After Volume",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PrimaryText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkloadBox(
                    title = "Current Plan",
                    weeklySets = preview.workloadBefore?.weeklySets,
                    sessions = preview.workloadBefore?.sessions,
                    avgRpe = preview.workloadBefore?.avgRpe,
                    tint = SecondaryText,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(20.dp)
                )
                WorkloadBox(
                    title = "Deload Plan",
                    weeklySets = preview.workloadAfter?.weeklySets,
                    sessions = preview.workloadAfter?.sessions,
                    avgRpe = preview.workloadAfter?.avgRpe,
                    tint = Accent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WorkloadBox(
    title: String,
    weeklySets: Int?,
    sessions: Int?,
    avgRpe: Double?,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = LocalAppColors.current.surface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tint)
            Text(
                text = "${weeklySets ?: "—"} sets/wk",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PrimaryText
            )
            Text(
                text = "${sessions ?: "—"} sessions",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
            avgRpe?.let { rpe ->
                Text(
                    text = "Avg RPE ${String.format(Locale.US, "%.1f", rpe)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText
                )
            }
        }
    }
}

@Composable
private fun DeloadScheduleDayCard(day: DeloadScheduleDay) {
    DarkCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = day.dayOfWeek ?: "Training Day",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                day.sessionType?.takeIf { it.isNotBlank() }?.let { type ->
                    Text(
                        text = type,
                        style = MaterialTheme.typography.labelSmall,
                        color = Accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (day.exercises.isEmpty()) {
                Text("Rest / light mobility", style = MaterialTheme.typography.bodySmall, color = MutedText)
            } else {
                day.exercises.forEachIndexed { idx, ex ->
                    if (idx > 0) HorizontalDivider(color = SubtleBorder)
                    DeloadExerciseRow(ex)
                }
            }
        }
    }
}

@Composable
private fun DeloadExerciseRow(exercise: DeloadExercise) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText,
                modifier = Modifier.weight(1f)
            )
            exercise.role?.takeIf { it.isNotBlank() }?.let { role ->
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Info.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = role,
                        style = MaterialTheme.typography.labelSmall,
                        color = Info,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formatPrescription(exercise.before),
                style = MaterialTheme.typography.bodySmall,
                color = MutedText
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = formatPrescription(exercise.after),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Accent
            )
        }

        exercise.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
    }
}

private fun formatPrescription(p: DeloadPrescription?): String {
    if (p == null) return "—"
    val sets = p.sets?.let { "${it}x" } ?: ""
    return when {
        p.holdSec != null -> "${sets}${p.holdSec}s hold"
        p.reps != null -> "${sets}${p.reps} reps"
        p.sets != null -> "${p.sets} sets"
        else -> "—"
    }
}

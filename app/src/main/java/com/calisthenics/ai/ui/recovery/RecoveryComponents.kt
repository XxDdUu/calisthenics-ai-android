package com.calisthenics.ai.ui.recovery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.RecoveryAction
import com.calisthenics.ai.domain.model.RecoveryAssessment
import com.calisthenics.ai.domain.model.RecoveryCheckin
import com.calisthenics.ai.domain.model.RecoveryConfidence
import com.calisthenics.ai.domain.model.RecoveryFatigueClass
import com.calisthenics.ai.domain.model.RecoveryMonitoringSession
import com.calisthenics.ai.domain.model.RecoveryStatus
import com.calisthenics.ai.domain.model.RecoveryTrend
import com.calisthenics.ai.domain.model.RecoveryTrendPoint
import com.calisthenics.ai.ui.components.DarkCard
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Elevated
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

@Composable
fun recoveryStatusColor(status: RecoveryStatus): Color = when (status) {
    RecoveryStatus.NORMAL -> Success
    RecoveryStatus.MONITORING -> Info
    RecoveryStatus.RECOVERY_CONCERN -> Warning
    RecoveryStatus.CONSIDER_DELOAD -> Warning
    RecoveryStatus.PAIN_REQUIRES_ATTENTION -> Error
    RecoveryStatus.UNKNOWN -> SecondaryText
}

fun recoveryStatusLabel(status: RecoveryStatus): String = when (status) {
    RecoveryStatus.NORMAL -> "Normal Recovery"
    RecoveryStatus.MONITORING -> "Monitoring"
    RecoveryStatus.RECOVERY_CONCERN -> "Recovery Concern"
    RecoveryStatus.CONSIDER_DELOAD -> "Consider Deload"
    RecoveryStatus.PAIN_REQUIRES_ATTENTION -> "Pain — Attention Needed"
    RecoveryStatus.UNKNOWN -> "Not Assessed"
}

fun recoveryTrendLabel(trend: RecoveryTrend): String = when (trend) {
    RecoveryTrend.IMPROVING -> "Improving"
    RecoveryTrend.STABLE -> "Stable"
    RecoveryTrend.DECLINING -> "Declining"
    RecoveryTrend.INSUFFICIENT_DATA -> "Insufficient Data"
}

fun recoveryConfidenceLabel(confidence: RecoveryConfidence): String = when (confidence) {
    RecoveryConfidence.LOW -> "Low confidence"
    RecoveryConfidence.MEDIUM -> "Medium confidence"
    RecoveryConfidence.HIGH -> "High confidence"
}

fun recoveryFatigueClassLabel(fatigueClass: RecoveryFatigueClass): String = when (fatigueClass) {
    RecoveryFatigueClass.NONE -> "No Fatigue Pattern"
    RecoveryFatigueClass.TEMPORARY_FATIGUE -> "Temporary Fatigue"
    RecoveryFatigueClass.ACCUMULATED_FATIGUE -> "Accumulated Fatigue"
    RecoveryFatigueClass.INSUFFICIENT_SLEEP -> "Insufficient Sleep"
    RecoveryFatigueClass.INCOMPLETE_MUSCLE_RECOVERY -> "Incomplete Muscle Recovery"
    RecoveryFatigueClass.POTENTIAL_INJURY -> "Potential Injury Signal"
    RecoveryFatigueClass.UNKNOWN -> "General"
}

@Composable
fun RecoveryStatusBadge(
    status: RecoveryStatus,
    modifier: Modifier = Modifier
) {
    val color = recoveryStatusColor(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = recoveryStatusLabel(status),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

@Composable
fun RecoveryTrendBadge(
    trend: RecoveryTrend,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = when (trend) {
        RecoveryTrend.IMPROVING -> Icons.AutoMirrored.Filled.TrendingUp to Success
        RecoveryTrend.STABLE -> Icons.AutoMirrored.Filled.TrendingFlat to Info
        RecoveryTrend.DECLINING -> Icons.AutoMirrored.Filled.TrendingDown to Warning
        RecoveryTrend.INSUFFICIENT_DATA -> Icons.Default.Timeline to SecondaryText
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = recoveryTrendLabel(trend),
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun PainSafetyBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Error.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Error.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.HealthAndSafety,
                contentDescription = null,
                tint = Error,
                modifier = Modifier.size(24.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Pain Safety Notice",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Error
                )
                Text(
                    text = "Significant or localized pain was reported. Please prioritize rest, avoid aggravating movements, and consider consulting a qualified healthcare or sports medicine professional. Deload plans are disabled while pain requires attention.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryText
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecoveryAssessmentCard(
    assessment: RecoveryAssessment?,
    onLogCheckinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DarkCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Current Assessment",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                if (assessment != null) {
                    RecoveryStatusBadge(status = assessment.status)
                }
            }

            if (assessment == null) {
                Text(
                    text = "Log your first daily recovery check-in to establish your baseline and get personalized readiness insights.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
                Button(
                    onClick = onLogCheckinClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Log Daily Check-in", fontWeight = FontWeight.SemiBold)
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecoveryTrendBadge(trend = assessment.trend)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LocalAppColors.current.surface,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = recoveryConfidenceLabel(assessment.confidence),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (assessment.fatigueClass != RecoveryFatigueClass.NONE &&
                        assessment.fatigueClass != RecoveryFatigueClass.UNKNOWN
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LocalAppColors.current.surface,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Text(
                                text = recoveryFatigueClassLabel(assessment.fatigueClass),
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LocalAppColors.current.surface,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = "${assessment.dataPoints} check-in${if (assessment.dataPoints == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                if (assessment.observations.isNotEmpty()) {
                    HorizontalDivider(color = SubtleBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        assessment.observations.forEach { obs ->
                            val iconTint = when (obs.severity?.uppercase()) {
                                "HIGH", "CRITICAL", "ERROR" -> Error
                                "MEDIUM", "WARNING" -> Warning
                                else -> Info
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = when (obs.severity?.uppercase()) {
                                        "HIGH", "CRITICAL", "ERROR" -> Icons.Default.ErrorOutline
                                        "MEDIUM", "WARNING" -> Icons.Default.Warning
                                        else -> Icons.Default.Info
                                    },
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(15.dp)
                                )
                                Text(
                                    text = obs.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeloadRecommendationCard(
    assessment: RecoveryAssessment,
    hasActiveMonitoring: Boolean,
    isCreatingDeload: Boolean,
    isStartingMonitoring: Boolean,
    onCreateDeloadClick: () -> Unit,
    onMonitorFirstClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (assessment.isPainSafety) {
        PainSafetyBanner(modifier = modifier)
        return
    }

    val recommendation = assessment.recommendation
    val actionTitle = when (recommendation?.action) {
        RecoveryAction.CREATE_DELOAD -> "Deload Week Recommended"
        RecoveryAction.REDUCE_WORKLOAD -> "Consider Reducing Workload"
        RecoveryAction.MONITOR_FIRST -> "Monitor Recovery First"
        RecoveryAction.CONTINUE -> "Ready to Continue Training"
        else -> "Recovery Guidance"
    }
    val actionBody = when (recommendation?.action) {
        RecoveryAction.CREATE_DELOAD ->
            "Accumulated fatigue signals suggest a structured deload week. Preview a reduced-volume deload plan — your current plan will stay preserved."
        RecoveryAction.REDUCE_WORKLOAD ->
            "You can preview a lighter deload plan or monitor your recovery signals for 3–5 days before making any change."
        RecoveryAction.MONITOR_FIRST ->
            "Not enough trend certainty yet for a deload. Monitor for 3–5 days with quick daily check-ins while keeping your existing plan unchanged."
        RecoveryAction.CONTINUE ->
            "Your recovery metrics look healthy. Stay consistent with your current training plan and keep logging check-ins."
        else ->
            "Keep logging daily recovery signals so the engine can track your readiness accurately."
    }

    DarkCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(
            1.dp,
            if (assessment.canOfferDeload) Warning.copy(alpha = 0.45f) else Border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (assessment.canOfferDeload) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (assessment.canOfferDeload) Warning else Accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = actionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
            }

            Text(
                text = actionBody,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )

            val showDeload = assessment.canOfferDeload
            val showMonitor = !hasActiveMonitoring && (assessment.canOfferMonitoring || recommendation?.action == RecoveryAction.MONITOR_FIRST)

            if (showDeload || showMonitor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showDeload) {
                        Button(
                            onClick = onCreateDeloadClick,
                            enabled = !isCreatingDeload && !isStartingMonitoring,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent,
                                contentColor = Ink
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isCreatingDeload) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Ink
                                )
                            } else {
                                Text(
                                    text = "Create Deload Plan",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (showMonitor) {
                        OutlinedButton(
                            onClick = onMonitorFirstClick,
                            enabled = !isCreatingDeload && !isStartingMonitoring,
                            border = BorderStroke(1.dp, Accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isStartingMonitoring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Accent
                                )
                            } else {
                                Text(
                                    text = "Monitor First",
                                    color = Accent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonitoringProgressCard(
    session: RecoveryMonitoringSession,
    isCompleting: Boolean,
    isCancelling: Boolean,
    isCreatingDeload: Boolean,
    onLogCheckinClick: () -> Unit,
    onCompleteClick: () -> Unit,
    onCancelClick: () -> Unit,
    onCreateDeloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DarkCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Info.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (session.isCompleted) "Monitoring Completed" else "Active Recovery Monitoring",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Info.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Info.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "${session.durationDays}-Day Window",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Info,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Explicit plan-unchanged notice
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LocalAppColors.current.surface,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = Success,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Your existing training plan is unchanged during monitoring. Log a quick check-in each day.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                }
            }

            // Progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Check-ins: ${session.checkinsSubmitted} / ${session.expectedCheckins}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Text(
                        text = "Day ${session.daysElapsed.coerceAtMost(session.durationDays)} of ${session.durationDays}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
                LinearProgressIndicator(
                    progress = { session.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Info,
                    trackColor = LocalAppColors.current.surface
                )
                if (!session.startDate.isNullOrBlank() && !session.endDate.isNullOrBlank()) {
                    Text(
                        text = "${session.startDate} → ${session.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                }
            }

            if (session.isCompleted) {
                val finalRec = session.finalRecommendation
                val finalAssessment = session.finalAssessment
                HorizontalDivider(color = SubtleBorder)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Final Outcome",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText
                        )
                        if (finalAssessment != null) {
                            RecoveryStatusBadge(status = finalAssessment.status)
                        }
                    }

                    val outcomeLabel = when (finalRec?.action) {
                        RecoveryAction.CONTINUE -> "Continue Current Plan — recovery signals stabilized."
                        RecoveryAction.REDUCE_WORKLOAD -> "Reduce Workload — moderate fatigue persisted; consider a lighter week."
                        RecoveryAction.CREATE_DELOAD -> "Create Deload Plan — fatigue persisted across the monitoring window."
                        RecoveryAction.SEEK_ATTENTION -> "Pain requires attention — rest and consult a professional."
                        else -> "Monitoring finished. Review your latest assessment."
                    }
                    Text(
                        text = outcomeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )

                    val isPain = finalAssessment?.isPainSafety == true || finalRec?.action == RecoveryAction.SEEK_ATTENTION
                    if (!isPain && (finalRec?.action == RecoveryAction.CREATE_DELOAD || finalRec?.action == RecoveryAction.REDUCE_WORKLOAD)) {
                        Button(
                            onClick = onCreateDeloadClick,
                            enabled = !isCreatingDeload,
                            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isCreatingDeload) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Ink)
                            } else {
                                Text("Preview Deload Plan", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onLogCheckinClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Log Check-in", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onCompleteClick,
                        enabled = !isCompleting && !isCancelling,
                        border = BorderStroke(1.dp, Info),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isCompleting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Info)
                        } else {
                            Text("Evaluate Now", color = Info, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
                TextButton(
                    onClick = onCancelClick,
                    enabled = !isCancelling && !isCompleting,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = if (isCancelling) "Cancelling..." else "Cancel Monitoring",
                        color = SecondaryText,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun RecoveryTrendCard(
    trendPoints: List<RecoveryTrendPoint>,
    trendDays: Int,
    selectedMetric: RecoveryMetric,
    onSelectDays: (Int) -> Unit,
    onSelectMetric: (RecoveryMetric) -> Unit,
    modifier: Modifier = Modifier
) {
    DarkCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recovery Trends",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 14, 30).forEach { days ->
                        val selected = trendDays == days
                        Surface(
                            onClick = { onSelectDays(days) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Accent.copy(alpha = 0.18f) else LocalAppColors.current.surface,
                            border = BorderStroke(1.dp, if (selected) Accent else SubtleBorder)
                        ) {
                            Text(
                                text = "${days}d",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Accent else SecondaryText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecoveryMetric.entries.forEach { metric ->
                    val selected = metric == selectedMetric
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMetric(metric) },
                        label = {
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Accent.copy(alpha = 0.18f),
                            selectedLabelColor = Accent,
                            containerColor = LocalAppColors.current.surface,
                            labelColor = SecondaryText
                        )
                    )
                }
            }

            val nonNullValues = trendPoints.mapNotNull { selectedMetric.extractValue(it) }
            if (trendPoints.isEmpty() || nonNullValues.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LocalAppColors.current.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No ${selectedMetric.label.lowercase()} data reported in the last $trendDays days.\nMissing days are never fabricated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                val lineColor = when (selectedMetric) {
                    RecoveryMetric.ENERGY -> Success
                    RecoveryMetric.FATIGUE -> Warning
                    RecoveryMetric.SORENESS -> Error
                    RecoveryMetric.SLEEP -> Info
                }
                val gridColor = SubtleBorder
                val chartBg = LocalAppColors.current.surface

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(chartBg)
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                            val w = size.width
                            val h = size.height
                            val minY = selectedMetric.minValue
                            val maxY = selectedMetric.maxValue
                            val rangeY = (maxY - minY).coerceAtLeast(1f)

                            // Horizontal guide lines
                            for (i in 0..2) {
                                val y = h * (i / 2f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val count = trendPoints.size
                            fun xForIndex(idx: Int): Float =
                                if (count <= 1) w / 2f else (idx.toFloat() / (count - 1)) * w

                            fun yForValue(v: Double): Float {
                                val clamped = v.toFloat().coerceIn(minY, maxY)
                                val frac = (clamped - minY) / rangeY
                                return h - (frac * h)
                            }

                            // Draw segments ONLY between consecutive non-null points (honest gaps!)
                            var prevOffset: Offset? = null
                            trendPoints.forEachIndexed { idx, pt ->
                                val v = selectedMetric.extractValue(pt)
                                if (v == null) {
                                    prevOffset = null // break line on missing day
                                } else {
                                    val curr = Offset(xForIndex(idx), yForValue(v))
                                    prevOffset?.let { prev ->
                                        drawLine(
                                            color = lineColor,
                                            start = prev,
                                            end = curr,
                                            strokeWidth = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                    drawCircle(
                                        color = lineColor,
                                        radius = 4.dp.toPx(),
                                        center = curr
                                    )
                                    prevOffset = curr
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = trendPoints.firstOrNull()?.date?.takeLast(5).orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                        val avg = nonNullValues.average()
                        Text(
                            text = "Avg: ${String.format(Locale.US, "%.1f", avg)}${selectedMetric.unit} (${nonNullValues.size}/${trendPoints.size} days)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                        Text(
                            text = trendPoints.lastOrNull()?.date?.takeLast(5).orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecoveryHistoryItem(
    checkin: RecoveryCheckin,
    modifier: Modifier = Modifier
) {
    DarkCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = checkin.date ?: "Unknown date",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                if (!checkin.source.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = LocalAppColors.current.surface,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = if (checkin.source.equals("AI_CHAT", ignoreCase = true)) "AI Chat" else "Check-in",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                checkin.energy?.let { MetricPill("Energy", "$it/5", Success) }
                checkin.fatigue?.let { MetricPill("Fatigue", "$it/5", Warning) }
                checkin.sleepHours?.let {
                    MetricPill("Sleep", "${String.format(Locale.US, "%.1f", it)}h", Info)
                }
                checkin.sleepQuality?.let { MetricPill("Sleep Q", "$it/5", Info) }
                checkin.soreness?.let { MetricPill("Soreness", "$it/5", Warning) }
                checkin.motivation?.let { MetricPill("Motivation", "$it/5", Accent) }
                checkin.painLevel?.let { lvl ->
                    val label = if (!checkin.painArea.isNullOrBlank()) "$lvl/10 (${checkin.painArea})" else "$lvl/10"
                    MetricPill("Pain", label, if (lvl >= 5) Error else Warning)
                }
            }

            if (!checkin.notes.isNullOrBlank()) {
                Text(
                    text = checkin.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
    ) {
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryText,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

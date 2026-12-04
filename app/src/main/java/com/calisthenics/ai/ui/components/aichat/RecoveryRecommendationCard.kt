package com.calisthenics.ai.ui.components.aichat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.RecoveryCardAction
import com.calisthenics.ai.ui.recovery.RecoveryStatusBadge
import com.calisthenics.ai.ui.recovery.RecoveryTrendBadge
import com.calisthenics.ai.ui.recovery.recoveryConfidenceLabel
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Error
import com.calisthenics.ai.ui.theme.Info
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.theme.SubtleBorder
import com.calisthenics.ai.ui.theme.Success

/**
 * Interactive Recovery Recommendation Card rendered inside AI Chat for RECOVERY_CARD metadata.
 * - Pain/safety states show a prominent safety notice and NEVER show a deload CTA.
 * - Action buttons call Recovery REST APIs directly (never via LLM).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecoveryRecommendationCard(
    card: AiActionCard.RecoveryCard,
    isBusy: Boolean,
    monitoringStartedNotice: String?,
    onCreateDeloadPlan: () -> Unit,
    onMonitorFirst: (durationDays: Int) -> Unit,
    onOpenRecoveryDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPainSafety = card.safetyPain || card.assessment.isPainSafety
    val borderColor = if (isPainSafety) Error.copy(alpha = 0.45f) else Border

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LocalAppColors.current.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecoveryStatusBadge(status = card.assessment.status)
                if (card.signalsSaved) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Check-in saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = Success,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecoveryTrendBadge(trend = card.assessment.trend)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LocalAppColors.current.surfaceVariant,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = recoveryConfidenceLabel(card.assessment.confidence),
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (card.assessment.observations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    card.assessment.observations.take(3).forEach { obs ->
                        Text(
                            text = "• ${obs.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (isPainSafety) {
                HorizontalDivider(color = Error.copy(alpha = 0.25f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = Error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pain safety notice: prioritize rest and consider consulting a qualified healthcare professional. Deload plans are not offered while pain requires attention.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Error,
                        fontSize = 12.sp
                    )
                }
            } else {
                if (!monitoringStartedNotice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Info.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Info.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = monitoringStartedNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryText,
                                fontSize = 12.sp
                            )
                            TextButton(
                                onClick = onOpenRecoveryDashboard,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = "View Recovery Monitoring",
                                    color = Info,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else if (card.actions.isNotEmpty()) {
                    HorizontalDivider(color = SubtleBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        card.actions.forEach { action ->
                            when (action.id) {
                                RecoveryCardAction.CREATE_DELOAD_PLAN -> {
                                    Button(
                                        onClick = onCreateDeloadPlan,
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Accent,
                                            contentColor = Ink
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 2.dp,
                                                color = Ink
                                            )
                                        } else {
                                            Text(
                                                text = action.label?.takeIf { it.isNotBlank() } ?: "Create Deload Plan",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                RecoveryCardAction.MONITOR_FIRST -> {
                                    val days = (action.durationDays ?: 4).coerceIn(3, 5)
                                    OutlinedButton(
                                        onClick = { onMonitorFirst(days) },
                                        enabled = !isBusy,
                                        border = BorderStroke(1.dp, Accent),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = action.label?.takeIf { it.isNotBlank() } ?: "Monitor First ($days days)",
                                            color = Accent,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (card.activeSessionId != null && monitoringStartedNotice.isNullOrBlank()) {
                    TextButton(
                        onClick = onOpenRecoveryDashboard,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Open Active Monitoring",
                            color = Info,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

package com.calisthenics.ai.ui.components.aichat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.ExercisePrescriptionValues
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanOperationType
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewDayDiff
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewItem
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import com.calisthenics.ai.ui.theme.LocalAppColors

/**
 * Pure formatting and styling helpers for [WorkoutPlanPreviewCard], kept JVM-testable.
 */
object WorkoutPlanPreviewFormatter {

    fun formatPrescription(values: ExercisePrescriptionValues?): String {
        if (values == null) return ""
        if (values.orderedExerciseNames.isNotEmpty()) {
            return values.orderedExerciseNames.joinToString(" → ")
        }
        if (values.restDay == true) {
            return "Rest Day"
        }
        if (!values.dayName.isNullOrBlank() && values.sets == null && values.reps == null && values.durationSeconds == null) {
            return values.dayName
        }
        val parts = mutableListOf<String>()
        values.sets?.let { parts.add("$it sets") }
        values.reps?.let { parts.add("$it reps") }
        values.durationSeconds?.let { parts.add("${it}s hold") }
        val volume = parts.joinToString(" × ")
        return buildString {
            append(volume)
            values.restSeconds?.let { rest ->
                if (isNotEmpty()) append(" · ")
                append("Rest ${rest}s")
            }
        }
    }

    fun cleanExplanation(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.replace("**", "").trim()
    }

    fun resolvePreviousText(item: WorkoutPlanPreviewItem): String? {
        return item.previousSummary?.takeIf { it.isNotBlank() }
            ?: formatPrescription(item.previousValues).takeIf { it.isNotBlank() }
    }

    fun resolveProposedText(item: WorkoutPlanPreviewItem): String? {
        return item.proposedSummary?.takeIf { it.isNotBlank() }
            ?: formatPrescription(item.proposedValues).takeIf { it.isNotBlank() }
    }

    fun statusLabel(status: WorkoutPlanPreviewStatus, failureReason: String?, stale: Boolean): String {
        return when (status) {
            WorkoutPlanPreviewStatus.PENDING -> "Pending Confirmation"
            WorkoutPlanPreviewStatus.CONFIRMED -> "Confirmed"
            WorkoutPlanPreviewStatus.CANCELLED -> {
                if (failureReason?.contains("Superseded", ignoreCase = true) == true) "Superseded"
                else "Cancelled"
            }
            WorkoutPlanPreviewStatus.EXPIRED -> "Expired"
            WorkoutPlanPreviewStatus.FAILED -> if (stale) "Outdated" else "Failed"
        }
    }

    fun normalizedBadge(item: WorkoutPlanPreviewItem): String {
        val raw = item.badge.trim().uppercase()
        if (raw in setOf("ADD", "REMOVE", "UPDATE", "MOVE")) return raw
        return when (item.operationType) {
            WorkoutPlanOperationType.ADD_EXERCISE -> "ADD"
            WorkoutPlanOperationType.REMOVE_EXERCISE -> "REMOVE"
            WorkoutPlanOperationType.UPDATE_EXERCISE, WorkoutPlanOperationType.UPDATE_DAY -> "UPDATE"
            WorkoutPlanOperationType.MOVE_EXERCISE, WorkoutPlanOperationType.REORDER_EXERCISES -> "MOVE"
        }
    }
}

internal data class OperationBadgePalette(
    val content: Color,
    val container: Color,
    val border: Color
)

internal fun operationBadgePalette(badge: String, isDark: Boolean): OperationBadgePalette {
    val accent = when (badge.uppercase()) {
        "ADD" -> if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
        "REMOVE" -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
        "UPDATE" -> if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        "MOVE" -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    }
    return OperationBadgePalette(
        content = accent,
        container = accent.copy(alpha = if (isDark) 0.16f else 0.12f),
        border = accent.copy(alpha = if (isDark) 0.45f else 0.35f)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutPlanPreviewCard(
    preview: WorkoutPlanChangePreview,
    isSubmitting: Boolean,
    onConfirm: (String) -> Unit,
    onCancel: (String) -> Unit,
    onViewPlansClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isDark = colors.isDark
    val statusAccent = when (preview.status) {
        WorkoutPlanPreviewStatus.PENDING -> colors.accent
        WorkoutPlanPreviewStatus.CONFIRMED -> if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
        WorkoutPlanPreviewStatus.CANCELLED -> colors.secondaryText
        WorkoutPlanPreviewStatus.EXPIRED -> colors.warning
        WorkoutPlanPreviewStatus.FAILED -> colors.error
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workout_preview_card_${preview.previewId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(
            width = if (preview.status == WorkoutPlanPreviewStatus.PENDING) 1.5.dp else 1.dp,
            color = statusAccent.copy(alpha = if (preview.status == WorkoutPlanPreviewStatus.PENDING) 0.7f else 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(statusAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (preview.status) {
                                WorkoutPlanPreviewStatus.CONFIRMED -> Icons.Default.CheckCircle
                                WorkoutPlanPreviewStatus.CANCELLED -> Icons.Default.Cancel
                                WorkoutPlanPreviewStatus.EXPIRED -> Icons.Default.Schedule
                                WorkoutPlanPreviewStatus.FAILED -> Icons.Default.ErrorOutline
                                WorkoutPlanPreviewStatus.PENDING -> Icons.Default.EditCalendar
                            },
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Workout Plan Preview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText,
                            modifier = Modifier.testTag("workout_preview_header")
                        )
                        preview.workoutPlanName?.takeIf { it.isNotBlank() }?.let { planName ->
                            Text(
                                text = planName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (preview.revision > 1) {
                        PreviewBadgeChip(
                            label = "Rev ${preview.revision}",
                            palette = operationBadgePalette("UPDATE", isDark)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("workout_preview_status")
                    ) {
                        Text(
                            text = WorkoutPlanPreviewFormatter.statusLabel(
                                preview.status,
                                preview.failureReason,
                                preview.stale
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Short explanation
            val explanation = WorkoutPlanPreviewFormatter.cleanExplanation(preview.explanation)
            if (explanation.isNotBlank()) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    lineHeight = 18.sp
                )
            }

            // Affected Workout Days
            if (preview.affectedDays.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    preview.affectedDays.forEach { dayDiff ->
                        PreviewDaySection(dayDiff = dayDiff, isDark = isDark)
                    }
                }
            }

            HorizontalDivider(color = colors.subtleBorder, thickness = 1.dp)

            // Action / Status Footer
            when (preview.status) {
                WorkoutPlanPreviewStatus.PENDING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "No changes have been saved yet. Confirm to apply atomically, reply to adjust, or cancel.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onCancel(preview.previewId) },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("workout_preview_cancel_btn"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = colors.primaryText
                                )
                            }

                            Button(
                                onClick = { onConfirm(preview.previewId) },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 42.dp)
                                    .testTag("workout_preview_confirm_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent,
                                    disabledContainerColor = colors.accent.copy(alpha = 0.45f),
                                    disabledContentColor = colors.onAccent.copy(alpha = 0.7f)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.onAccent
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Applying...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                } else {
                                    Text("Confirm Changes", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                WorkoutPlanPreviewStatus.CONFIRMED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = statusAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Changes applied and verified in your workout plan.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusAccent
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onViewPlansClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.accent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "View Updated Plan",
                                color = colors.accent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                WorkoutPlanPreviewStatus.CANCELLED -> {
                    val isSuperseded = preview.failureReason?.contains("Superseded", ignoreCase = true) == true
                    PreviewStatusFooterBanner(
                        icon = Icons.Default.Cancel,
                        text = if (isSuperseded) {
                            "Superseded by a newer preview revision."
                        } else {
                            "Proposal discarded. Your workout plan remains unchanged."
                        },
                        tint = colors.secondaryText,
                        containerColor = colors.surfaceVariant
                    )
                }

                WorkoutPlanPreviewStatus.EXPIRED -> {
                    PreviewStatusFooterBanner(
                        icon = Icons.Default.Schedule,
                        text = preview.failureReason ?: "This preview expired before confirmation. Request the change again to generate a fresh preview.",
                        tint = colors.warning,
                        containerColor = colors.warning.copy(alpha = 0.12f)
                    )
                }

                WorkoutPlanPreviewStatus.FAILED -> {
                    PreviewStatusFooterBanner(
                        icon = Icons.Default.ErrorOutline,
                        text = preview.failureReason?.removePrefix("STALE_PREVIEW:")?.trim()
                            ?: "This preview could not be applied because your workout plan changed.",
                        tint = colors.error,
                        containerColor = colors.error.copy(alpha = 0.12f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewDaySection(
    dayDiff: WorkoutPlanPreviewDayDiff,
    isDark: Boolean
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant,
        border = BorderStroke(1.dp, colors.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = dayDiff.dayTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primaryText
            )

            dayDiff.changes.forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(color = colors.subtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                }
                PreviewOperationRow(item = item, isDark = isDark)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewOperationRow(
    item: WorkoutPlanPreviewItem,
    isDark: Boolean
) {
    val colors = LocalAppColors.current
    val badge = WorkoutPlanPreviewFormatter.normalizedBadge(item)
    val badgePalette = operationBadgePalette(badge, isDark)
    val movePalette = operationBadgePalette("MOVE", isDark)
    val previousText = WorkoutPlanPreviewFormatter.resolvePreviousText(item)
    val proposedText = WorkoutPlanPreviewFormatter.resolveProposedText(item)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PreviewBadgeChip(
                label = badge,
                palette = badgePalette,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .testTag("workout_preview_badge_$badge")
            )
            if (item.operationType == WorkoutPlanOperationType.MOVE_EXERCISE && badge != "MOVE") {
                PreviewBadgeChip(
                    label = "MOVE",
                    palette = movePalette,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .testTag("workout_preview_badge_MOVE")
                )
            }
            Text(
                text = item.exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }

        when {
            !previousText.isNullOrBlank() && !proposedText.isNullOrBlank() && previousText != proposedText -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = previousText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                        textDecoration = TextDecoration.LineThrough,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Text(
                        text = "→",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = badgePalette.content,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Text(
                        text = proposedText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
            badge == "REMOVE" && !previousText.isNullOrBlank() -> {
                Text(
                    text = previousText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    textDecoration = TextDecoration.LineThrough
                )
            }
            !proposedText.isNullOrBlank() -> {
                Text(
                    text = proposedText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.primaryText
                )
            }
            !previousText.isNullOrBlank() -> {
                Text(
                    text = previousText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
        }

        item.detailText?.takeIf { it.isNotBlank() }?.let { detail ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = movePalette.content,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }
        }
    }
}

@Composable
private fun PreviewBadgeChip(
    label: String,
    palette: OperationBadgePalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = palette.container,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.sp,
            color = palette.content,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PreviewStatusFooterBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    containerColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

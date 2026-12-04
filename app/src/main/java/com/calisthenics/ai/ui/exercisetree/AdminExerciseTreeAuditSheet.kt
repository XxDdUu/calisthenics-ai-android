package com.calisthenics.ai.ui.exercisetree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calisthenics.ai.domain.model.AdminExerciseTreeAudit
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminExerciseTreeAuditSheet(
    audit: AdminExerciseTreeAudit?,
    isLoading: Boolean,
    isUpdating: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onApproveClassification: (nodeId: Long, difficulty: DifficultyLevel, syncCatalog: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface,
        contentColor = PrimaryText,
        dragHandle = { BottomSheetDefaults.DragHandle(color = SubtleBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Exercise Tree Catalog Audit",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                    Text(
                        text = "Review difficulty, missing metadata, unlinked exercises & progression gaps",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close audit", tint = SecondaryText)
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }
                return@Column
            }

            error?.let { err ->
                Text(text = err, color = Error, style = MaterialTheme.typography.bodySmall)
            }

            val report = audit ?: return@Column

            // Audit KPI grid
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AuditMetricCard("Total DB Exercises", report.totalExistingExercises.toString(), Accent)
                AuditMetricCard("Published", report.publishedExercises.toString(), Success)
                AuditMetricCard("Classified", report.exercisesClassified.toString(), Info)
                AuditMetricCard("Edges", report.totalProgressionEdges.toString(), Accent)
                AuditMetricCard("Missing Meta", report.exercisesMissingMetadataCount.toString(), Warning)
                AuditMetricCard("No Edges", report.exercisesWithoutRelationshipsCount.toString(), Warning)
                AuditMetricCard("Manual Review", report.exercisesRequiringManualReviewCount.toString(), Warning)
                AuditMetricCard("Missing Gaps", report.missingProgressionNodesCount.toString(), Error)
            }

            if (report.exercisesRequiringManualReview.isNotEmpty()) {
                Text(
                    text = "Manual Review Queue (${report.exercisesRequiringManualReview.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                report.exercisesRequiringManualReview.take(15).forEach { item ->
                    var selectedDiff by remember(item.exerciseId, item.progressionDifficulty) {
                        mutableStateOf(item.progressionDifficulty ?: item.catalogDifficulty)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "#${item.exerciseId} · ${item.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText
                            )
                            Text(
                                text = "Catalog: ${ExerciseTreeColors.difficultyLabel(item.catalogDifficulty)} · " +
                                        "Tree: ${item.progressionDifficulty?.let { ExerciseTreeColors.difficultyLabel(it) } ?: "Unset"} · " +
                                        "${item.trainingType.orEmpty()}/${item.subcategoryKey.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                            if (!item.reviewNotes.isNullOrBlank()) {
                                Text(
                                    text = item.reviewNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Warning
                                )
                            }
                            if (item.nodeId != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        DifficultyLevel.BEGINNER,
                                        DifficultyLevel.INTERMEDIATE,
                                        DifficultyLevel.ADVANCED,
                                        DifficultyLevel.ELITE
                                    ).forEach { level ->
                                        FilterChip(
                                            selected = selectedDiff == level,
                                            onClick = { selectedDiff = level },
                                            label = {
                                                Text(
                                                    text = ExerciseTreeColors.difficultyLabel(level).take(3),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    FilledTonalButton(
                                        onClick = { onApproveClassification(item.nodeId, selectedDiff, false) },
                                        enabled = !isUpdating,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (report.missingProgressionNodes.isNotEmpty()) {
                Text(
                    text = "Reported Missing Progression Nodes (${report.missingProgressionNodes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
                report.missingProgressionNodes.forEach { gap ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Elevated,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${gap.suggestedName} (${gap.trainingType.displayName} · ${gap.subcategoryKey})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Text(
                                text = "Target: ${ExerciseTreeColors.difficultyLabel(gap.targetDifficulty)} · ${gap.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditMetricCard(
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
    }
}

package com.calisthenics.ai.ui.exercisetree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.*
import com.calisthenics.ai.ui.theme.*

/**
 * Accessible, screen-reader-friendly list view alternative grouped by difficulty tier.
 * Uses LazyColumn so large categories scroll smoothly without rendering off-screen items.
 */
@Composable
fun ExerciseTreeListView(
    nodes: List<ExerciseTreeNode>,
    edges: List<ExerciseProgressionEdge>,
    missingNodes: List<ExerciseTreeMissingNode>,
    onNodeClick: (ExerciseTreeNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedDifficulties = remember {
        listOf(
            DifficultyLevel.BEGINNER,
            DifficultyLevel.INTERMEDIATE,
            DifficultyLevel.ADVANCED,
            DifficultyLevel.ELITE
        )
    }
    val grouped = remember(nodes) {
        orderedDifficulties.mapNotNull { diff ->
            val itemsForDiff = nodes
                .filter { it.progressionDifficulty == diff }
                .sortedWith(compareBy<ExerciseTreeNode> { it.branchLabel }.thenBy { it.branchOrder }.thenBy { it.name })
            if (itemsForDiff.isEmpty()) null else diff to itemsForDiff
        }
    }
    val outgoingCountByExId = remember(edges) {
        edges.groupingBy { it.sourceExerciseId }.eachCount()
    }
    val incomingCountByExId = remember(edges) {
        edges.groupingBy { it.targetExerciseId }.eachCount()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        grouped.forEach { (difficulty, tierNodes) ->
            item(key = "header_${difficulty.name}") {
                val color = ExerciseTreeColors.difficultyColor(difficulty)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = color.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = ExerciseTreeColors.difficultyLabel(difficulty).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = color,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${tierNodes.size} exercise${if (tierNodes.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SecondaryText
                    )
                }
            }

            items(
                items = tierNodes,
                key = { "list_node_${it.nodeId}_${it.exerciseId}" }
            ) { node ->
                ExerciseTreeListRow(
                    node = node,
                    incomingLinks = incomingCountByExId[node.exerciseId] ?: 0,
                    outgoingLinks = outgoingCountByExId[node.exerciseId] ?: 0,
                    onClick = { onNodeClick(node) }
                )
            }
        }

        if (missingNodes.isNotEmpty()) {
            item(key = "missing_gaps_list") {
                MissingProgressionGapsBanner(
                    missingNodes = missingNodes,
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun ExerciseTreeListRow(
    node: ExerciseTreeNode,
    incomingLinks: Int,
    outgoingLinks: Int,
    onClick: () -> Unit
) {
    val diffColor = ExerciseTreeColors.difficultyColor(node.progressionDifficulty)
    val status = node.progress?.status ?: ExerciseNodeProgressStatus.AVAILABLE
    val statusColor = ExerciseTreeColors.progressColor(status)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Elevated
                    ) {
                        Text(
                            text = node.branchLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (node.hasMedia) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleOutline,
                            contentDescription = "Media available",
                            tint = Accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                ProgressStatusBadge(status = status, compact = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        node.equipment.takeIf { it.isNotBlank() },
                        node.targetMuscles.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open details",
                    tint = SecondaryText
                )
            }

            if (node.progress != null && node.progress.progressPercent > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { node.progress.progressPercent / 100f },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp),
                        color = statusColor,
                        trackColor = SubtleBorder
                    )
                    Text(
                        text = "${node.progress.qualifyingSessions}/${node.progress.requiredSessions} sessions",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else if (!node.masteryCriteria?.summary.isNullOrBlank()) {
                Text(
                    text = "Mastery: ${node.masteryCriteria?.summary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (incomingLinks > 0 || outgoingLinks > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (incomingLinks > 0) {
                        Text(
                            text = "↑ $incomingLinks prerequisite/prev",
                            style = MaterialTheme.typography.labelSmall,
                            color = diffColor
                        )
                    }
                    if (outgoingLinks > 0) {
                        Text(
                            text = "↓ $outgoingLinks next/related",
                            style = MaterialTheme.typography.labelSmall,
                            color = Accent
                        )
                    }
                }
            }
        }
    }
}

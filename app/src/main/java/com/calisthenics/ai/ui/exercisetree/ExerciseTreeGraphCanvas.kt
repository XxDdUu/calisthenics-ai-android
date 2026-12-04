package com.calisthenics.ai.ui.exercisetree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.*
import com.calisthenics.ai.ui.theme.*
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ExerciseTreeGraphCanvas(
    treeTitle: String,
    nodes: List<ExerciseTreeNode>,
    edges: List<ExerciseProgressionEdge>,
    missingNodes: List<ExerciseTreeMissingNode>,
    onNodeClick: (ExerciseTreeNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val layout = remember(nodes, edges) {
        ExerciseTreeLayoutEngine.layout(nodes, edges)
    }

    var scale by remember(nodes) { mutableFloatStateOf(1f) }
    var panOffset by remember(nodes) { mutableStateOf(Offset.Zero) }
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val appColors = LocalAppColors.current

    val canvasWidthPx = with(density) { layout.canvasWidthDp.dp.toPx() }
    val canvasHeightPx = with(density) { layout.canvasHeightDp.dp.toPx() }

    fun clampPan(rawPan: Offset, targetScale: Float): Offset {
        if (viewportWidthPx <= 0f || viewportHeightPx <= 0f) return Offset.Zero
        val scaledW = canvasWidthPx * targetScale
        val scaledH = canvasHeightPx * targetScale
        val clampedX = if (scaledW <= viewportWidthPx) {
            ((viewportWidthPx - scaledW) / 2f).coerceAtLeast(0f)
        } else {
            rawPan.x.coerceIn(viewportWidthPx - scaledW, 0f)
        }
        val clampedY = if (scaledH <= viewportHeightPx) {
            0f
        } else {
            rawPan.y.coerceIn(viewportHeightPx - scaledH, 0f)
        }
        return Offset(clampedX, clampedY)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, SubtleBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Card Header: Tree Title + Node Count + Zoom Controls + Edge Legend
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = treeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${nodes.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZoomControlIconButton(
                            icon = Icons.Default.Remove,
                            contentDesc = "Zoom out",
                            onClick = {
                                val nextScale = (scale - 0.15f).coerceIn(0.55f, 1.8f)
                                scale = nextScale
                                panOffset = clampPan(panOffset, nextScale)
                            }
                        )
                        Text(
                            text = "${(scale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SecondaryText,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        ZoomControlIconButton(
                            icon = Icons.Default.Add,
                            contentDesc = "Zoom in",
                            onClick = {
                                val nextScale = (scale + 0.15f).coerceIn(0.55f, 1.8f)
                                scale = nextScale
                                panOffset = clampPan(panOffset, nextScale)
                            }
                        )
                        ZoomControlIconButton(
                            icon = Icons.Default.CenterFocusStrong,
                            contentDesc = "Reset view",
                            onClick = {
                                scale = 1f
                                panOffset = clampPan(Offset.Zero, 1f)
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EdgeLegendItem("Next", ExerciseTreeColors.edgeColor(ProgressionRelationType.NEXT), dashed = false)
                    EdgeLegendItem("Prerequisite", ExerciseTreeColors.edgeColor(ProgressionRelationType.PREREQUISITE), dashed = true)
                    EdgeLegendItem("Alternative", ExerciseTreeColors.edgeColor(ProgressionRelationType.ALTERNATIVE), dashed = true)
                    EdgeLegendItem("Related", ExerciseTreeColors.edgeColor(ProgressionRelationType.RELATED_SKILL), dashed = true)
                }
            }

            HorizontalDivider(color = SubtleBorder)

            // Card Content Area: Strictly Clipped Pannable & Zoomable Graph Viewport
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(if (appColors.isDark) Color(0xFF0B111C) else Color(0xFFF3F6FA))
                    .clipToBounds()
                    .pointerInput(layout, canvasWidthPx, canvasHeightPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(0.55f, 1.8f)
                            scale = newScale
                            panOffset = clampPan(panOffset + pan, newScale)
                        }
                    }
            ) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                SideEffect {
                    if (viewportWidthPx != maxW || viewportHeightPx != maxH) {
                        viewportWidthPx = maxW
                        viewportHeightPx = maxH
                        panOffset = clampPan(panOffset, scale)
                    }
                }

                val nextColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.NEXT)
                val prereqColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.PREREQUISITE)
                val altColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.ALTERNATIVE)
                val regColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.REGRESSION)
                val relatedColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.RELATED_SKILL)

                val tierColors = mapOf(
                    DifficultyLevel.BEGINNER to ExerciseTreeColors.difficultyColor(DifficultyLevel.BEGINNER),
                    DifficultyLevel.INTERMEDIATE to ExerciseTreeColors.difficultyColor(DifficultyLevel.INTERMEDIATE),
                    DifficultyLevel.ADVANCED to ExerciseTreeColors.difficultyColor(DifficultyLevel.ADVANCED),
                    DifficultyLevel.ELITE to ExerciseTreeColors.difficultyColor(DifficultyLevel.ELITE)
                )

                // Anchor tree coordinate system strictly at TopStart (0,0) of the Card viewport
                Box(
                    modifier = Modifier
                        .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                        .size(width = layout.canvasWidthDp.dp, height = layout.canvasHeightDp.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panOffset.x
                            translationY = panOffset.y
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                ) {
                // Layer 1: Tier bands & curved branching edges drawn on Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle tier band backgrounds
                    layout.tierBands.forEach { band ->
                        val topPx = band.topDp.dp.toPx()
                        val heightPx = band.heightDp.dp.toPx()
                        val bandColor = tierColors[band.difficulty] ?: Color.Gray
                        drawRoundRect(
                            color = bandColor.copy(alpha = if (appColors.isDark) 0.06f else 0.055f),
                            topLeft = Offset(10.dp.toPx(), topPx),
                            size = androidx.compose.ui.geometry.Size(
                                width = (canvasWidthPx - 20.dp.toPx()).coerceAtLeast(100f),
                                height = heightPx
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
                        )
                    }

                    // Progression Edges
                    layout.routedEdges.forEach { routed ->
                        val color = when (routed.edge.relationType) {
                            ProgressionRelationType.NEXT -> nextColor
                            ProgressionRelationType.PREREQUISITE -> prereqColor
                            ProgressionRelationType.ALTERNATIVE -> altColor
                            ProgressionRelationType.REGRESSION -> regColor
                            ProgressionRelationType.RELATED_SKILL -> relatedColor
                        }
                        val isDashed = routed.edge.relationType != ProgressionRelationType.NEXT
                        val strokeWidth = if (routed.edge.relationType == ProgressionRelationType.NEXT ||
                            routed.edge.relationType == ProgressionRelationType.PREREQUISITE
                        ) 2.5.dp.toPx() else 1.8.dp.toPx()

                        val src = routed.source
                        val dst = routed.target

                        val sameRow = kotlin.math.abs(src.centerYDp - dst.centerYDp) < 24f
                        val start: Offset
                        val end: Offset
                        val ctrl1: Offset
                        val ctrl2: Offset

                        if (sameRow) {
                            val leftToRight = src.centerXDp <= dst.centerXDp
                            start = Offset(
                                x = if (leftToRight) (src.xDp + src.widthDp).dp.toPx() else src.xDp.dp.toPx(),
                                y = src.centerYDp.dp.toPx()
                            )
                            end = Offset(
                                x = if (leftToRight) dst.xDp.dp.toPx() else (dst.xDp + dst.widthDp).dp.toPx(),
                                y = dst.centerYDp.dp.toPx()
                            )
                            val midX = (start.x + end.x) / 2f
                            val archOffset = if (routed.edge.relationType == ProgressionRelationType.ALTERNATIVE) -18.dp.toPx() else 16.dp.toPx()
                            ctrl1 = Offset(midX, start.y + archOffset)
                            ctrl2 = Offset(midX, end.y + archOffset)
                        } else {
                            val downward = dst.centerYDp >= src.centerYDp
                            start = Offset(
                                x = src.centerXDp.dp.toPx(),
                                y = if (downward) src.bottomCenterYDp.dp.toPx() else src.topCenterYDp.dp.toPx()
                            )
                            end = Offset(
                                x = dst.centerXDp.dp.toPx(),
                                y = if (downward) dst.topCenterYDp.dp.toPx() else dst.bottomCenterYDp.dp.toPx()
                            )
                            val deltaY = kotlin.math.abs(end.y - start.y) * 0.45f
                            ctrl1 = Offset(start.x, start.y + if (downward) deltaY else -deltaY)
                            ctrl2 = Offset(end.x, end.y + if (downward) -deltaY else deltaY)
                        }

                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, end.x, end.y)
                        }
                        drawPath(
                            path = path,
                            color = color.copy(alpha = if (appColors.isDark) 0.85f else 0.78f),
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round,
                                pathEffect = if (isDashed) {
                                    PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                } else {
                                    null
                                }
                            )
                        )

                        // Draw directional arrowhead for NEXT & PREREQUISITE
                        if (routed.edge.relationType == ProgressionRelationType.NEXT ||
                            routed.edge.relationType == ProgressionRelationType.PREREQUISITE
                        ) {
                            val angle = atan2((end.y - ctrl2.y).toDouble(), (end.x - ctrl2.x).toDouble())
                            val arrowLen = 9.dp.toPx()
                            val spread = Math.toRadians(28.0)
                            val p1 = Offset(
                                x = end.x - (arrowLen * cos(angle - spread)).toFloat(),
                                y = end.y - (arrowLen * sin(angle - spread)).toFloat()
                            )
                            val p2 = Offset(
                                x = end.x - (arrowLen * cos(angle + spread)).toFloat(),
                                y = end.y - (arrowLen * sin(angle + spread)).toFloat()
                            )
                            val arrowPath = Path().apply {
                                moveTo(end.x, end.y)
                                lineTo(p1.x, p1.y)
                                lineTo(p2.x, p2.y)
                                close()
                            }
                            drawPath(path = arrowPath, color = color)
                        }
                    }
                }

                // Layer 2: Branch column headers
                layout.branchHeaders.forEach { header ->
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = header.startXDp.dp.roundToPx(),
                                    y = 8.dp.roundToPx()
                                )
                            }
                            .width(header.widthDp.dp)
                            .height(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Elevated,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Text(
                                text = header.branchLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Layer 3: Tier Band Labels
                layout.tierBands.forEach { band ->
                    val tierColor = ExerciseTreeColors.difficultyColor(band.difficulty)
                    Surface(
                        modifier = Modifier.offset {
                            IntOffset(
                                x = 18.dp.roundToPx(),
                                y = (band.topDp + 7f).dp.roundToPx()
                            )
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = tierColor.copy(alpha = if (appColors.isDark) 0.20f else 0.14f)
                    ) {
                        Text(
                            text = "LVL ${band.tier} · ${ExerciseTreeColors.difficultyLabel(band.difficulty).uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tierColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Layer 4: Interactive Exercise Node Cards
                layout.placedNodes.forEach { placed ->
                    ExerciseTreeNodeCard(
                        node = placed.node,
                        onClick = { onNodeClick(placed.node) },
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = placed.xDp.dp.roundToPx(),
                                    y = placed.yDp.dp.roundToPx()
                                )
                            }
                            .size(width = placed.widthDp.dp, height = placed.heightDp.dp)
                    )
                }
            }

            // Helpful pan/zoom hint chip at bottom-start
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = Surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = SecondaryText,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Drag to pan · Pinch to zoom · Tap node for details",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = SecondaryText
                    )
                }
            }
        }

            // Compact Missing Progression Gaps notice inside Card footer (if any for active category)
            if (missingNodes.isNotEmpty()) {
                HorizontalDivider(color = SubtleBorder)
                MissingProgressionGapsBanner(
                    missingNodes = missingNodes,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ExerciseTreeNodeCard(
    node: ExerciseTreeNode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val diffColor = ExerciseTreeColors.difficultyColor(node.progressionDifficulty)
    val progress = node.progress
    val status = progress?.status ?: ExerciseNodeProgressStatus.AVAILABLE
    val statusColor = ExerciseTreeColors.progressColor(status)
    val isLocked = status == ExerciseNodeProgressStatus.LOCKED

    val cardBg = when {
        status == ExerciseNodeProgressStatus.MASTERED ->
            if (appColors.isDark) Color(0xFF10241A) else Color(0xFFECFDF5)
        isLocked ->
            if (appColors.isDark) Color(0xFF141A26) else Color(0xFFF1F5F9)
        else -> CardBackground
    }
    val borderColor = when (status) {
        ExerciseNodeProgressStatus.MASTERED -> statusColor.copy(alpha = 0.7f)
        ExerciseNodeProgressStatus.IN_PROGRESS -> statusColor.copy(alpha = 0.7f)
        ExerciseNodeProgressStatus.AVAILABLE -> diffColor.copy(alpha = 0.55f)
        ExerciseNodeProgressStatus.LOCKED -> SubtleBorder
    }

    val accessibilityText = "${node.name}, ${ExerciseTreeColors.difficultyLabel(node.progressionDifficulty)}, ${status.label}"

    Surface(
        modifier = modifier
            .semantics { contentDescription = accessibilityText }
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(if (isLocked) 1.dp else 1.5.dp, borderColor),
        shadowElevation = if (isLocked) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: Difficulty dot + Status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = diffColor.copy(alpha = if (appColors.isDark) 0.18f else 0.12f)
                ) {
                    Text(
                        text = ExerciseTreeColors.difficultyLabel(node.progressionDifficulty),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = diffColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                ProgressStatusBadge(status = status, compact = true)
            }

            // Middle: Exercise name
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLocked) PrimaryText.copy(alpha = 0.78f) else PrimaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
                val subtitle = node.equipment.takeIf { it.isNotBlank() }
                    ?: node.targetMuscles.takeIf { it.isNotBlank() }
                    ?: node.branchLabel
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom: Progress bar or mastery hint
            if (progress != null && (status == ExerciseNodeProgressStatus.IN_PROGRESS || status == ExerciseNodeProgressStatus.MASTERED)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress.progressPercent / 100f },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp),
                        color = statusColor,
                        trackColor = SubtleBorder
                    )
                    Text(
                        text = "${progress.progressPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            } else {
                val prescription = buildString {
                    if (node.recommendedSets != null && !node.recommendedReps.isNullOrBlank()) {
                        append("${node.recommendedSets}×${node.recommendedReps}")
                    } else if (node.masteryCriteria?.targetHoldSeconds != null) {
                        append("Target ${node.masteryCriteria.targetHoldSeconds}s hold")
                    } else if (node.masteryCriteria?.targetReps != null) {
                        append("Target ${node.masteryCriteria.targetSets ?: 3}×${node.masteryCriteria.targetReps}")
                    } else {
                        append("Tap to explore")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = prescription,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (node.hasMedia) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleOutline,
                            contentDescription = "Has media",
                            tint = Accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressStatusBadge(
    status: ExerciseNodeProgressStatus,
    compact: Boolean = false
) {
    val color = ExerciseTreeColors.progressColor(status)
    val icon = when (status) {
        ExerciseNodeProgressStatus.MASTERED -> Icons.Default.CheckCircle
        ExerciseNodeProgressStatus.IN_PROGRESS -> Icons.Default.Timelapse
        ExerciseNodeProgressStatus.AVAILABLE -> Icons.Default.LockOpen
        ExerciseNodeProgressStatus.LOCKED -> Icons.Default.Lock
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.label,
                tint = color,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            if (!compact || status == ExerciseNodeProgressStatus.LOCKED || status == ExerciseNodeProgressStatus.MASTERED) {
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun EdgeLegendItem(
    label: String,
    color: Color,
    dashed: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 16.dp, height = 6.dp)) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.dp.toPx(),
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f) else null
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = SecondaryText
        )
    }
}

@Composable
private fun ZoomControlIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(28.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = Elevated,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = PrimaryText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun MissingProgressionGapsBanner(
    missingNodes: List<ExerciseTreeMissingNode>,
    modifier: Modifier = Modifier
) {
    var expanded by remember(missingNodes) { mutableStateOf(false) }
    val appColors = LocalAppColors.current
    val warnColor = Warning

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        color = warnColor.copy(alpha = if (appColors.isDark) 0.10f else 0.08f),
        border = BorderStroke(1.dp, warnColor.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = warnColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${missingNodes.size} catalog progression gap${if (missingNodes.size == 1) "" else "s"} reported (not fabricated)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = SecondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (expanded) {
                missingNodes.forEach { gap ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Surface.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${gap.suggestedName} · ${ExerciseTreeColors.difficultyLabel(gap.targetDifficulty)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryText
                        )
                        if (gap.reason.isNotBlank()) {
                            Text(
                                text = gap.reason,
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

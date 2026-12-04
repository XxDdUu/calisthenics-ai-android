package com.calisthenics.ai.ui.exercisetree

import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseProgressionEdge
import com.calisthenics.ai.domain.model.ExerciseTreeNode

data class PlacedTreeNode(
    val node: ExerciseTreeNode,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float
) {
    val centerXDp: Float get() = xDp + widthDp / 2f
    val centerYDp: Float get() = yDp + heightDp / 2f
    val topCenterXDp: Float get() = centerXDp
    val topCenterYDp: Float get() = yDp
    val bottomCenterXDp: Float get() = centerXDp
    val bottomCenterYDp: Float get() = yDp + heightDp
}

data class TreeTierBand(
    val difficulty: DifficultyLevel,
    val tier: Int,
    val topDp: Float,
    val heightDp: Float
)

data class TreeBranchHeader(
    val branchKey: String,
    val branchLabel: String,
    val startXDp: Float,
    val widthDp: Float
)

data class RoutedTreeEdge(
    val edge: ExerciseProgressionEdge,
    val source: PlacedTreeNode,
    val target: PlacedTreeNode
)

data class TreeLayoutResult(
    val placedNodes: List<PlacedTreeNode>,
    val tierBands: List<TreeTierBand>,
    val branchHeaders: List<TreeBranchHeader>,
    val routedEdges: List<RoutedTreeEdge>,
    val canvasWidthDp: Float,
    val canvasHeightDp: Float
)

/**
 * Deterministic 2D layered DAG layout engine for interactive Exercise Progression Trees.
 *
 * Rows correspond to progression difficulty tiers (Beginner -> Intermediate -> Advanced -> Elite),
 * while columns group exercises by branchKey so branching progressions flow clearly downward
 * without overlapping cards.
 */
object ExerciseTreeLayoutEngine {

    const val NODE_WIDTH_DP = 186f
    const val NODE_HEIGHT_DP = 116f
    const val HORIZONTAL_GAP_DP = 24f
    const val BRANCH_GAP_DP = 44f
    const val VERTICAL_TIER_GAP_DP = 58f
    const val TIER_PADDING_TOP_DP = 36f
    const val TIER_PADDING_BOTTOM_DP = 20f
    const val CANVAS_PADDING_HORIZONTAL_DP = 20f
    const val HEADER_HEIGHT_DP = 38f
    const val CANVAS_PADDING_BOTTOM_DP = 32f

    private val orderedDifficulties = listOf(
        DifficultyLevel.BEGINNER,
        DifficultyLevel.INTERMEDIATE,
        DifficultyLevel.ADVANCED,
        DifficultyLevel.ELITE
    )

    fun layout(
        nodes: List<ExerciseTreeNode>,
        edges: List<ExerciseProgressionEdge>
    ): TreeLayoutResult {
        if (nodes.isEmpty()) {
            return TreeLayoutResult(
                placedNodes = emptyList(),
                tierBands = emptyList(),
                branchHeaders = emptyList(),
                routedEdges = emptyList(),
                canvasWidthDp = 360f,
                canvasHeightDp = 240f
            )
        }

        // Group nodes by branchKey preserving natural server order
        val branches = LinkedHashMap<String, MutableList<ExerciseTreeNode>>()
        nodes.forEach { node ->
            val key = node.branchKey.ifBlank { node.subcategoryKey }
            branches.getOrPut(key) { mutableListOf() }.add(node)
        }

        // Determine active difficulty tiers present in the filtered set
        val activeDifficulties = orderedDifficulties.filter { diff ->
            nodes.any { it.progressionDifficulty == diff }
        }.ifEmpty { listOf(DifficultyLevel.BEGINNER) }

        // For each branch, compute max simultaneous columns needed in any single tier
        val branchColumnCounts = LinkedHashMap<String, Int>()
        val branchLabels = LinkedHashMap<String, String>()
        branches.forEach { (branchKey, branchNodes) ->
            branchLabels[branchKey] = branchNodes.firstOrNull()?.branchLabel?.ifBlank { branchKey } ?: branchKey
            val maxPerTier = activeDifficulties.maxOfOrNull { diff ->
                branchNodes.count { it.progressionDifficulty == diff }
            }?.coerceAtLeast(1) ?: 1
            // Cap columns per tier inside a single branch to 3, wrapping extra rows cleanly inside the tier band
            branchColumnCounts[branchKey] = maxPerTier.coerceAtMost(3)
        }

        // Compute horizontal X span for each branch
        val branchStartX = LinkedHashMap<String, Float>()
        val branchWidth = LinkedHashMap<String, Float>()
        val branchHeaders = mutableListOf<TreeBranchHeader>()
        var cursorX = CANVAS_PADDING_HORIZONTAL_DP

        branchColumnCounts.forEach { (branchKey, cols) ->
            val width = cols * NODE_WIDTH_DP + (cols - 1).coerceAtLeast(0) * HORIZONTAL_GAP_DP
            branchStartX[branchKey] = cursorX
            branchWidth[branchKey] = width
            branchHeaders += TreeBranchHeader(
                branchKey = branchKey,
                branchLabel = branchLabels[branchKey].orEmpty(),
                startXDp = cursorX,
                widthDp = width
            )
            cursorX += width + BRANCH_GAP_DP
        }
        val totalCanvasWidth = (cursorX - BRANCH_GAP_DP + CANVAS_PADDING_HORIZONTAL_DP).coerceAtLeast(360f)

        // Compute vertical Y bands per difficulty tier (handling wrapped sub-rows when a branch has >3 nodes at one tier)
        val tierBands = mutableListOf<TreeTierBand>()
        val placedNodes = mutableListOf<PlacedTreeNode>()
        var cursorY = HEADER_HEIGHT_DP + 12f

        activeDifficulties.forEachIndexed { tierIdx, difficulty ->
            val maxSubRows = branches.entries.maxOfOrNull { (branchKey, branchNodes) ->
                val count = branchNodes.count { it.progressionDifficulty == difficulty }
                val cols = branchColumnCounts[branchKey] ?: 1
                if (count == 0) 1 else (count + cols - 1) / cols
            }?.coerceAtLeast(1) ?: 1

            val subRowGap = 18f
            val contentHeight = maxSubRows * NODE_HEIGHT_DP + (maxSubRows - 1).coerceAtLeast(0) * subRowGap
            val bandHeight = TIER_PADDING_TOP_DP + contentHeight + TIER_PADDING_BOTTOM_DP

            tierBands += TreeTierBand(
                difficulty = difficulty,
                tier = tierIdx + 1,
                topDp = cursorY,
                heightDp = bandHeight
            )

            branches.forEach { (branchKey, branchNodes) ->
                val tierNodes = branchNodes
                    .filter { it.progressionDifficulty == difficulty }
                    .sortedWith(compareBy<ExerciseTreeNode> { it.branchOrder }.thenBy { it.name })
                if (tierNodes.isEmpty()) return@forEach

                val cols = branchColumnCounts[branchKey] ?: 1
                val startX = branchStartX[branchKey] ?: CANVAS_PADDING_HORIZONTAL_DP
                val spanWidth = branchWidth[branchKey] ?: NODE_WIDTH_DP

                tierNodes.forEachIndexed { index, node ->
                    val subRow = index / cols
                    val col = index % cols
                    val nodesInThisSubRow = minOf(cols, tierNodes.size - subRow * cols)
                    val rowContentWidth =
                        nodesInThisSubRow * NODE_WIDTH_DP + (nodesInThisSubRow - 1).coerceAtLeast(0) * HORIZONTAL_GAP_DP
                    val rowOffsetX = startX + (spanWidth - rowContentWidth) / 2f

                    val x = rowOffsetX + col * (NODE_WIDTH_DP + HORIZONTAL_GAP_DP)
                    val y = cursorY + TIER_PADDING_TOP_DP + subRow * (NODE_HEIGHT_DP + subRowGap)

                    placedNodes += PlacedTreeNode(
                        node = node,
                        xDp = x,
                        yDp = y,
                        widthDp = NODE_WIDTH_DP,
                        heightDp = NODE_HEIGHT_DP
                    )
                }
            }

            cursorY += bandHeight + VERTICAL_TIER_GAP_DP
        }

        val totalCanvasHeight = (cursorY - VERTICAL_TIER_GAP_DP + CANVAS_PADDING_BOTTOM_DP).coerceAtLeast(320f)

        val placedByExerciseId = placedNodes.associateBy { it.node.exerciseId }
        val routedEdges = edges.mapNotNull { edge ->
            val src = placedByExerciseId[edge.sourceExerciseId] ?: return@mapNotNull null
            val dst = placedByExerciseId[edge.targetExerciseId] ?: return@mapNotNull null
            if (src.node.exerciseId == dst.node.exerciseId) return@mapNotNull null
            RoutedTreeEdge(edge = edge, source = src, target = dst)
        }

        return TreeLayoutResult(
            placedNodes = placedNodes,
            tierBands = tierBands,
            branchHeaders = branchHeaders,
            routedEdges = routedEdges,
            canvasWidthDp = totalCanvasWidth,
            canvasHeightDp = totalCanvasHeight
        )
    }
}

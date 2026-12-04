package com.calisthenics.ai.ui.exercisetree

import com.calisthenics.ai.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseTreeLayoutEngineTest {

    @Test
    fun layoutOrdersDifficultyTiersTopToBottomWithoutOverlappingNodes() {
        val nodes = listOf(
            sampleNode(24L, "Planche Lean", DifficultyLevel.BEGINNER, "PLANCHE", "Planche", 1),
            sampleNode(1L, "Tuck Planche", DifficultyLevel.INTERMEDIATE, "PLANCHE", "Planche", 2),
            sampleNode(2L, "Advanced Tuck Planche", DifficultyLevel.ADVANCED, "PLANCHE", "Planche", 3),
            sampleNode(4L, "Full Planche", DifficultyLevel.ELITE, "PLANCHE", "Planche", 4),
            sampleNode(36L, "German Hang", DifficultyLevel.BEGINNER, "BACK_LEVER", "Back Lever", 1),
            sampleNode(137L, "Tuck Back Lever", DifficultyLevel.INTERMEDIATE, "BACK_LEVER", "Back Lever", 2)
        )
        val edges = listOf(
            sampleEdge(1L, 24L, 1L, ProgressionRelationType.NEXT),
            sampleEdge(2L, 1L, 2L, ProgressionRelationType.NEXT),
            sampleEdge(3L, 2L, 4L, ProgressionRelationType.NEXT),
            sampleEdge(4L, 36L, 137L, ProgressionRelationType.NEXT)
        )

        val result = ExerciseTreeLayoutEngine.layout(nodes, edges)

        assertEquals(6, result.placedNodes.size)
        assertEquals(4, result.tierBands.size)
        assertEquals(2, result.branchHeaders.size)
        assertEquals(4, result.routedEdges.size)

        val byId = result.placedNodes.associateBy { it.node.exerciseId }
        assertTrue(byId[24L]!!.yDp < byId[1L]!!.yDp)
        assertTrue(byId[1L]!!.yDp < byId[2L]!!.yDp)
        assertTrue(byId[2L]!!.yDp < byId[4L]!!.yDp)
        // Distinct branches occupy separate horizontal spans
        assertTrue(byId[24L]!!.xDp + byId[24L]!!.widthDp < byId[36L]!!.xDp)

        // Verify zero pairwise overlap
        for (i in result.placedNodes.indices) {
            for (j in i + 1 until result.placedNodes.size) {
                val a = result.placedNodes[i]
                val b = result.placedNodes[j]
                val overlapsX = a.xDp < b.xDp + b.widthDp && b.xDp < a.xDp + a.widthDp
                val overlapsY = a.yDp < b.yDp + b.heightDp && b.yDp < a.yDp + a.heightDp
                assertTrue("Nodes ${a.node.name} and ${b.node.name} must not overlap", !(overlapsX && overlapsY))
            }
        }
    }

    @Test
    fun layoutHandlesEmptyInputAndIgnoresUnmatchedEdges() {
        val empty = ExerciseTreeLayoutEngine.layout(emptyList(), emptyList())
        assertTrue(empty.placedNodes.isEmpty())
        assertTrue(empty.canvasWidthDp >= 360f)
        assertTrue(empty.canvasHeightDp >= 240f)

        val single = listOf(sampleNode(13L, "Pull-Up", DifficultyLevel.INTERMEDIATE, "PULL", "Pull", 1))
        val danglingEdges = listOf(
            sampleEdge(10L, 13L, 999L, ProgressionRelationType.NEXT),
            sampleEdge(11L, 13L, 13L, ProgressionRelationType.ALTERNATIVE)
        )
        val result = ExerciseTreeLayoutEngine.layout(single, danglingEdges)
        assertEquals(1, result.placedNodes.size)
        assertTrue(result.routedEdges.isEmpty())
    }

    private fun sampleNode(
        exerciseId: Long,
        name: String,
        difficulty: DifficultyLevel,
        branchKey: String,
        branchLabel: String,
        branchOrder: Int
    ) = ExerciseTreeNode(
        nodeId = exerciseId * 10,
        exerciseId = exerciseId,
        code = name.uppercase().replace(" ", "_"),
        name = name,
        trainingType = ExerciseTreeCategoryType.CALISTHENICS,
        subcategoryKey = "STATIC_SKILLS",
        subcategoryDisplayName = "Static Skills",
        progressionDifficulty = difficulty,
        catalogDifficulty = difficulty,
        difficultyValidated = true,
        treeTier = difficulty.ordinal + 1,
        branchKey = branchKey,
        branchLabel = branchLabel,
        branchOrder = branchOrder,
        primaryPlacement = true,
        equipment = "Parallettes",
        targetMuscles = "Front Deltoids",
        primaryMuscles = emptyList(),
        secondaryMuscles = emptyList(),
        imageUrl = null,
        videoUrl = null,
        hasMedia = false,
        recommendedSets = 4,
        recommendedReps = "15s",
        recommendedRestSeconds = 90,
        masteryCriteria = null,
        progress = null,
        needsManualReview = false,
        reviewNotes = null
    )

    private fun sampleEdge(
        edgeId: Long,
        sourceId: Long,
        targetId: Long,
        relationType: ProgressionRelationType
    ) = ExerciseProgressionEdge(
        edgeId = edgeId,
        sourceExerciseId = sourceId,
        sourceExerciseCode = "EX_$sourceId",
        sourceExerciseName = "Ex $sourceId",
        targetExerciseId = targetId,
        targetExerciseCode = "EX_$targetId",
        targetExerciseName = "Ex $targetId",
        trainingType = ExerciseTreeCategoryType.CALISTHENICS,
        relationType = relationType,
        branchLabel = "Branch",
        notes = "",
        displayOrder = 1
    )
}

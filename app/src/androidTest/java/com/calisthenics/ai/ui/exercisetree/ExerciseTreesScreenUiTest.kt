package com.calisthenics.ai.ui.exercisetree

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.calisthenics.ai.domain.model.*
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExerciseTreesScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun treeCanvasDisplaysAndAllowsClickingLockedAndUnlockedNodesInDarkTheme() {
        var clickedExerciseId: Long? = null
        val nodes = listOf(
            ExerciseTreeNode(
                nodeId = 1L,
                exerciseId = 24L,
                code = "PLANCHE_LEAN",
                name = "Planche Lean",
                trainingType = ExerciseTreeCategoryType.CALISTHENICS,
                subcategoryKey = "STATIC_SKILLS",
                subcategoryDisplayName = "Static Skills",
                progressionDifficulty = DifficultyLevel.BEGINNER,
                catalogDifficulty = DifficultyLevel.BEGINNER,
                difficultyValidated = true,
                treeTier = 1,
                branchKey = "PLANCHE",
                branchLabel = "Planche",
                branchOrder = 1,
                primaryPlacement = true,
                equipment = "Floor",
                targetMuscles = "Front Deltoids",
                primaryMuscles = emptyList(),
                secondaryMuscles = emptyList(),
                imageUrl = null,
                videoUrl = null,
                hasMedia = false,
                recommendedSets = 4,
                recommendedReps = "20s",
                recommendedRestSeconds = 90,
                masteryCriteria = null,
                progress = ExerciseNodeProgress(24L, ExerciseNodeProgressStatus.MASTERED, 100, 3, 3, 3),
                needsManualReview = false,
                reviewNotes = null
            ),
            ExerciseTreeNode(
                nodeId = 2L,
                exerciseId = 4L,
                code = "FULL_PLANCHE",
                name = "Full Planche",
                trainingType = ExerciseTreeCategoryType.CALISTHENICS,
                subcategoryKey = "STATIC_SKILLS",
                subcategoryDisplayName = "Static Skills",
                progressionDifficulty = DifficultyLevel.ELITE,
                catalogDifficulty = DifficultyLevel.ELITE,
                difficultyValidated = true,
                treeTier = 4,
                branchKey = "PLANCHE",
                branchLabel = "Planche",
                branchOrder = 2,
                primaryPlacement = true,
                equipment = "Parallettes",
                targetMuscles = "Front Deltoids",
                primaryMuscles = emptyList(),
                secondaryMuscles = emptyList(),
                imageUrl = null,
                videoUrl = null,
                hasMedia = false,
                recommendedSets = 4,
                recommendedReps = "5s",
                recommendedRestSeconds = 180,
                masteryCriteria = null,
                progress = ExerciseNodeProgress(4L, ExerciseNodeProgressStatus.LOCKED, 0, 0, 0, 5),
                needsManualReview = false,
                reviewNotes = null
            )
        )

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                ExerciseTreeGraphCanvas(
                    treeTitle = "Calisthenics · Static Skills",
                    nodes = nodes,
                    edges = emptyList(),
                    missingNodes = emptyList(),
                    onNodeClick = { clickedExerciseId = it.exerciseId }
                )
            }
        }

        composeRule.onNodeWithText("Planche Lean").assertIsDisplayed()
        composeRule.onNodeWithText("Full Planche").assertIsDisplayed().performClick()
        assertEquals(4L, clickedExerciseId)
    }

    @Test
    fun accessibleListViewDisplaysExercisesInLightTheme() {
        var clickedExerciseId: Long? = null
        val nodes = listOf(
            ExerciseTreeNode(
                nodeId = 10L,
                exerciseId = 151L,
                code = "BENCH_PRESS",
                name = "Barbell Bench Press",
                trainingType = ExerciseTreeCategoryType.GYM,
                subcategoryKey = "CHEST",
                subcategoryDisplayName = "Chest",
                progressionDifficulty = DifficultyLevel.INTERMEDIATE,
                catalogDifficulty = DifficultyLevel.INTERMEDIATE,
                difficultyValidated = true,
                treeTier = 2,
                branchKey = "HORIZONTAL_PRESS",
                branchLabel = "Pressing Strength",
                branchOrder = 1,
                primaryPlacement = true,
                equipment = "Barbell, Flat Bench",
                targetMuscles = "Chest",
                primaryMuscles = emptyList(),
                secondaryMuscles = emptyList(),
                imageUrl = null,
                videoUrl = null,
                hasMedia = false,
                recommendedSets = 4,
                recommendedReps = "8",
                recommendedRestSeconds = 120,
                masteryCriteria = MasteryCriteria(summary = "4x8 across 4 workouts"),
                progress = ExerciseNodeProgress(151L, ExerciseNodeProgressStatus.IN_PROGRESS, 50, 2, 2, 4),
                needsManualReview = false,
                reviewNotes = null
            )
        )

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                ExerciseTreeListView(
                    nodes = nodes,
                    edges = emptyList(),
                    missingNodes = emptyList(),
                    onNodeClick = { clickedExerciseId = it.exerciseId }
                )
            }
        }

        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed().performClick()
        assertEquals(151L, clickedExerciseId)
    }
}

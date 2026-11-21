package com.calisthenics.ai.ui.components.aichat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiExerciseRecommendation
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExerciseRecommendationCardCollapsibleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun recommendationCardsStartCollapsedAndExpandIndependentlyWhilePreservingSelection() {
        val sampleCard = AiActionCard.ExerciseRecommendations(
            focusLabel = "Lower Body & Legs",
            suggestedDayOfWeek = "WEDNESDAY",
            suggestedDayLabel = "Wednesday — Leg Day",
            recommendations = listOf(
                AiExerciseRecommendation(
                    exerciseId = 101L,
                    name = "Bulgarian Split Squat",
                    difficulty = "INTERMEDIATE",
                    equipment = "Bench",
                    prescriptionSummary = "4 sets × 10 reps · Rest 75s",
                    rationale = "Builds unilateral leg strength."
                ),
                AiExerciseRecommendation(
                    exerciseId = 102L,
                    name = "Nordic Hamstring Curl",
                    difficulty = "ADVANCED",
                    equipment = "Floor",
                    prescriptionSummary = "3 sets × 6 reps · Rest 120s",
                    rationale = "Strengthens hamstrings eccentrically."
                )
            )
        )

        var selectedIds by mutableStateOf(emptySet<Long>())

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                ExerciseRecommendationCard(
                    card = sampleCard,
                    selectedExerciseIds = selectedIds,
                    selectedDayOfWeek = "WEDNESDAY",
                    isSubmitting = false,
                    onToggleExercise = { id ->
                        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                    },
                    onSelectDay = {},
                    onPreviewAddSelected = {}
                )
            }
        }

        // Default collapsed: both exercise names + Chevron Down icons visible, details hidden
        composeRule.onNodeWithText("Bulgarian Split Squat").assertIsDisplayed()
        composeRule.onNodeWithText("Nordic Hamstring Curl").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Expand Bulgarian Split Squat").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Expand Nordic Hamstring Curl").assertIsDisplayed()
        composeRule.onNodeWithText("Builds unilateral leg strength.").assertDoesNotExist()
        composeRule.onNodeWithText("Strengthens hamstrings eccentrically.").assertDoesNotExist()

        // Expand card 1 -> reveals card 1 details & switches to Chevron Up; card 2 remains collapsed
        composeRule.onNodeWithTag("recommendation_exercise_card_101").performClick()
        composeRule.onNodeWithText("Builds unilateral leg strength.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Collapse Bulgarian Split Squat").assertIsDisplayed()
        composeRule.onNodeWithText("Strengthens hamstrings eccentrically.").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Expand Nordic Hamstring Curl").assertIsDisplayed()

        // Select exercise 1 inside expanded card
        composeRule.onNodeWithTag("recommendation_checkbox_101").performClick()
        assertTrue(101L in selectedIds)
        composeRule.onNodeWithText("Preview Adding 1 Exercise to Wed").assertIsDisplayed()

        // Collapse card 1 -> selection state preserved
        composeRule.onNodeWithContentDescription("Collapse Bulgarian Split Squat").performClick()
        composeRule.onNodeWithText("Builds unilateral leg strength.").assertDoesNotExist()
        assertTrue(101L in selectedIds)
        composeRule.onNodeWithText("Preview Adding 1 Exercise to Wed").assertIsDisplayed()
    }
}

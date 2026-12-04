package com.calisthenics.ai.ui.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.calisthenics.ai.domain.model.FitnessGoal
import com.calisthenics.ai.domain.model.TrainingStyle
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FitnessGoalsOnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displaysTitleSubtitleAllSixOptionsUnselectedAndSkipHidesContinueUntilSelected() {
        val toggledGoals = mutableListOf<FitnessGoal>()
        var skipped = false

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                FitnessGoalsOnboardingContent(
                    uiState = FitnessGoalsOnboardingUiState(),
                    onToggleGoal = { toggledGoals += it },
                    onContinueGoals = {},
                    onSkip = { skipped = true },
                    onRetry = {},
                    onBackToSelection = {}
                )
            }
        }

        composeRule.onNodeWithText("What are your fitness goals?").assertIsDisplayed()
        composeRule.onNodeWithText("Choose one or more goals.").assertIsDisplayed()
        composeRule.onNodeWithTag("fitness_goals_skip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("fitness_goals_continue_button").assertDoesNotExist()

        FitnessGoal.entries.forEach { goal ->
            composeRule.onNodeWithTag("goal_card_${goal.apiValue}")
                .performScrollTo()
                .assertIsDisplayed()
                .assertIsNotSelected()
        }

        composeRule.onNodeWithTag("goal_card_${FitnessGoal.DEVELOP_GLUTES_LOWER_BODY.apiValue}")
            .performScrollTo()
            .performClick()
        assertEquals(listOf(FitnessGoal.DEVELOP_GLUTES_LOWER_BODY), toggledGoals)

        composeRule.onNodeWithTag("fitness_goals_skip_button").performClick()
        assertTrue(skipped)
    }

    @Test
    fun lightModeSelectedGoalsShowContinueButtonAndInvokeOnContinue() {
        var continued = false

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                FitnessGoalsOnboardingContent(
                    uiState = FitnessGoalsOnboardingUiState(
                        selectedGoals = listOf(
                            FitnessGoal.BUILD_MUSCLE_STRENGTH,
                            FitnessGoal.IMPROVE_FLEXIBILITY
                        )
                    ),
                    onToggleGoal = {},
                    onContinueGoals = { continued = true },
                    onSkip = {},
                    onRetry = {},
                    onBackToSelection = {}
                )
            }
        }

        composeRule.onNodeWithTag("goal_card_${FitnessGoal.BUILD_MUSCLE_STRENGTH.apiValue}")
            .assertIsSelected()
        composeRule.onNodeWithTag("goal_card_${FitnessGoal.IMPROVE_FLEXIBILITY.apiValue}")
            .performScrollTo()
            .assertIsSelected()
        composeRule.onNodeWithTag("goal_card_${FitnessGoal.LEARN_CALISTHENICS_SKILLS.apiValue}")
            .assertIsNotSelected()

        composeRule.onNodeWithTag("fitness_goals_continue_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(continued)
    }

    @Test
    fun trainingStyleStepShowsThreeUnselectedOptionsSupportsSkipAndContinueInBothThemes() {
        var selectedStyle: TrainingStyle? = null
        var skippedStyle = false
        var backClicked = false

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                FitnessGoalsOnboardingContent(
                    uiState = FitnessGoalsOnboardingUiState(
                        selectedGoals = listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH),
                        phase = FitnessGoalsOnboardingPhase.TRAINING_STYLE,
                        selectedTrainingStyle = null
                    ),
                    onToggleGoal = {},
                    onContinueGoals = {},
                    onBackToGoals = { backClicked = true },
                    onSelectTrainingStyle = { selectedStyle = it },
                    onContinueTrainingStyle = {},
                    onSkipTrainingStyle = { skippedStyle = true },
                    onSkip = {},
                    onRetry = {},
                    onBackToSelection = {}
                )
            }
        }

        composeRule.onNodeWithText("How do you prefer to train?").assertIsDisplayed()
        composeRule.onNodeWithText("Choose your preferred training style.").assertIsDisplayed()
        composeRule.onNodeWithText("Calisthenics").assertIsDisplayed()
        composeRule.onNodeWithText("Gym").assertIsDisplayed()
        composeRule.onNodeWithText("Hybrid").assertIsDisplayed()
        composeRule.onNodeWithTag("training_style_skip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("training_style_continue_button").assertDoesNotExist()

        TrainingStyle.entries.forEach { style ->
            composeRule.onNodeWithTag("training_style_card_${style.apiValue}")
                .performScrollTo()
                .assertIsNotSelected()
        }

        composeRule.onNodeWithTag("training_style_card_${TrainingStyle.GYM.apiValue}")
            .performScrollTo()
            .performClick()
        assertEquals(TrainingStyle.GYM, selectedStyle)

        composeRule.onNodeWithTag("training_style_back_button").performClick()
        assertTrue(backClicked)

        composeRule.onNodeWithTag("training_style_skip_button").performClick()
        assertTrue(skippedStyle)
    }

    @Test
    fun trainingStyleSelectedStateInLightThemeShowsContinueButtonAndTriggersAutoPlanGeneration() {
        var submittedTrainingStyle = false

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                FitnessGoalsOnboardingContent(
                    uiState = FitnessGoalsOnboardingUiState(
                        selectedGoals = listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH),
                        phase = FitnessGoalsOnboardingPhase.TRAINING_STYLE,
                        selectedTrainingStyle = TrainingStyle.HYBRID
                    ),
                    onToggleGoal = {},
                    onContinueGoals = {},
                    onSelectTrainingStyle = {},
                    onContinueTrainingStyle = { submittedTrainingStyle = true },
                    onSkip = {},
                    onRetry = {},
                    onBackToSelection = {}
                )
            }
        }

        composeRule.onNodeWithTag("training_style_card_${TrainingStyle.CALISTHENICS.apiValue}")
            .assertIsNotSelected()
        composeRule.onNodeWithTag("training_style_card_${TrainingStyle.GYM.apiValue}")
            .assertIsNotSelected()
        composeRule.onNodeWithTag("training_style_card_${TrainingStyle.HYBRID.apiValue}")
            .performScrollTo()
            .assertIsSelected()

        composeRule.onNodeWithTag("training_style_continue_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(submittedTrainingStyle)
    }

    @Test
    fun loadingStateDisplaysGenerationMessageAndSelectedGoalsAndStyle() {
        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                FitnessGoalsOnboardingContent(
                    uiState = FitnessGoalsOnboardingUiState(
                        selectedGoals = listOf(FitnessGoal.LEARN_CALISTHENICS_SKILLS),
                        selectedTrainingStyle = TrainingStyle.CALISTHENICS,
                        phase = FitnessGoalsOnboardingPhase.GENERATING
                    ),
                    onToggleGoal = {},
                    onContinueGoals = {},
                    onSkip = {},
                    onRetry = {},
                    onBackToSelection = {}
                )
            }
        }

        composeRule.onNodeWithText("Creating your personalized workout plan...").assertIsDisplayed()
        composeRule.onNodeWithText("Learn calisthenics skills").assertIsDisplayed()
        composeRule.onNodeWithText("Calisthenics").assertIsDisplayed()
    }

    @Test
    fun errorStatePreservesSelectedGoalsAndTrainingStyleAndInvokesRetry() {
        var retried = false

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                FitnessGoalsOnboardingContent(
                    uiState = FitnessGoalsOnboardingUiState(
                        selectedGoals = listOf(FitnessGoal.LOSE_FAT_CONDITIONING),
                        selectedTrainingStyle = TrainingStyle.GYM,
                        phase = FitnessGoalsOnboardingPhase.ERROR,
                        errorMessage = "Network request timed out."
                    ),
                    onToggleGoal = {},
                    onContinueGoals = {},
                    onSkip = {},
                    onRetry = { retried = true },
                    onBackToSelection = {}
                )
            }
        }

        composeRule.onNodeWithText("Could not create your workout plan").assertIsDisplayed()
        composeRule.onNodeWithText("Network request timed out.").assertIsDisplayed()
        composeRule.onNodeWithText("Lose fat & improve conditioning").assertIsDisplayed()
        composeRule.onNodeWithText("Gym").assertIsDisplayed()
        composeRule.onNodeWithTag("fitness_goals_retry_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(retried)
    }
}

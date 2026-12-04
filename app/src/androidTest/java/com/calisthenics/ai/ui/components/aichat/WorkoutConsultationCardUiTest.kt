package com.calisthenics.ai.ui.components.aichat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiConsultationFinding
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WorkoutConsultationCardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersButtonForEveryUndertrainedMuscleAndDispatchesExactMuscleGroup() {
        val card = AiActionCard.WorkoutConsultation(
            focusArea = "Routine Balance Audit",
            balanceScore = 58,
            findings = listOf(
                AiConsultationFinding(
                    severity = "WARNING",
                    title = "Posterior chain undertrained",
                    detail = "Hamstrings and glutes receive fewer weekly sets than quads."
                )
            ),
            undertrainedMuscles = listOf("Hamstrings", "Glutes", "Rear Deltoids"),
            suggestedActionPrompt = "Recommend exercises for Hamstrings, Glutes, and Rear Deltoids"
        )

        val dispatched = mutableListOf<Pair<String, String>>()

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                WorkoutConsultationCard(
                    card = card,
                    onAskFollowUp = {},
                    onRecommendMuscle = { muscle, key ->
                        dispatched.add(muscle to key)
                    }
                )
            }
        }

        composeRule.onNodeWithText("Recommend exercise for Hamstrings").assertIsDisplayed()
        composeRule.onNodeWithText("Recommend exercise for Glutes").assertIsDisplayed()
        composeRule.onNodeWithText("Recommend exercise for Rear Deltoids").assertIsDisplayed()

        composeRule.onNodeWithTag("consultation_recommend_btn_glutes")
            .assertIsEnabled()
            .assert(hasClickAction())
            .performClick()

        composeRule.onNodeWithTag("consultation_recommend_btn_rear_deltoids")
            .assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(
            listOf(
                "Glutes" to "muscle:glutes",
                "Rear Deltoids" to "muscle:rear deltoids"
            ),
            dispatched
        )
    }

    @Test
    fun busyStateDisablesAllButtonsShowsLoadingTextAndPreventsDuplicateClicks() {
        val card = AiActionCard.WorkoutConsultation(
            balanceScore = 62,
            undertrainedMuscles = listOf("Hamstrings", "Glutes")
        )

        var isBusy by mutableStateOf(false)
        var activeActionKey by mutableStateOf<String?>(null)
        val clickedMuscles = mutableListOf<String>()

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                WorkoutConsultationCard(
                    card = card,
                    isBusy = isBusy,
                    activeActionKey = activeActionKey,
                    onAskFollowUp = {},
                    onRecommendMuscle = { muscle, key ->
                        clickedMuscles.add(muscle)
                        isBusy = true
                        activeActionKey = key
                    }
                )
            }
        }

        composeRule.onNodeWithTag("consultation_recommend_btn_hamstrings").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Hamstrings"), clickedMuscles)
        composeRule.onNodeWithText("Recommending Hamstrings...").assertIsDisplayed()
        composeRule.onNodeWithTag("consultation_recommend_btn_hamstrings").assertIsNotEnabled()
        composeRule.onNodeWithTag("consultation_recommend_btn_glutes").assertIsNotEnabled()

        // Clicking again while disabled / busy must not dispatch duplicate calls
        composeRule.onNodeWithTag("consultation_recommend_btn_hamstrings").performClick()
        composeRule.onNodeWithTag("consultation_recommend_btn_glutes").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("Hamstrings"), clickedMuscles)

        // Clearing busy state re-enables buttons so another muscle can be requested
        composeRule.runOnIdle {
            isBusy = false
            activeActionKey = null
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("consultation_recommend_btn_glutes")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Hamstrings", "Glutes"), clickedMuscles)
    }

    @Test
    fun rendersFallbackActionPromptWhenNoUndertrainedMusclesProvided() {
        val card = AiActionCard.WorkoutConsultation(
            balanceScore = 88,
            undertrainedMuscles = emptyList(),
            suggestedActionPrompt = "Create a balanced push/pull progression for next week"
        )

        val followUps = mutableListOf<String>()

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                WorkoutConsultationCard(
                    card = card,
                    onAskFollowUp = { prompt -> followUps.add(prompt) },
                    onRecommendMuscle = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("consultation_followup_btn")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertEquals(
            listOf("Create a balanced push/pull progression for next week"),
            followUps
        )
    }

    @Test
    fun tallAssistantMessageBubbleAllowsClickingRecommendationButtonsAfterScrolling() {
        val longMarkdown = buildString {
            appendLine("### Workout Plan Audit")
            repeat(120) { idx ->
                appendLine("${idx + 1}. **Finding #$idx**: Detailed training volume and recovery analysis across primary and secondary muscle groups.")
            }
        }
        val card = AiActionCard.WorkoutConsultation(
            balanceScore = 53,
            findings = (1..8).map { i ->
                AiConsultationFinding(
                    severity = "WARNING",
                    title = "Finding $i",
                    detail = "Detailed coverage note for gap $i requiring targeted follow-up volume."
                )
            },
            undertrainedMuscles = listOf("Lateral Deltoids", "Calves")
        )

        val clicked = mutableListOf<String>()

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item(key = 120L) {
                        AiAssistantMessageBubble(
                            markdown = longMarkdown,
                            extraContent = {
                                WorkoutConsultationCard(
                                    card = card,
                                    onAskFollowUp = {},
                                    onRecommendMuscle = { muscle, _ -> clicked.add(muscle) }
                                )
                            }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("consultation_recommend_btn_calves")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertEquals(listOf("Calves"), clicked)
    }
}

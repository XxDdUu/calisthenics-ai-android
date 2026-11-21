package com.calisthenics.ai.ui.components.aichat

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.calisthenics.ai.domain.model.ExercisePrescriptionValues
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanOperationType
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewDayDiff
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewItem
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WorkoutPlanPreviewCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleMovePreview(
        status: WorkoutPlanPreviewStatus = WorkoutPlanPreviewStatus.PENDING,
        revision: Int = 1,
        sets: Int = 4
    ) = WorkoutPlanChangePreview(
        previewId = "preview-ui-1",
        conversationId = 10L,
        workoutPlanId = 50L,
        workoutPlanName = "Push Pull Skills",
        status = status,
        revision = revision,
        explanation = "Move Front Lever Raises from Monday to Tuesday and update to $sets sets × 10 reps · Rest 90s.",
        affectedDays = listOf(
            WorkoutPlanPreviewDayDiff(
                dayId = 1L,
                dayOfWeek = "MONDAY",
                dayTitle = "Monday — PUSH",
                changes = listOf(
                    WorkoutPlanPreviewItem(
                        badge = "REMOVE",
                        operationType = WorkoutPlanOperationType.MOVE_EXERCISE,
                        exerciseId = 100L,
                        exerciseName = "Front Lever Raises",
                        previousSummary = "3 sets × 10 reps · Rest 90s",
                        previousValues = ExercisePrescriptionValues(sets = 3, reps = 10, restSeconds = 90),
                        detailText = "Moved to Tuesday"
                    )
                )
            ),
            WorkoutPlanPreviewDayDiff(
                dayId = 2L,
                dayOfWeek = "TUESDAY",
                dayTitle = "Tuesday — PULL",
                changes = listOf(
                    WorkoutPlanPreviewItem(
                        badge = "ADD",
                        operationType = WorkoutPlanOperationType.MOVE_EXERCISE,
                        exerciseId = 100L,
                        exerciseName = "Front Lever Raises",
                        previousSummary = "3 sets × 10 reps · Rest 90s",
                        proposedSummary = "$sets sets × 10 reps · Rest 90s",
                        previousValues = ExercisePrescriptionValues(sets = 3, reps = 10, restSeconds = 90),
                        proposedValues = ExercisePrescriptionValues(sets = sets, reps = 10, restSeconds = 90),
                        detailText = "Moved from Monday"
                    )
                )
            )
        )
    )

    @Test
    fun pendingPreviewDisplaysAffectedDaysBadgesAndTriggersConfirmAndCancel() {
        var confirmedId: String? = null
        var cancelledId: String? = null

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                WorkoutPlanPreviewCard(
                    preview = sampleMovePreview(),
                    isSubmitting = false,
                    onConfirm = { confirmedId = it },
                    onCancel = { cancelledId = it },
                    onViewPlansClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Workout Plan Preview").assertIsDisplayed()
        composeRule.onNodeWithText("Monday — PUSH").assertIsDisplayed()
        composeRule.onNodeWithText("Tuesday — PULL").assertIsDisplayed()
        composeRule.onNodeWithText("4 sets × 10 reps · Rest 90s").assertIsDisplayed()
        composeRule.onNodeWithTag("workout_preview_confirm_btn").performClick()
        composeRule.onNodeWithTag("workout_preview_cancel_btn").performClick()

        assertEquals("preview-ui-1", confirmedId)
        assertEquals("preview-ui-1", cancelledId)
    }

    @Test
    fun submittingStateDisablesActionButtonsToPreventDuplicateClicks() {
        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                WorkoutPlanPreviewCard(
                    preview = sampleMovePreview(),
                    isSubmitting = true,
                    onConfirm = {},
                    onCancel = {},
                    onViewPlansClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("workout_preview_confirm_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("workout_preview_cancel_btn").assertIsNotEnabled()
        composeRule.onNodeWithText("Applying...").assertIsDisplayed()
    }

    @Test
    fun confirmedAndRevisedStatesRenderUpdatedSummaryAndRevisionBadge() {
        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                WorkoutPlanPreviewCard(
                    preview = sampleMovePreview(status = WorkoutPlanPreviewStatus.CONFIRMED, revision = 2, sets = 5),
                    isSubmitting = false,
                    onConfirm = {},
                    onCancel = {},
                    onViewPlansClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Rev 2").assertIsDisplayed()
        composeRule.onNodeWithText("5 sets × 10 reps · Rest 90s").assertIsDisplayed()
        composeRule.onNodeWithText("Changes applied and verified in your workout plan.").assertIsDisplayed()
        composeRule.onNodeWithText("View Updated Plan").assertIsDisplayed()
    }
}

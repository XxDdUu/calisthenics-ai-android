package com.calisthenics.ai.ui.workoutsession.bubble

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.data.local.TokenManager
import com.calisthenics.ai.data.local.WorkoutExperiencePreferences
import com.calisthenics.ai.domain.model.WorkoutSession
import com.calisthenics.ai.domain.model.WorkoutSessionHistoryPage
import com.calisthenics.ai.domain.model.WorkoutSessionSetUpdate
import com.calisthenics.ai.domain.repository.WorkoutSessionRepository
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class UnfinishedWorkoutBubbleHostTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun closingBubbleKeepsItDismissedWhenNavigatingAcrossScreens() {
        val activeSession = WorkoutSession(
            id = 555L,
            workoutPlanId = 10L,
            workoutPlanDayId = 20L,
            assignmentId = null,
            source = "PERSONAL",
            title = "Upper Body Strength",
            workoutDate = LocalDate.now().toString(),
            status = "IN_PROGRESS",
            startedAt = "2026-11-24T09:00:00Z",
            lastSavedAt = "2026-11-24T09:15:00Z",
            completedAt = null,
            durationSeconds = 900L,
            completedExercises = 0,
            skippedExercises = 0,
            unfinishedExercises = 1,
            completedSets = 1,
            totalReps = 8,
            totalHoldDurationSeconds = 0,
            exercises = emptyList(),
            classification = "UNFINISHED"
        )
        val fakeRepo = object : WorkoutSessionRepository {
            override suspend fun startOrResume(
                planId: Long,
                dayId: Long,
                date: String,
                assignmentId: Long?
            ): Result<WorkoutSession> = Result.success(activeSession)

            override suspend fun startScheduledSession(sessionId: Long): Result<WorkoutSession> =
                Result.success(activeSession)

            override suspend fun getSession(sessionId: Long): Result<WorkoutSession> =
                Result.success(activeSession)

            override suspend fun getActiveSessions(): Result<List<WorkoutSession>> =
                Result.success(listOf(activeSession))

            override fun observeActiveSessions() = flowOf(listOf(activeSession))

            override suspend fun getHistory(page: Int, size: Int): Result<WorkoutSessionHistoryPage> =
                Result.failure(UnsupportedOperationException())

            override fun hasPendingChanges(sessionId: Long): Boolean = false

            override suspend fun reapplyConflictedChanges(sessionId: Long): Result<WorkoutSession> =
                Result.failure(UnsupportedOperationException())

            override suspend fun saveSetDraft(
                sessionId: Long,
                exerciseId: Long,
                setId: Long,
                update: WorkoutSessionSetUpdate
            ): Result<Unit> = Result.success(Unit)

            override suspend fun updateSet(
                sessionId: Long,
                exerciseId: Long,
                setId: Long,
                update: WorkoutSessionSetUpdate
            ): Result<WorkoutSession> = Result.failure(UnsupportedOperationException())

            override suspend fun addSet(sessionId: Long, exerciseId: Long): Result<WorkoutSession> =
                Result.failure(UnsupportedOperationException())

            override suspend fun deleteSet(
                sessionId: Long,
                exerciseId: Long,
                setId: Long
            ): Result<WorkoutSession> = Result.failure(UnsupportedOperationException())

            override suspend fun updateExercise(
                sessionId: Long,
                exerciseId: Long,
                status: String,
                expectedVersion: Long
            ): Result<WorkoutSession> = Result.failure(UnsupportedOperationException())

            override fun hasSyncConflict(sessionId: Long): Boolean = false

            override suspend fun finish(sessionId: Long, confirmPartial: Boolean): Result<WorkoutSession> =
                Result.failure(UnsupportedOperationException())
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = WorkoutExperiencePreferences(context, TokenManager(context))
        val coordinator = UnfinishedWorkoutBubbleCoordinator(
            workoutSessionRepository = fakeRepo,
            workoutExperiencePreferences = prefs,
            accountSessionManager = AccountSessionManager()
        ).also { it.stopPolling() }
        val viewModel = UnfinishedWorkoutBubbleViewModel(coordinator)

        var routeSetter: ((String) -> Unit)? = null

        composeRule.setContent {
            var currentRoute by remember { mutableStateOf("home") }
            routeSetter = { currentRoute = it }
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                UnfinishedWorkoutBubbleHost(
                    onResumeSession = {},
                    currentRoute = currentRoute,
                    viewModel = viewModel
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper Body Strength").assertIsDisplayed()

        // Close the bubble
        composeRule.onNodeWithTag("unfinished_workout_bubble_dismiss").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper Body Strength").assertDoesNotExist()

        // Navigate across other screens; bubble must remain closed
        composeRule.runOnUiThread { routeSetter?.invoke("training") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper Body Strength").assertDoesNotExist()

        composeRule.runOnUiThread { routeSetter?.invoke("profile") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper Body Strength").assertDoesNotExist()

        composeRule.runOnUiThread { routeSetter?.invoke("settings") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper Body Strength").assertDoesNotExist()
    }
}

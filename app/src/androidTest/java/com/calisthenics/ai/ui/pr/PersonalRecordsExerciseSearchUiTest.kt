package com.calisthenics.ai.ui.pr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.calisthenics.ai.data.remote.dto.CreatePrRequestDto
import com.calisthenics.ai.data.remote.dto.ExerciseHistorySessionDto
import com.calisthenics.ai.data.remote.dto.ExerciseProgressDto
import com.calisthenics.ai.data.remote.dto.MonthlyAnalyticsDto
import com.calisthenics.ai.data.remote.dto.NotificationDto
import com.calisthenics.ai.data.remote.dto.PersonalRecordDto
import com.calisthenics.ai.data.remote.dto.SharedPersonalRecordDto
import com.calisthenics.ai.data.remote.dto.TrainingInsightsDto
import com.calisthenics.ai.data.remote.dto.TrainingOverviewDto
import com.calisthenics.ai.data.remote.dto.UpdatePrRequestDto
import com.calisthenics.ai.data.remote.dto.WeeklyAnalyticsDto
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.repository.AnalyticsRepository
import com.calisthenics.ai.domain.repository.ExerciseRepository
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test

class PersonalRecordsExerciseSearchUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val pullUp = Exercise(
        id = 1L,
        name = "Weighted Pull-up",
        code = "weighted-pull-up",
        category = ExerciseCategory.PULL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        description = "Weighted pull-up",
        targetMuscles = "Lats, Biceps",
        instructions = "Pull chin over bar"
    )

    private val handstandPushUp = Exercise(
        id = 2L,
        name = "Handstand Push-up",
        code = "hspu",
        category = ExerciseCategory.PUSH,
        difficulty = DifficultyLevel.ADVANCED,
        description = "Vertical press",
        targetMuscles = "Shoulders, Triceps",
        instructions = "Press to lockout"
    )

    private val existingPr = PersonalRecordDto(
        id = 10L,
        exerciseId = 1L,
        exerciseName = "Weighted Pull-up",
        recordType = "MAX_WEIGHT",
        recordValue = 35.0,
        unit = "kg",
        achievedAt = "2026-11-10T00:00:00Z"
    )

    @Test
    fun addAndEditPrSearchDynamicallyAndPopulateExerciseField() {
        val viewModel = PersonalRecordsViewModel(
            analyticsRepository = FakeAnalyticsRepository(listOf(existingPr)),
            exerciseRepository = FakeExerciseRepository(listOf(pullUp, handstandPushUp))
        )

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                PersonalRecordsScreen(onBack = {}, viewModel = viewModel)
            }
        }

        // 1. Add PR -> open search -> filter dynamically -> select exercise
        composeRule.onNodeWithContentDescription("Add PR").performClick()
        composeRule.onNodeWithText("Search exercises...").performClick()
        composeRule.onNodeWithText("Search exercises...").performTextInput("Handstand")
        composeRule.onNodeWithText("Handstand Push-up").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Handstand Push-up").assertIsDisplayed()

        // Dismiss add form
        composeRule.onNodeWithText("Cancel").performClick()

        // 2. Edit PR -> open search -> select exercise
        composeRule.onNodeWithText("Edit").performClick()
        composeRule.onNodeWithText("Weighted Pull-up").performClick()
        composeRule.onNodeWithText("Search exercises...").performTextInput("Handstand")
        composeRule.onNodeWithText("Handstand Push-up").performClick()
        composeRule.onNodeWithText("Handstand Push-up").assertIsDisplayed()
    }

    private class FakeExerciseRepository(
        private val exercises: List<Exercise>
    ) : ExerciseRepository {
        override suspend fun getExercises(): Result<List<Exercise>> = Result.success(exercises)
        override suspend fun getExerciseById(id: Long): Result<Exercise> =
            exercises.firstOrNull { it.id == id }?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException())

        override suspend fun getExerciseByCode(code: String): Result<Exercise> =
            exercises.firstOrNull { it.code == code }?.let { Result.success(it) }
                ?: Result.failure(NoSuchElementException())
    }

    private class FakeAnalyticsRepository(
        private val prs: List<PersonalRecordDto>
    ) : AnalyticsRepository {
        override suspend fun getUserPersonalRecords(
            exerciseId: Long?,
            prType: String?,
            startDate: String?,
            endDate: String?
        ): Result<List<PersonalRecordDto>> = Result.success(prs)

        override suspend fun getPrHistory(exerciseId: Long, prType: String?): Result<List<PersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun getClientSharedPRs(): Result<List<SharedPersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun getTrainingOverview(): Result<TrainingOverviewDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getWeeklyAnalytics(): Result<WeeklyAnalyticsDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getMonthlyAnalytics(yearMonth: String?): Result<MonthlyAnalyticsDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getTrainingInsights(): Result<TrainingInsightsDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getExerciseHistory(exerciseId: Long): Result<List<ExerciseHistorySessionDto>> =
            Result.success(emptyList())

        override suspend fun getExerciseProgress(exerciseId: Long, filter: String?): Result<ExerciseProgressDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getExerciseRecords(exerciseId: Long): Result<List<PersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun getWorkoutSessionRecords(sessionId: Long): Result<List<PersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun sharePersonalRecord(
            prId: Long,
            recipientId: Long?,
            clientMessageId: String?
        ): Result<SharedPersonalRecordDto> = Result.failure(UnsupportedOperationException())

        override suspend fun batchSharePRs(
            prIds: List<Long>,
            recipientId: Long?,
            clientMessageId: String?
        ): Result<List<SharedPersonalRecordDto>> = Result.failure(UnsupportedOperationException())

        override suspend fun getClientFeedbacks(): Result<List<SharedPersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun getCoachSharedPRs(unread: Boolean?): Result<List<SharedPersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun markPrShareAsRead(shareId: Long): Result<SharedPersonalRecordDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getCoachClientPRs(clientId: Long): Result<List<PersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun getCoachClientSharedPRs(clientId: Long): Result<List<SharedPersonalRecordDto>> =
            Result.success(emptyList())

        override suspend fun getCoachClientOverview(clientId: Long): Result<TrainingOverviewDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getCoachClientExerciseProgress(
            clientId: Long,
            exerciseId: Long,
            filter: String?
        ): Result<ExerciseProgressDto> = Result.failure(UnsupportedOperationException())

        override suspend fun addCoachFeedback(
            shareId: Long,
            feedback: String,
            rating: Int?
        ): Result<SharedPersonalRecordDto> = Result.failure(UnsupportedOperationException())

        override suspend fun getNotifications(unreadOnly: Boolean?): Result<List<NotificationDto>> =
            Result.success(emptyList())

        override suspend fun getUnreadNotificationsCount(): Result<Long> = Result.success(0L)
        override suspend fun markNotificationAsRead(id: Long): Result<Unit> = Result.success(Unit)
        override suspend fun markAllNotificationsAsRead(): Result<Unit> = Result.success(Unit)
        override suspend fun createPersonalRecord(request: CreatePrRequestDto): Result<PersonalRecordDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun getLatestPr(exerciseId: Long, prType: String?): Result<PersonalRecordDto> =
            Result.failure(UnsupportedOperationException())

        override suspend fun updatePersonalRecord(
            id: Long,
            request: UpdatePrRequestDto
        ): Result<PersonalRecordDto> = Result.failure(UnsupportedOperationException())

        override suspend fun deletePersonalRecord(id: Long): Result<Unit> = Result.success(Unit)
        override suspend fun getCoachClientPrRecords(
            clientId: Long,
            exerciseId: Long?,
            prType: String?
        ): Result<List<PersonalRecordDto>> = Result.success(emptyList())

        override suspend fun getCoachClientPrHistory(
            clientId: Long,
            exerciseId: Long,
            prType: String?
        ): Result<List<PersonalRecordDto>> = Result.success(emptyList())
    }
}

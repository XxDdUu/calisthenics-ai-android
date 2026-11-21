package com.calisthenics.ai.ui.training

import com.calisthenics.ai.data.remote.dto.MonthlyAnalyticsDto
import com.calisthenics.ai.data.remote.dto.MuscleVolumeDistributionDto
import com.calisthenics.ai.data.remote.dto.PersonalRecordDto
import com.calisthenics.ai.data.remote.dto.SharedPersonalRecordDto
import com.calisthenics.ai.data.remote.dto.TrainingInsightsDto
import com.calisthenics.ai.data.remote.dto.TrainingOverviewDto
import com.calisthenics.ai.data.remote.dto.WeeklyAnalyticsDto
import com.calisthenics.ai.data.remote.dto.WeeklyMuscleAnalyticsDto
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.repository.AnalyticsRepository
import com.calisthenics.ai.ui.components.anatomy.AnatomyViewMode
import com.calisthenics.ai.ui.components.anatomy.ContributionFilter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingAnalyticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val analyticsRepository: AnalyticsRepository = mockk()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleMuscleMap(
        startDate: String = "2026-10-26",
        endDate: String = "2026-11-01",
        workouts: Int = 4,
        sets: Int = 16,
        muscleId: String = "chest",
        primarySets: Int = 10,
        secondarySets: Int = 4
    ): WeeklyMuscleAnalyticsDto = WeeklyMuscleAnalyticsDto(
        startDate = startDate,
        endDate = endDate,
        totalCompletedWorkouts = workouts,
        totalCompletedSets = sets,
        totalEffectiveSets = primarySets + secondarySets * 0.5,
        muscles = listOf(
            MuscleVolumeDistributionDto(
                muscleId = muscleId,
                displayName = muscleId.replace('_', ' '),
                region = "UPPER_BODY",
                primaryView = "FRONT",
                views = listOf("FRONT"),
                primarySets = primarySets,
                secondarySets = secondarySets,
                effectiveSets = primarySets + secondarySets * 0.5,
                primaryReps = 80,
                secondaryReps = 24,
                distributionPercentage = 45.0,
                activationIntensity = 0.8,
                trainingStatus = "OPTIMAL"
            )
        ),
        regionDistribution = mapOf("UPPER_BODY" to 70.0, "CORE" to 15.0, "LOWER_BODY" to 15.0),
        optimalMuscles = listOf(muscleId),
        undertrainedMuscles = listOf("calves"),
        overloadedMuscles = emptyList()
    )

    @Test
    fun loadsOverviewAndInsightsAndWeeklyMuscleMapSuccessfully() = runTest {
        val overview = TrainingOverviewDto(
            totalWorkoutsCompleted = 12,
            currentStreakDays = 4,
            longestStreakDays = 7,
            activeDaysThisMonth = 10,
            totalVolumeKg = 3200.0,
            totalExercisesTracked = 8,
            totalPersonalRecords = 3,
            recentPRs = listOf(
                PersonalRecordDto(
                    id = 1L,
                    exerciseId = 5L,
                    exerciseName = "Weighted Dip",
                    recordType = "MAX_WEIGHT",
                    recordValue = 40.0,
                    formattedValue = "+40.0 kg",
                    achievedAt = "2026-11-01"
                )
            )
        )

        val weekly = WeeklyAnalyticsDto(
            startDate = "2026-10-26",
            endDate = "2026-11-01",
            totalWorkouts = 4,
            totalSets = 16,
            totalReps = 128,
            totalVolumeKg = 1200.0,
            totalDurationSeconds = 3600,
            activeDays = 4
        )

        val insights = TrainingInsightsDto(
            currentStreakDays = 4,
            longestStreakDays = 7,
            weeklyFrequency = 4.0,
            activeDaysCount = 10,
            insights = listOf("Your training volume increased by 15% this week.")
        )

        val muscleMap = sampleMuscleMap()

        coEvery { analyticsRepository.getTrainingOverview() } returns Result.success(overview)
        coEvery { analyticsRepository.getWeeklyAnalytics() } returns Result.success(weekly)
        coEvery { analyticsRepository.getMonthlyAnalytics() } returns Result.success(MonthlyAnalyticsDto(yearMonth = "2026-11"))
        coEvery { analyticsRepository.getTrainingInsights() } returns Result.success(insights)
        coEvery { analyticsRepository.getClientSharedPRs() } returns Result.success(emptyList())
        coEvery { analyticsRepository.getWeeklyMuscleMap(0) } returns Result.success(muscleMap)

        val viewModel = TrainingAnalyticsViewModel(analyticsRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isLoadingMuscleMap)
        assertNull(state.muscleMapError)
        assertNotNull(state.overview)
        assertEquals(4, state.overview?.currentStreakDays)
        assertEquals(1, state.insights?.insights?.size)
        assertEquals(muscleMap, state.weeklyMuscleMap)
        assertEquals(0, state.selectedWeekOffset)
        assertEquals(AnatomyViewMode.DUAL, state.muscleViewMode)
        assertEquals(ContributionFilter.COMBINED_EFFECTIVE, state.contributionFilter)
    }

    @Test
    fun sharesPersonalRecordWithCoachSuccessfully() = runTest {
        val pr = PersonalRecordDto(
            id = 50L,
            exerciseId = 2L,
            exerciseName = "Muscle-up",
            recordType = "MAX_REPS",
            recordValue = 10.0,
            formattedValue = "10 reps",
            achievedAt = "2026-11-01"
        )

        val shared = SharedPersonalRecordDto(
            id = 100L,
            personalRecord = pr,
            clientUserId = 1L,
            clientName = "Client",
            coachUserId = 2L,
            coachName = "Coach Dave",
            sharedAt = "2026-11-01"
        )

        coEvery { analyticsRepository.getTrainingOverview() } returns Result.success(TrainingOverviewDto())
        coEvery { analyticsRepository.getWeeklyAnalytics() } returns Result.success(WeeklyAnalyticsDto(startDate = "", endDate = ""))
        coEvery { analyticsRepository.getMonthlyAnalytics() } returns Result.success(MonthlyAnalyticsDto(yearMonth = ""))
        coEvery { analyticsRepository.getTrainingInsights() } returns Result.success(TrainingInsightsDto())
        coEvery { analyticsRepository.getClientSharedPRs() } returns Result.success(emptyList())
        coEvery { analyticsRepository.getWeeklyMuscleMap(any()) } returns Result.success(sampleMuscleMap())
        coEvery { analyticsRepository.sharePersonalRecord(50L, any(), any()) } returns Result.success(shared)

        val viewModel = TrainingAnalyticsViewModel(analyticsRepository)
        advanceUntilIdle()

        viewModel.shareRecordWithCoach(50L, recipientId = 2L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.sharedPrs.size)
        assertEquals(100L, state.sharedPrs.first().id)
        assertNotNull(state.shareSuccessMessage)
    }

    @Test
    fun switchesWeekOffsetsAndReloadsMuscleMapAndSupportsRetry() = runTest {
        val currentWeekMap = sampleMuscleMap(startDate = "2026-11-09", endDate = "2026-11-15", muscleId = "chest")
        val lastWeekMap = sampleMuscleMap(startDate = "2026-11-02", endDate = "2026-11-08", muscleId = "latissimus_dorsi")
        val twoWeeksAgoMap = sampleMuscleMap(startDate = "2026-10-26", endDate = "2026-11-01", muscleId = "quadriceps")

        coEvery { analyticsRepository.getTrainingOverview() } returns Result.success(TrainingOverviewDto())
        coEvery { analyticsRepository.getWeeklyAnalytics() } returns Result.success(WeeklyAnalyticsDto())
        coEvery { analyticsRepository.getMonthlyAnalytics() } returns Result.success(MonthlyAnalyticsDto())
        coEvery { analyticsRepository.getTrainingInsights() } returns Result.success(TrainingInsightsDto())
        coEvery { analyticsRepository.getClientSharedPRs() } returns Result.success(emptyList())
        coEvery { analyticsRepository.getWeeklyMuscleMap(0) } returns Result.success(currentWeekMap)
        coEvery { analyticsRepository.getWeeklyMuscleMap(-1) } returns Result.failure(RuntimeException("Network timeout"))
        coEvery { analyticsRepository.getWeeklyMuscleMap(-2) } returns Result.success(twoWeeksAgoMap)

        val viewModel = TrainingAnalyticsViewModel(analyticsRepository)
        advanceUntilIdle()
        assertEquals(currentWeekMap, viewModel.uiState.value.weeklyMuscleMap)

        // Switching to -1 fails -> must clear stale week 0 map and expose error
        viewModel.selectWeekOffset(-1)
        advanceUntilIdle()
        assertEquals(-1, viewModel.uiState.value.selectedWeekOffset)
        assertNull(viewModel.uiState.value.weeklyMuscleMap)
        assertEquals("Network timeout", viewModel.uiState.value.muscleMapError)
        assertFalse(viewModel.uiState.value.isLoadingMuscleMap)

        // Retry recovers for -1
        coEvery { analyticsRepository.getWeeklyMuscleMap(-1) } returns Result.success(lastWeekMap)
        viewModel.retryMuscleMap()
        advanceUntilIdle()
        assertEquals(lastWeekMap, viewModel.uiState.value.weeklyMuscleMap)
        assertNull(viewModel.uiState.value.muscleMapError)

        // Switch to -2
        viewModel.selectWeekOffset(-2)
        advanceUntilIdle()
        assertEquals(-2, viewModel.uiState.value.selectedWeekOffset)
        assertEquals(twoWeeksAgoMap, viewModel.uiState.value.weeklyMuscleMap)

        coVerify(exactly = 1) { analyticsRepository.getWeeklyMuscleMap(0) }
        coVerify(exactly = 2) { analyticsRepository.getWeeklyMuscleMap(-1) }
        coVerify(exactly = 1) { analyticsRepository.getWeeklyMuscleMap(-2) }
    }

    @Test
    fun fallsBackToWeeklyEmbeddedMuscleMapWhenDedicatedCallIsUnstubbedOrFails() = runTest {
        val embeddedMap = sampleMuscleMap(muscleId = "triceps", primarySets = 8, secondarySets = 6)
        val weeklyWithEmbeddedMap = WeeklyAnalyticsDto(
            startDate = "2026-11-09",
            endDate = "2026-11-15",
            totalWorkouts = 3,
            totalSets = 14,
            muscleMap = embeddedMap
        )

        coEvery { analyticsRepository.getTrainingOverview() } returns Result.success(TrainingOverviewDto())
        coEvery { analyticsRepository.getWeeklyAnalytics() } returns Result.success(weeklyWithEmbeddedMap)
        coEvery { analyticsRepository.getMonthlyAnalytics() } returns Result.success(MonthlyAnalyticsDto())
        coEvery { analyticsRepository.getTrainingInsights() } returns Result.success(TrainingInsightsDto())
        coEvery { analyticsRepository.getClientSharedPRs() } returns Result.success(emptyList())
        // Intentionally DO NOT stub getWeeklyMuscleMap(0) on strict MockK mock!

        val viewModel = TrainingAnalyticsViewModel(analyticsRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isLoadingMuscleMap)
        assertNull(state.muscleMapError)
        assertEquals(embeddedMap, state.weeklyMuscleMap)
    }

    @Test
    fun updatesMuscleSelectionViewModeAndContributionFilter() = runTest {
        coEvery { analyticsRepository.getTrainingOverview() } returns Result.success(TrainingOverviewDto())
        coEvery { analyticsRepository.getWeeklyAnalytics() } returns Result.success(WeeklyAnalyticsDto())
        coEvery { analyticsRepository.getMonthlyAnalytics() } returns Result.success(MonthlyAnalyticsDto())
        coEvery { analyticsRepository.getTrainingInsights() } returns Result.success(TrainingInsightsDto())
        coEvery { analyticsRepository.getClientSharedPRs() } returns Result.success(emptyList())
        coEvery { analyticsRepository.getWeeklyMuscleMap(0) } returns Result.success(sampleMuscleMap())

        val viewModel = TrainingAnalyticsViewModel(analyticsRepository)
        advanceUntilIdle()

        viewModel.setContributionFilter(ContributionFilter.PRIMARY_ONLY)
        assertEquals(ContributionFilter.PRIMARY_ONLY, viewModel.uiState.value.contributionFilter)

        viewModel.setContributionFilter(ContributionFilter.SECONDARY_ONLY)
        assertEquals(ContributionFilter.SECONDARY_ONLY, viewModel.uiState.value.contributionFilter)

        viewModel.setMuscleViewMode(AnatomyViewMode.BACK)
        assertEquals(AnatomyViewMode.BACK, viewModel.uiState.value.muscleViewMode)

        viewModel.selectMuscle(CanonicalMuscleId.LATISSIMUS_DORSI)
        assertEquals(CanonicalMuscleId.LATISSIMUS_DORSI, viewModel.uiState.value.selectedMuscle)

        viewModel.selectMuscle(null)
        assertNull(viewModel.uiState.value.selectedMuscle)
    }
}

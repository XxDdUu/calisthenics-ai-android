package com.calisthenics.ai.ui.onboarding

import com.calisthenics.ai.R
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.data.local.FitnessGoalsSessionStore
import com.calisthenics.ai.data.network.ConnectivityMonitor
import com.calisthenics.ai.domain.model.AiWorkoutMetadata
import com.calisthenics.ai.domain.model.AiWorkoutPlanPreview
import com.calisthenics.ai.domain.model.AiWorkoutSessionPreview
import com.calisthenics.ai.domain.model.ClientProfile
import com.calisthenics.ai.domain.model.FitnessGoal
import com.calisthenics.ai.domain.model.TodayWorkoutResolution
import com.calisthenics.ai.domain.model.TrainingStyle
import com.calisthenics.ai.domain.model.UserWorkoutPlan
import com.calisthenics.ai.domain.model.WorkoutDayOfWeek
import com.calisthenics.ai.domain.model.WorkoutPlanAssignment
import com.calisthenics.ai.domain.model.WorkoutPlanAssignmentStatus
import com.calisthenics.ai.domain.model.WorkoutSource
import com.calisthenics.ai.domain.model.WorkoutSplitType
import com.calisthenics.ai.domain.repository.AuthRepository
import com.calisthenics.ai.domain.repository.ProfileRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import com.calisthenics.ai.domain.usecase.CommitAiWorkoutPlanUseCase
import com.calisthenics.ai.domain.usecase.GenerateAiWorkoutPlanUseCase
import com.calisthenics.ai.domain.usecase.GetWorkoutPlansUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class FitnessGoalsOnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val authRepository: AuthRepository = mockk(relaxed = true)
    private val profileRepository: ProfileRepository = mockk()
    private val generateAiWorkoutPlanUseCase: GenerateAiWorkoutPlanUseCase = mockk()
    private val commitAiWorkoutPlanUseCase: CommitAiWorkoutPlanUseCase = mockk()
    private val getWorkoutPlansUseCase: GetWorkoutPlansUseCase = mockk()
    private val workoutPlanRepository: WorkoutPlanRepository = mockk()
    private val connectivityMonitor: ConnectivityMonitor = mockk()
    private lateinit var fitnessGoalsSessionStore: FitnessGoalsSessionStore
    private lateinit var accountSessionManager: AccountSessionManager
    private lateinit var viewModel: FitnessGoalsOnboardingViewModel

    private val blankClientProfile = ClientProfile(
        id = 10L,
        fullName = "New Athlete",
        experienceLevel = "BEGINNER",
        trainingExperience = "30 days consistent bodyweight training",
        primaryGoals = null,
        trainingInterests = "Pull-up bar, resistance bands",
        preferredFrequency = "3-4 days/week"
    )

    private val samplePreview = AiWorkoutPlanPreview(
        planName = "Personalized Lower & Mobility Program",
        description = "Balanced lower-body & flexibility plan",
        durationWeeks = 4,
        startDate = "2026-11-24",
        splitType = WorkoutSplitType.CUSTOM,
        sessions = listOf(
            AiWorkoutSessionPreview(
                dayOfWeek = WorkoutDayOfWeek.MONDAY,
                title = "Lower Body & Glutes",
                isRestDay = false,
                exercises = emptyList()
            )
        ),
        metadata = AiWorkoutMetadata(
            modelUsed = "gemini-flash-lite-latest",
            inputTokens = 900,
            outputTokens = 450,
            latencyMs = 700L,
            hasConflicts = false,
            existingActivePlanName = null
        )
    )

    private val committedPlan = UserWorkoutPlan(
        id = 404L,
        name = "Personalized Lower & Mobility Program",
        splitType = WorkoutSplitType.CUSTOM,
        isActive = true
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fitnessGoalsSessionStore = FitnessGoalsSessionStore()
        accountSessionManager = AccountSessionManager().apply {
            updateTestSession(activeUserId = 10L, role = "ROLE_USER")
        }

        every { connectivityMonitor.isConnected() } returns true
        every { authRepository.getUserId() } returns 10L
        every { authRepository.isFitnessGoalsOnboardingCompleted(any()) } returns false
        every { authRepository.getCachedFitnessGoals(any()) } returns emptyList()
        every { authRepository.getCachedTrainingStyle(any()) } returns null
        every { authRepository.saveCachedFitnessGoals(any(), any()) } just runs
        every { authRepository.saveCachedTrainingStyle(any(), any()) } just runs
        every { authRepository.setFitnessGoalsOnboardingCompleted(any(), any()) } just runs

        coEvery { profileRepository.getMyClientProfile() } returns Result.success(blankClientProfile)
        coEvery { profileRepository.updateMyClientProfile(any()) } returns Result.success(
            blankClientProfile.copy(primaryGoals = "Develop glutes & lower body, Improve flexibility & mobility")
        )
        coEvery { getWorkoutPlansUseCase.getMyAssignments() } returns Result.success(emptyList())
        coEvery { getWorkoutPlansUseCase.getLatestActivePlan(any()) } returns Result.success(null)
        coEvery { workoutPlanRepository.resolveTodayWorkout(any(), any()) } returns Result.success(
            TodayWorkoutResolution(
                workoutDate = "2026-11-24",
                activeCoach = false,
                source = WorkoutSource.NONE,
                selectionRequired = false,
                selectedPlanId = null,
                candidates = emptyList()
            )
        )

        viewModel = FitnessGoalsOnboardingViewModel(
            authRepository = authRepository,
            profileRepository = profileRepository,
            generateAiWorkoutPlanUseCase = generateAiWorkoutPlanUseCase,
            commitAiWorkoutPlanUseCase = commitAiWorkoutPlanUseCase,
            getWorkoutPlansUseCase = getWorkoutPlansUseCase,
            workoutPlanRepository = workoutPlanRepository,
            connectivityMonitor = connectivityMonitor,
            fitnessGoalsSessionStore = fitnessGoalsSessionStore,
            accountSessionManager = accountSessionManager
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has no preselected goals or training style and continue disabled`() {
        val state = viewModel.uiState.value
        assertTrue(state.selectedGoals.isEmpty())
        assertNull(state.selectedTrainingStyle)
        assertEquals(FitnessGoalsOnboardingPhase.SELECTION, state.phase)
        assertFalse(state.canContinue)
    }

    @Test
    fun `toggleGoal and continueFromGoals transition cleanly to training style with no preselection`() {
        viewModel.continueFromGoals()
        assertEquals(FitnessGoalsOnboardingPhase.SELECTION, viewModel.uiState.value.phase)

        viewModel.toggleGoal(FitnessGoal.BUILD_MUSCLE_STRENGTH)
        viewModel.toggleGoal(FitnessGoal.LEARN_CALISTHENICS_SKILLS)
        assertTrue(viewModel.uiState.value.canContinue)

        viewModel.continueFromGoals()

        val styleState = viewModel.uiState.value
        assertEquals(FitnessGoalsOnboardingPhase.TRAINING_STYLE, styleState.phase)
        assertNull(styleState.selectedTrainingStyle)
        assertFalse(styleState.canContinueTrainingStyle)

        // Single selection enforces one training style at a time
        viewModel.selectTrainingStyle(TrainingStyle.CALISTHENICS)
        assertEquals(TrainingStyle.CALISTHENICS, viewModel.uiState.value.selectedTrainingStyle)
        assertTrue(viewModel.uiState.value.canContinueTrainingStyle)

        viewModel.selectTrainingStyle(TrainingStyle.GYM)
        assertEquals(TrainingStyle.GYM, viewModel.uiState.value.selectedTrainingStyle)

        // Going back to goals preserves selected goals
        viewModel.backToGoalsSelection()
        assertEquals(FitnessGoalsOnboardingPhase.SELECTION, viewModel.uiState.value.phase)
        assertEquals(
            listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH, FitnessGoal.LEARN_CALISTHENICS_SKILLS),
            viewModel.uiState.value.selectedGoals
        )
    }

    @Test
    fun `resolveInitialRoute sends new user with blank goals to onboarding`() = runTest {
        val destination = viewModel.resolveInitialRoute(role = "ROLE_USER", isOnline = true)

        assertEquals(
            FitnessGoalsOnboardingViewModel.OnboardingStartDestination.FITNESS_GOALS_ONBOARDING,
            destination
        )
    }

    @Test
    fun `resolveInitialRoute never restarts onboarding for completed or existing profile users`() = runTest {
        every { authRepository.isFitnessGoalsOnboardingCompleted(10L) } returns true
        assertEquals(
            FitnessGoalsOnboardingViewModel.OnboardingStartDestination.HOME,
            viewModel.resolveInitialRoute(role = "ROLE_USER", isOnline = true)
        )
        coVerify(exactly = 0) { profileRepository.getMyClientProfile() }

        every { authRepository.isFitnessGoalsOnboardingCompleted(10L) } returns false
        coEvery { profileRepository.getMyClientProfile() } returns Result.success(
            blankClientProfile.copy(
                primaryGoals = "BUILD_MUSCLE_STRENGTH",
                trainingStyle = TrainingStyle.HYBRID
            )
        )

        val secondDeviceDestination = viewModel.resolveInitialRoute(role = "ROLE_USER", isOnline = true)
        assertEquals(
            FitnessGoalsOnboardingViewModel.OnboardingStartDestination.HOME,
            secondDeviceDestination
        )
        verify { authRepository.saveCachedFitnessGoals(listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH), 10L) }
        verify { authRepository.saveCachedTrainingStyle(TrainingStyle.HYBRID, 10L) }
        verify { authRepository.setFitnessGoalsOnboardingCompleted(true, 10L) }
    }

    @Test
    fun `resolveInitialRoute exempts admins and does not block offline users`() = runTest {
        assertEquals(
            FitnessGoalsOnboardingViewModel.OnboardingStartDestination.ADMIN_DASHBOARD,
            viewModel.resolveInitialRoute(role = "ROLE_ADMIN", isOnline = true)
        )
        assertEquals(
            FitnessGoalsOnboardingViewModel.OnboardingStartDestination.HOME,
            viewModel.resolveInitialRoute(role = "ROLE_USER", isOnline = false)
        )
    }

    @Test
    fun `skipOnboarding on goals step marks completed without calling AI or saving fabricated goals`() = runTest {
        val eventDeferred = async { viewModel.navEvents.first() }
        advanceUntilIdle()

        viewModel.skipOnboarding()
        advanceUntilIdle()

        assertEquals(FitnessGoalsNavEvent.NavigateToHome, eventDeferred.await())
        verify { authRepository.setFitnessGoalsOnboardingCompleted(true, 10L) }
        coVerify(exactly = 0) { profileRepository.updateMyClientProfile(any()) }
        coVerify(exactly = 0) { generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `submitTrainingStyleAndGeneratePlan persists goals and style passes both structured fields commits and navigates`() = runTest {
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(samplePreview)
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any())
        } returns Result.success(committedPlan)

        val navEventDeferred = async { viewModel.navEvents.first() }

        viewModel.toggleGoal(FitnessGoal.BUILD_MUSCLE_STRENGTH)
        viewModel.toggleGoal(FitnessGoal.DEVELOP_GLUTES_LOWER_BODY)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.GYM)
        viewModel.submitTrainingStyleAndGeneratePlan()
        advanceUntilIdle()

        val navEvent = navEventDeferred.await() as FitnessGoalsNavEvent.NavigateToPlanDetails
        assertEquals(404L, navEvent.planId)

        coVerify(exactly = 1) {
            profileRepository.updateMyClientProfile(
                match { req ->
                    req.primaryGoals == "Build muscle & strength, Develop glutes & lower body" &&
                        req.trainingStyle == "GYM" &&
                        req.trainingInterests == "Pull-up bar, resistance bands, Training style: Gym" &&
                        req.experienceLevel == "BEGINNER" &&
                        req.preferredFrequency == "3-4 days/week"
                }
            )
        }
        coVerify(exactly = 1) {
            generateAiWorkoutPlanUseCase(
                prompt = match { prompt ->
                    prompt.contains("\"BUILD_MUSCLE_STRENGTH\"") &&
                        prompt.contains("\"DEVELOP_GLUTES_LOWER_BODY\"") &&
                        prompt.contains("\"trainingStyle\": \"GYM\"") &&
                        prompt.contains("Gym") &&
                        prompt.contains("Pull-up bar, resistance bands") &&
                        prompt.contains("BEGINNER")
                },
                clientId = null,
                fitnessLevel = "BEGINNER",
                preferredSplit = "CUSTOM",
                startDate = any(),
                durationWeeks = 4,
                fitnessGoals = listOf("BUILD_MUSCLE_STRENGTH", "DEVELOP_GLUTES_LOWER_BODY"),
                trainingStyle = "GYM"
            )
        }
        coVerify(exactly = 1) {
            commitAiWorkoutPlanUseCase(
                plan = samplePreview,
                idempotencyKey = any(),
                startDate = any(),
                replaceExisting = true,
                clientId = null,
                expectedActivePlanId = 0L
            )
        }
        verify { authRepository.saveCachedFitnessGoals(listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH, FitnessGoal.DEVELOP_GLUTES_LOWER_BODY), 10L) }
        verify { authRepository.saveCachedTrainingStyle(TrainingStyle.GYM, 10L) }
        verify { authRepository.setFitnessGoalsOnboardingCompleted(true, 10L) }
    }

    @Test
    fun `skipTrainingStyleAndGeneratePlan does not fabricate style lets planner infer and generates plan from goals`() = runTest {
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(samplePreview)
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any())
        } returns Result.success(committedPlan)

        val navEventDeferred = async { viewModel.navEvents.first() }

        viewModel.toggleGoal(FitnessGoal.IMPROVE_FLEXIBILITY)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.CALISTHENICS)
        viewModel.skipTrainingStyleAndGeneratePlan()
        advanceUntilIdle()

        val navEvent = navEventDeferred.await() as FitnessGoalsNavEvent.NavigateToPlanDetails
        assertEquals(404L, navEvent.planId)

        coVerify(exactly = 1) {
            profileRepository.updateMyClientProfile(
                match { req ->
                    req.primaryGoals == "Improve flexibility & mobility" &&
                        req.trainingStyle == null &&
                        req.trainingInterests == "Pull-up bar, resistance bands"
                }
            )
        }
        coVerify(exactly = 1) {
            generateAiWorkoutPlanUseCase(
                prompt = match { prompt ->
                    prompt.contains("\"IMPROVE_FLEXIBILITY\"") &&
                        !prompt.contains("\"trainingStyle\"") &&
                        prompt.contains("Not specified; infer a suitable approach")
                },
                clientId = null,
                fitnessLevel = "BEGINNER",
                preferredSplit = "CUSTOM",
                startDate = any(),
                durationWeeks = 4,
                fitnessGoals = listOf("IMPROVE_FLEXIBILITY"),
                trainingStyle = null
            )
        }
        verify { authRepository.saveCachedTrainingStyle(null, 10L) }
        verify { authRepository.setFitnessGoalsOnboardingCompleted(true, 10L) }
    }

    @Test
    fun `submitTrainingStyleAndGeneratePlan ignores duplicate taps while generation is in flight`() = runTest {
        val gate = CompletableDeferred<Result<AiWorkoutPlanPreview>>()
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } coAnswers { gate.await() }
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any())
        } returns Result.success(committedPlan)

        viewModel.toggleGoal(FitnessGoal.BUILD_MUSCLE_STRENGTH)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.HYBRID)
        viewModel.submitTrainingStyleAndGeneratePlan()
        viewModel.submitTrainingStyleAndGeneratePlan()
        advanceUntilIdle()

        assertEquals(FitnessGoalsOnboardingPhase.GENERATING, viewModel.uiState.value.phase)

        gate.complete(Result.success(samplePreview))
        advanceUntilIdle()

        coVerify(exactly = 1) { generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 1) { commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `failure preserves goals and trainingStyle does not mark completed and retry reuses generated preview`() = runTest {
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(samplePreview)
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any())
        } returnsMany listOf(
            Result.failure(RuntimeException("Temporary backend timeout")),
            Result.success(committedPlan)
        )

        viewModel.toggleGoal(FitnessGoal.LOSE_FAT_CONDITIONING)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.HYBRID)
        viewModel.submitTrainingStyleAndGeneratePlan()
        advanceUntilIdle()

        val errorState = viewModel.uiState.value
        assertEquals(FitnessGoalsOnboardingPhase.ERROR, errorState.phase)
        assertEquals(listOf(FitnessGoal.LOSE_FAT_CONDITIONING), errorState.selectedGoals)
        assertEquals(TrainingStyle.HYBRID, errorState.selectedTrainingStyle)
        verify(exactly = 0) { authRepository.setFitnessGoalsOnboardingCompleted(true, any()) }

        val navDeferred = async { viewModel.navEvents.first() }
        viewModel.retryGeneration()
        advanceUntilIdle()

        val navEvent = navDeferred.await() as FitnessGoalsNavEvent.NavigateToPlanDetails
        assertEquals(404L, navEvent.planId)
        coVerify(exactly = 1) { generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 2) { commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any()) }
        verify(exactly = 1) { authRepository.setFitnessGoalsOnboardingCompleted(true, 10L) }
    }

    @Test
    fun `offline submit shows offline error preserves goals and training style and retry succeeds once back online`() = runTest {
        every { connectivityMonitor.isConnected() } returns false

        viewModel.toggleGoal(FitnessGoal.IMPROVE_GENERAL_FITNESS)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.CALISTHENICS)
        viewModel.submitTrainingStyleAndGeneratePlan()

        val offlineState = viewModel.uiState.value
        assertEquals(FitnessGoalsOnboardingPhase.ERROR, offlineState.phase)
        assertEquals(R.string.fitness_goals_offline_error, offlineState.errorResId)
        assertEquals(listOf(FitnessGoal.IMPROVE_GENERAL_FITNESS), offlineState.selectedGoals)
        assertEquals(TrainingStyle.CALISTHENICS, offlineState.selectedTrainingStyle)
        coVerify(exactly = 0) { generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any()) }

        every { connectivityMonitor.isConnected() } returns true
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(samplePreview)
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any())
        } returns Result.success(committedPlan)

        val navDeferred = async { viewModel.navEvents.first() }
        viewModel.retryGeneration()
        advanceUntilIdle()

        assertEquals(404L, (navDeferred.await() as FitnessGoalsNavEvent.NavigateToPlanDetails).planId)
    }

    @Test
    fun `existing coach assigned plan is protected by committing with replaceExisting false`() = runTest {
        val coachAssignment = WorkoutPlanAssignment(
            id = 88L,
            coachName = "Coach Alex",
            startDate = "2026-11-20",
            createdAt = null,
            workoutPlan = UserWorkoutPlan(
                id = 777L,
                name = "Coach Alex Handstand Program",
                splitType = WorkoutSplitType.CUSTOM,
                isActive = true
            ),
            status = WorkoutPlanAssignmentStatus.ACTIVE
        )
        coEvery { getWorkoutPlansUseCase.getMyAssignments() } returns Result.success(listOf(coachAssignment))
        coEvery { workoutPlanRepository.resolveTodayWorkout(any(), any()) } returns Result.success(
            TodayWorkoutResolution(
                workoutDate = "2026-11-24",
                activeCoach = true,
                source = WorkoutSource.COACH,
                selectionRequired = false,
                selectedPlanId = 777L,
                candidates = emptyList()
            )
        )
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(samplePreview)
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any())
        } returns Result.success(committedPlan.copy(isActive = false))

        viewModel.toggleGoal(FitnessGoal.IMPROVE_FLEXIBILITY)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.CALISTHENICS)
        viewModel.submitTrainingStyleAndGeneratePlan()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            commitAiWorkoutPlanUseCase(
                plan = samplePreview,
                idempotencyKey = any(),
                startDate = any(),
                replaceExisting = false,
                clientId = null,
                expectedActivePlanId = null
            )
        }
    }

    @Test
    fun `concurrent active plan 409 conflict falls back to non-overwriting commit`() = runTest {
        coEvery {
            generateAiWorkoutPlanUseCase(any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(samplePreview)

        val conflict409 = HttpException(
            Response.error<Any>(
                409,
                """{"status":409,"error":"Conflict"}""".toResponseBody("application/json".toMediaTypeOrNull())
            )
        )
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), true, null, 0L)
        } returns Result.failure(conflict409)
        coEvery {
            commitAiWorkoutPlanUseCase(any(), any(), any(), false, null, null)
        } returns Result.success(committedPlan.copy(isActive = false))

        val navDeferred = async { viewModel.navEvents.first() }
        viewModel.toggleGoal(FitnessGoal.BUILD_MUSCLE_STRENGTH)
        viewModel.continueFromGoals()
        viewModel.selectTrainingStyle(TrainingStyle.GYM)
        viewModel.submitTrainingStyleAndGeneratePlan()
        advanceUntilIdle()

        assertEquals(404L, (navDeferred.await() as FitnessGoalsNavEvent.NavigateToPlanDetails).planId)
        coVerify(exactly = 1) {
            commitAiWorkoutPlanUseCase(any(), any(), any(), false, null, null)
        }
    }
}

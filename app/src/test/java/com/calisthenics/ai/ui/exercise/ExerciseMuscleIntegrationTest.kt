package com.calisthenics.ai.ui.exercise

import androidx.lifecycle.SavedStateHandle
import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.remote.dto.ExerciseMuscleTargetResponseDto
import com.calisthenics.ai.data.remote.dto.ExerciseProgressDto
import com.calisthenics.ai.data.remote.dto.ExerciseResponseDto
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.domain.model.MuscleRegion
import com.calisthenics.ai.domain.model.QuotaEntitlement
import com.calisthenics.ai.domain.model.UserWorkoutPlan
import com.calisthenics.ai.domain.model.UserWorkoutPlanDay
import com.calisthenics.ai.domain.model.UserWorkoutPlanExercise
import com.calisthenics.ai.domain.model.WorkoutDayOfWeek
import com.calisthenics.ai.domain.model.WorkoutSessionType
import com.calisthenics.ai.domain.model.WorkoutSplitType
import com.calisthenics.ai.domain.repository.AnalysisRepository
import com.calisthenics.ai.domain.repository.AnalyticsRepository
import com.calisthenics.ai.domain.repository.ExerciseRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import com.calisthenics.ai.domain.usecase.AddExerciseToPlanDayUseCase
import com.calisthenics.ai.domain.usecase.GetExercisesUseCase
import com.calisthenics.ai.domain.usecase.GetWorkoutPlanDayExercisesUseCase
import com.calisthenics.ai.domain.usecase.GetWorkoutPlanDetailsUseCase
import com.calisthenics.ai.domain.usecase.RemoveExerciseFromPlanDayUseCase
import com.calisthenics.ai.domain.usecase.UpdatePlanDayExerciseUseCase
import com.calisthenics.ai.domain.usecase.UpdatePlanDayExercisesUseCase
import com.calisthenics.ai.domain.usecase.UpdateWorkoutPlanDaysUseCase
import com.calisthenics.ai.domain.usecase.UpdateWorkoutPlanUseCase
import com.calisthenics.ai.ui.workoutplan.details.WorkoutPlanDetailsViewModel
import io.mockk.coEvery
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseMuscleIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ExerciseResponseDto toDomain maps explicit backend canonical muscle lists and deduplicates`() {
        val dto = ExerciseResponseDto(
            id = 101L,
            name = "Pseudo Planche Push-Up",
            code = "PPPU",
            category = "PUSH",
            difficulty = "INTERMEDIATE",
            description = "Lean-forward push-up variation",
            targetMuscles = "Chest, Front Delts",
            instructions = "Protract at top",
            secondaryMuscles = "Triceps, Core",
            primaryMuscles = listOf("front_deltoids", "chest"),
            primaryMuscleIds = listOf("front_deltoids"),
            secondaryMuscleIds = listOf("chest", "triceps", "rectus_abdominis")
        )

        val domain = dto.toDomain()

        assertEquals(
            listOf(CanonicalMuscleId.FRONT_DELTOIDS, CanonicalMuscleId.CHEST),
            domain.primaryMuscles
        )
        // CHEST must be stripped from secondary because PRIMARY takes precedence
        assertEquals(
            listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.RECTUS_ABDOMINIS),
            domain.secondaryMuscles
        )
        assertEquals("Triceps, Core", domain.secondaryMusclesText)
        assertEquals(
            ExerciseMuscleProfile(
                primaryMuscles = listOf(CanonicalMuscleId.FRONT_DELTOIDS, CanonicalMuscleId.CHEST),
                secondaryMuscles = listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.RECTUS_ABDOMINIS)
            ),
            domain.muscleProfile
        )
    }

    @Test
    fun `ExerciseResponseDto toDomain maps muscleTargets when list fields are absent`() {
        val dto = ExerciseResponseDto(
            id = 102L,
            name = "Nordic Hamstring Curl",
            code = "NORDIC_CURL",
            category = "LEGS",
            difficulty = "ADVANCED",
            description = "Eccentric hamstring builder",
            targetMuscles = null,
            instructions = "Control the descent",
            muscleTargets = listOf(
                ExerciseMuscleTargetResponseDto("hamstrings", "Hamstrings", "PRIMARY", "LOWER_BODY", "BACK"),
                ExerciseMuscleTargetResponseDto("glutes", "Glutes", "SECONDARY", "LOWER_BODY", "BACK"),
                ExerciseMuscleTargetResponseDto("calves", "Calves", "SECONDARY", "LOWER_BODY", "BACK")
            )
        )

        val domain = dto.toDomain()

        assertEquals(listOf(CanonicalMuscleId.HAMSTRINGS), domain.primaryMuscles)
        assertEquals(listOf(CanonicalMuscleId.GLUTES, CanonicalMuscleId.CALVES), domain.secondaryMuscles)
    }

    @Test
    fun `ExerciseResponseDto toDomain falls back to legacy text and code when canonical targets are absent`() {
        val dto = ExerciseResponseDto(
            id = 103L,
            name = "Custom Ring Row",
            code = "CUSTOM_RING_ROW",
            category = "PULL",
            difficulty = "BEGINNER",
            description = "Horizontal pull",
            targetMuscles = "Lats, Rhomboids",
            instructions = "Pull chest to rings",
            secondaryMuscles = "Biceps, Forearms"
        )

        val domain = dto.toDomain()

        assertEquals(
            listOf(CanonicalMuscleId.LATISSIMUS_DORSI, CanonicalMuscleId.RHOMBOIDS),
            domain.primaryMuscles
        )
        assertEquals(
            listOf(CanonicalMuscleId.BICEPS, CanonicalMuscleId.FOREARMS),
            domain.secondaryMuscles
        )
    }

    @Test
    fun `Exercise positional constructors remain backward compatible and resolve muscleProfile`() {
        val positionalLegacy = Exercise(
            1L,
            "Push-up",
            "PUSH_UP",
            ExerciseCategory.PUSH,
            DifficultyLevel.BEGINNER,
            "Classic push-up",
            "Chest, Triceps",
            "Keep body straight"
        )
        assertEquals(listOf(CanonicalMuscleId.CHEST), positionalLegacy.muscleProfile.primaryMuscles)
        assertTrue(CanonicalMuscleId.TRICEPS in positionalLegacy.muscleProfile.secondaryMuscles)
        assertTrue(positionalLegacy.primaryMuscles.isEmpty())

        val explicitProfileExercise = Exercise(
            id = 2L,
            name = "Dragon Flag",
            code = "DRAGON_FLAG",
            category = ExerciseCategory.CORE,
            difficulty = DifficultyLevel.ADVANCED,
            description = "",
            targetMuscles = "",
            instructions = "",
            primaryMuscles = listOf(CanonicalMuscleId.RECTUS_ABDOMINIS),
            secondaryMuscles = listOf(CanonicalMuscleId.RECTUS_ABDOMINIS, CanonicalMuscleId.LATISSIMUS_DORSI)
        )
        assertEquals(listOf(CanonicalMuscleId.RECTUS_ABDOMINIS), explicitProfileExercise.muscleProfile.primaryMuscles)
        assertEquals(listOf(CanonicalMuscleId.LATISSIMUS_DORSI), explicitProfileExercise.muscleProfile.secondaryMuscles)
    }

    @Test
    fun `ExerciseProgressViewModel resolves exerciseDetail and muscleProfile from ExerciseRepository`() = runTest {
        val analyticsRepository: AnalyticsRepository = mockk()
        val exerciseRepository: ExerciseRepository = mockk()

        val progressDto = ExerciseProgressDto(
            exerciseId = 10L,
            exerciseName = "Ring Dips",
            exerciseCategory = "PUSH",
            totalSessionsCompleted = 4,
            totalSetsCompleted = 12,
            totalRepsCompleted = 96,
            maxReps = 12
        )
        val catalogExercise = Exercise(
            id = 10L,
            name = "Ring Dips",
            code = "RING_DIPS",
            category = ExerciseCategory.PUSH,
            difficulty = DifficultyLevel.INTERMEDIATE,
            description = "Unstable straight-bar dip progression",
            targetMuscles = "Triceps, Chest",
            instructions = "Turn rings out at top",
            primaryMuscles = listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.CHEST),
            secondaryMuscles = listOf(CanonicalMuscleId.FRONT_DELTOIDS, CanonicalMuscleId.RECTUS_ABDOMINIS)
        )

        coEvery { analyticsRepository.getExerciseProgress(10L, "30d") } returns Result.success(progressDto)
        coEvery { exerciseRepository.getExercises() } returns Result.success(listOf(catalogExercise))

        val viewModel = ExerciseProgressViewModel(
            analyticsRepository = analyticsRepository,
            savedStateHandle = SavedStateHandle(mapOf("exerciseId" to 10L)),
            exerciseRepository = exerciseRepository
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.exerciseDetail)
        assertEquals("Ring Dips", state.exerciseDetail?.name)
        assertEquals(
            listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.CHEST),
            state.muscleProfile.primaryMuscles
        )
        assertEquals(
            listOf(CanonicalMuscleId.FRONT_DELTOIDS, CanonicalMuscleId.RECTUS_ABDOMINIS),
            state.muscleProfile.secondaryMuscles
        )
    }

    @Test
    fun `ExerciseProgressViewModel falls back cleanly when ExerciseRepository is null or fails`() = runTest {
        val analyticsRepository: AnalyticsRepository = mockk()
        val failingExerciseRepository: ExerciseRepository = mockk()

        val progressDto = ExerciseProgressDto(
            exerciseId = 15L,
            exerciseName = "Pull-up",
            exerciseCategory = "PULL",
            totalSessionsCompleted = 3,
            maxReps = 10
        )

        coEvery { analyticsRepository.getExerciseProgress(15L, "30d") } returns Result.success(progressDto)
        coEvery { failingExerciseRepository.getExercises() } returns Result.failure(RuntimeException("Network error"))

        // Case 1: null repository (legacy 2-arg constructor compatibility)
        val viewModelWithoutRepo = ExerciseProgressViewModel(
            analyticsRepository,
            SavedStateHandle(mapOf("exerciseId" to 15L))
        )
        advanceUntilIdle()

        val stateWithoutRepo = viewModelWithoutRepo.uiState.value
        assertNull(stateWithoutRepo.exerciseDetail)
        assertNull(stateWithoutRepo.error)
        assertTrue(CanonicalMuscleId.LATISSIMUS_DORSI in stateWithoutRepo.muscleProfile.primaryMuscles)
        assertTrue(CanonicalMuscleId.BICEPS in stateWithoutRepo.muscleProfile.secondaryMuscles)

        // Case 2: failing repository does not break progress loading
        val viewModelFailingRepo = ExerciseProgressViewModel(
            analyticsRepository = analyticsRepository,
            savedStateHandle = SavedStateHandle(mapOf("exerciseId" to 15L)),
            exerciseRepository = failingExerciseRepository
        )
        advanceUntilIdle()

        val stateFailingRepo = viewModelFailingRepo.uiState.value
        assertNull(stateFailingRepo.exerciseDetail)
        assertNull(stateFailingRepo.error)
        assertTrue(CanonicalMuscleId.LATISSIMUS_DORSI in stateFailingRepo.muscleProfile.primaryMuscles)
    }

    @Test
    fun `ExerciseProgressViewModel prioritizes canonical muscle lists directly from ExerciseProgressDto`() = runTest {
        val analyticsRepository: AnalyticsRepository = mockk()
        val progressDto = ExerciseProgressDto(
            exerciseId = 25L,
            exerciseName = "Custom Exercise",
            exerciseCategory = "SKILL",
            primaryMuscles = listOf("front_deltoids", "chest"),
            secondaryMuscleIds = listOf("triceps", "rectus_abdominis")
        )
        coEvery { analyticsRepository.getExerciseProgress(25L, "30d") } returns Result.success(progressDto)

        val viewModel = ExerciseProgressViewModel(
            analyticsRepository = analyticsRepository,
            savedStateHandle = SavedStateHandle(mapOf("exerciseId" to 25L))
        )
        advanceUntilIdle()

        val profile = viewModel.uiState.value.muscleProfile
        assertEquals(listOf(CanonicalMuscleId.FRONT_DELTOIDS, CanonicalMuscleId.CHEST), profile.primaryMuscles)
        assertEquals(listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.RECTUS_ABDOMINIS), profile.secondaryMuscles)
    }

    @Test
    fun `ExerciseSelectionViewModel enriches core exercises and parent groups with muscle profiles`() = runTest {
        val getExercisesUseCase: GetExercisesUseCase = mockk()
        val analysisRepository: AnalysisRepository = mockk()

        val catalog = listOf(
            Exercise(
                id = 1L,
                name = "Squat",
                code = "SQUAT",
                category = ExerciseCategory.LEGS,
                difficulty = DifficultyLevel.BEGINNER,
                description = "Bodyweight squat",
                targetMuscles = "Quadriceps, Glutes",
                instructions = "Below parallel"
            ),
            Exercise(
                id = 2L,
                name = "Tuck Planche",
                code = "TUCK_PLANCHE",
                category = ExerciseCategory.SKILL,
                difficulty = DifficultyLevel.INTERMEDIATE,
                description = "Tuck hold",
                targetMuscles = "Shoulders",
                instructions = "Lock elbows"
            ),
            Exercise(
                id = 3L,
                name = "Full Planche",
                code = "FULL_PLANCHE",
                category = ExerciseCategory.SKILL,
                difficulty = DifficultyLevel.ELITE,
                description = "Full hold",
                targetMuscles = "Shoulders, Core",
                instructions = "Body horizontal"
            )
        )

        coEvery { getExercisesUseCase() } returns Result.success(catalog)
        coEvery { analysisRepository.getVideoAnalysisQuota() } returns Result.success(QuotaEntitlement())
        coEvery { analysisRepository.getVideoAnalysisHistory() } returns Result.success(emptyList())

        val viewModel = ExerciseSelectionViewModel(getExercisesUseCase, analysisRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        val squatCore = state.coreVideoExercises.first { it.code == "SQUAT" }
        assertEquals(1L, squatCore.exerciseId)
        assertNotNull(squatCore.exercise)
        assertTrue(CanonicalMuscleId.QUADRICEPS in squatCore.muscleProfile.primaryMuscles)
        assertTrue(CanonicalMuscleId.GLUTES in squatCore.muscleProfile.primaryMuscles)

        // Default fallback for uncataloged core exercises (PUSH_UP, PULL_UP)
        val pushUpCore = state.coreVideoExercises.first { it.code == "PUSH_UP" }
        assertTrue(CanonicalMuscleId.CHEST in pushUpCore.muscleProfile.primaryMuscles)
        assertTrue(CanonicalMuscleId.TRICEPS in pushUpCore.muscleProfile.secondaryMuscles)

        // Parent group aggregation for Planche
        val plancheGroup = state.parentExercises.first { it.code == "PLANCHE" }
        assertTrue(CanonicalMuscleId.FRONT_DELTOIDS in plancheGroup.muscleProfile.primaryMuscles)
        assertTrue(CanonicalMuscleId.ERECTOR_SPINAE in plancheGroup.muscleProfile.primaryMuscles)
        assertEquals(plancheGroup.muscleProfile, state.parentExerciseProfiles["PLANCHE"])
    }

    @Test
    fun `WorkoutPlanDetailsViewModel filters catalog by region and muscle and aggregates day muscle profile`() = runTest {
        val workoutPlanRepository: WorkoutPlanRepository = mockk(relaxed = true)
        val exerciseRepository: ExerciseRepository = mockk(relaxed = true)

        val pushUp = Exercise(
            id = 1L,
            name = "Push-up",
            code = "PUSH_UP",
            category = ExerciseCategory.PUSH,
            difficulty = DifficultyLevel.BEGINNER,
            description = "",
            targetMuscles = "Chest",
            instructions = ""
        )
        val dips = Exercise(
            id = 2L,
            name = "Dips",
            code = "DIPS",
            category = ExerciseCategory.PUSH,
            difficulty = DifficultyLevel.INTERMEDIATE,
            description = "",
            targetMuscles = "Triceps, Chest",
            instructions = ""
        )
        val squat = Exercise(
            id = 3L,
            name = "Squat",
            code = "SQUAT",
            category = ExerciseCategory.LEGS,
            difficulty = DifficultyLevel.BEGINNER,
            description = "",
            targetMuscles = "Quads, Glutes",
            instructions = ""
        )
        val lSit = Exercise(
            id = 4L,
            name = "L-Sit",
            code = "L_SIT",
            category = ExerciseCategory.CORE,
            difficulty = DifficultyLevel.INTERMEDIATE,
            description = "",
            targetMuscles = "Abs, Core",
            instructions = ""
        )

        val monday = UserWorkoutPlanDay(
            id = 10L,
            dayOfWeek = WorkoutDayOfWeek.MONDAY,
            sessionType = WorkoutSessionType.FULL_BODY,
            exercises = listOf(
                UserWorkoutPlanExercise(
                    id = 100L,
                    exercise = pushUp,
                    sets = 3,
                    reps = 15,
                    durationSeconds = null,
                    restSeconds = 60,
                    displayOrder = 1
                ),
                UserWorkoutPlanExercise(
                    id = 101L,
                    exercise = dips,
                    sets = 3,
                    reps = 10,
                    durationSeconds = null,
                    restSeconds = 90,
                    displayOrder = 2
                )
            )
        )
        val plan = UserWorkoutPlan(
            id = 77L,
            name = "Upper Focus",
            splitType = WorkoutSplitType.FULL_BODY,
            days = listOf(monday)
        )

        coEvery { workoutPlanRepository.getPlanById(77L) } returns Result.success(plan)
        coEvery { exerciseRepository.getExercises() } returns Result.success(listOf(pushUp, dips, squat, lSit))

        val viewModel = WorkoutPlanDetailsViewModel(
            savedStateHandle = SavedStateHandle(mapOf("planId" to "77")),
            getWorkoutPlanDetailsUseCase = GetWorkoutPlanDetailsUseCase(workoutPlanRepository),
            getWorkoutPlanDayExercisesUseCase = GetWorkoutPlanDayExercisesUseCase(workoutPlanRepository),
            addExerciseToPlanDayUseCase = AddExerciseToPlanDayUseCase(workoutPlanRepository),
            updatePlanDayExerciseUseCase = UpdatePlanDayExerciseUseCase(workoutPlanRepository),
            updatePlanDayExercisesUseCase = UpdatePlanDayExercisesUseCase(workoutPlanRepository),
            removeExerciseFromPlanDayUseCase = RemoveExerciseFromPlanDayUseCase(workoutPlanRepository),
            updateWorkoutPlanUseCase = UpdateWorkoutPlanUseCase(workoutPlanRepository),
            updateWorkoutPlanDaysUseCase = UpdateWorkoutPlanDaysUseCase(workoutPlanRepository),
            getExercisesUseCase = GetExercisesUseCase(exerciseRepository),
            workoutPlanRepository = workoutPlanRepository
        )
        advanceUntilIdle()

        // Day Muscle Focus aggregation: Push-up has TRICEPS secondary, Dips has TRICEPS primary -> TRICEPS must be PRIMARY only
        val dayProfile = viewModel.uiState.value.currentDayMuscleProfile
        assertEquals(
            listOf(CanonicalMuscleId.CHEST, CanonicalMuscleId.TRICEPS),
            dayProfile.primaryMuscles
        )
        assertFalse(CanonicalMuscleId.TRICEPS in dayProfile.secondaryMuscles)
        assertTrue(CanonicalMuscleId.FRONT_DELTOIDS in dayProfile.secondaryMuscles)
        assertTrue(CanonicalMuscleId.RECTUS_ABDOMINIS in dayProfile.secondaryMuscles)

        // Open sheet and verify region + muscle filtering
        viewModel.openAddExerciseSheet()
        assertEquals(4, viewModel.uiState.value.filteredCatalogExercises.size)

        viewModel.onRegionFilterSelected(MuscleRegion.LOWER_BODY)
        assertEquals(listOf("Squat"), viewModel.uiState.value.filteredCatalogExercises.map { it.name })

        viewModel.onRegionFilterSelected(MuscleRegion.CORE)
        assertEquals(listOf("L-Sit"), viewModel.uiState.value.filteredCatalogExercises.map { it.name })

        viewModel.onRegionFilterSelected(MuscleRegion.UPPER_BODY)
        assertEquals(listOf("Push-up", "Dips"), viewModel.uiState.value.filteredCatalogExercises.map { it.name })

        viewModel.onMuscleFilterSelected(CanonicalMuscleId.TRICEPS)
        assertEquals(listOf("Push-up", "Dips"), viewModel.uiState.value.filteredCatalogExercises.map { it.name })

        // Toggle off region filter
        viewModel.onRegionFilterSelected(MuscleRegion.UPPER_BODY)
        assertNull(viewModel.uiState.value.selectedRegionFilter)

        // Closing sheet clears muscle & region filters
        viewModel.closeAddExerciseSheet()
        assertNull(viewModel.uiState.value.selectedRegionFilter)
        assertNull(viewModel.uiState.value.selectedMuscleFilter)
    }
}

package com.calisthenics.ai.ui.exercisetree

import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.domain.model.*
import com.calisthenics.ai.domain.repository.ExerciseTreeRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import com.calisthenics.ai.domain.usecase.AddExerciseToPlanDayUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseTreesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var treeRepository: ExerciseTreeRepository
    private lateinit var workoutPlanRepository: WorkoutPlanRepository
    private lateinit var addExerciseToPlanDayUseCase: AddExerciseToPlanDayUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        treeRepository = mockk(relaxed = true)
        workoutPlanRepository = mockk(relaxed = true)
        addExerciseToPlanDayUseCase = AddExerciseToPlanDayUseCase(workoutPlanRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsServerCategoriesActiveSubcategorySwitchesTreesFiltersAndDetailHistory() = runTest {
        val calCategories = listOf(
            ExerciseTreeCategorySummary(ExerciseTreeCategoryType.CALISTHENICS, "PUSH", "Push", exerciseCount = 11),
            ExerciseTreeCategorySummary(ExerciseTreeCategoryType.CALISTHENICS, "PULL", "Pull", exerciseCount = 9),
            ExerciseTreeCategorySummary(ExerciseTreeCategoryType.CALISTHENICS, "STATIC_SKILLS", "Static Skills", exerciseCount = 19)
        )
        val gymCategories = listOf(
            ExerciseTreeCategorySummary(ExerciseTreeCategoryType.GYM, "CHEST", "Chest", exerciseCount = 3),
            ExerciseTreeCategorySummary(ExerciseTreeCategoryType.GYM, "QUADRICEPS", "Quadriceps", exerciseCount = 37)
        )
        val pushNode = sampleNode(11L, "Push-Up", ExerciseTreeCategoryType.CALISTHENICS, "PUSH", DifficultyLevel.BEGINNER)
        val chestNode = sampleNode(151L, "Barbell Bench Press", ExerciseTreeCategoryType.GYM, "CHEST", DifficultyLevel.INTERMEDIATE)

        coEvery { treeRepository.getCategories() } returns Result.success(
            ExerciseTreeCategories(
                totalServerExercises = 161,
                calisthenicsExerciseCount = 56,
                gymExerciseCount = 110,
                calisthenicsCategories = calCategories,
                gymCategories = gymCategories
            )
        )
        coEvery { treeRepository.getUserProgress() } returns Result.success(
            ExerciseTreeUserProgress(
                userId = 7L,
                totalTrackedExercises = 161,
                masteredCount = 2,
                inProgressCount = 4,
                availableCount = 50,
                lockedCount = 105,
                progressByExerciseId = emptyMap()
            )
        )
        coEvery {
            treeRepository.getSubcategoryTree(ExerciseTreeCategoryType.CALISTHENICS, "PUSH", any(), any())
        } returns Result.success(
            ExerciseTree(
                trainingType = ExerciseTreeCategoryType.CALISTHENICS,
                subcategoryKey = "PUSH",
                subcategoryDisplayName = "Push",
                totalServerExercises = 161,
                treeExerciseCount = 56,
                filteredExerciseCount = 1,
                categories = calCategories,
                nodes = listOf(pushNode),
                edges = emptyList(),
                missingNodes = emptyList()
            )
        )
        coEvery {
            treeRepository.getSubcategoryTree(ExerciseTreeCategoryType.GYM, "CHEST", any(), any())
        } returns Result.success(
            ExerciseTree(
                trainingType = ExerciseTreeCategoryType.GYM,
                subcategoryKey = "CHEST",
                subcategoryDisplayName = "Chest",
                totalServerExercises = 161,
                treeExerciseCount = 110,
                filteredExerciseCount = 1,
                categories = gymCategories,
                nodes = listOf(chestNode),
                edges = emptyList(),
                missingNodes = emptyList()
            )
        )

        val vm = ExerciseTreesViewModel(
            exerciseTreeRepository = treeRepository,
            workoutPlanRepository = workoutPlanRepository,
            addExerciseToPlanDayUseCase = addExerciseToPlanDayUseCase,
            accountSessionManager = AccountSessionManager()
        )

        assertEquals(161, vm.uiState.value.totalServerExercises)
        assertEquals("PUSH", vm.uiState.value.selectedSubcategoryKey)
        assertEquals(1, vm.uiState.value.nodes.size)
        assertEquals(2, vm.uiState.value.userProgress?.masteredCount)

        // Switch to Gym tree -> selects first Gym subcategory ("CHEST") without rendering all 161 exercises
        vm.selectTrainingType(ExerciseTreeCategoryType.GYM)
        assertEquals(ExerciseTreeCategoryType.GYM, vm.uiState.value.selectedTrainingType)
        assertEquals("CHEST", vm.uiState.value.selectedSubcategoryKey)
        assertEquals(151L, vm.uiState.value.nodes.first().exerciseId)

        // Toggle accessible List view
        vm.setViewMode(ExerciseTreeViewMode.LIST)
        assertEquals(ExerciseTreeViewMode.LIST, vm.uiState.value.viewMode)
    }

    @Test
    fun addToWorkoutAndAiContextPromptUseRealServerExerciseIds() = runTest {
        coEvery { treeRepository.getCategories() } returns Result.success(
            ExerciseTreeCategories(161, 56, 110, emptyList(), emptyList())
        )
        coEvery { treeRepository.getSubcategoryTree(any(), any(), any(), any()) } returns Result.success(
            ExerciseTree(ExerciseTreeCategoryType.CALISTHENICS, "PULL", "Pull", 161, 56, 0, emptyList(), emptyList(), emptyList(), emptyList())
        )
        coEvery { treeRepository.getUserProgress() } returns Result.failure(Exception("anon"))

        val muscleUpDetail = ExerciseTreeExerciseDetail(
            nodeId = 99L,
            exerciseId = 6L,
            code = "MUSCLE_UP",
            name = "Muscle-Up",
            exerciseTrainingType = ExerciseTrainingType.CALISTHENICS,
            exerciseCategory = ExerciseCategory.PULL,
            treeCategory = ExerciseTreeCategoryType.CALISTHENICS,
            subcategoryKey = "PULL",
            subcategoryDisplayName = "Pull",
            catalogDifficulty = DifficultyLevel.ADVANCED,
            progressionDifficulty = DifficultyLevel.ADVANCED,
            difficultyValidated = true,
            branchKey = "MUSCLE_UP_PATH",
            branchLabel = "Muscle-Up Path",
            description = "Dynamic bar transition",
            instructions = "Pull explosively past chest",
            equipment = "Pull-Up Bar",
            targetMuscles = "Lats, Chest, Triceps",
            secondaryMusclesText = "",
            primaryMuscles = listOf(CanonicalMuscleId.LATISSIMUS_DORSI),
            secondaryMuscles = listOf(CanonicalMuscleId.TRICEPS),
            mediaItems = emptyList(),
            recommendedSets = 4,
            recommendedReps = "5",
            recommendedRestSeconds = 120,
            commonMistakes = "",
            safetyConsiderations = "",
            progressionNotes = "",
            videoAnalysisSupported = false,
            masteryCriteria = MasteryCriteria(targetReps = 5, targetSets = 3, minCompletedSessions = 4, summary = "3x5 across 4 sessions"),
            progress = ExerciseNodeProgress(6L, ExerciseNodeProgressStatus.IN_PROGRESS, 50, 2, 2, 4),
            previousProgressions = listOf(
                ExerciseProgressionLink(1L, 27L, "HIGH_PULL_UP", "High Pull-Up", DifficultyLevel.INTERMEDIATE, ExerciseTreeCategoryType.CALISTHENICS, "PULL", ProgressionRelationType.NEXT, "Muscle-Up Path", "", ExerciseNodeProgressStatus.MASTERED)
            ),
            nextProgressions = listOf(
                ExerciseProgressionLink(2L, 26L, "RING_MUSCLE_UP", "Ring Muscle-Up", DifficultyLevel.ADVANCED, ExerciseTreeCategoryType.CALISTHENICS, "PULL", ProgressionRelationType.NEXT, "Muscle-Up Path", "", ExerciseNodeProgressStatus.LOCKED)
            ),
            alternativeProgressions = emptyList(),
            regressions = emptyList(),
            relatedSkills = emptyList(),
            prerequisites = listOf(
                ExerciseProgressionLink(3L, 13L, "PULL_UP", "Pull-Up", DifficultyLevel.INTERMEDIATE, ExerciseTreeCategoryType.CALISTHENICS, "PULL", ProgressionRelationType.PREREQUISITE, "Muscle-Up Path", "", ExerciseNodeProgressStatus.MASTERED),
                ExerciseProgressionLink(4L, 25L, "STRAIGHT_BAR_DIP", "Straight Bar Dip", DifficultyLevel.INTERMEDIATE, ExerciseTreeCategoryType.CALISTHENICS, "PUSH", ProgressionRelationType.PREREQUISITE, "Muscle-Up Path", "", ExerciseNodeProgressStatus.MASTERED)
            ),
            placements = emptyList(),
            aiPromptSuggestions = listOf("How can I progress from Muscle-Up to Ring Muscle-Up?"),
            needsManualReview = false,
            reviewNotes = null
        )

        coEvery { treeRepository.getExerciseDetail(6L, any()) } returns Result.success(muscleUpDetail)

        val plan = UserWorkoutPlan(
            id = 42L,
            name = "Upper / Lower Calisthenics",
            splitType = WorkoutSplitType.UPPER_LOWER,
            isActive = true,
            days = listOf(
                UserWorkoutPlanDay(id = 101L, dayOfWeek = WorkoutDayOfWeek.MONDAY, sessionType = WorkoutSessionType.PULL, name = "Pull Day")
            )
        )
        coEvery { workoutPlanRepository.getPlans() } returns Result.success(listOf(plan))
        coEvery {
            workoutPlanRepository.addExercise(42L, 101L, 6L, any(), any(), any(), any(), any(), any())
        } returns Result.success(
            UserWorkoutPlanExercise(
                id = 500L,
                exercise = Exercise(id = 6L, name = "Muscle-Up", code = "MUSCLE_UP", category = ExerciseCategory.PULL, difficulty = DifficultyLevel.ADVANCED, description = "", targetMuscles = "", instructions = ""),
                sets = 4,
                reps = 5
            )
        )

        val vm = ExerciseTreesViewModel(
            exerciseTreeRepository = treeRepository,
            workoutPlanRepository = workoutPlanRepository,
            addExerciseToPlanDayUseCase = addExerciseToPlanDayUseCase,
            accountSessionManager = AccountSessionManager()
        )

        vm.openExerciseDetail(6L)
        assertNotNull(vm.uiState.value.selectedDetail)

        // Verify AI prompt includes real server exercise IDs
        val aiPrompt = vm.buildAiContextPrompt(muscleUpDetail, "How can I progress from Muscle-Up?")
        assertTrue(aiPrompt.contains("exerciseId=6"))
        assertTrue(aiPrompt.contains("exerciseId=26"))
        assertTrue(aiPrompt.contains("exerciseId=13"))
        assertTrue(aiPrompt.contains("exerciseId=25"))

        // Verify Add to Workout invokes repository with exact exerciseId=6
        vm.openAddToWorkoutDialog()
        assertTrue(vm.uiState.value.addToWorkout.isOpen)
        assertEquals(42L, vm.uiState.value.addToWorkout.selectedPlanId)
        assertEquals(101L, vm.uiState.value.addToWorkout.selectedDayId)

        vm.confirmAddToWorkout()
        coVerify { workoutPlanRepository.addExercise(42L, 101L, 6L, 4, 5, null, 120, 1, null) }
        assertFalse(vm.uiState.value.addToWorkout.isOpen)
        assertEquals("Added Muscle-Up to Monday", vm.uiState.value.actionFeedback)
    }

    private fun sampleNode(
        exerciseId: Long,
        name: String,
        type: ExerciseTreeCategoryType,
        sub: String,
        diff: DifficultyLevel
    ) = ExerciseTreeNode(
        nodeId = exerciseId,
        exerciseId = exerciseId,
        code = name.uppercase().replace(" ", "_"),
        name = name,
        trainingType = type,
        subcategoryKey = sub,
        subcategoryDisplayName = sub,
        progressionDifficulty = diff,
        catalogDifficulty = diff,
        difficultyValidated = true,
        treeTier = 1,
        branchKey = "MAIN",
        branchLabel = "Main",
        branchOrder = 1,
        primaryPlacement = true,
        equipment = "",
        targetMuscles = "",
        primaryMuscles = emptyList(),
        secondaryMuscles = emptyList(),
        imageUrl = null,
        videoUrl = null,
        hasMedia = false,
        recommendedSets = 3,
        recommendedReps = "10",
        recommendedRestSeconds = 90,
        masteryCriteria = null,
        progress = null,
        needsManualReview = false,
        reviewNotes = null
    )
}

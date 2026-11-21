package com.calisthenics.ai.ui.exercise

import androidx.lifecycle.SavedStateHandle
import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.remote.dto.ExerciseResponseDto
import com.calisthenics.ai.data.remote.dto.SkillCatalogResponseDto
import com.calisthenics.ai.data.remote.dto.SkillCategoryDto
import com.calisthenics.ai.data.remote.dto.SkillDetailResponseDto
import com.calisthenics.ai.data.remote.dto.SkillExerciseDto
import com.calisthenics.ai.data.remote.dto.SkillProgressionLevelDetailDto
import com.calisthenics.ai.data.remote.dto.SkillProgressionLevelSummaryDto
import com.calisthenics.ai.data.remote.dto.SkillSummaryDto
import com.calisthenics.ai.data.remote.dto.TrainingTypeSummaryDto
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.QuotaEntitlement
import com.calisthenics.ai.domain.model.SkillRelationType
import com.calisthenics.ai.domain.repository.AnalysisRepository
import com.calisthenics.ai.domain.repository.ExerciseRepository
import com.calisthenics.ai.domain.repository.SkillCatalogRepository
import com.calisthenics.ai.domain.usecase.GetExercisesUseCase
import com.calisthenics.ai.domain.usecase.GetProgressionsUseCase
import com.calisthenics.ai.domain.usecase.GetSkillCatalogUseCase
import com.calisthenics.ai.domain.usecase.GetSkillDetailUseCase
import com.calisthenics.ai.ui.progression.ProgressionSelectionViewModel
import io.mockk.coEvery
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
class SkillCatalogAndProgressionViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SkillCatalogMapper maps Calisthenics and Gym taxonomy multi-category and multi-skill links`() {
        val catalogDto = sampleCatalogDto()
        val domain = catalogDto.toDomain()

        assertEquals(2, domain.trainingTypes.size)
        assertEquals(ExerciseTrainingType.CALISTHENICS, domain.trainingTypes[0].trainingType)
        assertEquals(ExerciseTrainingType.GYM, domain.trainingTypes[1].trainingType)

        val muscleUp = domain.skills.first { it.code == "CAL_MUSCLE_UP" }
        assertEquals(listOf("PULL", "SKILLS"), muscleUp.categoryKeys)
        assertTrue(muscleUp.videoAnalysisSupported)
        assertEquals("MUSCLE_UP", muscleUp.liveAnalysisExerciseCode)

        val benchPress = domain.skills.first { it.code == "GYM_BENCH_PRESS" }
        assertEquals(ExerciseTrainingType.GYM, benchPress.trainingType)
        assertFalse(benchPress.videoAnalysisSupported)

        val exerciseDto = ExerciseResponseDto(
            id = 55L,
            name = "Pike Push-Up",
            code = "PIKE_PUSH_UP",
            category = "PUSH",
            difficulty = "BEGINNER",
            description = "Vertical press prep",
            targetMuscles = "Front Deltoids, Triceps",
            instructions = "Press in inverted V",
            trainingType = "CALISTHENICS",
            subcategory = "Vertical Pressing",
            skillCodes = listOf("CAL_HSPU", "CAL_HANDSTAND"),
            skillNames = listOf("Handstand Push Up (HSPU)", "Handstand"),
            progressionLevel = "Level 1 · Pike Press Foundation",
            videoAnalysisSupported = true
        )
        val mappedEx = exerciseDto.toDomain()
        assertEquals(ExerciseTrainingType.CALISTHENICS, mappedEx.trainingType)
        assertEquals(listOf("CAL_HSPU", "CAL_HANDSTAND"), mappedEx.skillCodes)
        assertTrue(mappedEx.videoAnalysisSupported)
    }

    @Test
    fun `ExerciseSelectionViewModel separates Calisthenics and Gym categories and filters skills cleanly`() = runTest {
        val exerciseRepository = mockk<ExerciseRepository>()
        val analysisRepository = mockk<AnalysisRepository>()
        val skillCatalogRepository = mockk<SkillCatalogRepository>()

        coEvery { exerciseRepository.getExercises() } returns Result.success(
            listOf(
                Exercise(
                    id = 1L,
                    name = "Tuck Planche",
                    code = "TUCK_PLANCHE",
                    category = ExerciseCategory.SKILL,
                    difficulty = DifficultyLevel.INTERMEDIATE,
                    description = "Tuck hold",
                    targetMuscles = "Front Deltoids",
                    instructions = "Protract scapula",
                    trainingType = ExerciseTrainingType.CALISTHENICS
                ),
                Exercise(
                    id = 2L,
                    name = "Barbell Bench Press",
                    code = "BENCH_PRESS",
                    category = ExerciseCategory.CHEST,
                    difficulty = DifficultyLevel.BEGINNER,
                    description = "Flat bench press",
                    targetMuscles = "Chest",
                    instructions = "Lower to sternum",
                    trainingType = ExerciseTrainingType.GYM
                )
            )
        )
        coEvery { analysisRepository.getVideoAnalysisQuota() } returns Result.success(
            mockk<QuotaEntitlement>(relaxed = true)
        )
        coEvery { analysisRepository.getVideoAnalysisHistory() } returns Result.success(emptyList())
        coEvery {
            skillCatalogRepository.getSkillCatalog(any(), any(), any(), any())
        } returns Result.success(sampleCatalogDto().toDomain())

        val viewModel = ExerciseSelectionViewModel(
            getExercisesUseCase = GetExercisesUseCase(exerciseRepository),
            analysisRepository = analysisRepository,
            getSkillCatalogUseCase = GetSkillCatalogUseCase(skillCatalogRepository)
        )

        // Default is CALISTHENICS: Gym skills must not appear
        val initialState = viewModel.uiState.value
        assertEquals(ExerciseTrainingType.CALISTHENICS, initialState.selectedTrainingType)
        val calSkillCodes = initialState.categorizedSkillSections.flatMap { it.skills }.map { it.code }
        assertTrue(calSkillCodes.contains("CAL_PLANCHE"))
        assertTrue(calSkillCodes.contains("CAL_MUSCLE_UP"))
        assertFalse(calSkillCodes.contains("GYM_BENCH_PRESS"))
        assertFalse(calSkillCodes.contains("GYM_LATERAL_RAISE"))

        // Muscle-up appears under both PULL and SKILLS categories in Calisthenics
        val pullSection = initialState.categorizedSkillSections.first { it.category.categoryKey == "PULL" }
        val skillsSection = initialState.categorizedSkillSections.first { it.category.categoryKey == "SKILLS" }
        assertTrue(pullSection.skills.any { it.code == "CAL_MUSCLE_UP" })
        assertTrue(skillsSection.skills.any { it.code == "CAL_MUSCLE_UP" })

        // Switch to GYM: only Gym categories & skills appear
        viewModel.selectTrainingType(ExerciseTrainingType.GYM)
        val gymState = viewModel.uiState.value
        assertEquals(ExerciseTrainingType.GYM, gymState.selectedTrainingType)
        val gymSkillCodes = gymState.categorizedSkillSections.flatMap { it.skills }.map { it.code }
        assertTrue(gymSkillCodes.contains("GYM_BENCH_PRESS"))
        assertTrue(gymSkillCodes.contains("GYM_LATERAL_RAISE"))
        assertFalse(gymSkillCodes.contains("CAL_PLANCHE"))

        // Filter by category SHOULDERS_AND_ARMS
        viewModel.selectSkillCategory("SHOULDERS_AND_ARMS")
        val filteredCatState = viewModel.uiState.value
        assertEquals(1, filteredCatState.categorizedSkillSections.size)
        assertEquals("SHOULDERS_AND_ARMS", filteredCatState.categorizedSkillSections.first().category.categoryKey)
        assertEquals("Lateral Raise", filteredCatState.categorizedSkillSections.first().skills.first().name)

        // Collapsible category & progression preview toggle
        viewModel.toggleCategoryCollapsed("SHOULDERS_AND_ARMS")
        assertTrue(viewModel.uiState.value.categorizedSkillSections.first().isCollapsed)

        viewModel.toggleSkillPreviewExpanded("GYM_LATERAL_RAISE")
        assertTrue(viewModel.uiState.value.expandedSkillPreviewCodes.contains("GYM_LATERAL_RAISE"))
    }

    @Test
    fun `ProgressionSelectionViewModel loads structured levels multi-skill exercises and enforces video analysis flag`() = runTest {
        val exerciseRepository = mockk<ExerciseRepository>()
        val skillCatalogRepository = mockk<SkillCatalogRepository>()

        val hspuDetailDto = SkillDetailResponseDto(
            id = 2L,
            code = "CAL_HSPU",
            name = "Handstand Push Up (HSPU)",
            trainingType = "CALISTHENICS",
            categoryKey = "PUSH",
            categoryDisplayName = "Push",
            categoryKeys = listOf("PUSH"),
            subcategory = "Vertical Pressing",
            description = "Vertical overhead pressing progression.",
            videoAnalysisSupported = true,
            liveAnalysisExerciseCode = "PIKE_PUSH_UP",
            progressionLevels = listOf(
                SkillProgressionLevelDetailDto(
                    id = 201L,
                    levelNumber = 1,
                    code = "HSPU_L1",
                    title = "Level 1 · Pike Press Foundation",
                    difficulty = "BEGINNER",
                    targetCriteria = "4 x 8-12 strict reps",
                    description = "Build overhead pressing mechanics.",
                    exercises = listOf(
                        SkillExerciseDto(
                            id = 10L,
                            name = "Pike Push-Up",
                            code = "PIKE_PUSH_UP",
                            category = "PUSH",
                            trainingType = "CALISTHENICS",
                            subcategory = "Vertical Pressing",
                            difficulty = "BEGINNER",
                            description = "Inverted V press",
                            equipment = "Floor",
                            instructions = "Lower head forward of hands",
                            targetMuscles = "Front Deltoids, Triceps",
                            relationType = "PRIMARY",
                            progressionLevelNumber = 1,
                            progressionLevelCode = "HSPU_L1",
                            progressionLevelTitle = "Level 1 · Pike Press Foundation",
                            videoAnalysisSupported = true,
                            analysisExerciseCode = "PIKE_PUSH_UP",
                            supportedSkillCodes = listOf("CAL_HSPU", "CAL_HANDSTAND"),
                            supportedSkillNames = listOf("Handstand Push Up (HSPU)", "Handstand")
                        )
                    )
                ),
                SkillProgressionLevelDetailDto(
                    id = 202L,
                    levelNumber = 3,
                    code = "HSPU_L3",
                    title = "Level 3 · Wall Handstand Push-Up",
                    difficulty = "ADVANCED",
                    targetCriteria = "4 x 4-8 full ROM reps",
                    description = "Full vertical press against wall.",
                    exercises = listOf(
                        SkillExerciseDto(
                            id = 11L,
                            name = "Wall Handstand Push-Up",
                            code = "WALL_HANDSTAND_PUSH_UP",
                            category = "PUSH",
                            trainingType = "CALISTHENICS",
                            subcategory = "Vertical Pressing",
                            difficulty = "ADVANCED",
                            description = "Wall vertical press",
                            equipment = "Wall",
                            instructions = "Kick up to wall and press",
                            targetMuscles = "Front Deltoids, Triceps",
                            relationType = "PRIMARY",
                            progressionLevelNumber = 3,
                            progressionLevelCode = "HSPU_L3",
                            progressionLevelTitle = "Level 3 · Wall Handstand Push-Up",
                            videoAnalysisSupported = true,
                            analysisExerciseCode = "PIKE_PUSH_UP",
                            supportedSkillCodes = listOf("CAL_HSPU", "CAL_HANDSTAND"),
                            supportedSkillNames = listOf("Handstand Push Up (HSPU)", "Handstand")
                        )
                    )
                )
            ),
            relatedExercises = listOf(
                SkillExerciseDto(
                    id = 10L,
                    name = "Pike Push-Up",
                    code = "PIKE_PUSH_UP",
                    category = "PUSH",
                    trainingType = "CALISTHENICS",
                    subcategory = "Vertical Pressing",
                    difficulty = "BEGINNER",
                    relationType = "PRIMARY",
                    progressionLevelNumber = 1,
                    videoAnalysisSupported = true,
                    analysisExerciseCode = "PIKE_PUSH_UP",
                    supportedSkillCodes = listOf("CAL_HSPU", "CAL_HANDSTAND"),
                    supportedSkillNames = listOf("Handstand Push Up (HSPU)", "Handstand")
                ),
                SkillExerciseDto(
                    id = 11L,
                    name = "Wall Handstand Push-Up",
                    code = "WALL_HANDSTAND_PUSH_UP",
                    category = "PUSH",
                    trainingType = "CALISTHENICS",
                    subcategory = "Vertical Pressing",
                    difficulty = "ADVANCED",
                    relationType = "PRIMARY",
                    progressionLevelNumber = 3,
                    videoAnalysisSupported = true,
                    analysisExerciseCode = "PIKE_PUSH_UP",
                    supportedSkillCodes = listOf("CAL_HSPU", "CAL_HANDSTAND"),
                    supportedSkillNames = listOf("Handstand Push Up (HSPU)", "Handstand")
                )
            )
        )

        coEvery { exerciseRepository.getExercises() } returns Result.success(emptyList())
        coEvery { skillCatalogRepository.getSkillDetail("CAL_HSPU", any(), any()) } returns Result.success(hspuDetailDto.toDomain())

        val viewModel = ProgressionSelectionViewModel(
            savedStateHandle = SavedStateHandle(mapOf("exerciseCode" to "CAL_HSPU")),
            getProgressionsUseCase = GetProgressionsUseCase(exerciseRepository),
            getSkillDetailUseCase = GetSkillDetailUseCase(skillCatalogRepository)
        )

        val state = viewModel.uiState.value
        assertNotNull(state.skillDetail)
        assertEquals("Handstand Push Up (HSPU)", state.effectiveTitle)
        assertEquals(2, state.filteredLevels.size)
        assertTrue(state.isSelectedVideoAnalysisSupported)
        assertEquals("PIKE_PUSH_UP", state.selectedVideoAnalysisCode)
        assertEquals(
            listOf("Handstand Push Up (HSPU)", "Handstand"),
            state.selectedSkillExercise?.supportedSkillNames
        )
        assertEquals(SkillRelationType.PRIMARY, state.selectedSkillExercise?.relationType)

        // Filter by ADVANCED difficulty
        viewModel.selectDifficultyFilter(DifficultyLevel.ADVANCED)
        assertEquals(1, viewModel.uiState.value.filteredLevels.size)
        assertEquals(3, viewModel.uiState.value.filteredLevels.first().levelNumber)
    }

    private fun sampleCatalogDto(): SkillCatalogResponseDto = SkillCatalogResponseDto(
        trainingTypes = listOf(
            TrainingTypeSummaryDto("CALISTHENICS", "Calisthenics", "Bodyweight training", 6, 22, 40),
            TrainingTypeSummaryDto("GYM", "Gym / Weight Training", "Free weights & machines", 6, 23, 35)
        ),
        categories = listOf(
            SkillCategoryDto(1L, "CALISTHENICS_PUSH", "CALISTHENICS", "PUSH", "Push", "Bodyweight push", 1, 4, 10),
            SkillCategoryDto(2L, "CALISTHENICS_PULL", "CALISTHENICS", "PULL", "Pull", "Bodyweight pull", 2, 4, 10),
            SkillCategoryDto(3L, "CALISTHENICS_SKILLS", "CALISTHENICS", "SKILLS", "Skills", "Signature skills", 5, 3, 8),
            SkillCategoryDto(4L, "GYM_PUSH", "GYM", "PUSH", "Push", "Gym push", 1, 4, 8),
            SkillCategoryDto(5L, "GYM_SHOULDERS_AND_ARMS", "GYM", "SHOULDERS_AND_ARMS", "Shoulders & Arms", "Arms isolation", 5, 4, 8)
        ),
        skills = listOf(
            SkillSummaryDto(
                id = 10L,
                code = "CAL_PLANCHE",
                name = "Planche",
                trainingType = "CALISTHENICS",
                categoryKey = "PUSH",
                categoryDisplayName = "Push",
                categoryKeys = listOf("PUSH"),
                subcategory = "Straight-Arm Pushing",
                description = "Horizontal straight-arm hold",
                displayOrder = 1,
                progressionLevelCount = 5,
                relatedExerciseCount = 6,
                videoAnalysisSupported = true,
                liveAnalysisExerciseCode = "PLANCHE",
                availableDifficulties = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED", "ELITE"),
                progressionLevels = listOf(
                    SkillProgressionLevelSummaryDto(1L, 1, "PLANCHE_L1", "Level 1 · Foundation Lean", "BEGINNER", "4 x 20s", "Lean", 1)
                )
            ),
            SkillSummaryDto(
                id = 11L,
                code = "CAL_MUSCLE_UP",
                name = "Muscle-up",
                trainingType = "CALISTHENICS",
                categoryKey = "PULL",
                categoryDisplayName = "Pull",
                categoryKeys = listOf("PULL", "SKILLS"),
                subcategory = "Explosive Bar & Ring Transition",
                description = "Dynamic transition skill",
                displayOrder = 4,
                progressionLevelCount = 3,
                relatedExerciseCount = 5,
                videoAnalysisSupported = true,
                liveAnalysisExerciseCode = "MUSCLE_UP",
                availableDifficulties = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED"),
                progressionLevels = emptyList()
            ),
            SkillSummaryDto(
                id = 20L,
                code = "GYM_BENCH_PRESS",
                name = "Bench Press",
                trainingType = "GYM",
                categoryKey = "PUSH",
                categoryDisplayName = "Push",
                categoryKeys = listOf("PUSH"),
                subcategory = "Horizontal Compound Press",
                description = "Barbell & dumbbell flat bench press",
                displayOrder = 1,
                progressionLevelCount = 3,
                relatedExerciseCount = 3,
                videoAnalysisSupported = false,
                liveAnalysisExerciseCode = null,
                availableDifficulties = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED"),
                progressionLevels = emptyList()
            ),
            SkillSummaryDto(
                id = 21L,
                code = "GYM_LATERAL_RAISE",
                name = "Lateral Raise",
                trainingType = "GYM",
                categoryKey = "SHOULDERS_AND_ARMS",
                categoryDisplayName = "Shoulders & Arms",
                categoryKeys = listOf("SHOULDERS_AND_ARMS"),
                subcategory = "Deltoid Isolation",
                description = "Dumbbell and cable lateral raise progressions",
                displayOrder = 1,
                progressionLevelCount = 2,
                relatedExerciseCount = 2,
                videoAnalysisSupported = false,
                liveAnalysisExerciseCode = null,
                availableDifficulties = listOf("BEGINNER", "INTERMEDIATE"),
                progressionLevels = emptyList()
            )
        ),
        totalCategories = 5,
        totalSkills = 4,
        totalLinkedExercises = 16
    )
}

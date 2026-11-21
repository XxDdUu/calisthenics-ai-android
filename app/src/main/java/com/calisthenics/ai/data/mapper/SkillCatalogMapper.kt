package com.calisthenics.ai.data.mapper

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
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.SkillCatalog
import com.calisthenics.ai.domain.model.SkillCategory
import com.calisthenics.ai.domain.model.SkillDetail
import com.calisthenics.ai.domain.model.SkillExercise
import com.calisthenics.ai.domain.model.SkillProgressionLevelDetail
import com.calisthenics.ai.domain.model.SkillProgressionLevelSummary
import com.calisthenics.ai.domain.model.SkillRelationType
import com.calisthenics.ai.domain.model.SkillSummary
import com.calisthenics.ai.domain.model.TrainingTypeSummary

fun SkillCatalogResponseDto.toDomain(): SkillCatalog = SkillCatalog(
    trainingTypes = trainingTypes.orEmpty().map { it.toDomain() },
    categories = categories.orEmpty().map { it.toDomain() },
    skills = skills.orEmpty().map { it.toDomain() },
    totalCategories = totalCategories,
    totalSkills = totalSkills,
    totalLinkedExercises = totalLinkedExercises
)

fun TrainingTypeSummaryDto.toDomain(): TrainingTypeSummary {
    val parsedType = ExerciseTrainingType.fromRaw(trainingType)
    return TrainingTypeSummary(
        trainingType = parsedType,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: parsedType.displayName,
        description = description.orEmpty(),
        categoryCount = categoryCount,
        skillCount = skillCount,
        exerciseCount = exerciseCount
    )
}

fun SkillCategoryDto.toDomain(): SkillCategory = SkillCategory(
    id = id,
    code = code.orEmpty(),
    trainingType = ExerciseTrainingType.fromRaw(trainingType),
    categoryKey = categoryKey.orEmpty(),
    displayName = displayName?.takeIf { it.isNotBlank() } ?: categoryKey.orEmpty(),
    description = description.orEmpty(),
    displayOrder = displayOrder,
    skillCount = skillCount,
    exerciseCount = exerciseCount
)

fun SkillProgressionLevelSummaryDto.toDomain(): SkillProgressionLevelSummary = SkillProgressionLevelSummary(
    id = id,
    levelNumber = levelNumber,
    code = code.orEmpty(),
    title = title?.takeIf { it.isNotBlank() } ?: "Level $levelNumber",
    difficulty = parseDifficulty(difficulty),
    targetCriteria = targetCriteria.orEmpty(),
    description = description.orEmpty(),
    exerciseCount = exerciseCount
)

fun SkillSummaryDto.toDomain(): SkillSummary {
    val primaryCat = categoryKey.orEmpty()
    val allCats = categoryKeys.orEmpty().ifEmpty { listOfNotNull(primaryCat.takeIf { it.isNotBlank() }) }
    return SkillSummary(
        id = id,
        code = code.orEmpty(),
        name = name.orEmpty(),
        trainingType = ExerciseTrainingType.fromRaw(trainingType),
        categoryKey = primaryCat,
        categoryDisplayName = categoryDisplayName?.takeIf { it.isNotBlank() } ?: primaryCat,
        categoryKeys = allCats,
        subcategory = subcategory.orEmpty(),
        description = description.orEmpty(),
        displayOrder = displayOrder,
        progressionLevelCount = progressionLevelCount,
        relatedExerciseCount = relatedExerciseCount,
        videoAnalysisSupported = videoAnalysisSupported,
        liveAnalysisExerciseCode = liveAnalysisExerciseCode?.takeIf { it.isNotBlank() },
        availableDifficulties = availableDifficulties.orEmpty().map { parseDifficulty(it) }
            .filter { it != DifficultyLevel.UNKNOWN },
        progressionLevels = progressionLevels.orEmpty().map { it.toDomain() }
    )
}

fun SkillDetailResponseDto.toDomain(): SkillDetail {
    val primaryCat = categoryKey.orEmpty()
    val allCats = categoryKeys.orEmpty().ifEmpty { listOfNotNull(primaryCat.takeIf { it.isNotBlank() }) }
    return SkillDetail(
        id = id,
        code = code.orEmpty(),
        name = name.orEmpty(),
        trainingType = ExerciseTrainingType.fromRaw(trainingType),
        categoryKey = primaryCat,
        categoryDisplayName = categoryDisplayName?.takeIf { it.isNotBlank() } ?: primaryCat,
        categoryKeys = allCats,
        subcategory = subcategory.orEmpty(),
        description = description.orEmpty(),
        videoAnalysisSupported = videoAnalysisSupported,
        liveAnalysisExerciseCode = liveAnalysisExerciseCode?.takeIf { it.isNotBlank() },
        progressionLevels = progressionLevels.orEmpty().map { it.toDomain() },
        relatedExercises = relatedExercises.orEmpty().map { it.toDomain() }
    )
}

fun SkillProgressionLevelDetailDto.toDomain(): SkillProgressionLevelDetail = SkillProgressionLevelDetail(
    id = id,
    levelNumber = levelNumber,
    code = code.orEmpty(),
    title = title?.takeIf { it.isNotBlank() } ?: "Level $levelNumber",
    difficulty = parseDifficulty(difficulty),
    targetCriteria = targetCriteria.orEmpty(),
    description = description.orEmpty(),
    exercises = exercises.orEmpty().map { it.toDomain() }
)

fun SkillExerciseDto.toDomain(): SkillExercise {
    val baseExerciseDto = ExerciseResponseDto(
        id = id,
        name = name,
        code = code,
        category = category,
        difficulty = difficulty,
        description = description,
        targetMuscles = targetMuscles,
        instructions = instructions,
        mediaItems = mediaItems,
        secondaryMuscles = secondaryMuscles,
        primaryMuscleIds = primaryMuscleIds,
        secondaryMuscleIds = secondaryMuscleIds,
        muscleTargets = muscleTargets,
        trainingType = trainingType,
        subcategory = subcategory,
        skillCodes = supportedSkillCodes,
        skillNames = supportedSkillNames,
        progressionLevel = progressionLevelTitle,
        equipment = equipment,
        recommendedSets = recommendedSets,
        recommendedReps = recommendedReps,
        recommendedRestSeconds = recommendedRestSeconds,
        commonMistakes = commonMistakes,
        safetyConsiderations = safetyConsiderations,
        progressionNotes = progressionNotes,
        videoAnalysisSupported = videoAnalysisSupported
    )
    return SkillExercise(
        exercise = baseExerciseDto.toDomain(),
        relationType = SkillRelationType.fromRaw(relationType),
        progressionLevelNumber = progressionLevelNumber,
        progressionLevelCode = progressionLevelCode,
        progressionLevelTitle = progressionLevelTitle,
        videoAnalysisSupported = videoAnalysisSupported,
        analysisExerciseCode = analysisExerciseCode?.takeIf { it.isNotBlank() },
        supportedSkillCodes = supportedSkillCodes.orEmpty(),
        supportedSkillNames = supportedSkillNames.orEmpty()
    )
}

private fun parseDifficulty(raw: String?): DifficultyLevel {
    return try {
        DifficultyLevel.valueOf(raw?.trim()?.uppercase() ?: "UNKNOWN")
    } catch (_: IllegalArgumentException) {
        DifficultyLevel.UNKNOWN
    }
}

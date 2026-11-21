package com.calisthenics.ai.domain.model

enum class SkillRelationType(val label: String) {
    PRIMARY("Primary Progression"),
    SUPPORTING("Supporting Exercise"),
    PREREQUISITE("Prerequisite");

    companion object {
        fun fromRaw(raw: String?): SkillRelationType {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PRIMARY
        }
    }
}

data class TrainingTypeSummary(
    val trainingType: ExerciseTrainingType,
    val displayName: String,
    val description: String,
    val categoryCount: Int,
    val skillCount: Int,
    val exerciseCount: Int
)

data class SkillCategory(
    val id: Long,
    val code: String,
    val trainingType: ExerciseTrainingType,
    val categoryKey: String,
    val displayName: String,
    val description: String,
    val displayOrder: Int,
    val skillCount: Int,
    val exerciseCount: Int
)

data class SkillProgressionLevelSummary(
    val id: Long,
    val levelNumber: Int,
    val code: String,
    val title: String,
    val difficulty: DifficultyLevel,
    val targetCriteria: String,
    val description: String,
    val exerciseCount: Int
)

data class SkillSummary(
    val id: Long,
    val code: String,
    val name: String,
    val trainingType: ExerciseTrainingType,
    val categoryKey: String,
    val categoryDisplayName: String,
    val categoryKeys: List<String>,
    val subcategory: String,
    val description: String,
    val displayOrder: Int,
    val progressionLevelCount: Int,
    val relatedExerciseCount: Int,
    val videoAnalysisSupported: Boolean,
    val liveAnalysisExerciseCode: String?,
    val availableDifficulties: List<DifficultyLevel>,
    val progressionLevels: List<SkillProgressionLevelSummary>
)

data class SkillCatalog(
    val trainingTypes: List<TrainingTypeSummary>,
    val categories: List<SkillCategory>,
    val skills: List<SkillSummary>,
    val totalCategories: Int,
    val totalSkills: Int,
    val totalLinkedExercises: Int
)

data class SkillExercise(
    val exercise: Exercise,
    val relationType: SkillRelationType,
    val progressionLevelNumber: Int?,
    val progressionLevelCode: String?,
    val progressionLevelTitle: String?,
    val videoAnalysisSupported: Boolean,
    val analysisExerciseCode: String?,
    val supportedSkillCodes: List<String>,
    val supportedSkillNames: List<String>
)

data class SkillProgressionLevelDetail(
    val id: Long,
    val levelNumber: Int,
    val code: String,
    val title: String,
    val difficulty: DifficultyLevel,
    val targetCriteria: String,
    val description: String,
    val exercises: List<SkillExercise>
)

data class SkillDetail(
    val id: Long,
    val code: String,
    val name: String,
    val trainingType: ExerciseTrainingType,
    val categoryKey: String,
    val categoryDisplayName: String,
    val categoryKeys: List<String>,
    val subcategory: String,
    val description: String,
    val videoAnalysisSupported: Boolean,
    val liveAnalysisExerciseCode: String?,
    val progressionLevels: List<SkillProgressionLevelDetail>,
    val relatedExercises: List<SkillExercise>
)

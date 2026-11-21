package com.calisthenics.ai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SkillCatalogResponseDto(
    @SerializedName("trainingTypes") val trainingTypes: List<TrainingTypeSummaryDto>? = emptyList(),
    @SerializedName("categories") val categories: List<SkillCategoryDto>? = emptyList(),
    @SerializedName("skills") val skills: List<SkillSummaryDto>? = emptyList(),
    @SerializedName("totalCategories") val totalCategories: Int = 0,
    @SerializedName("totalSkills") val totalSkills: Int = 0,
    @SerializedName("totalLinkedExercises") val totalLinkedExercises: Int = 0
)

data class TrainingTypeSummaryDto(
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("displayName") val displayName: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("categoryCount") val categoryCount: Int = 0,
    @SerializedName("skillCount") val skillCount: Int = 0,
    @SerializedName("exerciseCount") val exerciseCount: Int = 0
)

data class SkillCategoryDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("code") val code: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("categoryKey") val categoryKey: String? = null,
    @SerializedName("displayName") val displayName: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("displayOrder") val displayOrder: Int = 0,
    @SerializedName("skillCount") val skillCount: Int = 0,
    @SerializedName("exerciseCount") val exerciseCount: Int = 0
)

data class SkillProgressionLevelSummaryDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("levelNumber") val levelNumber: Int = 1,
    @SerializedName("code") val code: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("difficulty") val difficulty: String? = null,
    @SerializedName("targetCriteria") val targetCriteria: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("exerciseCount") val exerciseCount: Int = 0
)

data class SkillSummaryDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("categoryKey") val categoryKey: String? = null,
    @SerializedName("categoryDisplayName") val categoryDisplayName: String? = null,
    @SerializedName("categoryKeys") val categoryKeys: List<String>? = emptyList(),
    @SerializedName("subcategory") val subcategory: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("displayOrder") val displayOrder: Int = 0,
    @SerializedName("progressionLevelCount") val progressionLevelCount: Int = 0,
    @SerializedName("relatedExerciseCount") val relatedExerciseCount: Int = 0,
    @SerializedName("videoAnalysisSupported") val videoAnalysisSupported: Boolean = false,
    @SerializedName("liveAnalysisExerciseCode") val liveAnalysisExerciseCode: String? = null,
    @SerializedName("availableDifficulties") val availableDifficulties: List<String>? = emptyList(),
    @SerializedName("progressionLevels") val progressionLevels: List<SkillProgressionLevelSummaryDto>? = emptyList()
)

data class SkillDetailResponseDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("categoryKey") val categoryKey: String? = null,
    @SerializedName("categoryDisplayName") val categoryDisplayName: String? = null,
    @SerializedName("categoryKeys") val categoryKeys: List<String>? = emptyList(),
    @SerializedName("subcategory") val subcategory: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("videoAnalysisSupported") val videoAnalysisSupported: Boolean = false,
    @SerializedName("liveAnalysisExerciseCode") val liveAnalysisExerciseCode: String? = null,
    @SerializedName("progressionLevels") val progressionLevels: List<SkillProgressionLevelDetailDto>? = emptyList(),
    @SerializedName("relatedExercises") val relatedExercises: List<SkillExerciseDto>? = emptyList()
)

data class SkillProgressionLevelDetailDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("levelNumber") val levelNumber: Int = 1,
    @SerializedName("code") val code: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("difficulty") val difficulty: String? = null,
    @SerializedName("targetCriteria") val targetCriteria: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("exercises") val exercises: List<SkillExerciseDto>? = emptyList()
)

data class SkillExerciseDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategory") val subcategory: String? = null,
    @SerializedName("difficulty") val difficulty: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("equipment") val equipment: String? = null,
    @SerializedName("instructions") val instructions: String? = null,
    @SerializedName("targetMuscles") val targetMuscles: String? = null,
    @SerializedName("secondaryMuscles") val secondaryMuscles: String? = null,
    @SerializedName("primaryMuscleIds") val primaryMuscleIds: List<String>? = emptyList(),
    @SerializedName("secondaryMuscleIds") val secondaryMuscleIds: List<String>? = emptyList(),
    @SerializedName("muscleTargets") val muscleTargets: List<ExerciseMuscleTargetResponseDto>? = emptyList(),
    @SerializedName("mediaItems") val mediaItems: List<ExerciseMediaResponseDto>? = emptyList(),
    @SerializedName("recommendedSets") val recommendedSets: Int? = null,
    @SerializedName("recommendedReps") val recommendedReps: String? = null,
    @SerializedName("recommendedRestSeconds") val recommendedRestSeconds: Int? = null,
    @SerializedName("commonMistakes") val commonMistakes: String? = null,
    @SerializedName("safetyConsiderations") val safetyConsiderations: String? = null,
    @SerializedName("progressionNotes") val progressionNotes: String? = null,
    @SerializedName("relationType") val relationType: String? = null,
    @SerializedName("progressionLevelNumber") val progressionLevelNumber: Int? = null,
    @SerializedName("progressionLevelCode") val progressionLevelCode: String? = null,
    @SerializedName("progressionLevelTitle") val progressionLevelTitle: String? = null,
    @SerializedName("videoAnalysisSupported") val videoAnalysisSupported: Boolean = false,
    @SerializedName("analysisExerciseCode") val analysisExerciseCode: String? = null,
    @SerializedName("supportedSkillCodes") val supportedSkillCodes: List<String>? = emptyList(),
    @SerializedName("supportedSkillNames") val supportedSkillNames: List<String>? = emptyList()
)

data class SkillReferenceDto(
    @SerializedName("skillId") val skillId: Long = 0L,
    @SerializedName("skillCode") val skillCode: String? = null,
    @SerializedName("skillName") val skillName: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("categoryKey") val categoryKey: String? = null,
    @SerializedName("categoryDisplayName") val categoryDisplayName: String? = null,
    @SerializedName("subcategory") val subcategory: String? = null,
    @SerializedName("relationType") val relationType: String? = null,
    @SerializedName("progressionLevelNumber") val progressionLevelNumber: Int? = null,
    @SerializedName("progressionLevelTitle") val progressionLevelTitle: String? = null
)

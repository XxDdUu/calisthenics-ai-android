package com.calisthenics.ai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MasteryCriteriaDto(
    @SerializedName("criteriaType") val criteriaType: String? = null,
    @SerializedName("targetReps") val targetReps: Int? = null,
    @SerializedName("targetSets") val targetSets: Int? = null,
    @SerializedName("targetHoldSeconds") val targetHoldSeconds: Int? = null,
    @SerializedName("targetWeightKg") val targetWeightKg: Double? = null,
    @SerializedName("minCompletedSessions") val minCompletedSessions: Int? = null,
    @SerializedName("summary") val summary: String? = null
)

data class ExerciseNodeProgressDto(
    @SerializedName("exerciseId") val exerciseId: Long = 0L,
    @SerializedName("status") val status: String? = null,
    @SerializedName("progressPercent") val progressPercent: Int = 0,
    @SerializedName("completedSessions") val completedSessions: Int = 0,
    @SerializedName("qualifyingSessions") val qualifyingSessions: Int = 0,
    @SerializedName("requiredSessions") val requiredSessions: Int = 3,
    @SerializedName("bestReps") val bestReps: Int? = null,
    @SerializedName("bestHoldSeconds") val bestHoldSeconds: Int? = null,
    @SerializedName("bestWeightKg") val bestWeightKg: Double? = null,
    @SerializedName("personalRecordCount") val personalRecordCount: Int = 0,
    @SerializedName("prerequisitesMet") val prerequisitesMet: Boolean = true,
    @SerializedName("unmetPrerequisiteExerciseIds") val unmetPrerequisiteExerciseIds: List<Long>? = emptyList(),
    @SerializedName("statusReason") val statusReason: String? = null
)

data class ExerciseTreeCategorySummaryDto(
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String = "",
    @SerializedName("displayName") val displayName: String = "",
    @SerializedName("description") val description: String? = null,
    @SerializedName("displayOrder") val displayOrder: Int = 0,
    @SerializedName("exerciseCount") val exerciseCount: Int = 0,
    @SerializedName("missingNodeCount") val missingNodeCount: Int = 0,
    @SerializedName("difficultyCounts") val difficultyCounts: Map<String, Int>? = emptyMap()
)

data class ExerciseTreeCategoriesResponseDto(
    @SerializedName("totalServerExercises") val totalServerExercises: Int = 0,
    @SerializedName("calisthenicsExerciseCount") val calisthenicsExerciseCount: Int = 0,
    @SerializedName("gymExerciseCount") val gymExerciseCount: Int = 0,
    @SerializedName("calisthenicsCategories") val calisthenicsCategories: List<ExerciseTreeCategorySummaryDto>? = emptyList(),
    @SerializedName("gymCategories") val gymCategories: List<ExerciseTreeCategorySummaryDto>? = emptyList()
)

data class ExerciseTreeNodeDto(
    @SerializedName("nodeId") val nodeId: Long = 0L,
    @SerializedName("exerciseId") val exerciseId: Long = 0L,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String = "",
    @SerializedName("subcategoryDisplayName") val subcategoryDisplayName: String? = null,
    @SerializedName("progressionDifficulty") val progressionDifficulty: String? = null,
    @SerializedName("catalogDifficulty") val catalogDifficulty: String? = null,
    @SerializedName("difficultyValidated") val difficultyValidated: Boolean = false,
    @SerializedName("treeTier") val treeTier: Int = 1,
    @SerializedName("branchKey") val branchKey: String = "",
    @SerializedName("branchLabel") val branchLabel: String = "",
    @SerializedName("branchOrder") val branchOrder: Int = 0,
    @SerializedName("primaryPlacement") val primaryPlacement: Boolean = true,
    @SerializedName("equipment") val equipment: String? = null,
    @SerializedName("targetMuscles") val targetMuscles: String? = null,
    @SerializedName("primaryMuscleIds") val primaryMuscleIds: List<String>? = emptyList(),
    @SerializedName("secondaryMuscleIds") val secondaryMuscleIds: List<String>? = emptyList(),
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("videoUrl") val videoUrl: String? = null,
    @SerializedName("hasMedia") val hasMedia: Boolean = false,
    @SerializedName("recommendedSets") val recommendedSets: Int? = null,
    @SerializedName("recommendedReps") val recommendedReps: String? = null,
    @SerializedName("recommendedRestSeconds") val recommendedRestSeconds: Int? = null,
    @SerializedName("masteryCriteria") val masteryCriteria: MasteryCriteriaDto? = null,
    @SerializedName("progress") val progress: ExerciseNodeProgressDto? = null,
    @SerializedName("needsManualReview") val needsManualReview: Boolean = false,
    @SerializedName("reviewNotes") val reviewNotes: String? = null
)

data class ExerciseProgressionEdgeDto(
    @SerializedName("edgeId") val edgeId: Long = 0L,
    @SerializedName("sourceExerciseId") val sourceExerciseId: Long = 0L,
    @SerializedName("sourceExerciseCode") val sourceExerciseCode: String? = null,
    @SerializedName("sourceExerciseName") val sourceExerciseName: String? = null,
    @SerializedName("targetExerciseId") val targetExerciseId: Long = 0L,
    @SerializedName("targetExerciseCode") val targetExerciseCode: String? = null,
    @SerializedName("targetExerciseName") val targetExerciseName: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("relationType") val relationType: String? = null,
    @SerializedName("branchLabel") val branchLabel: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("displayOrder") val displayOrder: Int = 0
)

data class ExerciseTreeMissingNodeDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String = "",
    @SerializedName("branchKey") val branchKey: String = "",
    @SerializedName("suggestedName") val suggestedName: String = "",
    @SerializedName("targetDifficulty") val targetDifficulty: String? = null,
    @SerializedName("afterExerciseCode") val afterExerciseCode: String? = null,
    @SerializedName("beforeExerciseCode") val beforeExerciseCode: String? = null,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("resolvedExerciseId") val resolvedExerciseId: Long? = null
)

data class ExerciseTreeResponseDto(
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String? = null,
    @SerializedName("subcategoryDisplayName") val subcategoryDisplayName: String? = null,
    @SerializedName("totalServerExercises") val totalServerExercises: Int = 0,
    @SerializedName("treeExerciseCount") val treeExerciseCount: Int = 0,
    @SerializedName("filteredExerciseCount") val filteredExerciseCount: Int = 0,
    @SerializedName("categories") val categories: List<ExerciseTreeCategorySummaryDto>? = emptyList(),
    @SerializedName("nodes") val nodes: List<ExerciseTreeNodeDto>? = emptyList(),
    @SerializedName("edges") val edges: List<ExerciseProgressionEdgeDto>? = emptyList(),
    @SerializedName("missingNodes") val missingNodes: List<ExerciseTreeMissingNodeDto>? = emptyList()
)

data class ExerciseProgressionLinkDto(
    @SerializedName("edgeId") val edgeId: Long = 0L,
    @SerializedName("exerciseId") val exerciseId: Long = 0L,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("difficulty") val difficulty: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String? = null,
    @SerializedName("relationType") val relationType: String? = null,
    @SerializedName("branchLabel") val branchLabel: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("progressStatus") val progressStatus: String? = null
)

data class ExercisePlacementDto(
    @SerializedName("nodeId") val nodeId: Long = 0L,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String = "",
    @SerializedName("subcategoryDisplayName") val subcategoryDisplayName: String? = null,
    @SerializedName("progressionDifficulty") val progressionDifficulty: String? = null,
    @SerializedName("branchKey") val branchKey: String? = null,
    @SerializedName("branchLabel") val branchLabel: String? = null,
    @SerializedName("primaryPlacement") val primaryPlacement: Boolean = true
)

data class ExerciseTreeExerciseDetailResponseDto(
    @SerializedName("nodeId") val nodeId: Long? = null,
    @SerializedName("exerciseId") val exerciseId: Long = 0L,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("exerciseTrainingType") val exerciseTrainingType: String? = null,
    @SerializedName("exerciseCategory") val exerciseCategory: String? = null,
    @SerializedName("treeCategory") val treeCategory: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String? = null,
    @SerializedName("subcategoryDisplayName") val subcategoryDisplayName: String? = null,
    @SerializedName("catalogDifficulty") val catalogDifficulty: String? = null,
    @SerializedName("progressionDifficulty") val progressionDifficulty: String? = null,
    @SerializedName("difficultyValidated") val difficultyValidated: Boolean = false,
    @SerializedName("branchKey") val branchKey: String? = null,
    @SerializedName("branchLabel") val branchLabel: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("instructions") val instructions: String? = null,
    @SerializedName("equipment") val equipment: String? = null,
    @SerializedName("targetMuscles") val targetMuscles: String? = null,
    @SerializedName("secondaryMuscles") val secondaryMuscles: String? = null,
    @SerializedName("primaryMuscles") val primaryMuscles: List<String>? = emptyList(),
    @SerializedName("primaryMuscleIds") val primaryMuscleIds: List<String>? = emptyList(),
    @SerializedName("secondaryMuscleIds") val secondaryMuscleIds: List<String>? = emptyList(),
    @SerializedName("muscleTargets") val muscleTargets: List<ExerciseMuscleTargetResponseDto>? = emptyList(),
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("videoUrl") val videoUrl: String? = null,
    @SerializedName("mediaItems") val mediaItems: List<ExerciseMediaResponseDto>? = emptyList(),
    @SerializedName("recommendedSets") val recommendedSets: Int? = null,
    @SerializedName("recommendedReps") val recommendedReps: String? = null,
    @SerializedName("recommendedRestSeconds") val recommendedRestSeconds: Int? = null,
    @SerializedName("commonMistakes") val commonMistakes: String? = null,
    @SerializedName("safetyConsiderations") val safetyConsiderations: String? = null,
    @SerializedName("progressionNotes") val progressionNotes: String? = null,
    @SerializedName("videoAnalysisSupported") val videoAnalysisSupported: Boolean? = null,
    @SerializedName("masteryCriteria") val masteryCriteria: MasteryCriteriaDto? = null,
    @SerializedName("progress") val progress: ExerciseNodeProgressDto? = null,
    @SerializedName("previousProgressions") val previousProgressions: List<ExerciseProgressionLinkDto>? = emptyList(),
    @SerializedName("nextProgressions") val nextProgressions: List<ExerciseProgressionLinkDto>? = emptyList(),
    @SerializedName("alternativeProgressions") val alternativeProgressions: List<ExerciseProgressionLinkDto>? = emptyList(),
    @SerializedName("regressions") val regressions: List<ExerciseProgressionLinkDto>? = emptyList(),
    @SerializedName("relatedSkills") val relatedSkills: List<ExerciseProgressionLinkDto>? = emptyList(),
    @SerializedName("prerequisites") val prerequisites: List<ExerciseProgressionLinkDto>? = emptyList(),
    @SerializedName("placements") val placements: List<ExercisePlacementDto>? = emptyList(),
    @SerializedName("aiPromptSuggestions") val aiPromptSuggestions: List<String>? = emptyList(),
    @SerializedName("needsManualReview") val needsManualReview: Boolean = false,
    @SerializedName("reviewNotes") val reviewNotes: String? = null
)

data class ExerciseTreeUserProgressResponseDto(
    @SerializedName("userId") val userId: Long = 0L,
    @SerializedName("totalTrackedExercises") val totalTrackedExercises: Int = 0,
    @SerializedName("masteredCount") val masteredCount: Int = 0,
    @SerializedName("inProgressCount") val inProgressCount: Int = 0,
    @SerializedName("availableCount") val availableCount: Int = 0,
    @SerializedName("lockedCount") val lockedCount: Int = 0,
    @SerializedName("progressByExerciseId") val progressByExerciseId: Map<Long, ExerciseNodeProgressDto>? = emptyMap(),
    @SerializedName("nodes") val nodes: List<ExerciseNodeProgressDto>? = emptyList()
)

data class AdminExerciseTreeAuditItemDto(
    @SerializedName("exerciseId") val exerciseId: Long = 0L,
    @SerializedName("nodeId") val nodeId: Long? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("active") val active: Boolean = true,
    @SerializedName("catalogDifficulty") val catalogDifficulty: String? = null,
    @SerializedName("progressionDifficulty") val progressionDifficulty: String? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategoryKey") val subcategoryKey: String? = null,
    @SerializedName("missingFields") val missingFields: List<String>? = emptyList(),
    @SerializedName("reviewNotes") val reviewNotes: String? = null
)

data class AdminExerciseTreeAuditResponseDto(
    @SerializedName("totalExistingExercises") val totalExistingExercises: Int = 0,
    @SerializedName("publishedExercises") val publishedExercises: Int = 0,
    @SerializedName("nonPublishedOrInactiveExercises") val nonPublishedOrInactiveExercises: Int = 0,
    @SerializedName("exercisesClassified") val exercisesClassified: Int = 0,
    @SerializedName("exercisesUnclassified") val exercisesUnclassified: Int = 0,
    @SerializedName("exercisesMissingMetadataCount") val exercisesMissingMetadataCount: Int = 0,
    @SerializedName("exercisesWithoutRelationshipsCount") val exercisesWithoutRelationshipsCount: Int = 0,
    @SerializedName("exercisesRequiringManualReviewCount") val exercisesRequiringManualReviewCount: Int = 0,
    @SerializedName("totalProgressionEdges") val totalProgressionEdges: Int = 0,
    @SerializedName("missingProgressionNodesCount") val missingProgressionNodesCount: Int = 0,
    @SerializedName("exercisesMissingMetadata") val exercisesMissingMetadata: List<AdminExerciseTreeAuditItemDto>? = emptyList(),
    @SerializedName("exercisesWithoutRelationships") val exercisesWithoutRelationships: List<AdminExerciseTreeAuditItemDto>? = emptyList(),
    @SerializedName("exercisesRequiringManualReview") val exercisesRequiringManualReview: List<AdminExerciseTreeAuditItemDto>? = emptyList(),
    @SerializedName("missingProgressionNodes") val missingProgressionNodes: List<ExerciseTreeMissingNodeDto>? = emptyList()
)

data class UpdateExerciseTreeNodeRequestDto(
    @SerializedName("subcategoryKey") val subcategoryKey: String? = null,
    @SerializedName("progressionDifficulty") val progressionDifficulty: String? = null,
    @SerializedName("difficultyValidated") val difficultyValidated: Boolean? = null,
    @SerializedName("syncCatalogDifficulty") val syncCatalogDifficulty: Boolean? = null,
    @SerializedName("needsManualReview") val needsManualReview: Boolean? = null,
    @SerializedName("reviewNotes") val reviewNotes: String? = null
)

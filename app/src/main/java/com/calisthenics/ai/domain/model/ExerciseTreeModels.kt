package com.calisthenics.ai.domain.model

enum class ExerciseTreeCategoryType(val displayName: String) {
    CALISTHENICS("Calisthenics"),
    GYM("Gym");

    companion object {
        fun fromRaw(raw: String?): ExerciseTreeCategoryType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CALISTHENICS
    }
}

enum class ProgressionRelationType(val label: String) {
    NEXT("Next"),
    ALTERNATIVE("Alternative"),
    REGRESSION("Regression"),
    RELATED_SKILL("Related Skill"),
    PREREQUISITE("Prerequisite");

    companion object {
        fun fromRaw(raw: String?): ProgressionRelationType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NEXT
    }
}

enum class ExerciseNodeProgressStatus(val label: String) {
    LOCKED("Locked"),
    AVAILABLE("Available"),
    IN_PROGRESS("In Progress"),
    MASTERED("Mastered");

    companion object {
        fun fromRaw(raw: String?): ExerciseNodeProgressStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: AVAILABLE
    }
}

data class MasteryCriteria(
    val criteriaType: String = "COMPLETED_SESSIONS",
    val targetReps: Int? = null,
    val targetSets: Int? = null,
    val targetHoldSeconds: Int? = null,
    val targetWeightKg: Double? = null,
    val minCompletedSessions: Int = 3,
    val summary: String = ""
)

data class ExerciseNodeProgress(
    val exerciseId: Long,
    val status: ExerciseNodeProgressStatus,
    val progressPercent: Int = 0,
    val completedSessions: Int = 0,
    val qualifyingSessions: Int = 0,
    val requiredSessions: Int = 3,
    val bestReps: Int? = null,
    val bestHoldSeconds: Int? = null,
    val bestWeightKg: Double? = null,
    val personalRecordCount: Int = 0,
    val prerequisitesMet: Boolean = true,
    val unmetPrerequisiteExerciseIds: List<Long> = emptyList(),
    val statusReason: String = ""
)

data class ExerciseTreeCategorySummary(
    val trainingType: ExerciseTreeCategoryType,
    val subcategoryKey: String,
    val displayName: String,
    val description: String = "",
    val displayOrder: Int = 0,
    val exerciseCount: Int = 0,
    val missingNodeCount: Int = 0,
    val difficultyCounts: Map<DifficultyLevel, Int> = emptyMap()
)

data class ExerciseTreeCategories(
    val totalServerExercises: Int,
    val calisthenicsExerciseCount: Int,
    val gymExerciseCount: Int,
    val calisthenicsCategories: List<ExerciseTreeCategorySummary>,
    val gymCategories: List<ExerciseTreeCategorySummary>
)

data class ExerciseTreeNode(
    val nodeId: Long,
    val exerciseId: Long,
    val code: String,
    val name: String,
    val trainingType: ExerciseTreeCategoryType,
    val subcategoryKey: String,
    val subcategoryDisplayName: String,
    val progressionDifficulty: DifficultyLevel,
    val catalogDifficulty: DifficultyLevel,
    val difficultyValidated: Boolean,
    val treeTier: Int,
    val branchKey: String,
    val branchLabel: String,
    val branchOrder: Int,
    val primaryPlacement: Boolean,
    val equipment: String,
    val targetMuscles: String,
    val primaryMuscles: List<CanonicalMuscleId>,
    val secondaryMuscles: List<CanonicalMuscleId>,
    val imageUrl: String?,
    val videoUrl: String?,
    val hasMedia: Boolean,
    val recommendedSets: Int?,
    val recommendedReps: String?,
    val recommendedRestSeconds: Int?,
    val masteryCriteria: MasteryCriteria?,
    val progress: ExerciseNodeProgress?,
    val needsManualReview: Boolean,
    val reviewNotes: String?
)

data class ExerciseProgressionEdge(
    val edgeId: Long,
    val sourceExerciseId: Long,
    val sourceExerciseCode: String,
    val sourceExerciseName: String,
    val targetExerciseId: Long,
    val targetExerciseCode: String,
    val targetExerciseName: String,
    val trainingType: ExerciseTreeCategoryType,
    val relationType: ProgressionRelationType,
    val branchLabel: String,
    val notes: String,
    val displayOrder: Int
)

data class ExerciseTreeMissingNode(
    val id: Long,
    val trainingType: ExerciseTreeCategoryType,
    val subcategoryKey: String,
    val branchKey: String,
    val suggestedName: String,
    val targetDifficulty: DifficultyLevel,
    val afterExerciseCode: String?,
    val beforeExerciseCode: String?,
    val reason: String
)

data class ExerciseTree(
    val trainingType: ExerciseTreeCategoryType,
    val subcategoryKey: String?,
    val subcategoryDisplayName: String?,
    val totalServerExercises: Int,
    val treeExerciseCount: Int,
    val filteredExerciseCount: Int,
    val categories: List<ExerciseTreeCategorySummary>,
    val nodes: List<ExerciseTreeNode>,
    val edges: List<ExerciseProgressionEdge>,
    val missingNodes: List<ExerciseTreeMissingNode>
)

data class ExerciseProgressionLink(
    val edgeId: Long,
    val exerciseId: Long,
    val code: String,
    val name: String,
    val difficulty: DifficultyLevel,
    val trainingType: ExerciseTreeCategoryType,
    val subcategoryKey: String?,
    val relationType: ProgressionRelationType,
    val branchLabel: String,
    val notes: String,
    val progressStatus: ExerciseNodeProgressStatus?
)

data class ExercisePlacement(
    val nodeId: Long,
    val trainingType: ExerciseTreeCategoryType,
    val subcategoryKey: String,
    val subcategoryDisplayName: String,
    val progressionDifficulty: DifficultyLevel,
    val branchKey: String,
    val branchLabel: String,
    val primaryPlacement: Boolean
)

data class ExerciseTreeExerciseDetail(
    val nodeId: Long?,
    val exerciseId: Long,
    val code: String,
    val name: String,
    val exerciseTrainingType: ExerciseTrainingType,
    val exerciseCategory: ExerciseCategory,
    val treeCategory: ExerciseTreeCategoryType,
    val subcategoryKey: String?,
    val subcategoryDisplayName: String?,
    val catalogDifficulty: DifficultyLevel,
    val progressionDifficulty: DifficultyLevel,
    val difficultyValidated: Boolean,
    val branchKey: String?,
    val branchLabel: String?,
    val description: String,
    val instructions: String,
    val equipment: String,
    val targetMuscles: String,
    val secondaryMusclesText: String,
    val primaryMuscles: List<CanonicalMuscleId>,
    val secondaryMuscles: List<CanonicalMuscleId>,
    val mediaItems: List<ExerciseMedia>,
    val recommendedSets: Int?,
    val recommendedReps: String?,
    val recommendedRestSeconds: Int?,
    val commonMistakes: String,
    val safetyConsiderations: String,
    val progressionNotes: String,
    val videoAnalysisSupported: Boolean,
    val masteryCriteria: MasteryCriteria?,
    val progress: ExerciseNodeProgress?,
    val previousProgressions: List<ExerciseProgressionLink>,
    val nextProgressions: List<ExerciseProgressionLink>,
    val alternativeProgressions: List<ExerciseProgressionLink>,
    val regressions: List<ExerciseProgressionLink>,
    val relatedSkills: List<ExerciseProgressionLink>,
    val prerequisites: List<ExerciseProgressionLink>,
    val placements: List<ExercisePlacement>,
    val aiPromptSuggestions: List<String>,
    val needsManualReview: Boolean,
    val reviewNotes: String?
)

data class ExerciseTreeUserProgress(
    val userId: Long,
    val totalTrackedExercises: Int,
    val masteredCount: Int,
    val inProgressCount: Int,
    val availableCount: Int,
    val lockedCount: Int,
    val progressByExerciseId: Map<Long, ExerciseNodeProgress>
)

data class AdminExerciseTreeAuditItem(
    val exerciseId: Long,
    val nodeId: Long?,
    val code: String,
    val name: String,
    val status: String,
    val active: Boolean,
    val catalogDifficulty: DifficultyLevel,
    val progressionDifficulty: DifficultyLevel?,
    val trainingType: String?,
    val subcategoryKey: String?,
    val missingFields: List<String>,
    val reviewNotes: String?
)

data class AdminExerciseTreeAudit(
    val totalExistingExercises: Int,
    val publishedExercises: Int,
    val nonPublishedOrInactiveExercises: Int,
    val exercisesClassified: Int,
    val exercisesUnclassified: Int,
    val exercisesMissingMetadataCount: Int,
    val exercisesWithoutRelationshipsCount: Int,
    val exercisesRequiringManualReviewCount: Int,
    val totalProgressionEdges: Int,
    val missingProgressionNodesCount: Int,
    val exercisesMissingMetadata: List<AdminExerciseTreeAuditItem>,
    val exercisesWithoutRelationships: List<AdminExerciseTreeAuditItem>,
    val exercisesRequiringManualReview: List<AdminExerciseTreeAuditItem>,
    val missingProgressionNodes: List<ExerciseTreeMissingNode>
)

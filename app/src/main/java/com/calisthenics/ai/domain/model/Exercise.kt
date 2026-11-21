package com.calisthenics.ai.domain.model

data class Exercise(
    val id: Long,
    val name: String,
    val code: String,
    val category: ExerciseCategory,
    val difficulty: DifficultyLevel,
    val description: String,
    val targetMuscles: String,
    val instructions: String,
    val mediaItems: List<ExerciseMedia> = emptyList(),
    val secondaryMusclesText: String = "",
    val primaryMuscles: List<CanonicalMuscleId> = emptyList(),
    val secondaryMuscles: List<CanonicalMuscleId> = emptyList(),
    val trainingType: ExerciseTrainingType = ExerciseTrainingType.CALISTHENICS,
    val subcategory: String = "",
    val skillCodes: List<String> = emptyList(),
    val skillNames: List<String> = emptyList(),
    val progressionLevel: String = "",
    val equipment: String = "",
    val recommendedSets: Int? = null,
    val recommendedReps: String? = null,
    val recommendedRestSeconds: Int? = null,
    val commonMistakes: String = "",
    val safetyConsiderations: String = "",
    val progressionNotes: String = "",
    val videoAnalysisSupported: Boolean = false
) {
    val muscleProfile: ExerciseMuscleProfile
        get() = if (primaryMuscles.isNotEmpty() || secondaryMuscles.isNotEmpty()) {
            ExerciseMuscleProfile.normalize(primaryMuscles, secondaryMuscles)
        } else {
            CanonicalMuscleId.resolveFromLegacyText(
                targetMuscles = targetMuscles,
                secondaryMuscles = secondaryMusclesText.ifBlank { null },
                exerciseCode = code,
                category = category
            )
        }
}

enum class ExerciseMediaType {
    IMAGE,
    VIDEO
}

data class ExerciseMedia(
    val type: ExerciseMediaType,
    val url: String,
    val thumbnailUrl: String? = null,
    val displayOrder: Int = 0
)

data class Progression(
    val id: Long,
    val name: String,
    val code: String,
    val difficulty: DifficultyLevel,
    val description: String,
    val targetMuscles: String,
    val instructions: String,
    val parentExerciseName: String
)

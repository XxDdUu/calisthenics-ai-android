package com.calisthenics.ai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ExerciseResponseDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String?,
    @SerializedName("code") val code: String?,
    @SerializedName("category") val category: String?,
    @SerializedName("difficulty") val difficulty: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("targetMuscles") val targetMuscles: String?,
    @SerializedName("instructions") val instructions: String?,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("videoUrl") val videoUrl: String? = null,
    @SerializedName("mediaItems") val mediaItems: List<ExerciseMediaResponseDto>? = null,
    @SerializedName("secondaryMuscles") val secondaryMuscles: String? = null,
    @SerializedName("primaryMuscles") val primaryMuscles: List<String>? = null,
    @SerializedName("primaryMuscleIds") val primaryMuscleIds: List<String>? = null,
    @SerializedName("secondaryMuscleIds") val secondaryMuscleIds: List<String>? = null,
    @SerializedName("muscleTargets") val muscleTargets: List<ExerciseMuscleTargetResponseDto>? = null,
    @SerializedName("trainingType") val trainingType: String? = null,
    @SerializedName("subcategory") val subcategory: String? = null,
    @SerializedName("skillCodes") val skillCodes: List<String>? = null,
    @SerializedName("skillNames") val skillNames: List<String>? = null,
    @SerializedName("progressionLevel") val progressionLevel: String? = null,
    @SerializedName("equipment") val equipment: String? = null,
    @SerializedName("recommendedSets") val recommendedSets: Int? = null,
    @SerializedName("recommendedReps") val recommendedReps: String? = null,
    @SerializedName("recommendedRestSeconds") val recommendedRestSeconds: Int? = null,
    @SerializedName("commonMistakes") val commonMistakes: String? = null,
    @SerializedName("safetyConsiderations") val safetyConsiderations: String? = null,
    @SerializedName("progressionNotes") val progressionNotes: String? = null,
    @SerializedName("videoAnalysisSupported") val videoAnalysisSupported: Boolean? = null
)

data class ExerciseMuscleTargetResponseDto(
    @SerializedName("muscleId") val muscleId: String? = null,
    @SerializedName("displayName") val displayName: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("region") val region: String? = null,
    @SerializedName("primaryView") val primaryView: String? = null
)

data class ExerciseMediaResponseDto(
    @SerializedName("type") val type: String?,
    @SerializedName("url") val url: String?,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String? = null,
    @SerializedName("displayOrder") val displayOrder: Int? = null
)

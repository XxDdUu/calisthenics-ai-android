package com.calisthenics.ai.data.remote.dto

data class CreateRecommendationPreviewRequestDto(
    val exerciseIds: List<Long>,
    val dayOfWeek: String,
    val sets: Int? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val restSeconds: Int? = null
)

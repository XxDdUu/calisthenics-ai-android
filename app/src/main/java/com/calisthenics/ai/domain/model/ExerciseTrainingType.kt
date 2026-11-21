package com.calisthenics.ai.domain.model

enum class ExerciseTrainingType(val displayName: String, val shortLabel: String) {
    CALISTHENICS("Calisthenics", "Calisthenics"),
    GYM("Gym / Weight Training", "Gym"),
    BOTH("Calisthenics & Gym", "Both");

    companion object {
        fun fromRaw(raw: String?): ExerciseTrainingType {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: CALISTHENICS
        }
    }
}

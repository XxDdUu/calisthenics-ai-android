package com.calisthenics.ai.ui.components

import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.MuscleRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSearchCatalogTest {

    private val pullUp = Exercise(
        id = 1L,
        name = "Weighted Pull-up",
        code = "weighted-pull-up",
        category = ExerciseCategory.PULL,
        difficulty = DifficultyLevel.INTERMEDIATE,
        description = "Weighted vertical pull",
        targetMuscles = "Lats, Biceps",
        instructions = "Pull chin over bar",
        primaryMuscles = listOf(CanonicalMuscleId.LATISSIMUS_DORSI),
        secondaryMuscles = listOf(CanonicalMuscleId.BICEPS)
    )

    private val planchePushUp = Exercise(
        id = 2L,
        name = "Planche Push-up",
        code = "planche-push-up",
        category = ExerciseCategory.PUSH,
        difficulty = DifficultyLevel.ELITE,
        description = "Straight-arm strength push",
        targetMuscles = "Shoulders, Chest",
        instructions = "Lean forward and press",
        primaryMuscles = listOf(CanonicalMuscleId.FRONT_DELTOIDS),
        secondaryMuscles = listOf(CanonicalMuscleId.CHEST, CanonicalMuscleId.TRICEPS)
    )

    private val pistolSquat = Exercise(
        id = 3L,
        name = "Pistol Squat",
        code = "pistol-squat",
        category = ExerciseCategory.LEGS,
        difficulty = DifficultyLevel.INTERMEDIATE,
        description = "Single leg squat",
        targetMuscles = "Quads, Glutes",
        instructions = "Squat on one leg",
        primaryMuscles = listOf(CanonicalMuscleId.QUADRICEPS),
        secondaryMuscles = listOf(CanonicalMuscleId.GLUTES)
    )

    private val catalog = listOf(pullUp, planchePushUp, pistolSquat)

    @Test
    fun blankQueryReturnsAllExercises() {
        val result = filterCatalogExercises(catalog, searchQuery = "   ")
        assertEquals(3, result.size)
    }

    @Test
    fun filtersDynamicallyByNameCaseInsensitive() {
        val result = filterCatalogExercises(catalog, searchQuery = "planche")
        assertEquals(listOf(planchePushUp), result)
    }

    @Test
    fun filtersByTargetOrCanonicalMuscleName() {
        val result = filterCatalogExercises(catalog, searchQuery = "lats")
        assertEquals(listOf(pullUp), result)
    }

    @Test
    fun filtersByCategoryAndRegion() {
        val pushOnly = filterCatalogExercises(
            exercises = catalog,
            searchQuery = "",
            selectedCategory = ExerciseCategory.PUSH
        )
        assertEquals(listOf(planchePushUp), pushOnly)

        val lowerBody = filterCatalogExercises(
            exercises = catalog,
            searchQuery = "",
            selectedRegionFilter = MuscleRegion.LOWER_BODY
        )
        assertEquals(listOf(pistolSquat), lowerBody)
    }

    @Test
    fun returnsEmptyListWhenNoMatch() {
        val result = filterCatalogExercises(catalog, searchQuery = "nonexistent-exercise-xyz")
        assertTrue(result.isEmpty())
    }
}

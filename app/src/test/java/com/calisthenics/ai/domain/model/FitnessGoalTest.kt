package com.calisthenics.ai.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FitnessGoalTest {

    @Test
    fun `fromApi parses enum names display titles and quoted values`() {
        assertEquals(FitnessGoal.BUILD_MUSCLE_STRENGTH, FitnessGoal.fromApi("BUILD_MUSCLE_STRENGTH"))
        assertEquals(FitnessGoal.BUILD_MUSCLE_STRENGTH, FitnessGoal.fromApi(" \"Build muscle & strength\" "))
        assertEquals(FitnessGoal.LEARN_CALISTHENICS_SKILLS, FitnessGoal.fromApi("LEARN_CALISTHENICS_SKILLS"))
        assertEquals(FitnessGoal.DEVELOP_GLUTES_LOWER_BODY, FitnessGoal.fromApi("Develop glutes and lower body"))
        assertEquals(FitnessGoal.IMPROVE_FLEXIBILITY, FitnessGoal.fromApi("Improve flexibility & mobility"))
        assertEquals(FitnessGoal.LOSE_FAT_CONDITIONING, FitnessGoal.fromApi("Lose fat & improve conditioning"))
        assertEquals(FitnessGoal.IMPROVE_GENERAL_FITNESS, FitnessGoal.fromApi("Improve general fitness"))
        assertNull(FitnessGoal.fromApi("UNKNOWN_GOAL"))
    }

    @Test
    fun `parseGoals deduplicates and supports json csv and legacy comma formats`() {
        val json = """["BUILD_MUSCLE_STRENGTH", "DEVELOP_GLUTES_LOWER_BODY", "BUILD_MUSCLE_STRENGTH"]"""
        assertEquals(
            listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH, FitnessGoal.DEVELOP_GLUTES_LOWER_BODY),
            FitnessGoal.parseGoals(json)
        )

        val csvDisplay = "Learn calisthenics skills, Improve flexibility & mobility"
        assertEquals(
            listOf(FitnessGoal.LEARN_CALISTHENICS_SKILLS, FitnessGoal.IMPROVE_FLEXIBILITY),
            FitnessGoal.parseGoals(csvDisplay)
        )
    }

    @Test
    fun `recommendedSplit chooses goal appropriate split defaults`() {
        assertEquals("UPPER_LOWER", FitnessGoal.recommendedSplit(listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH)))
        assertEquals("FULL_BODY", FitnessGoal.recommendedSplit(listOf(FitnessGoal.IMPROVE_GENERAL_FITNESS)))
        assertEquals("FULL_BODY", FitnessGoal.recommendedSplit(listOf(FitnessGoal.LOSE_FAT_CONDITIONING)))
        assertEquals("CUSTOM", FitnessGoal.recommendedSplit(listOf(FitnessGoal.DEVELOP_GLUTES_LOWER_BODY)))
        assertEquals("CUSTOM", FitnessGoal.recommendedSplit(listOf(FitnessGoal.LEARN_CALISTHENICS_SKILLS)))
        assertEquals("CUSTOM", FitnessGoal.recommendedSplit(listOf(FitnessGoal.IMPROVE_FLEXIBILITY)))
        assertEquals(
            "CUSTOM",
            FitnessGoal.recommendedSplit(
                listOf(FitnessGoal.BUILD_MUSCLE_STRENGTH, FitnessGoal.IMPROVE_FLEXIBILITY)
            )
        )
    }

    @Test
    fun `buildWorkoutGenerationPrompt embeds structured json avoids assuming skills and sanitizes stray day tokens`() {
        val prompt = FitnessGoal.buildWorkoutGenerationPrompt(
            goals = listOf(FitnessGoal.DEVELOP_GLUTES_LOWER_BODY, FitnessGoal.IMPROVE_FLEXIBILITY),
            trainingStyle = TrainingStyle.GYM,
            experienceLevel = "BEGINNER",
            preferredFrequency = "3-4 days/week",
            equipmentAndInterests = "Resistance bands, mat, 10-day challenge background, Training style: Hybrid",
            trainingExperience = "30 days consistent home workouts"
        )

        assertTrue(prompt.contains("\"fitnessGoals\""))
        assertTrue(prompt.contains("\"DEVELOP_GLUTES_LOWER_BODY\""))
        assertTrue(prompt.contains("\"IMPROVE_FLEXIBILITY\""))
        assertTrue(prompt.contains("\"trainingStyle\": \"GYM\""))
        assertTrue(prompt.contains("4-day/week"))
        assertTrue(prompt.contains("Do NOT assume the user wants advanced calisthenics isometric skills"))
        assertTrue(prompt.contains("Synthesize all selected goals into a single cohesive, balanced weekly program"))
        assertTrue(prompt.contains("Gym"))
        assertFalse(prompt.contains("30 days"))
        assertFalse(prompt.contains("10-day"))
        assertFalse(prompt.contains("Training style: Hybrid"))
        assertTrue(prompt.length <= 1950)
    }

    @Test
    fun `buildWorkoutGenerationPrompt omits trainingStyle when skipped and instructs planner to infer`() {
        val prompt = FitnessGoal.buildWorkoutGenerationPrompt(
            goals = listOf(FitnessGoal.LEARN_CALISTHENICS_SKILLS),
            trainingStyle = null,
            experienceLevel = "BEGINNER"
        )

        assertTrue(prompt.contains("\"LEARN_CALISTHENICS_SKILLS\""))
        assertFalse(prompt.contains("\"trainingStyle\""))
        assertTrue(prompt.contains("Not specified; infer a suitable approach"))
        assertTrue(prompt.contains("Experience/Skill Level: BEGINNER"))
        assertFalse(prompt.contains("Do NOT assume the user wants advanced calisthenics isometric skills"))
    }

    @Test
    fun `TrainingStyle parses extracts merges and strips profile tags safely`() {
        assertEquals(TrainingStyle.CALISTHENICS, TrainingStyle.fromApi("calisthenics"))
        assertEquals(TrainingStyle.GYM, TrainingStyle.fromApi("\"GYM\""))
        assertEquals(TrainingStyle.HYBRID, TrainingStyle.fromApi("hybrid"))
        assertNull(TrainingStyle.fromApi("CROSSFIT"))

        val merged = TrainingStyle.mergeIntoTrainingInterests("Pull-up bar, resistance bands", TrainingStyle.HYBRID)
        assertEquals("Pull-up bar, resistance bands, Training style: Hybrid", merged)
        assertEquals(TrainingStyle.HYBRID, TrainingStyle.extractFromProfileText(merged))

        val replaced = TrainingStyle.mergeIntoTrainingInterests(merged, TrainingStyle.GYM)
        assertEquals("Pull-up bar, resistance bands, Training style: Gym", replaced)
        assertEquals(TrainingStyle.GYM, TrainingStyle.extractFromProfileText(replaced))
        assertEquals("Pull-up bar, resistance bands", TrainingStyle.stripStyleTag(replaced))

        // Skipping trainingStyle (null) does not fabricate or strip unrelated interests
        assertEquals(
            "Pull-up bar, resistance bands",
            TrainingStyle.mergeIntoTrainingInterests("Pull-up bar, resistance bands", null)
        )
        assertNull(TrainingStyle.mergeIntoTrainingInterests(null, null))
    }
}

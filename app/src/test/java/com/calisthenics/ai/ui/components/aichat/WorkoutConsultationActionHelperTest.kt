package com.calisthenics.ai.ui.components.aichat

import com.calisthenics.ai.domain.model.AiActionCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutConsultationActionHelperTest {

    @Test
    fun `buildRecommendationActions generates dynamic button per undertrained muscle`() {
        val card = AiActionCard.WorkoutConsultation(
            balanceScore = 62,
            undertrainedMuscles = listOf(
                "Hamstrings",
                "Rear Deltoids",
                "Hip Adductors",
                "Transverse Abdominis"
            ),
            suggestedActionPrompt = "Recommend exercises for Hamstrings and Rear Deltoids"
        )

        val actions = WorkoutConsultationActionHelper.buildRecommendationActions(card)

        assertEquals(4, actions.size)
        assertEquals("Recommend exercise for Hamstrings", actions[0].label)
        assertEquals("Hamstrings", actions[0].targetMuscleGroup)
        assertEquals("Recommend exercise for Hamstrings for my current routine", actions[0].prompt)
        assertEquals("muscle:hamstrings", actions[0].key)

        assertEquals("Recommend exercise for Rear Deltoids", actions[1].label)
        assertEquals("Rear Deltoids", actions[1].targetMuscleGroup)

        assertEquals("Recommend exercise for Hip Adductors", actions[2].label)
        assertEquals("Hip Adductors", actions[2].targetMuscleGroup)

        assertEquals("Recommend exercise for Transverse Abdominis", actions[3].label)
        assertEquals("Transverse Abdominis", actions[3].targetMuscleGroup)
    }

    @Test
    fun `buildRecommendationActions deduplicates case insensitively and strips low prefix`() {
        val card = AiActionCard.WorkoutConsultation(
            undertrainedMuscles = listOf("Low: Hamstrings", "hamstrings", "  Glutes ")
        )

        val actions = WorkoutConsultationActionHelper.buildRecommendationActions(card)

        assertEquals(2, actions.size)
        assertEquals(listOf("Hamstrings", "Glutes"), actions.map { it.targetMuscleGroup })
    }

    @Test
    fun `buildRecommendationActions falls back to suggestedActionPrompt when undertrainedMuscles empty`() {
        val card = AiActionCard.WorkoutConsultation(
            undertrainedMuscles = emptyList(),
            suggestedActionPrompt = "Recommend exercises for Glutes and Hamstrings to address low volume."
        )

        val actions = WorkoutConsultationActionHelper.buildRecommendationActions(card)

        assertEquals(2, actions.size)
        assertEquals("Recommend exercise for Glutes", actions[0].label)
        assertEquals("Glutes", actions[0].targetMuscleGroup)
        assertEquals("Recommend exercise for Hamstrings", actions[1].label)
        assertEquals("Hamstrings", actions[1].targetMuscleGroup)
    }

    @Test
    fun `buildRecommendationActions appends general non-muscle suggested prompt`() {
        val card = AiActionCard.WorkoutConsultation(
            undertrainedMuscles = listOf("Hamstrings"),
            suggestedActionPrompt = "Create a 4-day calisthenics routine with balanced volume."
        )

        val actions = WorkoutConsultationActionHelper.buildRecommendationActions(card)

        assertEquals(2, actions.size)
        assertEquals("Hamstrings", actions[0].targetMuscleGroup)
        assertEquals("Create a 4-day calisthenics routine with balanced volume.", actions[1].label)
        assertNull(actions[1].targetMuscleGroup)
        assertEquals(
            "prompt:Create a 4-day calisthenics routine with balanced volume.",
            actions[1].key
        )
    }

    @Test
    fun `extractMarkdownRecommendationActions extracts targets and ignores fenced code blocks`() {
        val markdown = """
            Your workout routine is **unbalanced**.
            ```text
            Recommend exercise for FakeCodeBlockMuscle
            ```
            - Recommend exercise for Rear Deltoids
            - **Recommend exercises for Calves & Soleus**
        """.trimIndent()

        val actions = WorkoutConsultationActionHelper.extractMarkdownRecommendationActions(markdown)

        assertEquals(listOf("Rear Deltoids", "Calves", "Soleus"), actions.map { it.targetMuscleGroup })
        assertEquals(
            listOf(
                "Recommend exercise for Rear Deltoids",
                "Recommend exercise for Calves",
                "Recommend exercise for Soleus"
            ),
            actions.map { it.label }
        )
    }

    @Test
    fun `extractTargetMuscleGroup handles raw names and recommend prompts`() {
        assertEquals("Hamstrings", WorkoutConsultationActionHelper.extractTargetMuscleGroup("Hamstrings"))
        assertEquals(
            "Posterior Tibialis",
            WorkoutConsultationActionHelper.extractTargetMuscleGroup("Low: Posterior Tibialis")
        )
        assertEquals(
            "Quadriceps",
            WorkoutConsultationActionHelper.extractTargetMuscleGroup(
                "Recommend exercise for Quadriceps for my current routine"
            )
        )
        assertNull(WorkoutConsultationActionHelper.extractTargetMuscleGroup("   "))
    }
}

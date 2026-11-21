package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.dto.AiMessageDto
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.WorkoutPlanOperationType
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatMapperTest {

    @Test
    fun parsesWorkoutPlanChangePreviewMetadataIntoStructuredDomainCard() {
        val metadata = """
            {
              "type": "WORKOUT_PLAN_CHANGE_PREVIEW",
              "toolName": "move_exercise_between_days",
              "mutated": false,
              "previewId": "uuid-preview-1",
              "status": "PENDING",
              "supersedesPreviewId": "uuid-preview-0",
              "preview": {
                "previewId": "uuid-preview-1",
                "conversationId": 10,
                "workoutPlanId": 50,
                "workoutPlanName": "Push Pull Skills",
                "status": "PENDING",
                "revision": 2,
                "explanation": "Move Front Lever Raises from Monday to Tuesday and update to 4 sets × 10 reps · Rest 90s.",
                "operations": [
                  {
                    "operationType": "MOVE_EXERCISE",
                    "sourceDayId": 501,
                    "sourceDayOfWeek": "MONDAY",
                    "destinationDayId": 502,
                    "destinationDayOfWeek": "TUESDAY",
                    "workoutPlanExerciseId": 901,
                    "exerciseId": 100,
                    "exerciseName": "Front Lever Raises",
                    "previousValues": {"sets": 3, "reps": 10, "restSeconds": 90},
                    "proposedValues": {"sets": 4, "reps": 10, "restSeconds": 90}
                  }
                ],
                "affectedDays": [
                  {
                    "dayId": 501,
                    "dayOfWeek": "MONDAY",
                    "dayTitle": "Monday — PUSH",
                    "changes": [
                      {
                        "badge": "REMOVE",
                        "operationType": "MOVE_EXERCISE",
                        "exerciseId": 100,
                        "exerciseName": "Front Lever Raises",
                        "previousSummary": "3 sets × 10 reps · Rest 90s",
                        "detailText": "Moved to Tuesday"
                      }
                    ]
                  },
                  {
                    "dayId": 502,
                    "dayOfWeek": "TUESDAY",
                    "dayTitle": "Tuesday — PULL",
                    "changes": [
                      {
                        "badge": "ADD",
                        "operationType": "MOVE_EXERCISE",
                        "exerciseId": 100,
                        "exerciseName": "Front Lever Raises",
                        "previousSummary": "3 sets × 10 reps · Rest 90s",
                        "proposedSummary": "4 sets × 10 reps · Rest 90s",
                        "detailText": "Moved from Monday"
                      }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val msg = AiMessageDto(
            id = 42L,
            conversationId = 10L,
            role = "assistant",
            content = "### Workout Plan Preview",
            intent = "WORKOUT_PLAN_PREVIEW",
            metadata = metadata
        ).toDomain()

        val card = msg.actionCard as? AiActionCard.WorkoutPlanChangePreviewCard
        assertNotNull(card)
        val preview = card!!.preview
        assertEquals("uuid-preview-1", preview.previewId)
        assertEquals("uuid-preview-0", preview.supersedesPreviewId)
        assertEquals(WorkoutPlanPreviewStatus.PENDING, preview.status)
        assertEquals(2, preview.revision)
        assertEquals(2, preview.affectedDays.size)
        assertEquals("Monday — PUSH", preview.affectedDays[0].dayTitle)
        assertEquals("REMOVE", preview.affectedDays[0].changes[0].badge)
        assertEquals("Tuesday — PULL", preview.affectedDays[1].dayTitle)
        assertEquals("ADD", preview.affectedDays[1].changes[0].badge)
        assertEquals(WorkoutPlanOperationType.MOVE_EXERCISE, preview.operations[0].operationType)
        assertEquals(501L, preview.operations[0].sourceDayId)
        assertEquals(502L, preview.operations[0].destinationDayId)
        assertEquals(4, preview.operations[0].proposedValues?.sets)
    }

    @Test
    fun parsesWorkoutPlanUpdatedWithPreviewIdAndVerifiedFlag() {
        val metadata = """
            {
              "type": "WORKOUT_PLAN_UPDATED",
              "mutated": true,
              "verified": true,
              "previewId": "uuid-preview-1",
              "dayOfWeek": "TUESDAY",
              "sourceDayOfWeek": "MONDAY",
              "movedExercise": "Front Lever Raises"
            }
        """.trimIndent()

        val card = parseActionCard(metadata) as? AiActionCard.WorkoutPlanUpdated
        assertNotNull(card)
        assertTrue(card!!.mutated)
        assertTrue(card.verified)
        assertEquals("uuid-preview-1", card.previewId)
        assertEquals("Front Lever Raises", card.movedExercise)
    }

    @Test
    fun parsesWorkoutPlanPreviewCancelledMetadata() {
        val metadata = """
            {
              "type": "WORKOUT_PLAN_PREVIEW_CANCELLED",
              "previewId": "uuid-preview-2",
              "status": "CANCELLED",
              "code": "CANCELLED",
              "mutated": false
            }
        """.trimIndent()

        val card = parseActionCard(metadata) as? AiActionCard.WorkoutPlanPreviewCancelled
        assertNotNull(card)
        assertEquals("uuid-preview-2", card!!.previewId)
        assertEquals(WorkoutPlanPreviewStatus.CANCELLED, card.status)
        assertFalse(card.code.isNullOrBlank())
    }

    @Test
    fun parsesExerciseRecommendationsMetadataWithMusclesAndWarnings() {
        val metadata = """
            {
              "type": "EXERCISE_RECOMMENDATIONS",
              "readOnly": true,
              "mutated": false,
              "focusLabel": "Lower Body & Legs",
              "suggestedDayOfWeek": "WEDNESDAY",
              "suggestedDayLabel": "Wednesday — Leg Day",
              "undertrainedMuscles": [
                { "muscleId": "hamstrings", "displayName": "Hamstrings", "weeklySets": 1.5, "daySets": 0.0, "reason": "0 direct sets" }
              ],
              "availablePlanDays": [
                { "dayOfWeek": "WEDNESDAY", "dayTitle": "Wednesday — Leg Day", "sessionType": "LOWER", "restDay": false, "exerciseCount": 2 }
              ],
              "planWarnings": ["Monitor hamstring soreness cleanly."],
              "recommendations": [
                {
                  "exerciseId": 42,
                  "name": "Bulgarian Split Squat",
                  "category": "LEGS",
                  "difficulty": "INTERMEDIATE",
                  "primaryMuscleIds": ["quadriceps", "glutes"],
                  "secondaryMuscleIds": ["hamstrings"],
                  "recommendedSets": 4,
                  "recommendedReps": 10,
                  "recommendedRestSeconds": 75,
                  "prescriptionSummary": "4 sets × 10 reps · Rest 75s",
                  "equipment": "Bench",
                  "imageUrl": "https://cdn.example.com/bss.jpg",
                  "rationale": "Builds unilateral lower-body stability."
                }
              ]
            }
        """.trimIndent()

        val card = parseActionCard(metadata) as? AiActionCard.ExerciseRecommendations
        assertNotNull(card)
        assertEquals("Lower Body & Legs", card!!.focusLabel)
        assertEquals("WEDNESDAY", card.suggestedDayOfWeek)
        assertEquals(1, card.undertrainedMuscles.size)
        assertEquals("Hamstrings", card.undertrainedMuscles[0].displayName)
        assertEquals(1, card.recommendations.size)
        val rec = card.recommendations[0]
        assertEquals(42L, rec.exerciseId)
        assertEquals("Bulgarian Split Squat", rec.name)
        assertEquals("https://cdn.example.com/bss.jpg", rec.imageUrl)
        val profile = rec.toMuscleProfile()
        assertFalse(profile.isEmpty)
        assertTrue(profile.primaryMuscles.any { it.id == "quadriceps" })
        assertTrue(profile.secondaryMuscles.any { it.id == "hamstrings" })
    }

    @Test
    fun parsesMalformedAndNullOptionalRecommendationFieldsWithoutCrashing() {
        val malformed = """
            {
              "type": "EXERCISE_RECOMMENDATIONS",
              "undertrainedMuscles": null,
              "availablePlanDays": [null],
              "planWarnings": [null, "Check volume"],
              "recommendations": [
                { "exerciseId": 0, "name": "Invalid Zero Id" },
                { "exerciseId": 99, "name": "" },
                {
                  "exerciseId": 55,
                  "name": "Nordic Curl",
                  "primaryMuscleIds": null,
                  "secondaryMuscleIds": [null, "calves"]
                }
              ]
            }
        """.trimIndent()

        val card = parseActionCard(malformed) as? AiActionCard.ExerciseRecommendations
        assertNotNull(card)
        assertTrue(card!!.undertrainedMuscles.isEmpty())
        assertTrue(card.availablePlanDays.isEmpty())
        assertEquals(listOf("Check volume"), card.planWarnings)
        assertEquals(1, card.recommendations.size)
        assertEquals(55L, card.recommendations[0].exerciseId)
        assertTrue(card.recommendations[0].primaryMuscleIds.isEmpty())
        assertEquals(listOf("calves"), card.recommendations[0].secondaryMuscleIds)
    }

    @Test
    fun parsesWorkoutConsultationMetadata() {
        val metadata = """
            {
              "type": "WORKOUT_CONSULTATION",
              "focusArea": "Wednesday — Leg Day",
              "balanceScore": 74,
              "findings": [
                { "severity": "WARNING", "title": "Low Hamstrings", "detail": "Add hip hinge work." }
              ],
              "undertrainedMuscles": ["Hamstrings"],
              "overloadedMuscles": [],
              "suggestedActionPrompt": "Recommend exercises for Hamstrings"
            }
        """.trimIndent()

        val card = parseActionCard(metadata) as? AiActionCard.WorkoutConsultation
        assertNotNull(card)
        assertEquals(74, card!!.balanceScore)
        assertEquals(1, card.findings.size)
        assertEquals("WARNING", card.findings[0].severity)
        assertEquals(listOf("Hamstrings"), card.undertrainedMuscles)
    }

    @Test
    fun parsesInformationalRecommendationFlagAndLeavesExerciseListCardNull() {
        val infoRecMeta = """
            {
              "type": "EXERCISE_RECOMMENDATIONS",
              "informationalOnly": true,
              "focusLabel": "Handstand Push-Up Exercises",
              "recommendations": [
                { "exerciseId": 10, "name": "Pike Push-Up" }
              ]
            }
        """.trimIndent()
        val infoCard = parseActionCard(infoRecMeta) as? AiActionCard.ExerciseRecommendations
        assertNotNull(infoCard)
        assertTrue(infoCard!!.informationalOnly)
        assertNull(infoCard.suggestedDayOfWeek)
        assertTrue(infoCard.undertrainedMuscles.isEmpty())

        val exerciseListMeta = """
            {
              "type": "EXERCISE_LIST",
              "focusLabel": "Leg Exercises",
              "exercises": [ { "exerciseId": 1, "name": "Bodyweight Squat" } ]
            }
        """.trimIndent()
        assertNull(parseActionCard(exerciseListMeta))
    }
}

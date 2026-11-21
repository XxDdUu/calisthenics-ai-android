package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.api.ErrorCategory
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.data.remote.api.ResponseMappingException
import com.calisthenics.ai.data.remote.api.ResponseParsingException
import com.calisthenics.ai.data.remote.dto.AdminAiChatResponseDto
import com.calisthenics.ai.data.remote.dto.AiWorkoutPlanPreviewDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanChangePreviewDto
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.stream.MalformedJsonException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.EOFException
import java.net.SocketTimeoutException

/**
 * Regression suite proving Gson deserialization of JSON payloads containing null or omitted
 * collections no longer triggers Kotlin's `collectionSizeOrDefault` NPE, while still rejecting
 * semantically required missing fields with controlled [ResponseMappingException] errors.
 */
class AiNullCollectionRegressionTest {

    private val gson = Gson()

    @Test
    fun `gson null optional collections on AdminAiChatResponseDto map cleanly for handstand push up prompt`() {
        val backendJson = """
            {
              "conversationId": 101,
              "conversationTitle": "Handstand Push-Up Drafts",
              "userMessage": {
                "id": 1,
                "conversationId": 101,
                "role": "user",
                "content": "generate 10 exercise for handstand push up"
              },
              "assistantMessage": {
                "id": 2,
                "conversationId": 101,
                "role": "assistant",
                "content": "Saved exercise drafts for Handstand Push-Up.",
                "intent": "EXERCISE_DRAFT_CREATION"
              },
              "intent": "EXERCISE_DRAFT_CREATION",
              "recommendations": null,
              "executedTools": [
                {
                  "toolName": "create_exercise_drafts",
                  "status": "EXECUTED",
                  "recordCount": 2
                }
              ],
              "matchedUsers": null,
              "activeCampaigns": null,
              "proCandidates": null,
              "createdExercises": [
                {
                  "id": 501,
                  "name": "Wall Handstand Push-Up",
                  "code": "WALL_HANDSTAND_PUSH_UP",
                  "category": "PUSH",
                  "difficulty": "ADVANCED",
                  "targetMuscles": "Anterior Deltoids, Triceps",
                  "equipment": "Wall",
                  "active": false,
                  "status": "DRAFT",
                  "origin": "AI_RECOMMENDED",
                  "mediaItems": null
                },
                null
              ],
              "bulkGenerationJob": {
                "id": 12,
                "jobUid": "BULK-HSPU",
                "status": "COMPLETED",
                "skippedDuplicateSamples": null
              },
              "trainingAnalytics": {
                "range": "LAST_30_DAYS",
                "mostPerformedExercises": null,
                "highestCompletionRateExercises": null,
                "skillFocusBreakdown": [
                  {
                    "skillName": "Handstand",
                    "existingExerciseCount": 2,
                    "missingProgressions": null
                  }
                ],
                "commonTrainingGoals": null,
                "topEngagedPrograms": null,
                "exerciseLibraryByCategory": null,
                "exerciseLibraryByDifficulty": null
              },
              "missingDataNotes": null,
              "suggestedFollowUps": null
            }
        """.trimIndent()

        val dto = gson.fromJson(backendJson, AdminAiChatResponseDto::class.java)
        val domain = dto.toDomain()

        assertEquals(101L, domain.conversationId)
        assertEquals("EXERCISE_DRAFT_CREATION", domain.intent)
        assertTrue(domain.recommendations.isEmpty())
        assertTrue(domain.matchedUsers.isEmpty())
        assertTrue(domain.activeCampaigns.isEmpty())
        assertTrue(domain.proCandidates.isEmpty())
        assertTrue(domain.missingDataNotes.isEmpty())
        assertTrue(domain.suggestedFollowUps.isEmpty())
        assertEquals(1, domain.createdExercises.size)
        assertEquals("Wall Handstand Push-Up", domain.createdExercises[0].name)
        assertTrue(domain.createdExercises[0].mediaItems.isEmpty())
        assertTrue(domain.bulkGenerationJob?.skippedDuplicateSamples?.isEmpty() == true)
        assertEquals("Handstand", domain.trainingAnalytics?.skillFocusBreakdown?.firstOrNull()?.skillName)
        assertTrue(domain.trainingAnalytics?.exerciseLibraryByCategory?.isEmpty() == true)
    }

    @Test
    fun `gson omitted optional collections map cleanly across planche front lever and equipment prompts`() {
        val minimalJson = """
            {
              "conversationId": 202,
              "assistantMessage": {
                "id": 10,
                "conversationId": 202,
                "role": "assistant",
                "content": "Generated gymnastic rings draft exercises."
              },
              "intent": "EXERCISE_DRAFT_CREATION",
              "createdExercises": [
                {
                  "id": 601,
                  "name": "Ring Dip",
                  "code": "RING_DIP",
                  "category": "PUSH",
                  "difficulty": "INTERMEDIATE",
                  "equipment": "Gymnastic Rings",
                  "active": false
                }
              ]
            }
        """.trimIndent()

        val domain = gson.fromJson(minimalJson, AdminAiChatResponseDto::class.java).toDomain()

        assertEquals(202L, domain.conversationId)
        assertEquals(1, domain.createdExercises.size)
        assertEquals("Gymnastic Rings", domain.createdExercises[0].equipment)
        assertTrue(domain.activeCampaigns.isEmpty())
        assertTrue(domain.proCandidates.isEmpty())
        assertTrue(domain.executedTools.isEmpty())
    }

    @Test(expected = ResponseMappingException::class)
    fun `missing semantically required assistantMessage raises controlled ResponseMappingException`() {
        val malformedJson = """{"conversationId": 303, "assistantMessage": null}"""
        val dto = gson.fromJson(malformedJson, AdminAiChatResponseDto::class.java)
        dto.toDomain()
    }

    @Test(expected = ResponseMappingException::class)
    fun `null semantically required sessions in AiWorkoutPlanPreviewDto raises ResponseMappingException`() {
        val malformedPlanJson = """{"planName": "Handstand Block", "sessions": null}"""
        val dto = gson.fromJson(malformedPlanJson, AiWorkoutPlanPreviewDto::class.java)
        dto.toDomain()
    }

    @Test(expected = ResponseMappingException::class)
    fun `null exercises on non-rest day in AiWorkoutPlanPreviewDto raises ResponseMappingException`() {
        val malformedDayJson = """
            {
              "planName": "Front Lever Block",
              "sessions": [
                { "dayOfWeek": "MONDAY", "title": "Pull Day", "restDay": false, "exercises": null }
              ]
            }
        """.trimIndent()
        val dto = gson.fromJson(malformedDayJson, AiWorkoutPlanPreviewDto::class.java)
        dto.toDomain()
    }

    @Test
    fun `null exercises on rest day in AiWorkoutPlanPreviewDto defaults safely to empty list`() {
        val validRestDayJson = """
            {
              "planName": "Planche Week",
              "sessions": [
                { "dayOfWeek": "SUNDAY", "title": "Recovery", "restDay": true, "exercises": null }
              ]
            }
        """.trimIndent()

        val domain = gson.fromJson(validRestDayJson, AiWorkoutPlanPreviewDto::class.java).toDomain()

        assertEquals(1, domain.sessions.size)
        assertTrue(domain.sessions[0].isRestDay)
        assertTrue(domain.sessions[0].exercises.isEmpty())
    }

    @Test
    fun `null collections on WorkoutPlanChangePreviewDto map safely`() {
        val previewJson = """
            {
              "previewId": "prev-1",
              "conversationId": 5,
              "workoutPlanId": 8,
              "operations": null,
              "affectedDays": [
                { "dayOfWeek": "MONDAY", "dayTitle": "Push", "changes": null }
              ]
            }
        """.trimIndent()

        val domain = gson.fromJson(previewJson, WorkoutPlanChangePreviewDto::class.java).toDomain()

        assertTrue(domain.operations.isEmpty())
        assertEquals(1, domain.affectedDays.size)
        assertTrue(domain.affectedDays[0].changes.isEmpty())
    }

    @Test
    fun `NetworkErrorParser separates API parsing mapping and network errors cleanly`() {
        val apiError = HttpException(Response.error<Unit>(503, """{"message":"Service busy"}""".toResponseBody("application/json".toMediaType())))
        val parsingSyntaxError = JsonSyntaxException("Expected BEGIN_OBJECT")
        val parsingMalformedError = MalformedJsonException("Unterminated array")
        val parsingEofError = EOFException("End of input")
        val mappingError = ResponseMappingException("AI workout plan response is missing workout sessions.", "sessions")
        val rawNpeFallback = NullPointerException("Parameter specified as non-null is null: method kotlin.collections.CollectionsKt__IterablesKt.collectionSizeOrDefault")
        val timeoutError = SocketTimeoutException("Read timed out")

        assertEquals(ErrorCategory.API, NetworkErrorParser.classifyError(apiError))
        assertEquals("Service busy", NetworkErrorParser.toUserMessage(apiError))

        assertEquals(ErrorCategory.PARSING, NetworkErrorParser.classifyError(parsingSyntaxError))
        assertEquals(ErrorCategory.PARSING, NetworkErrorParser.classifyError(parsingMalformedError))
        assertEquals(ErrorCategory.PARSING, NetworkErrorParser.classifyError(parsingEofError))

        assertEquals(ErrorCategory.MAPPING, NetworkErrorParser.classifyError(mappingError))
        assertEquals("AI workout plan response is missing workout sessions.", NetworkErrorParser.toUserMessage(mappingError))

        assertEquals(ErrorCategory.MAPPING, NetworkErrorParser.classifyError(rawNpeFallback))
        assertFalse(NetworkErrorParser.toUserMessage(rawNpeFallback).contains("collectionSizeOrDefault"))

        assertEquals(ErrorCategory.NETWORK, NetworkErrorParser.classifyError(timeoutError))
    }
}

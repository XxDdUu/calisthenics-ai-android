package com.calisthenics.ai.data.repository

import com.calisthenics.ai.data.remote.api.ErrorCategory
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.data.remote.api.ResponseMappingException
import com.calisthenics.ai.data.remote.api.ResponseParsingException
import com.calisthenics.ai.data.remote.datasource.RemoteAdminDataSource
import com.calisthenics.ai.data.remote.dto.AdminAiChatResponseDto
import com.calisthenics.ai.data.remote.dto.AdminAiMessageDto
import com.google.gson.Gson
import com.google.gson.stream.MalformedJsonException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException

class AdminRepositoryImplTest {

    private val remoteDataSource: RemoteAdminDataSource = mockk()
    private val repository = AdminRepositoryImpl.forTest(remoteDataSource, retryDelaysMs = listOf(0L, 0L))

    @Test
    fun `sendAdminAiChatIdempotent auto retries transient timeout and reuses identical idempotencyKey`() = runTest {
        val capturedKeys = mutableListOf<String?>()
        val responseDto = AdminAiChatResponseDto(
            conversationId = 55L,
            conversationTitle = "Admin Ops",
            userMessage = AdminAiMessageDto(1L, 55L, "USER", "Summarize activity", null, null),
            assistantMessage = AdminAiMessageDto(2L, 55L, "ASSISTANT", "Platform overview ready", "PLATFORM_OVERVIEW", null)
        )

        var callCount = 0
        coEvery {
            remoteDataSource.sendAdminAiChat(
                conversationId = any(),
                message = any(),
                range = any(),
                startDate = any(),
                endDate = any(),
                idempotencyKey = any()
            )
        } answers {
            capturedKeys += arg<String?>(5)
            callCount++
            if (callCount == 1) {
                throw SocketTimeoutException("First-request cold read timed out")
            }
            responseDto
        }

        val result = repository.sendAdminAiChatIdempotent(
            conversationId = null,
            message = "Summarize activity",
            range = "LAST_30_DAYS",
            idempotencyKey = "idem-first-msg-123"
        )

        assertTrue(result.isSuccess)
        assertEquals(55L, result.getOrThrow().conversationId)
        assertEquals(2, capturedKeys.size)
        assertEquals(listOf("idem-first-msg-123", "idem-first-msg-123"), capturedKeys)
    }

    @Test
    fun `sendAdminAiChatIdempotent does not retry non-transient 400 or 403 errors`() = runTest {
        val body = "forbidden".toResponseBody("text/plain".toMediaType())
        coEvery {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), any())
        } throws HttpException(Response.error<Unit>(403, body))

        val result = repository.sendAdminAiChatIdempotent(
            conversationId = null,
            message = "Summarize activity",
            idempotencyKey = "idem-403-no-retry"
        )

        assertTrue(result.isFailure)
        coVerify(exactly = 1) {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), "idem-403-no-retry")
        }
    }

    @Test
    fun `sendAdminAiChatIdempotent retries 503 service unavailable and succeeds cleanly`() = runTest {
        val body = "temporarily overloaded".toResponseBody("text/plain".toMediaType())
        val responseDto = AdminAiChatResponseDto(
            conversationId = 77L,
            conversationTitle = "Admin Ops",
            userMessage = AdminAiMessageDto(10L, 77L, "USER", "Hello", null, null),
            assistantMessage = AdminAiMessageDto(11L, 77L, "ASSISTANT", "Ready", "PLATFORM_OVERVIEW", null)
        )

        var attempt = 0
        coEvery {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), any())
        } answers {
            attempt++
            if (attempt <= 2) throw HttpException(Response.error<Unit>(503, body))
            responseDto
        }

        val result = repository.sendAdminAiChatIdempotent(
            conversationId = null,
            message = "Hello",
            idempotencyKey = "idem-503-retry"
        )

        assertTrue(result.isSuccess)
        coVerify(exactly = 3) {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), "idem-503-retry")
        }
    }

    @Test
    fun `sendAdminAiChatIdempotent handles real gson payload with null collections for handstand push up prompt`() = runTest {
        val jsonPayload = """
            {
              "conversationId": 88,
              "assistantMessage": {
                "id": 99,
                "conversationId": 88,
                "role": "assistant",
                "content": "Drafted handstand push-up progressions.",
                "intent": "EXERCISE_DRAFT_CREATION"
              },
              "intent": "EXERCISE_DRAFT_CREATION",
              "recommendations": null,
              "executedTools": null,
              "matchedUsers": null,
              "activeCampaigns": null,
              "proCandidates": null,
              "createdExercises": [
                {
                  "id": 120,
                  "name": "Wall Handstand Push-Up",
                  "code": "WALL_HANDSTAND_PUSH_UP",
                  "category": "PUSH",
                  "difficulty": "ADVANCED",
                  "active": false,
                  "mediaItems": null
                }
              ],
              "missingDataNotes": null,
              "suggestedFollowUps": null
            }
        """.trimIndent()
        val deserialized = Gson().fromJson(jsonPayload, AdminAiChatResponseDto::class.java)
        coEvery {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), any())
        } returns deserialized

        val result = repository.sendAdminAiChatIdempotent(
            conversationId = null,
            message = "generate 10 exercise for handstand push up",
            idempotencyKey = "hspu-10"
        )

        assertTrue(result.isSuccess)
        val domain = result.getOrThrow()
        assertEquals(88L, domain.conversationId)
        assertTrue(domain.activeCampaigns.isEmpty())
        assertTrue(domain.proCandidates.isEmpty())
        assertEquals(1, domain.createdExercises.size)
        assertEquals("Wall Handstand Push-Up", domain.createdExercises[0].name)
    }

    @Test
    fun `sendAdminAiChatIdempotent classifies MalformedJsonException as ResponseParsingException without retrying`() = runTest {
        coEvery {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), any())
        } throws MalformedJsonException("Truncated JSON")

        val result = repository.sendAdminAiChatIdempotent(
            conversationId = null,
            message = "generate 5 exercises for planche",
            idempotencyKey = "bad-json-1"
        )

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()!!
        assertTrue(error is ResponseParsingException)
        assertEquals(ErrorCategory.PARSING, NetworkErrorParser.classifyError(error))
        coVerify(exactly = 1) {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), "bad-json-1")
        }
    }

    @Test
    fun `sendAdminAiChatIdempotent classifies missing assistantMessage as ResponseMappingException`() = runTest {
        val malformedDto = Gson().fromJson("""{"conversationId": 88, "assistantMessage": null}""", AdminAiChatResponseDto::class.java)
        coEvery {
            remoteDataSource.sendAdminAiChat(any(), any(), any(), any(), any(), any())
        } returns malformedDto

        val result = repository.sendAdminAiChatIdempotent(
            conversationId = null,
            message = "generate 10 exercises for front lever",
            idempotencyKey = "missing-assistant-1"
        )

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()!!
        assertTrue(error is ResponseMappingException)
        assertEquals(ErrorCategory.MAPPING, NetworkErrorParser.classifyError(error))
    }
}

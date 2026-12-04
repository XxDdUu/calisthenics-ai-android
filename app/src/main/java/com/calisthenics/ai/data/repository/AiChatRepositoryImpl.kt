package com.calisthenics.ai.data.repository

import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.remote.api.CalisthenicsApi
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.data.remote.dto.CreateAiConversationRequestDto
import com.calisthenics.ai.data.remote.dto.SendAiMessageRequestDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanChangePreviewActionResponseDto
import com.calisthenics.ai.domain.model.AiConversationDetail
import com.calisthenics.ai.domain.model.AiConversationSummary
import com.calisthenics.ai.domain.model.AiMessage
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreviewActionResult
import com.calisthenics.ai.domain.repository.AiChatRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class AiChatRepositoryImpl @Inject constructor(
    private val api: CalisthenicsApi
) : AiChatRepository {

    private val gson = Gson()

    override suspend fun getConversations(): Result<List<AiConversationSummary>> {
        return runCatching {
            api.getAiConversations().map { it.toDomain() }
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun getLatestConversationSummary(): Result<AiConversationSummary?> {
        return runCatching {
            val response = api.getLatestAiConversation()
            if (response.isSuccessful) {
                response.body()?.toDomain()
            } else {
                null
            }
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun createConversation(title: String?): Result<AiConversationSummary> {
        return runCatching {
            api.createAiConversation(CreateAiConversationRequestDto(title)).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun getConversation(id: Long): Result<AiConversationDetail> {
        return runCatching {
            api.getAiConversation(id).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun deleteConversation(id: Long): Result<Unit> {
        return runCatching {
            val response = api.deleteAiConversation(id)
            if (!response.isSuccessful && response.code() != 404) {
                throw Exception("Failed to delete conversation: ${response.code()}")
            }
            Unit
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun sendMessage(
        conversationId: Long,
        message: String,
        timezone: String?
    ): Result<AiMessage> = sendMessage(conversationId, message, timezone, null)

    override suspend fun sendMessage(
        conversationId: Long,
        message: String,
        timezone: String?,
        selectedDayOfWeek: String?
    ): Result<AiMessage> {
        return runCatching {
            api.sendAiMessage(
                id = conversationId,
                request = SendAiMessageRequestDto(
                    message = message,
                    timezone = timezone,
                    selectedDayOfWeek = selectedDayOfWeek
                )
            ).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun sendMessageWithExerciseContext(
        conversationId: Long,
        message: String,
        exerciseId: Long?,
        timezone: String?
    ): Result<AiMessage> {
        return runCatching {
            api.sendAiMessage(
                id = conversationId,
                request = SendAiMessageRequestDto(
                    message = message,
                    timezone = timezone,
                    exerciseId = exerciseId
                )
            ).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun sendQuickMessage(
        message: String,
        timezone: String?
    ): Result<AiMessage> = sendQuickMessage(message, timezone, null)

    override suspend fun sendQuickMessage(
        message: String,
        timezone: String?,
        selectedDayOfWeek: String?
    ): Result<AiMessage> {
        return runCatching {
            api.sendQuickAiMessage(
                request = SendAiMessageRequestDto(
                    message = message,
                    timezone = timezone,
                    selectedDayOfWeek = selectedDayOfWeek
                )
            ).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun sendQuickMessageWithExerciseContext(
        message: String,
        exerciseId: Long?,
        timezone: String?
    ): Result<AiMessage> {
        return runCatching {
            api.sendQuickAiMessage(
                request = SendAiMessageRequestDto(
                    message = message,
                    timezone = timezone,
                    exerciseId = exerciseId
                )
            ).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun getPendingWorkoutPlanPreview(conversationId: Long): Result<WorkoutPlanChangePreview?> {
        return runCatching {
            val response = api.getPendingWorkoutPlanPreview(conversationId)
            if (response.isSuccessful) {
                response.body()?.toDomain()
            } else {
                null
            }
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun confirmWorkoutPlanPreview(
        conversationId: Long,
        previewId: String
    ): Result<WorkoutPlanChangePreviewActionResult> {
        return runCatching {
            parsePreviewActionResponse(api.confirmWorkoutPlanPreview(conversationId, previewId))
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun cancelWorkoutPlanPreview(
        conversationId: Long,
        previewId: String
    ): Result<WorkoutPlanChangePreviewActionResult> {
        return runCatching {
            parsePreviewActionResponse(api.cancelWorkoutPlanPreview(conversationId, previewId))
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    override suspend fun createRecommendationsPreview(
        conversationId: Long,
        exerciseIds: List<Long>,
        dayOfWeek: String
    ): Result<AiMessage> {
        return runCatching {
            api.createRecommendationsPreview(
                conversationId = conversationId,
                request = com.calisthenics.ai.data.remote.dto.CreateRecommendationPreviewRequestDto(
                    exerciseIds = exerciseIds,
                    dayOfWeek = dayOfWeek
                )
            ).toDomain()
        }.recoverCatching {
            throw Exception(NetworkErrorParser.toUserMessage(it), it)
        }
    }

    private fun parsePreviewActionResponse(
        response: Response<WorkoutPlanChangePreviewActionResponseDto>
    ): WorkoutPlanChangePreviewActionResult {
        if (response.isSuccessful) {
            val body = response.body()
                ?: throw IllegalStateException("Empty preview action response from server")
            return body.toDomain()
        }
        // Structured 409 Conflict responses (stale preview with refreshed preview, expired, already resolved)
        if (response.code() == 409) {
            val rawError = response.errorBody()?.string()
            if (!rawError.isNullOrBlank()) {
                val parsed = runCatching {
                    gson.fromJson(rawError, WorkoutPlanChangePreviewActionResponseDto::class.java)
                }.getOrNull()
                if (parsed != null) {
                    return parsed.toDomain()
                }
            }
        }
        throw Exception("Preview action failed (${response.code()})")
    }
}

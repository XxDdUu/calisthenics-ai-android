package com.calisthenics.ai.domain.repository

import com.calisthenics.ai.domain.model.AiConversationDetail
import com.calisthenics.ai.domain.model.AiConversationSummary
import com.calisthenics.ai.domain.model.AiMessage
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreviewActionResult

interface AiChatRepository {

    suspend fun getConversations(): Result<List<AiConversationSummary>>

    suspend fun getLatestConversationSummary(): Result<AiConversationSummary?>

    suspend fun createConversation(title: String? = null): Result<AiConversationSummary>

    suspend fun getConversation(id: Long): Result<AiConversationDetail>

    suspend fun deleteConversation(id: Long): Result<Unit>

    suspend fun sendMessage(conversationId: Long, message: String, timezone: String? = null): Result<AiMessage>

    suspend fun sendMessage(
        conversationId: Long,
        message: String,
        timezone: String? = null,
        selectedDayOfWeek: String? = null
    ): Result<AiMessage> = sendMessage(conversationId, message, timezone)

    suspend fun sendMessageWithExerciseContext(
        conversationId: Long,
        message: String,
        exerciseId: Long?,
        timezone: String? = null
    ): Result<AiMessage> = sendMessage(conversationId, message, timezone)

    suspend fun sendQuickMessage(message: String, timezone: String? = null): Result<AiMessage>

    suspend fun sendQuickMessage(
        message: String,
        timezone: String? = null,
        selectedDayOfWeek: String? = null
    ): Result<AiMessage> = sendQuickMessage(message, timezone)

    suspend fun sendQuickMessageWithExerciseContext(
        message: String,
        exerciseId: Long?,
        timezone: String? = null
    ): Result<AiMessage> = sendQuickMessage(message, timezone)

    suspend fun getPendingWorkoutPlanPreview(conversationId: Long): Result<WorkoutPlanChangePreview?> =
        Result.success(null)

    suspend fun confirmWorkoutPlanPreview(
        conversationId: Long,
        previewId: String
    ): Result<WorkoutPlanChangePreviewActionResult> =
        Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun cancelWorkoutPlanPreview(
        conversationId: Long,
        previewId: String
    ): Result<WorkoutPlanChangePreviewActionResult> =
        Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun createRecommendationsPreview(
        conversationId: Long,
        exerciseIds: List<Long>,
        dayOfWeek: String
    ): Result<AiMessage> =
        Result.failure(UnsupportedOperationException("Not implemented"))
}

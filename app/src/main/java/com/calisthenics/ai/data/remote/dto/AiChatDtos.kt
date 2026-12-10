package com.calisthenics.ai.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AiConversationSummaryDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("lastMessagePreview") val lastMessagePreview: String? = null,
    @SerializedName("lastMessageRole") val lastMessageRole: String? = null,
    @SerializedName("lastInteractionAt") val lastInteractionAt: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("messageCount") val messageCount: Int = 0
)

data class AiConversationDetailDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String?,
    @SerializedName("messages") val messages: List<AiMessageDto>? = emptyList(),
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("updatedAt") val updatedAt: String? = null
)

data class AiAgentActionDto(
    @SerializedName("type") val type: String? = null,
    @SerializedName("destination") val destination: String? = null,
    @SerializedName("parameters") val parameters: Map<String, String>? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("description") val description: String? = null
)

data class AiMessageDto(
    @SerializedName("id") val id: Long,
    @SerializedName("conversationId") val conversationId: Long,
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String,
    @SerializedName("intent") val intent: String? = null,
    @SerializedName("metadata") val metadata: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("actions") val actions: List<AiAgentActionDto>? = null
)

data class SendAiMessageRequestDto(
    @SerializedName("message") val message: String,
    @SerializedName("timezone") val timezone: String? = null,
    @SerializedName("selectedDayOfWeek") val selectedDayOfWeek: String? = null,
    @SerializedName("exerciseId") val exerciseId: Long? = null
)

data class CreateAiConversationRequestDto(
    @SerializedName("title") val title: String? = null
)

data class ExercisePrescriptionValuesDto(
    @SerializedName("sets") val sets: Int? = null,
    @SerializedName("reps") val reps: Int? = null,
    @SerializedName("durationSeconds") val durationSeconds: Int? = null,
    @SerializedName("restSeconds") val restSeconds: Int? = null,
    @SerializedName("displayOrder") val displayOrder: Int? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("dayName") val dayName: String? = null,
    @SerializedName("sessionType") val sessionType: String? = null,
    @SerializedName("restDay") val restDay: Boolean? = null,
    @SerializedName("orderedAssignmentIds") val orderedAssignmentIds: List<Long>? = null,
    @SerializedName("orderedExerciseNames") val orderedExerciseNames: List<String>? = null
)

data class WorkoutPlanChangeOperationDto(
    @SerializedName("operationType") val operationType: String? = null,
    @SerializedName("sourceDayId") val sourceDayId: Long? = null,
    @SerializedName("sourceDayOfWeek") val sourceDayOfWeek: String? = null,
    @SerializedName("sourceDayLabel") val sourceDayLabel: String? = null,
    @SerializedName("destinationDayId") val destinationDayId: Long? = null,
    @SerializedName("destinationDayOfWeek") val destinationDayOfWeek: String? = null,
    @SerializedName("destinationDayLabel") val destinationDayLabel: String? = null,
    @SerializedName("workoutPlanExerciseId") val workoutPlanExerciseId: Long? = null,
    @SerializedName("exerciseId") val exerciseId: Long? = null,
    @SerializedName("exerciseName") val exerciseName: String? = null,
    @SerializedName("previousValues") val previousValues: ExercisePrescriptionValuesDto? = null,
    @SerializedName("proposedValues") val proposedValues: ExercisePrescriptionValuesDto? = null,
    @SerializedName("summary") val summary: String? = null
)

data class WorkoutPlanPreviewItemDto(
    @SerializedName("badge") val badge: String? = null,
    @SerializedName("operationType") val operationType: String? = null,
    @SerializedName("exerciseId") val exerciseId: Long? = null,
    @SerializedName("exerciseName") val exerciseName: String? = null,
    @SerializedName("previousSummary") val previousSummary: String? = null,
    @SerializedName("proposedSummary") val proposedSummary: String? = null,
    @SerializedName("previousValues") val previousValues: ExercisePrescriptionValuesDto? = null,
    @SerializedName("proposedValues") val proposedValues: ExercisePrescriptionValuesDto? = null,
    @SerializedName("detailText") val detailText: String? = null
)

data class WorkoutPlanPreviewDayDiffDto(
    @SerializedName("dayId") val dayId: Long? = null,
    @SerializedName("dayOfWeek") val dayOfWeek: String? = null,
    @SerializedName("dayTitle") val dayTitle: String? = null,
    @SerializedName("changes") val changes: List<WorkoutPlanPreviewItemDto>? = emptyList()
)

data class WorkoutPlanChangePreviewDto(
    @SerializedName("previewId") val previewId: String = "",
    @SerializedName("conversationId") val conversationId: Long = 0L,
    @SerializedName("workoutPlanId") val workoutPlanId: Long = 0L,
    @SerializedName("workoutPlanName") val workoutPlanName: String? = null,
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("revision") val revision: Int = 1,
    @SerializedName("explanation") val explanation: String? = null,
    @SerializedName("supersedesPreviewId") val supersedesPreviewId: String? = null,
    @SerializedName("operations") val operations: List<WorkoutPlanChangeOperationDto>? = emptyList(),
    @SerializedName("affectedDays") val affectedDays: List<WorkoutPlanPreviewDayDiffDto>? = emptyList(),
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("expiresAt") val expiresAt: String? = null,
    @SerializedName("resolvedAt") val resolvedAt: String? = null,
    @SerializedName("failureReason") val failureReason: String? = null,
    @SerializedName("stale") val stale: Boolean? = null
)

data class WorkoutPlanChangePreviewActionResponseDto(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("mutated") val mutated: Boolean = false,
    @SerializedName("verified") val verified: Boolean = false,
    @SerializedName("stale") val stale: Boolean = false,
    @SerializedName("code") val code: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("preview") val preview: WorkoutPlanChangePreviewDto? = null,
    @SerializedName("refreshedPreview") val refreshedPreview: WorkoutPlanChangePreviewDto? = null,
    @SerializedName("assistantMessage") val assistantMessage: AiMessageDto? = null
)

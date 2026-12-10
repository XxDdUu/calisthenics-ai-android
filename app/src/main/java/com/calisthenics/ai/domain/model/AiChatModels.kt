package com.calisthenics.ai.domain.model

data class AiConversationSummary(
    val id: Long,
    val title: String,
    val lastMessagePreview: String,
    val lastMessageRole: String?,
    val lastInteractionAt: String?,
    val createdAt: String?,
    val messageCount: Int
)

data class AiConversationDetail(
    val id: Long,
    val title: String,
    val messages: List<AiMessage>,
    val createdAt: String?,
    val updatedAt: String?
)

data class AiAgentAction(
    val type: String, // e.g. "NAVIGATE"
    val destination: String,
    val parameters: Map<String, String> = emptyMap(),
    val label: String,
    val description: String = ""
)

data class AiMessage(
    val id: Long,
    val conversationId: Long,
    val role: String, // "user", "assistant"
    val content: String,
    val intent: String?,
    val metadata: String?,
    val actionCard: AiActionCard? = null,
    val createdAt: String?,
    val actions: List<AiAgentAction> = emptyList()
) {
    val isFromUser: Boolean get() = role.equals("user", ignoreCase = true)
}

enum class WorkoutPlanPreviewStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    EXPIRED,
    FAILED;

    companion object {
        fun fromRaw(raw: String?): WorkoutPlanPreviewStatus {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
        }
    }
}

enum class WorkoutPlanOperationType {
    ADD_EXERCISE,
    REMOVE_EXERCISE,
    UPDATE_EXERCISE,
    MOVE_EXERCISE,
    REORDER_EXERCISES,
    UPDATE_DAY;

    companion object {
        fun fromRaw(raw: String?): WorkoutPlanOperationType {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: UPDATE_EXERCISE
        }
    }
}

data class ExercisePrescriptionValues(
    val sets: Int? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val restSeconds: Int? = null,
    val displayOrder: Int? = null,
    val notes: String? = null,
    val dayName: String? = null,
    val sessionType: String? = null,
    val restDay: Boolean? = null,
    val orderedAssignmentIds: List<Long> = emptyList(),
    val orderedExerciseNames: List<String> = emptyList()
)

data class WorkoutPlanChangeOperation(
    val operationType: WorkoutPlanOperationType,
    val sourceDayId: Long? = null,
    val sourceDayOfWeek: String? = null,
    val sourceDayLabel: String? = null,
    val destinationDayId: Long? = null,
    val destinationDayOfWeek: String? = null,
    val destinationDayLabel: String? = null,
    val workoutPlanExerciseId: Long? = null,
    val exerciseId: Long? = null,
    val exerciseName: String? = null,
    val previousValues: ExercisePrescriptionValues? = null,
    val proposedValues: ExercisePrescriptionValues? = null,
    val summary: String? = null
)

data class WorkoutPlanPreviewItem(
    val badge: String, // ADD, REMOVE, UPDATE, MOVE
    val operationType: WorkoutPlanOperationType,
    val exerciseId: Long? = null,
    val exerciseName: String,
    val previousSummary: String? = null,
    val proposedSummary: String? = null,
    val previousValues: ExercisePrescriptionValues? = null,
    val proposedValues: ExercisePrescriptionValues? = null,
    val detailText: String? = null
)

data class WorkoutPlanPreviewDayDiff(
    val dayId: Long? = null,
    val dayOfWeek: String? = null,
    val dayTitle: String,
    val changes: List<WorkoutPlanPreviewItem> = emptyList()
)

data class WorkoutPlanChangePreview(
    val previewId: String,
    val conversationId: Long,
    val workoutPlanId: Long,
    val workoutPlanName: String? = null,
    val status: WorkoutPlanPreviewStatus = WorkoutPlanPreviewStatus.PENDING,
    val revision: Int = 1,
    val explanation: String? = null,
    val supersedesPreviewId: String? = null,
    val operations: List<WorkoutPlanChangeOperation> = emptyList(),
    val affectedDays: List<WorkoutPlanPreviewDayDiff> = emptyList(),
    val createdAt: String? = null,
    val expiresAt: String? = null,
    val resolvedAt: String? = null,
    val failureReason: String? = null,
    val stale: Boolean = false
)

data class WorkoutPlanChangePreviewActionResult(
    val success: Boolean,
    val mutated: Boolean,
    val verified: Boolean,
    val stale: Boolean,
    val code: String? = null,
    val message: String? = null,
    val preview: WorkoutPlanChangePreview? = null,
    val refreshedPreview: WorkoutPlanChangePreview? = null,
    val assistantMessage: AiMessage? = null
)

sealed interface AiActionCard {
    data class PrRecorded(
        val prId: Long,
        val exerciseName: String,
        val recordType: String,
        val value: Double,
        val unit: String,
        val formattedValue: String?,
        val previousValue: Double?,
        val improvementPercentage: Double?
    ) : AiActionCard

    data class WorkoutPlan(
        val planId: Long?,
        val planName: String,
        val description: String?,
        val durationWeeks: Int,
        val splitType: String?
    ) : AiActionCard

    data class ProgressSummary(
        val totalPrs: Int,
        val completedSessionsCount: Int,
        val uniqueExercisesCount: Long
    ) : AiActionCard

    data class ProfileUpdate(
        val success: Boolean,
        val updatedFields: Map<String, String>,
        val displayName: String? = null,
        val heightCm: Double? = null,
        val weightKg: Double? = null,
        val experienceLevel: String? = null,
        val primaryGoals: String? = null,
        val bio: String? = null,
        val isAmbiguous: Boolean = false
    ) : AiActionCard

    data class WorkoutPlanUpdated(
        val toolName: String? = null,
        val dayOfWeek: String? = null,
        val sourceDayOfWeek: String? = null,
        val mutated: Boolean = true,
        val addedExercises: List<String> = emptyList(),
        val removedExercise: String? = null,
        val movedExercise: String? = null,
        val previewId: String? = null,
        val verified: Boolean = false
    ) : AiActionCard

    data class WorkoutPlanChangePreviewCard(
        val preview: WorkoutPlanChangePreview
    ) : AiActionCard

    /** RECOVERY_CARD metadata (contract §6). Pain/safety cards have no actions. */
    data class RecoveryCard(
        val assessment: RecoveryAssessment,
        val actions: List<RecoveryCardAction>,
        val signalsSaved: Boolean,
        val activeSessionId: Long?,
        val safetyPain: Boolean
    ) : AiActionCard

    data class AppNavigation(
        val destinationId: String,
        val title: String,
        val description: String,
        val actionLabel: String,
        val parameters: Map<String, String> = emptyMap()
    ) : AiActionCard

    data class WorkoutPlanPreviewCancelled(
        val previewId: String? = null,
        val status: WorkoutPlanPreviewStatus = WorkoutPlanPreviewStatus.CANCELLED,
        val code: String? = null
    ) : AiActionCard

    data class ExerciseRecommendations(
        val focusLabel: String? = null,
        val informationalOnly: Boolean = false,
        val suggestedDayOfWeek: String? = null,
        val suggestedDayLabel: String? = null,
        val targetDayExerciseCount: Int? = null,
        val targetDayTotalSets: Int? = null,
        val undertrainedMuscles: List<AiMuscleGapInsight> = emptyList(),
        val availablePlanDays: List<AiPlanDayOption> = emptyList(),
        val planWarnings: List<String> = emptyList(),
        val recommendations: List<AiExerciseRecommendation> = emptyList()
    ) : AiActionCard

    data class WorkoutConsultation(
        val focusArea: String? = null,
        val focusDayOfWeek: String? = null,
        val balanceScore: Int? = null,
        val findings: List<AiConsultationFinding> = emptyList(),
        val undertrainedMuscles: List<String> = emptyList(),
        val overloadedMuscles: List<String> = emptyList(),
        val suggestedActionPrompt: String? = null
    ) : AiActionCard
}

data class AiMuscleGapInsight(
    val muscleId: String,
    val displayName: String,
    val weeklySets: Double? = null,
    val daySets: Double? = null,
    val reason: String? = null
)

data class AiPlanDayOption(
    val dayOfWeek: String,
    val dayTitle: String,
    val sessionType: String? = null,
    val restDay: Boolean = false,
    val exerciseCount: Int = 0
)

data class AiExerciseRecommendation(
    val exerciseId: Long,
    val name: String,
    val code: String? = null,
    val category: String? = null,
    val difficulty: String? = null,
    val primaryMuscleIds: List<String> = emptyList(),
    val secondaryMuscleIds: List<String> = emptyList(),
    val primaryMuscleNames: List<String> = emptyList(),
    val secondaryMuscleNames: List<String> = emptyList(),
    val recommendedSets: Int? = null,
    val recommendedReps: Int? = null,
    val recommendedDurationSeconds: Int? = null,
    val recommendedRestSeconds: Int? = null,
    val prescriptionSummary: String? = null,
    val equipment: String? = null,
    val imageUrl: String? = null,
    val rationale: String? = null,
    val fillsUndertrainedMuscles: List<String> = emptyList(),
    val alreadyInTargetDay: Boolean = false,
    val alreadyInPlanDays: List<String> = emptyList(),
    val volumeWarning: String? = null
) {
    fun toMuscleProfile(): ExerciseMuscleProfile {
        val primary = primaryMuscleIds.mapNotNull { CanonicalMuscleId.fromId(it) }
        val secondary = secondaryMuscleIds.mapNotNull { CanonicalMuscleId.fromId(it) }
        if (primary.isNotEmpty() || secondary.isNotEmpty()) {
            return ExerciseMuscleProfile.normalize(primary = primary, secondary = secondary)
        }
        val cat = category?.let { raw ->
            ExerciseCategory.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }
        return CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = primaryMuscleNames.joinToString(", "),
            secondaryMuscles = secondaryMuscleNames.joinToString(", "),
            exerciseCode = code,
            category = cat
        )
    }
}

data class AiConsultationFinding(
    val severity: String = "INFO",
    val title: String,
    val detail: String
)

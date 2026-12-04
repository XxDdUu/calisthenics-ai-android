package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.dto.AiConversationDetailDto
import com.calisthenics.ai.data.remote.dto.AiConversationSummaryDto
import com.calisthenics.ai.data.remote.dto.AiMessageDto
import com.calisthenics.ai.data.remote.dto.ExercisePrescriptionValuesDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanChangeOperationDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanChangePreviewActionResponseDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanChangePreviewDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanPreviewDayDiffDto
import com.calisthenics.ai.data.remote.dto.WorkoutPlanPreviewItemDto
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiConversationDetail
import com.calisthenics.ai.domain.model.AiConversationSummary
import com.calisthenics.ai.domain.model.AiMessage
import com.calisthenics.ai.domain.model.ExercisePrescriptionValues
import com.calisthenics.ai.domain.model.WorkoutPlanChangeOperation
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreviewActionResult
import com.calisthenics.ai.domain.model.WorkoutPlanOperationType
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewDayDiff
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewItem
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

private val mapperGson = Gson()

fun AiConversationSummaryDto.toDomain(): AiConversationSummary {
    return AiConversationSummary(
        id = id,
        title = title.ifBlank { "Conversation #$id" },
        lastMessagePreview = lastMessagePreview?.ifBlank { "No messages yet" } ?: "No messages yet",
        lastMessageRole = lastMessageRole,
        lastInteractionAt = lastInteractionAt,
        createdAt = createdAt,
        messageCount = messageCount
    )
}

fun AiConversationDetailDto.toDomain(): AiConversationDetail {
    return AiConversationDetail(
        id = id,
        title = title?.takeIf { it.isNotBlank() } ?: "Conversation #$id",
        messages = messages.safeMap { it.toDomain() },
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun AiMessageDto.toDomain(): AiMessage {
    val parsedCard = parseActionCard(metadata)
    return AiMessage(
        id = id,
        conversationId = conversationId,
        role = role,
        content = content,
        intent = intent,
        metadata = metadata,
        actionCard = parsedCard,
        createdAt = createdAt
    )
}

fun ExercisePrescriptionValuesDto.toDomain(): ExercisePrescriptionValues {
    return ExercisePrescriptionValues(
        sets = sets,
        reps = reps,
        durationSeconds = durationSeconds,
        restSeconds = restSeconds,
        displayOrder = displayOrder,
        notes = notes,
        dayName = dayName,
        sessionType = sessionType,
        restDay = restDay,
        orderedAssignmentIds = orderedAssignmentIds.orEmpty(),
        orderedExerciseNames = orderedExerciseNames.orEmpty()
    )
}

fun WorkoutPlanChangeOperationDto.toDomain(): WorkoutPlanChangeOperation {
    return WorkoutPlanChangeOperation(
        operationType = WorkoutPlanOperationType.fromRaw(operationType),
        sourceDayId = sourceDayId,
        sourceDayOfWeek = sourceDayOfWeek,
        sourceDayLabel = sourceDayLabel,
        destinationDayId = destinationDayId,
        destinationDayOfWeek = destinationDayOfWeek,
        destinationDayLabel = destinationDayLabel,
        workoutPlanExerciseId = workoutPlanExerciseId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        previousValues = previousValues?.toDomain(),
        proposedValues = proposedValues?.toDomain(),
        summary = summary
    )
}

fun WorkoutPlanPreviewItemDto.toDomain(): WorkoutPlanPreviewItem {
    val opType = WorkoutPlanOperationType.fromRaw(operationType)
    val resolvedBadge = badge?.takeIf { it.isNotBlank() } ?: when (opType) {
        WorkoutPlanOperationType.ADD_EXERCISE -> "ADD"
        WorkoutPlanOperationType.REMOVE_EXERCISE -> "REMOVE"
        WorkoutPlanOperationType.UPDATE_EXERCISE, WorkoutPlanOperationType.UPDATE_DAY -> "UPDATE"
        WorkoutPlanOperationType.MOVE_EXERCISE, WorkoutPlanOperationType.REORDER_EXERCISES -> "MOVE"
    }
    return WorkoutPlanPreviewItem(
        badge = resolvedBadge,
        operationType = opType,
        exerciseId = exerciseId,
        exerciseName = exerciseName?.takeIf { it.isNotBlank() } ?: "Exercise",
        previousSummary = previousSummary?.takeIf { it.isNotBlank() },
        proposedSummary = proposedSummary?.takeIf { it.isNotBlank() },
        previousValues = previousValues?.toDomain(),
        proposedValues = proposedValues?.toDomain(),
        detailText = detailText?.takeIf { it.isNotBlank() }
    )
}

fun WorkoutPlanPreviewDayDiffDto.toDomain(): WorkoutPlanPreviewDayDiff {
    return WorkoutPlanPreviewDayDiff(
        dayId = dayId,
        dayOfWeek = dayOfWeek,
        dayTitle = dayTitle?.takeIf { it.isNotBlank() } ?: dayOfWeek.orEmpty(),
        changes = changes.safeMap { it.toDomain() }
    )
}

fun WorkoutPlanChangePreviewDto.toDomain(): WorkoutPlanChangePreview {
    return WorkoutPlanChangePreview(
        previewId = previewId,
        conversationId = conversationId,
        workoutPlanId = workoutPlanId,
        workoutPlanName = workoutPlanName?.takeIf { it.isNotBlank() },
        status = WorkoutPlanPreviewStatus.fromRaw(status),
        revision = revision.coerceAtLeast(1),
        explanation = explanation?.takeIf { it.isNotBlank() },
        supersedesPreviewId = supersedesPreviewId?.takeIf { it.isNotBlank() },
        operations = operations.safeMap { it.toDomain() },
        affectedDays = affectedDays.safeMap { it.toDomain() },
        createdAt = createdAt,
        expiresAt = expiresAt,
        resolvedAt = resolvedAt,
        failureReason = failureReason?.takeIf { it.isNotBlank() },
        stale = stale == true
    )
}

fun WorkoutPlanChangePreviewActionResponseDto.toDomain(): WorkoutPlanChangePreviewActionResult {
    return WorkoutPlanChangePreviewActionResult(
        success = success,
        mutated = mutated,
        verified = verified,
        stale = stale,
        code = code?.takeIf { it.isNotBlank() },
        message = message?.takeIf { it.isNotBlank() },
        preview = preview?.toDomain(),
        refreshedPreview = refreshedPreview?.toDomain(),
        assistantMessage = assistantMessage?.toDomain()
    )
}

internal fun parseActionCard(metadata: String?): AiActionCard? {
    if (metadata.isNullOrBlank()) return null
    return try {
        val parsed = JsonParser.parseString(metadata)
        if (!parsed.isJsonObject) return null
        val root = parsed.asJsonObject
        val type = root.optString("type")
        when (type) {
            "PR_RECORDED" -> {
                val pr = root.optObject("pr") ?: return null
                AiActionCard.PrRecorded(
                    prId = pr.optLong("id") ?: 0L,
                    exerciseName = pr.optString("exerciseName") ?: "Personal Record",
                    recordType = pr.optString("recordType") ?: "MAX_REPS",
                    value = pr.optDouble("value") ?: pr.optDouble("recordValue") ?: 0.0,
                    unit = pr.optString("unit") ?: "",
                    formattedValue = pr.optString("formattedValue"),
                    previousValue = pr.optDouble("previousRecordValue"),
                    improvementPercentage = pr.optDouble("improvementPercentage")
                )
            }
            "WORKOUT_PLAN_PREVIEW" -> {
                val plan = root.optObject("plan") ?: return null
                AiActionCard.WorkoutPlan(
                    planId = plan.optLong("id"),
                    planName = plan.optString("planName") ?: "Calisthenics Plan",
                    description = plan.optString("description"),
                    durationWeeks = plan.optInt("durationWeeks") ?: 4,
                    splitType = plan.optString("splitType")
                )
            }
            "WORKOUT_PLAN_CHANGE_PREVIEW" -> {
                val previewObj = root.optObject("preview") ?: return null
                val previewDto = mapperGson.fromJson(previewObj, WorkoutPlanChangePreviewDto::class.java)
                    ?: return null
                val topLevelStatus = root.optString("status")
                val topLevelSupersedes = root.optString("supersedesPreviewId")
                val domain = previewDto.toDomain().let { p ->
                    p.copy(
                        status = if (!topLevelStatus.isNullOrBlank()) WorkoutPlanPreviewStatus.fromRaw(topLevelStatus) else p.status,
                        supersedesPreviewId = p.supersedesPreviewId ?: topLevelSupersedes
                    )
                }
                if (domain.previewId.isBlank()) return null
                AiActionCard.WorkoutPlanChangePreviewCard(domain)
            }
            "RECOVERY_CARD" -> parseRecoveryCard(root)
            "WORKOUT_PLAN_PREVIEW_CANCELLED" -> {
                AiActionCard.WorkoutPlanPreviewCancelled(
                    previewId = root.optString("previewId"),
                    status = WorkoutPlanPreviewStatus.fromRaw(root.optString("status") ?: "CANCELLED"),
                    code = root.optString("code")
                )
            }
            "EXERCISE_RECOMMENDATIONS" -> parseExerciseRecommendationsActionCard(root)
            "WORKOUT_CONSULTATION" -> parseWorkoutConsultationActionCard(root)
            "PROGRESS_SUMMARY" -> {
                AiActionCard.ProgressSummary(
                    totalPrs = root.optInt("totalPrs") ?: 0,
                    completedSessionsCount = root.optInt("completedSessionsCount") ?: 0,
                    uniqueExercisesCount = root.optLong("uniqueExercisesWithPr") ?: 0L
                )
            }
            "PROFILE_UPDATED" -> {
                val success = root.optBoolean("success") ?: true
                val isAmbiguous = root.optBoolean("isAmbiguous") ?: false
                val updatedFieldsObj = root.optObject("updatedFields")
                val updatedFieldsMap = mutableMapOf<String, String>()
                updatedFieldsObj?.entrySet()?.forEach { (key, value) ->
                    if (!value.isJsonNull) {
                        updatedFieldsMap[key] = if (value.isJsonPrimitive) value.asString else value.toString()
                    }
                }
                val currentProfile = root.optObject("currentProfile")
                AiActionCard.ProfileUpdate(
                    success = success,
                    isAmbiguous = isAmbiguous,
                    updatedFields = updatedFieldsMap,
                    displayName = currentProfile?.optString("displayName"),
                    heightCm = currentProfile?.optDouble("heightCm"),
                    weightKg = currentProfile?.optDouble("weightKg"),
                    experienceLevel = currentProfile?.optString("experienceLevel"),
                    primaryGoals = currentProfile?.optString("primaryGoals"),
                    bio = currentProfile?.optString("bio")
                )
            }
            "WORKOUT_PLAN_UPDATED" -> {
                val mutated = root.optBoolean("mutated") ?: root.optBoolean("success") ?: true
                val addedList = mutableListOf<String>()
                val addedEl = root.get("addedExercises")
                if (addedEl != null && addedEl.isJsonArray) {
                    addedEl.asJsonArray.forEach { el ->
                        if (!el.isJsonNull && el.isJsonPrimitive) {
                            el.asString.takeIf { it.isNotBlank() }?.let(addedList::add)
                        }
                    }
                }
                AiActionCard.WorkoutPlanUpdated(
                    toolName = root.optString("toolName"),
                    dayOfWeek = root.optString("dayOfWeek"),
                    sourceDayOfWeek = root.optString("sourceDayOfWeek"),
                    mutated = mutated,
                    addedExercises = addedList,
                    removedExercise = root.optString("removedExercise"),
                    movedExercise = root.optString("movedExercise"),
                    previewId = root.optString("previewId"),
                    verified = root.optBoolean("verified") ?: false
                )
            }
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.optElement(key: String): JsonElement? {
    val el = get(key)
    return if (el == null || el.isJsonNull) null else el
}

private fun JsonObject.optObject(key: String): JsonObject? {
    val el = optElement(key)
    return if (el != null && el.isJsonObject) el.asJsonObject else null
}

private fun JsonObject.optString(key: String): String? {
    val el = optElement(key) ?: return null
    return if (el.isJsonPrimitive) el.asString.takeIf { it.isNotBlank() } else null
}

private fun JsonObject.optInt(key: String): Int? {
    val el = optElement(key) ?: return null
    return runCatching { el.asInt }.getOrNull()
}

private fun JsonObject.optLong(key: String): Long? {
    val el = optElement(key) ?: return null
    return runCatching { el.asLong }.getOrNull()
}

private fun JsonObject.optDouble(key: String): Double? {
    val el = optElement(key) ?: return null
    return runCatching { el.asDouble }.getOrNull()
}

private fun JsonObject.optBoolean(key: String): Boolean? {
    val el = optElement(key) ?: return null
    return runCatching { el.asBoolean }.getOrNull()
}

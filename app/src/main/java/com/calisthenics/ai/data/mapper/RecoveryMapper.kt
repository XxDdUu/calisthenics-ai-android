package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.dto.DeloadExerciseDto
import com.calisthenics.ai.data.remote.dto.DeloadPlanPreviewDto
import com.calisthenics.ai.data.remote.dto.DeloadPrescriptionDto
import com.calisthenics.ai.data.remote.dto.DeloadReturnStepDto
import com.calisthenics.ai.data.remote.dto.DeloadScheduleDayDto
import com.calisthenics.ai.data.remote.dto.DeloadWorkloadSideDto
import com.calisthenics.ai.data.remote.dto.MonitoringSessionDto
import com.calisthenics.ai.data.remote.dto.RecoveryAssessmentDto
import com.calisthenics.ai.data.remote.dto.RecoveryCheckinDto
import com.calisthenics.ai.data.remote.dto.RecoveryCheckinRequestDto
import com.calisthenics.ai.data.remote.dto.RecoveryCheckinResponseDto
import com.calisthenics.ai.data.remote.dto.RecoveryRecommendationDto
import com.calisthenics.ai.data.remote.dto.RecoveryTrendPointDto
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.DeloadAdjustmentStatus
import com.calisthenics.ai.domain.model.DeloadExercise
import com.calisthenics.ai.domain.model.DeloadPlanPreview
import com.calisthenics.ai.domain.model.DeloadPrescription
import com.calisthenics.ai.domain.model.DeloadReturnStep
import com.calisthenics.ai.domain.model.DeloadScheduleDay
import com.calisthenics.ai.domain.model.DeloadWorkloadSide
import com.calisthenics.ai.domain.model.MonitoringStatus
import com.calisthenics.ai.domain.model.RecoveryAction
import com.calisthenics.ai.domain.model.RecoveryAssessment
import com.calisthenics.ai.domain.model.RecoveryCardAction
import com.calisthenics.ai.domain.model.RecoveryCheckin
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.model.RecoveryCheckinResult
import com.calisthenics.ai.domain.model.RecoveryConfidence
import com.calisthenics.ai.domain.model.RecoveryFatigueClass
import com.calisthenics.ai.domain.model.RecoveryMonitoringSession
import com.calisthenics.ai.domain.model.RecoveryObservation
import com.calisthenics.ai.domain.model.RecoveryRecommendation
import com.calisthenics.ai.domain.model.RecoveryStatus
import com.calisthenics.ai.domain.model.RecoveryTrend
import com.calisthenics.ai.domain.model.RecoveryTrendPoint
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

private val recoveryGson = Gson()

fun RecoveryRecommendationDto.toDomain(): RecoveryRecommendation = RecoveryRecommendation(
    action = RecoveryAction.fromRaw(action),
    durationDays = durationDays,
    // Safe default: anything the server proposes needs the user's explicit confirmation.
    requiresConfirmation = requiresConfirmation ?: true
)

fun RecoveryAssessmentDto.toDomain(): RecoveryAssessment = RecoveryAssessment(
    id = id,
    status = RecoveryStatus.fromRaw(status),
    trend = RecoveryTrend.fromRaw(trend),
    confidence = RecoveryConfidence.fromRaw(confidence),
    fatigueClass = RecoveryFatigueClass.fromRaw(fatigueClass),
    observations = observations.safeMapNotNull { o ->
        val text = o.text?.takeIf { it.isNotBlank() } ?: return@safeMapNotNull null
        RecoveryObservation(code = o.code.orEmpty(), text = text, severity = o.severity)
    },
    dataPoints = dataPoints ?: 0,
    recommendation = recommendation?.toDomain(),
    createdAt = createdAt,
    sessionId = sessionId
)

fun RecoveryCheckinDto.toDomain(): RecoveryCheckin = RecoveryCheckin(
    id = id,
    date = checkinDate,
    energy = energy,
    fatigue = fatigue,
    sleepHours = sleepHours,
    sleepQuality = sleepQuality,
    soreness = soreness,
    motivation = motivation,
    painLevel = painLevel,
    painArea = painArea?.takeIf { it.isNotBlank() },
    notes = notes?.takeIf { it.isNotBlank() },
    source = source
)

fun RecoveryCheckinResponseDto.toDomain(): RecoveryCheckinResult {
    val flat = RecoveryCheckinDto(
        id = id, checkinDate = checkinDate, energy = energy, fatigue = fatigue, sleepHours = sleepHours,
        sleepQuality = sleepQuality, soreness = soreness, motivation = motivation, painLevel = painLevel,
        painArea = painArea, notes = notes, source = source, createdAt = createdAt
    )
    val checkinDto = checkin ?: flat.takeIf { checkinDate != null }
    return RecoveryCheckinResult(checkin = checkinDto?.toDomain(), assessment = assessment?.toDomain())
}

/** Only sends what the user actually provided; blanks become null, never defaulted. */
fun RecoveryCheckinDraft.toRequestDto(date: String? = null): RecoveryCheckinRequestDto = RecoveryCheckinRequestDto(
    checkinDate = date,
    energy = energy,
    fatigue = fatigue,
    sleepHours = sleepHours,
    sleepQuality = sleepQuality,
    soreness = soreness,
    motivation = motivation,
    painLevel = painLevel,
    painArea = painArea?.trim()?.takeIf { it.isNotEmpty() && painLevel != null },
    notes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
)

fun RecoveryTrendPointDto.toDomain(): RecoveryTrendPoint? {
    val d = date?.takeIf { it.isNotBlank() } ?: return null
    return RecoveryTrendPoint(d, energy, fatigue, sleepHours, soreness, trainingLoad)
}

private fun JsonElement?.asListElements(vararg wrapperKeys: String): JsonArray? {
    if (this == null || isJsonNull) return null
    if (isJsonArray) return asJsonArray
    if (isJsonObject) {
        val obj: JsonObject = asJsonObject
        for (key in wrapperKeys) {
            val inner = obj.get(key)
            if (inner != null && inner.isJsonArray) return inner.asJsonArray
        }
    }
    return null
}

/** Tolerates a bare array or a `{points|items|content: [...]}` wrapper. */
fun JsonElement?.toTrendPoints(): List<RecoveryTrendPoint> =
    (asListElements("points", "items", "content", "data")?.toList().orEmpty())
        .mapNotNull { elem -> runCatching { recoveryGson.fromJson(elem, RecoveryTrendPointDto::class.java) }.getOrNull() }
        .mapNotNull { it.toDomain() }
        .sortedBy { it.date }

fun JsonElement?.toCheckins(): List<RecoveryCheckin> =
    (asListElements("checkins", "items", "content", "data")?.toList().orEmpty())
        .mapNotNull { elem -> runCatching { recoveryGson.fromJson(elem, RecoveryCheckinDto::class.java) }.getOrNull() }
        .map { it.toDomain() }
        .sortedByDescending { it.date.orEmpty() }

fun JsonElement?.toAssessments(): List<RecoveryAssessment> =
    (asListElements("assessments", "items", "content", "data")?.toList().orEmpty())
        .mapNotNull { elem -> runCatching { recoveryGson.fromJson(elem, RecoveryAssessmentDto::class.java) }.getOrNull() }
        .map { it.toDomain() }

fun MonitoringSessionDto.toDomain(): RecoveryMonitoringSession {
    val sessionId = requireMappedField(id, "id", "Monitoring session is missing an id.")
    val duration = durationDays ?: 0
    return RecoveryMonitoringSession(
        id = sessionId,
        status = MonitoringStatus.fromRaw(status),
        durationDays = duration,
        startDate = startDate,
        endDate = endDate,
        daysElapsed = daysElapsed ?: 0,
        checkinsSubmitted = checkinsSubmitted ?: 0,
        expectedCheckins = expectedCheckins ?: duration,
        planId = planId,
        latestAssessment = latestAssessment?.toDomain(),
        finalAssessment = finalAssessment?.toDomain(),
        finalRecommendation = finalRecommendation?.toDomain() ?: finalAssessment?.recommendation?.toDomain()
    )
}

fun DeloadPrescriptionDto.toDomain() = DeloadPrescription(sets = sets, reps = reps, holdSec = holdSec)

fun DeloadExerciseDto.toDomain() = DeloadExercise(
    exerciseId = exerciseId,
    name = name?.takeIf { it.isNotBlank() } ?: "Exercise",
    role = role,
    before = before?.toDomain(),
    after = after?.toDomain(),
    note = note?.takeIf { it.isNotBlank() }
)

fun DeloadScheduleDayDto.toDomain() = DeloadScheduleDay(
    dayOfWeek = dayOfWeek,
    sessionType = sessionType,
    exercises = exercises.safeMap { it.toDomain() }
)

fun DeloadWorkloadSideDto.toDomain() = DeloadWorkloadSide(weeklySets = weeklySets, sessions = sessions, avgRpe = avgRpe)

fun DeloadReturnStepDto.toDomain() = DeloadReturnStep(
    weekOffset = weekOffset ?: 0,
    volumePercent = volumePercent,
    note = note?.takeIf { it.isNotBlank() }
)

fun DeloadPlanPreviewDto.toDomain(): DeloadPlanPreview = DeloadPlanPreview(
    adjustmentId = requireMappedField(adjustmentId, "adjustmentId", "Deload preview is missing an id."),
    status = DeloadAdjustmentStatus.fromRaw(status),
    sourcePlanId = sourcePlanId,
    sourcePlanName = sourcePlanName?.takeIf { it.isNotBlank() },
    newPlanId = newPlanId,
    durationDays = durationDays,
    volumeTargetPercent = volumeTargetPercent,
    intensity = intensity,
    avoidFailure = avoidFailure ?: true,
    rationale = rationale.safeStrings().filter { it.isNotBlank() },
    workloadBefore = workload?.before?.toDomain(),
    workloadAfter = workload?.after?.toDomain(),
    schedule = schedule.safeMap { it.toDomain() },
    returnToNormal = returnToNormal.safeMap { it.toDomain() }.sortedBy { it.weekOffset },
    expiresAt = expiresAt
)

// ---- Chat RECOVERY_CARD ----

private data class RecoveryCardActionDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("durationDays") val durationDays: Int? = null
)

private data class RecoveryCardDto(
    @SerializedName("assessment") val assessment: RecoveryAssessmentDto? = null,
    @SerializedName("actions") val actions: List<RecoveryCardActionDto>? = null,
    @SerializedName("signalsSaved") val signalsSaved: Boolean? = null,
    @SerializedName("activeSessionId") val activeSessionId: Long? = null,
    @SerializedName("safety") val safety: String? = null
)

internal fun parseRecoveryCard(root: JsonObject): AiActionCard.RecoveryCard? {
    val dto = runCatching { recoveryGson.fromJson(root, RecoveryCardDto::class.java) }.getOrNull() ?: return null
    val assessment = dto.assessment?.toDomain() ?: return null
    val painSafety = dto.safety.equals("PAIN", ignoreCase = true) || assessment.isPainSafety
    val actions = if (painSafety) {
        emptyList()
    } else {
        dto.actions.safeMapNotNull { a ->
            val id = a.id?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return@safeMapNotNull null
            if (id != RecoveryCardAction.CREATE_DELOAD_PLAN && id != RecoveryCardAction.MONITOR_FIRST) return@safeMapNotNull null
            RecoveryCardAction(id = id, label = a.label, durationDays = a.durationDays?.coerceIn(3, 5))
        }
    }
    return AiActionCard.RecoveryCard(
        assessment = assessment,
        actions = actions,
        signalsSaved = dto.signalsSaved ?: false,
        activeSessionId = dto.activeSessionId,
        safetyPain = painSafety
    )
}

package com.calisthenics.ai.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Wire DTOs for the Adaptive Recovery & Deload API (/api/v1/recovery). camelCase wire names.
 * All fields are nullable on purpose: "not reported" must never be defaulted to a number.
 */

data class RecoveryObservationDto(
    @SerializedName("code") val code: String? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("severity") val severity: String? = null
)

data class RecoveryRecommendationDto(
    @SerializedName("action") val action: String? = null,
    @SerializedName("durationDays") val durationDays: Int? = null,
    @SerializedName("requiresConfirmation") val requiresConfirmation: Boolean? = null
)

data class RecoveryAssessmentDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("trend") val trend: String? = null,
    @SerializedName("confidence") val confidence: String? = null,
    @SerializedName("fatigueClass") val fatigueClass: String? = null,
    @SerializedName("observations") val observations: List<RecoveryObservationDto>? = null,
    @SerializedName("dataPoints") val dataPoints: Int? = null,
    @SerializedName("recommendation") val recommendation: RecoveryRecommendationDto? = null,
    @SerializedName("createdAt") val createdAt: String? = null,
    @SerializedName("sessionId") val sessionId: Long? = null
)

data class RecoveryCheckinRequestDto(
    @SerializedName("checkinDate") val checkinDate: String? = null,
    @SerializedName("energy") val energy: Int? = null,
    @SerializedName("fatigue") val fatigue: Int? = null,
    @SerializedName("sleepHours") val sleepHours: Double? = null,
    @SerializedName("sleepQuality") val sleepQuality: Int? = null,
    @SerializedName("soreness") val soreness: Int? = null,
    @SerializedName("motivation") val motivation: Int? = null,
    @SerializedName("painLevel") val painLevel: Int? = null,
    @SerializedName("painArea") val painArea: String? = null,
    @SerializedName("notes") val notes: String? = null
)

data class RecoveryCheckinDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("checkinDate") val checkinDate: String? = null,
    @SerializedName("energy") val energy: Int? = null,
    @SerializedName("fatigue") val fatigue: Int? = null,
    @SerializedName("sleepHours") val sleepHours: Double? = null,
    @SerializedName("sleepQuality") val sleepQuality: Int? = null,
    @SerializedName("soreness") val soreness: Int? = null,
    @SerializedName("motivation") val motivation: Int? = null,
    @SerializedName("painLevel") val painLevel: Int? = null,
    @SerializedName("painArea") val painArea: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

/** PUT /checkins response: either `{checkin, assessment}` or flat checkin fields plus `assessment`. */
data class RecoveryCheckinResponseDto(
    @SerializedName("checkin") val checkin: RecoveryCheckinDto? = null,
    @SerializedName("assessment") val assessment: RecoveryAssessmentDto? = null,
    // flat form
    @SerializedName("id") val id: Long? = null,
    @SerializedName("checkinDate") val checkinDate: String? = null,
    @SerializedName("energy") val energy: Int? = null,
    @SerializedName("fatigue") val fatigue: Int? = null,
    @SerializedName("sleepHours") val sleepHours: Double? = null,
    @SerializedName("sleepQuality") val sleepQuality: Int? = null,
    @SerializedName("soreness") val soreness: Int? = null,
    @SerializedName("motivation") val motivation: Int? = null,
    @SerializedName("painLevel") val painLevel: Int? = null,
    @SerializedName("painArea") val painArea: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("createdAt") val createdAt: String? = null
)

data class RecoveryTrendPointDto(
    @SerializedName("date") val date: String? = null,
    @SerializedName("energy") val energy: Double? = null,
    @SerializedName("fatigue") val fatigue: Double? = null,
    @SerializedName("sleepHours") val sleepHours: Double? = null,
    @SerializedName("soreness") val soreness: Double? = null,
    @SerializedName("trainingLoad") val trainingLoad: Double? = null
)

data class StartMonitoringRequestDto(
    @SerializedName("durationDays") val durationDays: Int,
    @SerializedName("conversationId") val conversationId: Long? = null
)

data class MonitoringSessionDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("durationDays") val durationDays: Int? = null,
    @SerializedName("startDate") val startDate: String? = null,
    @SerializedName("endDate") val endDate: String? = null,
    @SerializedName("daysElapsed") val daysElapsed: Int? = null,
    @SerializedName("checkinsSubmitted") val checkinsSubmitted: Int? = null,
    @SerializedName("expectedCheckins") val expectedCheckins: Int? = null,
    @SerializedName("planUnchanged") val planUnchanged: Boolean? = null,
    @SerializedName("planId") val planId: Long? = null,
    @SerializedName("latestAssessment") val latestAssessment: RecoveryAssessmentDto? = null,
    @SerializedName("finalAssessment") val finalAssessment: RecoveryAssessmentDto? = null,
    @SerializedName("finalRecommendation") val finalRecommendation: RecoveryRecommendationDto? = null
)

data class DeloadPreviewRequestDto(
    @SerializedName("assessmentId") val assessmentId: Long? = null,
    @SerializedName("sessionId") val sessionId: Long? = null,
    @SerializedName("durationDays") val durationDays: Int? = null
)

data class DeloadApproveRequestDto(
    @SerializedName("activate") val activate: Boolean = false
)

data class CompleteReturnRequestDto(
    @SerializedName("reactivateSourcePlan") val reactivateSourcePlan: Boolean = false
)

data class DeloadPrescriptionDto(
    @SerializedName("sets") val sets: Int? = null,
    @SerializedName("reps") val reps: Int? = null,
    @SerializedName("holdSec") val holdSec: Int? = null
)

data class DeloadExerciseDto(
    @SerializedName("exerciseId") val exerciseId: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("before") val before: DeloadPrescriptionDto? = null,
    @SerializedName("after") val after: DeloadPrescriptionDto? = null,
    @SerializedName("note") val note: String? = null
)

data class DeloadScheduleDayDto(
    @SerializedName("dayOfWeek") val dayOfWeek: String? = null,
    @SerializedName("sessionType") val sessionType: String? = null,
    @SerializedName("exercises") val exercises: List<DeloadExerciseDto>? = null
)

data class DeloadWorkloadSideDto(
    @SerializedName("weeklySets") val weeklySets: Int? = null,
    @SerializedName("sessions") val sessions: Int? = null,
    @SerializedName("avgRpe") val avgRpe: Double? = null
)

data class DeloadWorkloadDto(
    @SerializedName("before") val before: DeloadWorkloadSideDto? = null,
    @SerializedName("after") val after: DeloadWorkloadSideDto? = null
)

data class DeloadReturnStepDto(
    @SerializedName("weekOffset") val weekOffset: Int? = null,
    @SerializedName("volumePercent") val volumePercent: Int? = null,
    @SerializedName("note") val note: String? = null
)

data class DeloadPlanPreviewDto(
    @SerializedName("adjustmentId") val adjustmentId: Long? = null,
    @SerializedName("planType") val planType: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("sourcePlanId") val sourcePlanId: Long? = null,
    @SerializedName("sourcePlanName") val sourcePlanName: String? = null,
    @SerializedName("newPlanId") val newPlanId: Long? = null,
    @SerializedName("durationDays") val durationDays: Int? = null,
    @SerializedName("volumeTargetPercent") val volumeTargetPercent: Int? = null,
    @SerializedName("intensity") val intensity: String? = null,
    @SerializedName("avoidFailure") val avoidFailure: Boolean? = null,
    @SerializedName("requiresConfirmation") val requiresConfirmation: Boolean? = null,
    @SerializedName("rationale") val rationale: List<String>? = null,
    @SerializedName("workload") val workload: DeloadWorkloadDto? = null,
    @SerializedName("schedule") val schedule: List<DeloadScheduleDayDto>? = null,
    @SerializedName("returnToNormal") val returnToNormal: List<DeloadReturnStepDto>? = null,
    @SerializedName("expiresAt") val expiresAt: String? = null
)

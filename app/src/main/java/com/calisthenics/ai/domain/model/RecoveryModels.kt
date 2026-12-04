package com.calisthenics.ai.domain.model

enum class RecoveryStatus {
    NORMAL, MONITORING, RECOVERY_CONCERN, CONSIDER_DELOAD, PAIN_REQUIRES_ATTENTION, UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): RecoveryStatus =
            entries.firstOrNull { it != UNKNOWN && it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

enum class RecoveryTrend {
    IMPROVING, STABLE, DECLINING, INSUFFICIENT_DATA;

    companion object {
        /** Unknown or missing trend is honestly treated as insufficient data. */
        fun fromRaw(raw: String?): RecoveryTrend =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: INSUFFICIENT_DATA
    }
}

enum class RecoveryConfidence {
    LOW, MEDIUM, HIGH;

    companion object {
        fun fromRaw(raw: String?): RecoveryConfidence =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LOW
    }
}

enum class RecoveryFatigueClass {
    NONE, TEMPORARY_FATIGUE, ACCUMULATED_FATIGUE, INSUFFICIENT_SLEEP, INCOMPLETE_MUSCLE_RECOVERY, POTENTIAL_INJURY, UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): RecoveryFatigueClass =
            entries.firstOrNull { it != UNKNOWN && it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

enum class RecoveryAction {
    CONTINUE, MONITOR_FIRST, REDUCE_WORKLOAD, CREATE_DELOAD, SEEK_ATTENTION, UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): RecoveryAction =
            entries.firstOrNull { it != UNKNOWN && it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

data class RecoveryObservation(
    val code: String,
    val text: String,
    val severity: String?
)

data class RecoveryRecommendation(
    val action: RecoveryAction,
    val durationDays: Int?,
    val requiresConfirmation: Boolean
)

data class RecoveryAssessment(
    val id: Long?,
    val status: RecoveryStatus,
    val trend: RecoveryTrend,
    val confidence: RecoveryConfidence,
    val fatigueClass: RecoveryFatigueClass,
    val observations: List<RecoveryObservation>,
    val dataPoints: Int,
    val recommendation: RecoveryRecommendation?,
    val createdAt: String?,
    val sessionId: Long? = null
) {
    val isPainSafety: Boolean
        get() = status == RecoveryStatus.PAIN_REQUIRES_ATTENTION ||
            recommendation?.action == RecoveryAction.SEEK_ATTENTION

    /** Deload CTA only when not a pain/safety state and the engine actually recommends it. */
    val canOfferDeload: Boolean
        get() = !isPainSafety && (
            status == RecoveryStatus.CONSIDER_DELOAD ||
                recommendation?.action == RecoveryAction.CREATE_DELOAD ||
                recommendation?.action == RecoveryAction.REDUCE_WORKLOAD
            )

    val canOfferMonitoring: Boolean
        get() = !isPainSafety && recommendation?.action != RecoveryAction.CONTINUE &&
            status != RecoveryStatus.NORMAL
}

/** Each numeric field is nullable: null means "not reported" and is never defaulted. */
data class RecoveryCheckin(
    val id: Long?,
    val date: String?,
    val energy: Int?,
    val fatigue: Int?,
    val sleepHours: Double?,
    val sleepQuality: Int?,
    val soreness: Int?,
    val motivation: Int?,
    val painLevel: Int?,
    val painArea: String?,
    val notes: String?,
    val source: String?
)

data class RecoveryCheckinDraft(
    val energy: Int? = null,
    val fatigue: Int? = null,
    val sleepHours: Double? = null,
    val sleepQuality: Int? = null,
    val soreness: Int? = null,
    val motivation: Int? = null,
    val painLevel: Int? = null,
    val painArea: String? = null,
    val notes: String? = null
) {
    /** At least one signal is required (notes alone / pain area alone do not count). */
    val hasSignal: Boolean
        get() = energy != null || fatigue != null || sleepHours != null || sleepQuality != null ||
            soreness != null || motivation != null || painLevel != null
}

data class RecoveryCheckinResult(
    val checkin: RecoveryCheckin?,
    val assessment: RecoveryAssessment?
)

/** One day on the chart. null metric = no data that day (rendered as a gap, never interpolated). */
data class RecoveryTrendPoint(
    val date: String,
    val energy: Double?,
    val fatigue: Double?,
    val sleepHours: Double?,
    val soreness: Double?,
    val trainingLoad: Double?
) {
    val hasAnyWellness: Boolean get() = energy != null || fatigue != null || sleepHours != null || soreness != null
}

enum class MonitoringStatus {
    ACTIVE, COMPLETED, CANCELLED, UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): MonitoringStatus =
            entries.firstOrNull { it != UNKNOWN && it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

data class RecoveryMonitoringSession(
    val id: Long,
    val status: MonitoringStatus,
    val durationDays: Int,
    val startDate: String?,
    val endDate: String?,
    val daysElapsed: Int,
    val checkinsSubmitted: Int,
    val expectedCheckins: Int,
    val planId: Long?,
    val latestAssessment: RecoveryAssessment?,
    val finalAssessment: RecoveryAssessment?,
    val finalRecommendation: RecoveryRecommendation?
) {
    /** The original plan is never modified by monitoring (contract). */
    val planUnchanged: Boolean get() = true
    val isActive: Boolean get() = status == MonitoringStatus.ACTIVE
    val isCompleted: Boolean get() = status == MonitoringStatus.COMPLETED
    val progressFraction: Float
        get() = if (expectedCheckins <= 0) 0f else (checkinsSubmitted.toFloat() / expectedCheckins).coerceIn(0f, 1f)
    val isPeriodOver: Boolean get() = daysElapsed >= durationDays
}

enum class DeloadAdjustmentStatus {
    PENDING_APPROVAL, APPROVED, REJECTED, EXPIRED, ACTIVE, COMPLETED, UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): DeloadAdjustmentStatus =
            entries.firstOrNull { it != UNKNOWN && it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

data class DeloadPrescription(val sets: Int?, val reps: Int?, val holdSec: Int?)

data class DeloadExercise(
    val exerciseId: Long?,
    val name: String,
    val role: String?,
    val before: DeloadPrescription?,
    val after: DeloadPrescription?,
    val note: String?
)

data class DeloadScheduleDay(
    val dayOfWeek: String?,
    val sessionType: String?,
    val exercises: List<DeloadExercise>
)

data class DeloadWorkloadSide(val weeklySets: Int?, val sessions: Int?, val avgRpe: Double?)

data class DeloadReturnStep(val weekOffset: Int, val volumePercent: Int?, val note: String?)

data class DeloadPlanPreview(
    val adjustmentId: Long,
    val status: DeloadAdjustmentStatus,
    val sourcePlanId: Long?,
    val sourcePlanName: String?,
    val newPlanId: Long?,
    val durationDays: Int?,
    val volumeTargetPercent: Int?,
    val intensity: String?,
    val avoidFailure: Boolean,
    val rationale: List<String>,
    val workloadBefore: DeloadWorkloadSide?,
    val workloadAfter: DeloadWorkloadSide?,
    val schedule: List<DeloadScheduleDay>,
    val returnToNormal: List<DeloadReturnStep>,
    val expiresAt: String?
) {
    val isPending: Boolean get() = status == DeloadAdjustmentStatus.PENDING_APPROVAL
}

/** Chat action offered by a RECOVERY_CARD message. */
data class RecoveryCardAction(val id: String, val label: String?, val durationDays: Int?) {
    companion object {
        const val CREATE_DELOAD_PLAN = "CREATE_DELOAD_PLAN"
        const val MONITOR_FIRST = "MONITOR_FIRST"
    }
}

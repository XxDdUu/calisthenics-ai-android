package com.calisthenics.ai.data.remote.dto

import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.MuscleTrainingStatus
import com.calisthenics.ai.domain.model.MuscleVolumeMetric
import com.google.gson.annotations.SerializedName
import java.util.Locale

data class PersonalRecordDto(
    val id: Long = 0L,
    val exerciseId: Long? = null,
    val exerciseName: String = "",
    @SerializedName("prType", alternate = ["recordType"])
    val recordType: String = "",
    @SerializedName("value", alternate = ["recordValue"])
    val recordValue: Double = 0.0,
    val unit: String? = null,
    @SerializedName("formattedValue", alternate = ["formattedRecord"])
    val formattedValue: String? = null,
    val formattedPrevious: String? = null,
    val previousRecordValue: Double? = null,
    val improvementPercentage: Double? = null,
    val achievedAt: String = "",
    @SerializedName("workoutSessionId", alternate = ["sessionId"])
    val workoutSessionId: Long? = null,
    val notes: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    val displayFormattedValue: String
        get() = formattedValue?.takeIf { it.isNotBlank() }
            ?: run {
                val numStr = if (recordValue % 1.0 == 0.0) "${recordValue.toLong()}" else "$recordValue"
                val u = unit ?: when (recordType) {
                    "MAX_WEIGHT" -> "kg"
                    "MAX_REPS", "BODYWEIGHT" -> "reps"
                    "MAX_HOLD", "MAX_DURATION" -> "seconds"
                    "MAX_DISTANCE" -> "km"
                    else -> ""
                }
                when (recordType) {
                    "MAX_WEIGHT" -> "+$numStr $u"
                    "MAX_REPS", "BODYWEIGHT" -> "$numStr $u"
                    "MAX_HOLD" -> "$numStr $u hold"
                    else -> if (u.isNotBlank()) "$numStr $u" else numStr
                }
            }
}

data class CreatePrRequestDto(
    val exerciseId: Long? = null,
    val exerciseName: String? = null,
    @SerializedName("prType", alternate = ["recordType"])
    val prType: String,
    @SerializedName("value", alternate = ["recordValue"])
    val value: Double,
    val unit: String,
    val achievedAt: String,
    val notes: String? = null
)

data class UpdatePrRequestDto(
    @SerializedName("prType", alternate = ["recordType"])
    val prType: String? = null,
    @SerializedName("value", alternate = ["recordValue"])
    val value: Double? = null,
    val unit: String? = null,
    val achievedAt: String? = null,
    val notes: String? = null
)

data class SharePrRequestDto(
    val recipientId: Long? = null,
    val clientMessageId: String? = null
)

data class BatchSharePrRequestDto(
    val prIds: List<Long>,
    val recipientId: Long? = null,
    val clientMessageId: String? = null
)

data class SharedPersonalRecordDto(
    val id: Long = 0L,
    val personalRecord: PersonalRecordDto = PersonalRecordDto(),
    @SerializedName("clientUserId", alternate = ["clientId"])
    val clientUserId: Long = 0L,
    val clientName: String = "",
    val clientAvatarUrl: String? = null,
    @SerializedName("coachUserId", alternate = ["coachId"])
    val coachUserId: Long = 0L,
    val coachName: String = "",
    val sharedAt: String = "",
    val coachFeedback: String? = null,
    val feedbackAt: String? = null,
    val rating: Int? = null,
    @SerializedName("isRead", alternate = ["read"])
    val isRead: Boolean = false,
    val readAt: String? = null,
    val status: String = "SHARED",
    val conversationId: Long? = null,
    val chatMessageId: Long? = null
)

data class CoachFeedbackRequestDto(
    @SerializedName("message", alternate = ["feedback"])
    val message: String,
    val rating: Int? = null
) {
    val feedback: String get() = message
}

data class NotificationDto(
    val id: Long = 0L,
    val recipientId: Long? = null,
    val recipientUserId: Long? = null,
    val senderId: Long? = null,
    val senderName: String? = null,
    val senderAvatarUrl: String? = null,
    val type: String? = null,
    val notificationType: String = "",
    val referenceId: Long? = null,
    val relatedEntityType: String? = null,
    val relatedEntityId: Long? = null,
    val deepLink: String? = null,
    val title: String = "",
    val message: String = "",
    @com.google.gson.annotations.SerializedName(value = "isRead", alternate = ["read"])
    val isRead: Boolean = false,
    val createdAt: String = "",
    val readAt: String? = null
) {
    val resolvedType: String
        get() = type?.takeIf { it.isNotBlank() } ?: notificationType

    val resolvedEntityId: Long?
        get() = relatedEntityId ?: referenceId
}

data class ProgressChartDataPointDto(
    val date: String = "",
    val value: Double = 0.0,
    val reps: Int? = null,
    val weightKg: Double? = null,
    val durationSeconds: Int? = null,
    val totalVolume: Double? = null,
    val isPersonalRecord: Boolean = false,
    val sessionId: Long? = null
)

data class ProgressiveOverloadComparisonDto(
    val metricName: String = "",
    val previousValue: Double = 0.0,
    val currentValue: Double = 0.0,
    val difference: Double = 0.0,
    val percentageChange: Double = 0.0,
    val improved: Boolean = false
)

data class ExerciseHistorySetDto(
    val setNumber: Int = 1,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val completed: Boolean = true,
    val isPr: Boolean = false
)

data class ExerciseHistorySessionDto(
    val sessionId: Long = 0L,
    val sessionTitle: String = "",
    val workoutDate: String = "",
    val completedAt: String? = null,
    val totalVolume: Double = 0.0,
    val sets: List<ExerciseHistorySetDto> = emptyList()
)

data class ExerciseProgressDto(
    val exerciseId: Long = 0L,
    val exerciseName: String = "",
    @SerializedName("exerciseCategory", alternate = ["category"])
    val exerciseCategory: String = "",
    @SerializedName("totalSessionsCompleted", alternate = ["totalCompletedSessions"])
    val totalSessionsCompleted: Long = 0,
    @SerializedName("totalSetsCompleted", alternate = ["totalSets"])
    val totalSetsCompleted: Long = 0,
    @SerializedName("totalRepsCompleted", alternate = ["totalReps"])
    val totalRepsCompleted: Long = 0,
    val maxWeightKg: Double? = null,
    val maxReps: Int? = null,
    val maxHoldDurationSeconds: Int? = null,
    @SerializedName("bestSetSummary", alternate = ["bestSet"])
    val bestSetSummary: String? = null,
    val lastPerformedDate: String? = null,
    @SerializedName("overloadComparison", alternate = ["latestVsPrevious"])
    val overloadComparison: ProgressiveOverloadComparisonDto? = null,
    val chartData: List<ProgressChartDataPointDto> = emptyList(),
    @SerializedName("history", alternate = ["sessions"])
    val history: List<ExerciseHistorySessionDto> = emptyList(),
    val description: String? = null,
    val instructions: String? = null,
    val difficulty: String? = null,
    val targetMuscles: String? = null,
    val secondaryMuscles: String? = null,
    val primaryMuscles: List<String> = emptyList(),
    val primaryMuscleIds: List<String> = emptyList(),
    val secondaryMuscleIds: List<String> = emptyList()
)

data class MuscleGroupDto(
    val id: String = "",
    val displayName: String = "",
    val region: String = "",
    val primaryView: String = "",
    val views: List<String> = emptyList(),
    val svgElementIds: List<String> = emptyList(),
    val displayOrder: Int = 0
)

data class MuscleVolumeDistributionDto(
    val muscleId: String = "",
    val displayName: String = "",
    val region: String = "",
    val primaryView: String = "",
    val views: List<String> = emptyList(),
    val svgElementIds: List<String> = emptyList(),
    val primarySets: Int = 0,
    val secondarySets: Int = 0,
    val effectiveSets: Double = 0.0,
    val primaryReps: Int = 0,
    val secondaryReps: Int = 0,
    val primaryHoldSeconds: Int = 0,
    val secondaryHoldSeconds: Int = 0,
    val primaryVolumeKg: Double = 0.0,
    val secondaryVolumeKg: Double = 0.0,
    val distributionPercentage: Double = 0.0,
    val activationIntensity: Double = 0.0,
    val trainingStatus: String = MuscleTrainingStatus.UNDERTRAINED.name
)

data class WeeklyMuscleAnalyticsDto(
    val startDate: String = "",
    val endDate: String = "",
    val totalCompletedWorkouts: Int = 0,
    val totalCompletedSets: Int = 0,
    val totalEffectiveSets: Double = 0.0,
    val muscles: List<MuscleVolumeDistributionDto> = emptyList(),
    val regionDistribution: Map<String, Double> = emptyMap(),
    val undertrainedMuscles: List<String> = emptyList(),
    val optimalMuscles: List<String> = emptyList(),
    val overloadedMuscles: List<String> = emptyList(),
    val caveats: List<String> = emptyList()
)

data class WeeklyAnalyticsDto(
    val startDate: String = "",
    val endDate: String = "",
    @SerializedName("totalWorkouts", alternate = ["currentWeekWorkouts"])
    val totalWorkouts: Long = 0,
    @SerializedName("totalSets", alternate = ["currentWeekSets"])
    val totalSets: Long = 0,
    @SerializedName("totalReps", alternate = ["currentWeekReps"])
    val totalReps: Long = 0,
    @SerializedName("totalVolumeKg", alternate = ["currentWeekVolume"])
    val totalVolumeKg: Double = 0.0,
    @SerializedName("totalDurationSeconds", alternate = ["currentWeekDurationSeconds"])
    val totalDurationSeconds: Long = 0,
    val activeDays: Int = 0,
    val comparisonVsPreviousWeek: Map<String, Double> = emptyMap(),
    @SerializedName("workoutsPerDay", alternate = ["dailyWorkouts"])
    val workoutsPerDay: Map<String, Long> = emptyMap(),
    @SerializedName("muscleMap")
    val muscleMap: WeeklyMuscleAnalyticsDto? = null
)

data class MonthlyAnalyticsDto(
    val yearMonth: String = "",
    @SerializedName("totalWorkouts", alternate = ["completedWorkouts"])
    val totalWorkouts: Long = 0,
    val totalSets: Long = 0,
    val totalReps: Long = 0,
    @SerializedName("totalVolumeKg", alternate = ["totalVolume"])
    val totalVolumeKg: Double = 0.0,
    val activeDays: Int = 0,
    val weeklyBreakdown: Map<String, Long> = emptyMap()
)

data class TrainingInsightsDto(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val weeklyFrequency: Double = 0.0,
    val activeDaysCount: Int = 0,
    val insights: List<String> = emptyList(),
    val recentPRs: List<PersonalRecordDto> = emptyList()
)

data class TrainingOverviewDto(
    @SerializedName("totalWorkoutsCompleted", alternate = ["totalWorkouts"])
    val totalWorkoutsCompleted: Long = 0,
    @SerializedName("currentStreakDays", alternate = ["currentStreak"])
    val currentStreakDays: Int = 0,
    @SerializedName("longestStreakDays", alternate = ["longestStreak"])
    val longestStreakDays: Int = 0,
    @SerializedName("activeDaysThisMonth", alternate = ["totalActiveDays"])
    val activeDaysThisMonth: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val totalExercisesTracked: Long = 0,
    @SerializedName("totalPersonalRecords", alternate = ["totalPRs"])
    val totalPersonalRecords: Long = 0,
    val recentPRs: List<PersonalRecordDto> = emptyList()
)

fun parseMuscleTrainingStatus(raw: String?): MuscleTrainingStatus {
    val normalized = raw
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.uppercase(Locale.US)
        ?.replace('-', '_')
        ?.replace(' ', '_')
        ?: return MuscleTrainingStatus.UNDERTRAINED

    return when (normalized) {
        "UNDERTRAINED", "UNDER_TRAINED", "NONE", "INACTIVE" -> MuscleTrainingStatus.UNDERTRAINED
        "LOW" -> MuscleTrainingStatus.LOW
        "OPTIMAL", "MODERATE", "BALANCED" -> MuscleTrainingStatus.OPTIMAL
        "HIGH" -> MuscleTrainingStatus.HIGH
        "OVERLOADED", "OVERLOAD", "EXCESSIVE" -> MuscleTrainingStatus.OVERLOADED
        else -> MuscleTrainingStatus.entries.firstOrNull { it.name == normalized }
            ?: MuscleTrainingStatus.UNDERTRAINED
    }
}

fun WeeklyMuscleAnalyticsDto.toDomainMetrics(): Map<CanonicalMuscleId, MuscleVolumeMetric> {
    @Suppress("UNCHECKED_CAST")
    val safeMuscles = (muscles as? List<MuscleVolumeDistributionDto>).orEmpty()
    if (safeMuscles.isEmpty()) return emptyMap()

    val result = linkedMapOf<CanonicalMuscleId, MuscleVolumeMetric>()
    for (item in safeMuscles) {
        val canonical = CanonicalMuscleId.fromId(item.muscleId)
            ?: CanonicalMuscleId.fromId(item.displayName)
            ?: continue

        val parsedStatus = parseMuscleTrainingStatus(item.trainingStatus)
        val clampedIntensity = item.activationIntensity.toFloat().let {
            if (it.isNaN()) 0f else it.coerceIn(0f, 1f)
        }
        val existing = result[canonical]
        if (existing == null) {
            result[canonical] = MuscleVolumeMetric(
                muscle = canonical,
                primarySets = item.primarySets.coerceAtLeast(0),
                secondarySets = item.secondarySets.coerceAtLeast(0),
                effectiveSets = item.effectiveSets.coerceAtLeast(0.0),
                primaryReps = item.primaryReps.coerceAtLeast(0),
                secondaryReps = item.secondaryReps.coerceAtLeast(0),
                primaryHoldSeconds = item.primaryHoldSeconds.coerceAtLeast(0),
                secondaryHoldSeconds = item.secondaryHoldSeconds.coerceAtLeast(0),
                primaryVolumeKg = item.primaryVolumeKg.coerceAtLeast(0.0),
                secondaryVolumeKg = item.secondaryVolumeKg.coerceAtLeast(0.0),
                distributionPercentage = item.distributionPercentage.coerceAtLeast(0.0),
                activationIntensity = clampedIntensity,
                trainingStatus = parsedStatus
            )
        } else {
            result[canonical] = existing.copy(
                primarySets = existing.primarySets + item.primarySets.coerceAtLeast(0),
                secondarySets = existing.secondarySets + item.secondarySets.coerceAtLeast(0),
                effectiveSets = existing.effectiveSets + item.effectiveSets.coerceAtLeast(0.0),
                primaryReps = existing.primaryReps + item.primaryReps.coerceAtLeast(0),
                secondaryReps = existing.secondaryReps + item.secondaryReps.coerceAtLeast(0),
                primaryHoldSeconds = existing.primaryHoldSeconds + item.primaryHoldSeconds.coerceAtLeast(0),
                secondaryHoldSeconds = existing.secondaryHoldSeconds + item.secondaryHoldSeconds.coerceAtLeast(0),
                primaryVolumeKg = existing.primaryVolumeKg + item.primaryVolumeKg.coerceAtLeast(0.0),
                secondaryVolumeKg = existing.secondaryVolumeKg + item.secondaryVolumeKg.coerceAtLeast(0.0),
                distributionPercentage = existing.distributionPercentage + item.distributionPercentage.coerceAtLeast(0.0),
                activationIntensity = maxOf(existing.activationIntensity, clampedIntensity),
                trainingStatus = if (parsedStatus.ordinal > existing.trainingStatus.ordinal) parsedStatus else existing.trainingStatus
            )
        }
    }
    return result
}

fun WeeklyMuscleAnalyticsDto.isMuscleMapEmpty(): Boolean {
    @Suppress("UNCHECKED_CAST")
    val safeMuscles = (muscles as? List<MuscleVolumeDistributionDto>).orEmpty()
    val hasActiveMuscle = safeMuscles.any {
        it.effectiveSets > 0.0 ||
            it.primarySets > 0 ||
            it.secondarySets > 0 ||
            it.primaryReps > 0 ||
            it.secondaryReps > 0 ||
            it.primaryHoldSeconds > 0 ||
            it.secondaryHoldSeconds > 0 ||
            it.primaryVolumeKg > 0.0 ||
            it.secondaryVolumeKg > 0.0
    }
    return totalCompletedWorkouts <= 0 &&
        totalCompletedSets <= 0 &&
        totalEffectiveSets <= 0.0 &&
        !hasActiveMuscle
}

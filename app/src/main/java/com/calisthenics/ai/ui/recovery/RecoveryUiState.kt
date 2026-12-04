package com.calisthenics.ai.ui.recovery

import com.calisthenics.ai.domain.model.DeloadPlanPreview
import com.calisthenics.ai.domain.model.RecoveryAssessment
import com.calisthenics.ai.domain.model.RecoveryCheckin
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.model.RecoveryMonitoringSession
import com.calisthenics.ai.domain.model.RecoveryTrendPoint

enum class RecoveryMetric(
    val label: String,
    val minValue: Float,
    val maxValue: Float,
    val unit: String = ""
) {
    ENERGY("Energy", 1f, 5f, "/5"),
    FATIGUE("Fatigue", 1f, 5f, "/5"),
    SORENESS("Soreness", 1f, 5f, "/5"),
    SLEEP("Sleep", 0f, 12f, "h");

    fun extractValue(point: RecoveryTrendPoint): Double? = when (this) {
        ENERGY -> point.energy
        FATIGUE -> point.fatigue
        SORENESS -> point.soreness
        SLEEP -> point.sleepHours
    }
}

data class RecoveryUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSubmittingCheckin: Boolean = false,
    val isStartingMonitoring: Boolean = false,
    val isCompletingMonitoring: Boolean = false,
    val isCancellingMonitoring: Boolean = false,
    val isCreatingDeloadPreview: Boolean = false,
    val isLoadingPreview: Boolean = false,
    val isApprovingDeload: Boolean = false,
    val isRejectingDeload: Boolean = false,
    val assessment: RecoveryAssessment? = null,
    val monitoringSession: RecoveryMonitoringSession? = null,
    val checkins: List<RecoveryCheckin> = emptyList(),
    val trendPoints: List<RecoveryTrendPoint> = emptyList(),
    val trendDays: Int = 14,
    val selectedMetric: RecoveryMetric = RecoveryMetric.ENERGY,
    val checkinDraft: RecoveryCheckinDraft = RecoveryCheckinDraft(),
    val isCheckinSheetOpen: Boolean = false,
    val showMonitoringDialog: Boolean = false,
    val selectedMonitoringDays: Int = 4,
    val activePreview: DeloadPlanPreview? = null,
    val showApprovalDialog: Boolean = false,
    val activateOnApprove: Boolean = false,
    val error: String? = null,
    val snackbarMessage: String? = null,
    val pendingNavigateToDeloadId: Long? = null
) {
    val isBusy: Boolean
        get() = isSubmittingCheckin || isStartingMonitoring || isCompletingMonitoring ||
            isCancellingMonitoring || isCreatingDeloadPreview || isApprovingDeload || isRejectingDeload
}

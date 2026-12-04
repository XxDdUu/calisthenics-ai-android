package com.calisthenics.ai.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.domain.model.DeloadAdjustmentStatus
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.repository.RecoveryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecoveryViewModel @Inject constructor(
    private val recoveryRepository: RecoveryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecoveryUiState())
    val uiState: StateFlow<RecoveryUiState> = _uiState.asStateFlow()

    fun loadDashboard(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.assessment == null && it.checkins.isEmpty(),
                    isRefreshing = isRefresh,
                    error = null
                )
            }

            val days = _uiState.value.trendDays
            val assessmentDeferred = async { recoveryRepository.getCurrentAssessment() }
            val monitoringDeferred = async { recoveryRepository.getCurrentMonitoring() }
            val checkinsDeferred = async { recoveryRepository.getCheckins(30) }
            val trendDeferred = async { recoveryRepository.getTrend(days) }

            val assessmentRes = assessmentDeferred.await()
            val monitoringRes = monitoringDeferred.await()
            val checkinsRes = checkinsDeferred.await()
            val trendRes = trendDeferred.await()

            val firstError = listOf(
                assessmentRes.exceptionOrNull(),
                monitoringRes.exceptionOrNull(),
                checkinsRes.exceptionOrNull(),
                trendRes.exceptionOrNull()
            ).firstOrNull()?.localizedMessage

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    assessment = assessmentRes.getOrElse { state.assessment },
                    monitoringSession = monitoringRes.getOrElse { state.monitoringSession },
                    checkins = checkinsRes.getOrElse { state.checkins },
                    trendPoints = trendRes.getOrElse { state.trendPoints },
                    error = firstError
                )
            }
        }
    }

    fun selectTrendDays(days: Int) {
        val clamped = days.coerceIn(7, 30)
        if (_uiState.value.trendDays == clamped) return
        _uiState.update { it.copy(trendDays = clamped) }
        viewModelScope.launch {
            recoveryRepository.getTrend(clamped)
                .onSuccess { points ->
                    _uiState.update { it.copy(trendPoints = points) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(error = err.localizedMessage ?: "Failed to load trend") }
                }
        }
    }

    fun selectMetric(metric: RecoveryMetric) {
        _uiState.update { it.copy(selectedMetric = metric) }
    }

    fun openCheckinSheet() {
        _uiState.update { it.copy(isCheckinSheetOpen = true, error = null) }
    }

    fun closeCheckinSheet() {
        _uiState.update { it.copy(isCheckinSheetOpen = false) }
    }

    fun updateDraft(transform: (RecoveryCheckinDraft) -> RecoveryCheckinDraft) {
        _uiState.update { it.copy(checkinDraft = transform(it.checkinDraft)) }
    }

    fun submitCheckin(date: String? = null) {
        val draft = _uiState.value.checkinDraft
        if (!draft.hasSignal) {
            _uiState.update { it.copy(error = "Please report at least one recovery signal.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingCheckin = true, error = null) }
            recoveryRepository.submitCheckin(draft, date)
                .onSuccess { result ->
                    _uiState.update { state ->
                        val updatedCheckins = result.checkin?.let { saved ->
                            (listOf(saved) + state.checkins.filterNot {
                                (saved.id != null && it.id == saved.id) ||
                                    (saved.date != null && it.date == saved.date)
                            }).sortedByDescending { it.date.orEmpty() }
                        } ?: state.checkins

                        state.copy(
                            isSubmittingCheckin = false,
                            isCheckinSheetOpen = false,
                            checkinDraft = RecoveryCheckinDraft(),
                            assessment = result.assessment ?: state.assessment,
                            checkins = updatedCheckins,
                            snackbarMessage = "Recovery check-in saved"
                        )
                    }
                    // Refresh trend and monitoring progress silently
                    val days = _uiState.value.trendDays
                    val trendRes = async { recoveryRepository.getTrend(days) }
                    val monRes = async { recoveryRepository.getCurrentMonitoring() }
                    val newTrend = trendRes.await().getOrNull()
                    val newMon = monRes.await().getOrNull()
                    _uiState.update { state ->
                        state.copy(
                            trendPoints = newTrend ?: state.trendPoints,
                            monitoringSession = newMon ?: state.monitoringSession
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSubmittingCheckin = false,
                            error = err.localizedMessage ?: "Failed to save check-in"
                        )
                    }
                }
        }
    }

    fun openMonitoringDialog() {
        _uiState.update { it.copy(showMonitoringDialog = true) }
    }

    fun closeMonitoringDialog() {
        _uiState.update { it.copy(showMonitoringDialog = false) }
    }

    fun selectMonitoringDays(days: Int) {
        _uiState.update { it.copy(selectedMonitoringDays = days.coerceIn(3, 5)) }
    }

    fun startMonitoring(durationDays: Int = _uiState.value.selectedMonitoringDays, conversationId: Long? = null) {
        val clamped = durationDays.coerceIn(3, 5)
        viewModelScope.launch {
            _uiState.update { it.copy(isStartingMonitoring = true, showMonitoringDialog = false, error = null) }
            recoveryRepository.startMonitoring(clamped, conversationId)
                .onSuccess { session ->
                    _uiState.update {
                        it.copy(
                            isStartingMonitoring = false,
                            monitoringSession = session,
                            snackbarMessage = "Monitoring started for $clamped days. Your existing plan is unchanged."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isStartingMonitoring = false,
                            error = err.localizedMessage ?: "Failed to start monitoring"
                        )
                    }
                }
        }
    }

    fun completeMonitoring() {
        val sessionId = _uiState.value.monitoringSession?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCompletingMonitoring = true, error = null) }
            recoveryRepository.completeMonitoring(sessionId)
                .onSuccess { completed ->
                    _uiState.update {
                        it.copy(
                            isCompletingMonitoring = false,
                            monitoringSession = completed,
                            assessment = completed.finalAssessment ?: it.assessment,
                            snackbarMessage = "Monitoring assessment completed"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCompletingMonitoring = false,
                            error = err.localizedMessage ?: "Failed to complete monitoring"
                        )
                    }
                }
        }
    }

    fun cancelMonitoring() {
        val sessionId = _uiState.value.monitoringSession?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCancellingMonitoring = true, error = null) }
            recoveryRepository.cancelMonitoring(sessionId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isCancellingMonitoring = false,
                            monitoringSession = null,
                            snackbarMessage = "Monitoring cancelled. Your existing plan remains unchanged."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCancellingMonitoring = false,
                            error = err.localizedMessage ?: "Failed to cancel monitoring"
                        )
                    }
                }
        }
    }

    fun createDeloadPreview(
        assessmentId: Long? = _uiState.value.assessment?.id,
        sessionId: Long? = _uiState.value.monitoringSession?.id,
        durationDays: Int? = 7
    ) {
        if (_uiState.value.assessment?.isPainSafety == true) {
            _uiState.update {
                it.copy(error = "Pain requires attention. Please rest and consult a professional before creating a deload plan.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingDeloadPreview = true, error = null) }
            recoveryRepository.createDeloadPreview(
                assessmentId = assessmentId,
                sessionId = sessionId,
                durationDays = durationDays
            ).onSuccess { preview ->
                _uiState.update {
                    it.copy(
                        isCreatingDeloadPreview = false,
                        activePreview = preview,
                        pendingNavigateToDeloadId = preview.adjustmentId
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCreatingDeloadPreview = false,
                        error = err.localizedMessage ?: "Failed to generate deload preview"
                    )
                }
            }
        }
    }

    fun consumeNavigateToDeload() {
        _uiState.update { it.copy(pendingNavigateToDeloadId = null) }
    }

    fun loadDeloadPreview(adjustmentId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPreview = true, error = null) }
            recoveryRepository.getDeloadPreview(adjustmentId)
                .onSuccess { preview ->
                    _uiState.update {
                        it.copy(
                            isLoadingPreview = false,
                            activePreview = preview
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingPreview = false,
                            error = err.localizedMessage ?: "Failed to load deload preview"
                        )
                    }
                }
        }
    }

    fun openApprovalDialog() {
        _uiState.update { it.copy(showApprovalDialog = true) }
    }

    fun closeApprovalDialog() {
        _uiState.update { it.copy(showApprovalDialog = false) }
    }

    fun setActivateOnApprove(activate: Boolean) {
        _uiState.update { it.copy(activateOnApprove = activate) }
    }

    fun approveDeload() {
        val preview = _uiState.value.activePreview ?: return
        val activate = _uiState.value.activateOnApprove
        viewModelScope.launch {
            _uiState.update { it.copy(isApprovingDeload = true, showApprovalDialog = false, error = null) }
            recoveryRepository.approveDeload(preview.adjustmentId, activate)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            isApprovingDeload = false,
                            activePreview = updated,
                            snackbarMessage = if (activate) {
                                "Deload plan created and activated. Your original plan is preserved."
                            } else {
                                "Deload plan saved. Your original plan remains active and preserved."
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isApprovingDeload = false,
                            error = err.localizedMessage ?: "Failed to approve deload plan"
                        )
                    }
                }
        }
    }

    fun rejectDeload() {
        val preview = _uiState.value.activePreview ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isRejectingDeload = true, error = null) }
            recoveryRepository.rejectDeload(preview.adjustmentId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isRejectingDeload = false,
                            activePreview = preview.copy(status = DeloadAdjustmentStatus.REJECTED),
                            snackbarMessage = "Deload proposal declined. Your existing plan is unchanged."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRejectingDeload = false,
                            error = err.localizedMessage ?: "Failed to reject deload plan"
                        )
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}

package com.calisthenics.ai.ui.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.data.local.AccountSessionGuard
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.data.remote.dto.*
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.repository.AnalyticsRepository
import com.calisthenics.ai.domain.repository.CoachClientRepository
import com.calisthenics.ai.ui.components.anatomy.AnatomyViewMode
import com.calisthenics.ai.ui.components.anatomy.ContributionFilter
import com.calisthenics.ai.ui.pr.ShareRecipientOption
import com.calisthenics.ai.ui.pr.toShareRecipients
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject

data class TrainingAnalyticsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val overview: TrainingOverviewDto? = null,
    val weekly: WeeklyAnalyticsDto? = null,
    val monthly: MonthlyAnalyticsDto? = null,
    val insights: TrainingInsightsDto? = null,
    val sharedPrs: List<SharedPersonalRecordDto> = emptyList(),
    val shareRecipients: List<ShareRecipientOption> = emptyList(),
    val isLoadingRecipients: Boolean = false,
    val sharingPr: PersonalRecordDto? = null,
    val isSharingPr: Boolean = false,
    val shareError: String? = null,
    val shareSuccessMessage: String? = null,
    val weeklyMuscleMap: WeeklyMuscleAnalyticsDto? = null,
    val isLoadingMuscleMap: Boolean = false,
    val muscleMapError: String? = null,
    val selectedWeekOffset: Int = 0,
    val selectedMuscle: CanonicalMuscleId? = null,
    val muscleViewMode: AnatomyViewMode = AnatomyViewMode.DUAL,
    val contributionFilter: ContributionFilter = ContributionFilter.COMBINED_EFFECTIVE
)

@HiltViewModel
class TrainingAnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val coachClientRepository: CoachClientRepository? = null,
    private val accountSessionManager: AccountSessionManager = AccountSessionManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingAnalyticsUiState())
    val uiState: StateFlow<TrainingAnalyticsUiState> = _uiState.asStateFlow()

    private val sessionGuard = AccountSessionGuard(
        parentScope = viewModelScope,
        sessionManager = accountSessionManager,
        onSessionCleared = { _uiState.value = TrainingAnalyticsUiState() },
        onSessionActive = { loadAll() }
    )

    init {
        sessionGuard.startObserving()
        loadAll()
    }

    fun loadAll() {
        val targetWeekOffset = _uiState.value.selectedWeekOffset
        sessionGuard.launchScoped { captured ->
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    isLoadingMuscleMap = true,
                    muscleMapError = null
                )
            }
            val overviewResult = analyticsRepository.getTrainingOverview()
            val weeklyResult = analyticsRepository.getWeeklyAnalytics()
            val monthlyResult = analyticsRepository.getMonthlyAnalytics()
            val insightsResult = analyticsRepository.getTrainingInsights()
            val sharedPrsResult = analyticsRepository.getClientSharedPRs()
            val coachOverview = coachClientRepository?.loadOverview()?.getOrNull()
            val muscleMapResult = fetchMuscleMapSafely(targetWeekOffset)
            if (!sessionGuard.isCurrentSession(captured)) return@launchScoped

            if (overviewResult.isFailure && weeklyResult.isFailure && muscleMapResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMuscleMap = false,
                        error = overviewResult.exceptionOrNull()?.localizedMessage ?: "Failed to load analytics data."
                    )
                }
                return@launchScoped
            }

            val weeklyDto = weeklyResult.getOrNull()
            _uiState.update { current ->
                val sameOffset = current.selectedWeekOffset == targetWeekOffset
                val fallbackMap = if (targetWeekOffset == 0) weeklyDto?.muscleMap else null
                val resolvedMuscleMap = if (sameOffset) {
                    muscleMapResult.getOrNull() ?: fallbackMap
                } else {
                    current.weeklyMuscleMap
                }
                val resolvedMuscleMapError = when {
                    !sameOffset -> current.muscleMapError
                    resolvedMuscleMap != null -> null
                    muscleMapResult.isFailure ->
                        muscleMapResult.exceptionOrNull()?.localizedMessage ?: "Failed to load weekly muscle map."
                    else -> null
                }

                current.copy(
                    isLoading = false,
                    overview = overviewResult.getOrNull(),
                    weekly = weeklyDto,
                    monthly = monthlyResult.getOrNull(),
                    insights = insightsResult.getOrNull(),
                    sharedPrs = sharedPrsResult.getOrDefault(emptyList()),
                    shareRecipients = coachOverview?.relationships?.toShareRecipients(coachOverview.currentUserId)
                        ?: current.shareRecipients,
                    weeklyMuscleMap = resolvedMuscleMap,
                    isLoadingMuscleMap = if (sameOffset) false else current.isLoadingMuscleMap,
                    muscleMapError = resolvedMuscleMapError
                )
            }
        }
    }

    fun selectWeekOffset(offset: Int) {
        val offsetChanged = _uiState.value.selectedWeekOffset != offset
        loadMuscleMapForOffset(offset = offset, clearExisting = offsetChanged)
    }

    fun selectMuscle(muscle: CanonicalMuscleId?) {
        _uiState.update { it.copy(selectedMuscle = muscle) }
    }

    fun setMuscleViewMode(mode: AnatomyViewMode) {
        _uiState.update { it.copy(muscleViewMode = mode) }
    }

    fun setContributionFilter(filter: ContributionFilter) {
        _uiState.update { it.copy(contributionFilter = filter) }
    }

    fun retryMuscleMap() {
        loadMuscleMapForOffset(offset = _uiState.value.selectedWeekOffset, clearExisting = false)
    }

    private fun loadMuscleMapForOffset(offset: Int, clearExisting: Boolean) {
        _uiState.update {
            it.copy(
                selectedWeekOffset = offset,
                weeklyMuscleMap = if (clearExisting) null else it.weeklyMuscleMap,
                isLoadingMuscleMap = true,
                muscleMapError = null
            )
        }
        sessionGuard.launchScoped { captured ->
            val result = fetchMuscleMapSafely(offset)
            if (!sessionGuard.isCurrentSession(captured)) return@launchScoped
            if (_uiState.value.selectedWeekOffset != offset) return@launchScoped

            result.onSuccess { muscleMap ->
                _uiState.update {
                    it.copy(
                        weeklyMuscleMap = muscleMap,
                        isLoadingMuscleMap = false,
                        muscleMapError = null
                    )
                }
            }.onFailure { err ->
                val fallback = if (offset == 0) _uiState.value.weekly?.muscleMap else null
                _uiState.update {
                    it.copy(
                        weeklyMuscleMap = fallback,
                        isLoadingMuscleMap = false,
                        muscleMapError = if (fallback == null) {
                            err.localizedMessage ?: "Failed to load weekly muscle map."
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    private suspend fun fetchMuscleMapSafely(weekOffset: Int): Result<WeeklyMuscleAnalyticsDto> =
        try {
            analyticsRepository.getWeeklyMuscleMap(weekOffset)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }

    fun openShareSheet(pr: PersonalRecordDto) {
        _uiState.update {
            it.copy(
                sharingPr = pr,
                shareError = null,
                isLoadingRecipients = it.shareRecipients.isEmpty() && coachClientRepository != null
            )
        }
        sessionGuard.launchScoped { captured ->
            coachClientRepository?.loadOverview()?.onSuccess { overview ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update {
                    it.copy(
                        shareRecipients = overview.relationships.toShareRecipients(overview.currentUserId),
                        isLoadingRecipients = false
                    )
                }
            }?.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        isLoadingRecipients = false,
                        shareError = err.localizedMessage
                    )
                }
            }
        }
    }

    fun dismissShareSheet() {
        if (_uiState.value.isSharingPr) return
        _uiState.update { it.copy(sharingPr = null, shareError = null) }
    }

    fun shareRecordWithCoach(
        prId: Long,
        recipientId: Long? = null,
        clientMessageId: String? = UUID.randomUUID().toString()
    ) {
        if (_uiState.value.isSharingPr) return
        _uiState.update { it.copy(isSharingPr = true, shareError = null, error = null) }
        sessionGuard.launchScoped { captured ->
            analyticsRepository.sharePersonalRecord(prId, recipientId, clientMessageId)
                .onSuccess { shared ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                    val recipientName = _uiState.value.shareRecipients
                        .firstOrNull { it.userId == recipientId }?.name
                        ?: shared.coachName.ifBlank { "your Coach" }
                    _uiState.update {
                        it.copy(
                            isSharingPr = false,
                            sharingPr = null,
                            sharedPrs = (it.sharedPrs + shared).distinctBy { s -> s.id },
                            shareSuccessMessage = "Shared PR with $recipientName and sent to chat!"
                        )
                    }
                }
                .onFailure { error ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                    val msg = error.localizedMessage ?: "Failed to share PR with coach."
                    _uiState.update {
                        it.copy(
                            isSharingPr = false,
                            shareError = msg,
                            error = if (it.sharingPr == null) msg else null
                        )
                    }
                }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, shareSuccessMessage = null, shareError = null) }
    }
}


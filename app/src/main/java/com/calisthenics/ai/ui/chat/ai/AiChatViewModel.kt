package com.calisthenics.ai.ui.chat.ai

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.data.local.AccountSessionGuard
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiConversationSummary
import com.calisthenics.ai.domain.model.AiMessage
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import com.calisthenics.ai.domain.repository.AiChatRepository
import com.calisthenics.ai.domain.repository.ProfileRepository
import com.calisthenics.ai.domain.repository.RecoveryRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import com.calisthenics.ai.ui.components.aichat.WorkoutConsultationActionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

data class AiChatUiState(
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val activeRecommendationMessageId: Long? = null,
    val activeRecommendationKey: String? = null,
    val resolvingPreviewId: String? = null,
    val submittingRecommendationMessageId: Long? = null,
    val selectedRecommendationIdsByMessage: Map<Long, Set<Long>> = emptyMap(),
    val selectedRecommendationDayByMessage: Map<Long, String> = emptyMap(),
    val error: String? = null,
    val currentConversationId: Long? = null,
    val conversationTitle: String = "AI Assistant",
    val messages: List<AiMessage> = emptyList(),
    val allConversations: List<AiConversationSummary> = emptyList(),
    val isHistorySheetOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val busyRecoveryMessageId: Long? = null,
    val recoveryNoticeByMessageId: Map<Long, String> = emptyMap(),
    val pendingDeloadPreviewId: Long? = null
)

@HiltViewModel
class AiChatViewModel @Inject constructor(
    private val aiChatRepository: AiChatRepository,
    private val profileRepository: ProfileRepository? = null,
    private val workoutPlanRepository: WorkoutPlanRepository? = null,
    private val recoveryRepository: RecoveryRepository? = null,
    private val accountSessionManager: AccountSessionManager = AccountSessionManager(),
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val initialConversationId: Long? = savedStateHandle.get<Long>("conversationId")?.takeIf { it > 0L }
    private val initialExerciseId: Long? = savedStateHandle.get<Long>("exerciseId")?.takeIf { it > 0L }
    private var pendingInitialPrompt: String? = savedStateHandle.get<String>("initialPrompt")
        ?.let { raw -> runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw) }
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(AiChatUiState(currentConversationId = initialConversationId))
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()
    private val tempMessageIdGenerator = AtomicLong(-1L)

    private val sessionGuard = AccountSessionGuard(
        parentScope = viewModelScope,
        sessionManager = accountSessionManager,
        onSessionCleared = {
            _uiState.value = AiChatUiState()
        },
        onSessionActive = {
            initChat()
        }
    )

    init {
        sessionGuard.startObserving()
        initChat()
    }

    private fun initChat() {
        loadConversation(initialConversationId)
        loadAllConversations()
    }

    fun loadConversation(conversationId: Long? = null) {
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isLoading = true, error = null) }

            if (conversationId != null && conversationId > 0L) {
                aiChatRepository.getConversation(conversationId)
                    .onSuccess { detail ->
                        if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                currentConversationId = detail.id,
                                conversationTitle = detail.title,
                                messages = detail.messages,
                                error = null
                            )
                        }
                        dispatchPendingInitialPromptIfReady()
                    }
                    .onFailure { error ->
                        if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                        _uiState.update {
                            it.copy(isLoading = false, error = error.localizedMessage ?: "Failed to load conversation")
                        }
                        dispatchPendingInitialPromptIfReady()
                    }
            } else {
                // Fetch the latest conversation or ready for new messages
                aiChatRepository.getLatestConversationSummary()
                    .onSuccess { summary ->
                        if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                        if (summary != null) {
                            loadConversation(summary.id)
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    currentConversationId = null,
                                    conversationTitle = "New Conversation",
                                    messages = emptyList(),
                                    error = null
                                )
                            }
                            dispatchPendingInitialPromptIfReady()
                        }
                    }
                    .onFailure {
                        if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                currentConversationId = null,
                                conversationTitle = "New Conversation",
                                messages = emptyList(),
                                error = null
                            )
                        }
                        dispatchPendingInitialPromptIfReady()
                    }
            }
        }
    }

    fun loadAllConversations() {
        sessionGuard.launchScoped { captured ->
            aiChatRepository.getConversations().onSuccess { list ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update { it.copy(allConversations = list) }
            }
        }
    }

    fun startNewConversation() {
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isLoading = true, isHistorySheetOpen = false) }
            aiChatRepository.createConversation("New Conversation")
                .onSuccess { summary ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentConversationId = summary.id,
                            conversationTitle = summary.title,
                            messages = emptyList(),
                            resolvingPreviewId = null,
                            error = null
                        )
                    }
                    loadAllConversations()
                }
                .onFailure {
                    if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentConversationId = null,
                            conversationTitle = "New Conversation",
                            messages = emptyList()
                        )
                    }
                }
        }
    }

    fun selectConversation(conversationId: Long) {
        _uiState.update { it.copy(isHistorySheetOpen = false) }
        loadConversation(conversationId)
    }

    fun deleteConversation(conversationId: Long) {
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isDeleting = true) }
            aiChatRepository.deleteConversation(conversationId)
                .onSuccess {
                    if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                    _uiState.update { it.copy(isDeleting = false) }
                    loadAllConversations()
                    if (_uiState.value.currentConversationId == conversationId) {
                        loadConversation(null)
                    }
                }
                .onFailure {
                    if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                    _uiState.update { it.copy(isDeleting = false) }
                }
        }
    }

    fun requestMuscleRecommendations(
        muscleGroup: String,
        sourceMessageId: Long? = null,
        actionKey: String? = null
    ) {
        val cleanMuscle = WorkoutConsultationActionHelper.extractTargetMuscleGroup(muscleGroup)
            ?: WorkoutConsultationActionHelper.normalizeMuscleGroupLabel(muscleGroup)
        if (cleanMuscle.isBlank()) return
        val key = actionKey ?: WorkoutConsultationActionHelper.muscleActionKey(cleanMuscle)
        val prompt = WorkoutConsultationActionHelper.buildMuscleRecommendationPrompt(cleanMuscle)
        sendMessageInternal(
            text = prompt,
            activeRecommendationMessageId = sourceMessageId,
            activeRecommendationKey = key
        )
    }

    fun sendFollowUpPrompt(
        prompt: String,
        sourceMessageId: Long? = null,
        actionKey: String = prompt
    ) {
        sendMessageInternal(
            text = prompt,
            activeRecommendationMessageId = sourceMessageId,
            activeRecommendationKey = actionKey
        )
    }

    fun sendMessage(text: String) {
        sendMessageInternal(
            text = text,
            activeRecommendationMessageId = null,
            activeRecommendationKey = null
        )
    }

    private fun dispatchPendingInitialPromptIfReady() {
        val prompt = pendingInitialPrompt ?: return
        pendingInitialPrompt = null
        sendMessageInternal(
            text = prompt,
            activeRecommendationMessageId = null,
            activeRecommendationKey = null,
            exerciseId = initialExerciseId
        )
    }

    private fun sendMessageInternal(
        text: String,
        activeRecommendationMessageId: Long?,
        activeRecommendationKey: String?,
        exerciseId: Long? = null
    ) {
        val trimmed = text.trim()
        val state = _uiState.value
        if (trimmed.isBlank()
            || state.isSending
            || state.resolvingPreviewId != null
            || state.submittingRecommendationMessageId != null
        ) {
            return
        }

        sessionGuard.launchScoped { captured ->
            // Optimistically add user's message
            val tempUserMessage = AiMessage(
                id = tempMessageIdGenerator.getAndDecrement(),
                conversationId = _uiState.value.currentConversationId ?: 0L,
                role = "user",
                content = trimmed,
                intent = null,
                metadata = null,
                createdAt = null
            )

            _uiState.update {
                it.copy(
                    isSending = true,
                    activeRecommendationMessageId = activeRecommendationMessageId,
                    activeRecommendationKey = activeRecommendationKey,
                    error = null,
                    messages = it.messages + tempUserMessage
                )
            }

            val conversationId = _uiState.value.currentConversationId
            val result = if (conversationId != null && conversationId > 0L) {
                if (exerciseId != null && exerciseId > 0L) {
                    aiChatRepository.sendMessageWithExerciseContext(
                        conversationId = conversationId,
                        message = trimmed,
                        exerciseId = exerciseId
                    )
                } else {
                    aiChatRepository.sendMessage(conversationId = conversationId, message = trimmed)
                }
            } else {
                if (exerciseId != null && exerciseId > 0L) {
                    aiChatRepository.sendQuickMessageWithExerciseContext(
                        message = trimmed,
                        exerciseId = exerciseId
                    )
                } else {
                    aiChatRepository.sendQuickMessage(message = trimmed)
                }
            }

            result.onSuccess { assistantMsg ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update { current ->
                    val existingWithoutTemp = current.messages.filter { m -> m.id != tempUserMessage.id }
                    val reconciledPrior = reconcilePriorPreviewsAfterMessage(existingWithoutTemp, assistantMsg)
                    val candidateUserId = assistantMsg.id - 1L
                    val resolvedUserId = if (
                        candidateUserId > 0L &&
                        candidateUserId != assistantMsg.id &&
                        reconciledPrior.none { it.id == candidateUserId }
                    ) {
                        candidateUserId
                    } else {
                        tempUserMessage.id
                    }
                    current.copy(
                        isSending = false,
                        activeRecommendationMessageId = null,
                        activeRecommendationKey = null,
                        currentConversationId = assistantMsg.conversationId,
                        messages = reconciledPrior +
                                tempUserMessage.copy(id = resolvedUserId) +
                                assistantMsg,
                        error = null
                    )
                }
                loadAllConversations()

                // If profile was updated successfully, refresh user profile caches & notify observers
                if (assistantMsg.actionCard is AiActionCard.ProfileUpdate && assistantMsg.actionCard.success) {
                    profileRepository?.getMyClientProfile()
                }
                val workoutPlanMutated = when (val card = assistantMsg.actionCard) {
                    is AiActionCard.WorkoutPlanUpdated -> card.mutated
                    is AiActionCard.WorkoutPlanChangePreviewCard -> false
                    is AiActionCard.WorkoutPlanPreviewCancelled -> false
                    null -> assistantMsg.intent.equals("WORKOUT_PLAN_UPDATE", ignoreCase = true)
                    else -> false
                }
                if (workoutPlanMutated) {
                    workoutPlanRepository?.refreshWorkoutPlansCache()
                }
            }.onFailure { error ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update { current ->
                    current.copy(
                        isSending = false,
                        activeRecommendationMessageId = null,
                        activeRecommendationKey = null,
                        messages = current.messages.filter { m -> m.id != tempUserMessage.id },
                        error = error.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Failed to receive AI response. Please try again."
                    )
                }
            }
        }
    }

    fun confirmWorkoutPreview(previewId: String) {
        val trimmedId = previewId.trim()
        val state = _uiState.value
        val conversationId = state.currentConversationId
        if (trimmedId.isBlank() || conversationId == null || conversationId <= 0L) return
        // Prevent duplicate submissions
        if (state.resolvingPreviewId != null || state.isSending) return

        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(resolvingPreviewId = trimmedId, error = null) }

            aiChatRepository.confirmWorkoutPlanPreview(conversationId, trimmedId)
                .onSuccess { actionResult ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                    _uiState.update { current ->
                        var updatedMessages = updatePreviewCardInMessages(
                            messages = current.messages,
                            targetPreviewId = trimmedId,
                            updatedPreview = actionResult.preview,
                            fallbackStatus = when {
                                actionResult.success && actionResult.mutated -> WorkoutPlanPreviewStatus.CONFIRMED
                                actionResult.stale -> WorkoutPlanPreviewStatus.FAILED
                                actionResult.code == "PREVIEW_EXPIRED" -> WorkoutPlanPreviewStatus.EXPIRED
                                else -> null
                            },
                            fallbackFailureReason = actionResult.preview?.failureReason
                                ?: if (actionResult.stale) actionResult.message else null,
                            fallbackStale = actionResult.stale
                        )

                        val appendedMsg = actionResult.assistantMessage
                            ?: if (actionResult.stale && actionResult.refreshedPreview != null) {
                                AiMessage(
                                    id = -System.currentTimeMillis(),
                                    conversationId = conversationId,
                                    role = "assistant",
                                    content = actionResult.message
                                        ?: "Your workout plan changed since this preview was generated. Please review the updated preview below.",
                                    intent = "WORKOUT_PLAN_PREVIEW",
                                    metadata = null,
                                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(actionResult.refreshedPreview),
                                    createdAt = null
                                )
                            } else {
                                null
                            }

                        if (appendedMsg != null && updatedMessages.none { it.id == appendedMsg.id && appendedMsg.id > 0L }) {
                            updatedMessages = updatedMessages + appendedMsg
                        }

                        val bannerError = if (!actionResult.success && appendedMsg == null && !actionResult.message.isNullOrBlank()) {
                            actionResult.message
                        } else {
                            null
                        }

                        current.copy(
                            resolvingPreviewId = null,
                            messages = updatedMessages,
                            error = bannerError
                        )
                    }

                    // Refresh displayed workout plan when mutations persisted OR when stale plan changed externally
                    if (actionResult.mutated || actionResult.stale) {
                        workoutPlanRepository?.refreshWorkoutPlansCache()
                    }
                    loadAllConversations()
                }
                .onFailure { error ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                    _uiState.update {
                        it.copy(
                            resolvingPreviewId = null,
                            error = error.localizedMessage ?: "Failed to confirm workout plan changes."
                        )
                    }
                }
        }
    }

    fun cancelWorkoutPreview(previewId: String) {
        val trimmedId = previewId.trim()
        val state = _uiState.value
        val conversationId = state.currentConversationId
        if (trimmedId.isBlank() || conversationId == null || conversationId <= 0L) return
        if (state.resolvingPreviewId != null || state.isSending) return

        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(resolvingPreviewId = trimmedId, error = null) }

            aiChatRepository.cancelWorkoutPlanPreview(conversationId, trimmedId)
                .onSuccess { actionResult ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                    _uiState.update { current ->
                        var updatedMessages = updatePreviewCardInMessages(
                            messages = current.messages,
                            targetPreviewId = trimmedId,
                            updatedPreview = actionResult.preview,
                            fallbackStatus = if (actionResult.success) WorkoutPlanPreviewStatus.CANCELLED else null,
                            fallbackFailureReason = actionResult.preview?.failureReason,
                            fallbackStale = false
                        )
                        val appendedMsg = actionResult.assistantMessage
                        if (appendedMsg != null && updatedMessages.none { it.id == appendedMsg.id && appendedMsg.id > 0L }) {
                            updatedMessages = updatedMessages + appendedMsg
                        }
                        val bannerError = if (!actionResult.success && appendedMsg == null && !actionResult.message.isNullOrBlank()) {
                            actionResult.message
                        } else {
                            null
                        }
                        current.copy(
                            resolvingPreviewId = null,
                            messages = updatedMessages,
                            error = bannerError
                        )
                    }
                    loadAllConversations()
                }
                .onFailure { error ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                    _uiState.update {
                        it.copy(
                            resolvingPreviewId = null,
                            error = error.localizedMessage ?: "Failed to cancel workout plan preview."
                        )
                    }
                }
        }
    }

    private fun reconcilePriorPreviewsAfterMessage(
        priorMessages: List<AiMessage>,
        assistantMsg: AiMessage
    ): List<AiMessage> {
        return when (val card = assistantMsg.actionCard) {
            is AiActionCard.WorkoutPlanChangePreviewCard -> {
                val supersededId = card.preview.supersedesPreviewId
                if (!supersededId.isNullOrBlank()) {
                    updatePreviewCardInMessages(
                        messages = priorMessages,
                        targetPreviewId = supersededId,
                        updatedPreview = null,
                        fallbackStatus = WorkoutPlanPreviewStatus.CANCELLED,
                        fallbackFailureReason = "Superseded by revised preview",
                        fallbackStale = false
                    )
                } else {
                    priorMessages
                }
            }
            is AiActionCard.WorkoutPlanUpdated -> {
                if (card.mutated && !card.previewId.isNullOrBlank()) {
                    updatePreviewCardInMessages(
                        messages = priorMessages,
                        targetPreviewId = card.previewId,
                        updatedPreview = null,
                        fallbackStatus = WorkoutPlanPreviewStatus.CONFIRMED,
                        fallbackFailureReason = null,
                        fallbackStale = false
                    )
                } else {
                    priorMessages
                }
            }
            is AiActionCard.WorkoutPlanPreviewCancelled -> {
                if (!card.previewId.isNullOrBlank()) {
                    updatePreviewCardInMessages(
                        messages = priorMessages,
                        targetPreviewId = card.previewId,
                        updatedPreview = null,
                        fallbackStatus = card.status,
                        fallbackFailureReason = null,
                        fallbackStale = card.code == "STALE_PREVIEW"
                    )
                } else {
                    priorMessages
                }
            }
            else -> priorMessages
        }
    }

    private fun updatePreviewCardInMessages(
        messages: List<AiMessage>,
        targetPreviewId: String,
        updatedPreview: WorkoutPlanChangePreview?,
        fallbackStatus: WorkoutPlanPreviewStatus?,
        fallbackFailureReason: String?,
        fallbackStale: Boolean
    ): List<AiMessage> {
        return messages.map { msg ->
            val card = msg.actionCard
            if (card is AiActionCard.WorkoutPlanChangePreviewCard && card.preview.previewId == targetPreviewId) {
                val nextPreview = updatedPreview ?: if (fallbackStatus != null) {
                    card.preview.copy(
                        status = fallbackStatus,
                        failureReason = fallbackFailureReason ?: card.preview.failureReason,
                        stale = fallbackStale || card.preview.stale
                    )
                } else {
                    card.preview
                }
                msg.copy(actionCard = AiActionCard.WorkoutPlanChangePreviewCard(nextPreview))
            } else {
                msg
            }
        }
    }

    fun toggleRecommendationSelection(messageId: Long, exerciseId: Long) {
        _uiState.update { state ->
            val currentForMsg = state.selectedRecommendationIdsByMessage[messageId].orEmpty()
            val nextForMsg = if (exerciseId in currentForMsg) currentForMsg - exerciseId else currentForMsg + exerciseId
            state.copy(
                selectedRecommendationIdsByMessage = state.selectedRecommendationIdsByMessage + (messageId to nextForMsg),
                error = null
            )
        }
    }

    fun selectRecommendationWeekday(messageId: Long, dayOfWeek: String) {
        _uiState.update { state ->
            state.copy(
                selectedRecommendationDayByMessage = state.selectedRecommendationDayByMessage + (messageId to dayOfWeek),
                error = null
            )
        }
    }

    fun createPreviewFromRecommendations(messageId: Long, card: AiActionCard.ExerciseRecommendations) {
        val state = _uiState.value
        if (state.isSending || state.resolvingPreviewId != null || state.submittingRecommendationMessageId != null) {
            return
        }
        val selectedIds = state.selectedRecommendationIdsByMessage[messageId].orEmpty().toList()
        if (selectedIds.isEmpty()) {
            _uiState.update { it.copy(error = "Please select at least one exercise to add.") }
            return
        }
        val targetDay = state.selectedRecommendationDayByMessage[messageId]
            ?.takeIf { it.isNotBlank() }
            ?: card.suggestedDayOfWeek?.takeIf { it.isNotBlank() }
        if (targetDay == null) {
            _uiState.update { it.copy(error = "Please choose a target weekday before adding selected exercises.") }
            return
        }
        val conversationId = state.currentConversationId
        if (conversationId == null || conversationId <= 0L) {
            _uiState.update { it.copy(error = "Please start a conversation first.") }
            return
        }

        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(submittingRecommendationMessageId = messageId, error = null) }
            aiChatRepository.createRecommendationsPreview(
                conversationId = conversationId,
                exerciseIds = selectedIds,
                dayOfWeek = targetDay
            ).onSuccess { assistantMsg ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update { current ->
                    val updatedMessages = reconcilePriorPreviewsAfterMessage(current.messages, assistantMsg) + assistantMsg
                    current.copy(
                        submittingRecommendationMessageId = null,
                        messages = updatedMessages,
                        selectedRecommendationIdsByMessage = current.selectedRecommendationIdsByMessage - messageId,
                        error = null
                    )
                }
                loadAllConversations()
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        submittingRecommendationMessageId = null,
                        error = err.localizedMessage ?: "Failed to generate workout preview."
                    )
                }
            }
        }
    }

    fun openHistorySheet() {
        loadAllConversations()
        _uiState.update { it.copy(isHistorySheetOpen = true) }
    }

    fun closeHistorySheet() {
        _uiState.update { it.copy(isHistorySheetOpen = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun createDeloadPlanFromRecoveryCard(
        messageId: Long,
        assessmentId: Long?,
        sessionId: Long?
    ) {
        val repo = recoveryRepository ?: return
        if (_uiState.value.busyRecoveryMessageId != null) return
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(busyRecoveryMessageId = messageId, error = null) }
            repo.createDeloadPreview(
                assessmentId = assessmentId,
                sessionId = sessionId,
                durationDays = 7
            ).onSuccess { preview ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update {
                    it.copy(
                        busyRecoveryMessageId = null,
                        pendingDeloadPreviewId = preview.adjustmentId
                    )
                }
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        busyRecoveryMessageId = null,
                        error = err.localizedMessage ?: "Failed to create deload preview."
                    )
                }
            }
        }
    }

    fun startMonitoringFromRecoveryCard(
        messageId: Long,
        durationDays: Int
    ) {
        val repo = recoveryRepository ?: return
        if (_uiState.value.busyRecoveryMessageId != null) return
        val clamped = durationDays.coerceIn(3, 5)
        val conversationId = _uiState.value.currentConversationId
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(busyRecoveryMessageId = messageId, error = null) }
            repo.startMonitoring(
                durationDays = clamped,
                conversationId = conversationId
            ).onSuccess { session ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update {
                    it.copy(
                        busyRecoveryMessageId = null,
                        recoveryNoticeByMessageId = it.recoveryNoticeByMessageId + (
                            messageId to "Monitoring started for ${session.durationDays} days. Your existing plan is unchanged — log a quick check-in each day."
                            )
                    )
                }
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        busyRecoveryMessageId = null,
                        error = err.localizedMessage ?: "Failed to start recovery monitoring."
                    )
                }
            }
        }
    }

    fun consumePendingDeloadPreviewId() {
        _uiState.update { it.copy(pendingDeloadPreviewId = null) }
    }
}

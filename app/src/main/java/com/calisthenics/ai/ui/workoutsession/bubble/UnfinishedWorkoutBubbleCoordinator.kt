package com.calisthenics.ai.ui.workoutsession.bubble

import com.calisthenics.ai.data.local.AccountSessionGuard
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.data.local.WorkoutExperiencePreferences
import com.calisthenics.ai.domain.model.WorkoutSession
import com.calisthenics.ai.domain.model.WorkoutSessionClassification
import com.calisthenics.ai.domain.repository.WorkoutSessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UnfinishedWorkoutBubbleCoordinator @Inject constructor(
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val workoutExperiencePreferences: WorkoutExperiencePreferences,
    accountSessionManager: AccountSessionManager = AccountSessionManager()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(UnfinishedWorkoutBubbleState())
    val state: StateFlow<UnfinishedWorkoutBubbleState> = _state.asStateFlow()

    private val stateLock = Any()
    private val dismissedSessionIds = mutableSetOf<Long>()
    private var knownUnfinishedSessionIds: Set<Long> = emptySet()
    private var lastPreferenceEnabled: Boolean? = null
    private var pollingJob: Job? = null

    private val sessionGuard = AccountSessionGuard(
        parentScope = scope,
        sessionManager = accountSessionManager,
        onSessionCleared = {
            synchronized(stateLock) {
                dismissedSessionIds.clear()
                knownUnfinishedSessionIds = emptySet()
            }
            _state.value = UnfinishedWorkoutBubbleState(isEnabled = _state.value.isEnabled)
        },
        onSessionActive = {
            refresh()
        }
    )

    init {
        sessionGuard.startObserving()
        observePreferences()
        observeActiveSessions()
        startPollingActiveSessions()
    }

    private fun observePreferences() {
        scope.launch {
            workoutExperiencePreferences.unfinishedWorkoutBubbleEnabled.collect { enabled ->
                val wasExplicitlyReEnabled = synchronized(stateLock) {
                    val transition = lastPreferenceEnabled == false && enabled
                    lastPreferenceEnabled = enabled
                    if (transition) {
                        dismissedSessionIds.clear()
                    }
                    transition
                }
                _state.update { current ->
                    current.copy(
                        isEnabled = enabled,
                        isDismissed = if (wasExplicitlyReEnabled) false else current.isDismissed
                    )
                }
            }
        }
    }

    private fun observeActiveSessions() {
        scope.launch {
            workoutSessionRepository.observeActiveSessions().collect { sessions ->
                processSessions(sessions)
            }
        }
    }

    private fun startPollingActiveSessions() {
        pollingJob = scope.launch {
            while (isActive) {
                checkActiveSessions()
                delay(8000)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun refresh() {
        scope.launch {
            checkActiveSessions()
        }
    }

    suspend fun checkActiveSessions() {
        workoutSessionRepository.getActiveSessions().onSuccess { sessions ->
            processSessions(sessions)
        }
    }

    fun processSessions(sessions: List<WorkoutSession>) {
        val today = LocalDate.now()
        val unfinishedSessions = sessions.filter {
            it.effectiveClassification(today) == WorkoutSessionClassification.UNFINISHED
        }
        if (unfinishedSessions.isEmpty()) {
            synchronized(stateLock) {
                knownUnfinishedSessionIds = emptySet()
            }
            _state.update {
                it.copy(
                    activeSession = null,
                    workoutTitle = "",
                    currentExerciseName = "",
                    completedSets = 0,
                    totalSets = 0,
                    progress = 0f
                )
            }
            return
        }

        val (selected, shouldDismiss) = synchronized(stateLock) {
            knownUnfinishedSessionIds = unfinishedSessions.map { it.id }.toSet()
            val newSession = unfinishedSessions.firstOrNull { it.id !in dismissedSessionIds }
            if (newSession != null) {
                newSession to false
            } else {
                val currentId = _state.value.activeSession?.id
                val retained = unfinishedSessions.firstOrNull { it.id == currentId }
                    ?: unfinishedSessions.first()
                retained to true
            }
        }

        val totalSets = selected.exercises.sumOf { it.sets.size }
        val completedSets = selected.exercises.sumOf { ex -> ex.sets.count { it.completed } }
        val progress = if (totalSets > 0) completedSets.toFloat() / totalSets else 0f
        val currentExercise = selected.exercises.firstOrNull { ex ->
            ex.status != "COMPLETED" && ex.status != "SKIPPED"
        }?.exerciseName ?: selected.exercises.firstOrNull()?.exerciseName.orEmpty()

        _state.update { current ->
            current.copy(
                activeSession = selected,
                workoutTitle = selected.title,
                currentExerciseName = currentExercise,
                completedSets = completedSets,
                totalSets = totalSets,
                progress = progress,
                isDismissed = shouldDismiss
            )
        }
    }

    /**
     * Brings the floating bubble into focus:
     * - Resets dismissal (shows bubble even if previously dismissed)
     * - Expands if minimized
     * - Refreshes active sessions
     */
    fun openBubble() {
        synchronized(stateLock) {
            dismissedSessionIds.clear()
        }
        _state.update { current ->
            current.copy(
                isDismissed = false,
                isMinimized = false
            )
        }
        refresh()
    }

    fun dismiss() {
        synchronized(stateLock) {
            _state.value.activeSession?.id?.let { dismissedSessionIds.add(it) }
            dismissedSessionIds.addAll(knownUnfinishedSessionIds)
        }
        _state.update { it.copy(isDismissed = true) }
    }

    fun toggleMinimized() {
        _state.update { it.copy(isMinimized = !it.isMinimized) }
    }
}

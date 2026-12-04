package com.calisthenics.ai.ui.onboarding

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.R
import com.calisthenics.ai.data.local.AccountSessionGuard
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.data.local.FitnessGoalsSessionStore
import com.calisthenics.ai.data.network.ConnectivityMonitor
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.data.remote.dto.ClientProfileRequestDto
import com.calisthenics.ai.domain.model.AiWorkoutPlanPreview
import com.calisthenics.ai.domain.model.ClientProfile
import com.calisthenics.ai.domain.model.FitnessGoal
import com.calisthenics.ai.domain.model.TrainingStyle
import com.calisthenics.ai.domain.model.UserWorkoutPlan
import com.calisthenics.ai.domain.model.WorkoutSource
import com.calisthenics.ai.domain.repository.AuthRepository
import com.calisthenics.ai.domain.repository.ProfileRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import com.calisthenics.ai.domain.usecase.CommitAiWorkoutPlanUseCase
import com.calisthenics.ai.domain.usecase.GenerateAiWorkoutPlanUseCase
import com.calisthenics.ai.domain.usecase.GetWorkoutPlansUseCase
import com.calisthenics.ai.ui.workoutplan.ai.StartDateOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.util.UUID
import javax.inject.Inject

enum class FitnessGoalsOnboardingPhase {
    SELECTION,
    TRAINING_STYLE,
    GENERATING,
    ERROR
}

data class FitnessGoalsOnboardingUiState(
    val selectedGoals: List<FitnessGoal> = emptyList(),
    val selectedTrainingStyle: TrainingStyle? = null,
    val wasTrainingStyleSkipped: Boolean = false,
    val phase: FitnessGoalsOnboardingPhase = FitnessGoalsOnboardingPhase.SELECTION,
    val errorMessage: String? = null,
    @StringRes val errorResId: Int? = null
) {
    val canContinue: Boolean
        get() = selectedGoals.isNotEmpty() && phase == FitnessGoalsOnboardingPhase.SELECTION

    val canContinueTrainingStyle: Boolean
        get() = selectedTrainingStyle != null && phase == FitnessGoalsOnboardingPhase.TRAINING_STYLE

    val isGenerating: Boolean
        get() = phase == FitnessGoalsOnboardingPhase.GENERATING
}

sealed interface FitnessGoalsNavEvent {
    data object NavigateToHome : FitnessGoalsNavEvent
    data object NavigateToOnboarding : FitnessGoalsNavEvent
    data class NavigateToPlanDetails(
        val planId: Long,
        val startDate: String
    ) : FitnessGoalsNavEvent
}

@HiltViewModel
class FitnessGoalsOnboardingViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val generateAiWorkoutPlanUseCase: GenerateAiWorkoutPlanUseCase,
    private val commitAiWorkoutPlanUseCase: CommitAiWorkoutPlanUseCase,
    private val getWorkoutPlansUseCase: GetWorkoutPlansUseCase,
    private val workoutPlanRepository: WorkoutPlanRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val fitnessGoalsSessionStore: FitnessGoalsSessionStore = FitnessGoalsSessionStore(),
    private val accountSessionManager: AccountSessionManager = AccountSessionManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FitnessGoalsOnboardingUiState())
    val uiState: StateFlow<FitnessGoalsOnboardingUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<FitnessGoalsNavEvent>(extraBufferCapacity = 4)
    val navEvents: SharedFlow<FitnessGoalsNavEvent> = _navEvents.asSharedFlow()

    private val routeCheckMutex = Mutex()
    private var generationJob: Job? = null
    private var reconnectCheckJob: Job? = null

    private var cachedProfile: ClientProfile? = null
    private var deferredOnlineCheckForUserId: Long? = null
    private var verifiedUserId: Long? = null

    private var savedSelectionKey: Pair<List<FitnessGoal>, TrainingStyle?>? = null
    private var pendingSelectionKey: Pair<List<FitnessGoal>, TrainingStyle?>? = null
    private var pendingPreview: AiWorkoutPlanPreview? = null
    private var pendingIdempotencyKey: String? = null
    private var pendingStartDate: String? = null

    private val sessionGuard = AccountSessionGuard(
        parentScope = viewModelScope,
        sessionManager = accountSessionManager,
        onSessionCleared = { resetTransientState() }
    )

    init {
        sessionGuard.startObserving()
    }

    private fun resetTransientState() {
        generationJob?.cancel()
        generationJob = null
        reconnectCheckJob?.cancel()
        reconnectCheckJob = null
        cachedProfile = null
        deferredOnlineCheckForUserId = null
        verifiedUserId = null
        savedSelectionKey = null
        pendingSelectionKey = null
        pendingPreview = null
        pendingIdempotencyKey = null
        pendingStartDate = null
        _uiState.value = FitnessGoalsOnboardingUiState()
    }

    suspend fun resolveInitialRoute(
        role: String?,
        isOnline: Boolean
    ): OnboardingStartDestination = routeCheckMutex.withLock {
        if (role == ROLE_ADMIN) {
            deferredOnlineCheckForUserId = null
            return@withLock OnboardingStartDestination.ADMIN_DASHBOARD
        }

        val userId = authRepository.getUserId()?.takeIf { it > 0L }
        if (userId == null) {
            deferredOnlineCheckForUserId = null
            return@withLock OnboardingStartDestination.HOME
        }

        if (authRepository.isFitnessGoalsOnboardingCompleted(userId)) {
            syncLocalGoalsToStore(userId)
            verifiedUserId = userId
            deferredOnlineCheckForUserId = null
            return@withLock OnboardingStartDestination.HOME
        }

        val cachedGoals = authRepository.getCachedFitnessGoals(userId)
        val cachedStyle = authRepository.getCachedTrainingStyle(userId)
        if (cachedGoals.isNotEmpty() || cachedStyle != null) {
            authRepository.setFitnessGoalsOnboardingCompleted(completed = true, userId = userId)
            fitnessGoalsSessionStore.publish(
                userId = userId,
                goals = cachedGoals,
                isOnboardingCompleted = true,
                isBackendConfirmed = true,
                trainingStyle = cachedStyle
            )
            verifiedUserId = userId
            deferredOnlineCheckForUserId = null
            return@withLock OnboardingStartDestination.HOME
        }

        if (!isOnline) {
            deferredOnlineCheckForUserId = userId
            return@withLock OnboardingStartDestination.HOME
        }

        val profileResult = profileRepository.getMyClientProfile()
        val profile = profileResult.getOrNull()
        if (profile != null) {
            cachedProfile = profile
            val remoteGoals = FitnessGoal.parseGoals(profile.primaryGoals)
            val remoteStyle = profile.trainingStyle
            if (remoteGoals.isNotEmpty() || remoteStyle != null) {
                if (remoteGoals.isNotEmpty()) {
                    authRepository.saveCachedFitnessGoals(remoteGoals, userId)
                }
                if (remoteStyle != null) {
                    authRepository.saveCachedTrainingStyle(remoteStyle, userId)
                }
                authRepository.setFitnessGoalsOnboardingCompleted(completed = true, userId = userId)
                fitnessGoalsSessionStore.publish(
                    userId = userId,
                    goals = remoteGoals,
                    isOnboardingCompleted = true,
                    isBackendConfirmed = true,
                    trainingStyle = remoteStyle
                )
                verifiedUserId = userId
                deferredOnlineCheckForUserId = null
                return@withLock OnboardingStartDestination.HOME
            }
            verifiedUserId = userId
            deferredOnlineCheckForUserId = null
            return@withLock OnboardingStartDestination.FITNESS_GOALS_ONBOARDING
        }

        // Network failure during initial profile check should never trap users out of the app.
        deferredOnlineCheckForUserId = userId
        OnboardingStartDestination.HOME
    }

    fun checkPendingOnboardingWhenOnline(
        isAuthenticated: Boolean,
        role: String?,
        isOnline: Boolean,
        isOnHomeRoute: Boolean
    ) {
        if (!isAuthenticated || !isOnline || role == ROLE_ADMIN || !isOnHomeRoute) {
            return
        }
        val userId = authRepository.getUserId()?.takeIf { it > 0L } ?: return
        if (deferredOnlineCheckForUserId != userId || verifiedUserId == userId) {
            return
        }
        if (authRepository.isFitnessGoalsOnboardingCompleted(userId)) {
            deferredOnlineCheckForUserId = null
            verifiedUserId = userId
            return
        }
        if (reconnectCheckJob?.isActive == true) {
            return
        }

        reconnectCheckJob = viewModelScope.launch {
            routeCheckMutex.withLock {
                if (deferredOnlineCheckForUserId != userId) return@withLock
                if (authRepository.isFitnessGoalsOnboardingCompleted(userId)) {
                    deferredOnlineCheckForUserId = null
                    verifiedUserId = userId
                    return@withLock
                }
                val profile = profileRepository.getMyClientProfile().getOrNull() ?: return@withLock
                cachedProfile = profile
                val remoteGoals = FitnessGoal.parseGoals(profile.primaryGoals)
                val remoteStyle = profile.trainingStyle
                if (remoteGoals.isNotEmpty() || remoteStyle != null) {
                    if (remoteGoals.isNotEmpty()) {
                        authRepository.saveCachedFitnessGoals(remoteGoals, userId)
                    }
                    if (remoteStyle != null) {
                        authRepository.saveCachedTrainingStyle(remoteStyle, userId)
                    }
                    authRepository.setFitnessGoalsOnboardingCompleted(completed = true, userId = userId)
                    fitnessGoalsSessionStore.publish(
                        userId = userId,
                        goals = remoteGoals,
                        isOnboardingCompleted = true,
                        isBackendConfirmed = true,
                        trainingStyle = remoteStyle
                    )
                    verifiedUserId = userId
                    deferredOnlineCheckForUserId = null
                } else {
                    verifiedUserId = userId
                    deferredOnlineCheckForUserId = null
                    _navEvents.emit(FitnessGoalsNavEvent.NavigateToOnboarding)
                }
            }
        }
    }

    fun toggleGoal(goal: FitnessGoal) {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        _uiState.update { current ->
            val updated = if (goal in current.selectedGoals) {
                current.selectedGoals - goal
            } else {
                current.selectedGoals + goal
            }
            current.copy(
                selectedGoals = updated,
                phase = FitnessGoalsOnboardingPhase.SELECTION,
                errorMessage = null,
                errorResId = null
            )
        }
    }

    fun continueFromGoals() {
        val current = _uiState.value
        if (current.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        if (current.selectedGoals.isEmpty()) return
        _uiState.update {
            it.copy(
                phase = FitnessGoalsOnboardingPhase.TRAINING_STYLE,
                wasTrainingStyleSkipped = false,
                errorMessage = null,
                errorResId = null
            )
        }
    }

    fun backToGoalsSelection() {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        _uiState.update {
            it.copy(
                phase = FitnessGoalsOnboardingPhase.SELECTION,
                errorMessage = null,
                errorResId = null
            )
        }
    }

    fun selectTrainingStyle(trainingStyle: TrainingStyle) {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        _uiState.update { current ->
            current.copy(
                selectedTrainingStyle = trainingStyle,
                wasTrainingStyleSkipped = false,
                phase = FitnessGoalsOnboardingPhase.TRAINING_STYLE,
                errorMessage = null,
                errorResId = null
            )
        }
    }

    fun skipTrainingStyleAndGeneratePlan() {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        if (generationJob?.isActive == true) return
        if (_uiState.value.selectedGoals.isEmpty()) {
            skipOnboarding()
            return
        }
        _uiState.update {
            it.copy(
                selectedTrainingStyle = null,
                wasTrainingStyleSkipped = true,
                errorMessage = null,
                errorResId = null
            )
        }
        executeOnboardingPlanGeneration(trainingStyleToUse = null)
    }

    fun backToSelectionFromError() {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        _uiState.update {
            it.copy(
                phase = FitnessGoalsOnboardingPhase.TRAINING_STYLE,
                errorMessage = null,
                errorResId = null
            )
        }
    }

    fun skipOnboarding() {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        val userId = authRepository.getUserId()?.takeIf { it > 0L }
        if (userId != null) {
            authRepository.setFitnessGoalsOnboardingCompleted(completed = true, userId = userId)
            fitnessGoalsSessionStore.publish(
                userId = userId,
                goals = emptyList(),
                isOnboardingCompleted = true,
                isBackendConfirmed = false,
                trainingStyle = null
            )
            verifiedUserId = userId
            deferredOnlineCheckForUserId = null
        }
        _navEvents.tryEmit(FitnessGoalsNavEvent.NavigateToHome)
    }

    fun submitTrainingStyleAndGeneratePlan() {
        val selectedStyle = _uiState.value.selectedTrainingStyle ?: return
        _uiState.update { it.copy(wasTrainingStyleSkipped = false) }
        executeOnboardingPlanGeneration(trainingStyleToUse = selectedStyle)
    }

    fun submitGoalsAndGeneratePlan() {
        val current = _uiState.value
        val styleToUse = if (current.wasTrainingStyleSkipped) null else current.selectedTrainingStyle
        executeOnboardingPlanGeneration(trainingStyleToUse = styleToUse)
    }

    private fun executeOnboardingPlanGeneration(trainingStyleToUse: TrainingStyle?) {
        if (_uiState.value.phase == FitnessGoalsOnboardingPhase.GENERATING) return
        if (generationJob?.isActive == true) return
        val goalsToSubmit = _uiState.value.selectedGoals.distinct()
        if (goalsToSubmit.isEmpty()) return

        if (!connectivityMonitor.isConnected()) {
            _uiState.update {
                it.copy(
                    phase = FitnessGoalsOnboardingPhase.ERROR,
                    errorMessage = null,
                    errorResId = R.string.fitness_goals_offline_error
                )
            }
            return
        }

        val ownerSession = sessionGuard.currentSession()
        val resolvedUserId = ownerSession.activeUserId?.takeIf { it > 0L }
            ?: authRepository.getUserId()?.takeIf { it > 0L }
        val selectionKey = goalsToSubmit to trainingStyleToUse

        if (pendingSelectionKey != selectionKey) {
            pendingSelectionKey = selectionKey
            pendingPreview = null
            pendingIdempotencyKey = UUID.randomUUID().toString()
            pendingStartDate = StartDateOption.TODAY.toLocalDate().toString()
            savedSelectionKey = null
        } else if (pendingIdempotencyKey == null) {
            pendingIdempotencyKey = UUID.randomUUID().toString()
            pendingStartDate = pendingStartDate ?: StartDateOption.TODAY.toLocalDate().toString()
        }

        _uiState.update {
            it.copy(
                phase = FitnessGoalsOnboardingPhase.GENERATING,
                errorMessage = null,
                errorResId = null
            )
        }

        generationJob = viewModelScope.launch {
            try {
                // 1. Ensure latest profile context is loaded & persist selected preferences without wiping other fields
                val profile = cachedProfile
                    ?: profileRepository.getMyClientProfile().getOrNull()?.also { cachedProfile = it }

                if (savedSelectionKey != selectionKey) {
                    val saveResult = persistSelectedPreferencesToProfile(
                        goals = goalsToSubmit,
                        trainingStyle = trainingStyleToUse,
                        existingProfile = profile,
                        userId = resolvedUserId
                    )
                    if (saveResult.isFailure) {
                        if (!sessionGuard.isCurrentSession(ownerSession)) return@launch
                        setErrorState(saveResult.exceptionOrNull())
                        return@launch
                    }
                    savedSelectionKey = selectionKey
                }

                val latestProfile = cachedProfile ?: profile
                val commitStartDate = pendingStartDate ?: StartDateOption.TODAY.toLocalDate().toString()

                // 2. Generate workout plan preview via existing AI Workout Planner pipeline
                val preview = pendingPreview ?: run {
                    val experienceLevel = latestProfile?.experienceLevel
                        ?.takeIf { it.isNotBlank() }
                        ?.uppercase()
                        ?: DEFAULT_FITNESS_LEVEL
                    val prompt = FitnessGoal.buildWorkoutGenerationPrompt(
                        goals = goalsToSubmit,
                        trainingStyle = trainingStyleToUse,
                        experienceLevel = experienceLevel,
                        preferredFrequency = latestProfile?.preferredFrequency,
                        equipmentAndInterests = latestProfile?.trainingInterests,
                        trainingExperience = latestProfile?.trainingExperience,
                        durationWeeks = DEFAULT_DURATION_WEEKS
                    )
                    val generateResult = generateAiWorkoutPlanUseCase(
                        prompt = prompt,
                        clientId = null,
                        fitnessLevel = experienceLevel,
                        preferredSplit = FitnessGoal.recommendedSplit(goalsToSubmit),
                        startDate = commitStartDate,
                        durationWeeks = DEFAULT_DURATION_WEEKS,
                        fitnessGoals = FitnessGoal.toApiValues(goalsToSubmit),
                        trainingStyle = trainingStyleToUse?.apiValue
                    )
                    if (generateResult.isFailure) {
                        if (!sessionGuard.isCurrentSession(ownerSession)) return@launch
                        setErrorState(generateResult.exceptionOrNull())
                        return@launch
                    }
                    generateResult.getOrThrow().also { generated ->
                        pendingPreview = generated
                    }
                }

                // 3. Check for existing coach-assigned or personal plans so coach schedules are never overwritten
                val preservationDecision = resolvePlanPreservationDecision(
                    preview = preview,
                    latestProfile = latestProfile,
                    date = commitStartDate
                )
                val baseIdempotencyKey = pendingIdempotencyKey ?: UUID.randomUUID().toString()
                pendingIdempotencyKey = baseIdempotencyKey

                val committedPlanResult = commitWithCoachProtection(
                    preview = preview,
                    baseIdempotencyKey = baseIdempotencyKey,
                    startDate = commitStartDate,
                    shouldPreserveExisting = preservationDecision.shouldPreserveExisting,
                    expectedActivePlanId = preservationDecision.expectedActivePlanId
                )

                if (committedPlanResult.isFailure) {
                    if (!sessionGuard.isCurrentSession(ownerSession)) return@launch
                    setErrorState(committedPlanResult.exceptionOrNull())
                    return@launch
                }

                val savedPlan = committedPlanResult.getOrThrow()
                if (!sessionGuard.isCurrentSession(ownerSession)) return@launch

                // 4. Mark onboarding complete only after backend commit succeeds
                if (resolvedUserId != null) {
                    authRepository.saveCachedFitnessGoals(goalsToSubmit, resolvedUserId)
                    authRepository.saveCachedTrainingStyle(trainingStyleToUse, resolvedUserId)
                    authRepository.setFitnessGoalsOnboardingCompleted(
                        completed = true,
                        userId = resolvedUserId
                    )
                    fitnessGoalsSessionStore.publish(
                        userId = resolvedUserId,
                        goals = goalsToSubmit,
                        isOnboardingCompleted = true,
                        isBackendConfirmed = true,
                        trainingStyle = trainingStyleToUse
                    )
                    verifiedUserId = resolvedUserId
                    deferredOnlineCheckForUserId = null
                }

                pendingPreview = null
                pendingIdempotencyKey = null
                pendingSelectionKey = null
                pendingStartDate = null

                _uiState.update {
                    it.copy(
                        phase = FitnessGoalsOnboardingPhase.SELECTION,
                        errorMessage = null,
                        errorResId = null
                    )
                }
                _navEvents.emit(
                    FitnessGoalsNavEvent.NavigateToPlanDetails(
                        planId = savedPlan.id,
                        startDate = commitStartDate
                    )
                )
            } finally {
                generationJob = null
            }
        }
    }

    fun retryGeneration() {
        val current = _uiState.value
        val styleToUse = if (current.wasTrainingStyleSkipped) null else current.selectedTrainingStyle
        executeOnboardingPlanGeneration(trainingStyleToUse = styleToUse)
    }

    private suspend fun persistSelectedPreferencesToProfile(
        goals: List<FitnessGoal>,
        trainingStyle: TrainingStyle?,
        existingProfile: ClientProfile?,
        userId: Long?
    ): Result<ClientProfile> {
        val updatedInterests = if (trainingStyle != null) {
            TrainingStyle.mergeIntoTrainingInterests(
                existingInterests = existingProfile?.trainingInterests,
                trainingStyle = trainingStyle
            )
        } else {
            existingProfile?.trainingInterests?.takeIf { it.isNotBlank() }
        }
        val request = ClientProfileRequestDto(
            displayName = existingProfile?.displayName?.takeIf { it.isNotBlank() },
            avatarUrl = existingProfile?.avatarUrl?.takeIf { it.isNotBlank() },
            bio = existingProfile?.bio?.takeIf { it.isNotBlank() },
            experienceLevel = existingProfile?.experienceLevel?.takeIf { it.isNotBlank() },
            trainingExperience = existingProfile?.trainingExperience?.takeIf { it.isNotBlank() },
            primaryGoals = FitnessGoal.formatForProfile(goals),
            trainingInterests = updatedInterests,
            preferredFrequency = existingProfile?.preferredFrequency?.takeIf { it.isNotBlank() },
            coachingLanguage = existingProfile?.coachingLanguage?.takeIf { it.isNotBlank() },
            heightCm = existingProfile?.heightCm,
            weightKg = existingProfile?.weightKg,
            gender = existingProfile?.gender?.apiValue,
            trainingStyle = trainingStyle?.apiValue
        )
        return profileRepository.updateMyClientProfile(request).onSuccess { updated ->
            cachedProfile = updated
            if (userId != null) {
                authRepository.saveCachedFitnessGoals(goals, userId)
                authRepository.saveCachedTrainingStyle(trainingStyle, userId)
                fitnessGoalsSessionStore.publish(
                    userId = userId,
                    goals = goals,
                    isOnboardingCompleted = false,
                    isBackendConfirmed = true,
                    trainingStyle = trainingStyle
                )
            }
        }
    }

    private suspend fun resolvePlanPreservationDecision(
        preview: AiWorkoutPlanPreview,
        latestProfile: ClientProfile?,
        date: String
    ): PlanPreservationDecision {
        val assignmentsResult = getWorkoutPlansUseCase.getMyAssignments()
        val activeAssignments = assignmentsResult.getOrNull()
            .orEmpty()
            .filter { !it.status.isCancelledOrEnded }
        val todayResolution = workoutPlanRepository
            .resolveTodayWorkout(date = date, activePlanId = null)
            .getOrNull()
        val hasCoachToday = todayResolution != null &&
            (todayResolution.activeCoach || todayResolution.source == WorkoutSource.COACH)

        val activePersonalPlanResult = getWorkoutPlansUseCase.getLatestActivePlan(clientId = null)
        val activePersonalPlan = activePersonalPlanResult.getOrNull()

        val hasExistingProfilePlan = (latestProfile?.activePlansCount ?: 0L) > 0L ||
            latestProfile?.currentPlanId != null
        val uncertainCoachState = assignmentsResult.isFailure &&
            (latestProfile?.connectedCoach != null || hasExistingProfilePlan)
        val uncertainPersonalPlan = activePersonalPlanResult.isFailure && hasExistingProfilePlan

        val shouldPreserveExisting = activeAssignments.isNotEmpty() ||
            hasCoachToday ||
            activePersonalPlan != null ||
            hasExistingProfilePlan ||
            preview.metadata.hasConflicts ||
            uncertainCoachState ||
            uncertainPersonalPlan

        return if (shouldPreserveExisting) {
            PlanPreservationDecision(
                shouldPreserveExisting = true,
                expectedActivePlanId = null
            )
        } else {
            PlanPreservationDecision(
                shouldPreserveExisting = false,
                expectedActivePlanId = 0L
            )
        }
    }

    private suspend fun commitWithCoachProtection(
        preview: AiWorkoutPlanPreview,
        baseIdempotencyKey: String,
        startDate: String,
        shouldPreserveExisting: Boolean,
        expectedActivePlanId: Long?
    ): Result<UserWorkoutPlan> {
        val replaceExisting = !shouldPreserveExisting
        val initialResult = commitAiWorkoutPlanUseCase(
            plan = preview,
            idempotencyKey = baseIdempotencyKey,
            startDate = startDate,
            replaceExisting = replaceExisting,
            clientId = null,
            expectedActivePlanId = expectedActivePlanId
        )

        val err = initialResult.exceptionOrNull()
        if (replaceExisting && err is HttpException && err.code() == 409) {
            // A concurrent active/coach plan was created before commit; preserve it safely.
            val fallbackKey = "$baseIdempotencyKey-preserve"
            pendingIdempotencyKey = fallbackKey
            return commitAiWorkoutPlanUseCase(
                plan = preview,
                idempotencyKey = fallbackKey,
                startDate = startDate,
                replaceExisting = false,
                clientId = null,
                expectedActivePlanId = null
            )
        }
        return initialResult
    }

    private fun setErrorState(throwable: Throwable?) {
        if (!connectivityMonitor.isConnected()) {
            _uiState.update {
                it.copy(
                    phase = FitnessGoalsOnboardingPhase.ERROR,
                    errorMessage = null,
                    errorResId = R.string.fitness_goals_offline_error
                )
            }
            return
        }
        val message = throwable?.let { NetworkErrorParser.toUserMessage(it) }
        _uiState.update {
            it.copy(
                phase = FitnessGoalsOnboardingPhase.ERROR,
                errorMessage = message,
                errorResId = if (message.isNullOrBlank()) R.string.fitness_goals_error_title else null
            )
        }
    }

    private fun syncLocalGoalsToStore(userId: Long) {
        val cached = authRepository.getCachedFitnessGoals(userId)
        val cachedStyle = authRepository.getCachedTrainingStyle(userId)
        fitnessGoalsSessionStore.publish(
            userId = userId,
            goals = cached,
            isOnboardingCompleted = true,
            isBackendConfirmed = cached.isNotEmpty() || cachedStyle != null,
            trainingStyle = cachedStyle
        )
    }

    enum class OnboardingStartDestination {
        HOME,
        FITNESS_GOALS_ONBOARDING,
        ADMIN_DASHBOARD
    }

    private data class PlanPreservationDecision(
        val shouldPreserveExisting: Boolean,
        val expectedActivePlanId: Long?
    )

    companion object {
        private const val ROLE_ADMIN = "ROLE_ADMIN"
        private const val DEFAULT_FITNESS_LEVEL = "INTERMEDIATE"
        private const val DEFAULT_DURATION_WEEKS = 4
    }
}

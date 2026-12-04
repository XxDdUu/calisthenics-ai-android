package com.calisthenics.ai.data.local

import com.calisthenics.ai.domain.model.FitnessGoal
import com.calisthenics.ai.domain.model.TrainingStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class FitnessGoalsSessionState(
    val userId: Long,
    val goals: List<FitnessGoal>,
    val trainingStyle: TrainingStyle? = null,
    val isOnboardingCompleted: Boolean,
    val isBackendConfirmed: Boolean
)

@Singleton
open class FitnessGoalsSessionStore @Inject constructor() {
    private val _state = MutableStateFlow<FitnessGoalsSessionState?>(null)
    open val state: StateFlow<FitnessGoalsSessionState?> = _state.asStateFlow()

    open fun publish(
        userId: Long,
        goals: Collection<FitnessGoal>,
        isOnboardingCompleted: Boolean,
        isBackendConfirmed: Boolean = true,
        trainingStyle: TrainingStyle? = null
    ) {
        if (userId <= 0L) return
        _state.value = FitnessGoalsSessionState(
            userId = userId,
            goals = goals.distinct(),
            trainingStyle = trainingStyle,
            isOnboardingCompleted = isOnboardingCompleted,
            isBackendConfirmed = isBackendConfirmed
        )
    }

    open fun clear() {
        _state.value = null
    }
}

package com.calisthenics.ai.ui.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.data.local.AccountSessionGuard
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.data.remote.dto.ExerciseProgressDto
import com.calisthenics.ai.data.remote.dto.ProgressChartDataPointDto
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.domain.repository.AnalyticsRepository
import com.calisthenics.ai.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class ExerciseProgressUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val progress: ExerciseProgressDto? = null,
    val selectedFilter: String = "30d",
    val selectedMetric: ProgressMetricType = ProgressMetricType.AUTO,
    val exerciseDetail: Exercise? = null,
    val muscleProfile: ExerciseMuscleProfile = ExerciseMuscleProfile.EMPTY
)

enum class ProgressMetricType(val label: String, val unit: String) {
    AUTO("Progress", ""),
    WEIGHT("Strength", "kg"),
    REPS("Reps", "reps"),
    DURATION("Duration", "s"),
    VOLUME("Volume", "kg")
}

@HiltViewModel
class ExerciseProgressViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    savedStateHandle: SavedStateHandle,
    private val accountSessionManager: AccountSessionManager = AccountSessionManager(),
    private val exerciseRepository: ExerciseRepository? = null
) : ViewModel() {

    private val exerciseId: Long = savedStateHandle.get<Long>("exerciseId")
        ?: savedStateHandle.get<String>("exerciseId")?.toLongOrNull()
        ?: 0L

    private val _uiState = MutableStateFlow(ExerciseProgressUiState())
    val uiState: StateFlow<ExerciseProgressUiState> = _uiState.asStateFlow()

    private val sessionGuard = AccountSessionGuard(
        parentScope = viewModelScope,
        sessionManager = accountSessionManager,
        onSessionCleared = { _uiState.value = ExerciseProgressUiState() },
        onSessionActive = { load(filter = _uiState.value.selectedFilter) }
    )

    init {
        sessionGuard.startObserving()
        load(filter = _uiState.value.selectedFilter)
    }

    fun load(filter: String = _uiState.value.selectedFilter) {
        if (exerciseId <= 0L) {
            _uiState.update { it.copy(isLoading = false, error = "Invalid exercise ID.") }
            return
        }

        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isLoading = true, error = null, selectedFilter = filter) }
            coroutineScope {
                val progressDeferred = async { analyticsRepository.getExerciseProgress(exerciseId, filter) }
                val exerciseDeferred = async {
                    _uiState.value.exerciseDetail ?: runCatching {
                        exerciseRepository?.getExercises()?.getOrNull()
                    }.getOrNull()?.firstOrNull { it.id == exerciseId }
                }

                val progressResult = progressDeferred.await()
                val matchedExercise = exerciseDeferred.await()

                progressResult
                    .onSuccess { progress ->
                        if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                        // Determine best default metric based on exercise
                        val defaultMetric = when {
                            progress.maxWeightKg != null && progress.maxWeightKg > 0 -> ProgressMetricType.WEIGHT
                            progress.maxHoldDurationSeconds != null && progress.maxHoldDurationSeconds > 0 -> ProgressMetricType.DURATION
                            else -> ProgressMetricType.REPS
                        }
                        val resolvedProfile = resolveExerciseMuscleProfile(
                            matchedExercise = matchedExercise,
                            progress = progress
                        )

                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                progress = progress,
                                exerciseDetail = matchedExercise ?: current.exerciseDetail,
                                muscleProfile = resolvedProfile,
                                selectedMetric = if (current.selectedMetric == ProgressMetricType.AUTO) defaultMetric else current.selectedMetric
                            )
                        }
                    }
                    .onFailure { error ->
                        if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                exerciseDetail = matchedExercise ?: current.exerciseDetail,
                                muscleProfile = matchedExercise?.muscleProfile ?: current.muscleProfile,
                                error = error.localizedMessage ?: "Failed to load exercise progress."
                            )
                        }
                    }
            }
        }
    }

    private fun resolveExerciseMuscleProfile(
        matchedExercise: Exercise?,
        progress: ExerciseProgressDto
    ): ExerciseMuscleProfile {
        val progressPrimary = (progress.primaryMuscles + progress.primaryMuscleIds)
            .mapNotNull { CanonicalMuscleId.fromId(it) }
        val progressSecondary = progress.secondaryMuscleIds
            .mapNotNull { CanonicalMuscleId.fromId(it) }
        if (progressPrimary.isNotEmpty() || progressSecondary.isNotEmpty()) {
            return ExerciseMuscleProfile.normalize(
                primary = progressPrimary,
                secondary = progressSecondary
            )
        }

        val catalogProfile = matchedExercise?.muscleProfile
        if (catalogProfile != null && !catalogProfile.isEmpty) {
            return catalogProfile
        }

        val parsedCategory = runCatching {
            ExerciseCategory.valueOf(progress.exerciseCategory.trim().uppercase())
        }.getOrNull()
        return CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = progress.targetMuscles,
            secondaryMuscles = progress.secondaryMuscles,
            exerciseCode = matchedExercise?.code?.takeIf { it.isNotBlank() } ?: progress.exerciseName,
            category = matchedExercise?.category ?: parsedCategory
        )
    }

    fun onFilterSelected(filter: String) {
        load(filter)
    }

    fun onMetricSelected(metric: ProgressMetricType) {
        _uiState.update { it.copy(selectedMetric = metric) }
    }

    fun getMetricChartPoints(): List<ProgressChartDataPointDto> {
        val raw = _uiState.value.progress?.chartData ?: return emptyList()
        val metric = _uiState.value.selectedMetric

        return raw.map { dp ->
            val value = when (metric) {
                ProgressMetricType.WEIGHT -> dp.weightKg ?: dp.value
                ProgressMetricType.REPS -> (dp.reps ?: dp.value.toInt()).toDouble()
                ProgressMetricType.DURATION -> (dp.durationSeconds ?: dp.value.toInt()).toDouble()
                ProgressMetricType.VOLUME -> dp.totalVolume ?: dp.value
                ProgressMetricType.AUTO -> dp.value
            }
            dp.copy(value = value)
        }
    }
}


package com.calisthenics.ai.ui.progression

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.SkillDetail
import com.calisthenics.ai.domain.model.SkillExercise
import com.calisthenics.ai.domain.model.SkillProgressionLevelDetail
import com.calisthenics.ai.domain.model.SkillRelationType
import com.calisthenics.ai.domain.usecase.GetProgressionsUseCase
import com.calisthenics.ai.domain.usecase.GetSkillDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProgressionUiState(
    val isLoading: Boolean = false,
    val parentExerciseCode: String = "",
    val skillDetail: SkillDetail? = null,
    val progressions: List<Exercise> = emptyList(),
    val selectedProgression: Exercise? = null,
    val selectedSkillExercise: SkillExercise? = null,
    val selectedDifficultyFilter: DifficultyLevel? = null,
    val searchQuery: String = "",
    val collapsedLevelNumbers: Set<Int> = emptySet(),
    val isSupportingSectionExpanded: Boolean = true,
    val error: String? = null
) {
    val effectiveTitle: String
        get() = skillDetail?.name?.takeIf { it.isNotBlank() }
            ?: parentExerciseCode.removePrefix("CAL_").removePrefix("GYM_").replace('_', ' ')

    val effectiveTrainingType: ExerciseTrainingType
        get() = skillDetail?.trainingType
            ?: selectedProgression?.trainingType
            ?: ExerciseTrainingType.CALISTHENICS

    val filteredLevels: List<SkillProgressionLevelDetail>
        get() {
            val detail = skillDetail ?: return emptyList()
            return detail.progressionLevels.mapNotNull { level ->
                val matchingExercises = level.exercises
                    .filter { matchesDifficulty(it.exercise.difficulty, level.difficulty) }
                    .filter { matchesSearch(it, level.title) }
                val levelMatchesDifficulty = selectedDifficultyFilter == null || level.difficulty == selectedDifficultyFilter
                val levelMatchesSearch = searchQuery.isBlank() ||
                    level.title.contains(searchQuery.trim(), ignoreCase = true) ||
                    level.description.contains(searchQuery.trim(), ignoreCase = true)

                if (matchingExercises.isNotEmpty() || (levelMatchesDifficulty && levelMatchesSearch && level.exercises.isEmpty())) {
                    level.copy(exercises = matchingExercises)
                } else {
                    null
                }
            }
        }

    val filteredRelatedExercises: List<SkillExercise>
        get() {
            val source = skillDetail?.relatedExercises
                ?: progressions.map { ex ->
                    SkillExercise(
                        exercise = ex,
                        relationType = SkillRelationType.PRIMARY,
                        progressionLevelNumber = null,
                        progressionLevelCode = null,
                        progressionLevelTitle = ex.progressionLevel.ifBlank { null },
                        videoAnalysisSupported = ex.videoAnalysisSupported || ex.trainingType != ExerciseTrainingType.GYM,
                        analysisExerciseCode = ex.code.ifBlank { parentExerciseCode },
                        supportedSkillCodes = ex.skillCodes,
                        supportedSkillNames = ex.skillNames
                    )
                }
            return source
                .filter { selectedDifficultyFilter == null || it.exercise.difficulty == selectedDifficultyFilter }
                .filter { matchesSearch(it, it.progressionLevelTitle.orEmpty()) }
        }

    val selectedVideoAnalysisCode: String
        get() = selectedSkillExercise?.analysisExerciseCode
            ?: skillDetail?.liveAnalysisExerciseCode
            ?: selectedProgression?.code?.takeIf { it.isNotBlank() }
            ?: parentExerciseCode

    val isSelectedVideoAnalysisSupported: Boolean
        get() = selectedSkillExercise?.videoAnalysisSupported
            ?: selectedProgression?.videoAnalysisSupported
            ?: skillDetail?.videoAnalysisSupported
            ?: (effectiveTrainingType == ExerciseTrainingType.CALISTHENICS)

    private fun matchesDifficulty(exDifficulty: DifficultyLevel, levelDifficulty: DifficultyLevel): Boolean {
        val filter = selectedDifficultyFilter ?: return true
        return exDifficulty == filter || levelDifficulty == filter
    }

    private fun matchesSearch(skillExercise: SkillExercise, levelTitle: String): Boolean {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) return true
        val ex = skillExercise.exercise
        return ex.name.lowercase().contains(q) ||
            ex.code.lowercase().contains(q) ||
            ex.targetMuscles.lowercase().contains(q) ||
            ex.equipment.lowercase().contains(q) ||
            ex.description.lowercase().contains(q) ||
            levelTitle.lowercase().contains(q) ||
            skillExercise.supportedSkillNames.any { it.lowercase().contains(q) }
    }
}

@HiltViewModel
class ProgressionSelectionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProgressionsUseCase: GetProgressionsUseCase,
    private val getSkillDetailUseCase: GetSkillDetailUseCase? = null
) : ViewModel() {

    constructor(
        savedStateHandle: SavedStateHandle,
        getProgressionsUseCase: GetProgressionsUseCase
    ) : this(savedStateHandle, getProgressionsUseCase, null)

    private val parentExerciseCode: String = savedStateHandle["exerciseCode"] ?: "PLANCHE"

    private val _uiState = MutableStateFlow(ProgressionUiState(parentExerciseCode = parentExerciseCode))
    val uiState: StateFlow<ProgressionUiState> = _uiState.asStateFlow()

    init {
        loadProgressions()
    }

    fun loadProgressions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            coroutineScope {
                val detailDeferred = async { getSkillDetailUseCase?.invoke(parentExerciseCode) }
                val legacyDeferred = async { getProgressionsUseCase(parentExerciseCode) }

                val detailResult = detailDeferred.await()
                val legacyResult = legacyDeferred.await()

                val detail = detailResult?.getOrNull()
                if (detail != null) {
                    val exercises = detail.relatedExercises.map { it.exercise }
                    val firstSkillEx = detail.progressionLevels.firstNotNullOfOrNull { it.exercises.firstOrNull() }
                        ?: detail.relatedExercises.firstOrNull()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            skillDetail = detail,
                            progressions = exercises,
                            selectedProgression = firstSkillEx?.exercise ?: exercises.firstOrNull(),
                            selectedSkillExercise = firstSkillEx,
                            error = null
                        )
                    }
                } else {
                    legacyResult
                        .onSuccess { list ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    progressions = list,
                                    selectedProgression = list.firstOrNull(),
                                    error = null
                                )
                            }
                        }
                        .onFailure { throwable ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = detailResult?.exceptionOrNull()?.localizedMessage
                                        ?: throwable.localizedMessage
                                        ?: "Failed to fetch progressions"
                                )
                            }
                        }
                }
            }
        }
    }

    fun selectProgression(progression: Exercise) {
        val matchedSkillEx = _uiState.value.skillDetail?.relatedExercises
            ?.firstOrNull { it.exercise.id == progression.id }
        _uiState.update {
            it.copy(
                selectedProgression = progression,
                selectedSkillExercise = matchedSkillEx
            )
        }
    }

    fun selectSkillExercise(skillExercise: SkillExercise) {
        _uiState.update {
            it.copy(
                selectedProgression = skillExercise.exercise,
                selectedSkillExercise = skillExercise
            )
        }
    }

    fun selectDifficultyFilter(difficulty: DifficultyLevel?) {
        _uiState.update { state ->
            val next = if (state.selectedDifficultyFilter == difficulty) null else difficulty
            state.copy(selectedDifficultyFilter = next)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleLevelCollapsed(levelNumber: Int) {
        _uiState.update { state ->
            val updated = state.collapsedLevelNumbers.toMutableSet()
            if (!updated.add(levelNumber)) {
                updated.remove(levelNumber)
            }
            state.copy(collapsedLevelNumbers = updated)
        }
    }

    fun toggleSupportingSectionExpanded() {
        _uiState.update { it.copy(isSupportingSectionExpanded = !it.isSupportingSectionExpanded) }
    }
}

package com.calisthenics.ai.ui.exercisetree

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.data.local.AccountSessionGuard
import com.calisthenics.ai.data.local.AccountSessionManager
import com.calisthenics.ai.domain.model.*
import com.calisthenics.ai.domain.repository.ExerciseTreeRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import com.calisthenics.ai.domain.usecase.AddExerciseToPlanDayUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class ExerciseTreeViewMode {
    TREE,
    LIST
}

data class AddToWorkoutDialogState(
    val isOpen: Boolean = false,
    val isLoadingPlans: Boolean = false,
    val isSubmitting: Boolean = false,
    val plans: List<UserWorkoutPlan> = emptyList(),
    val selectedPlanId: Long? = null,
    val selectedDayId: Long? = null,
    val setsText: String = "3",
    val repsText: String = "10",
    val durationText: String = "",
    val restSecondsText: String = "90",
    val notesText: String = "",
    val error: String? = null,
    val successMessage: String? = null
)

data class ExerciseTreesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val totalServerExercises: Int = 0,
    val calisthenicsExerciseCount: Int = 0,
    val gymExerciseCount: Int = 0,
    val selectedTrainingType: ExerciseTreeCategoryType = ExerciseTreeCategoryType.CALISTHENICS,
    val categoriesByType: Map<ExerciseTreeCategoryType, List<ExerciseTreeCategorySummary>> = emptyMap(),
    val selectedSubcategoryKey: String = "PUSH",
    val selectedDifficulty: DifficultyLevel? = null,
    val searchQuery: String = "",
    val searchAllCategories: Boolean = false,
    val viewMode: ExerciseTreeViewMode = ExerciseTreeViewMode.TREE,
    val nodes: List<ExerciseTreeNode> = emptyList(),
    val edges: List<ExerciseProgressionEdge> = emptyList(),
    val missingNodes: List<ExerciseTreeMissingNode> = emptyList(),
    val userProgress: ExerciseTreeUserProgress? = null,
    // Exercise detail sheet
    val isDetailLoading: Boolean = false,
    val detailError: String? = null,
    val selectedDetail: ExerciseTreeExerciseDetail? = null,
    val detailHistoryStack: List<Long> = emptyList(),
    // Add to workout dialog
    val addToWorkout: AddToWorkoutDialogState = AddToWorkoutDialogState(),
    // Admin audit & node edit sheet
    val isAdminAuditOpen: Boolean = false,
    val isAdminAuditLoading: Boolean = false,
    val adminAuditError: String? = null,
    val adminAudit: AdminExerciseTreeAudit? = null,
    val isUpdatingAdminNode: Boolean = false,
    val actionFeedback: String? = null
) {
    val activeCategories: List<ExerciseTreeCategorySummary>
        get() = categoriesByType[selectedTrainingType].orEmpty()

    val activeSubcategory: ExerciseTreeCategorySummary?
        get() = activeCategories.firstOrNull { it.subcategoryKey == selectedSubcategoryKey }

    val activeTreeExerciseCount: Int
        get() = when (selectedTrainingType) {
            ExerciseTreeCategoryType.CALISTHENICS -> calisthenicsExerciseCount
            ExerciseTreeCategoryType.GYM -> gymExerciseCount
        }
}

@HiltViewModel
class ExerciseTreesViewModel @Inject constructor(
    private val exerciseTreeRepository: ExerciseTreeRepository,
    private val workoutPlanRepository: WorkoutPlanRepository,
    private val addExerciseToPlanDayUseCase: AddExerciseToPlanDayUseCase,
    private val accountSessionManager: AccountSessionManager = AccountSessionManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExerciseTreesUiState())
    val uiState: StateFlow<ExerciseTreesUiState> = _uiState.asStateFlow()

    private val sessionGuard = AccountSessionGuard(
        parentScope = viewModelScope,
        sessionManager = accountSessionManager,
        onSessionCleared = {
            _uiState.value = ExerciseTreesUiState(isLoading = false)
        },
        onSessionActive = {
            loadInitial()
        }
    )

    init {
        sessionGuard.startObserving()
        loadInitial()
    }

    fun loadInitial() {
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isLoading = true, error = null) }
            val categoriesResult = exerciseTreeRepository.getCategories()
            if (!sessionGuard.isCurrentSession(captured)) return@launchScoped

            categoriesResult.onSuccess { cats ->
                val map = mapOf(
                    ExerciseTreeCategoryType.CALISTHENICS to cats.calisthenicsCategories,
                    ExerciseTreeCategoryType.GYM to cats.gymCategories
                )
                val currentType = _uiState.value.selectedTrainingType
                val defaultSub = map[currentType].orEmpty().firstOrNull()?.subcategoryKey
                    ?: if (currentType == ExerciseTreeCategoryType.CALISTHENICS) "PUSH" else "CHEST"
                _uiState.update {
                    it.copy(
                        totalServerExercises = cats.totalServerExercises,
                        calisthenicsExerciseCount = cats.calisthenicsExerciseCount,
                        gymExerciseCount = cats.gymExerciseCount,
                        categoriesByType = map,
                        selectedSubcategoryKey = it.selectedSubcategoryKey.takeIf { key ->
                            map[currentType].orEmpty().any { c -> c.subcategoryKey == key }
                        } ?: defaultSub
                    )
                }
                loadUserProgressSilently()
                loadActiveTree()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = err.localizedMessage ?: "Failed to load exercise progression trees"
                    )
                }
            }
        }
    }

    fun refresh() {
        _uiState.update { it.copy(isRefreshing = true) }
        loadInitial()
    }

    fun selectTrainingType(type: ExerciseTreeCategoryType) {
        if (_uiState.value.selectedTrainingType == type) return
        val firstSub = _uiState.value.categoriesByType[type].orEmpty().firstOrNull()?.subcategoryKey
            ?: if (type == ExerciseTreeCategoryType.CALISTHENICS) "PUSH" else "CHEST"
        _uiState.update {
            it.copy(
                selectedTrainingType = type,
                selectedSubcategoryKey = firstSub,
                searchAllCategories = false
            )
        }
        loadActiveTree()
    }

    fun selectSubcategory(subcategoryKey: String) {
        if (_uiState.value.selectedSubcategoryKey == subcategoryKey && !_uiState.value.searchAllCategories) return
        _uiState.update {
            it.copy(
                selectedSubcategoryKey = subcategoryKey,
                searchAllCategories = false
            )
        }
        loadActiveTree()
    }

    fun selectDifficulty(difficulty: DifficultyLevel?) {
        if (_uiState.value.selectedDifficulty == difficulty) return
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
        loadActiveTree()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchAllCategories = if (query.isBlank()) false else it.searchAllCategories
            )
        }
        loadActiveTree()
    }

    fun toggleSearchAllCategories(all: Boolean) {
        if (_uiState.value.searchAllCategories == all) return
        _uiState.update { it.copy(searchAllCategories = all) }
        loadActiveTree()
    }

    fun setViewMode(mode: ExerciseTreeViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(actionFeedback = null) }
    }

    fun loadActiveTree() {
        val state = _uiState.value
        val type = state.selectedTrainingType
        val subcategory = if (state.searchAllCategories && state.searchQuery.isNotBlank()) {
            null
        } else {
            state.selectedSubcategoryKey
        }
        val difficulty = state.selectedDifficulty
        val search = state.searchQuery.trim().takeIf { it.isNotBlank() }

        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isLoading = it.nodes.isEmpty(), error = null) }
            val result = if (subcategory != null) {
                exerciseTreeRepository.getSubcategoryTree(
                    category = type,
                    subcategory = subcategory,
                    difficulty = difficulty,
                    search = search
                )
            } else {
                exerciseTreeRepository.getTree(
                    category = type,
                    subcategory = null,
                    difficulty = difficulty,
                    search = search
                )
            }
            if (!sessionGuard.isCurrentSession(captured)) return@launchScoped

            result.onSuccess { tree ->
                val updatedMap = _uiState.value.categoriesByType.toMutableMap()
                if (tree.categories.isNotEmpty()) {
                    updatedMap[type] = tree.categories
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                        totalServerExercises = tree.totalServerExercises.coerceAtLeast(it.totalServerExercises),
                        categoriesByType = updatedMap,
                        nodes = tree.nodes,
                        edges = tree.edges,
                        missingNodes = tree.missingNodes
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = err.localizedMessage ?: "Unable to load progression tree"
                    )
                }
            }
        }
    }

    private fun loadUserProgressSilently() {
        sessionGuard.launchScoped { captured ->
            exerciseTreeRepository.getUserProgress().onSuccess { progress ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update { it.copy(userProgress = progress) }
            }
        }
    }

    fun openExerciseDetail(exerciseId: Long, pushHistory: Boolean = false) {
        val currentId = _uiState.value.selectedDetail?.exerciseId
        val updatedStack = if (pushHistory && currentId != null && currentId != exerciseId) {
            _uiState.value.detailHistoryStack + currentId
        } else if (!pushHistory) {
            emptyList()
        } else {
            _uiState.value.detailHistoryStack
        }

        sessionGuard.launchScoped { captured ->
            _uiState.update {
                it.copy(
                    isDetailLoading = true,
                    detailError = null,
                    detailHistoryStack = updatedStack
                )
            }
            exerciseTreeRepository.getExerciseDetail(
                exerciseId = exerciseId,
                preferredCategory = _uiState.value.selectedTrainingType
            ).onSuccess { detail ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update {
                    it.copy(
                        isDetailLoading = false,
                        selectedDetail = detail,
                        detailError = null
                    )
                }
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        isDetailLoading = false,
                        detailError = err.localizedMessage ?: "Failed to load exercise details"
                    )
                }
            }
        }
    }

    fun navigateDetailBack(): Boolean {
        val stack = _uiState.value.detailHistoryStack
        if (stack.isEmpty()) {
            dismissDetail()
            return false
        }
        val prevId = stack.last()
        _uiState.update { it.copy(detailHistoryStack = stack.dropLast(1)) }
        openExerciseDetail(prevId, pushHistory = false)
        return true
    }

    fun dismissDetail() {
        _uiState.update {
            it.copy(
                selectedDetail = null,
                isDetailLoading = false,
                detailError = null,
                detailHistoryStack = emptyList(),
                addToWorkout = AddToWorkoutDialogState()
            )
        }
    }

    // ==================== ADD TO WORKOUT ====================

    fun openAddToWorkoutDialog() {
        val detail = _uiState.value.selectedDetail ?: return
        val defaultSets = (detail.recommendedSets ?: detail.masteryCriteria?.targetSets ?: 3).toString()
        val isHold = detail.masteryCriteria?.targetHoldSeconds != null && detail.masteryCriteria.targetReps == null
        val defaultReps = if (isHold) "" else (detail.masteryCriteria?.targetReps?.toString()
            ?: detail.recommendedReps?.filter { it.isDigit() }?.takeIf { it.isNotBlank() && it.length <= 2 }
            ?: "10")
        val defaultDuration = if (isHold) (detail.masteryCriteria?.targetHoldSeconds?.toString() ?: "20") else ""
        val defaultRest = (detail.recommendedRestSeconds ?: 90).toString()

        _uiState.update {
            it.copy(
                addToWorkout = AddToWorkoutDialogState(
                    isOpen = true,
                    isLoadingPlans = true,
                    setsText = defaultSets,
                    repsText = defaultReps,
                    durationText = defaultDuration,
                    restSecondsText = defaultRest
                )
            )
        }

        sessionGuard.launchScoped { captured ->
            workoutPlanRepository.getPlans().onSuccess { plans ->
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                val preferredPlan = plans.firstOrNull { it.isActive } ?: plans.firstOrNull()
                val preferredDay = preferredPlan?.days?.firstOrNull { !it.isRestDay } ?: preferredPlan?.days?.firstOrNull()
                _uiState.update {
                    it.copy(
                        addToWorkout = it.addToWorkout.copy(
                            isLoadingPlans = false,
                            plans = plans,
                            selectedPlanId = preferredPlan?.id,
                            selectedDayId = preferredDay?.id,
                            error = if (plans.isEmpty()) "No workout plans found yet. Create a plan in Workout Plans first." else null
                        )
                    )
                }
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        addToWorkout = it.addToWorkout.copy(
                            isLoadingPlans = false,
                            error = err.localizedMessage ?: "Failed to load workout plans"
                        )
                    )
                }
            }
        }
    }

    fun dismissAddToWorkoutDialog() {
        _uiState.update { it.copy(addToWorkout = AddToWorkoutDialogState()) }
    }

    fun selectWorkoutPlan(planId: Long) {
        val plan = _uiState.value.addToWorkout.plans.firstOrNull { it.id == planId }
        val firstTrainingDay = plan?.days?.firstOrNull { !it.isRestDay } ?: plan?.days?.firstOrNull()
        _uiState.update {
            it.copy(
                addToWorkout = it.addToWorkout.copy(
                    selectedPlanId = planId,
                    selectedDayId = firstTrainingDay?.id,
                    error = null
                )
            )
        }
    }

    fun selectWorkoutDay(dayId: Long) {
        _uiState.update {
            it.copy(addToWorkout = it.addToWorkout.copy(selectedDayId = dayId, error = null))
        }
    }

    fun updateWorkoutPrescription(
        sets: String = _uiState.value.addToWorkout.setsText,
        reps: String = _uiState.value.addToWorkout.repsText,
        duration: String = _uiState.value.addToWorkout.durationText,
        restSeconds: String = _uiState.value.addToWorkout.restSecondsText,
        notes: String = _uiState.value.addToWorkout.notesText
    ) {
        _uiState.update {
            it.copy(
                addToWorkout = it.addToWorkout.copy(
                    setsText = sets,
                    repsText = reps,
                    durationText = duration,
                    restSecondsText = restSeconds,
                    notesText = notes,
                    error = null
                )
            )
        }
    }

    fun confirmAddToWorkout() {
        val detail = _uiState.value.selectedDetail ?: return
        val dialog = _uiState.value.addToWorkout
        val planId = dialog.selectedPlanId
        val dayId = dialog.selectedDayId
        if (planId == null || dayId == null) {
            _uiState.update {
                it.copy(addToWorkout = it.addToWorkout.copy(error = "Select a workout plan and training day."))
            }
            return
        }
        val sets = dialog.setsText.toIntOrNull()?.coerceIn(1, 20) ?: 3
        val reps = dialog.repsText.toIntOrNull()?.takeIf { it > 0 }
        val duration = dialog.durationText.toIntOrNull()?.takeIf { it > 0 }
        val rest = dialog.restSecondsText.toIntOrNull()?.coerceIn(15, 600) ?: 90
        val selectedDay = dialog.plans.firstOrNull { it.id == planId }?.days?.firstOrNull { it.id == dayId }
        val displayOrder = (selectedDay?.exercises?.size ?: 0) + 1

        sessionGuard.launchScoped { captured ->
            _uiState.update {
                it.copy(addToWorkout = it.addToWorkout.copy(isSubmitting = true, error = null))
            }
            addExerciseToPlanDayUseCase(
                planId = planId,
                dayId = dayId,
                exerciseId = detail.exerciseId,
                sets = sets,
                reps = reps,
                durationSeconds = duration,
                restSeconds = rest,
                displayOrder = displayOrder,
                notes = dialog.notesText.trim().takeIf { it.isNotBlank() }
            ).onSuccess {
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                val dayName = selectedDay?.dayOfWeek?.displayName ?: "workout day"
                _uiState.update {
                    it.copy(
                        addToWorkout = AddToWorkoutDialogState(),
                        actionFeedback = "Added ${detail.name} to $dayName"
                    )
                }
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        addToWorkout = it.addToWorkout.copy(
                            isSubmitting = false,
                            error = err.localizedMessage ?: "Failed to add exercise to workout plan"
                        )
                    )
                }
            }
        }
    }

    // ==================== AI CONTEXT BUILDER ====================

    fun buildAiContextPrompt(detail: ExerciseTreeExerciseDetail, userQuestion: String): String {
        val nextNames = detail.nextProgressions.joinToString(", ") { "${it.name} (exerciseId=${it.exerciseId})" }
        val prevNames = detail.previousProgressions.joinToString(", ") { "${it.name} (exerciseId=${it.exerciseId})" }
        val prereqNames = detail.prerequisites.joinToString(", ") { "${it.name} (exerciseId=${it.exerciseId})" }
        return buildString {
            append(userQuestion.trim())
            append("\n\n[Exercise Tree Context: ")
            append("${detail.name} [exerciseId=${detail.exerciseId}], ")
            append("Tree=${detail.treeCategory.displayName}/${detail.subcategoryDisplayName ?: detail.subcategoryKey.orEmpty()}, ")
            append("Level=${ExerciseTreeColors.difficultyLabel(detail.progressionDifficulty)}")
            detail.progress?.let { p ->
                append(", Status=${p.status.label} (${p.qualifyingSessions}/${p.requiredSessions} sessions)")
            }
            if (prereqNames.isNotBlank()) append(", Prerequisites=$prereqNames")
            if (prevNames.isNotBlank()) append(", Previous=$prevNames")
            if (nextNames.isNotBlank()) append(", Next=$nextNames")
            append("]")
        }
    }

    // ==================== ADMIN AUDIT & REVIEW ====================

    fun openAdminAudit() {
        _uiState.update { it.copy(isAdminAuditOpen = true, isAdminAuditLoading = true, adminAuditError = null) }
        sessionGuard.launchScoped { captured ->
            exerciseTreeRepository.getAdminAuditReport()
                .onSuccess { audit ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                    _uiState.update {
                        it.copy(
                            isAdminAuditLoading = false,
                            adminAudit = audit,
                            adminAuditError = null
                        )
                    }
                }
                .onFailure { err ->
                    if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                    _uiState.update {
                        it.copy(
                            isAdminAuditLoading = false,
                            adminAuditError = err.localizedMessage ?: "Failed to load admin audit report"
                        )
                    }
                }
        }
    }

    fun dismissAdminAudit() {
        _uiState.update { it.copy(isAdminAuditOpen = false) }
    }

    fun approveAdminNodeClassification(
        nodeId: Long,
        difficulty: DifficultyLevel,
        syncCatalogDifficulty: Boolean = false
    ) {
        sessionGuard.launchScoped { captured ->
            _uiState.update { it.copy(isUpdatingAdminNode = true) }
            exerciseTreeRepository.updateNodeClassification(
                nodeId = nodeId,
                progressionDifficulty = difficulty,
                difficultyValidated = true,
                syncCatalogDifficulty = syncCatalogDifficulty,
                needsManualReview = false,
                reviewNotes = "Validated via Exercise Trees Admin Audit"
            ).onSuccess {
                if (!sessionGuard.isCurrentSession(captured)) return@onSuccess
                _uiState.update {
                    it.copy(
                        isUpdatingAdminNode = false,
                        actionFeedback = "Classification validated (${ExerciseTreeColors.difficultyLabel(difficulty)})"
                    )
                }
                openAdminAudit()
                loadActiveTree()
            }.onFailure { err ->
                if (!sessionGuard.isCurrentSession(captured)) return@onFailure
                _uiState.update {
                    it.copy(
                        isUpdatingAdminNode = false,
                        adminAuditError = err.localizedMessage ?: "Failed to update node classification"
                    )
                }
            }
        }
    }
}

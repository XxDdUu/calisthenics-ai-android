package com.calisthenics.ai.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.domain.model.AnalysisResult
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.QuotaEntitlement
import com.calisthenics.ai.domain.model.SkillCatalog
import com.calisthenics.ai.domain.model.SkillCategory
import com.calisthenics.ai.domain.model.SkillSummary
import com.calisthenics.ai.domain.model.TrainingTypeSummary
import com.calisthenics.ai.domain.repository.AnalysisRepository
import com.calisthenics.ai.domain.usecase.GetExercisesUseCase
import com.calisthenics.ai.domain.usecase.GetSkillCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CoreVideoExercise(
    val code: String,
    val displayName: String,
    val subtitle: String,
    val cameraHint: String,
    val exerciseId: Long = 0L,
    val exercise: Exercise? = null,
    val muscleProfile: ExerciseMuscleProfile = CanonicalMuscleId.resolveFromLegacyText(
        targetMuscles = null,
        secondaryMuscles = null,
        exerciseCode = code
    )
)

enum class UpgradeDialogReason {
    QUOTA_BANNER,
    LIVE_ANALYSIS_LOCKED
}

enum class AnalysisSelectionTab {
    ALL,
    EXERCISES,
    HISTORY
}

data class SkillCategorySection(
    val category: SkillCategory,
    val skills: List<SkillSummary>,
    val isCollapsed: Boolean
)

data class ExerciseSelectionUiState(
    val isLoading: Boolean = false,
    val exercises: List<Exercise> = emptyList(),
    val coreVideoExercises: List<CoreVideoExercise> = defaultCoreVideoExercises(),
    val parentExercises: List<ParentExerciseGroup> = emptyList(),
    val skillCatalog: SkillCatalog? = null,
    val selectedTrainingType: ExerciseTrainingType = ExerciseTrainingType.CALISTHENICS,
    val selectedSkillCategoryKey: String? = null,
    val skillSearchQuery: String = "",
    val selectedSkillDifficulty: DifficultyLevel? = null,
    val onlyVideoSupportedSkills: Boolean = false,
    val collapsedCategoryKeys: Set<String> = emptySet(),
    val expandedSkillPreviewCodes: Set<String> = emptySet(),
    val quota: QuotaEntitlement? = null,
    val isLoadingQuota: Boolean = false,
    val quotaError: String? = null,
    val videoHistory: List<AnalysisResult> = emptyList(),
    val isLoadingHistory: Boolean = false,
    val historyError: String? = null,
    val selectedTab: AnalysisSelectionTab = AnalysisSelectionTab.ALL,
    val showUpgradeDialog: Boolean = false,
    val upgradeDialogReason: UpgradeDialogReason = UpgradeDialogReason.QUOTA_BANNER,
    val isUpdatingMembership: Boolean = false,
    val membershipError: String? = null,
    val error: String? = null
) {
    val parentExerciseProfiles: Map<String, ExerciseMuscleProfile>
        get() = parentExercises.associate { it.code to it.muscleProfile }

    val trainingTypeSummaries: List<TrainingTypeSummary>
        get() = skillCatalog?.trainingTypes?.takeIf { it.isNotEmpty() } ?: listOf(
            TrainingTypeSummary(
                trainingType = ExerciseTrainingType.CALISTHENICS,
                displayName = "Calisthenics",
                description = "Bodyweight skills, levers, handstands, unilateral legs, and mobility.",
                categoryCount = categoriesForSelectedType(ExerciseTrainingType.CALISTHENICS).size,
                skillCount = allSkillsForType(ExerciseTrainingType.CALISTHENICS).size,
                exerciseCount = exercises.count { it.trainingType != ExerciseTrainingType.GYM }
            ),
            TrainingTypeSummary(
                trainingType = ExerciseTrainingType.GYM,
                displayName = "Gym / Weight Training",
                description = "Barbell, dumbbell, cable, and machine strength & hypertrophy progressions.",
                categoryCount = categoriesForSelectedType(ExerciseTrainingType.GYM).size,
                skillCount = allSkillsForType(ExerciseTrainingType.GYM).size,
                exerciseCount = exercises.count {
                    it.trainingType == ExerciseTrainingType.GYM || it.trainingType == ExerciseTrainingType.BOTH
                }
            )
        )

    val activeCategories: List<SkillCategory>
        get() = categoriesForSelectedType(selectedTrainingType)

    val categorizedSkillSections: List<SkillCategorySection>
        get() {
            val categories = activeCategories
            val filteredSkills = allSkillsForType(selectedTrainingType)
                .filter { matchesDifficulty(it) }
                .filter { !onlyVideoSupportedSkills || it.videoAnalysisSupported }
                .filter { matchesSearch(it) }

            val visibleCategories = if (selectedSkillCategoryKey == null) {
                categories
            } else {
                categories.filter { it.categoryKey.equals(selectedSkillCategoryKey, ignoreCase = true) }
            }

            return visibleCategories.mapNotNull { category ->
                val catKey = category.categoryKey.uppercase()
                val skillsInCat = filteredSkills.filter { skill ->
                    skill.categoryKeys.any { it.equals(catKey, ignoreCase = true) } ||
                        skill.categoryKey.equals(catKey, ignoreCase = true)
                }
                if (skillsInCat.isEmpty()) {
                    null
                } else {
                    SkillCategorySection(
                        category = category,
                        skills = skillsInCat,
                        isCollapsed = collapsedCategoryKeys.contains(catKey)
                    )
                }
            }
        }

    val totalFilteredSkillsCount: Int
        get() = categorizedSkillSections
            .flatMap { it.skills }
            .distinctBy { it.code }
            .size

    fun resolveSkillMuscleProfile(skill: SkillSummary): ExerciseMuscleProfile {
        val normCode = skill.code.removePrefix("CAL_").removePrefix("GYM_")
        parentExerciseProfiles[normCode]?.takeUnless { it.isEmpty }?.let { return it }
        parentExerciseProfiles[skill.code]?.takeUnless { it.isEmpty }?.let { return it }

        val linkedExercises = exercises.filter { ex ->
            ex.skillCodes.any { it.equals(skill.code, ignoreCase = true) } ||
                ex.skillNames.any { it.equals(skill.name, ignoreCase = true) }
        }
        val memberProfiles = linkedExercises.map { it.muscleProfile }.filterNot { it.isEmpty }
        if (memberProfiles.isNotEmpty()) {
            return ExerciseMuscleProfile.normalize(
                primary = memberProfiles.flatMap { it.primaryMuscles },
                secondary = memberProfiles.flatMap { it.secondaryMuscles }
            )
        }
        return CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = skill.name + " " + skill.subcategory,
            secondaryMuscles = skill.description,
            exerciseCode = normCode
        )
    }

    private fun categoriesForSelectedType(type: ExerciseTrainingType): List<SkillCategory> {
        val backendCats = skillCatalog?.categories
            ?.filter { it.trainingType == type }
            ?.sortedBy { it.displayOrder }
            .orEmpty()
        if (backendCats.isNotEmpty()) {
            return backendCats
        }
        return fallbackCategoriesForType(type, allSkillsForType(type))
    }

    private fun allSkillsForType(type: ExerciseTrainingType): List<SkillSummary> {
        val backendSkills = skillCatalog?.skills
            ?.filter { it.trainingType == type }
            .orEmpty()
        if (backendSkills.isNotEmpty()) {
            return backendSkills
        }
        return synthesizeFallbackSkills(type, exercises, parentExercises)
    }

    private fun matchesDifficulty(skill: SkillSummary): Boolean {
        val filter = selectedSkillDifficulty ?: return true
        return skill.availableDifficulties.contains(filter) ||
            skill.progressionLevels.any { it.difficulty == filter }
    }

    private fun matchesSearch(skill: SkillSummary): Boolean {
        val q = skillSearchQuery.trim().lowercase()
        if (q.isEmpty()) return true
        return skill.name.lowercase().contains(q) ||
            skill.code.lowercase().contains(q) ||
            skill.subcategory.lowercase().contains(q) ||
            skill.categoryDisplayName.lowercase().contains(q) ||
            skill.description.lowercase().contains(q) ||
            skill.progressionLevels.any {
                it.title.lowercase().contains(q) || it.description.lowercase().contains(q)
            }
    }
}

data class ParentExerciseGroup(
    val name: String,
    val code: String,
    val count: Int,
    val muscleProfile: ExerciseMuscleProfile = CanonicalMuscleId.resolveFromLegacyText(
        targetMuscles = null,
        secondaryMuscles = null,
        exerciseCode = code
    ),
    val legacyTargetText: String = "",
    val trainingType: ExerciseTrainingType = ExerciseTrainingType.CALISTHENICS,
    val categoryKey: String = "SKILLS"
)

private fun defaultCoreVideoExercises(): List<CoreVideoExercise> = listOf(
    CoreVideoExercise(
        code = "SQUAT",
        displayName = "Squat",
        subtitle = "Depth, knee tracking & torso angle breakdown",
        cameraHint = "Side or 45° view • Full body head-to-toe"
    ),
    CoreVideoExercise(
        code = "PUSH_UP",
        displayName = "Push-up",
        subtitle = "Elbow flexion, lockout & plank body alignment",
        cameraHint = "Side-on profile at floor height"
    ),
    CoreVideoExercise(
        code = "PULL_UP",
        displayName = "Pull-up",
        subtitle = "Chin-over-bar ROM, symmetry & rep control",
        cameraHint = "Front or 45° view showing overhead bar"
    )
)

@HiltViewModel
class ExerciseSelectionViewModel @Inject constructor(
    private val getExercisesUseCase: GetExercisesUseCase,
    private val analysisRepository: AnalysisRepository,
    private val getSkillCatalogUseCase: GetSkillCatalogUseCase? = null
) : ViewModel() {

    constructor(
        getExercisesUseCase: GetExercisesUseCase,
        analysisRepository: AnalysisRepository
    ) : this(getExercisesUseCase, analysisRepository, null)

    private val _uiState = MutableStateFlow(ExerciseSelectionUiState())
    val uiState: StateFlow<ExerciseSelectionUiState> = _uiState.asStateFlow()

    init {
        loadExercises()
    }

    fun loadExercises() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isLoadingQuota = true,
                    isLoadingHistory = true,
                    error = null,
                    quotaError = null,
                    historyError = null
                )
            }
            coroutineScope {
                val exercisesDeferred = async { getExercisesUseCase() }
                val skillCatalogDeferred = async { getSkillCatalogUseCase?.invoke() }
                val quotaDeferred = async { analysisRepository.getVideoAnalysisQuota() }
                val historyDeferred = async { analysisRepository.getVideoAnalysisHistory() }

                val exercisesResult = exercisesDeferred.await()
                val skillCatalogResult = skillCatalogDeferred.await()
                val quotaResult = quotaDeferred.await()
                val historyResult = historyDeferred.await()

                val quota = quotaResult.getOrNull()
                val quotaErr = quotaResult.exceptionOrNull()?.let { NetworkErrorParser.toUserMessage(it) }
                val history = historyResult.getOrNull()?.sortedByDescending { it.createdAt } ?: _uiState.value.videoHistory
                val historyErr = historyResult.exceptionOrNull()?.let { NetworkErrorParser.toUserMessage(it) }
                val catalog = skillCatalogResult?.getOrNull()

                exercisesResult
                    .onSuccess { exerciseList ->
                        val coreExercises = mapCoreVideoExercises(exerciseList)
                        val groups = buildParentExerciseGroups(exerciseList)

                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoadingQuota = false,
                                isLoadingHistory = false,
                                exercises = exerciseList,
                                coreVideoExercises = coreExercises,
                                parentExercises = groups,
                                skillCatalog = catalog ?: it.skillCatalog,
                                quota = quota ?: it.quota,
                                quotaError = quotaErr,
                                videoHistory = history,
                                historyError = historyErr,
                                error = null
                            )
                        }
                    }
                    .onFailure { throwable ->
                        if (catalog != null) {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isLoadingQuota = false,
                                    isLoadingHistory = false,
                                    skillCatalog = catalog,
                                    quota = quota ?: it.quota,
                                    quotaError = quotaErr,
                                    videoHistory = history,
                                    historyError = historyErr,
                                    error = null
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isLoadingQuota = false,
                                    isLoadingHistory = false,
                                    quota = quota ?: it.quota,
                                    quotaError = quotaErr,
                                    videoHistory = history,
                                    historyError = historyErr,
                                    error = NetworkErrorParser.toUserMessage(throwable)
                                )
                            }
                        }
                    }
            }
        }
    }

    fun selectTrainingType(trainingType: ExerciseTrainingType) {
        if (trainingType == ExerciseTrainingType.BOTH) return
        _uiState.update {
            it.copy(
                selectedTrainingType = trainingType,
                selectedSkillCategoryKey = null,
                collapsedCategoryKeys = emptySet()
            )
        }
    }

    fun selectSkillCategory(categoryKey: String?) {
        _uiState.update { state ->
            val nextKey = if (state.selectedSkillCategoryKey.equals(categoryKey, ignoreCase = true)) {
                null
            } else {
                categoryKey
            }
            state.copy(selectedSkillCategoryKey = nextKey)
        }
    }

    fun updateSkillSearchQuery(query: String) {
        _uiState.update { it.copy(skillSearchQuery = query) }
    }

    fun selectSkillDifficulty(difficulty: DifficultyLevel?) {
        _uiState.update { state ->
            val next = if (state.selectedSkillDifficulty == difficulty) null else difficulty
            state.copy(selectedSkillDifficulty = next)
        }
    }

    fun toggleVideoSupportedOnly() {
        _uiState.update { it.copy(onlyVideoSupportedSkills = !it.onlyVideoSupportedSkills) }
    }

    fun toggleCategoryCollapsed(categoryKey: String) {
        val normKey = categoryKey.uppercase()
        _uiState.update { state ->
            val updated = state.collapsedCategoryKeys.toMutableSet()
            if (!updated.add(normKey)) {
                updated.remove(normKey)
            }
            state.copy(collapsedCategoryKeys = updated)
        }
    }

    fun toggleSkillPreviewExpanded(skillCode: String) {
        _uiState.update { state ->
            val updated = state.expandedSkillPreviewCodes.toMutableSet()
            if (!updated.add(skillCode)) {
                updated.remove(skillCode)
            }
            state.copy(expandedSkillPreviewCodes = updated)
        }
    }

    fun refreshQuotaAndHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingQuota = true, isLoadingHistory = true) }
            coroutineScope {
                val quotaDeferred = async { analysisRepository.getVideoAnalysisQuota() }
                val historyDeferred = async { analysisRepository.getVideoAnalysisHistory() }

                val quotaResult = quotaDeferred.await()
                val historyResult = historyDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isLoadingQuota = false,
                        isLoadingHistory = false,
                        quota = quotaResult.getOrNull() ?: state.quota,
                        quotaError = quotaResult.exceptionOrNull()?.let { NetworkErrorParser.toUserMessage(it) },
                        videoHistory = historyResult.getOrNull()?.sortedByDescending { it.createdAt } ?: state.videoHistory,
                        historyError = historyResult.exceptionOrNull()?.let { NetworkErrorParser.toUserMessage(it) }
                    )
                }
            }
        }
    }

    fun selectTab(tab: AnalysisSelectionTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openUpgradeDialog(reason: UpgradeDialogReason = UpgradeDialogReason.QUOTA_BANNER) {
        _uiState.update {
            it.copy(
                showUpgradeDialog = true,
                upgradeDialogReason = reason,
                membershipError = null
            )
        }
    }

    fun dismissUpgradeDialog() {
        _uiState.update {
            it.copy(
                showUpgradeDialog = false,
                membershipError = null
            )
        }
    }

    fun updateMembershipTier(tier: String) {
        val normalizedTier = tier.trim().uppercase()
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingMembership = true, membershipError = null) }
            analysisRepository.updateMembershipTier(normalizedTier)
                .onSuccess { updatedQuota ->
                    _uiState.update {
                        it.copy(
                            isUpdatingMembership = false,
                            quota = updatedQuota,
                            quotaError = null,
                            showUpgradeDialog = false,
                            membershipError = null
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isUpdatingMembership = false,
                            membershipError = NetworkErrorParser.toUserMessage(throwable)
                        )
                    }
                }
        }
    }

    private fun mapCoreVideoExercises(exercises: List<Exercise>): List<CoreVideoExercise> {
        return defaultCoreVideoExercises().map { core ->
            val matched = findCatalogMatch(exercises, core.code)
            if (matched != null) {
                val resolvedProfile = matched.muscleProfile.takeUnless { it.isEmpty }
                    ?: CanonicalMuscleId.resolveFromLegacyText(
                        targetMuscles = matched.targetMuscles,
                        secondaryMuscles = matched.secondaryMusclesText.ifBlank { null },
                        exerciseCode = core.code,
                        category = matched.category
                    )
                core.copy(
                    exerciseId = matched.id,
                    displayName = matched.name.takeIf { it.isNotBlank() } ?: core.displayName,
                    exercise = matched,
                    muscleProfile = resolvedProfile
                )
            } else {
                core
            }
        }
    }

    private fun findCatalogMatch(exercises: List<Exercise>, coreCode: String): Exercise? {
        val targetNorm = normalizeToken(coreCode)
        return exercises.firstOrNull { normalizeToken(it.code) == targetNorm }
            ?: exercises.firstOrNull { normalizeToken(it.name) == targetNorm }
            ?: when (coreCode) {
                "SQUAT" -> exercises.firstOrNull {
                    it.trainingType != ExerciseTrainingType.GYM &&
                        (it.code.contains("SQUAT", ignoreCase = true) || it.name.contains("Squat", ignoreCase = true))
                }
                "PUSH_UP" -> exercises.firstOrNull {
                    it.trainingType != ExerciseTrainingType.GYM &&
                        (normalizeToken(it.code).contains("PUSHUP") || normalizeToken(it.name).contains("PUSHUP"))
                }
                "PULL_UP" -> exercises.firstOrNull {
                    it.trainingType != ExerciseTrainingType.GYM &&
                        (normalizeToken(it.code).contains("PULLUP") || normalizeToken(it.name).contains("PULLUP"))
                }
                else -> null
            }
    }

    private fun isCoreVideoExercise(exercise: Exercise): Boolean {
        val normCode = normalizeToken(exercise.code)
        val normName = normalizeToken(exercise.name)
        return normCode == "SQUAT" || normName == "SQUAT" ||
            normCode == "PUSHUP" || normName == "PUSHUP" ||
            normCode == "PULLUP" || normName == "PULLUP"
    }

    private fun normalizeToken(raw: String): String {
        return raw.uppercase().replace("_", "").replace("-", "").replace(" ", "").trim()
    }

    private fun buildParentExerciseGroups(exercises: List<Exercise>): List<ParentExerciseGroup> {
        val grouped = linkedMapOf<String, Pair<ParentExerciseGroup, MutableList<Exercise>>>()
        exercises
            .filterNot { isCoreVideoExercise(it) }
            .forEach { exercise ->
                val template = extractParentExercise(exercise)
                val entry = grouped.getOrPut(template.code) { template to mutableListOf() }
                entry.second.add(exercise)
            }

        return grouped.values.map { (template, members) ->
            val memberProfiles = members.map { it.muscleProfile }.filterNot { it.isEmpty }
            val aggregatedProfile = if (memberProfiles.isNotEmpty()) {
                ExerciseMuscleProfile.normalize(
                    primary = memberProfiles.flatMap { it.primaryMuscles },
                    secondary = memberProfiles.flatMap { it.secondaryMuscles }
                )
            } else {
                CanonicalMuscleId.resolveFromLegacyText(
                    targetMuscles = null,
                    secondaryMuscles = null,
                    exerciseCode = template.code
                )
            }
            val legacyTargets = members
                .mapNotNull { it.targetMuscles.takeIf(String::isNotBlank) }
                .distinct()
                .joinToString(", ")

            template.copy(
                count = maxOf(template.count, members.size),
                muscleProfile = aggregatedProfile,
                legacyTargetText = legacyTargets
            )
        }
    }

    private fun extractParentExercise(exercise: Exercise): ParentExerciseGroup {
        val name = exercise.name
        val code = exercise.code
        val type = if (exercise.trainingType == ExerciseTrainingType.GYM) {
            ExerciseTrainingType.GYM
        } else {
            ExerciseTrainingType.CALISTHENICS
        }
        if (type == ExerciseTrainingType.CALISTHENICS) {
            return when {
                code.contains("PLANCHE", ignoreCase = true) || name.contains("Planche", ignoreCase = true) ->
                    ParentExerciseGroup("Planche", "PLANCHE", 4, trainingType = type, categoryKey = "PUSH")
                code.contains("BACK_LEVER", ignoreCase = true) || name.contains("Back Lever", ignoreCase = true) ->
                    ParentExerciseGroup("Back Lever", "BACK_LEVER", 1, trainingType = type, categoryKey = "PULL")
                code.contains("LEVER", ignoreCase = true) || name.contains("Lever", ignoreCase = true) ->
                    ParentExerciseGroup("Front Lever", "FRONT_LEVER", 1, trainingType = type, categoryKey = "PULL")
                code.contains("HSPU", ignoreCase = true) || code.contains("PIKE_PUSH", ignoreCase = true) ||
                    name.contains("Handstand Push", ignoreCase = true) || name.contains("Pike Push", ignoreCase = true) ->
                    ParentExerciseGroup("Handstand Push Up (HSPU)", "HSPU", 1, trainingType = type, categoryKey = "PUSH")
                code.contains("HANDSTAND", ignoreCase = true) || name.contains("Handstand", ignoreCase = true) ->
                    ParentExerciseGroup("Handstand", "HANDSTAND", 1, trainingType = type, categoryKey = "SKILLS")
                code.contains("DIP", ignoreCase = true) || name.contains("Dip", ignoreCase = true) ->
                    ParentExerciseGroup("Dips", "DIPS", 1, trainingType = type, categoryKey = "PUSH")
                code.contains("MUSCLE_UP", ignoreCase = true) || name.contains("Muscle-Up", ignoreCase = true) ->
                    ParentExerciseGroup("Muscle-Up", "MUSCLE_UP", 1, trainingType = type, categoryKey = "PULL")
                else -> ParentExerciseGroup(
                    name = name,
                    code = code,
                    count = 1,
                    trainingType = type,
                    categoryKey = mapCategoryToCatalogKey(exercise.category, type)
                )
            }
        }
        return ParentExerciseGroup(
            name = name,
            code = code,
            count = 1,
            trainingType = ExerciseTrainingType.GYM,
            categoryKey = mapCategoryToCatalogKey(exercise.category, ExerciseTrainingType.GYM)
        )
    }
}

private fun mapCategoryToCatalogKey(category: ExerciseCategory, type: ExerciseTrainingType): String {
    return when (category) {
        ExerciseCategory.PUSH, ExerciseCategory.CHEST -> "PUSH"
        ExerciseCategory.PULL, ExerciseCategory.BACK -> "PULL"
        ExerciseCategory.LEGS, ExerciseCategory.GLUTES -> "LEGS"
        ExerciseCategory.CORE -> "CORE"
        ExerciseCategory.FLEXIBILITY, ExerciseCategory.MOBILITY -> "MOBILITY"
        ExerciseCategory.SHOULDERS, ExerciseCategory.BICEPS, ExerciseCategory.TRICEPS,
        ExerciseCategory.SHOULDERS_AND_ARMS -> if (type == ExerciseTrainingType.GYM) "SHOULDERS_AND_ARMS" else "PUSH"
        ExerciseCategory.SKILL, ExerciseCategory.ISOMETRIC,
        ExerciseCategory.FULL_BODY, ExerciseCategory.CARDIO, ExerciseCategory.UNKNOWN ->
            if (type == ExerciseTrainingType.GYM) "PUSH" else "SKILLS"
    }
}

private fun fallbackCategoriesForType(
    type: ExerciseTrainingType,
    skills: List<SkillSummary>
): List<SkillCategory> {
    val specs = if (type == ExerciseTrainingType.CALISTHENICS) {
        listOf(
            Triple("PUSH", "Push", "Bodyweight horizontal, vertical, and straight-arm pressing progressions."),
            Triple("PULL", "Pull", "Bodyweight vertical, horizontal, unilateral, and straight-arm pulling progressions."),
            Triple("LEGS", "Legs", "Unilateral lower-body strength, balance, and posterior-chain bodyweight progressions."),
            Triple("CORE", "Core", "Compression, anti-extension, and straight-arm core strength progressions."),
            Triple("SKILLS", "Skills", "Signature bodyweight mastery holds and dynamic bar/ring skill transitions."),
            Triple("MOBILITY", "Mobility", "Joint preparation, overhead mobility, and full-split flexibility progressions.")
        )
    } else {
        listOf(
            Triple("PUSH", "Push", "Barbell, dumbbell, and machine chest and overhead pressing progressions."),
            Triple("PULL", "Pull", "Free-weight rows, cable pulldowns, and weighted vertical pulling progressions."),
            Triple("LEGS", "Legs", "Barbell squats, hip hinges, leg machines, and targeted lower-body hypertrophy."),
            Triple("CORE", "Core", "Loaded trunk flexion, anti-rotation, and core bracing movements."),
            Triple("SHOULDERS_AND_ARMS", "Shoulders & Arms", "Targeted deltoid, biceps, triceps, and rotator cuff isolation progressions."),
            Triple("MOBILITY", "Mobility", "Loaded mobility and joint prep supporting squat, hinge, and overhead positions.")
        )
    }
    return specs.mapIndexed { idx, (key, title, desc) ->
        val matching = skills.filter { it.categoryKeys.contains(key) || it.categoryKey == key }
        SkillCategory(
            id = (idx + 1).toLong(),
            code = "${type.name}_$key",
            trainingType = type,
            categoryKey = key,
            displayName = title,
            description = desc,
            displayOrder = idx + 1,
            skillCount = matching.size,
            exerciseCount = matching.sumOf { it.relatedExerciseCount }
        )
    }
}

private fun synthesizeFallbackSkills(
    type: ExerciseTrainingType,
    exercises: List<Exercise>,
    groups: List<ParentExerciseGroup>
): List<SkillSummary> {
    return groups
        .filter { it.trainingType == type }
        .mapIndexed { idx, group ->
            val catKeys = if (type == ExerciseTrainingType.CALISTHENICS && group.code == "MUSCLE_UP") {
                listOf("PULL", "SKILLS")
            } else {
                listOf(group.categoryKey)
            }
            val matches = exercises.filter { it.code.contains(group.code, ignoreCase = true) }
            SkillSummary(
                id = (idx + 1).toLong(),
                code = group.code,
                name = group.name,
                trainingType = type,
                categoryKey = group.categoryKey,
                categoryDisplayName = group.categoryKey.lowercase().replaceFirstChar { it.uppercase() },
                categoryKeys = catKeys,
                subcategory = if (type == ExerciseTrainingType.CALISTHENICS) "Calisthenics Progression" else "Weight Training Progression",
                description = group.legacyTargetText,
                displayOrder = idx + 1,
                progressionLevelCount = maxOf(1, matches.map { it.difficulty }.distinct().size),
                relatedExerciseCount = group.count,
                videoAnalysisSupported = type == ExerciseTrainingType.CALISTHENICS,
                liveAnalysisExerciseCode = if (type == ExerciseTrainingType.CALISTHENICS) group.code else null,
                availableDifficulties = matches.map { it.difficulty }.distinct(),
                progressionLevels = emptyList()
            )
        }
}

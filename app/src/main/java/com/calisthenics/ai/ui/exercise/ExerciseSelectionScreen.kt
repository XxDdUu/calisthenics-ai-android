package com.calisthenics.ai.ui.exercise

import com.calisthenics.ai.R
import com.calisthenics.ai.domain.model.AnalysisResult
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.QuotaEntitlement
import com.calisthenics.ai.domain.model.SkillCategory
import com.calisthenics.ai.domain.model.SkillProgressionLevelSummary
import com.calisthenics.ai.domain.model.SkillSummary
import com.calisthenics.ai.domain.model.TrainingTypeSummary
import com.calisthenics.ai.ui.components.ErrorView
import com.calisthenics.ai.ui.components.LoadingView
import com.calisthenics.ai.ui.components.anatomy.ExerciseMuscleTargetSection
import com.calisthenics.ai.ui.components.anatomy.rememberMuscleAnatomyPalette
import com.calisthenics.ai.ui.navigation.FloatingBottomBarDefaults
import com.calisthenics.ai.ui.navigation.SidebarMenuIconButton
import com.calisthenics.ai.ui.theme.LocalAppColors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt

private data class ExerciseAnatomyPreview(
    val name: String,
    val subtitle: String? = null,
    val profile: ExerciseMuscleProfile,
    val legacyTargetText: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSelectionScreen(
    onSelectExercise: (String) -> Unit,
    onOpenLiveAnalysis: (String) -> Unit,
    onBackClick: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onSelectVideoExercise: (Long, String, String) -> Unit = { _, _, _ -> },
    onOpenAnalysisResult: (Long) -> Unit = {},
    viewModel: ExerciseSelectionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasResumedOnce by remember { mutableStateOf(false) }
    var inspectedAnatomy by remember { mutableStateOf<ExerciseAnatomyPreview?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasResumedOnce) {
                    viewModel.refreshQuotaAndHistory()
                } else {
                    hasResumedOnce = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.choose_exercise)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.live_analysis_history),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    SidebarMenuIconButton(tint = MaterialTheme.colorScheme.onBackground)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> {
                LoadingView(
                    message = stringResource(R.string.loc_loading_exercises),
                    modifier = Modifier.padding(padding)
                )
            }

            uiState.error != null -> {
                ErrorView(
                    message = uiState.error ?: "Failed to load exercises",
                    onRetry = { viewModel.loadExercises() },
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                val showExercises = uiState.selectedTab == AnalysisSelectionTab.ALL ||
                    uiState.selectedTab == AnalysisSelectionTab.EXERCISES
                val showHistory = uiState.selectedTab == AnalysisSelectionTab.ALL ||
                    uiState.selectedTab == AnalysisSelectionTab.HISTORY

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    contentPadding = PaddingValues(bottom = FloatingBottomBarDefaults.ContentBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Membership & Daily Quota Banner
                    item {
                        MembershipQuotaBanner(
                            quota = uiState.quota,
                            isLoading = uiState.isLoadingQuota,
                            onUpgradeOrSwitchClick = {
                                viewModel.openUpgradeDialog(UpgradeDialogReason.QUOTA_BANNER)
                            }
                        )
                    }

                    // 2. Section / Tab Filter
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalysisTabChip(
                                label = "All",
                                selected = uiState.selectedTab == AnalysisSelectionTab.ALL,
                                onClick = { viewModel.selectTab(AnalysisSelectionTab.ALL) }
                            )
                            AnalysisTabChip(
                                label = "Exercises",
                                selected = uiState.selectedTab == AnalysisSelectionTab.EXERCISES,
                                onClick = { viewModel.selectTab(AnalysisSelectionTab.EXERCISES) }
                            )
                            AnalysisTabChip(
                                label = "History (${uiState.videoHistory.size})",
                                selected = uiState.selectedTab == AnalysisSelectionTab.HISTORY,
                                onClick = { viewModel.selectTab(AnalysisSelectionTab.HISTORY) }
                            )
                        }
                    }

                    if (showExercises) {
                        // 3. Live Analysis Card (with PRO lock when FREE)
                        item {
                            LiveAnalysisEntryCard(
                                liveAnalysisUnlocked = uiState.quota?.liveAnalysisUnlocked == true,
                                onClick = {
                                    if (uiState.quota?.liveAnalysisUnlocked == true) {
                                        onOpenLiveAnalysis("SQUAT")
                                    } else {
                                        viewModel.openUpgradeDialog(UpgradeDialogReason.LIVE_ANALYSIS_LOCKED)
                                    }
                                }
                            )
                        }

                        // 4. AI Video Analysis Core Exercises (SQUAT, PUSH_UP, PULL_UP)
                        item {
                            SectionTitleBlock(
                                title = "AI Video Analysis Exercises",
                                subtitle = "Upload a video for automated rep detection, biomechanical metrics & skeleton replay"
                            )
                        }

                        items(uiState.coreVideoExercises, key = { it.code }) { coreExercise ->
                            CoreVideoExerciseCard(
                                exercise = coreExercise,
                                onClick = {
                                    onSelectVideoExercise(
                                        coreExercise.exerciseId,
                                        coreExercise.displayName,
                                        coreExercise.code
                                    )
                                },
                                onInspectMuscles = {
                                    inspectedAnatomy = ExerciseAnatomyPreview(
                                        name = coreExercise.displayName,
                                        subtitle = coreExercise.subtitle,
                                        profile = coreExercise.muscleProfile,
                                        legacyTargetText = coreExercise.exercise?.targetMuscles.orEmpty()
                                    )
                                }
                            )
                        }

                        // 5. Skill Progressions & Catalog (Calisthenics & Gym)
                        item(key = "skill_catalog_controls") {
                            Spacer(modifier = Modifier.height(6.dp))
                            SectionTitleBlock(
                                title = "Skill Progression & Catalog",
                                subtitle = "Structured Calisthenics & Gym classification by category and level"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SkillCatalogControlPanel(
                                trainingTypeSummaries = uiState.trainingTypeSummaries,
                                selectedTrainingType = uiState.selectedTrainingType,
                                categories = uiState.activeCategories,
                                selectedCategoryKey = uiState.selectedSkillCategoryKey,
                                searchQuery = uiState.skillSearchQuery,
                                selectedDifficulty = uiState.selectedSkillDifficulty,
                                onlyVideoSupported = uiState.onlyVideoSupportedSkills,
                                totalMatchedSkills = uiState.totalFilteredSkillsCount,
                                onSelectTrainingType = viewModel::selectTrainingType,
                                onSelectCategory = viewModel::selectSkillCategory,
                                onSearchQueryChange = viewModel::updateSkillSearchQuery,
                                onSelectDifficulty = viewModel::selectSkillDifficulty,
                                onToggleVideoSupported = viewModel::toggleVideoSupportedOnly
                            )
                        }

                        val skillSections = uiState.categorizedSkillSections
                        if (skillSections.isEmpty()) {
                            item(key = "skill_catalog_empty") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "No matching skills in ${uiState.selectedTrainingType.displayName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Try clearing your search or switching category or difficulty filters.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = skillSections,
                                key = { "skill_cat_${it.category.trainingType.name}_${it.category.categoryKey}" }
                            ) { section ->
                                CollapsibleSkillCategoryCard(
                                    section = section,
                                    expandedSkillPreviewCodes = uiState.expandedSkillPreviewCodes,
                                    resolveMuscleProfile = { skill -> uiState.resolveSkillMuscleProfile(skill) },
                                    onToggleCategoryCollapse = {
                                        viewModel.toggleCategoryCollapsed(section.category.categoryKey)
                                    },
                                    onToggleSkillPreview = viewModel::toggleSkillPreviewExpanded,
                                    onOpenSkillProgressions = { skill -> onSelectExercise(skill.code) },
                                    onInspectSkillMuscles = { skill, profile ->
                                        inspectedAnatomy = ExerciseAnatomyPreview(
                                            name = skill.name,
                                            subtitle = "${skill.trainingType.shortLabel} • ${skill.categoryDisplayName} • ${skill.subcategory}",
                                            profile = profile,
                                            legacyTargetText = skill.description
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (showHistory) {
                        // 6. Video Analysis History Section
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionTitleBlock(
                                    title = "Video Analysis History",
                                    subtitle = "Recent uploaded videos & AI form reports",
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.refreshQuotaAndHistory() }) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh history",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (uiState.videoHistory.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Movie,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (uiState.historyError != null) {
                                                "Could not load video history (${uiState.historyError}). Tap refresh to retry."
                                            } else {
                                                "No uploaded video analyses yet. Choose Squat, Push-up, or Pull-up above to start."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(uiState.videoHistory, key = { "history_${it.id}" }) { item ->
                                VideoHistoryItemCard(
                                    item = item,
                                    onClick = { onOpenAnalysisResult(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showUpgradeDialog) {
        MembershipUpgradeDialog(
            quota = uiState.quota,
            reason = uiState.upgradeDialogReason,
            isUpdating = uiState.isUpdatingMembership,
            errorMessage = uiState.membershipError,
            onSwitchTier = { targetTier -> viewModel.updateMembershipTier(targetTier) },
            onDismiss = { viewModel.dismissUpgradeDialog() }
        )
    }

    inspectedAnatomy?.let { preview ->
        ExerciseMuscleAnatomyBottomSheet(
            exerciseName = preview.name,
            subtitle = preview.subtitle,
            profile = preview.profile,
            legacyTargetText = preview.legacyTargetText,
            onDismiss = { inspectedAnatomy = null }
        )
    }
}

@Composable
private fun AnalysisTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            selectedLabelColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun MembershipQuotaBanner(
    quota: QuotaEntitlement?,
    isLoading: Boolean,
    onUpgradeOrSwitchClick: () -> Unit
) {
    val appColors = LocalAppColors.current
    val isAdmin = quota?.isAdmin == true
    val isPro = quota?.isPro == true
    val tierLabel = quota?.membershipTier ?: "FREE"
    val remaining = quota?.remainingToday ?: 1
    val dailyLimit = quota?.dailyLimit ?: 1
    val accentColor = when {
        isAdmin -> appColors.accent
        isPro -> appColors.accent
        else -> appColors.warning
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isAdmin) "ADMIN ACCESS" else "$tierLabel TIER",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isAdmin || quota?.isUnlimited == true) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = appColors.accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Unlimited Access",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = appColors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (isPro) {
                    OutlinedButton(
                        onClick = onUpgradeOrSwitchClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Switch Tier",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = onUpgradeOrSwitchClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Upgrade to PRO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isAdmin || quota?.isUnlimited == true) {
                Text(
                    text = "Unlimited uploads today (${quota?.usedToday ?: 0} used)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = appColors.accent
                )
                Text(
                    text = "No daily quota limit • Resets 00:00 ICT (${quota?.timezone ?: "Asia/Ho_Chi_Minh"})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (quota != null) {
                Text(
                    text = "$remaining/$dailyLimit uploads left today",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (quota.isExhausted) appColors.error else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Resets 00:00 ICT (${quota.timezone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = if (isLoading) "Checking daily upload quota..." else "Daily quota: 1 upload/day on FREE tier",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Resets 00:00 ICT",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LiveAnalysisEntryCard(
    liveAnalysisUnlocked: Boolean,
    onClick: () -> Unit
) {
    val appColors = LocalAppColors.current
    val containerColor = if (liveAnalysisUnlocked) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (!liveAnalysisUnlocked) {
            BorderStroke(1.dp, appColors.warning.copy(alpha = 0.45f))
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (liveAnalysisUnlocked) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                appColors.warning.copy(alpha = 0.16f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (liveAnalysisUnlocked) Icons.Default.Videocam else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (liveAnalysisUnlocked) MaterialTheme.colorScheme.primary else appColors.warning
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.loc_live_analysis_upper),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!liveAnalysisUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = appColors.warning.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "PRO Feature",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.warning,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (liveAnalysisUnlocked) {
                            stringResource(R.string.loc_open_camera_hint)
                        } else {
                            "Upgrade to PRO to unlock real-time camera form coaching"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = if (liveAnalysisUnlocked) {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                } else {
                    Icons.Default.Lock
                },
                contentDescription = null,
                tint = if (liveAnalysisUnlocked) MaterialTheme.colorScheme.primary else appColors.warning
            )
        }
    }
}

@Composable
private fun SectionTitleBlock(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CoreVideoExerciseCard(
    exercise: CoreVideoExercise,
    onClick: () -> Unit,
    onInspectMuscles: () -> Unit = {}
) {
    val appColors = LocalAppColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(appColors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = exercise.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = exercise.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = exercise.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = exercise.cameraHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = appColors.accent
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.common_select),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            val legacyText = exercise.exercise?.targetMuscles.orEmpty()
            if (!exercise.muscleProfile.isEmpty || legacyText.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    CompactMuscleProfileChips(
                        profile = exercise.muscleProfile,
                        legacyTargetText = legacyText,
                        maxSecondaryShown = 3,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    MuscleAnatomyActionChip(
                        label = "Muscles",
                        onClick = onInspectMuscles
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoHistoryItemCard(
    item: AnalysisResult,
    onClick: () -> Unit
) {
    val appColors = LocalAppColors.current
    val statusUpper = item.status.uppercase()
    val statusColor = when (statusUpper) {
        "COMPLETED" -> appColors.success
        "PROCESSING", "PENDING" -> appColors.warning
        else -> appColors.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.exerciseName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = statusUpper,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                val dateText = item.createdAt.substringBefore("T").ifBlank { "Recent upload" }
                val repsText = if (item.repCount > 0) {
                    " • ${item.validReps}/${item.repCount} valid reps"
                } else {
                    ""
                }
                Text(
                    text = "$dateText$repsText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.overallScore?.let { score ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${score.roundToInt()}/100",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open report",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MembershipUpgradeDialog(
    quota: QuotaEntitlement?,
    reason: UpgradeDialogReason,
    isUpdating: Boolean,
    errorMessage: String?,
    onSwitchTier: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isCurrentlyPro = quota?.isPro == true
    val targetTier = if (isCurrentlyPro) "FREE" else "PRO"
    val title = when {
        reason == UpgradeDialogReason.LIVE_ANALYSIS_LOCKED && !isCurrentlyPro -> "PRO Membership Required"
        isCurrentlyPro -> "Manage Membership Tier"
        else -> "Upgrade to PRO"
    }
    val body = when {
        reason == UpgradeDialogReason.LIVE_ANALYSIS_LOCKED && !isCurrentlyPro ->
            "Live Camera Analysis is a PRO feature. Upgrade to PRO to unlock real-time form coaching and 10 daily video analyses."
        isCurrentlyPro ->
            "You currently have PRO active (${quota?.remainingToday ?: 10}/${quota?.dailyLimit ?: 10} daily uploads, Live Analysis unlocked). You can switch back to FREE tier at any time."
        else ->
            "PRO unlocks 10 video analyses per day (vs 1/day on FREE) plus real-time Live Camera Analysis."
    }

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSwitchTier(targetTier) },
                enabled = !isUpdating
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isCurrentlyPro) "Switch to FREE" else "Upgrade to PRO")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUpdating
            ) {
                Text(if (isCurrentlyPro) "Keep PRO" else "Not Now")
            }
        }
    )
}

@Composable
fun ExerciseCard(
    group: ParentExerciseGroup,
    onClick: () -> Unit,
    onInspectMuscles: (() -> Unit)? = null
) {
    var showLocalAnatomy by rememberSaveable(group.code) { mutableStateOf(false) }
    val inspectAction = onInspectMuscles ?: { showLocalAnatomy = true }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (group.count > 1) {
                            Text(
                                text = "${group.count} progressions",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.common_select),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!group.muscleProfile.isEmpty || group.legacyTargetText.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    CompactMuscleProfileChips(
                        profile = group.muscleProfile,
                        legacyTargetText = group.legacyTargetText,
                        maxSecondaryShown = 3,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    MuscleAnatomyActionChip(
                        label = "Muscles",
                        onClick = inspectAction
                    )
                }
            }
        }
    }

    if (showLocalAnatomy) {
        ExerciseMuscleAnatomyBottomSheet(
            exerciseName = group.name,
            subtitle = if (group.count > 1) "${group.count} skill progressions" else null,
            profile = group.muscleProfile,
            legacyTargetText = group.legacyTargetText,
            onDismiss = { showLocalAnatomy = false }
        )
    }
}

/**
 * Renders concise, theme-aware Primary and Secondary muscle role chips matching
 * the anatomical body-map color palette, with a fallback for unmapped legacy text.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompactMuscleProfileChips(
    profile: ExerciseMuscleProfile,
    legacyTargetText: String = "",
    maxSecondaryShown: Int = 3,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val palette = rememberMuscleAnatomyPalette()

    if (profile.isEmpty) {
        if (legacyTargetText.isNotBlank()) {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(8.dp),
                color = appColors.surfaceVariant,
                border = BorderStroke(1.dp, appColors.subtleBorder)
            ) {
                Text(
                    text = legacyTargetText,
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (profile.primaryMuscles.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MuscleRoleTagChip(
                    label = "Primary",
                    color = palette.primaryMuscleFill
                )
                profile.primaryMuscles.forEach { muscle ->
                    MuscleNamePill(
                        name = muscle.displayName,
                        dotColor = palette.primaryMuscleFill,
                        isPrimary = true
                    )
                }
            }
        }

        if (profile.secondaryMuscles.isNotEmpty()) {
            val shown = profile.secondaryMuscles.take(maxSecondaryShown)
            val remaining = profile.secondaryMuscles.size - shown.size
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MuscleRoleTagChip(
                    label = "Secondary",
                    color = palette.secondaryMuscleFill
                )
                shown.forEach { muscle ->
                    MuscleNamePill(
                        name = muscle.displayName,
                        dotColor = palette.secondaryMuscleFill,
                        isPrimary = false
                    )
                }
                if (remaining > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = appColors.surfaceVariant,
                        border = BorderStroke(1.dp, appColors.subtleBorder)
                    ) {
                        Text(
                            text = "+$remaining",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = appColors.secondaryText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MuscleRoleTagChip(
    label: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MuscleNamePill(
    name: String,
    dotColor: Color,
    isPrimary: Boolean
) {
    val appColors = LocalAppColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isPrimary) dotColor.copy(alpha = 0.10f) else appColors.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = dotColor.copy(alpha = if (isPrimary) 0.45f else 0.28f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                color = appColors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact pill button for opening an interactive anatomical target preview for an exercise.
 */
@Composable
fun MuscleAnatomyActionChip(
    label: String = "Muscles",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = appColors.accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, appColors.accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccessibilityNew,
                contentDescription = label,
                tint = appColors.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = appColors.accent
            )
        }
    }
}

/**
 * Reusable interactive bottom sheet displaying Front/Back/Both target muscle visualization
 * and clickable primary/secondary muscle chips for an exercise or skill progression.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseMuscleAnatomyBottomSheet(
    exerciseName: String,
    profile: ExerciseMuscleProfile,
    legacyTargetText: String = "",
    subtitle: String? = null,
    onDismiss: () -> Unit
) {
    val appColors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = appColors.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.secondaryText
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close anatomy preview",
                        tint = appColors.secondaryText
                    )
                }
            }

            ExerciseMuscleTargetSection(
                profile = profile,
                legacyTargetText = legacyTargetText,
                title = "Target Anatomy",
                initiallyExpanded = true,
                compact = false
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SkillCatalogControlPanel(
    trainingTypeSummaries: List<TrainingTypeSummary>,
    selectedTrainingType: ExerciseTrainingType,
    categories: List<SkillCategory>,
    selectedCategoryKey: String?,
    searchQuery: String,
    selectedDifficulty: DifficultyLevel?,
    onlyVideoSupported: Boolean,
    totalMatchedSkills: Int,
    onSelectTrainingType: (ExerciseTrainingType) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectDifficulty: (DifficultyLevel?) -> Unit,
    onToggleVideoSupported: () -> Unit
) {
    val appColors = LocalAppColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Primary Calisthenics / Gym Segmented Selector
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(ExerciseTrainingType.CALISTHENICS, ExerciseTrainingType.GYM).forEach { type ->
                    val summary = trainingTypeSummaries.firstOrNull { it.trainingType == type }
                    val isSelected = selectedTrainingType == type
                    val activeAccent = if (type == ExerciseTrainingType.GYM) appColors.warning else MaterialTheme.colorScheme.primary
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) activeAccent.copy(alpha = 0.16f) else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, activeAccent.copy(alpha = 0.55f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTrainingType(type) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (type == ExerciseTrainingType.CALISTHENICS) {
                                        Icons.Default.AccessibilityNew
                                    } else {
                                        Icons.Default.FitnessCenter
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = type.shortLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) activeAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            val countLabel = if (summary != null && summary.skillCount > 0) {
                                "${summary.categoryCount} categories • ${summary.skillCount} skills"
                            } else {
                                type.displayName
                            }
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = {
                Text("Search ${selectedTrainingType.shortLabel} skills, subcategories, or levels...")
            },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            }
        )

        // 3. Backend-Driven Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategoryKey == null,
                onClick = { onSelectCategory(null) },
                label = { Text("All ($totalMatchedSkills)") }
            )
            categories.forEach { cat ->
                val isSelected = selectedCategoryKey.equals(cat.categoryKey, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(cat.categoryKey) },
                    label = {
                        Text(
                            if (cat.skillCount > 0) "${cat.displayName} (${cat.skillCount})"
                            else cat.displayName
                        )
                    }
                )
            }
        }

        // 4. Difficulty & AI Video Capability Filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedTrainingType == ExerciseTrainingType.CALISTHENICS) {
                FilterChip(
                    selected = onlyVideoSupported,
                    onClick = onToggleVideoSupported,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("AI Video Ready") }
                )
            }
            listOf(
                DifficultyLevel.BEGINNER,
                DifficultyLevel.INTERMEDIATE,
                DifficultyLevel.ADVANCED,
                DifficultyLevel.ELITE
            ).forEach { diff ->
                FilterChip(
                    selected = selectedDifficulty == diff,
                    onClick = { onSelectDifficulty(diff) },
                    label = { Text(diff.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSkillCategoryCard(
    section: SkillCategorySection,
    expandedSkillPreviewCodes: Set<String>,
    resolveMuscleProfile: (SkillSummary) -> ExerciseMuscleProfile,
    onToggleCategoryCollapse: () -> Unit,
    onToggleSkillPreview: (String) -> Unit,
    onOpenSkillProgressions: (SkillSummary) -> Unit,
    onInspectSkillMuscles: (SkillSummary, ExerciseMuscleProfile) -> Unit
) {
    val category = section.category
    val isGym = category.trainingType == ExerciseTrainingType.GYM
    val accentColor = if (isGym) LocalAppColors.current.warning else MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Category Collapsible Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCategoryCollapse)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = category.trainingType.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${section.skills.size} skills",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (category.description.isNotBlank()) {
                        Text(
                            text = category.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (section.isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = if (section.isCollapsed) "Expand category" else "Collapse category",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = !section.isCollapsed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    section.skills.forEach { skill ->
                        val profile = remember(skill.code) { resolveMuscleProfile(skill) }
                        SkillCatalogItemCard(
                            skill = skill,
                            muscleProfile = profile,
                            isLevelsPreviewExpanded = expandedSkillPreviewCodes.contains(skill.code),
                            onToggleLevelsPreview = { onToggleSkillPreview(skill.code) },
                            onOpenSkill = { onOpenSkillProgressions(skill) },
                            onInspectMuscles = { onInspectSkillMuscles(skill, profile) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillCatalogItemCard(
    skill: SkillSummary,
    muscleProfile: ExerciseMuscleProfile,
    isLevelsPreviewExpanded: Boolean,
    onToggleLevelsPreview: () -> Unit,
    onOpenSkill: () -> Unit,
    onInspectMuscles: () -> Unit
) {
    val appColors = LocalAppColors.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenSkill)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = skill.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (skill.videoAnalysisSupported) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = appColors.success.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "AI Video",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.success,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (skill.subcategory.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = skill.subcategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (skill.categoryKeys.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = appColors.accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Categories: ${skill.categoryKeys.joinToString(" & ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = appColors.accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${skill.progressionLevelCount} levels • ${skill.relatedExerciseCount} exercises",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open skill progressions",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (skill.description.isNotBlank()) {
                Text(
                    text = skill.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!muscleProfile.isEmpty) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactMuscleProfileChips(
                        profile = muscleProfile,
                        legacyTargetText = skill.description,
                        maxSecondaryShown = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    MuscleAnatomyActionChip(
                        label = "Muscles",
                        onClick = onInspectMuscles
                    )
                }
            }

            if (skill.progressionLevels.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onToggleLevelsPreview,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (isLevelsPreviewExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isLevelsPreviewExpanded) {
                                "Hide Progression Hierarchy"
                            } else {
                                "Preview ${skill.progressionLevels.size} Progression Levels"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(
                        onClick = onOpenSkill,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Open Catalog",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AnimatedVisibility(visible = isLevelsPreviewExpanded) {
                    SkillProgressionHierarchyPreview(
                        levels = skill.progressionLevels,
                        onOpenSkill = onOpenSkill
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillProgressionHierarchyPreview(
    levels: List<SkillProgressionLevelSummary>,
    onOpenSkill: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        levels.forEach { level ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSkill)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "L${level.levelNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = level.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (level.targetCriteria.isNotBlank()) {
                            Text(
                                text = "Goal: ${level.targetCriteria}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = level.difficulty.name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

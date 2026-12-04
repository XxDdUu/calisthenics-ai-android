package com.calisthenics.ai.ui.exercisetree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.calisthenics.ai.R
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseTreeCategorySummary
import com.calisthenics.ai.domain.model.ExerciseTreeCategoryType
import com.calisthenics.ai.ui.navigation.SidebarMenuIconButton
import com.calisthenics.ai.ui.theme.*

@Composable
fun ExerciseTreesScreen(
    isAdmin: Boolean = false,
    onViewExercisePrs: (Long) -> Unit,
    onAskAiWithExerciseContext: (exerciseId: Long, prompt: String) -> Unit,
    viewModel: ExerciseTreesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.actionFeedback) {
        val msg = state.actionFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            val isCompactHeight = maxHeight < 600.dp
            val outerColumnModifier = if (isCompactHeight) {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxSize()
            }

            Column(modifier = outerColumnModifier) {
            // Header
            ExerciseTreesHeader(
                totalServerExercises = state.totalServerExercises,
                masteredCount = state.userProgress?.masteredCount,
                inProgressCount = state.userProgress?.inProgressCount,
                isAdmin = isAdmin,
                onRefreshClick = { viewModel.refresh() },
                onAdminAuditClick = { viewModel.openAdminAudit() }
            )

            // Training Type Segmented Selector (Calisthenics | Gym)
            TrainingTypeSegmentedSelector(
                selected = state.selectedTrainingType,
                calisthenicsCount = state.calisthenicsExerciseCount,
                gymCount = state.gymExerciseCount,
                onSelect = { viewModel.selectTrainingType(it) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Search Bar + Tree/List View Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.exercise_trees_search_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = SecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = SecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = PrimaryText),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent,
                        unfocusedBorderColor = SubtleBorder,
                        focusedContainerColor = CardBackground,
                        unfocusedContainerColor = CardBackground
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                )

                ViewModeToggle(
                    viewMode = state.viewMode,
                    onSelect = { viewModel.setViewMode(it) }
                )
            }

            if (state.searchQuery.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.searchAllCategories) {
                            "Searching all ${state.selectedTrainingType.displayName} categories (${state.nodes.size})"
                        } else {
                            "Searching in ${state.activeSubcategory?.displayName ?: state.selectedSubcategoryKey} (${state.nodes.size})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                    TextButton(
                        onClick = { viewModel.toggleSearchAllCategories(!state.searchAllCategories) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (state.searchAllCategories) "Current category only" else "Search all ${state.selectedTrainingType.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Category Navigation Strip (Calisthenics: 6 categories; Gym: 9 categories)
            if (state.activeCategories.isNotEmpty()) {
                CategoryNavigationRow(
                    categories = state.activeCategories,
                    selectedKey = if (state.searchAllCategories && state.searchQuery.isNotBlank()) "" else state.selectedSubcategoryKey,
                    onSelect = { viewModel.selectSubcategory(it) }
                )
            }

            // Difficulty Filter Navigation (All | Beginner | Intermediate | Advanced | Elite)
            DifficultyNavigationRow(
                selectedDifficulty = state.selectedDifficulty,
                activeCategory = state.activeSubcategory,
                onSelect = { viewModel.selectDifficulty(it) }
            )

            // Main Tree or List Content
            Box(
                modifier = if (isCompactHeight) {
                    Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }
            ) {
                when {
                    state.isLoading && state.nodes.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = Accent)
                                Text(
                                    text = "Loading progression tree...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }

                    state.error != null && state.nodes.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = Error,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = state.error ?: "Unable to load Exercise Trees",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PrimaryText
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.refresh() },
                                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                            ) {
                                Text("Retry", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    state.nodes.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountTree,
                                contentDescription = null,
                                tint = SecondaryText,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "No exercises match the active filters",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Try clearing the difficulty or search filter to inspect the full progression branch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                            if (state.selectedDifficulty != null || state.searchQuery.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(onClick = {
                                    viewModel.selectDifficulty(null)
                                    viewModel.updateSearchQuery("")
                                }) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }

                    state.viewMode == ExerciseTreeViewMode.TREE -> {
                        val treeTitle = buildString {
                            append(state.selectedTrainingType.displayName)
                            val subName = state.activeSubcategory?.displayName
                            if (!subName.isNullOrBlank() && !(state.searchAllCategories && state.searchQuery.isNotBlank())) {
                                append(" · ")
                                append(subName)
                            }
                        }
                        ExerciseTreeGraphCanvas(
                            treeTitle = treeTitle,
                            nodes = state.nodes,
                            edges = state.edges,
                            missingNodes = state.missingNodes,
                            onNodeClick = { node -> viewModel.openExerciseDetail(node.exerciseId) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        ExerciseTreeListView(
                            nodes = state.nodes,
                            edges = state.edges,
                            missingNodes = state.missingNodes,
                            onNodeClick = { node -> viewModel.openExerciseDetail(node.exerciseId) }
                        )
                    }
                }
            }
            }
        }
    }

    // Exercise Detail Bottom Sheet
    if (state.selectedDetail != null || state.isDetailLoading || state.detailError != null) {
        ExerciseTreeDetailSheet(
            detail = state.selectedDetail,
            isLoading = state.isDetailLoading,
            error = state.detailError,
            canNavigateBack = state.detailHistoryStack.isNotEmpty(),
            onNavigateBack = { viewModel.navigateDetailBack() },
            onDismiss = { viewModel.dismissDetail() },
            onSelectLinkedExercise = { linkedId ->
                viewModel.openExerciseDetail(linkedId, pushHistory = true)
            },
            onAddToWorkoutClick = { viewModel.openAddToWorkoutDialog() },
            onViewPersonalRecordsClick = { exerciseId ->
                viewModel.dismissDetail()
                onViewExercisePrs(exerciseId)
            },
            onAskAiPromptSelected = { detail, prompt ->
                val enriched = viewModel.buildAiContextPrompt(detail, prompt)
                viewModel.dismissDetail()
                onAskAiWithExerciseContext(detail.exerciseId, enriched)
            }
        )
    }

    // Add to Workout Dialog
    if (state.addToWorkout.isOpen && state.selectedDetail != null) {
        AddExerciseToWorkoutDialog(
            exerciseName = state.selectedDetail?.name.orEmpty(),
            state = state.addToWorkout,
            onDismiss = { viewModel.dismissAddToWorkoutDialog() },
            onSelectPlan = { viewModel.selectWorkoutPlan(it) },
            onSelectDay = { viewModel.selectWorkoutDay(it) },
            onSetsChange = { viewModel.updateWorkoutPrescription(sets = it) },
            onRepsChange = { viewModel.updateWorkoutPrescription(reps = it) },
            onDurationChange = { viewModel.updateWorkoutPrescription(duration = it) },
            onRestChange = { viewModel.updateWorkoutPrescription(restSeconds = it) },
            onNotesChange = { viewModel.updateWorkoutPrescription(notes = it) },
            onConfirm = { viewModel.confirmAddToWorkout() }
        )
    }

    // Admin Audit Sheet
    if (state.isAdminAuditOpen) {
        AdminExerciseTreeAuditSheet(
            audit = state.adminAudit,
            isLoading = state.isAdminAuditLoading,
            isUpdating = state.isUpdatingAdminNode,
            error = state.adminAuditError,
            onDismiss = { viewModel.dismissAdminAudit() },
            onApproveClassification = { nodeId, diff, sync ->
                viewModel.approveAdminNodeClassification(nodeId, diff, sync)
            }
        )
    }
}

@Composable
private fun ExerciseTreesHeader(
    totalServerExercises: Int,
    masteredCount: Int?,
    inProgressCount: Int?,
    isAdmin: Boolean,
    onRefreshClick: () -> Unit,
    onAdminAuditClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SidebarMenuIconButton(tint = PrimaryText)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.exercise_trees_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (totalServerExercises > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Accent.copy(alpha = 0.30f))
                    ) {
                        Text(
                            text = "$totalServerExercises exercises",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            val subtitle = if (masteredCount != null && inProgressCount != null) {
                "${stringResource(R.string.exercise_trees_subtitle)} · $masteredCount mastered · $inProgressCount active"
            } else {
                stringResource(R.string.exercise_trees_subtitle)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isAdmin) {
            IconButton(onClick = onAdminAuditClick) {
                Icon(
                    imageVector = Icons.Default.FactCheck,
                    contentDescription = "Admin Catalog Audit",
                    tint = Accent
                )
            }
        }

        IconButton(onClick = onRefreshClick) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Refresh trees",
                tint = SecondaryText
            )
        }
    }
}

@Composable
private fun TrainingTypeSegmentedSelector(
    selected: ExerciseTreeCategoryType,
    calisthenicsCount: Int,
    gymCount: Int,
    onSelect: (ExerciseTreeCategoryType) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Elevated,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                ExerciseTreeCategoryType.CALISTHENICS to calisthenicsCount,
                ExerciseTreeCategoryType.GYM to gymCount
            ).forEach { (type, count) ->
                val isSelected = selected == type
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Tab) { onSelect(type) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) Accent else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (type == ExerciseTreeCategoryType.CALISTHENICS) {
                                Icons.Default.SelfImprovement
                            } else {
                                Icons.Default.FitnessCenter
                            },
                            contentDescription = null,
                            tint = if (isSelected) Ink else SecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (count > 0) "${type.displayName} ($count)" else type.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Ink else PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewModeToggle(
    viewMode: ExerciseTreeViewMode,
    onSelect: (ExerciseTreeViewMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Elevated,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            ViewModeChip(
                selected = viewMode == ExerciseTreeViewMode.TREE,
                icon = Icons.Default.AccountTree,
                contentDesc = "Interactive tree view",
                onClick = { onSelect(ExerciseTreeViewMode.TREE) }
            )
            ViewModeChip(
                selected = viewMode == ExerciseTreeViewMode.LIST,
                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                contentDesc = "Accessible list view",
                onClick = { onSelect(ExerciseTreeViewMode.LIST) }
            )
        }
    }
}

@Composable
private fun ViewModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Accent else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (selected) Ink else SecondaryText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun CategoryNavigationRow(
    categories: List<ExerciseTreeCategorySummary>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.forEach { cat ->
            val selected = cat.subcategoryKey == selectedKey
            Surface(
                modifier = Modifier.clickable(role = Role.Tab) { onSelect(cat.subcategoryKey) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) Accent.copy(alpha = 0.18f) else CardBackground,
                border = BorderStroke(1.dp, if (selected) Accent else SubtleBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = cat.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Accent else PrimaryText
                    )
                    Text(
                        text = cat.exerciseCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (selected) Accent else MutedText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DifficultyNavigationRow(
    selectedDifficulty: DifficultyLevel?,
    activeCategory: ExerciseTreeCategorySummary?,
    onSelect: (DifficultyLevel?) -> Unit
) {
    val options: List<DifficultyLevel?> = listOf(
        null,
        DifficultyLevel.BEGINNER,
        DifficultyLevel.INTERMEDIATE,
        DifficultyLevel.ADVANCED,
        DifficultyLevel.ELITE
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { diff ->
            val selected = selectedDifficulty == diff
            val accentColor = if (diff == null) Accent else ExerciseTreeColors.difficultyColor(diff)
            val count = if (diff == null) null else activeCategory?.difficultyCounts?.get(diff)
            val label = buildString {
                append(if (diff == null) "All Levels" else ExerciseTreeColors.difficultyLabel(diff))
                if (count != null && count > 0) append(" ($count)")
            }

            Surface(
                modifier = Modifier.clickable(role = Role.RadioButton) { onSelect(diff) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) accentColor.copy(alpha = 0.18f) else Elevated,
                border = BorderStroke(1.dp, if (selected) accentColor else SubtleBorder)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) accentColor else SecondaryText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

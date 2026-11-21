package com.calisthenics.ai.ui.progression

import com.calisthenics.ai.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.SkillDetail
import com.calisthenics.ai.domain.model.SkillExercise
import com.calisthenics.ai.domain.model.SkillProgressionLevelDetail
import com.calisthenics.ai.domain.model.SkillRelationType
import com.calisthenics.ai.ui.components.ErrorView
import com.calisthenics.ai.ui.components.LoadingView
import com.calisthenics.ai.ui.exercise.CompactMuscleProfileChips
import com.calisthenics.ai.ui.exercise.ExerciseMuscleAnatomyBottomSheet
import com.calisthenics.ai.ui.exercise.MuscleAnatomyActionChip
import com.calisthenics.ai.ui.media.ExerciseMediaBorder
import com.calisthenics.ai.ui.media.ExerciseMediaPreview
import com.calisthenics.ai.ui.media.ExerciseStoryViewer
import com.calisthenics.ai.ui.theme.LocalAppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressionSelectionScreen(
    onProgressionConfirmed: (Long, String, String) -> Unit,
    onBackClick: () -> Unit,
    viewModel: ProgressionSelectionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val appColors = LocalAppColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.effectiveTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detail = uiState.skillDetail
                        val subtitle = if (detail != null) {
                            listOfNotNull(
                                detail.trainingType.shortLabel,
                                detail.categoryDisplayName.takeIf { it.isNotBlank() },
                                detail.subcategory.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                        } else {
                            stringResource(R.string.choose_progression)
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            val selected = uiState.selectedProgression
            if (selected != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.isSelectedVideoAnalysisSupported) {
                            Button(
                                onClick = {
                                    onProgressionConfirmed(
                                        selected.id,
                                        selected.name,
                                        uiState.selectedVideoAnalysisCode
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Analyze Form • ${selected.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = appColors.accent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, appColors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = appColors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${selected.name} • Form & Progression Guide",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Classified under ${uiState.effectiveTrainingType.displayName}. Inspect target anatomy, execution cues, and progression levels above.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> {
                LoadingView(
                    message = stringResource(R.string.loc_loading_progressions),
                    modifier = Modifier.padding(padding)
                )
            }

            uiState.error != null -> {
                ErrorView(
                    message = uiState.error ?: "Failed to load progressions",
                    onRetry = { viewModel.loadProgressions() },
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                val detail = uiState.skillDetail
                val levels = uiState.filteredLevels
                val relatedExercises = uiState.filteredRelatedExercises

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (detail != null) {
                        item(key = "skill_header") {
                            SkillClassificationHeaderCard(detail = detail)
                        }
                    }

                    item(key = "search_and_filters") {
                        ProgressionFilterControls(
                            searchQuery = uiState.searchQuery,
                            selectedDifficulty = uiState.selectedDifficultyFilter,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectDifficulty = viewModel::selectDifficultyFilter
                        )
                    }

                    if (levels.isNotEmpty()) {
                        items(levels, key = { "level_${it.levelNumber}_${it.code}" }) { level ->
                            val isCollapsed = uiState.collapsedLevelNumbers.contains(level.levelNumber)
                            CollapsibleProgressionLevelSection(
                                level = level,
                                currentSkillName = detail?.name.orEmpty(),
                                selectedExerciseId = uiState.selectedProgression?.id,
                                isCollapsed = isCollapsed,
                                onToggleCollapse = { viewModel.toggleLevelCollapsed(level.levelNumber) },
                                onSelectExercise = { skillEx -> viewModel.selectSkillExercise(skillEx) }
                            )
                        }
                    } else if (relatedExercises.isNotEmpty()) {
                        items(relatedExercises, key = { "ex_${it.exercise.id}" }) { skillEx ->
                            ProgressionCard(
                                progression = skillEx.exercise,
                                skillExercise = skillEx,
                                currentSkillName = detail?.name.orEmpty(),
                                isSelected = skillEx.exercise.id == uiState.selectedProgression?.id,
                                onSelect = { viewModel.selectSkillExercise(skillEx) }
                            )
                        }
                    } else {
                        item(key = "empty_filter_state") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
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
                                        text = "No matching progressions found",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Try clearing the search query or difficulty filter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    val supportingExercises = relatedExercises.filter {
                        it.relationType != SkillRelationType.PRIMARY || it.supportedSkillNames.size > 1
                    }
                    if (levels.isNotEmpty() && supportingExercises.isNotEmpty()) {
                        item(key = "supporting_related_section") {
                            CollapsibleRelatedExercisesCard(
                                currentSkillName = detail?.name.orEmpty(),
                                exercises = supportingExercises,
                                selectedExerciseId = uiState.selectedProgression?.id,
                                isExpanded = uiState.isSupportingSectionExpanded,
                                onToggleExpanded = viewModel::toggleSupportingSectionExpanded,
                                onSelectExercise = viewModel::selectSkillExercise
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillClassificationHeaderCard(detail: SkillDetail) {
    val appColors = LocalAppColors.current
    val isGym = detail.trainingType == ExerciseTrainingType.GYM
    val badgeColor = if (isGym) appColors.warning else MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = detail.trainingType.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = detail.categoryDisplayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (detail.subcategory.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = detail.subcategory,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (detail.videoAnalysisSupported) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = appColors.success.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "AI Video Ready",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = appColors.success,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (detail.description.isNotBlank()) {
                Text(
                    text = detail.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${detail.progressionLevels.size} structured levels • ${detail.relatedExercises.size} related exercises",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ProgressionFilterControls(
    searchQuery: String,
    selectedDifficulty: DifficultyLevel?,
    onSearchChange: (String) -> Unit,
    onSelectDifficulty: (DifficultyLevel?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text("Search levels, exercises, muscles, or equipment...") },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedDifficulty == null,
                onClick = { onSelectDifficulty(null) },
                label = { Text("All Levels") }
            )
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
private fun CollapsibleProgressionLevelSection(
    level: SkillProgressionLevelDetail,
    currentSkillName: String,
    selectedExerciseId: Long?,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onSelectExercise: (SkillExercise) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCollapse)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "L${level.levelNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = level.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val metaParts = buildList {
                        add(level.difficulty.name)
                        if (level.targetCriteria.isNotBlank()) add("Target: ${level.targetCriteria}")
                        add("${level.exercises.size} exercise(s)")
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (level.description.isNotBlank()) {
                        Text(
                            text = level.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = if (isCollapsed) "Expand level" else "Collapse level",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = !isCollapsed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    level.exercises.forEach { skillEx ->
                        ProgressionCard(
                            progression = skillEx.exercise,
                            skillExercise = skillEx,
                            currentSkillName = currentSkillName,
                            isSelected = skillEx.exercise.id == selectedExerciseId,
                            onSelect = { onSelectExercise(skillEx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleRelatedExercisesCard(
    currentSkillName: String,
    exercises: List<SkillExercise>,
    selectedExerciseId: Long?,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectExercise: (SkillExercise) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Supporting & Multi-Skill Transfer Exercises (${exercises.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Prerequisites and accessory exercises that support $currentSkillName and related skills",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle supporting exercises"
                )
            }
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    exercises.forEach { skillEx ->
                        ProgressionCard(
                            progression = skillEx.exercise,
                            skillExercise = skillEx,
                            currentSkillName = currentSkillName,
                            isSelected = skillEx.exercise.id == selectedExerciseId,
                            onSelect = { onSelectExercise(skillEx) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressionCard(
    progression: Exercise,
    isSelected: Boolean,
    onSelect: () -> Unit,
    skillExercise: SkillExercise? = null,
    currentSkillName: String = ""
) {
    var storyStartIndex by rememberSaveable(progression.id) { mutableStateOf<Int?>(null) }
    var showAnatomySheet by rememberSaveable(progression.id) { mutableStateOf(false) }
    val muscleProfile = progression.muscleProfile
    val appColors = LocalAppColors.current

    ExerciseMediaBorder(
        hasMedia = progression.mediaItems.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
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
                        RadioButton(
                            selected = isSelected,
                            onClick = onSelect,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = progression.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subBadges = buildList {
                                skillExercise?.relationType?.takeIf { it != SkillRelationType.PRIMARY }?.let {
                                    add(it.label)
                                }
                                progression.equipment.takeIf { it.isNotBlank() }?.let {
                                    add(it)
                                }
                            }
                            if (subBadges.isNotEmpty()) {
                                Text(
                                    text = subBadges.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = progression.difficulty.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                val otherSkills = (skillExercise?.supportedSkillNames ?: progression.skillNames)
                    .filterNot { it.equals(currentSkillName, ignoreCase = true) }
                    .distinct()
                if (otherSkills.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.padding(start = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = appColors.accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Also supports: ${otherSkills.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (!muscleProfile.isEmpty || progression.targetMuscles.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CompactMuscleProfileChips(
                        profile = muscleProfile,
                        legacyTargetText = progression.targetMuscles,
                        maxSecondaryShown = 4,
                        modifier = Modifier.padding(start = 40.dp)
                    )
                }

                if (progression.description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = progression.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 40.dp)
                    )
                }

                val setsReps = listOfNotNull(
                    progression.recommendedSets?.let { "$it sets" },
                    progression.recommendedReps?.takeIf { it.isNotBlank() }?.let { "× $it" },
                    progression.recommendedRestSeconds?.let { "• ${it}s rest" }
                ).joinToString(" ")
                if (setsReps.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Prescription: $setsReps",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 40.dp)
                    )
                }

                if (progression.instructions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Key form: ${progression.instructions}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MuscleAnatomyActionChip(
                        label = "Target Anatomy",
                        onClick = { showAnatomySheet = true }
                    )
                    val videoReady = skillExercise?.videoAnalysisSupported ?: progression.videoAnalysisSupported
                    if (videoReady) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = appColors.success.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "AI Video Pose Supported",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.success,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (progression.mediaItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ExerciseMediaPreview(
                        mediaItems = progression.mediaItems,
                        onMediaClick = { storyStartIndex = it }
                    )
                }
            }
        }
    }

    if (showAnatomySheet) {
        ExerciseMuscleAnatomyBottomSheet(
            exerciseName = progression.name,
            subtitle = "${progression.difficulty.name} progression",
            profile = muscleProfile,
            legacyTargetText = progression.targetMuscles,
            onDismiss = { showAnatomySheet = false }
        )
    }

    storyStartIndex?.let { index ->
        ExerciseStoryViewer(
            mediaItems = progression.mediaItems,
            initialIndex = index,
            onDismiss = { storyStartIndex = null }
        )
    }
}

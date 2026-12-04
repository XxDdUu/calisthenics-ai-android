package com.calisthenics.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.calisthenics.ai.R
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.Exercise
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.MuscleRegion
import com.calisthenics.ai.ui.exercise.CompactMuscleProfileChips
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Elevated
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.theme.Surface

fun filterCatalogExercises(
    exercises: List<Exercise>,
    searchQuery: String,
    selectedCategory: ExerciseCategory? = null,
    selectedRegionFilter: MuscleRegion? = null,
    selectedMuscleFilter: CanonicalMuscleId? = null
): List<Exercise> {
    val cleanQuery = searchQuery.trim()
    return exercises.filter { exercise ->
        val profile = exercise.muscleProfile
        val matchesQuery = cleanQuery.isEmpty() ||
            exercise.name.contains(cleanQuery, ignoreCase = true) ||
            exercise.targetMuscles.contains(cleanQuery, ignoreCase = true) ||
            exercise.secondaryMusclesText.contains(cleanQuery, ignoreCase = true) ||
            profile.allMuscles.any { it.displayName.contains(cleanQuery, ignoreCase = true) }
        val matchesCategory = selectedCategory == null || exercise.category == selectedCategory
        val matchesMuscle = selectedMuscleFilter == null || selectedMuscleFilter in profile.allMuscles
        val matchesRegion = selectedRegionFilter == null ||
            if (profile.primaryMuscles.isNotEmpty()) {
                profile.primaryMuscles.any { it.region == selectedRegionFilter }
            } else {
                profile.secondaryMuscles.any { it.region == selectedRegionFilter }
            }
        matchesQuery && matchesCategory && matchesMuscle && matchesRegion
    }
}

@Composable
fun ExerciseCatalogSearchContent(
    catalogExercises: List<Exercise>,
    isLoadingCatalog: Boolean,
    searchQuery: String,
    selectedCategory: ExerciseCategory?,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ExerciseCategory?) -> Unit,
    onSelectExercise: (Exercise) -> Unit,
    modifier: Modifier = Modifier,
    selectedRegionFilter: MuscleRegion? = null,
    selectedMuscleFilter: CanonicalMuscleId? = null,
    onRegionSelect: (MuscleRegion?) -> Unit = {},
    onMuscleSelect: (CanonicalMuscleId?) -> Unit = {},
    selectedExerciseId: Long? = null,
    catalogError: String? = null,
    onRetryCatalog: (() -> Unit)? = null,
    onUseCustomName: ((String) -> Unit)? = null
) {
    val appColors = LocalAppColors.current

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.loc_search_exercises_ellipsis), color = SecondaryText) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = SecondaryText)
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.common_close),
                            tint = SecondaryText
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PrimaryText,
                unfocusedTextColor = PrimaryText,
                focusedBorderColor = Accent,
                unfocusedBorderColor = Border,
                focusedContainerColor = Surface,
                unfocusedContainerColor = Surface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelect(null) },
                label = { Text(stringResource(R.string.common_all)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent,
                    selectedLabelColor = appColors.onAccent,
                    containerColor = Surface,
                    labelColor = SecondaryText
                )
            )
            ExerciseCategory.entries.filter { it != ExerciseCategory.UNKNOWN }.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onCategorySelect(category) },
                    label = { Text(category.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent,
                        selectedLabelColor = appColors.onAccent,
                        containerColor = Surface,
                        labelColor = SecondaryText
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Muscle Region Filter Chips (Upper Body / Core / Lower Body)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedRegionFilter == null,
                onClick = { onRegionSelect(null) },
                label = { Text(stringResource(R.string.all_regions)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent,
                    selectedLabelColor = appColors.onAccent,
                    containerColor = Surface,
                    labelColor = SecondaryText
                )
            )
            MuscleRegion.entries.forEach { region ->
                FilterChip(
                    selected = selectedRegionFilter == region,
                    onClick = { onRegionSelect(region) },
                    label = { Text(region.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent,
                        selectedLabelColor = appColors.onAccent,
                        containerColor = Surface,
                        labelColor = SecondaryText
                    )
                )
            }
        }

        if (selectedRegionFilter != null) {
            Spacer(modifier = Modifier.height(6.dp))
            val regionMuscles = CanonicalMuscleId.entries.filter { it.region == selectedRegionFilter }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMuscleFilter == null,
                    onClick = { onMuscleSelect(null) },
                    label = { Text(stringResource(R.string.any_muscle)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent.copy(alpha = 0.2f),
                        selectedLabelColor = Accent,
                        containerColor = Surface,
                        labelColor = SecondaryText
                    )
                )
                regionMuscles.forEach { muscle ->
                    FilterChip(
                        selected = selectedMuscleFilter == muscle,
                        onClick = { onMuscleSelect(muscle) },
                        label = { Text(muscle.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Accent.copy(alpha = 0.2f),
                            selectedLabelColor = Accent,
                            containerColor = Surface,
                            labelColor = SecondaryText
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoadingCatalog -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Accent)
                }
            }

            !catalogError.isNullOrBlank() && catalogExercises.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = catalogError,
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        if (onRetryCatalog != null) {
                            OutlinedButton(onClick = onRetryCatalog) {
                                Text(stringResource(R.string.common_retry))
                            }
                        }
                    }
                }
            }

            catalogExercises.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                stringResource(R.string.loc_no_search_exercises, searchQuery.trim())
                            } else {
                                stringResource(R.string.loc_no_exercises_available_period)
                            },
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        if (onUseCustomName != null && searchQuery.isNotBlank()) {
                            OutlinedButton(onClick = { onUseCustomName(searchQuery.trim()) }) {
                                Text(stringResource(R.string.use_custom_exercise_format, searchQuery.trim()))
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(catalogExercises, key = { it.id }) { exercise ->
                        CatalogExerciseItem(
                            exercise = exercise,
                            isSelected = selectedExerciseId != null && exercise.id == selectedExerciseId,
                            onSelect = { onSelectExercise(exercise) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSearchBottomSheet(
    exercises: List<Exercise>,
    isLoading: Boolean,
    selectedExerciseId: Long? = null,
    initialQuery: String = "",
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    onSelectExercise: (Exercise) -> Unit,
    onUseCustomName: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var selectedCategory by rememberSaveable { mutableStateOf<ExerciseCategory?>(null) }
    var selectedRegion by rememberSaveable { mutableStateOf<MuscleRegion?>(null) }
    var selectedMuscle by rememberSaveable { mutableStateOf<CanonicalMuscleId?>(null) }

    val filteredExercises = filterCatalogExercises(
        exercises = exercises,
        searchQuery = searchQuery,
        selectedCategory = selectedCategory,
        selectedRegionFilter = selectedRegion,
        selectedMuscleFilter = selectedMuscle
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Elevated,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.loc_select_exercise),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_close), color = SecondaryText)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExerciseCatalogSearchContent(
                catalogExercises = filteredExercises,
                isLoadingCatalog = isLoading,
                searchQuery = searchQuery,
                selectedCategory = selectedCategory,
                onSearchChange = { searchQuery = it },
                onCategorySelect = { category ->
                    selectedCategory = if (selectedCategory == category) null else category
                },
                onSelectExercise = onSelectExercise,
                selectedRegionFilter = selectedRegion,
                selectedMuscleFilter = selectedMuscle,
                onRegionSelect = { region ->
                    val nextRegion = if (selectedRegion == region) null else region
                    val clearMuscle = nextRegion != null && selectedMuscle?.region != nextRegion
                    selectedRegion = nextRegion
                    if (clearMuscle) selectedMuscle = null
                },
                onMuscleSelect = { muscle ->
                    selectedMuscle = if (selectedMuscle == muscle) null else muscle
                },
                selectedExerciseId = selectedExerciseId,
                catalogError = errorMessage,
                onRetryCatalog = onRetry,
                onUseCustomName = onUseCustomName
            )
        }
    }
}

@Composable
fun CatalogExerciseItem(
    exercise: Exercise,
    onSelect: () -> Unit,
    isSelected: Boolean = false
) {
    val muscleProfile = exercise.muscleProfile
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        border = if (isSelected) BorderStroke(1.dp, Accent.copy(alpha = 0.65f)) else null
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Accent else PrimaryText
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Elevated)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = exercise.difficulty.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            if (!muscleProfile.isEmpty || exercise.targetMuscles.isNotBlank()) {
                CompactMuscleProfileChips(
                    profile = muscleProfile,
                    legacyTargetText = exercise.targetMuscles,
                    maxSecondaryShown = 2
                )
            }
        }
    }
}

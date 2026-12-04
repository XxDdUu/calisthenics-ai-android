package com.calisthenics.ai.ui.exercisetree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.domain.model.*
import com.calisthenics.ai.ui.media.ExerciseMediaPreview
import com.calisthenics.ai.ui.media.ExerciseStoryViewer
import com.calisthenics.ai.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseTreeDetailSheet(
    detail: ExerciseTreeExerciseDetail?,
    isLoading: Boolean,
    error: String?,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onDismiss: () -> Unit,
    onSelectLinkedExercise: (Long) -> Unit,
    onAddToWorkoutClick: () -> Unit,
    onViewPersonalRecordsClick: (Long) -> Unit,
    onAskAiPromptSelected: (ExerciseTreeExerciseDetail, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var storyStartIndex by remember { mutableStateOf<Int?>(null) }
    var customAiQuestion by remember(detail?.exerciseId) { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface,
        contentColor = PrimaryText,
        dragHandle = { BottomSheetDefaults.DragHandle(color = SubtleBorder) }
    ) {
        if (isLoading && detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Accent)
            }
            return@ModalBottomSheet
        }

        if (error != null && detail == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = error, color = Error, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onDismiss) { Text("Close") }
            }
            return@ModalBottomSheet
        }

        val item = detail ?: return@ModalBottomSheet
        val diffColor = ExerciseTreeColors.difficultyColor(item.progressionDifficulty)
        val appColors = LocalAppColors.current

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with optional history back button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canNavigateBack) {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous exercise detail",
                            tint = PrimaryText
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailBadge(
                            label = ExerciseTreeColors.difficultyLabel(item.progressionDifficulty),
                            color = diffColor
                        )
                        DetailBadge(
                            label = "${item.treeCategory.displayName} · ${item.subcategoryDisplayName ?: item.subcategoryKey.orEmpty()}",
                            color = Accent
                        )
                        if (!item.branchLabel.isNullOrBlank()) {
                            DetailBadge(label = item.branchLabel, color = SecondaryText)
                        }
                        if (item.progress != null) {
                            ProgressStatusBadge(status = item.progress.status, compact = false)
                        }
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close detail",
                        tint = SecondaryText
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Accent,
                    trackColor = SubtleBorder
                )
            }

            // Exercise Media (images / videos)
            if (item.mediaItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeading("Demonstration Media")
                    ExerciseMediaPreview(
                        mediaItems = item.mediaItems,
                        onMediaClick = { index -> storyStartIndex = index }
                    )
                }
            }

            // Functional Primary Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddToWorkoutClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                ) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add to Workout", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onViewPersonalRecordsClick(item.exerciseId) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Accent.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("View PRs", color = PrimaryText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }

            // User Progress & Mastery Criteria Card
            if (item.progress != null || item.masteryCriteria != null) {
                val progress = item.progress
                val status = progress?.status ?: ExerciseNodeProgressStatus.AVAILABLE
                val statusColor = ExerciseTreeColors.progressColor(status)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mastery & Progress",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText
                            )
                            ProgressStatusBadge(status = status, compact = false)
                        }
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = statusColor,
                                trackColor = SubtleBorder
                            )
                            Text(
                                text = progress.statusReason.ifBlank {
                                    "${progress.qualifyingSessions}/${progress.requiredSessions} qualifying workouts completed"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                            val statsParts = buildList {
                                add("${progress.completedSessions} workouts logged")
                                if (progress.personalRecordCount > 0) add("${progress.personalRecordCount} PRs")
                                progress.bestReps?.let { add("Best $it reps") }
                                progress.bestHoldSeconds?.let { add("Best ${it}s hold") }
                                progress.bestWeightKg?.let { add("Best ${it}kg") }
                            }
                            if (statsParts.isNotEmpty()) {
                                Text(
                                    text = statsParts.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        item.masteryCriteria?.summary?.takeIf { it.isNotBlank() }?.let { summary ->
                            Text(
                                text = "Criteria: $summary",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryText.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Prescription & Equipment Specs
            val hasPrescription = item.recommendedSets != null || !item.recommendedReps.isNullOrBlank() ||
                    item.masteryCriteria?.targetHoldSeconds != null || item.equipment.isNotBlank()
            if (hasPrescription) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Elevated,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (item.equipment.isNotBlank()) {
                            SpecRow(icon = Icons.Default.FitnessCenter, label = "Equipment", value = item.equipment)
                        }
                        val setsReps = buildString {
                            if (item.recommendedSets != null) append("${item.recommendedSets} sets")
                            if (!item.recommendedReps.isNullOrBlank()) {
                                if (isNotEmpty()) append(" × ")
                                append(item.recommendedReps)
                            } else if (item.masteryCriteria?.targetHoldSeconds != null) {
                                if (isNotEmpty()) append(" × ")
                                append("${item.masteryCriteria.targetHoldSeconds}s hold")
                            }
                            if (item.recommendedRestSeconds != null) {
                                if (isNotEmpty()) append(" · ")
                                append("Rest ${item.recommendedRestSeconds}s")
                            }
                        }
                        if (setsReps.isNotBlank()) {
                            SpecRow(icon = Icons.Default.Schedule, label = "Recommended Volume", value = setsReps)
                        }
                    }
                }
            }

            // Description
            if (item.description.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeading("Description")
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText.copy(alpha = 0.9f),
                        lineHeight = 20.sp
                    )
                }
            }

            // Muscles (Primary & Secondary)
            if (item.primaryMuscles.isNotEmpty() || item.secondaryMuscles.isNotEmpty() || item.targetMuscles.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeading("Target Muscles")
                    if (item.primaryMuscles.isNotEmpty()) {
                        Text("Primary", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.primaryMuscles.forEach { muscle ->
                                DetailBadge(label = muscle.displayName, color = Accent)
                            }
                        }
                    } else if (item.targetMuscles.isNotBlank()) {
                        Text(item.targetMuscles, style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                    }
                    if (item.secondaryMuscles.isNotEmpty()) {
                        Text("Secondary", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.secondaryMuscles.forEach { muscle ->
                                DetailBadge(label = muscle.displayName, color = Info)
                            }
                        }
                    }
                }
            }

            // Instructions
            if (item.instructions.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeading("Execution Instructions")
                    Text(
                        text = item.instructions,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText.copy(alpha = 0.9f),
                        lineHeight = 20.sp
                    )
                }
            }

            // Progression Navigation Sections
            if (item.prerequisites.isNotEmpty()) {
                ProgressionLinksSection(
                    title = "Prerequisites",
                    links = item.prerequisites,
                    accentColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.PREREQUISITE),
                    onLinkClick = onSelectLinkedExercise
                )
            }
            if (item.previousProgressions.isNotEmpty()) {
                ProgressionLinksSection(
                    title = "Previous Progression",
                    links = item.previousProgressions,
                    accentColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.REGRESSION),
                    onLinkClick = onSelectLinkedExercise
                )
            }
            if (item.nextProgressions.isNotEmpty()) {
                ProgressionLinksSection(
                    title = "Next Progression",
                    links = item.nextProgressions,
                    accentColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.NEXT),
                    onLinkClick = onSelectLinkedExercise
                )
            }
            if (item.alternativeProgressions.isNotEmpty()) {
                ProgressionLinksSection(
                    title = "Alternative Variations",
                    links = item.alternativeProgressions,
                    accentColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.ALTERNATIVE),
                    onLinkClick = onSelectLinkedExercise
                )
            }
            if (item.relatedSkills.isNotEmpty()) {
                ProgressionLinksSection(
                    title = "Related Skills",
                    links = item.relatedSkills,
                    accentColor = ExerciseTreeColors.edgeColor(ProgressionRelationType.RELATED_SKILL),
                    onLinkClick = onSelectLinkedExercise
                )
            }

            // Ask AI Workout Planner about this Exercise
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Accent.copy(alpha = if (appColors.isDark) 0.10f else 0.08f),
                border = BorderStroke(1.dp, Accent.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = Accent, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "Ask AI about this Exercise",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText
                            )
                            Text(
                                text = "Sends real server exercise ID & progression context to AI Coach",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }

                    val prompts = item.aiPromptSuggestions.ifEmpty {
                        listOf(
                            "How can I progress from ${item.name}?",
                            "What should I train before unlocking the next level?",
                            "Create a workout to improve ${item.name}.",
                            "Can I combine ${item.name} with gym training?"
                        )
                    }
                    prompts.forEach { prompt ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    onAskAiPromptSelected(item, prompt)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = Surface,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Ask AI",
                                    tint = Accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customAiQuestion,
                            onValueChange = { customAiQuestion = it },
                            placeholder = { Text("Ask a custom question...", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        FilledIconButton(
                            onClick = {
                                if (customAiQuestion.isNotBlank()) {
                                    onAskAiPromptSelected(item, customAiQuestion.trim())
                                }
                            },
                            enabled = customAiQuestion.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Accent, contentColor = Ink)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to AI")
                        }
                    }
                }
            }

            if (item.needsManualReview && !item.reviewNotes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Warning.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Warning.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Catalog Note: ${item.reviewNotes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    storyStartIndex?.let { startIdx ->
        detail?.mediaItems?.takeIf { it.isNotEmpty() }?.let { media ->
            ExerciseStoryViewer(
                mediaItems = media,
                initialIndex = startIdx,
                onDismiss = { storyStartIndex = null }
            )
        }
    }
}

@Composable
private fun ProgressionLinksSection(
    title: String,
    links: List<ExerciseProgressionLink>,
    accentColor: Color,
    onLinkClick: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeading(title)
        links.forEach { link ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onLinkClick(link.exerciseId) },
                shape = RoundedCornerShape(12.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = link.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                        val meta = listOfNotNull(
                            ExerciseTreeColors.difficultyLabel(link.difficulty),
                            link.notes.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        link.progressStatus?.let { st ->
                            ProgressStatusBadge(status = st, compact = true)
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open ${link.name}",
                            tint = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddExerciseToWorkoutDialog(
    exerciseName: String,
    state: AddToWorkoutDialogState,
    onDismiss: () -> Unit,
    onSelectPlan: (Long) -> Unit,
    onSelectDay: (Long) -> Unit,
    onSetsChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
    onRestChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    val selectedPlan = state.plans.firstOrNull { it.id == state.selectedPlanId }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        titleContentColor = PrimaryText,
        textContentColor = PrimaryText,
        title = {
            Text(
                text = "Add to Workout",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Accent
                )

                if (state.isLoadingPlans) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Accent)
                    }
                } else {
                    if (state.plans.isNotEmpty()) {
                        Text("Workout Plan", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.plans.forEach { plan ->
                                val selected = plan.id == state.selectedPlanId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectPlan(plan.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Accent.copy(alpha = 0.14f) else Elevated,
                                    border = BorderStroke(1.dp, if (selected) Accent else SubtleBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = PrimaryText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (plan.isActive) {
                                            Text("Active", style = MaterialTheme.typography.labelSmall, color = Accent)
                                        }
                                    }
                                }
                            }
                        }

                        selectedPlan?.days?.let { days ->
                            if (days.isNotEmpty()) {
                                Text("Training Day", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    days.sortedBy { it.dayOfWeek.order }.forEach { day ->
                                        val selected = day.id == state.selectedDayId
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectDay(day.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) Accent.copy(alpha = 0.14f) else Elevated,
                                            border = BorderStroke(1.dp, if (selected) Accent else SubtleBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${day.dayOfWeek.displayName} · ${day.name?.takeIf { it.isNotBlank() } ?: day.sessionType.displayName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = PrimaryText,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${day.exercises.size} ex",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SecondaryText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.setsText,
                                onValueChange = { onSetsChange(it.filter(Char::isDigit)) },
                                label = { Text("Sets") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.repsText,
                                onValueChange = { onRepsChange(it.filter(Char::isDigit)) },
                                label = { Text("Reps") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.durationText,
                                onValueChange = { onDurationChange(it.filter(Char::isDigit)) },
                                label = { Text("Hold (s)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.restSecondsText,
                                onValueChange = { onRestChange(it.filter(Char::isDigit)) },
                                label = { Text("Rest (s)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = state.notesText,
                            onValueChange = onNotesChange,
                            label = { Text("Notes (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    state.error?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = Error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !state.isLoadingPlans && !state.isSubmitting && state.selectedPlanId != null && state.selectedDayId != null,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Ink)
                } else {
                    Text("Add Exercise", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = PrimaryText
    )
}

@Composable
private fun DetailBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SpecRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = PrimaryText)
        }
    }
}

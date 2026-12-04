package com.calisthenics.ai.ui.components.aichat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiExerciseRecommendation
import com.calisthenics.ai.domain.model.AiPlanDayOption
import com.calisthenics.ai.ui.components.LucideIcons
import com.calisthenics.ai.ui.components.anatomy.AnatomyHighlightMode
import com.calisthenics.ai.ui.components.anatomy.AnatomyViewMode
import com.calisthenics.ai.ui.components.anatomy.ExerciseMuscleTargetSection
import com.calisthenics.ai.ui.components.anatomy.MuscleAnatomyVisualizer
import com.calisthenics.ai.ui.theme.LocalAppColors

private val FALLBACK_WEEKDAYS = listOf(
    AiPlanDayOption("MONDAY", "Mon"),
    AiPlanDayOption("TUESDAY", "Tue"),
    AiPlanDayOption("WEDNESDAY", "Wed"),
    AiPlanDayOption("THURSDAY", "Thu"),
    AiPlanDayOption("FRIDAY", "Fri"),
    AiPlanDayOption("SATURDAY", "Sat"),
    AiPlanDayOption("SUNDAY", "Sun")
)

internal fun shortWeekdayLabel(dayOfWeek: String): String = when (dayOfWeek.uppercase()) {
    "MONDAY" -> "Mon"
    "TUESDAY" -> "Tue"
    "WEDNESDAY" -> "Wed"
    "THURSDAY" -> "Thu"
    "FRIDAY" -> "Fri"
    "SATURDAY" -> "Sat"
    "SUNDAY" -> "Sun"
    else -> dayOfWeek.take(3)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseRecommendationCard(
    card: AiActionCard.ExerciseRecommendations,
    selectedExerciseIds: Set<Long>,
    selectedDayOfWeek: String?,
    isSubmitting: Boolean,
    onToggleExercise: (Long) -> Unit,
    onSelectDay: (String) -> Unit,
    onPreviewAddSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val effectiveDay = selectedDayOfWeek ?: card.suggestedDayOfWeek
    var inspectedExercise by remember { mutableStateOf<AiExerciseRecommendation?>(null) }

    val selectableIds = remember(card.recommendations) {
        card.recommendations.filterNot { it.alreadyInTargetDay }.map { it.exerciseId }.toSet()
    }
    val validSelectedCount = selectedExerciseIds.count { it in selectableIds }
    val dayOptions = if (card.availablePlanDays.isNotEmpty()) card.availablePlanDays else FALLBACK_WEEKDAYS

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("exercise_recommendation_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.card),
        border = BorderStroke(1.dp, appColors.accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(appColors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = card.focusLabel ?: "Exercise Recommendations",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = appColors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val daySubtitle = card.suggestedDayLabel ?: "Select exercises to add to your plan"
                        Text(
                            text = daySubtitle,
                            fontSize = 11.sp,
                            color = appColors.secondaryText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = appColors.accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${card.recommendations.size} picks",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Undertrained muscle gaps detected
            if (card.undertrainedMuscles.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = appColors.surface,
                    border = BorderStroke(1.dp, appColors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Undertrained Muscle Gaps",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = appColors.secondaryText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            card.undertrainedMuscles.forEach { gap ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = buildString {
                                            append(gap.displayName)
                                            gap.daySets?.let { append(" · ${it.toInt()}d sets") }
                                                ?: gap.weeklySets?.let { append(" · ${it.toInt()}w sets") }
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = appColors.primaryText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Plan-level warnings if any
            card.planWarnings.forEach { warn ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(text = warn, fontSize = 12.sp, color = appColors.primaryText)
                    }
                }
            }

            // Recommendation Items
            if (card.recommendations.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = appColors.surface,
                    border = BorderStroke(1.dp, appColors.border)
                ) {
                    Text(
                        text = "No matching exercises found in the catalog. Try broadening your muscle or equipment criteria.",
                        fontSize = 12.sp,
                        color = appColors.secondaryText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    card.recommendations.forEach { rec ->
                        RecommendationExerciseRow(
                            item = rec,
                            isSelected = rec.exerciseId in selectedExerciseIds && !rec.alreadyInTargetDay,
                            onToggle = { onToggleExercise(rec.exerciseId) },
                            onInspect = { inspectedExercise = rec }
                        )
                    }
                }
            }

            if (card.recommendations.isNotEmpty()) {
                HorizontalDivider(color = appColors.border.copy(alpha = 0.7f))

                // Target Weekday Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (effectiveDay != null) {
                                "Target day: ${shortWeekdayLabel(effectiveDay)}"
                            } else {
                                "Choose a weekday to preview adding selected exercises:"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (effectiveDay != null) appColors.primaryText else Color(0xFFF59E0B)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dayOptions.forEach { dayOpt ->
                            val isSelectedDay = effectiveDay?.equals(dayOpt.dayOfWeek, ignoreCase = true) == true
                            FilterChip(
                                selected = isSelectedDay,
                                onClick = { onSelectDay(dayOpt.dayOfWeek) },
                                enabled = !isSubmitting,
                                label = {
                                    val extra = if (dayOpt.restDay) " (Rest)" else if (dayOpt.exerciseCount > 0) " (${dayOpt.exerciseCount})" else ""
                                    Text(
                                        text = "${shortWeekdayLabel(dayOpt.dayOfWeek)}$extra",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelectedDay) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = appColors.accent.copy(alpha = 0.18f),
                                    selectedLabelColor = appColors.accent
                                )
                            )
                        }
                    }
                }

                // Preview Action Button
                val buttonEnabled = !isSubmitting && validSelectedCount > 0 && !effectiveDay.isNullOrBlank()
                Button(
                    onClick = onPreviewAddSelected,
                    enabled = buttonEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_add_selected_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = appColors.accent,
                        contentColor = appColors.onAccent
                    ),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = appColors.onAccent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Generating Preview...", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    } else {
                        val label = when {
                            validSelectedCount == 0 -> "Select exercises to add"
                            effectiveDay.isNullOrBlank() -> "Choose a weekday above"
                            else -> "Preview Adding $validSelectedCount Exercise${if (validSelectedCount > 1) "s" else ""} to ${shortWeekdayLabel(effectiveDay)}"
                        }
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    inspectedExercise?.let { detailItem ->
        RecommendationExerciseDetailSheet(
            item = detailItem,
            isSelected = detailItem.exerciseId in selectedExerciseIds && !detailItem.alreadyInTargetDay,
            onToggleSelect = { onToggleExercise(detailItem.exerciseId) },
            onDismiss = { inspectedExercise = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendationExerciseRow(
    item: AiExerciseRecommendation,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onInspect: () -> Unit
) {
    val appColors = LocalAppColors.current
    var isExpanded by rememberSaveable(item.exerciseId) { mutableStateOf(false) }
    var showInlineAnatomy by remember(item.exerciseId) { mutableStateOf(false) }
    val profile = remember(item) { item.toMuscleProfile() }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) appColors.accent.copy(alpha = 0.08f) else appColors.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) appColors.accent else appColors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recommendation_exercise_card_${item.exerciseId}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact collapsed header: ONLY exercise name + Lucide chevron icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 46.dp)
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = appColors.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = if (isExpanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                    contentDescription = if (isExpanded) "Collapse ${item.name}" else "Expand ${item.name}",
                    tint = appColors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = appColors.border.copy(alpha = 0.65f))

                    // Selection toggle (persisted in parent state across collapse/expand)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !item.alreadyInTargetDay) { onToggle() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = if (item.alreadyInTargetDay) null else { _ -> onToggle() },
                            enabled = !item.alreadyInTargetDay,
                            colors = CheckboxDefaults.colors(checkedColor = appColors.accent),
                            modifier = Modifier
                                .size(22.dp)
                                .testTag("recommendation_checkbox_${item.exerciseId}")
                        )
                        Text(
                            text = when {
                                item.alreadyInTargetDay -> "Already scheduled on this day"
                                isSelected -> "Selected for workout"
                                else -> "Select exercise"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) appColors.accent else appColors.secondaryText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!item.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = item.name,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(appColors.surfaceVariant),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(appColors.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = appColors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item.prescriptionSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                                Text(
                                    text = summary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = appColors.accent
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item.difficulty?.let { diff ->
                                    SmallInfoBadge(text = diff.lowercase().replaceFirstChar { it.uppercase() })
                                }
                                item.equipment?.takeIf { it.isNotBlank() }?.let { eq ->
                                    SmallInfoBadge(text = eq)
                                }
                                if (item.alreadyInTargetDay) {
                                    SmallInfoBadge(text = "Already in day", tint = Color(0xFFF59E0B))
                                }
                            }
                        }
                    }

                    // Primary / Secondary muscle chips
                    if (profile.primaryMuscles.isNotEmpty() || profile.secondaryMuscles.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            profile.primaryMuscles.take(3).forEach { m ->
                                SmallInfoBadge(text = "Primary: ${m.displayName}", tint = appColors.accent)
                            }
                            profile.secondaryMuscles.take(2).forEach { m ->
                                SmallInfoBadge(text = m.displayName)
                            }
                        }
                    }

                    item.rationale?.takeIf { it.isNotBlank() }?.let { rationale ->
                        Text(
                            text = rationale,
                            fontSize = 12.sp,
                            color = appColors.secondaryText,
                            lineHeight = 17.sp
                        )
                    }

                    item.volumeWarning?.takeIf { it.isNotBlank() }?.let { warn ->
                        Text(
                            text = "⚠️ $warn",
                            fontSize = 11.sp,
                            color = Color(0xFFF59E0B),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Action strip: toggle inline anatomy & open full detail sheet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showInlineAnatomy = !showInlineAnatomy },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (showInlineAnatomy) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                                contentDescription = null,
                                tint = appColors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (showInlineAnatomy) "Hide Muscle Map" else "Muscle Map",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.accent
                            )
                        }

                        TextButton(
                            onClick = onInspect,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "View Details",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.primaryText
                            )
                        }
                    }

                    AnimatedVisibility(visible = showInlineAnatomy && !profile.isEmpty) {
                        MuscleAnatomyVisualizer(
                            highlightMode = AnatomyHighlightMode.RoleHighlight(profile),
                            viewMode = AnatomyViewMode.DUAL,
                            canvasHeight = 165.dp,
                            showLegend = true,
                            showViewToggle = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallInfoBadge(
    text: String,
    tint: Color? = null
) {
    val appColors = LocalAppColors.current
    val fg = tint ?: appColors.secondaryText
    val bg = (tint ?: appColors.surfaceVariant).copy(alpha = if (tint != null) 0.14f else 0.9f)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecommendationExerciseDetailSheet(
    item: AiExerciseRecommendation,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onDismiss: () -> Unit
) {
    val appColors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val profile = remember(item) { item.toMuscleProfile() }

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
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText
                    )
                    val sub = listOfNotNull(item.category, item.difficulty, item.equipment).joinToString(" · ")
                    if (sub.isNotBlank()) {
                        Text(text = sub, style = MaterialTheme.typography.bodySmall, color = appColors.secondaryText)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = appColors.secondaryText)
                }
            }

            item.imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = item.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(appColors.card),
                    contentScale = ContentScale.Crop
                )
            }

            item.prescriptionSummary?.let { summary ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = appColors.accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Recommended Prescription: $summary",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = appColors.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }

            item.rationale?.takeIf { it.isNotBlank() }?.let { rationale ->
                Text(
                    text = rationale,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.primaryText
                )
            }

            ExerciseMuscleTargetSection(
                profile = profile,
                legacyTargetText = item.primaryMuscleNames.joinToString(", "),
                title = "Target Anatomy",
                initiallyExpanded = true,
                compact = false
            )

            if (!item.alreadyInTargetDay) {
                Button(
                    onClick = {
                        onToggleSelect()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) appColors.surfaceVariant else appColors.accent,
                        contentColor = if (isSelected) appColors.primaryText else appColors.onAccent
                    )
                ) {
                    Text(
                        text = if (isSelected) "Remove from Selection" else "Select for Workout",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutConsultationCard(
    card: AiActionCard.WorkoutConsultation,
    onAskFollowUp: (String) -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
    activeActionKey: String? = null,
    onRecommendMuscle: ((muscleGroup: String, actionKey: String) -> Unit)? = null
) {
    val appColors = LocalAppColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workout_consultation_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.card),
        border = BorderStroke(1.dp, appColors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = appColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = card.focusArea ?: "Workout Routine Analysis",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText
                    )
                }
                card.balanceScore?.let { score ->
                    val scoreColor = when {
                        score >= 80 -> Color(0xFF22C55E)
                        score >= 60 -> Color(0xFFF59E0B)
                        else -> Color(0xFFEF4444)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = scoreColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Balance $score/100",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            card.findings.forEach { finding ->
                val isWarn = finding.severity.equals("WARNING", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = appColors.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isWarn) Color(0xFFF59E0B).copy(alpha = 0.35f) else appColors.border
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (isWarn) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isWarn) Color(0xFFF59E0B) else Color(0xFF22C55E),
                            modifier = Modifier
                                .size(16.dp)
                                .padding(top = 2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = finding.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.primaryText
                            )
                            Text(
                                text = finding.detail,
                                fontSize = 12.sp,
                                color = appColors.secondaryText,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            if (card.undertrainedMuscles.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    card.undertrainedMuscles.forEach { m ->
                        SmallInfoBadge(text = "Low: $m", tint = Color(0xFFF59E0B))
                    }
                }
            }

            val actions = remember(card.undertrainedMuscles, card.suggestedActionPrompt) {
                WorkoutConsultationActionHelper.buildRecommendationActions(card)
            }
            if (actions.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.forEach { action ->
                        val isThisLoading = isBusy && (
                            activeActionKey == action.key ||
                                activeActionKey == action.prompt ||
                                activeActionKey == action.label
                            )
                        val buttonTag = action.targetMuscleGroup?.let { muscle ->
                            "consultation_recommend_btn_${muscle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}"
                        } ?: "consultation_followup_btn"
                        ConsultationRecommendationButton(
                            label = action.label,
                            loadingLabel = action.targetMuscleGroup?.let { "Recommending $it..." }
                                ?: "Generating recommendations...",
                            isLoading = isThisLoading,
                            enabled = !isBusy,
                            onClick = {
                                val targetMuscle = action.targetMuscleGroup
                                if (onRecommendMuscle != null && targetMuscle != null) {
                                    onRecommendMuscle(targetMuscle, action.key)
                                } else {
                                    onAskFollowUp(action.prompt)
                                }
                            },
                            modifier = Modifier.testTag(buttonTag)
                        )
                    }
                }
            }
        }
    }
}

data class ConsultationRecommendationAction(
    val key: String,
    val label: String,
    val prompt: String,
    val targetMuscleGroup: String? = null
)

object WorkoutConsultationActionHelper {
    private val RECOMMEND_PROMPT_REGEX = Regex(
        pattern = """(?i)\brecommend\s+exercises?\s+for\s+([^\n."*_`]+)"""
    )
    private val TRAILING_CONTEXT_REGEX = Regex(
        pattern = """(?i)\s+(?:to\s+(?:address|balance|fix|improve|target)\b.*|in\s+my\b.*|for\s+my\b.*|anytime\b.*)$"""
    )
    private val MUSCLE_SPLIT_REGEX = Regex(
        pattern = """\s*(?:,|&|\+|/|\band\b)\s*""",
        option = RegexOption.IGNORE_CASE
    )

    fun normalizeMuscleGroupLabel(raw: String): String {
        return raw
            .replace(Regex("(?i)^low:\\s*"), "")
            .trim()
            .trim('"', '\'', '`', '*', '.', ',', ';', ':', '!', '?')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun muscleActionKey(muscleGroup: String): String =
        "muscle:${normalizeMuscleGroupLabel(muscleGroup).lowercase()}"

    fun buildMuscleRecommendationButtonLabel(muscleGroup: String): String {
        val clean = normalizeMuscleGroupLabel(muscleGroup)
        return "Recommend exercise for $clean"
    }

    fun buildMuscleRecommendationPrompt(muscleGroup: String): String {
        val clean = normalizeMuscleGroupLabel(muscleGroup)
        return "Recommend exercise for $clean for my current routine"
    }

    fun extractTargetMuscleGroup(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val match = RECOMMEND_PROMPT_REGEX.find(trimmed)
        if (match != null) {
            val captured = match.groupValues[1]
                .replace(TRAILING_CONTEXT_REGEX, "")
                .trim()
            return normalizeMuscleGroupLabel(captured).takeIf { it.isNotBlank() }
        }
        return normalizeMuscleGroupLabel(
            trimmed.replace(TRAILING_CONTEXT_REGEX, "")
        ).takeIf { it.isNotBlank() }
    }

    fun extractMuscleGroupsFromPrompt(prompt: String?): List<String> {
        if (prompt.isNullOrBlank()) return emptyList()
        val match = RECOMMEND_PROMPT_REGEX.find(prompt) ?: return emptyList()
        val rawTargets = match.groupValues[1]
            .replace(TRAILING_CONTEXT_REGEX, "")
            .trim()
        if (rawTargets.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<String>()
        for (part in MUSCLE_SPLIT_REGEX.split(rawTargets)) {
            val clean = normalizeMuscleGroupLabel(part)
            if (clean.isNotBlank() && seen.add(clean.lowercase())) {
                results.add(clean)
            }
        }
        return results
    }

    fun buildRecommendationActions(card: AiActionCard.WorkoutConsultation): List<ConsultationRecommendationAction> {
        val seenMuscles = LinkedHashSet<String>()
        val targetMuscles = mutableListOf<String>()

        card.undertrainedMuscles.forEach { raw ->
            val clean = normalizeMuscleGroupLabel(raw)
            if (clean.isNotBlank() && seenMuscles.add(clean.lowercase())) {
                targetMuscles.add(clean)
            }
        }
        if (targetMuscles.isEmpty()) {
            extractMuscleGroupsFromPrompt(card.suggestedActionPrompt).forEach { muscle ->
                if (seenMuscles.add(muscle.lowercase())) {
                    targetMuscles.add(muscle)
                }
            }
        }

        val actions = targetMuscles.map { muscle ->
            ConsultationRecommendationAction(
                key = muscleActionKey(muscle),
                label = buildMuscleRecommendationButtonLabel(muscle),
                prompt = buildMuscleRecommendationPrompt(muscle),
                targetMuscleGroup = muscle
            )
        }.toMutableList()

        val suggested = card.suggestedActionPrompt?.trim()?.takeIf { it.isNotBlank() }
        if (suggested != null) {
            val isRecommendForPattern = RECOMMEND_PROMPT_REGEX.containsMatchIn(suggested)
            if (actions.isEmpty() || !isRecommendForPattern) {
                actions.add(
                    ConsultationRecommendationAction(
                        key = "prompt:$suggested",
                        label = suggested,
                        prompt = suggested,
                        targetMuscleGroup = null
                    )
                )
            }
        }
        return actions
    }

    fun extractMarkdownRecommendationActions(markdown: String): List<ConsultationRecommendationAction> {
        if (markdown.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        val actions = mutableListOf<ConsultationRecommendationAction>()
        var inCodeBlock = false
        for (rawLine in markdown.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock
                continue
            }
            if (inCodeBlock) continue
            for (match in RECOMMEND_PROMPT_REGEX.findAll(trimmed)) {
                val rawTargets = match.groupValues[1]
                    .replace(TRAILING_CONTEXT_REGEX, "")
                    .trim()
                if (rawTargets.isBlank()) continue
                for (part in MUSCLE_SPLIT_REGEX.split(rawTargets)) {
                    val clean = normalizeMuscleGroupLabel(part)
                    if (clean.isNotBlank() && seen.add(clean.lowercase())) {
                        actions.add(
                            ConsultationRecommendationAction(
                                key = muscleActionKey(clean),
                                label = buildMuscleRecommendationButtonLabel(clean),
                                prompt = buildMuscleRecommendationPrompt(clean),
                                targetMuscleGroup = clean
                            )
                        )
                    }
                }
            }
        }
        return actions
    }
}

@Composable
internal fun ConsultationRecommendationButton(
    label: String,
    loadingLabel: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val containerColor = when {
        isLoading -> appColors.accent.copy(alpha = 0.16f)
        !enabled -> appColors.surface.copy(alpha = 0.55f)
        isPressed -> appColors.accent.copy(alpha = 0.24f)
        isHovered -> appColors.accent.copy(alpha = 0.14f)
        else -> appColors.accent.copy(alpha = 0.06f)
    }
    val borderColor = when {
        isLoading -> appColors.accent
        !enabled -> appColors.border.copy(alpha = 0.55f)
        isPressed || isHovered -> appColors.accent
        else -> appColors.accent.copy(alpha = 0.8f)
    }
    val contentColor = when {
        isLoading -> appColors.accent
        !enabled -> appColors.secondaryText.copy(alpha = 0.7f)
        else -> appColors.accent
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .semantics { role = Role.Button }
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (isHovered || isPressed || isLoading) 1.5.dp else 1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
        } else {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isLoading) loadingLabel else label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

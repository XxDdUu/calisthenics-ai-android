package com.calisthenics.ai.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.calisthenics.ai.R
import com.calisthenics.ai.domain.model.FitnessGoal
import com.calisthenics.ai.domain.model.TrainingStyle
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.CardBackground
import com.calisthenics.ai.ui.theme.Elevated
import com.calisthenics.ai.ui.theme.Error
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText
import com.calisthenics.ai.ui.theme.SubtleBorder
import com.calisthenics.ai.ui.theme.Surface as AppSurface

@Composable
fun FitnessGoalsOnboardingScreen(
    viewModel: FitnessGoalsOnboardingViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToPlanDetails: (planId: Long, startDate: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.navEvents.collect { event ->
            when (event) {
                FitnessGoalsNavEvent.NavigateToHome -> onNavigateToHome()
                is FitnessGoalsNavEvent.NavigateToPlanDetails ->
                    onNavigateToPlanDetails(event.planId, event.startDate)
                FitnessGoalsNavEvent.NavigateToOnboarding -> Unit
            }
        }
    }

    FitnessGoalsOnboardingContent(
        uiState = uiState,
        onToggleGoal = viewModel::toggleGoal,
        onContinueGoals = viewModel::continueFromGoals,
        onBackToGoals = viewModel::backToGoalsSelection,
        onSelectTrainingStyle = viewModel::selectTrainingStyle,
        onContinueTrainingStyle = viewModel::submitTrainingStyleAndGeneratePlan,
        onSkipTrainingStyle = viewModel::skipTrainingStyleAndGeneratePlan,
        onSkip = viewModel::skipOnboarding,
        onRetry = viewModel::retryGeneration,
        onBackToSelection = viewModel::backToSelectionFromError
    )
}

@Composable
fun FitnessGoalsOnboardingContent(
    uiState: FitnessGoalsOnboardingUiState,
    onToggleGoal: (FitnessGoal) -> Unit,
    onContinueGoals: () -> Unit,
    onBackToGoals: () -> Unit = {},
    onSelectTrainingStyle: (TrainingStyle) -> Unit = {},
    onContinueTrainingStyle: () -> Unit = {},
    onSkipTrainingStyle: () -> Unit = {},
    onSkip: () -> Unit,
    onRetry: () -> Unit,
    onBackToSelection: () -> Unit
) {
    BackHandler(enabled = uiState.isGenerating) {
        // Prevent accidental navigation away while an automatic plan commit is in flight.
    }
    BackHandler(enabled = uiState.phase == FitnessGoalsOnboardingPhase.TRAINING_STYLE) {
        onBackToGoals()
    }
    BackHandler(enabled = uiState.phase == FitnessGoalsOnboardingPhase.ERROR) {
        onBackToSelection()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (uiState.phase) {
            FitnessGoalsOnboardingPhase.SELECTION -> {
                GoalSelectionContent(
                    selectedGoals = uiState.selectedGoals,
                    onToggleGoal = onToggleGoal,
                    onContinue = onContinueGoals,
                    onSkip = onSkip
                )
            }

            FitnessGoalsOnboardingPhase.TRAINING_STYLE -> {
                TrainingStyleSelectionContent(
                    selectedStyle = uiState.selectedTrainingStyle,
                    onSelectStyle = onSelectTrainingStyle,
                    onContinue = onContinueTrainingStyle,
                    onSkip = onSkipTrainingStyle,
                    onBack = onBackToGoals
                )
            }

            FitnessGoalsOnboardingPhase.GENERATING -> {
                GeneratingPlanLoadingContent(
                    selectedGoals = uiState.selectedGoals,
                    selectedTrainingStyle = uiState.selectedTrainingStyle
                )
            }

            FitnessGoalsOnboardingPhase.ERROR -> {
                val resolvedError = uiState.errorMessage
                    ?: uiState.errorResId?.let { stringResource(it) }
                    ?: stringResource(R.string.fitness_goals_error_title)
                GeneratingPlanErrorContent(
                    errorMessage = resolvedError,
                    selectedGoals = uiState.selectedGoals,
                    selectedTrainingStyle = uiState.selectedTrainingStyle,
                    onRetry = onRetry,
                    onEditSelection = onBackToSelection,
                    onSkip = onSkip
                )
            }
        }
    }
}

@Composable
private fun GoalSelectionContent(
    selectedGoals: List<FitnessGoal>,
    onToggleGoal: (FitnessGoal) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("fitness_goals_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.fitness_goals_skip),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = SecondaryText
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.fitness_goals_onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = PrimaryText
            )

            Text(
                text = stringResource(R.string.fitness_goals_onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )

            Spacer(modifier = Modifier.height(8.dp))

            FitnessGoal.entries.forEach { goal ->
                FitnessGoalOptionCard(
                    goal = goal,
                    isSelected = goal in selectedGoals,
                    onClick = { onToggleGoal(goal) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (selectedGoals.isNotEmpty()) {
            OnboardingContinueFooter(
                buttonTestTag = "fitness_goals_continue_button",
                onContinue = onContinue
            )
        }
    }
}

@Composable
private fun TrainingStyleSelectionContent(
    selectedStyle: TrainingStyle?,
    onSelectStyle: (TrainingStyle) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("training_style_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.training_style_back_content_desc),
                    tint = PrimaryText
                )
            }

            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("training_style_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.fitness_goals_skip),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = SecondaryText
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.training_style_onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = PrimaryText
            )

            Text(
                text = stringResource(R.string.training_style_onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )

            Spacer(modifier = Modifier.height(8.dp))

            TrainingStyle.entries.forEach { style ->
                TrainingStyleOptionCard(
                    trainingStyle = style,
                    isSelected = style == selectedStyle,
                    onClick = { onSelectStyle(style) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (selectedStyle != null) {
            OnboardingContinueFooter(
                buttonTestTag = "training_style_continue_button",
                onContinue = onContinue
            )
        }
    }
}

@Composable
private fun OnboardingContinueFooter(
    buttonTestTag: String,
    onContinue: () -> Unit
) {
    HorizontalDivider(color = SubtleBorder, thickness = 1.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag(buttonTestTag),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = LocalAppColors.current.onAccent
            )
        ) {
            Text(
                text = stringResource(R.string.fitness_goals_continue),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FitnessGoalOptionCard(
    goal: FitnessGoal,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    SelectablePreferenceCard(
        icon = goal.icon(),
        title = stringResource(goal.labelResId()),
        subtitle = null,
        isSelected = isSelected,
        accessibilityRole = Role.Checkbox,
        cardTestTag = "goal_card_${goal.apiValue}",
        onClick = onClick
    )
}

@Composable
private fun TrainingStyleOptionCard(
    trainingStyle: TrainingStyle,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    SelectablePreferenceCard(
        icon = trainingStyle.icon(),
        title = stringResource(trainingStyle.titleResId()),
        subtitle = stringResource(trainingStyle.descriptionResId()),
        isSelected = isSelected,
        accessibilityRole = Role.RadioButton,
        cardTestTag = "training_style_card_${trainingStyle.apiValue}",
        onClick = onClick
    )
}

@Composable
private fun SelectablePreferenceCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    accessibilityRole: Role,
    cardTestTag: String,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) Accent.copy(alpha = 0.14f) else CardBackground,
        label = "preferenceCardContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) Accent else Border,
        label = "preferenceCardBorder"
    )
    val iconBgColor by animateColorAsState(
        targetValue = if (isSelected) Accent.copy(alpha = 0.20f) else Elevated,
        label = "preferenceIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) Accent else SecondaryText,
        label = "preferenceIconTint"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
            .semantics {
                selected = isSelected
                role = accessibilityRole
            },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = PrimaryText
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Icon(
                imageVector = if (isSelected) {
                    Icons.Filled.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (isSelected) Accent else SecondaryText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun GeneratingPlanLoadingContent(
    selectedGoals: List<FitnessGoal>,
    selectedTrainingStyle: TrainingStyle?
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fitness_goals_loading_card"),
            shape = RoundedCornerShape(24.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, Border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Accent,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.fitness_goals_generating_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.fitness_goals_generating_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )

                SelectedPreferencesChips(
                    selectedGoals = selectedGoals,
                    selectedTrainingStyle = selectedTrainingStyle
                )
            }
        }
    }
}

@Composable
private fun GeneratingPlanErrorContent(
    errorMessage: String,
    selectedGoals: List<FitnessGoal>,
    selectedTrainingStyle: TrainingStyle?,
    onRetry: () -> Unit,
    onEditSelection: () -> Unit,
    onSkip: () -> Unit
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fitness_goals_error_card"),
            shape = RoundedCornerShape(24.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, Border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Error.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = Error,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.fitness_goals_error_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )

                SelectedPreferencesChips(
                    selectedGoals = selectedGoals,
                    selectedTrainingStyle = selectedTrainingStyle
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("fitness_goals_retry_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = LocalAppColors.current.onAccent
                    )
                ) {
                    Text(
                        text = stringResource(R.string.fitness_goals_retry),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onEditSelection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("fitness_goals_edit_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Border)
                ) {
                    Text(
                        text = stringResource(R.string.fitness_goals_change_selection),
                        style = MaterialTheme.typography.labelLarge,
                        color = PrimaryText
                    )
                }

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("fitness_goals_error_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.fitness_goals_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = SecondaryText
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedPreferencesChips(
    selectedGoals: List<FitnessGoal>,
    selectedTrainingStyle: TrainingStyle?
) {
    if (selectedGoals.isEmpty() && selectedTrainingStyle == null) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        selectedGoals.forEach { goal ->
            PreferenceSummaryChip(text = stringResource(goal.labelResId()))
        }
        selectedTrainingStyle?.let { style ->
            PreferenceSummaryChip(text = stringResource(style.titleResId()))
        }
    }
}

@Composable
private fun PreferenceSummaryChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Elevated,
        border = BorderStroke(1.dp, Border)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@StringRes
private fun FitnessGoal.labelResId(): Int = when (this) {
    FitnessGoal.BUILD_MUSCLE_STRENGTH -> R.string.fitness_goal_build_muscle_strength
    FitnessGoal.LEARN_CALISTHENICS_SKILLS -> R.string.fitness_goal_learn_calisthenics_skills
    FitnessGoal.DEVELOP_GLUTES_LOWER_BODY -> R.string.fitness_goal_develop_glutes_lower_body
    FitnessGoal.IMPROVE_FLEXIBILITY -> R.string.fitness_goal_improve_flexibility
    FitnessGoal.LOSE_FAT_CONDITIONING -> R.string.fitness_goal_lose_fat_conditioning
    FitnessGoal.IMPROVE_GENERAL_FITNESS -> R.string.fitness_goal_improve_general_fitness
}

private fun FitnessGoal.icon(): ImageVector = when (this) {
    FitnessGoal.BUILD_MUSCLE_STRENGTH -> Icons.Outlined.FitnessCenter
    FitnessGoal.LEARN_CALISTHENICS_SKILLS -> Icons.Outlined.AutoAwesome
    FitnessGoal.DEVELOP_GLUTES_LOWER_BODY -> Icons.AutoMirrored.Outlined.DirectionsRun
    FitnessGoal.IMPROVE_FLEXIBILITY -> Icons.Outlined.SelfImprovement
    FitnessGoal.LOSE_FAT_CONDITIONING -> Icons.Outlined.LocalFireDepartment
    FitnessGoal.IMPROVE_GENERAL_FITNESS -> Icons.Outlined.FavoriteBorder
}

@StringRes
private fun TrainingStyle.titleResId(): Int = when (this) {
    TrainingStyle.CALISTHENICS -> R.string.training_style_calisthenics_title
    TrainingStyle.GYM -> R.string.training_style_gym_title
    TrainingStyle.HYBRID -> R.string.training_style_hybrid_title
}

@StringRes
private fun TrainingStyle.descriptionResId(): Int = when (this) {
    TrainingStyle.CALISTHENICS -> R.string.training_style_calisthenics_desc
    TrainingStyle.GYM -> R.string.training_style_gym_desc
    TrainingStyle.HYBRID -> R.string.training_style_hybrid_desc
}

private fun TrainingStyle.icon(): ImageVector = when (this) {
    TrainingStyle.CALISTHENICS -> Icons.Outlined.AccessibilityNew
    TrainingStyle.GYM -> Icons.Outlined.FitnessCenter
    TrainingStyle.HYBRID -> Icons.Outlined.SyncAlt
}

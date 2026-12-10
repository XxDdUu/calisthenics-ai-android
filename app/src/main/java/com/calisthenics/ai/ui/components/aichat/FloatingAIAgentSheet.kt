package com.calisthenics.ai.ui.components.aichat

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calisthenics.ai.R
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiAgentAction
import com.calisthenics.ai.ui.chat.ai.AiChatComposerSection
import com.calisthenics.ai.ui.chat.ai.AiChatHistorySheetHost
import com.calisthenics.ai.ui.chat.ai.AiChatMessageStreamContent
import com.calisthenics.ai.ui.chat.ai.AiChatViewModel
import com.calisthenics.ai.ui.components.PillBadge
import com.calisthenics.ai.ui.theme.Accent
import com.calisthenics.ai.ui.theme.Border
import com.calisthenics.ai.ui.theme.Ink
import com.calisthenics.ai.ui.theme.LocalAppColors
import com.calisthenics.ai.ui.theme.PrimaryText
import com.calisthenics.ai.ui.theme.SecondaryText

/**
 * Expandable floating AI Assistant overlay sheet/panel.
 *
 * Reuses the existing [AiChatViewModel] and [AiChatMessageStreamContent] / [AiChatComposerSection]
 * without navigating away from the user's current screen or duplicating AI assistant logic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingAIAgentOverlay(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    viewModel: AiChatViewModel,
    draftPrompt: String,
    onDraftPromptChange: (String) -> Unit,
    onViewPrsClick: () -> Unit,
    onViewPlansClick: () -> Unit,
    onViewProfileClick: () -> Unit,
    onOpenDeloadPreview: (Long) -> Unit,
    onOpenRecoveryDashboard: () -> Unit,
    onNavigateToAppDestination: (AiActionCard.AppNavigation) -> Unit = {},
    onExecuteAgentAction: (AiAgentAction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    // Refresh conversation list silently when opened, and load latest if none loaded yet
    LaunchedEffect(isOpen) {
        if (isOpen) {
            viewModel.loadAllConversations()
            if (state.currentConversationId == null && state.messages.isEmpty() && !state.isLoading) {
                viewModel.loadConversation(null)
            }
        }
    }

    // Intercept system back button to dismiss the panel cleanly before NavHost pops routes
    BackHandler(enabled = isOpen && !state.isHistorySheetOpen) {
        onDismiss()
    }

    val appColors = LocalAppColors.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isWideScreen = configuration.screenWidthDp >= 600
    val useAnchoredSidePanel = (isLandscape || isWideScreen) && !isExpanded
    val isImeVisible = WindowInsets.isImeVisible

    val targetHeightFraction = when {
        isExpanded || isImeVisible -> 0.96f
        isLandscape -> 0.90f
        else -> 0.78f
    }

    if (isOpen) {
        Box(modifier = modifier.fillMaxSize()) {
            // Scrim backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (appColors.isDark) 0.54f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            // Expandable floating assistant sheet
            Box(
                modifier = Modifier
                    .align(if (useAnchoredSidePanel) Alignment.BottomEnd else Alignment.BottomCenter)
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(end = if (useAnchoredSidePanel) 16.dp else 0.dp)
            ) {
                val panelShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                var dragAccumulator by remember { mutableFloatStateOf(0f) }

                Surface(
                    shape = panelShape,
                    color = Ink,
                    contentColor = PrimaryText,
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier
                        .then(
                            if (useAnchoredSidePanel) {
                                Modifier
                                    .widthIn(max = 460.dp)
                                    .fillMaxWidth(0.64f)
                            } else {
                                Modifier
                                    .widthIn(max = 640.dp)
                                    .fillMaxWidth()
                            }
                        )
                        .fillMaxHeight(targetHeightFraction)
                    .shadow(
                        elevation = if (appColors.isDark) 20.dp else 14.dp,
                        shape = panelShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("floating_ai_agent_panel")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Drag handle + Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(appColors.surface)
                            .pointerInput(isExpanded) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccumulator = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccumulator += dragAmount
                                    },
                                    onDragEnd = {
                                        when {
                                            dragAccumulator < -72f && !isExpanded -> isExpanded = true
                                            dragAccumulator > 72f && isExpanded -> isExpanded = false
                                            dragAccumulator > 96f && !isExpanded -> onDismiss()
                                        }
                                        dragAccumulator = 0f
                                    }
                                )
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isExpanded = !isExpanded }
                                .padding(top = 10.dp, bottom = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(appColors.strongBorder)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = appColors.onAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "AI Assistant",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        PillBadge("AI Coach", isAccent = true)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Accent)
                                        )
                                        Text(
                                            text = "Online • Ready to assist",
                                            fontSize = 11.sp,
                                            color = SecondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.startNewConversation() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.floating_ai_new_chat),
                                        tint = PrimaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.openHistorySheet() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = stringResource(R.string.floating_ai_history),
                                        tint = PrimaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { isExpanded = !isExpanded },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) {
                                            Icons.Default.CloseFullscreen
                                        } else {
                                            Icons.Default.OpenInFull
                                        },
                                        contentDescription = stringResource(
                                            if (isExpanded) {
                                                R.string.floating_ai_panel_collapse
                                            } else {
                                                R.string.floating_ai_panel_expand
                                            }
                                        ),
                                        tint = PrimaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("floating_ai_agent_panel_close")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.floating_ai_panel_close),
                                        tint = PrimaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Border, thickness = 1.dp)
                    }

                    // Shared AI conversation body
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AiChatMessageStreamContent(
                            state = state,
                            viewModel = viewModel,
                            onViewPrsClick = {
                                onDismiss()
                                onViewPrsClick()
                            },
                            onViewPlansClick = {
                                onDismiss()
                                onViewPlansClick()
                            },
                            onViewProfileClick = {
                                onDismiss()
                                onViewProfileClick()
                            },
                            onOpenDeloadPreview = { adjustmentId ->
                                onDismiss()
                                onOpenDeloadPreview(adjustmentId)
                            },
                            onOpenRecoveryDashboard = {
                                onDismiss()
                                onOpenRecoveryDashboard()
                            },
                            onNavigateToAppDestination = { card ->
                                onDismiss()
                                onNavigateToAppDestination(card)
                            },
                            onExecuteAgentAction = { action ->
                                onExecuteAgentAction(action)
                            }
                        )
                    }

                    // Shared AI composer bar (handles IME & navigation bar insets)
                    AiChatComposerSection(
                        state = state,
                        inputText = draftPrompt,
                        onInputTextChange = onDraftPromptChange,
                        onSend = { text -> viewModel.sendMessage(text) }
                    )
                }
            }
        }
        }
    }

    if (isOpen) {
        AiChatHistorySheetHost(
            state = state,
            viewModel = viewModel
        )
    }
}

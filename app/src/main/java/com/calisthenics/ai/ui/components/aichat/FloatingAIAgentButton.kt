package com.calisthenics.ai.ui.components.aichat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.calisthenics.ai.R
import com.calisthenics.ai.ui.theme.LocalAppColors

object FloatingAIAgentDefaults {
    val ButtonSize = 52.dp
    val HaloSize = 62.dp
    val HorizontalMargin = 16.dp
    val BottomMarginAboveBottomBar = 90.dp
    val BottomMarginAboveScreenFab = 88.dp
    val BottomMarginDefault = 20.dp
    val MinimizedWorkoutBubbleExtraOffset = 48.dp
    val ExpandedWorkoutBubbleExtraOffset = 168.dp

    private val routesWithBottomRightFab = setOf(
        "recovery",
        "personal_records"
    )

    /**
     * Determines whether the independent Floating AI Agent Button should be displayed
     * on the given [currentRoute].
     *
     * Visible across main authenticated application screens while staying hidden on
     * unauthenticated/onboarding flows, active camera/workout capture screens, 1:1 message
     * threads (which have a bottom-right send button), and dedicated full-screen AI routes.
     */
    fun shouldShowButton(
        currentRoute: String?,
        isAuthenticated: Boolean
    ): Boolean {
        if (!isAuthenticated || currentRoute.isNullOrBlank()) return false

        if (currentRoute == "splash" ||
            currentRoute == "auth" ||
            currentRoute.startsWith("auth?") ||
            currentRoute.startsWith("auth/") ||
            currentRoute.startsWith("password_reset") ||
            currentRoute == "authenticated_entry" ||
            currentRoute.startsWith("onboarding") ||
            currentRoute == "switch_account"
        ) {
            return false
        }

        if (currentRoute.startsWith("ai_chat") ||
            currentRoute.startsWith("ai_workout_planner") ||
            currentRoute == "admin/ai-agent"
        ) {
            return false
        }

        if (currentRoute.startsWith("workout_session") ||
            currentRoute.startsWith("workout_summary") ||
            currentRoute.startsWith("live_analysis/") ||
            currentRoute.startsWith("chat/") ||
            currentRoute.startsWith("recovery/deload/")
        ) {
            return false
        }

        return true
    }

    /**
     * Computes bottom padding (above system navigation insets) so the floating AI icon
     * sits cleanly above the FloatingBottomBar, screen-level FABs, and active workout bubbles.
     */
    fun resolveBottomPadding(
        showBottomBar: Boolean,
        currentRoute: String?,
        isWorkoutBubbleVisible: Boolean = false,
        isWorkoutBubbleMinimized: Boolean = true
    ): Dp {
        val basePadding = when {
            showBottomBar -> BottomMarginAboveBottomBar
            currentRoute in routesWithBottomRightFab -> BottomMarginAboveScreenFab
            else -> BottomMarginDefault
        }
        val bubbleClearance = when {
            !isWorkoutBubbleVisible -> 0.dp
            isWorkoutBubbleMinimized -> MinimizedWorkoutBubbleExtraOffset
            else -> ExpandedWorkoutBubbleExtraOffset
        }
        return basePadding + bubbleClearance
    }
}

/**
 * Independent circular Floating AI Agent Button rendered in the root overlay container.
 *
 * Completely decoupled from [com.calisthenics.ai.ui.navigation.FloatingBottomBar]:
 * - Respects navigation bar and horizontal cutout insets across portrait and landscape.
 * - Uses SKY [LocalAppColors] tokens for native dark and light theme styling.
 * - Features a subtle, non-distracting ambient pulse ring and press feedback.
 */
@Composable
fun FloatingAIAgentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    bottomPadding: Dp = FloatingAIAgentDefaults.BottomMarginAboveBottomBar,
    horizontalMargin: Dp = FloatingAIAgentDefaults.HorizontalMargin,
    contentDescription: String = stringResource(R.string.floating_ai_agent_content_desc)
) {
    val density = LocalDensity.current
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0

    if (visible && !isKeyboardVisible) {
        val appColors = LocalAppColors.current
        val interactionSource = remember { MutableInteractionSource() }

        val buttonBrush = Brush.linearGradient(
            colors = listOf(
                appColors.accentHover,
                appColors.accent
            )
        )
        val borderBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (appColors.isDark) 0.45f else 0.60f),
                appColors.strongBorder.copy(alpha = 0.25f)
            )
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                )
                .padding(end = horizontalMargin, bottom = bottomPadding)
                .size(FloatingAIAgentDefaults.HaloSize)
        ) {
            // Main circular floating button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(FloatingAIAgentDefaults.ButtonSize)
                    .shadow(
                        elevation = if (appColors.isDark) 10.dp else 8.dp,
                        shape = CircleShape,
                        spotColor = if (appColors.isDark) {
                            appColors.accent.copy(alpha = 0.42f)
                        } else {
                            Color.Black.copy(alpha = 0.22f)
                        },
                        ambientColor = Color.Black.copy(alpha = if (appColors.isDark) 0.28f else 0.12f)
                    )
                    .clip(CircleShape)
                    .background(brush = buttonBrush, shape = CircleShape)
                    .border(BorderStroke(1.2.dp, borderBrush), CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .semantics {
                        this.role = Role.Button
                        this.contentDescription = contentDescription
                    }
                    .testTag("floating_ai_agent_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = appColors.onAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

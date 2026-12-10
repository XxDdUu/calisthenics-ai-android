package com.calisthenics.ai.ui.components.aichat

import androidx.compose.ui.unit.dp
import com.calisthenics.ai.ui.navigation.Screen
import com.calisthenics.ai.ui.navigation.visibleBottomNavigationScreens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingAIAgentButtonTest {

    @Test
    fun bottomNavigationStructureRemainsUnmodifiedAndIndependent() {
        val userScreens = visibleBottomNavigationScreens(null)
        assertEquals(
            listOf(
                Screen.Home,
                Screen.Training,
                Screen.Analysis,
                Screen.Coach,
                Screen.Chat,
                Screen.Profile
            ),
            userScreens
        )
        assertFalse(userScreens.any { it.route.startsWith("ai_chat") })
    }

    @Test
    fun shouldShowButtonAcrossMainAuthenticatedScreens() {
        val mainRoutes = listOf(
            Screen.Home.route,
            Screen.Training.route,
            Screen.Analysis.route,
            Screen.Coach.route,
            Screen.Chat.route,
            Screen.Profile.route,
            Screen.Recovery.route,
            Screen.ExerciseTrees.route,
            Screen.TrainingAnalytics.route,
            Screen.PersonalRecords.route,
            Screen.BodyMetrics.route,
            Screen.Notifications.route,
            Screen.Settings.route,
            "workout_plan_details/12/MONDAY"
        )

        mainRoutes.forEach { route ->
            assertTrue(
                "Expected floating AI button visible on route: $route",
                FloatingAIAgentDefaults.shouldShowButton(
                    currentRoute = route,
                    isAuthenticated = true
                )
            )
        }
    }

    @Test
    fun shouldHideButtonWhenUnauthenticatedOrOnExcludedRoutes() {
        assertFalse(
            FloatingAIAgentDefaults.shouldShowButton(
                currentRoute = Screen.Home.route,
                isAuthenticated = false
            )
        )
        assertFalse(
            FloatingAIAgentDefaults.shouldShowButton(
                currentRoute = null,
                isAuthenticated = true
            )
        )

        val excludedRoutes = listOf(
            Screen.Splash.route,
            Screen.Auth.route,
            "auth?resetSuccess=true&isAddingAccount=false",
            Screen.VerifyRegisterOtp.route,
            Screen.ForgotPassword.route,
            Screen.AuthenticatedEntry.route,
            Screen.FitnessGoalsOnboarding.route,
            Screen.SwitchAccount.route,
            Screen.AiChat.route,
            "ai_chat",
            Screen.AiWorkoutPlanner.route,
            Screen.AdminAiAgent.route,
            "workout_session/plan/2026-12-04/1/2",
            "workout_summary/42",
            "live_analysis/push_up",
            "chat/99?otherUserName=Coach",
            "recovery/deload/7"
        )

        excludedRoutes.forEach { route ->
            assertFalse(
                "Expected floating AI button hidden on route: $route",
                FloatingAIAgentDefaults.shouldShowButton(
                    currentRoute = route,
                    isAuthenticated = true
                )
            )
        }
    }

    @Test
    fun resolveBottomPaddingAvoidsBottomBarScreenFabsAndWorkoutBubble() {
        // Above FloatingBottomBar on top-level tabs
        assertEquals(
            90.dp,
            FloatingAIAgentDefaults.resolveBottomPadding(
                showBottomBar = true,
                currentRoute = Screen.Home.route
            )
        )

        // Above screen-level FABs on Recovery & PersonalRecords
        assertEquals(
            88.dp,
            FloatingAIAgentDefaults.resolveBottomPadding(
                showBottomBar = false,
                currentRoute = Screen.Recovery.route
            )
        )
        assertEquals(
            88.dp,
            FloatingAIAgentDefaults.resolveBottomPadding(
                showBottomBar = false,
                currentRoute = Screen.PersonalRecords.route
            )
        )

        // Standard spacing on secondary screens without bottom bar or FAB
        assertEquals(
            20.dp,
            FloatingAIAgentDefaults.resolveBottomPadding(
                showBottomBar = false,
                currentRoute = Screen.TrainingAnalytics.route
            )
        )

        // Extra clearance when UnfinishedWorkoutBubble is visible (minimized vs expanded)
        assertEquals(
            138.dp,
            FloatingAIAgentDefaults.resolveBottomPadding(
                showBottomBar = true,
                currentRoute = Screen.Home.route,
                isWorkoutBubbleVisible = true,
                isWorkoutBubbleMinimized = true
            )
        )
        assertEquals(
            258.dp,
            FloatingAIAgentDefaults.resolveBottomPadding(
                showBottomBar = true,
                currentRoute = Screen.Home.route,
                isWorkoutBubbleVisible = true,
                isWorkoutBubbleMinimized = false
            )
        )
    }
}

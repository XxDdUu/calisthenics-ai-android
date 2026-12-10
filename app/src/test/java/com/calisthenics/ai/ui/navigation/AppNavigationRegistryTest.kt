package com.calisthenics.ai.ui.navigation

import com.calisthenics.ai.data.mapper.parseActionCard
import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.remote.dto.AiAgentActionDto
import com.calisthenics.ai.data.remote.dto.AiMessageDto
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiAgentAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationRegistryTest {

    @Test
    fun resolvesLiveAnalysisWithExerciseParameterAndSpecificVariations() {
        val planche = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Planche"))
        assertEquals("live_analysis/PLANCHE", (planche as AppNavigationResolution.Allowed).route)

        val fullPlanche = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Full Planche"))
        assertEquals("live_analysis/PLANCHE", (fullPlanche as AppNavigationResolution.Allowed).route)

        val straddlePlanche = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Straddle Planche"))
        assertEquals("live_analysis/PLANCHE", (straddlePlanche as AppNavigationResolution.Allowed).route)

        val frontLever = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Front Lever"))
        assertEquals("live_analysis/FRONT_LEVER", (frontLever as AppNavigationResolution.Allowed).route)

        val pullUps = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Pull-ups"))
        assertEquals("live_analysis/PULL_UP", (pullUps as AppNavigationResolution.Allowed).route)

        // Regression: Dips must resolve to DIPS (matching LiveAnalysisViewModel.DEFAULT_LIVE_EXERCISES)
        val dips = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Dips"))
        assertEquals("live_analysis/DIPS", (dips as AppNavigationResolution.Allowed).route)

        // Regression: longer alias "Pike Push-ups" must beat shorter "push-up"
        val pikePushUps = AppNavigationRegistry.resolve("LIVE_ANALYSIS", mapOf("exercise" to "Pike Push-ups"))
        assertEquals("live_analysis/PIKE_PUSH_UP", (pikePushUps as AppNavigationResolution.Allowed).route)
    }

    @Test
    fun resolvesLiveAnalysisWithoutOrUnknownExerciseToExerciseSelectionFallback() {
        val emptyParam = AppNavigationRegistry.resolve(
            destinationIdRaw = "LIVE_ANALYSIS",
            parameters = emptyMap(),
            isAuthenticated = true,
            isOnline = true
        )
        assertTrue(emptyParam is AppNavigationResolution.Allowed)
        assertEquals(Screen.ExerciseSelection.route, (emptyParam as AppNavigationResolution.Allowed).route)

        // Never selects an unrelated exercise for an unrecognized name
        val unknownExercise = AppNavigationRegistry.resolve(
            destinationIdRaw = "LIVE_ANALYSIS",
            parameters = mapOf("exercise" to "Dragon Flag"),
            isAuthenticated = true,
            isOnline = true
        )
        assertTrue(unknownExercise is AppNavigationResolution.Allowed)
        assertEquals(Screen.ExerciseSelection.route, (unknownExercise as AppNavigationResolution.Allowed).route)
    }

    @Test
    fun resolvesStructuredAgentActionAndRejectsUnsupportedTypes() {
        val validAction = AiAgentAction(
            type = "NAVIGATE",
            destination = "LIVE_ANALYSIS",
            parameters = mapOf("exercise" to "Planche"),
            label = "Open Planche Live Analysis",
            description = "Start real-time Planche analysis."
        )
        val resolved = AppNavigationRegistry.resolveAction(validAction, isAuthenticated = true, isOnline = true)
        assertTrue(resolved is AppNavigationResolution.Allowed)
        assertEquals("live_analysis/PLANCHE", (resolved as AppNavigationResolution.Allowed).route)

        val invalidType = validAction.copy(type = "EXECUTE_SHELL")
        assertTrue(AppNavigationRegistry.resolveAction(invalidType) is AppNavigationResolution.Unavailable)

        val unregisteredDestination = validAction.copy(destination = "ADMIN_SECRET")
        assertTrue(AppNavigationRegistry.resolveAction(unregisteredDestination) is AppNavigationResolution.Unavailable)
    }

    @Test
    fun resolvesWorkoutPlannerWithExerciseAndDifficultyParameters() {
        val result = AppNavigationRegistry.resolve(
            destinationIdRaw = "WORKOUT_PLANNER",
            parameters = mapOf("exercise" to "Front Lever", "difficulty" to "Beginner"),
            isAuthenticated = true,
            isOnline = true
        )
        assertTrue(result is AppNavigationResolution.Allowed)
        val route = (result as AppNavigationResolution.Allowed).route
        assertTrue(route.startsWith("ai_workout_planner?"))
        assertTrue(route.contains("initialDifficulty=BEGINNER"))
        assertTrue(route.contains("initialPrompt="))
    }

    @Test
    fun resolvesAllRegisteredDestinationsAndTopLevelFlags() {
        val history = AppNavigationRegistry.resolve("WORKOUT_HISTORY") as AppNavigationResolution.Allowed
        assertEquals(Screen.WorkoutHistory.route, history.route)
        assertFalse(history.isTopLevelTab)

        val recovery = AppNavigationRegistry.resolve("RECOVERY_DASHBOARD") as AppNavigationResolution.Allowed
        assertEquals(Screen.Recovery.route, recovery.route)

        val progress = AppNavigationRegistry.resolve("PROGRESS_DASHBOARD") as AppNavigationResolution.Allowed
        assertEquals(Screen.TrainingAnalytics.route, progress.route)

        val coaches = AppNavigationRegistry.resolve("DISCOVER_COACHES") as AppNavigationResolution.Allowed
        assertEquals(Screen.Coach.route, coaches.route)
        assertTrue(coaches.isTopLevelTab)

        val profile = AppNavigationRegistry.resolve("PROFILE") as AppNavigationResolution.Allowed
        assertEquals(Screen.Profile.route, profile.route)
        assertTrue(profile.isTopLevelTab)

        val aiCoach = AppNavigationRegistry.resolve("AI_COACH") as AppNavigationResolution.Allowed
        assertEquals("ai_chat", aiCoach.route)
    }

    @Test
    fun rejectsUnregisteredRoutesUnauthenticatedUsersAndOfflineRestrictedFeatures() {
        val invalid = AppNavigationRegistry.resolve("admin/hack_route", isAuthenticated = true, isOnline = true)
        assertTrue(invalid is AppNavigationResolution.Unavailable)

        val unauth = AppNavigationRegistry.resolve("RECOVERY_DASHBOARD", isAuthenticated = false, isOnline = true)
        assertTrue(unauth is AppNavigationResolution.Unavailable)

        val offlinePlanner = AppNavigationRegistry.resolve("WORKOUT_PLANNER", isAuthenticated = true, isOnline = false)
        assertTrue(offlinePlanner is AppNavigationResolution.Unavailable)

        // Offline-capable screens remain allowed
        val offlineHistory = AppNavigationRegistry.resolve("WORKOUT_HISTORY", isAuthenticated = true, isOnline = false)
        assertTrue(offlineHistory is AppNavigationResolution.Allowed)
    }

    @Test
    fun mapsTopLevelActionsAndMetadataFallbacksIntoAiMessageActions() {
        val dtoWithTopLevelActions = AiMessageDto(
            id = 1L,
            conversationId = 10L,
            role = "assistant",
            content = "Sure! Let's analyze your Planche performance in real time.",
            intent = "APP_NAVIGATION",
            metadata = null,
            actions = listOf(
                AiAgentActionDto(
                    type = "NAVIGATE",
                    destination = "LIVE_ANALYSIS",
                    parameters = mapOf("exercise" to "Planche"),
                    label = "Open Planche Live Analysis",
                    description = "Start real-time Planche analysis."
                ),
                AiAgentActionDto(
                    type = "NAVIGATE",
                    destination = "PROGRESS_DASHBOARD",
                    parameters = emptyMap(),
                    label = "Open Progress Dashboard",
                    description = "Review your training trends."
                )
            )
        )
        val domainMulti = dtoWithTopLevelActions.toDomain()
        assertEquals(2, domainMulti.actions.size)
        assertEquals("LIVE_ANALYSIS", domainMulti.actions[0].destination)
        assertEquals("Planche", domainMulti.actions[0].parameters["exercise"])
        assertEquals("PROGRESS_DASHBOARD", domainMulti.actions[1].destination)

        val metadataWithActionsJson = """
            {
              "type": "APP_NAVIGATION",
              "destination": "LIVE_ANALYSIS",
              "parameters": { "exercise": "Pull-ups" },
              "title": "Live Analysis",
              "description": "Start real-time Pull-ups analysis.",
              "actionLabel": "Open Pull-ups Live Analysis",
              "actions": [
                {
                  "type": "NAVIGATE",
                  "destination": "LIVE_ANALYSIS",
                  "parameters": { "exercise": "Pull-ups" },
                  "label": "Open Pull-ups Live Analysis",
                  "description": "Start real-time Pull-ups analysis."
                }
              ]
            }
        """.trimIndent()
        val domainFromMetadata = AiMessageDto(
            id = 2L,
            conversationId = 10L,
            role = "assistant",
            content = "Ready to analyze Pull-ups.",
            intent = "APP_NAVIGATION",
            metadata = metadataWithActionsJson,
            actions = null
        ).toDomain()
        assertEquals(1, domainFromMetadata.actions.size)
        assertEquals("Pull-ups", domainFromMetadata.actions[0].parameters["exercise"])

        val conversational = AiMessageDto(
            id = 3L,
            conversationId = 10L,
            role = "assistant",
            content = "Your Planche hold improved from 10s to 12s this month.",
            intent = "PROGRESS_ANALYSIS",
            metadata = null,
            actions = emptyList()
        ).toDomain()
        assertTrue(conversational.actions.isEmpty())
    }

    @Test
    fun parsesAppNavigationMetadataCardCorrectly() {
        val json = """
            {
              "type": "APP_NAVIGATION",
              "destination": "LIVE_ANALYSIS",
              "parameters": { "exercise": "Planche" },
              "title": "Live Analysis",
              "description": "Planche · Real-time movement analysis",
              "actionLabel": "Open Planche Live Analysis"
            }
        """.trimIndent()

        val card = parseActionCard(json)
        assertTrue(card is AiActionCard.AppNavigation)
        val nav = card as AiActionCard.AppNavigation
        assertEquals("LIVE_ANALYSIS", nav.destinationId)
        assertEquals("Planche", nav.parameters["exercise"])
        assertEquals("Open Planche Live Analysis", nav.actionLabel)
    }
}

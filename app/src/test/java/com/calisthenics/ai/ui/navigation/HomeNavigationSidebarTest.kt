package com.calisthenics.ai.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeNavigationSidebarTest {

    @Test
    fun standardUserSidebarIncludesAllMajorNonAdminDestinationsWithoutDuplicates() {
        val destinations = buildHomeSidebarDestinations(isAdmin = false, coachingBadgeCount = 4)

        val routes = destinations.map { it.route }
        assertEquals(routes.distinct().size, routes.size)

        assertTrue(routes.contains(Screen.Home.route))
        assertTrue(routes.contains(Screen.Training.route))
        assertTrue(routes.contains(Screen.ExerciseTrees.route))
        assertTrue(routes.contains(Screen.WorkoutHistory.route))
        assertTrue(routes.contains(Screen.PersonalRecords.route))
        assertTrue(routes.contains(Screen.BodyMetrics.route))
        assertTrue(routes.contains(Screen.Analysis.route))
        assertTrue(routes.contains(Screen.LiveAnalysis.createRoute("SQUAT")))
        assertTrue(routes.contains(Screen.LiveAnalysisHistory.route))
        assertTrue(routes.contains(Screen.AiWorkoutPlanner.createRoute()))
        assertTrue(routes.contains(Screen.TrainingAnalytics.route))
        assertTrue(routes.contains(Screen.AiChat.createRoute()))
        assertTrue(routes.contains(Screen.Coach.route))
        assertTrue(routes.contains(Screen.Chat.route))
        assertTrue(routes.contains(Screen.Notifications.route))
        assertTrue(routes.contains(Screen.Profile.route))
        assertTrue(routes.contains(Screen.Settings.route))
        assertTrue(routes.contains(Screen.SwitchAccount.route))
        assertFalse(routes.contains(Screen.AdminDashboard.route))

        val coachItem = destinations.first { it.route == Screen.Coach.route }
        assertEquals(4, coachItem.badgeCount)
    }

    @Test
    fun adminUserSidebarIncludesAdminConsoleDestination() {
        val destinations = buildHomeSidebarDestinations(isAdmin = true)

        assertTrue(destinations.any { it.route == Screen.AdminDashboard.route && it.section == SidebarSection.ADMIN })
    }
}

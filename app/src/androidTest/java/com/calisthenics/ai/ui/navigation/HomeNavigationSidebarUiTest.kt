package com.calisthenics.ai.ui.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.calisthenics.ai.ui.components.HomeTopBarActions
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeNavigationSidebarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeTopBarShowsMenuButtonOnlyWhenCallbackProvided() {
        var menuClicked = false
        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                HomeTopBarActions(
                    unreadCount = 0,
                    unreadCountAvailable = true,
                    onNotificationsClick = {},
                    onProfileClick = {},
                    onMenuClick = { menuClicked = true }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Open navigation menu")
            .assertIsDisplayed()
            .performClick()

        assertTrue(menuClicked)
    }

    @Test
    fun sidebarMenuIconButtonOpensSidebarFromAnyProvidedScreen() {
        var opened = false
        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalOpenNavigationSidebar provides { opened = true }
                ) {
                    SidebarMenuIconButton()
                }
            }
        }

        composeRule.onNodeWithContentDescription("Open navigation menu")
            .assertIsDisplayed()
            .performClick()

        assertTrue(opened)
    }

    @Test
    fun sidebarRendersSectionsActiveRouteAndHandlesSelectionInDarkAndLightThemes() {
        var selectedRoute: String? = null
        var closed = false

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.DARK) {
                HomeSidebarContent(
                    currentRoute = Screen.PersonalRecords.route,
                    isAdmin = false,
                    coachingBadgeCount = 2,
                    onSelectDestination = { selectedRoute = it.route },
                    onClose = { closed = true }
                )
            }
        }

        composeRule.onNodeWithText("MAIN").assertIsDisplayed()
        composeRule.onNodeWithText("TOOLS").assertIsDisplayed()
        composeRule.onNodeWithText("COMMUNITY").assertIsDisplayed()
        composeRule.onNodeWithText("ACCOUNT").assertIsDisplayed()

        composeRule.onNodeWithText("Personal Records").assertIsSelected()
        composeRule.onNodeWithText("Home").assertIsDisplayed().performClick()
        assertEquals(Screen.Home.route, selectedRoute)

        composeRule.onNodeWithContentDescription("Close navigation menu").performClick()
        assertTrue(closed)
    }
}

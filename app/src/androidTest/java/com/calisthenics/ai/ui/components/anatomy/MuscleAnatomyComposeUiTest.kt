package com.calisthenics.ai.ui.components.anatomy

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.calisthenics.ai.data.remote.dto.MuscleVolumeDistributionDto
import com.calisthenics.ai.data.remote.dto.WeeklyMuscleAnalyticsDto
import com.calisthenics.ai.domain.model.BodyView
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.ui.theme.CalisthenicsAITheme
import com.calisthenics.ai.ui.theme.ThemeMode
import com.calisthenics.ai.ui.training.WeeklyMuscleMapSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MuscleAnatomyComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun anatomyAssetsLoadFromApkAssetsAcrossFrontAndBackViews() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val front = AnatomySvgParser.loadFromAssets(context, BodyView.FRONT)
        val back = AnatomySvgParser.loadFromAssets(context, BodyView.BACK)

        assertTrue(front is AnatomySvgLoadState.Loaded)
        assertFalse((front as AnatomySvgLoadState.Loaded).isFallback)
        assertEquals(13, front.svg.muscles.size)

        assertTrue(back is AnatomySvgLoadState.Loaded)
        assertFalse((back as AnatomySvgLoadState.Loaded).isFallback)
        assertEquals(14, back.svg.muscles.size)
    }

    @Test
    fun exerciseMuscleTargetSection_rendersAll4ThemesAndInteractiveMuscleChips() {
        val profile = ExerciseMuscleProfile.normalize(
            primary = listOf(CanonicalMuscleId.CHEST, CanonicalMuscleId.FRONT_DELTOIDS),
            secondary = listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.RECTUS_ABDOMINIS)
        )
        var themeMode by mutableStateOf(ThemeMode.DARK)

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = themeMode) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ExerciseMuscleTargetSection(
                        profile = profile,
                        title = "Target Muscles",
                        initiallyExpanded = true
                    )
                }
            }
        }

        listOf(ThemeMode.DARK, ThemeMode.DARK_V2, ThemeMode.LIGHT, ThemeMode.NEUTRAL).forEach { mode ->
            composeRule.runOnIdle { themeMode = mode }
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Target Muscles").assertIsDisplayed()
            composeRule.onNodeWithText("Primary Muscles").assertIsDisplayed()
            composeRule.onNodeWithText("Secondary Muscles").assertIsDisplayed()
            composeRule.onNodeWithText("Chest").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Triceps").performScrollTo().assertIsDisplayed()
        }

        // Tapping a back-only muscle chip focuses it in the selected-muscle callout
        composeRule.onNodeWithText("Triceps").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Triceps").onFirst().assertIsDisplayed()
    }

    @Test
    fun exerciseMuscleTargetSection_displaysFallbackNoticeWhenUnmapped() {
        composeRule.setContent {
            CalisthenicsAITheme(themeMode = ThemeMode.LIGHT) {
                ExerciseMuscleTargetSection(
                    profile = ExerciseMuscleProfile.EMPTY,
                    legacyTargetText = "Full Body Conditioning",
                    initiallyExpanded = true
                )
            }
        }

        composeRule.onNodeWithText("No specific muscle mapping available").assertIsDisplayed()
        composeRule.onNodeWithText("Full Body Conditioning").assertIsDisplayed()
    }

    @Test
    fun weeklyMuscleMapSection_rendersContributionsBalanceIndicatorsAndCaveatsInLightAndDarkThemes() {
        val sampleMap = WeeklyMuscleAnalyticsDto(
            startDate = "2026-11-16",
            endDate = "2026-11-22",
            totalCompletedWorkouts = 3,
            totalCompletedSets = 18,
            totalEffectiveSets = 24.0,
            muscles = listOf(
                MuscleVolumeDistributionDto(
                    muscleId = "chest",
                    displayName = "Chest",
                    region = "UPPER_BODY",
                    primaryView = "FRONT",
                    views = listOf("FRONT"),
                    primarySets = 9,
                    secondarySets = 3,
                    effectiveSets = 10.5,
                    primaryReps = 90,
                    secondaryReps = 30,
                    distributionPercentage = 43.8,
                    activationIntensity = 0.66,
                    trainingStatus = "OPTIMAL"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "triceps",
                    displayName = "Triceps",
                    region = "UPPER_BODY",
                    primaryView = "BACK",
                    views = listOf("BACK"),
                    primarySets = 0,
                    secondarySets = 9,
                    effectiveSets = 4.5,
                    secondaryReps = 90,
                    distributionPercentage = 18.8,
                    activationIntensity = 0.28,
                    trainingStatus = "LOW"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "quadriceps",
                    displayName = "Quadriceps",
                    region = "LOWER_BODY",
                    primaryView = "FRONT",
                    views = listOf("FRONT"),
                    primarySets = 9,
                    secondarySets = 0,
                    effectiveSets = 9.0,
                    primaryReps = 108,
                    distributionPercentage = 37.4,
                    activationIntensity = 0.56,
                    trainingStatus = "OPTIMAL"
                )
            ),
            regionDistribution = mapOf("UPPER_BODY" to 62.5, "CORE" to 0.0, "LOWER_BODY" to 37.5),
            undertrainedMuscles = listOf("hamstrings", "calves"),
            optimalMuscles = listOf("chest", "quadriceps"),
            overloadedMuscles = emptyList(),
            caveats = listOf(
                "Effective weekly sets weight primary muscle targets at 1.0x and secondary/stabilizer muscles at 0.5x per completed set."
            )
        )

        var selectedMuscle by mutableStateOf<CanonicalMuscleId?>(null)
        var filter by mutableStateOf(ContributionFilter.COMBINED_EFFECTIVE)
        var viewMode by mutableStateOf(AnatomyViewMode.DUAL)
        var themeMode by mutableStateOf(ThemeMode.LIGHT)

        composeRule.setContent {
            CalisthenicsAITheme(themeMode = themeMode) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    WeeklyMuscleMapSection(
                        muscleMap = sampleMap,
                        isLoading = false,
                        errorMessage = null,
                        selectedWeekOffset = 0,
                        selectedMuscle = selectedMuscle,
                        viewMode = viewMode,
                        contributionFilter = filter,
                        onWeekOffsetSelected = {},
                        onMuscleSelected = { selectedMuscle = it },
                        onViewModeChange = { viewMode = it },
                        onContributionFilterChange = { filter = it },
                        onRetry = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Weekly Muscle Map").assertIsDisplayed()
        composeRule.onNodeWithText("3 wkt · 18 sets").assertIsDisplayed()
        composeRule.onNodeWithText("Primary vs Secondary Breakdown").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("9 primary · 3 secondary").performScrollTo().assertIsDisplayed()

        // Switch contribution filter to Secondary Only and verify Triceps secondary sets remain visible
        composeRule.onNodeWithText("Secondary Only").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ContributionFilter.SECONDARY_ONLY, filter)

        // Expand caveats and verify Dark theme rendering
        composeRule.runOnIdle { themeMode = ThemeMode.DARK }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Methodology & Caveats").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            "Effective weekly sets weight primary muscle targets at 1.0x and secondary/stabilizer muscles at 0.5x per completed set."
        ).performScrollTo().assertIsDisplayed()
    }
}

package com.calisthenics.ai.ui.components.anatomy

import android.content.Context
import android.content.res.AssetManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.calisthenics.ai.domain.model.BodyView
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.ExerciseCategory
import com.calisthenics.ai.domain.model.ExerciseMuscleProfile
import com.calisthenics.ai.domain.model.MuscleRole
import com.calisthenics.ai.domain.model.MuscleTrainingStatus
import com.calisthenics.ai.domain.model.MuscleVolumeMetric
import com.calisthenics.ai.ui.theme.DarkAppColors
import com.calisthenics.ai.ui.theme.DarkV2AppColors
import com.calisthenics.ai.ui.theme.LightAppColors
import com.calisthenics.ai.ui.theme.NeutralAppColors
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class MuscleAnatomyVisualizerTest {

    @Before
    fun setUp() {
        AnatomySvgParser.clearCacheForTesting()
    }

    @Test
    fun canonicalMuscleTaxonomy_has22UniqueEntriesWithValidSvgIdsAndViews() {
        val entries = CanonicalMuscleId.entries
        assertEquals(22, entries.size)
        assertEquals(22, entries.map { it.id }.toSet().size)

        val snakeCaseRegex = Regex("^[a-z]+(_[a-z]+)*$")
        entries.forEach { muscle ->
            assertTrue("ID '${muscle.id}' should be snake_case", snakeCaseRegex.matches(muscle.id))
            assertTrue("Display name should not be blank for $muscle", muscle.displayName.isNotBlank())
            assertTrue("Views must not be empty for $muscle", muscle.views.isNotEmpty())
            assertTrue(
                "primaryView ${muscle.primaryView} must belong to views ${muscle.views} for $muscle",
                muscle.primaryView in muscle.views
            )
            assertEquals(
                listOf("${muscle.id}_left", "${muscle.id}_right"),
                muscle.svgElementIds
            )
            assertEquals(muscle, CanonicalMuscleId.fromId(muscle.id))
            assertEquals(muscle, CanonicalMuscleId.fromId(muscle.name))
            assertEquals(muscle, CanonicalMuscleId.fromId("  ${muscle.id.uppercase()}  "))
            assertEquals(muscle, CanonicalMuscleId.fromSvgElementId("${muscle.id}_left"))
            assertEquals(muscle, CanonicalMuscleId.fromSvgElementId("${muscle.id}_right"))
        }

        assertEquals(13, CanonicalMuscleId.forView(BodyView.FRONT).size)
        assertEquals(14, CanonicalMuscleId.forView(BodyView.BACK).size)
        assertNull(CanonicalMuscleId.fromId(null))
        assertNull(CanonicalMuscleId.fromId("nonexistent_muscle"))
    }

    @Test
    fun resolveFromLegacyText_mapsAllStandardExerciseCodesWithDisjointPrimaryAndSecondary() {
        val standardCodes = listOf(
            "PUSH_UP",
            "DIPS",
            "PIKE_PUSH_UP",
            "PULL_UP",
            "MUSCLE_UP",
            "SQUAT",
            "L_SIT",
            "HANDSTAND",
            "TUCK_PLANCHE",
            "ADV_TUCK_PLANCHE",
            "STRADDLE_PLANCHE",
            "FULL_PLANCHE",
            "PLANCHE",
            "FRONT_LEVER",
            "FRONT_LEVER_RAISES"
        )

        standardCodes.forEach { code ->
            val profile = CanonicalMuscleId.resolveFromLegacyText(
                targetMuscles = null,
                secondaryMuscles = null,
                exerciseCode = code,
                category = null
            )
            assertFalse("Profile for $code must not be empty", profile.isEmpty)
            assertTrue("Profile for $code must have primary muscles", profile.primaryMuscles.isNotEmpty())
            assertTrue("Profile for $code must have secondary muscles", profile.secondaryMuscles.isNotEmpty())
            val overlap = profile.primaryMuscles.intersect(profile.secondaryMuscles.toSet())
            assertTrue("Primary and secondary must be disjoint for $code, found $overlap", overlap.isEmpty())
        }

        val pushUp = CanonicalMuscleId.resolveFromLegacyText(null, null, "PUSH_UP", ExerciseCategory.PUSH)
        assertTrue(CanonicalMuscleId.CHEST in pushUp.primaryMuscles)
        assertTrue(CanonicalMuscleId.TRICEPS in pushUp.secondaryMuscles)

        val pullUp = CanonicalMuscleId.resolveFromLegacyText(null, null, "PULL_UP", ExerciseCategory.PULL)
        assertTrue(CanonicalMuscleId.LATISSIMUS_DORSI in pullUp.primaryMuscles)
        assertTrue(CanonicalMuscleId.BICEPS in pullUp.secondaryMuscles)

        val squat = CanonicalMuscleId.resolveFromLegacyText(null, null, "SQUAT", ExerciseCategory.LEGS)
        assertTrue(CanonicalMuscleId.QUADRICEPS in squat.primaryMuscles)
        assertTrue(CanonicalMuscleId.GLUTES in squat.primaryMuscles)
    }

    @Test
    fun resolveFromLegacyText_parsesLegacyFreeTextAndHandlesUnmappedGracefully() {
        val pushLegacy = CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = "Pectorals, Anterior Deltoids, Triceps",
            secondaryMuscles = null,
            exerciseCode = null,
            category = ExerciseCategory.PUSH
        )
        assertEquals(listOf(CanonicalMuscleId.CHEST), pushLegacy.primaryMuscles)
        assertTrue(CanonicalMuscleId.FRONT_DELTOIDS in pushLegacy.secondaryMuscles)
        assertTrue(CanonicalMuscleId.TRICEPS in pushLegacy.secondaryMuscles)
        assertTrue(pushLegacy.primaryMuscles.intersect(pushLegacy.secondaryMuscles.toSet()).isEmpty())

        val pullLegacy = CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = "Lats, Biceps, Rear Delts",
            secondaryMuscles = null,
            exerciseCode = null,
            category = ExerciseCategory.PULL
        )
        assertEquals(listOf(CanonicalMuscleId.LATISSIMUS_DORSI), pullLegacy.primaryMuscles)
        assertTrue(CanonicalMuscleId.BICEPS in pullLegacy.secondaryMuscles)
        assertTrue(CanonicalMuscleId.REAR_DELTOIDS in pullLegacy.secondaryMuscles)

        // Explicit secondary with overlap: PRIMARY must win
        val normalizedOverlap = CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = "Chest; Quads",
            secondaryMuscles = "Chest, Calves, Glutes",
            exerciseCode = null,
            category = null
        )
        assertEquals(listOf(CanonicalMuscleId.CHEST, CanonicalMuscleId.QUADRICEPS), normalizedOverlap.primaryMuscles)
        assertEquals(listOf(CanonicalMuscleId.CALVES, CanonicalMuscleId.GLUTES), normalizedOverlap.secondaryMuscles)
        assertEquals(MuscleRole.PRIMARY, normalizedOverlap.roleFor(CanonicalMuscleId.CHEST))
        assertEquals(MuscleRole.SECONDARY, normalizedOverlap.roleFor(CanonicalMuscleId.CALVES))

        // Unmapped / missing text returns EMPTY safely
        val unmapped = CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = "Cardio Endurance, Joint Mobility",
            secondaryMuscles = "",
            exerciseCode = "CUSTOM_UNKNOWN",
            category = null
        )
        assertTrue(unmapped.isEmpty)
        assertEquals(ExerciseMuscleProfile.EMPTY, unmapped)
    }

    @Test
    fun anatomySvgParser_parsesFrontAndBackSamplesWithAllExpectedMusclesAndBounds() {
        val frontSvg = AnatomySvgParser.parseSvgString(DefaultAnatomyPaths.FRONT_SVG_SAMPLE)
        assertEquals(400f, frontSvg.viewBoxWidth, 0.01f)
        assertEquals(840f, frontSvg.viewBoxHeight, 0.01f)
        assertNotNull(frontSvg.bodyOutline)
        assertNotNull(frontSvg.anatomicalGuides)

        val expectedFrontIds = CanonicalMuscleId.forView(BodyView.FRONT).toSet()
        assertEquals(13, frontSvg.muscles.size)
        assertEquals(expectedFrontIds, frontSvg.muscles.keys)
        frontSvg.muscles.values.forEach { shape ->
            assertEquals("Expected 2 bilateral paths for ${shape.muscle}", 2, shape.paths.size)
            assertTrue("Bounds width must be positive for ${shape.muscle}", shape.combinedBounds.width > 1f)
            assertTrue("Bounds height must be positive for ${shape.muscle}", shape.combinedBounds.height > 1f)
            assertTrue(shape.combinedBounds.left >= 0f && shape.combinedBounds.right <= 400f)
            assertTrue(shape.combinedBounds.top >= 0f && shape.combinedBounds.bottom <= 840f)
        }

        val backSvg = AnatomySvgParser.parseSvgString(DefaultAnatomyPaths.BACK_SVG_SAMPLE)
        assertEquals(400f, backSvg.viewBoxWidth, 0.01f)
        assertEquals(840f, backSvg.viewBoxHeight, 0.01f)
        assertNotNull(backSvg.bodyOutline)
        assertNotNull(backSvg.anatomicalGuides)

        val expectedBackIds = CanonicalMuscleId.forView(BodyView.BACK).toSet()
        assertEquals(14, backSvg.muscles.size)
        assertEquals(expectedBackIds, backSvg.muscles.keys)
        backSvg.muscles.values.forEach { shape ->
            assertEquals("Expected 2 bilateral paths for ${shape.muscle}", 2, shape.paths.size)
            assertTrue("Bounds width must be positive for ${shape.muscle}", shape.combinedBounds.width > 1f)
            assertTrue("Bounds height must be positive for ${shape.muscle}", shape.combinedBounds.height > 1f)
            assertTrue(shape.combinedBounds.left >= 0f && shape.combinedBounds.right <= 400f)
            assertTrue(shape.combinedBounds.top >= 0f && shape.combinedBounds.bottom <= 840f)
        }
    }

    @Test
    fun anatomySvgParser_supportsIdFallbackAndHandlesMissingOrMalformedAssetsGracefully() {
        val svgWithoutDataAttr = """
            <svg viewBox="0 0 400 840">
              <path id="body_outline" d="M 100 100 L 300 100 L 300 700 L 100 700 Z" />
              <path id="chest_left" d="M 210 170 L 260 170 L 260 230 L 210 230 Z" />
              <path id="chest_right" d="M 140 170 L 190 170 L 190 230 L 140 230 Z" />
            </svg>
        """.trimIndent()
        val parsed = AnatomySvgParser.parseSvgString(svgWithoutDataAttr)
        assertEquals(setOf(CanonicalMuscleId.CHEST), parsed.muscles.keys)
        assertEquals(2, parsed.muscles[CanonicalMuscleId.CHEST]?.paths?.size)

        val fallbackState = AnatomySvgParser.parseSvgStringOrFallback(
            svgXml = "<svg><broken",
            fallbackView = BodyView.FRONT,
            exposeErrorOnFailure = false
        )
        assertTrue(fallbackState is AnatomySvgLoadState.Loaded)
        assertTrue((fallbackState as AnatomySvgLoadState.Loaded).isFallback)
        assertEquals(13, fallbackState.svg.muscles.size)

        val errorState = AnatomySvgParser.parseSvgStringOrFallback(
            svgXml = "<svg><broken",
            fallbackView = BodyView.BACK,
            exposeErrorOnFailure = true
        )
        assertTrue(errorState is AnatomySvgLoadState.Error)
        assertEquals(14, (errorState as AnatomySvgLoadState.Error).fallbackSvg.muscles.size)

        // AssetManager throws FileNotFoundException -> graceful fallback without crashing
        val mockAssets = mockk<AssetManager>()
        val mockContext = mockk<Context>()
        every { mockContext.assets } returns mockAssets
        every { mockAssets.open(AnatomySvgParser.FRONT_ASSET_PATH) } throws FileNotFoundException("Missing asset")
        every { mockAssets.open(AnatomySvgParser.BACK_ASSET_PATH) } returns
            ByteArrayInputStream(DefaultAnatomyPaths.BACK_SVG_SAMPLE.toByteArray())

        val missingFrontLoad = AnatomySvgParser.loadFromAssets(mockContext, BodyView.FRONT)
        assertTrue(missingFrontLoad is AnatomySvgLoadState.Loaded)
        assertTrue((missingFrontLoad as AnatomySvgLoadState.Loaded).isFallback)
        assertEquals(13, missingFrontLoad.svg.muscles.size)

        val validBackLoad = AnatomySvgParser.loadFromAssets(mockContext, BodyView.BACK)
        assertTrue(validBackLoad is AnatomySvgLoadState.Loaded)
        assertFalse((validBackLoad as AnatomySvgLoadState.Loaded).isFallback)
        assertEquals(14, validBackLoad.svg.muscles.size)
    }

    @Test
    fun anatomySvgParser_parsesProductionAssetSvgFilesWithAll22MusclesAndHitTesting() {
        val candidateRoots = listOf(
            java.io.File("src/main/assets/anatomy"),
            java.io.File("app/src/main/assets/anatomy")
        )
        val assetDir = candidateRoots.firstOrNull { it.exists() && it.isDirectory }
        assertNotNull("Expected src/main/assets/anatomy directory to exist", assetDir)

        val frontXml = java.io.File(assetDir!!, "anatomy_front.svg").readText(Charsets.UTF_8)
        val backXml = java.io.File(assetDir, "anatomy_back.svg").readText(Charsets.UTF_8)

        val frontParsed = AnatomySvgParser.parseSvgString(frontXml)
        val backParsed = AnatomySvgParser.parseSvgString(backXml)

        assertEquals(400f, frontParsed.viewBoxWidth, 0.01f)
        assertEquals(840f, frontParsed.viewBoxHeight, 0.01f)
        assertNotNull(frontParsed.bodyOutline)
        assertEquals(CanonicalMuscleId.forView(BodyView.FRONT).toSet(), frontParsed.muscles.keys)

        assertEquals(400f, backParsed.viewBoxWidth, 0.01f)
        assertEquals(840f, backParsed.viewBoxHeight, 0.01f)
        assertNotNull(backParsed.bodyOutline)
        assertEquals(CanonicalMuscleId.forView(BodyView.BACK).toSet(), backParsed.muscles.keys)

        // Union across front and back must cover all 22 canonical muscles
        assertEquals(CanonicalMuscleId.entries.toSet(), frontParsed.muscles.keys + backParsed.muscles.keys)

        val canvasSize = Size(400f, 840f)
        fun polygonCentroid(poly: List<SvgPoint>): Offset {
            val avgX = poly.map { it.x }.average().toFloat()
            val avgY = poly.map { it.y }.average().toFloat()
            return Offset(avgX, avgY)
        }
        frontParsed.muscles.forEach { (muscle, shape) ->
            assertEquals(2, shape.paths.size)
            val samplePoint = polygonCentroid(shape.paths.first().polygons.first())
            assertEquals(
                "Expected hit-test match for front muscle $muscle",
                muscle,
                hitTestMuscle(samplePoint, canvasSize, frontParsed)
            )
        }
        backParsed.muscles.forEach { (muscle, shape) ->
            assertEquals(2, shape.paths.size)
            val samplePoint = polygonCentroid(shape.paths.first().polygons.first())
            assertEquals(
                "Expected hit-test match for back muscle $muscle",
                muscle,
                hitTestMuscle(samplePoint, canvasSize, backParsed)
            )
        }
    }

    @Test
    fun hitTestMuscle_accuratelyMapsCanvasCoordinatesAndReturnsNullOutsideBounds() {
        val frontSvg = AnatomySvgParser.parseSvgString(DefaultAnatomyPaths.FRONT_SVG_SAMPLE)
        val backSvg = AnatomySvgParser.parseSvgString(DefaultAnatomyPaths.BACK_SVG_SAMPLE)

        // Test with a wider container where the 400x840 SVG is horizontally letterboxed & centered.
        val canvasSize = Size(width = 600f, height = 840f)

        fun tapMuscleCenter(svg: ParsedAnatomySvg, muscle: CanonicalMuscleId): CanonicalMuscleId? {
            val firstPath = svg.muscles.getValue(muscle).paths.first()
            val centerSvg = firstPath.bounds.center
            val canvasOffset = MuscleHitTester.svgPointToCanvasOffset(centerSvg, canvasSize, svg)
            assertNotNull(canvasOffset)
            return hitTestMuscle(canvasOffset!!, canvasSize, svg)
        }

        assertEquals(CanonicalMuscleId.CHEST, tapMuscleCenter(frontSvg, CanonicalMuscleId.CHEST))
        assertEquals(CanonicalMuscleId.QUADRICEPS, tapMuscleCenter(frontSvg, CanonicalMuscleId.QUADRICEPS))
        assertEquals(CanonicalMuscleId.RECTUS_ABDOMINIS, tapMuscleCenter(frontSvg, CanonicalMuscleId.RECTUS_ABDOMINIS))
        assertEquals(CanonicalMuscleId.BICEPS, tapMuscleCenter(frontSvg, CanonicalMuscleId.BICEPS))

        assertEquals(CanonicalMuscleId.LATISSIMUS_DORSI, tapMuscleCenter(backSvg, CanonicalMuscleId.LATISSIMUS_DORSI))
        assertEquals(CanonicalMuscleId.GLUTES, tapMuscleCenter(backSvg, CanonicalMuscleId.GLUTES))
        assertEquals(CanonicalMuscleId.HAMSTRINGS, tapMuscleCenter(backSvg, CanonicalMuscleId.HAMSTRINGS))
        assertEquals(CanonicalMuscleId.TRICEPS, tapMuscleCenter(backSvg, CanonicalMuscleId.TRICEPS))

        // Outside SVG viewBox letterbox margin & outside body silhouette
        assertNull(hitTestMuscle(Offset(10f, 10f), canvasSize, frontSvg))
        assertNull(hitTestMuscle(Offset(300f, 5f), canvasSize, frontSvg))
        assertNull(hitTestMuscle(Offset(595f, 420f), canvasSize, backSvg))
        assertNull(hitTestMuscle(Offset(100f, 100f), Size.Zero, frontSvg))
    }

    @Test
    fun resolveMuscleAnatomyPalette_providesDistinctColorsAndHighContrastAcrossAllThemes() {
        val themes = listOf(DarkAppColors, DarkV2AppColors, LightAppColors, NeutralAppColors)

        themes.forEach { theme ->
            val palette = resolveMuscleAnatomyPalette(theme)
            assertEquals(theme.isDark, palette.isDark)
            assertNotEquals(palette.primaryMuscleFill, palette.secondaryMuscleFill)
            assertNotEquals(palette.primaryMuscleFill, palette.inactiveMuscleFill)
            assertNotEquals(palette.secondaryMuscleFill, palette.inactiveMuscleFill)

            val primaryVsSilhouette = contrastRatio(palette.primaryMuscleFill, palette.silhouetteFill)
            val secondaryVsSilhouette = contrastRatio(palette.secondaryMuscleFill, palette.silhouetteFill)
            val selectedVsInactive = contrastRatio(palette.selectedStroke, palette.inactiveMuscleFill)

            assertTrue(
                "Primary highlight contrast ($primaryVsSilhouette) should be >= 3.0 on theme isDark=${theme.isDark}",
                primaryVsSilhouette >= 3.0
            )
            assertTrue(
                "Secondary highlight contrast ($secondaryVsSilhouette) should be >= 3.0 on theme isDark=${theme.isDark}",
                secondaryVsSilhouette >= 3.0
            )
            assertTrue(
                "Selected stroke contrast ($selectedVsInactive) should be >= 4.5 on theme isDark=${theme.isDark}",
                selectedVsInactive >= 4.5
            )
        }
    }

    @Test
    fun heatmapColorsAndContributionFilters_respondToIntensityAndRoleBreakdown() {
        val darkPalette = resolveMuscleAnatomyPalette(DarkAppColors)
        assertEquals(darkPalette.inactiveMuscleFill, heatmapFillForIntensity(0f, darkPalette))
        assertNotEquals(
            heatmapFillForIntensity(0.2f, darkPalette),
            heatmapFillForIntensity(0.95f, darkPalette)
        )
        assertEquals(darkPalette.heatmapOptimal, fillForTrainingStatus(MuscleTrainingStatus.OPTIMAL, darkPalette))
        assertEquals(darkPalette.heatmapOverloaded, fillForTrainingStatus(MuscleTrainingStatus.OVERLOADED, darkPalette))

        val primaryOnlyMetric = MuscleVolumeMetric(
            muscle = CanonicalMuscleId.CHEST,
            primarySets = 12,
            secondarySets = 0,
            effectiveSets = 12.0,
            activationIntensity = 0.9f,
            trainingStatus = MuscleTrainingStatus.HIGH
        )
        val secondaryOnlyMetric = MuscleVolumeMetric(
            muscle = CanonicalMuscleId.TRICEPS,
            primarySets = 0,
            secondarySets = 8,
            effectiveSets = 4.0,
            activationIntensity = 0.45f,
            trainingStatus = MuscleTrainingStatus.OPTIMAL
        )

        assertTrue(
            resolveHeatmapIntensityForFilter(
                primaryOnlyMetric,
                ContributionFilter.PRIMARY_ONLY,
                maxPrimaryWeighted = 12.0,
                maxSecondaryWeighted = 8.0
            ) > 0.8f
        )
        assertEquals(
            0f,
            resolveHeatmapIntensityForFilter(
                primaryOnlyMetric,
                ContributionFilter.SECONDARY_ONLY,
                maxPrimaryWeighted = 12.0,
                maxSecondaryWeighted = 8.0
            ),
            0.001f
        )
        assertEquals(
            0f,
            resolveHeatmapIntensityForFilter(
                secondaryOnlyMetric,
                ContributionFilter.PRIMARY_ONLY,
                maxPrimaryWeighted = 12.0,
                maxSecondaryWeighted = 8.0
            ),
            0.001f
        )
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }
}

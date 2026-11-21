package com.calisthenics.ai.ui.training

import com.calisthenics.ai.data.remote.dto.ExerciseProgressDto
import com.calisthenics.ai.data.remote.dto.MuscleVolumeDistributionDto
import com.calisthenics.ai.data.remote.dto.WeeklyAnalyticsDto
import com.calisthenics.ai.data.remote.dto.WeeklyMuscleAnalyticsDto
import com.calisthenics.ai.data.remote.dto.isMuscleMapEmpty
import com.calisthenics.ai.data.remote.dto.parseMuscleTrainingStatus
import com.calisthenics.ai.data.remote.dto.toDomainMetrics
import com.calisthenics.ai.domain.model.CanonicalMuscleId
import com.calisthenics.ai.domain.model.MuscleRegion
import com.calisthenics.ai.domain.model.MuscleTrainingStatus
import com.calisthenics.ai.ui.components.anatomy.ContributionFilter
import com.calisthenics.ai.ui.components.anatomy.resolveHeatmapIntensityForFilter
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyMuscleMapCalculationTest {

    @Test
    fun parseMuscleTrainingStatus_handlesAllKnownVariantsAndUnknownDefaults() {
        assertEquals(MuscleTrainingStatus.UNDERTRAINED, parseMuscleTrainingStatus("UNDERTRAINED"))
        assertEquals(MuscleTrainingStatus.UNDERTRAINED, parseMuscleTrainingStatus("under_trained"))
        assertEquals(MuscleTrainingStatus.UNDERTRAINED, parseMuscleTrainingStatus("none"))
        assertEquals(MuscleTrainingStatus.UNDERTRAINED, parseMuscleTrainingStatus(null))
        assertEquals(MuscleTrainingStatus.UNDERTRAINED, parseMuscleTrainingStatus("   "))
        assertEquals(MuscleTrainingStatus.UNDERTRAINED, parseMuscleTrainingStatus("mystery_status"))

        assertEquals(MuscleTrainingStatus.LOW, parseMuscleTrainingStatus("low"))
        assertEquals(MuscleTrainingStatus.OPTIMAL, parseMuscleTrainingStatus("optimal"))
        assertEquals(MuscleTrainingStatus.OPTIMAL, parseMuscleTrainingStatus("BALANCED"))
        assertEquals(MuscleTrainingStatus.HIGH, parseMuscleTrainingStatus("HIGH"))
        assertEquals(MuscleTrainingStatus.OVERLOADED, parseMuscleTrainingStatus("OVERLOADED"))
        assertEquals(MuscleTrainingStatus.OVERLOADED, parseMuscleTrainingStatus("overload"))
    }

    @Test
    fun toDomainMetrics_mapsCanonicalIdsClampsBoundsAndIgnoresUnknownMuscles() {
        val dto = WeeklyMuscleAnalyticsDto(
            startDate = "2026-11-09",
            endDate = "2026-11-15",
            totalCompletedWorkouts = 4,
            totalCompletedSets = 20,
            totalEffectiveSets = 15.0,
            muscles = listOf(
                MuscleVolumeDistributionDto(
                    muscleId = "chest",
                    displayName = "Chest",
                    primarySets = 10,
                    secondarySets = 4,
                    effectiveSets = 12.0,
                    primaryReps = 100,
                    secondaryReps = 30,
                    primaryHoldSeconds = 15,
                    secondaryHoldSeconds = 5,
                    primaryVolumeKg = 450.0,
                    secondaryVolumeKg = 120.0,
                    distributionPercentage = 48.0,
                    activationIntensity = 1.4,
                    trainingStatus = "optimal"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "front-deltoids",
                    displayName = "Front Deltoids",
                    primarySets = 4,
                    secondarySets = 6,
                    effectiveSets = 7.0,
                    activationIntensity = Double.NaN,
                    trainingStatus = "HIGH"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "",
                    displayName = "Rectus Abdominis",
                    primarySets = 2,
                    secondarySets = 2,
                    effectiveSets = 3.0,
                    activationIntensity = 0.25,
                    trainingStatus = "LOW"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "unknown_muscle_group",
                    displayName = "Unknown Muscle",
                    primarySets = 5,
                    effectiveSets = 5.0
                )
            )
        )

        val metrics = dto.toDomainMetrics()
        assertEquals(3, metrics.size)
        assertNull(metrics.keys.firstOrNull { it.displayName == "Unknown Muscle" })

        val chest = metrics.getValue(CanonicalMuscleId.CHEST)
        assertEquals(10, chest.primarySets)
        assertEquals(4, chest.secondarySets)
        assertEquals(12.0, chest.effectiveSets, 0.001)
        assertEquals(100, chest.primaryReps)
        assertEquals(30, chest.secondaryReps)
        assertEquals(15, chest.primaryHoldSeconds)
        assertEquals(5, chest.secondaryHoldSeconds)
        assertEquals(450.0, chest.primaryVolumeKg, 0.001)
        assertEquals(120.0, chest.secondaryVolumeKg, 0.001)
        assertEquals(48.0, chest.distributionPercentage, 0.001)
        assertEquals(1.0f, chest.activationIntensity, 0.001f)
        assertEquals(MuscleTrainingStatus.OPTIMAL, chest.trainingStatus)

        val frontDelts = metrics.getValue(CanonicalMuscleId.FRONT_DELTOIDS)
        assertEquals(0f, frontDelts.activationIntensity, 0.001f)
        assertEquals(MuscleTrainingStatus.HIGH, frontDelts.trainingStatus)

        val abs = metrics.getValue(CanonicalMuscleId.RECTUS_ABDOMINIS)
        assertEquals(0.25f, abs.activationIntensity, 0.001f)
        assertEquals(MuscleTrainingStatus.LOW, abs.trainingStatus)
    }

    @Test
    fun contributionBreakdownAndHeatmapFilter_separatePrimaryAndSecondaryMetricsAccurately() {
        val dto = WeeklyMuscleAnalyticsDto(
            startDate = "2026-11-09",
            endDate = "2026-11-15",
            totalCompletedWorkouts = 4,
            totalCompletedSets = 24,
            totalEffectiveSets = 23.0,
            muscles = listOf(
                MuscleVolumeDistributionDto(
                    muscleId = "chest",
                    primarySets = 10,
                    secondarySets = 2,
                    effectiveSets = 11.0,
                    primaryReps = 80,
                    secondaryReps = 16,
                    distributionPercentage = 47.8,
                    activationIntensity = 0.9,
                    trainingStatus = "OPTIMAL"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "triceps",
                    primarySets = 0,
                    secondarySets = 12,
                    effectiveSets = 6.0,
                    secondaryReps = 96,
                    distributionPercentage = 26.1,
                    activationIntensity = 0.55,
                    trainingStatus = "OPTIMAL"
                ),
                MuscleVolumeDistributionDto(
                    muscleId = "biceps",
                    primarySets = 6,
                    secondarySets = 0,
                    effectiveSets = 6.0,
                    primaryReps = 60,
                    distributionPercentage = 26.1,
                    activationIntensity = 0.55,
                    trainingStatus = "OPTIMAL"
                )
            )
        )

        val combinedRows = WeeklyMuscleMapCalculator.buildMuscleContributions(dto, ContributionFilter.COMBINED_EFFECTIVE)
        assertEquals(3, combinedRows.size)
        assertEquals(CanonicalMuscleId.CHEST, combinedRows[0].muscle)
        assertTrue(combinedRows[0].primaryRatio > combinedRows[0].secondaryRatio)
        assertEquals(1.0f, combinedRows[0].primaryRatio + combinedRows[0].secondaryRatio, 0.001f)

        val tricepsCombined = combinedRows.first { it.muscle == CanonicalMuscleId.TRICEPS }
        assertEquals(0f, tricepsCombined.primaryRatio, 0.001f)
        assertTrue(tricepsCombined.secondaryRatio > 0.5f)

        val primaryOnlyRows = WeeklyMuscleMapCalculator.buildMuscleContributions(dto, ContributionFilter.PRIMARY_ONLY)
        assertEquals(listOf(CanonicalMuscleId.CHEST, CanonicalMuscleId.BICEPS), primaryOnlyRows.map { it.muscle })
        assertTrue(primaryOnlyRows.all { it.secondaryRatio == 0f })

        val secondaryOnlyRows = WeeklyMuscleMapCalculator.buildMuscleContributions(dto, ContributionFilter.SECONDARY_ONLY)
        assertEquals(listOf(CanonicalMuscleId.TRICEPS, CanonicalMuscleId.CHEST), secondaryOnlyRows.map { it.muscle })
        assertTrue(secondaryOnlyRows.all { it.primaryRatio == 0f })

        val domainMetrics = dto.toDomainMetrics()
        val tricepsMetric = domainMetrics.getValue(CanonicalMuscleId.TRICEPS)
        val bicepsMetric = domainMetrics.getValue(CanonicalMuscleId.BICEPS)

        assertEquals(
            0f,
            resolveHeatmapIntensityForFilter(
                metric = tricepsMetric,
                filter = ContributionFilter.PRIMARY_ONLY,
                maxPrimaryWeighted = 14.0,
                maxSecondaryWeighted = 16.8
            ),
            0.001f
        )
        assertTrue(
            resolveHeatmapIntensityForFilter(
                metric = tricepsMetric,
                filter = ContributionFilter.SECONDARY_ONLY,
                maxPrimaryWeighted = 14.0,
                maxSecondaryWeighted = 16.8
            ) > 0.5f
        )
        assertEquals(
            0f,
            resolveHeatmapIntensityForFilter(
                metric = bicepsMetric,
                filter = ContributionFilter.SECONDARY_ONLY,
                maxPrimaryWeighted = 14.0,
                maxSecondaryWeighted = 16.8
            ),
            0.001f
        )
    }

    @Test
    fun regionDistribution_usesExplicitMapAndFallsBackToMuscleEffectiveSetsAndEmptyWeek() {
        val withExplicitRegions = WeeklyMuscleAnalyticsDto(
            regionDistribution = mapOf(
                "UPPER_BODY" to 62.5,
                "Core" to 12.5,
                "lower body" to 25.0
            ),
            muscles = listOf(
                MuscleVolumeDistributionDto(muscleId = "chest", effectiveSets = 10.0)
            )
        )
        val explicitRows = WeeklyMuscleMapCalculator.buildRegionDistribution(withExplicitRegions)
        assertEquals(3, explicitRows.size)
        assertEquals(MuscleRegion.UPPER_BODY, explicitRows[0].region)
        assertEquals(62.5, explicitRows[0].percentage, 0.001)
        assertEquals(10.0, explicitRows[0].effectiveSets, 0.001)
        assertEquals(MuscleRegion.CORE, explicitRows[1].region)
        assertEquals(12.5, explicitRows[1].percentage, 0.001)
        assertEquals(MuscleRegion.LOWER_BODY, explicitRows[2].region)
        assertEquals(25.0, explicitRows[2].percentage, 0.001)

        val fallbackDto = WeeklyMuscleAnalyticsDto(
            regionDistribution = emptyMap(),
            muscles = listOf(
                MuscleVolumeDistributionDto(muscleId = "chest", effectiveSets = 6.0),
                MuscleVolumeDistributionDto(muscleId = "rectus_abdominis", effectiveSets = 2.0),
                MuscleVolumeDistributionDto(muscleId = "quadriceps", effectiveSets = 2.0)
            )
        )
        val fallbackRows = WeeklyMuscleMapCalculator.buildRegionDistribution(fallbackDto)
        assertEquals(60.0, fallbackRows[0].percentage, 0.001)
        assertEquals(20.0, fallbackRows[1].percentage, 0.001)
        assertEquals(20.0, fallbackRows[2].percentage, 0.001)

        val emptyRows = WeeklyMuscleMapCalculator.buildRegionDistribution(WeeklyMuscleAnalyticsDto())
        assertTrue(emptyRows.all { it.percentage == 0.0 && it.effectiveSets == 0.0 })
    }

    @Test
    fun trainingBalanceSummary_parsesDtoBucketsAndDerivesFromMuscleStatusWhenAbsent() {
        val explicitDto = WeeklyMuscleAnalyticsDto(
            optimalMuscles = listOf("chest", "Latissimus Dorsi", "CHEST"),
            undertrainedMuscles = listOf("calves", "custom_neck"),
            overloadedMuscles = listOf("front_deltoids")
        )
        val explicitBalance = WeeklyMuscleMapCalculator.buildTrainingBalanceSummary(explicitDto)
        assertEquals(listOf("Chest", "Latissimus Dorsi"), explicitBalance.optimal.map { it.displayName })
        assertEquals(CanonicalMuscleId.CHEST, explicitBalance.optimal.first().canonicalMuscle)
        assertEquals(listOf("Calves", "Custom Neck"), explicitBalance.undertrained.map { it.displayName })
        assertNull(explicitBalance.undertrained[1].canonicalMuscle)
        assertEquals(listOf("Front Deltoids"), explicitBalance.overloaded.map { it.displayName })

        val derivedDto = WeeklyMuscleAnalyticsDto(
            muscles = listOf(
                MuscleVolumeDistributionDto(muscleId = "chest", effectiveSets = 12.0, trainingStatus = "OPTIMAL"),
                MuscleVolumeDistributionDto(muscleId = "calves", effectiveSets = 1.5, trainingStatus = "UNDERTRAINED"),
                MuscleVolumeDistributionDto(muscleId = "biceps", effectiveSets = 2.0, trainingStatus = "LOW"),
                MuscleVolumeDistributionDto(muscleId = "front_deltoids", effectiveSets = 24.0, trainingStatus = "OVERLOADED")
            )
        )
        val derivedBalance = WeeklyMuscleMapCalculator.buildTrainingBalanceSummary(derivedDto)
        assertEquals(listOf(CanonicalMuscleId.CHEST), derivedBalance.optimal.map { it.canonicalMuscle })
        assertEquals(
            listOf(CanonicalMuscleId.CALVES, CanonicalMuscleId.BICEPS),
            derivedBalance.undertrained.map { it.canonicalMuscle }
        )
        assertEquals(listOf(CanonicalMuscleId.FRONT_DELTOIDS), derivedBalance.overloaded.map { it.canonicalMuscle })
    }

    @Test
    fun emptyWeekAndScientificHelpers_handleEdgeCases() {
        val emptyWeek = WeeklyMuscleAnalyticsDto()
        assertTrue(emptyWeek.isMuscleMapEmpty())

        val isometricHoldWeek = WeeklyMuscleAnalyticsDto(
            totalCompletedWorkouts = 1,
            totalCompletedSets = 4,
            totalEffectiveSets = 4.0,
            muscles = listOf(
                MuscleVolumeDistributionDto(
                    muscleId = "front_deltoids",
                    primarySets = 4,
                    effectiveSets = 4.0,
                    primaryHoldSeconds = 45,
                    trainingStatus = "OPTIMAL"
                )
            )
        )
        assertFalse(isometricHoldWeek.isMuscleMapEmpty())

        assertEquals(7.0, WeeklyMuscleMapCalculator.computeEffectiveSets(primarySets = 5, secondarySets = 4), 0.001)
        assertEquals(
            "45s hold",
            WeeklyMuscleMapCalculator.formatVolumeSummary(reps = 0, holdSeconds = 45, volumeKg = 0.0)
        )
        assertEquals(
            "24 reps · 360 kg",
            WeeklyMuscleMapCalculator.formatVolumeSummary(reps = 24, holdSeconds = 0, volumeKg = 360.0)
        )
        assertEquals(
            "0 reps / 0s",
            WeeklyMuscleMapCalculator.formatVolumeSummary(reps = 0, holdSeconds = 0, volumeKg = 0.0)
        )
        assertEquals(
            "Nov 13 – Nov 19",
            WeeklyMuscleMapCalculator.formatWeekDateRange("2026-11-13", "2026-11-19")
        )

        val caveats = WeeklyMuscleMapCalculator.buildCaveatBullets(
            listOf("Tendon fatigue in straight-arm skills scales faster than set count.")
        )
        assertTrue(caveats.any { it.contains("1.0x") && it.contains("0.5x") })
        assertTrue(caveats.any { it.contains("isometric", ignoreCase = true) && it.contains("RPE") })
        assertTrue(caveats.any { it.contains("Tendon fatigue in straight-arm skills") })
    }

    @Test
    fun gsonDeserialization_remainsBackwardCompatibleWithOptionalFields() {
        val gson = Gson()

        val legacyWeeklyJson = """
            {
              "startDate": "2026-11-09",
              "endDate": "2026-11-15",
              "totalWorkouts": 3,
              "totalSets": 12
            }
        """.trimIndent()
        val legacyWeekly = gson.fromJson(legacyWeeklyJson, WeeklyAnalyticsDto::class.java)
        assertNull(legacyWeekly.muscleMap)
        assertEquals(3L, legacyWeekly.totalWorkouts)

        val embeddedWeeklyJson = """
            {
              "startDate": "2026-11-09",
              "endDate": "2026-11-15",
              "totalWorkouts": 3,
              "muscleMap": {
                "startDate": "2026-11-09",
                "endDate": "2026-11-15",
                "totalCompletedWorkouts": 3,
                "totalCompletedSets": 12,
                "totalEffectiveSets": 9.5,
                "muscles": [
                  {
                    "muscleId": "latissimus_dorsi",
                    "primarySets": 8,
                    "secondarySets": 3,
                    "effectiveSets": 9.5,
                    "activationIntensity": 0.75,
                    "trainingStatus": "OPTIMAL"
                  }
                ]
              }
            }
        """.trimIndent()
        val embeddedWeekly = gson.fromJson(embeddedWeeklyJson, WeeklyAnalyticsDto::class.java)
        assertNotNull(embeddedWeekly.muscleMap)
        val embeddedMetrics = embeddedWeekly.muscleMap!!.toDomainMetrics()
        assertEquals(9.5, embeddedMetrics.getValue(CanonicalMuscleId.LATISSIMUS_DORSI).effectiveSets, 0.001)

        val progressJson = """
            {
              "exerciseId": 7,
              "exerciseName": "Planche Lean",
              "exerciseCategory": "ISOMETRIC",
              "description": "Protraction lean hold",
              "targetMuscles": "Front Deltoids",
              "secondaryMuscles": "Triceps, Core",
              "primaryMuscles": ["front_deltoids"],
              "primaryMuscleIds": ["front_deltoids"],
              "secondaryMuscleIds": ["triceps", "rectus_abdominis"]
            }
        """.trimIndent()
        val progress = gson.fromJson(progressJson, ExerciseProgressDto::class.java)
        assertEquals("Protraction lean hold", progress.description)
        assertEquals(listOf("front_deltoids"), progress.primaryMuscleIds)
        assertEquals(listOf("triceps", "rectus_abdominis"), progress.secondaryMuscleIds)
    }
}

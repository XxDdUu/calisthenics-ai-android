package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.dto.DeloadExerciseDto
import com.calisthenics.ai.data.remote.dto.DeloadPlanPreviewDto
import com.calisthenics.ai.data.remote.dto.DeloadPrescriptionDto
import com.calisthenics.ai.data.remote.dto.DeloadReturnStepDto
import com.calisthenics.ai.data.remote.dto.DeloadScheduleDayDto
import com.calisthenics.ai.data.remote.dto.DeloadWorkloadDto
import com.calisthenics.ai.data.remote.dto.DeloadWorkloadSideDto
import com.calisthenics.ai.data.remote.dto.MonitoringSessionDto
import com.calisthenics.ai.data.remote.dto.RecoveryAssessmentDto
import com.calisthenics.ai.data.remote.dto.RecoveryCheckinDto
import com.calisthenics.ai.data.remote.dto.RecoveryCheckinResponseDto
import com.calisthenics.ai.data.remote.dto.RecoveryObservationDto
import com.calisthenics.ai.data.remote.dto.RecoveryRecommendationDto
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.DeloadAdjustmentStatus
import com.calisthenics.ai.domain.model.MonitoringStatus
import com.calisthenics.ai.domain.model.RecoveryAction
import com.calisthenics.ai.domain.model.RecoveryCardAction
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.model.RecoveryConfidence
import com.calisthenics.ai.domain.model.RecoveryFatigueClass
import com.calisthenics.ai.domain.model.RecoveryStatus
import com.calisthenics.ai.domain.model.RecoveryTrend
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoveryMapperTest {

    @Test
    fun `checkin draft toRequestDto preserves nulls and never defaults missing signals`() {
        val draft = RecoveryCheckinDraft(
            fatigue = 4,
            notes = "  feeling heavy  ",
            painArea = "shoulder" // should be ignored when painLevel is null
        )
        assertTrue(draft.hasSignal)

        val dto = draft.toRequestDto("2026-12-04")
        assertEquals("2026-12-04", dto.checkinDate)
        assertEquals(4, dto.fatigue)
        assertNull(dto.energy)
        assertNull(dto.sleepHours)
        assertNull(dto.sleepQuality)
        assertNull(dto.soreness)
        assertNull(dto.motivation)
        assertNull(dto.painLevel)
        assertNull(dto.painArea)
        assertEquals("feeling heavy", dto.notes)
    }

    @Test
    fun `empty checkin draft hasSignal is false even with notes`() {
        val draft = RecoveryCheckinDraft(notes = "just a note", painArea = "elbow")
        assertFalse(draft.hasSignal)
    }

    @Test
    fun `assessment dto maps enums observations and recommendation`() {
        val dto = RecoveryAssessmentDto(
            id = 42L,
            status = "CONSIDER_DELOAD",
            trend = "DECLINING",
            confidence = "HIGH",
            fatigueClass = "ACCUMULATED_FATIGUE",
            observations = listOf(
                RecoveryObservationDto("HIGH_FATIGUE", "Fatigue elevated for 4 days", "HIGH"),
                RecoveryObservationDto("BLANK", "   ", "LOW")
            ),
            dataPoints = 5,
            recommendation = RecoveryRecommendationDto(
                action = "CREATE_DELOAD",
                durationDays = 7,
                requiresConfirmation = null
            ),
            createdAt = "2026-12-04T00:00:00Z",
            sessionId = 9L
        )

        val domain = dto.toDomain()
        assertEquals(42L, domain.id)
        assertEquals(RecoveryStatus.CONSIDER_DELOAD, domain.status)
        assertEquals(RecoveryTrend.DECLINING, domain.trend)
        assertEquals(RecoveryConfidence.HIGH, domain.confidence)
        assertEquals(RecoveryFatigueClass.ACCUMULATED_FATIGUE, domain.fatigueClass)
        assertEquals(1, domain.observations.size)
        assertEquals(5, domain.dataPoints)
        assertEquals(RecoveryAction.CREATE_DELOAD, domain.recommendation?.action)
        assertEquals(true, domain.recommendation?.requiresConfirmation)
        assertTrue(domain.canOfferDeload)
        assertFalse(domain.isPainSafety)
    }

    @Test
    fun `trend json preserves null days honestly without inventing values`() {
        val json = """
            [
              {"date":"2026-12-01","energy":4,"fatigue":2,"sleepHours":7.5,"soreness":2,"trainingLoad":120.0},
              {"date":"2026-12-02","energy":null,"fatigue":null,"sleepHours":null,"soreness":null,"trainingLoad":null},
              {"date":"2026-12-03","energy":3,"fatigue":4,"sleepHours":6.0,"soreness":3,"trainingLoad":150.0}
            ]
        """.trimIndent()

        val points = JsonParser.parseString(json).toTrendPoints()
        assertEquals(3, points.size)
        assertEquals("2026-12-01", points[0].date)
        assertEquals(4.0, points[0].energy!!, 0.001)
        assertEquals("2026-12-02", points[1].date)
        assertNull(points[1].energy)
        assertNull(points[1].fatigue)
        assertNull(points[1].sleepHours)
        assertFalse(points[1].hasAnyWellness)
        assertEquals("2026-12-03", points[2].date)
        assertEquals(3.0, points[2].energy!!, 0.001)
    }

    @Test
    fun `checkin upsert response maps nested checkin and assessment`() {
        val dto = RecoveryCheckinResponseDto(
            checkin = RecoveryCheckinDto(id = 7L, checkinDate = "2026-12-04", energy = 3, fatigue = 4),
            assessment = RecoveryAssessmentDto(id = 8L, status = "RECOVERY_CONCERN", trend = "DECLINING")
        )
        val result = dto.toDomain()
        assertEquals(7L, result.checkin?.id)
        assertEquals(3, result.checkin?.energy)
        assertNull(result.checkin?.sleepHours)
        assertEquals(RecoveryStatus.RECOVERY_CONCERN, result.assessment?.status)
    }

    @Test
    fun `monitoring session maps progress and planUnchanged invariant`() {
        val dto = MonitoringSessionDto(
            id = 15L,
            status = "ACTIVE",
            durationDays = 4,
            startDate = "2026-12-01",
            endDate = "2026-12-05",
            daysElapsed = 2,
            checkinsSubmitted = 2,
            expectedCheckins = 4,
            planUnchanged = true,
            planId = 99L
        )
        val domain = dto.toDomain()
        assertEquals(15L, domain.id)
        assertEquals(MonitoringStatus.ACTIVE, domain.status)
        assertTrue(domain.isActive)
        assertTrue(domain.planUnchanged)
        assertEquals(0.5f, domain.progressFraction, 0.001f)
    }

    @Test
    fun `deload preview maps workload schedule and returnToNormal sorted by weekOffset`() {
        val dto = DeloadPlanPreviewDto(
            adjustmentId = 55L,
            planType = "DELOAD",
            status = "PENDING_APPROVAL",
            sourcePlanId = 10L,
            sourcePlanName = "Upper Lower Skills",
            durationDays = 7,
            volumeTargetPercent = 60,
            intensity = "LOW",
            avoidFailure = true,
            rationale = listOf("High accumulated fatigue", "Preserve skill technique"),
            workload = DeloadWorkloadDto(
                before = DeloadWorkloadSideDto(weeklySets = 48, sessions = 4, avgRpe = 8.5),
                after = DeloadWorkloadSideDto(weeklySets = 28, sessions = 3, avgRpe = 6.5)
            ),
            schedule = listOf(
                DeloadScheduleDayDto(
                    dayOfWeek = "MONDAY",
                    sessionType = "SKILL_DELOAD",
                    exercises = listOf(
                        DeloadExerciseDto(
                            exerciseId = 1L,
                            name = "Front Lever Tuck",
                            role = "SKILL",
                            before = DeloadPrescriptionDto(sets = 5, reps = null, holdSec = 15),
                            after = DeloadPrescriptionDto(sets = 3, reps = null, holdSec = 10),
                            note = "Keep crisp form, stop well short of failure"
                        )
                    )
                )
            ),
            returnToNormal = listOf(
                DeloadReturnStepDto(weekOffset = 2, volumePercent = 100, note = "Full volume"),
                DeloadReturnStepDto(weekOffset = 1, volumePercent = 85, note = "Ease back in")
            )
        )

        val preview = dto.toDomain()
        assertEquals(55L, preview.adjustmentId)
        assertEquals(DeloadAdjustmentStatus.PENDING_APPROVAL, preview.status)
        assertTrue(preview.isPending)
        assertEquals(48, preview.workloadBefore?.weeklySets)
        assertEquals(28, preview.workloadAfter?.weeklySets)
        assertEquals(1, preview.schedule.size)
        assertEquals(10, preview.schedule[0].exercises[0].after?.holdSec)
        assertEquals(1, preview.returnToNormal[0].weekOffset)
        assertEquals(2, preview.returnToNormal[1].weekOffset)
    }

    @Test
    fun `parseActionCard parses RECOVERY_CARD with actions`() {
        val metadata = """
            {
              "type": "RECOVERY_CARD",
              "assessment": {
                "id": 101,
                "status": "CONSIDER_DELOAD",
                "trend": "DECLINING",
                "confidence": "HIGH",
                "fatigueClass": "ACCUMULATED_FATIGUE",
                "observations": [{"code": "FATIGUE", "text": "Elevated fatigue", "severity": "HIGH"}],
                "dataPoints": 5,
                "recommendation": {"action": "CREATE_DELOAD", "durationDays": 7, "requiresConfirmation": true}
              },
              "actions": [
                {"id": "CREATE_DELOAD_PLAN", "label": "Create Deload Plan"},
                {"id": "MONITOR_FIRST", "label": "Monitor First", "durationDays": 4}
              ],
              "signalsSaved": true,
              "activeSessionId": null
            }
        """.trimIndent()

        val card = parseActionCard(metadata) as? AiActionCard.RecoveryCard
        assertNotNull(card)
        assertFalse(card!!.safetyPain)
        assertTrue(card.signalsSaved)
        assertEquals(2, card.actions.size)
        assertEquals(RecoveryCardAction.CREATE_DELOAD_PLAN, card.actions[0].id)
        assertEquals(RecoveryCardAction.MONITOR_FIRST, card.actions[1].id)
        assertEquals(4, card.actions[1].durationDays)
    }

    @Test
    fun `parseActionCard strips all actions for pain safety card`() {
        val metadata = """
            {
              "type": "RECOVERY_CARD",
              "assessment": {
                "id": 102,
                "status": "PAIN_REQUIRES_ATTENTION",
                "trend": "STABLE",
                "confidence": "MEDIUM",
                "fatigueClass": "POTENTIAL_INJURY",
                "observations": [{"code": "PAIN", "text": "Sharp shoulder pain", "severity": "HIGH"}],
                "dataPoints": 3,
                "recommendation": {"action": "SEEK_ATTENTION", "durationDays": null, "requiresConfirmation": true}
              },
              "actions": [
                {"id": "CREATE_DELOAD_PLAN", "label": "Create Deload Plan"}
              ],
              "safety": "PAIN",
              "signalsSaved": true
            }
        """.trimIndent()

        val card = parseActionCard(metadata) as? AiActionCard.RecoveryCard
        assertNotNull(card)
        assertTrue(card!!.safetyPain)
        assertTrue(card.assessment.isPainSafety)
        assertFalse(card.assessment.canOfferDeload)
        assertTrue(card.actions.isEmpty())
    }
}

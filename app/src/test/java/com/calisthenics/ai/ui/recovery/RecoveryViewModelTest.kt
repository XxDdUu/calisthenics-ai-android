package com.calisthenics.ai.ui.recovery

import com.calisthenics.ai.domain.model.DeloadAdjustmentStatus
import com.calisthenics.ai.domain.model.DeloadPlanPreview
import com.calisthenics.ai.domain.model.MonitoringStatus
import com.calisthenics.ai.domain.model.RecoveryAction
import com.calisthenics.ai.domain.model.RecoveryAssessment
import com.calisthenics.ai.domain.model.RecoveryCheckin
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.model.RecoveryCheckinResult
import com.calisthenics.ai.domain.model.RecoveryConfidence
import com.calisthenics.ai.domain.model.RecoveryFatigueClass
import com.calisthenics.ai.domain.model.RecoveryMonitoringSession
import com.calisthenics.ai.domain.model.RecoveryRecommendation
import com.calisthenics.ai.domain.model.RecoveryStatus
import com.calisthenics.ai.domain.model.RecoveryTrend
import com.calisthenics.ai.domain.model.RecoveryTrendPoint
import com.calisthenics.ai.domain.repository.RecoveryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecoveryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeRecoveryRepository
    private lateinit var viewModel: RecoveryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeRecoveryRepository()
        viewModel = RecoveryViewModel(fakeRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadDashboard populates assessment monitoring checkins and trend`() = runTest {
        viewModel.loadDashboard()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(RecoveryStatus.CONSIDER_DELOAD, state.assessment?.status)
        assertEquals(1, state.checkins.size)
        assertEquals(2, state.trendPoints.size)
        assertNull(state.monitoringSession)
    }

    @Test
    fun `submitCheckin rejects empty draft without calling repository`() = runTest {
        viewModel.submitCheckin()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertEquals(0, fakeRepo.submitCheckinCalls)
    }

    @Test
    fun `submitCheckin saves valid draft and updates assessment and history`() = runTest {
        viewModel.openCheckinSheet()
        viewModel.updateDraft { it.copy(energy = 2, fatigue = 4, sleepHours = 6.0) }
        viewModel.submitCheckin()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, fakeRepo.submitCheckinCalls)
        assertFalse(state.isCheckinSheetOpen)
        assertEquals(RecoveryCheckinDraft(), state.checkinDraft)
        assertEquals("Recovery check-in saved", state.snackbarMessage)
        assertTrue(state.checkins.any { it.energy == 2 && it.fatigue == 4 })
    }

    @Test
    fun `startMonitoring completeMonitoring and cancelMonitoring update session state`() = runTest {
        viewModel.startMonitoring(durationDays = 4)
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertNotNull(state.monitoringSession)
        assertEquals(4, state.monitoringSession?.durationDays)
        assertTrue(state.monitoringSession!!.isActive)
        assertTrue(state.monitoringSession!!.planUnchanged)

        viewModel.completeMonitoring()
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertTrue(state.monitoringSession!!.isCompleted)
        assertEquals(RecoveryAction.CREATE_DELOAD, state.monitoringSession?.finalRecommendation?.action)

        viewModel.cancelMonitoring()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.monitoringSession)
    }

    @Test
    fun `createDeloadPreview blocked when assessment is pain safety`() = runTest {
        fakeRepo.currentAssessment = sampleAssessment(
            status = RecoveryStatus.PAIN_REQUIRES_ATTENTION,
            action = RecoveryAction.SEEK_ATTENTION
        )
        viewModel.loadDashboard()
        advanceUntilIdle()

        viewModel.createDeloadPreview()
        advanceUntilIdle()

        assertEquals(0, fakeRepo.createPreviewCalls)
        assertNotNull(viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.pendingNavigateToDeloadId)
    }

    @Test
    fun `createDeloadPreview approveDeload and rejectDeload update preview state`() = runTest {
        viewModel.loadDashboard()
        advanceUntilIdle()

        viewModel.createDeloadPreview()
        advanceUntilIdle()
        assertEquals(1, fakeRepo.createPreviewCalls)
        assertEquals(77L, viewModel.uiState.value.pendingNavigateToDeloadId)
        assertEquals(DeloadAdjustmentStatus.PENDING_APPROVAL, viewModel.uiState.value.activePreview?.status)

        viewModel.consumeNavigateToDeload()
        assertNull(viewModel.uiState.value.pendingNavigateToDeloadId)

        viewModel.setActivateOnApprove(true)
        viewModel.approveDeload()
        advanceUntilIdle()
        assertEquals(DeloadAdjustmentStatus.APPROVED, viewModel.uiState.value.activePreview?.status)
        assertEquals(true, fakeRepo.lastApproveActivate)

        // Reset to pending and test reject
        viewModel.loadDeloadPreview(77L)
        advanceUntilIdle()
        viewModel.rejectDeload()
        advanceUntilIdle()
        assertEquals(DeloadAdjustmentStatus.REJECTED, viewModel.uiState.value.activePreview?.status)
    }

    private fun sampleAssessment(
        status: RecoveryStatus = RecoveryStatus.CONSIDER_DELOAD,
        action: RecoveryAction = RecoveryAction.CREATE_DELOAD
    ) = RecoveryAssessment(
        id = 10L,
        status = status,
        trend = RecoveryTrend.DECLINING,
        confidence = RecoveryConfidence.HIGH,
        fatigueClass = RecoveryFatigueClass.ACCUMULATED_FATIGUE,
        observations = emptyList(),
        dataPoints = 5,
        recommendation = RecoveryRecommendation(action, 7, true),
        createdAt = "2026-12-04T00:00:00Z"
    )

    private inner class FakeRecoveryRepository : RecoveryRepository {
        var currentAssessment = sampleAssessment()
        var activeMonitoring: RecoveryMonitoringSession? = null
        var submitCheckinCalls = 0
        var createPreviewCalls = 0
        var lastApproveActivate: Boolean? = null

        override suspend fun submitCheckin(
            draft: RecoveryCheckinDraft,
            date: String?
        ): Result<RecoveryCheckinResult> {
            submitCheckinCalls++
            val saved = RecoveryCheckin(
                id = 200L,
                date = date ?: "2026-12-04",
                energy = draft.energy,
                fatigue = draft.fatigue,
                sleepHours = draft.sleepHours,
                sleepQuality = draft.sleepQuality,
                soreness = draft.soreness,
                motivation = draft.motivation,
                painLevel = draft.painLevel,
                painArea = draft.painArea,
                notes = draft.notes,
                source = "MANUAL"
            )
            return Result.success(RecoveryCheckinResult(saved, currentAssessment))
        }

        override suspend fun getCheckins(days: Int): Result<List<RecoveryCheckin>> =
            Result.success(
                listOf(
                    RecoveryCheckin(
                        id = 1L, date = "2026-12-03", energy = 3, fatigue = 4,
                        sleepHours = 6.5, sleepQuality = 3, soreness = 4, motivation = 3,
                        painLevel = null, painArea = null, notes = null, source = "MANUAL"
                    )
                )
            )

        override suspend fun getCurrentAssessment(): Result<RecoveryAssessment> =
            Result.success(currentAssessment)

        override suspend fun getAssessments(limit: Int): Result<List<RecoveryAssessment>> =
            Result.success(listOf(currentAssessment))

        override suspend fun getTrend(days: Int): Result<List<RecoveryTrendPoint>> =
            Result.success(
                listOf(
                    RecoveryTrendPoint("2026-12-02", 4.0, 2.0, 7.5, 2.0, 100.0),
                    RecoveryTrendPoint("2026-12-03", null, null, null, null, null)
                )
            )

        override suspend fun getCurrentMonitoring(): Result<RecoveryMonitoringSession?> =
            Result.success(activeMonitoring)

        override suspend fun startMonitoring(
            durationDays: Int,
            conversationId: Long?
        ): Result<RecoveryMonitoringSession> {
            val session = RecoveryMonitoringSession(
                id = 33L,
                status = MonitoringStatus.ACTIVE,
                durationDays = durationDays,
                startDate = "2026-12-04",
                endDate = "2026-12-08",
                daysElapsed = 1,
                checkinsSubmitted = 1,
                expectedCheckins = durationDays,
                planId = 50L,
                latestAssessment = currentAssessment,
                finalAssessment = null,
                finalRecommendation = null
            )
            activeMonitoring = session
            return Result.success(session)
        }

        override suspend fun completeMonitoring(id: Long): Result<RecoveryMonitoringSession> {
            val completed = (activeMonitoring ?: error("no session")).copy(
                status = MonitoringStatus.COMPLETED,
                finalAssessment = currentAssessment,
                finalRecommendation = RecoveryRecommendation(RecoveryAction.CREATE_DELOAD, 7, true)
            )
            activeMonitoring = completed
            return Result.success(completed)
        }

        override suspend fun cancelMonitoring(id: Long): Result<Unit> {
            activeMonitoring = null
            return Result.success(Unit)
        }

        private fun samplePreview(status: DeloadAdjustmentStatus = DeloadAdjustmentStatus.PENDING_APPROVAL) =
            DeloadPlanPreview(
                adjustmentId = 77L,
                status = status,
                sourcePlanId = 50L,
                sourcePlanName = "Strength Skills",
                newPlanId = if (status == DeloadAdjustmentStatus.APPROVED) 88L else null,
                durationDays = 7,
                volumeTargetPercent = 60,
                intensity = "LOW",
                avoidFailure = true,
                rationale = listOf("High fatigue"),
                workloadBefore = null,
                workloadAfter = null,
                schedule = emptyList(),
                returnToNormal = emptyList(),
                expiresAt = null
            )

        override suspend fun createDeloadPreview(
            assessmentId: Long?,
            sessionId: Long?,
            durationDays: Int?
        ): Result<DeloadPlanPreview> {
            createPreviewCalls++
            return Result.success(samplePreview())
        }

        override suspend fun getDeloadPreview(adjustmentId: Long): Result<DeloadPlanPreview> =
            Result.success(samplePreview())

        override suspend fun approveDeload(
            adjustmentId: Long,
            activate: Boolean
        ): Result<DeloadPlanPreview> {
            lastApproveActivate = activate
            return Result.success(samplePreview(DeloadAdjustmentStatus.APPROVED))
        }

        override suspend fun rejectDeload(adjustmentId: Long): Result<Unit> =
            Result.success(Unit)
    }
}

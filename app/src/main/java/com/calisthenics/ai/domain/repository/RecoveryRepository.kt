package com.calisthenics.ai.domain.repository

import com.calisthenics.ai.domain.model.DeloadPlanPreview
import com.calisthenics.ai.domain.model.RecoveryAssessment
import com.calisthenics.ai.domain.model.RecoveryCheckin
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.model.RecoveryCheckinResult
import com.calisthenics.ai.domain.model.RecoveryMonitoringSession
import com.calisthenics.ai.domain.model.RecoveryTrendPoint

interface RecoveryRepository {
    suspend fun submitCheckin(draft: RecoveryCheckinDraft, date: String? = null): Result<RecoveryCheckinResult>
    suspend fun getCheckins(days: Int = 30): Result<List<RecoveryCheckin>>
    suspend fun getCurrentAssessment(): Result<RecoveryAssessment>
    suspend fun getAssessments(limit: Int = 20): Result<List<RecoveryAssessment>>
    suspend fun getTrend(days: Int = 14): Result<List<RecoveryTrendPoint>>

    /** Success(null) when there is no active monitoring session (204/404). */
    suspend fun getCurrentMonitoring(): Result<RecoveryMonitoringSession?>
    suspend fun startMonitoring(durationDays: Int, conversationId: Long? = null): Result<RecoveryMonitoringSession>
    suspend fun completeMonitoring(id: Long): Result<RecoveryMonitoringSession>
    suspend fun cancelMonitoring(id: Long): Result<Unit>

    suspend fun createDeloadPreview(assessmentId: Long? = null, sessionId: Long? = null, durationDays: Int? = null): Result<DeloadPlanPreview>
    suspend fun getDeloadPreview(adjustmentId: Long): Result<DeloadPlanPreview>
    suspend fun approveDeload(adjustmentId: Long, activate: Boolean = false): Result<DeloadPlanPreview>
    suspend fun rejectDeload(adjustmentId: Long): Result<Unit>
}

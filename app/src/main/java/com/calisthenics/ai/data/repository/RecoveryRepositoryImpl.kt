package com.calisthenics.ai.data.repository

import com.calisthenics.ai.data.mapper.toAssessments
import com.calisthenics.ai.data.mapper.toCheckins
import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.mapper.toRequestDto
import com.calisthenics.ai.data.mapper.toTrendPoints
import com.calisthenics.ai.data.remote.api.CalisthenicsApi
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.data.remote.dto.DeloadApproveRequestDto
import com.calisthenics.ai.data.remote.dto.DeloadPreviewRequestDto
import com.calisthenics.ai.data.remote.dto.StartMonitoringRequestDto
import com.calisthenics.ai.domain.model.DeloadPlanPreview
import com.calisthenics.ai.domain.model.RecoveryAssessment
import com.calisthenics.ai.domain.model.RecoveryCheckin
import com.calisthenics.ai.domain.model.RecoveryCheckinDraft
import com.calisthenics.ai.domain.model.RecoveryCheckinResult
import com.calisthenics.ai.domain.model.RecoveryMonitoringSession
import com.calisthenics.ai.domain.model.RecoveryTrendPoint
import com.calisthenics.ai.domain.repository.RecoveryRepository
import retrofit2.HttpException
import javax.inject.Inject

class RecoveryRepositoryImpl @Inject constructor(
    private val api: CalisthenicsApi
) : RecoveryRepository {

    override suspend fun submitCheckin(
        draft: RecoveryCheckinDraft,
        date: String?
    ): Result<RecoveryCheckinResult> = runCatching {
        api.upsertRecoveryCheckin(draft.toRequestDto(date)).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getCheckins(days: Int): Result<List<RecoveryCheckin>> = runCatching {
        api.getRecoveryCheckins(days.coerceIn(1, 90)).toCheckins()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getCurrentAssessment(): Result<RecoveryAssessment> = runCatching {
        api.getCurrentRecoveryAssessment().toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getAssessments(limit: Int): Result<List<RecoveryAssessment>> = runCatching {
        api.getRecoveryAssessments(limit.coerceIn(1, 100)).toAssessments()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getTrend(days: Int): Result<List<RecoveryTrendPoint>> = runCatching {
        api.getRecoveryTrend(days.coerceIn(7, 30)).toTrendPoints()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getCurrentMonitoring(): Result<RecoveryMonitoringSession?> = runCatching {
        val response = api.getCurrentRecoveryMonitoring()
        when {
            response.code() == 204 || response.code() == 404 -> null
            response.isSuccessful -> response.body()?.toDomain()
            else -> throw HttpException(response)
        }
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun startMonitoring(
        durationDays: Int,
        conversationId: Long?
    ): Result<RecoveryMonitoringSession> = runCatching {
        api.startRecoveryMonitoring(
            StartMonitoringRequestDto(
                durationDays = durationDays.coerceIn(3, 5),
                conversationId = conversationId
            )
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun completeMonitoring(id: Long): Result<RecoveryMonitoringSession> = runCatching {
        api.completeRecoveryMonitoring(id).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun cancelMonitoring(id: Long): Result<Unit> = runCatching {
        val response = api.cancelRecoveryMonitoring(id)
        if (!response.isSuccessful && response.code() != 204) {
            throw HttpException(response)
        }
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun createDeloadPreview(
        assessmentId: Long?,
        sessionId: Long?,
        durationDays: Int?
    ): Result<DeloadPlanPreview> = runCatching {
        api.createDeloadPreview(
            DeloadPreviewRequestDto(
                assessmentId = assessmentId,
                sessionId = sessionId,
                durationDays = durationDays?.coerceIn(3, 14)
            )
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getDeloadPreview(adjustmentId: Long): Result<DeloadPlanPreview> = runCatching {
        api.getDeloadPreview(adjustmentId).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun approveDeload(
        adjustmentId: Long,
        activate: Boolean
    ): Result<DeloadPlanPreview> = runCatching {
        api.approveDeloadPlan(
            adjustmentId = adjustmentId,
            request = DeloadApproveRequestDto(activate = activate)
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun rejectDeload(adjustmentId: Long): Result<Unit> = runCatching {
        val response = api.rejectDeloadPlan(adjustmentId)
        if (!response.isSuccessful && response.code() != 204) {
            throw HttpException(response)
        }
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }
}

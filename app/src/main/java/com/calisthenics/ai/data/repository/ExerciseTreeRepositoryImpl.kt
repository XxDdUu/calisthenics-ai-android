package com.calisthenics.ai.data.repository

import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.remote.api.CalisthenicsApi
import com.calisthenics.ai.data.remote.api.NetworkErrorParser
import com.calisthenics.ai.data.remote.dto.UpdateExerciseTreeNodeRequestDto
import com.calisthenics.ai.domain.model.AdminExerciseTreeAudit
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseTree
import com.calisthenics.ai.domain.model.ExerciseTreeCategories
import com.calisthenics.ai.domain.model.ExerciseTreeCategoryType
import com.calisthenics.ai.domain.model.ExerciseTreeExerciseDetail
import com.calisthenics.ai.domain.model.ExerciseTreeNode
import com.calisthenics.ai.domain.model.ExerciseTreeUserProgress
import com.calisthenics.ai.domain.repository.ExerciseTreeRepository
import javax.inject.Inject

class ExerciseTreeRepositoryImpl @Inject constructor(
    private val api: CalisthenicsApi
) : ExerciseTreeRepository {

    override suspend fun getCategories(): Result<ExerciseTreeCategories> = runCatching {
        api.getExerciseTreeCategories().toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getTree(
        category: ExerciseTreeCategoryType,
        subcategory: String?,
        difficulty: DifficultyLevel?,
        search: String?
    ): Result<ExerciseTree> = runCatching {
        api.getExerciseTree(
            category = category.name,
            subcategory = subcategory?.takeIf { it.isNotBlank() },
            difficulty = difficulty?.takeIf { it != DifficultyLevel.UNKNOWN }?.name,
            search = search?.takeIf { it.isNotBlank() }
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getSubcategoryTree(
        category: ExerciseTreeCategoryType,
        subcategory: String,
        difficulty: DifficultyLevel?,
        search: String?
    ): Result<ExerciseTree> = runCatching {
        api.getExerciseTreeSubcategory(
            category = category.name,
            subcategory = subcategory,
            difficulty = difficulty?.takeIf { it != DifficultyLevel.UNKNOWN }?.name,
            search = search?.takeIf { it.isNotBlank() }
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getExerciseDetail(
        exerciseId: Long,
        preferredCategory: ExerciseTreeCategoryType?
    ): Result<ExerciseTreeExerciseDetail> = runCatching {
        api.getExerciseTreeExerciseDetail(
            exerciseId = exerciseId,
            category = preferredCategory?.name
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getUserProgress(): Result<ExerciseTreeUserProgress> = runCatching {
        api.getExerciseTreeUserProgress().toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun getAdminAuditReport(): Result<AdminExerciseTreeAudit> = runCatching {
        api.getAdminExerciseTreeAudit().toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }

    override suspend fun updateNodeClassification(
        nodeId: Long,
        progressionDifficulty: DifficultyLevel?,
        difficultyValidated: Boolean?,
        syncCatalogDifficulty: Boolean?,
        needsManualReview: Boolean?,
        reviewNotes: String?
    ): Result<ExerciseTreeNode> = runCatching {
        api.updateAdminExerciseTreeNode(
            nodeId = nodeId,
            request = UpdateExerciseTreeNodeRequestDto(
                progressionDifficulty = progressionDifficulty?.takeIf { it != DifficultyLevel.UNKNOWN }?.name,
                difficultyValidated = difficultyValidated,
                syncCatalogDifficulty = syncCatalogDifficulty,
                needsManualReview = needsManualReview,
                reviewNotes = reviewNotes
            )
        ).toDomain()
    }.recoverCatching {
        throw Exception(NetworkErrorParser.toUserMessage(it), it)
    }
}

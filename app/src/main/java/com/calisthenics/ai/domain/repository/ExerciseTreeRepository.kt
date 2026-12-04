package com.calisthenics.ai.domain.repository

import com.calisthenics.ai.domain.model.AdminExerciseTreeAudit
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseTree
import com.calisthenics.ai.domain.model.ExerciseTreeCategories
import com.calisthenics.ai.domain.model.ExerciseTreeCategoryType
import com.calisthenics.ai.domain.model.ExerciseTreeExerciseDetail
import com.calisthenics.ai.domain.model.ExerciseTreeNode
import com.calisthenics.ai.domain.model.ExerciseTreeUserProgress

interface ExerciseTreeRepository {

    suspend fun getCategories(): Result<ExerciseTreeCategories>

    suspend fun getTree(
        category: ExerciseTreeCategoryType,
        subcategory: String? = null,
        difficulty: DifficultyLevel? = null,
        search: String? = null
    ): Result<ExerciseTree>

    suspend fun getSubcategoryTree(
        category: ExerciseTreeCategoryType,
        subcategory: String,
        difficulty: DifficultyLevel? = null,
        search: String? = null
    ): Result<ExerciseTree>

    suspend fun getExerciseDetail(
        exerciseId: Long,
        preferredCategory: ExerciseTreeCategoryType? = null
    ): Result<ExerciseTreeExerciseDetail>

    suspend fun getUserProgress(): Result<ExerciseTreeUserProgress>

    suspend fun getAdminAuditReport(): Result<AdminExerciseTreeAudit>

    suspend fun updateNodeClassification(
        nodeId: Long,
        progressionDifficulty: DifficultyLevel? = null,
        difficultyValidated: Boolean? = null,
        syncCatalogDifficulty: Boolean? = null,
        needsManualReview: Boolean? = null,
        reviewNotes: String? = null
    ): Result<ExerciseTreeNode>
}

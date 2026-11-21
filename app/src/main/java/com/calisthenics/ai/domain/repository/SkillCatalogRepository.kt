package com.calisthenics.ai.domain.repository

import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.SkillCatalog
import com.calisthenics.ai.domain.model.SkillCategory
import com.calisthenics.ai.domain.model.SkillDetail

interface SkillCatalogRepository {
    suspend fun getSkillCatalog(
        trainingType: ExerciseTrainingType? = null,
        category: String? = null,
        search: String? = null,
        difficulty: DifficultyLevel? = null
    ): Result<SkillCatalog>

    suspend fun getSkillCategories(
        trainingType: ExerciseTrainingType? = null
    ): Result<List<SkillCategory>>

    suspend fun getSkillDetail(
        codeOrId: String,
        difficulty: DifficultyLevel? = null,
        search: String? = null
    ): Result<SkillDetail>
}

package com.calisthenics.ai.data.repository

import com.calisthenics.ai.data.mapper.toDomain
import com.calisthenics.ai.data.remote.api.CalisthenicsApi
import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.SkillCatalog
import com.calisthenics.ai.domain.model.SkillCategory
import com.calisthenics.ai.domain.model.SkillDetail
import com.calisthenics.ai.domain.repository.SkillCatalogRepository
import javax.inject.Inject

class SkillCatalogRepositoryImpl @Inject constructor(
    private val api: CalisthenicsApi
) : SkillCatalogRepository {

    override suspend fun getSkillCatalog(
        trainingType: ExerciseTrainingType?,
        category: String?,
        search: String?,
        difficulty: DifficultyLevel?
    ): Result<SkillCatalog> = runCatching {
        api.getSkillCatalog(
            trainingType = trainingType?.takeIf { it != ExerciseTrainingType.BOTH }?.name,
            category = category?.takeIf { it.isNotBlank() },
            search = search?.takeIf { it.isNotBlank() },
            difficulty = difficulty?.takeIf { it != DifficultyLevel.UNKNOWN }?.name
        ).toDomain()
    }

    override suspend fun getSkillCategories(
        trainingType: ExerciseTrainingType?
    ): Result<List<SkillCategory>> = runCatching {
        api.getSkillCategories(
            trainingType = trainingType?.takeIf { it != ExerciseTrainingType.BOTH }?.name
        ).map { it.toDomain() }
    }

    override suspend fun getSkillDetail(
        codeOrId: String,
        difficulty: DifficultyLevel?,
        search: String?
    ): Result<SkillDetail> = runCatching {
        api.getSkillDetail(
            codeOrId = codeOrId,
            difficulty = difficulty?.takeIf { it != DifficultyLevel.UNKNOWN }?.name,
            search = search?.takeIf { it.isNotBlank() }
        ).toDomain()
    }
}

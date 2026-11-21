package com.calisthenics.ai.domain.usecase

import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.ExerciseTrainingType
import com.calisthenics.ai.domain.model.SkillCatalog
import com.calisthenics.ai.domain.repository.SkillCatalogRepository
import javax.inject.Inject

class GetSkillCatalogUseCase @Inject constructor(
    private val repository: SkillCatalogRepository
) {
    suspend operator fun invoke(
        trainingType: ExerciseTrainingType? = null,
        category: String? = null,
        search: String? = null,
        difficulty: DifficultyLevel? = null
    ): Result<SkillCatalog> {
        return repository.getSkillCatalog(
            trainingType = trainingType,
            category = category,
            search = search,
            difficulty = difficulty
        )
    }
}

package com.calisthenics.ai.domain.usecase

import com.calisthenics.ai.domain.model.DifficultyLevel
import com.calisthenics.ai.domain.model.SkillDetail
import com.calisthenics.ai.domain.repository.SkillCatalogRepository
import javax.inject.Inject

class GetSkillDetailUseCase @Inject constructor(
    private val repository: SkillCatalogRepository
) {
    suspend operator fun invoke(
        codeOrId: String,
        difficulty: DifficultyLevel? = null,
        search: String? = null
    ): Result<SkillDetail> {
        return repository.getSkillDetail(
            codeOrId = codeOrId,
            difficulty = difficulty,
            search = search
        )
    }
}

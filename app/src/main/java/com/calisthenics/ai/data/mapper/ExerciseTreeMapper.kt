package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.dto.*
import com.calisthenics.ai.domain.model.*

fun MasteryCriteriaDto.toDomain(): MasteryCriteria = MasteryCriteria(
    criteriaType = criteriaType ?: "COMPLETED_SESSIONS",
    targetReps = targetReps,
    targetSets = targetSets,
    targetHoldSeconds = targetHoldSeconds,
    targetWeightKg = targetWeightKg,
    minCompletedSessions = minCompletedSessions ?: 3,
    summary = summary.orEmpty()
)

fun ExerciseNodeProgressDto.toDomain(): ExerciseNodeProgress = ExerciseNodeProgress(
    exerciseId = exerciseId,
    status = ExerciseNodeProgressStatus.fromRaw(status),
    progressPercent = progressPercent.coerceIn(0, 100),
    completedSessions = completedSessions,
    qualifyingSessions = qualifyingSessions,
    requiredSessions = requiredSessions.coerceAtLeast(1),
    bestReps = bestReps,
    bestHoldSeconds = bestHoldSeconds,
    bestWeightKg = bestWeightKg,
    personalRecordCount = personalRecordCount,
    prerequisitesMet = prerequisitesMet,
    unmetPrerequisiteExerciseIds = unmetPrerequisiteExerciseIds.orEmpty(),
    statusReason = statusReason.orEmpty()
)

fun ExerciseTreeCategorySummaryDto.toDomain(): ExerciseTreeCategorySummary {
    val parsedCounts = difficultyCounts.orEmpty().mapNotNull { (key, value) ->
        parseDifficultyOrNull(key)?.let { it to value }
    }.toMap()
    return ExerciseTreeCategorySummary(
        trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
        subcategoryKey = subcategoryKey,
        displayName = displayName.ifBlank { subcategoryKey },
        description = description.orEmpty(),
        displayOrder = displayOrder,
        exerciseCount = exerciseCount,
        missingNodeCount = missingNodeCount,
        difficultyCounts = parsedCounts
    )
}

fun ExerciseTreeCategoriesResponseDto.toDomain(): ExerciseTreeCategories = ExerciseTreeCategories(
    totalServerExercises = totalServerExercises,
    calisthenicsExerciseCount = calisthenicsExerciseCount,
    gymExerciseCount = gymExerciseCount,
    calisthenicsCategories = calisthenicsCategories.orEmpty().map { it.toDomain() },
    gymCategories = gymCategories.orEmpty().map { it.toDomain() }
)

fun ExerciseTreeNodeDto.toDomain(): ExerciseTreeNode = ExerciseTreeNode(
    nodeId = nodeId,
    exerciseId = exerciseId,
    code = code.orEmpty(),
    name = name ?: "Unknown Exercise",
    trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
    subcategoryKey = subcategoryKey,
    subcategoryDisplayName = subcategoryDisplayName ?: subcategoryKey,
    progressionDifficulty = parseDifficulty(progressionDifficulty),
    catalogDifficulty = parseDifficulty(catalogDifficulty),
    difficultyValidated = difficultyValidated,
    treeTier = treeTier,
    branchKey = branchKey,
    branchLabel = branchLabel.ifBlank { branchKey },
    branchOrder = branchOrder,
    primaryPlacement = primaryPlacement,
    equipment = equipment.orEmpty(),
    targetMuscles = targetMuscles.orEmpty(),
    primaryMuscles = primaryMuscleIds.orEmpty().mapNotNull { CanonicalMuscleId.fromId(it) }.distinct(),
    secondaryMuscles = secondaryMuscleIds.orEmpty().mapNotNull { CanonicalMuscleId.fromId(it) }.distinct(),
    imageUrl = imageUrl?.toHttpsUrl(),
    videoUrl = videoUrl?.toHttpsUrl(),
    hasMedia = hasMedia,
    recommendedSets = recommendedSets,
    recommendedReps = recommendedReps,
    recommendedRestSeconds = recommendedRestSeconds,
    masteryCriteria = masteryCriteria?.toDomain(),
    progress = progress?.toDomain(),
    needsManualReview = needsManualReview,
    reviewNotes = reviewNotes
)

fun ExerciseProgressionEdgeDto.toDomain(): ExerciseProgressionEdge = ExerciseProgressionEdge(
    edgeId = edgeId,
    sourceExerciseId = sourceExerciseId,
    sourceExerciseCode = sourceExerciseCode.orEmpty(),
    sourceExerciseName = sourceExerciseName.orEmpty(),
    targetExerciseId = targetExerciseId,
    targetExerciseCode = targetExerciseCode.orEmpty(),
    targetExerciseName = targetExerciseName.orEmpty(),
    trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
    relationType = ProgressionRelationType.fromRaw(relationType),
    branchLabel = branchLabel.orEmpty(),
    notes = notes.orEmpty(),
    displayOrder = displayOrder
)

fun ExerciseTreeMissingNodeDto.toDomain(): ExerciseTreeMissingNode = ExerciseTreeMissingNode(
    id = id,
    trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
    subcategoryKey = subcategoryKey,
    branchKey = branchKey,
    suggestedName = suggestedName,
    targetDifficulty = parseDifficulty(targetDifficulty),
    afterExerciseCode = afterExerciseCode,
    beforeExerciseCode = beforeExerciseCode,
    reason = reason.orEmpty()
)

fun ExerciseTreeResponseDto.toDomain(): ExerciseTree = ExerciseTree(
    trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
    subcategoryKey = subcategoryKey,
    subcategoryDisplayName = subcategoryDisplayName,
    totalServerExercises = totalServerExercises,
    treeExerciseCount = treeExerciseCount,
    filteredExerciseCount = filteredExerciseCount,
    categories = categories.orEmpty().map { it.toDomain() },
    nodes = nodes.orEmpty().map { it.toDomain() },
    edges = edges.orEmpty().map { it.toDomain() },
    missingNodes = missingNodes.orEmpty().map { it.toDomain() }
)

fun ExerciseProgressionLinkDto.toDomain(): ExerciseProgressionLink = ExerciseProgressionLink(
    edgeId = edgeId,
    exerciseId = exerciseId,
    code = code.orEmpty(),
    name = name ?: "Unknown Exercise",
    difficulty = parseDifficulty(difficulty),
    trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
    subcategoryKey = subcategoryKey,
    relationType = ProgressionRelationType.fromRaw(relationType),
    branchLabel = branchLabel.orEmpty(),
    notes = notes.orEmpty(),
    progressStatus = progressStatus?.let { ExerciseNodeProgressStatus.fromRaw(it) }
)

fun ExercisePlacementDto.toDomain(): ExercisePlacement = ExercisePlacement(
    nodeId = nodeId,
    trainingType = ExerciseTreeCategoryType.fromRaw(trainingType),
    subcategoryKey = subcategoryKey,
    subcategoryDisplayName = subcategoryDisplayName ?: subcategoryKey,
    progressionDifficulty = parseDifficulty(progressionDifficulty),
    branchKey = branchKey.orEmpty(),
    branchLabel = branchLabel.orEmpty(),
    primaryPlacement = primaryPlacement
)

fun ExerciseTreeExerciseDetailResponseDto.toDomain(): ExerciseTreeExerciseDetail {
    val resolvedMedia = buildList {
        mediaItems.orEmpty().forEachIndexed { index, item ->
            item.toDomainOrNull(index)?.let(::add)
        }
        imageUrl?.takeIf(String::isNotBlank)?.let { img ->
            val secure = img.toHttpsUrl()
            if (none { it.type == ExerciseMediaType.IMAGE && it.url == secure }) {
                add(ExerciseMedia(ExerciseMediaType.IMAGE, secure, displayOrder = size))
            }
        }
        videoUrl?.takeIf(String::isNotBlank)?.let { vid ->
            val secure = vid.toHttpsUrl()
            if (none { it.type == ExerciseMediaType.VIDEO && it.url == secure }) {
                add(ExerciseMedia(ExerciseMediaType.VIDEO, secure, displayOrder = size))
            }
        }
    }.sortedWith(compareBy<ExerciseMedia> { it.displayOrder }.thenBy { it.type.ordinal })

    val domainCategory = runCatching {
        ExerciseCategory.valueOf(exerciseCategory?.uppercase() ?: "UNKNOWN")
    }.getOrDefault(ExerciseCategory.UNKNOWN)

    val explicitPrimary = mutableListOf<CanonicalMuscleId>()
    val explicitSecondary = mutableListOf<CanonicalMuscleId>()
    primaryMuscles.orEmpty().mapNotNullTo(explicitPrimary) { CanonicalMuscleId.fromId(it) }
    primaryMuscleIds.orEmpty().mapNotNullTo(explicitPrimary) { CanonicalMuscleId.fromId(it) }
    secondaryMuscleIds.orEmpty().mapNotNullTo(explicitSecondary) { CanonicalMuscleId.fromId(it) }
    muscleTargets.orEmpty().forEach { target ->
        val m = CanonicalMuscleId.fromId(target.muscleId)
            ?: CanonicalMuscleId.fromId(target.displayName)
            ?: return@forEach
        when (target.role?.trim()?.uppercase()) {
            "PRIMARY" -> explicitPrimary += m
            "SECONDARY" -> explicitSecondary += m
        }
    }
    val muscleProfile = if (explicitPrimary.isNotEmpty() || explicitSecondary.isNotEmpty()) {
        ExerciseMuscleProfile.normalize(explicitPrimary, explicitSecondary)
    } else {
        CanonicalMuscleId.resolveFromLegacyText(
            targetMuscles = targetMuscles,
            secondaryMuscles = secondaryMuscles,
            exerciseCode = code,
            category = domainCategory
        )
    }

    return ExerciseTreeExerciseDetail(
        nodeId = nodeId,
        exerciseId = exerciseId,
        code = code.orEmpty(),
        name = name ?: "Unknown Exercise",
        exerciseTrainingType = ExerciseTrainingType.fromRaw(exerciseTrainingType),
        exerciseCategory = domainCategory,
        treeCategory = ExerciseTreeCategoryType.fromRaw(treeCategory),
        subcategoryKey = subcategoryKey,
        subcategoryDisplayName = subcategoryDisplayName,
        catalogDifficulty = parseDifficulty(catalogDifficulty),
        progressionDifficulty = parseDifficulty(progressionDifficulty),
        difficultyValidated = difficultyValidated,
        branchKey = branchKey,
        branchLabel = branchLabel,
        description = description.orEmpty(),
        instructions = instructions.orEmpty(),
        equipment = equipment.orEmpty(),
        targetMuscles = targetMuscles.orEmpty(),
        secondaryMusclesText = secondaryMuscles.orEmpty(),
        primaryMuscles = muscleProfile.primaryMuscles,
        secondaryMuscles = muscleProfile.secondaryMuscles,
        mediaItems = resolvedMedia,
        recommendedSets = recommendedSets,
        recommendedReps = recommendedReps,
        recommendedRestSeconds = recommendedRestSeconds,
        commonMistakes = commonMistakes.orEmpty(),
        safetyConsiderations = safetyConsiderations.orEmpty(),
        progressionNotes = progressionNotes.orEmpty(),
        videoAnalysisSupported = videoAnalysisSupported ?: false,
        masteryCriteria = masteryCriteria?.toDomain(),
        progress = progress?.toDomain(),
        previousProgressions = previousProgressions.orEmpty().map { it.toDomain() },
        nextProgressions = nextProgressions.orEmpty().map { it.toDomain() },
        alternativeProgressions = alternativeProgressions.orEmpty().map { it.toDomain() },
        regressions = regressions.orEmpty().map { it.toDomain() },
        relatedSkills = relatedSkills.orEmpty().map { it.toDomain() },
        prerequisites = prerequisites.orEmpty().map { it.toDomain() },
        placements = placements.orEmpty().map { it.toDomain() },
        aiPromptSuggestions = aiPromptSuggestions.orEmpty(),
        needsManualReview = needsManualReview,
        reviewNotes = reviewNotes
    )
}

fun ExerciseTreeUserProgressResponseDto.toDomain(): ExerciseTreeUserProgress = ExerciseTreeUserProgress(
    userId = userId,
    totalTrackedExercises = totalTrackedExercises,
    masteredCount = masteredCount,
    inProgressCount = inProgressCount,
    availableCount = availableCount,
    lockedCount = lockedCount,
    progressByExerciseId = progressByExerciseId.orEmpty().mapValues { it.value.toDomain() }
)

fun AdminExerciseTreeAuditItemDto.toDomain(): AdminExerciseTreeAuditItem = AdminExerciseTreeAuditItem(
    exerciseId = exerciseId,
    nodeId = nodeId,
    code = code.orEmpty(),
    name = name ?: "Unknown Exercise",
    status = status ?: "PUBLISHED",
    active = active,
    catalogDifficulty = parseDifficulty(catalogDifficulty),
    progressionDifficulty = progressionDifficulty?.let { parseDifficulty(it) },
    trainingType = trainingType,
    subcategoryKey = subcategoryKey,
    missingFields = missingFields.orEmpty(),
    reviewNotes = reviewNotes
)

fun AdminExerciseTreeAuditResponseDto.toDomain(): AdminExerciseTreeAudit = AdminExerciseTreeAudit(
    totalExistingExercises = totalExistingExercises,
    publishedExercises = publishedExercises,
    nonPublishedOrInactiveExercises = nonPublishedOrInactiveExercises,
    exercisesClassified = exercisesClassified,
    exercisesUnclassified = exercisesUnclassified,
    exercisesMissingMetadataCount = exercisesMissingMetadataCount,
    exercisesWithoutRelationshipsCount = exercisesWithoutRelationshipsCount,
    exercisesRequiringManualReviewCount = exercisesRequiringManualReviewCount,
    totalProgressionEdges = totalProgressionEdges,
    missingProgressionNodesCount = missingProgressionNodesCount,
    exercisesMissingMetadata = exercisesMissingMetadata.orEmpty().map { it.toDomain() },
    exercisesWithoutRelationships = exercisesWithoutRelationships.orEmpty().map { it.toDomain() },
    exercisesRequiringManualReview = exercisesRequiringManualReview.orEmpty().map { it.toDomain() },
    missingProgressionNodes = missingProgressionNodes.orEmpty().map { it.toDomain() }
)

private fun parseDifficulty(raw: String?): DifficultyLevel =
    parseDifficultyOrNull(raw) ?: DifficultyLevel.UNKNOWN

private fun parseDifficultyOrNull(raw: String?): DifficultyLevel? =
    DifficultyLevel.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }

private fun String.toHttpsUrl(): String =
    if (startsWith("http://", ignoreCase = true)) {
        "https://${substring("http://".length)}"
    } else {
        this
    }

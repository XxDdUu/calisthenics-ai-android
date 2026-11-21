package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.dto.AdminAiChatResponseDto
import com.calisthenics.ai.data.remote.dto.BulkExerciseGenerationItemDto
import com.calisthenics.ai.data.remote.dto.BulkExerciseGenerationJobDto
import com.calisthenics.ai.data.remote.dto.AdminConfirmationDecisionResponseDto
import com.calisthenics.ai.data.remote.dto.AdminPendingConfirmationDto
import com.calisthenics.ai.data.remote.dto.ExerciseDraftBatchResultDto
import com.calisthenics.ai.data.remote.dto.GettingStartedCampaignAnalyticsDto
import com.calisthenics.ai.data.remote.dto.GettingStartedCampaignSummaryDto
import com.calisthenics.ai.data.remote.dto.GettingStartedProgramPreviewDto
import com.calisthenics.ai.data.remote.dto.AdminAiConversationSummaryDto
import com.calisthenics.ai.data.remote.dto.AdminAiMessageDto
import com.calisthenics.ai.data.remote.dto.AdminAiRecommendationDto
import com.calisthenics.ai.data.remote.dto.AdminDashboardDto
import com.calisthenics.ai.data.remote.dto.AdminExerciseDeleteResponseDto
import com.calisthenics.ai.data.remote.dto.AdminExerciseDto
import com.calisthenics.ai.data.remote.dto.AdminExerciseStatsDto
import com.calisthenics.ai.data.remote.dto.AdminExerciseUsageStatDto
import com.calisthenics.ai.data.remote.dto.AdminGoalStatDto
import com.calisthenics.ai.data.remote.dto.AdminInactiveUsersSummaryDto
import com.calisthenics.ai.data.remote.dto.AdminPageDto
import com.calisthenics.ai.data.remote.dto.AdminPlanAdherenceSummaryDto
import com.calisthenics.ai.data.remote.dto.AdminPlatformOverviewDto
import com.calisthenics.ai.data.remote.dto.AdminProgramEngagementStatDto
import com.calisthenics.ai.data.remote.dto.AdminSkillFocusStatDto
import com.calisthenics.ai.data.remote.dto.AdminTrainingAnalyticsDto
import com.calisthenics.ai.data.remote.dto.AdminUserDto
import com.calisthenics.ai.data.remote.dto.AdminWorkoutPlanDetailDto
import com.calisthenics.ai.data.remote.dto.AdminWorkoutPlanDto
import com.calisthenics.ai.data.remote.dto.AdminWorkoutSessionDetailDto
import com.calisthenics.ai.data.remote.dto.AdminWorkoutSessionDto
import com.calisthenics.ai.data.remote.dto.ExerciseRecommendationPayloadDto
import com.calisthenics.ai.data.remote.dto.OperationalRecommendationPayloadDto
import com.calisthenics.ai.data.remote.dto.ProgramDayPayloadDto
import com.calisthenics.ai.data.remote.dto.ProgramExercisePayloadDto
import com.calisthenics.ai.data.remote.dto.WorkoutProgramRecommendationPayloadDto
import com.calisthenics.ai.domain.model.AdminAiChatResponse
import com.calisthenics.ai.domain.model.BulkExerciseGenerationItem
import com.calisthenics.ai.domain.model.BulkExerciseGenerationJob
import com.calisthenics.ai.domain.model.AdminConfirmationDecision
import com.calisthenics.ai.domain.model.ExerciseDraftBatchResult
import com.calisthenics.ai.domain.model.AdminPendingConfirmation
import com.calisthenics.ai.domain.model.GettingStartedCampaignAnalytics
import com.calisthenics.ai.domain.model.GettingStartedCampaignSummary
import com.calisthenics.ai.domain.model.GettingStartedProgramPreview
import com.calisthenics.ai.domain.model.AdminAiConversationSummary
import com.calisthenics.ai.domain.model.AdminAiMessage
import com.calisthenics.ai.domain.model.AdminAiRecommendation
import com.calisthenics.ai.domain.model.AdminDashboard
import com.calisthenics.ai.domain.model.AdminExercise
import com.calisthenics.ai.domain.model.AdminExerciseDeleteResult
import com.calisthenics.ai.domain.model.AdminExerciseStats
import com.calisthenics.ai.domain.model.AdminExerciseUsageStat
import com.calisthenics.ai.domain.model.AdminGoalStat
import com.calisthenics.ai.domain.model.AdminInactiveUsersSummary
import com.calisthenics.ai.domain.model.AdminPage
import com.calisthenics.ai.domain.model.AdminPlanAdherenceSummary
import com.calisthenics.ai.domain.model.AdminPlatformOverview
import com.calisthenics.ai.domain.model.AdminProgramDay
import com.calisthenics.ai.domain.model.AdminProgramEngagementStat
import com.calisthenics.ai.domain.model.AdminProgramExercise
import com.calisthenics.ai.domain.model.AdminSkillFocusStat
import com.calisthenics.ai.domain.model.AdminTrainingAnalytics
import com.calisthenics.ai.domain.model.AdminUser
import com.calisthenics.ai.domain.model.AdminWorkoutPlan
import com.calisthenics.ai.domain.model.AdminWorkoutPlanDetail
import com.calisthenics.ai.domain.model.AdminWorkoutSession
import com.calisthenics.ai.domain.model.AdminWorkoutSessionDetail
import com.calisthenics.ai.domain.model.ExerciseRecommendationDetails
import com.calisthenics.ai.domain.model.Gender
import com.calisthenics.ai.domain.model.OperationalRecommendationDetails
import com.calisthenics.ai.domain.model.WorkoutProgramRecommendationDetails
import com.calisthenics.ai.data.remote.dto.AdminBucketCountDto
import com.calisthenics.ai.data.remote.dto.AdminCoachClientStatisticsDto
import com.calisthenics.ai.data.remote.dto.AdminCoachProfileSummaryDto
import com.calisthenics.ai.data.remote.dto.AdminCoachRelationshipItemDto
import com.calisthenics.ai.data.remote.dto.AdminExperienceComparisonItemDto
import com.calisthenics.ai.data.remote.dto.AdminGlobalUserStatisticsDto
import com.calisthenics.ai.data.remote.dto.AdminGlobalUserSummaryDto
import com.calisthenics.ai.data.remote.dto.AdminPagedResultDto
import com.calisthenics.ai.data.remote.dto.AdminPlatformEngagementDto
import com.calisthenics.ai.data.remote.dto.AdminSkillImproverItemDto
import com.calisthenics.ai.data.remote.dto.AdminTimeRangeMetadataDto
import com.calisthenics.ai.data.remote.dto.AdminToolExecutionRecordDto
import com.calisthenics.ai.data.remote.dto.AdminUserActivityDto
import com.calisthenics.ai.data.remote.dto.AdminUserDetailDossierDto
import com.calisthenics.ai.data.remote.dto.AdminUserPersonalRecordsDto
import com.calisthenics.ai.data.remote.dto.AdminUserProgressDto
import com.calisthenics.ai.data.remote.dto.AdminUserSegmentFilterRequestDto
import com.calisthenics.ai.data.remote.dto.AdminUserSegmentsDto
import com.calisthenics.ai.data.remote.dto.AdminUserWorkoutHistoryDto
import com.calisthenics.ai.domain.model.AdminBucketCount
import com.calisthenics.ai.domain.model.AdminCoachClientStatistics
import com.calisthenics.ai.domain.model.AdminCoachProfileSummary
import com.calisthenics.ai.domain.model.AdminCoachRelationshipItem
import com.calisthenics.ai.domain.model.AdminExperienceComparison
import com.calisthenics.ai.domain.model.AdminGlobalUserStatistics
import com.calisthenics.ai.domain.model.AdminGlobalUserSummary
import com.calisthenics.ai.domain.model.AdminPlatformEngagement
import com.calisthenics.ai.domain.model.AdminSkillImprover
import com.calisthenics.ai.domain.model.AdminTimeRange
import com.calisthenics.ai.domain.model.AdminToolExecution
import com.calisthenics.ai.domain.model.AdminUserActivity
import com.calisthenics.ai.domain.model.AdminUserDetailDossier
import com.calisthenics.ai.domain.model.AdminUserPersonalRecords
import com.calisthenics.ai.domain.model.AdminUserProgress
import com.calisthenics.ai.domain.model.AdminUserSegmentFilter
import com.calisthenics.ai.domain.model.AdminUserSegments
import com.calisthenics.ai.domain.model.AdminUserWorkoutHistory

fun AdminDashboardDto.toDomain() = AdminDashboard(
    totalUsers,
    totalClients,
    totalCoaches,
    totalAdmins,
    totalWorkoutSessions,
    totalWorkoutPlans,
    totalExercises
)

fun AdminUserDto.toDomain(): AdminUser {
    val isAdminRole = role.equals("ROLE_ADMIN", ignoreCase = true)
    val resolvedTier = membershipTier?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        ?: if (isAdminRole) "ADMIN" else "FREE"
    val resolvedSource = membershipSource?.trim()?.takeIf { it.isNotBlank() }
        ?: when {
            isAdminRole -> "ADMIN Role"
            adminGrantedPro -> "Admin Grant"
            paidPro || resolvedTier == "PRO" -> "Subscription"
            else -> "Default"
        }
    return AdminUser(
        id = id,
        email = email,
        fullName = fullName,
        role = role,
        hasCoachProfile = hasCoachProfile,
        hasClientProfile = hasClientProfile,
        createdAt = createdAt,
        gender = Gender.fromApi(gender),
        membershipTier = resolvedTier,
        membershipSource = resolvedSource,
        unlimited = unlimited || isAdminRole || adminGrantedPro,
        paidPro = paidPro,
        adminGrantedPro = adminGrantedPro,
        adminProStatus = adminProStatus ?: if (adminGrantedPro) "ACTIVE" else "NONE",
        adminProGrantSource = adminProGrantSource,
        grantedByAdminId = grantedByAdminId,
        adminProGrantedAt = adminProGrantedAt,
        revokedByAdminId = revokedByAdminId,
        adminProRevokedAt = adminProRevokedAt,
        adminProReason = adminProReason
    )
}

fun <T, R> AdminPageDto<T>.toDomain(map: (T) -> R) = AdminPage(
    content = content.safeMap(map),
    page = page,
    size = size,
    totalElements = totalElements,
    totalPages = totalPages,
    hasNext = hasNext
)

fun AdminWorkoutPlanDto.toDomain() = AdminWorkoutPlan(
    id,
    userId,
    userEmail,
    userFullName,
    name,
    splitType,
    createdAt,
    updatedAt
)

fun AdminWorkoutPlanDetailDto.toDomain() = AdminWorkoutPlanDetail(
    userId,
    userEmail,
    userFullName,
    workoutPlan.toDomain()
)

fun AdminWorkoutSessionDto.toDomain() = AdminWorkoutSession(
    id,
    userId,
    userEmail,
    userFullName,
    title,
    workoutDate,
    status,
    workoutPlanId,
    workoutPlanName,
    createdAt,
    startedAt,
    completedAt
)

fun AdminWorkoutSessionDetailDto.toDomain() = AdminWorkoutSessionDetail(
    userId,
    userEmail,
    userFullName,
    workoutSession.toDomain()
)

fun AdminExerciseDto.toDomain() = mapWithValidation("exercise") {
    val validName = requireMappedNotBlank(name, "name", "Exercise record #$id is missing a name.")
    val validCategory = category?.trim()?.takeIf { it.isNotBlank() }
        ?: throw com.calisthenics.ai.data.remote.api.ResponseMappingException(
            message = "Exercise '$validName' is missing a valid category.",
            fieldName = "category"
        )
    val validDifficulty = difficulty?.trim()?.takeIf { it.isNotBlank() }
        ?: throw com.calisthenics.ai.data.remote.api.ResponseMappingException(
            message = "Exercise '$validName' is missing a valid difficulty.",
            fieldName = "difficulty"
        )
    AdminExercise(
        id = id,
        name = validName,
        code = code?.takeIf { it.isNotBlank() } ?: validName.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_'),
        category = validCategory,
        difficulty = validDifficulty,
        description = description,
        targetMuscles = targetMuscles,
        instructions = instructions,
        imageUrl = imageUrl,
        videoUrl = videoUrl,
        equipment = equipment,
        active = active,
        createdAt = createdAt,
        planReferencesCount = planReferencesCount,
        sessionReferencesCount = sessionReferencesCount,
        canDelete = canDelete,
        mediaItems = mediaItems.safeMapIndexedNotNull { index, item -> item.toDomainOrNull(index) },
        status = status?.takeIf { it.isNotBlank() } ?: if (active) "PUBLISHED" else "DRAFT",
        origin = origin?.takeIf { it.isNotBlank() } ?: "MANUAL",
        trainingType = trainingType?.takeIf { it.isNotBlank() } ?: "CALISTHENICS",
        secondaryMuscles = secondaryMuscles,
        exerciseType = exerciseType,
        recommendedSets = recommendedSets,
        recommendedReps = recommendedReps,
        recommendedRestSeconds = recommendedRestSeconds,
        commonMistakes = commonMistakes,
        safetyConsiderations = safetyConsiderations,
        progressionNotes = progressionNotes,
        aliases = aliases
    )
}

fun AdminExerciseStatsDto.toDomain() = AdminExerciseStats(
    totalCount = totalCount,
    publishedCount = publishedCount,
    draftCount = draftCount,
    aiRecommendedCount = aiRecommendedCount
)

fun AdminExerciseDeleteResponseDto.toDomain() = AdminExerciseDeleteResult(
    success = success,
    softDeleted = softDeleted,
    message = message
)

fun AdminAiConversationSummaryDto.toDomain() = AdminAiConversationSummary(
    id = id,
    title = title?.takeIf { it.isNotBlank() } ?: "Conversation #$id",
    lastMessagePreview = lastMessagePreview,
    lastMessageRole = lastMessageRole,
    lastInteractionAt = lastInteractionAt,
    createdAt = createdAt,
    messageCount = messageCount
)

fun AdminAiMessageDto.toDomain() = mapWithValidation("Admin AI message") {
    val validRole = requireMappedNotBlank(role, "role", "Admin AI message is missing a role.")
    val validContent = requireMappedField(content, "content", "Admin AI message is missing content.")
    AdminAiMessage(
        id = id ?: 0L,
        conversationId = conversationId ?: 0L,
        role = validRole,
        content = validContent,
        intent = intent,
        createdAt = createdAt
    )
}

fun AdminAiChatResponseDto.toDomain() = mapWithValidation("Admin AI chat") {
    val validConversationId = requireMappedField(
        conversationId,
        "conversationId",
        "Admin AI response is missing conversation ID."
    )
    val validAssistant = requireMappedField(
        assistantMessage,
        "assistantMessage",
        "Admin AI response is missing the assistant reply."
    ).toDomain()

    AdminAiChatResponse(
        conversationId = validConversationId,
        conversationTitle = conversationTitle,
        userMessage = userMessage?.toDomain(),
        assistantMessage = validAssistant,
        intent = intent,
        recommendations = recommendations.safeMap { it.toDomain() },
        platformOverview = platformOverview?.toDomain(),
        trainingAnalytics = trainingAnalytics?.toDomain(),
        suggestedFollowUps = suggestedFollowUps.safeStrings(),
        executedTools = executedTools.safeMap { it.toDomain() },
        timeRangeUsed = timeRangeUsed?.toDomain(),
        userStatistics = userStatistics?.toDomain(),
        matchedUsers = matchedUsers.safeMap { it.toDomain() },
        inspectedUserDetail = inspectedUserDetail?.toDomain(),
        segmentAnalysis = segmentAnalysis?.toDomain(),
        platformEngagement = platformEngagement?.toDomain(),
        coachClientStatistics = coachClientStatistics?.toDomain(),
        gettingStartedProgram = gettingStartedProgram?.toDomain(),
        gettingStartedPreview = gettingStartedPreview?.toDomain(),
        activeCampaigns = activeCampaigns.safeMap { it.toDomain() },
        campaignAnalytics = campaignAnalytics?.toDomain(),
        pendingConfirmation = pendingConfirmation?.toDomain(),
        missingDataNotes = missingDataNotes.safeStrings(),
        updatedProUser = updatedProUser?.toDomain(),
        proCandidates = proCandidates.safeMap { it.toDomain() },
        createdExercises = createdExercises.safeMap { it.toDomain() },
        exerciseDraftResult = exerciseDraftResult?.toDomain(),
        bulkGenerationJob = bulkGenerationJob?.toDomain()
    )
}

fun ExerciseDraftBatchResultDto.toDomain() = ExerciseDraftBatchResult(
    success = success,
    validationFailed = validationFailed,
    errorMessage = errorMessage,
    failureReasonCode = failureReasonCode,
    category = category,
    requestedCount = requestedCount,
    createdCount = createdCount,
    validCount = validCount,
    duplicateCount = duplicateCount,
    rejectedCount = rejectedCount,
    retryCount = retryCount,
    validationErrors = validationErrors.safeStrings(),
    createdExercises = createdExercises.safeMap { it.toDomain() },
    existingDrafts = existingDrafts.safeMap { it.toDomain() },
    message = message
)

fun GettingStartedProgramPreviewDto.toDomain() = GettingStartedProgramPreview(
    program = program?.toDomain(),
    valid = valid,
    validationErrors = validationErrors.safeStrings(),
    targetAudience = targetAudience,
    audienceLabel = audienceLabel,
    eligibleAthleteCount = eligibleAthleteCount,
    totalAthleteCount = totalAthleteCount,
    estimatedAudienceSize = estimatedAudienceSize
)

fun GettingStartedCampaignSummaryDto.toDomain() = GettingStartedCampaignSummary(
    programId = programId,
    title = title,
    description = description,
    published = published,
    version = version,
    targetAudience = targetAudience,
    audienceLabel = audienceLabel,
    eligibleAthleteCount = eligibleAthleteCount,
    enrollments = enrollments,
    publishedAt = publishedAt,
    updatedAt = updatedAt,
    days = days.safeMap { it.toDomain() }
)

fun GettingStartedCampaignAnalyticsDto.toDomain() = GettingStartedCampaignAnalytics(
    programId = programId,
    programTitle = programTitle,
    published = published,
    version = version,
    targetAudience = targetAudience,
    audienceLabel = audienceLabel,
    eligibleAthleteCount = eligibleAthleteCount,
    modalImpressions = modalImpressions,
    modalDismissals = modalDismissals,
    programDetailViews = programDetailViews,
    enrollments = enrollments,
    day1Completions = day1Completions,
    day2Completions = day2Completions,
    day3Completions = day3Completions,
    day1CompletionRate = day1CompletionRate,
    day2CompletionRate = day2CompletionRate,
    day3CompletionRate = day3CompletionRate,
    completedEnrollments = completedEnrollments,
    overallCompletionRate = overallCompletionRate
)

fun AdminPendingConfirmationDto.toDomain() = AdminPendingConfirmation(
    confirmationToken = confirmationToken,
    actionType = actionType,
    status = status,
    programId = programId,
    programTitle = programTitle,
    targetAudience = targetAudience,
    audienceLabel = audienceLabel,
    eligibleAthleteCount = eligibleAthleteCount,
    summary = summary,
    createdAt = createdAt,
    expiresAt = expiresAt,
    targetUserId = targetUserId,
    targetUserName = targetUserName,
    targetUserEmail = targetUserEmail,
    targetUserCurrentTier = targetUserCurrentTier,
    targetUserMembershipSource = targetUserMembershipSource,
    targetUserPaidPro = targetUserPaidPro,
    targetUserAdminGrantedPro = targetUserAdminGrantedPro,
    reason = reason
)

fun AdminConfirmationDecisionResponseDto.toDomain() = AdminConfirmationDecision(
    confirmationToken = confirmationToken,
    actionType = actionType,
    status = status,
    conversationId = conversationId,
    reply = reply,
    execution = execution?.toDomain(),
    gettingStartedProgram = gettingStartedProgram?.toDomain(),
    activeCampaigns = activeCampaigns.safeMap { it.toDomain() },
    updatedUser = updatedUser?.toDomain()
)

fun AdminTimeRangeMetadataDto.toDomain() = AdminTimeRange(
    range = range ?: "LAST_30_DAYS",
    startDate = startDate,
    endDate = endDate,
    periodDays = periodDays
)

fun AdminToolExecutionRecordDto.toDomain() = AdminToolExecution(
    toolName = toolName.orEmpty(),
    status = status.orEmpty(),
    parametersSummary = parametersSummary,
    summary = summary,
    recordCount = recordCount,
    durationMs = durationMs,
    executedAt = executedAt
)

fun AdminBucketCountDto.toDomain() = AdminBucketCount(
    label = label.orEmpty(),
    count = count,
    percentage = percentage
)

fun AdminUserSegmentFilter.toDto() = AdminUserSegmentFilterRequestDto(
    searchQuery = searchQuery,
    experienceLevel = experienceLevel,
    fitnessGoal = fitnessGoal,
    activityStatus = activityStatus,
    inactiveDaysThreshold = inactiveDaysThreshold,
    maxCompletionRate = maxCompletionRate,
    coachRelationshipStatus = coachRelationshipStatus,
    roleFilter = roleFilter,
    skillKeyword = skillKeyword,
    naturalLanguageQuery = naturalLanguageQuery,
    includeEmail = includeEmail,
    sortBy = sortBy,
    range = range,
    startDate = startDate,
    endDate = endDate,
    page = page,
    size = size
)

fun <T, R> AdminPagedResultDto<T>.toDomain(map: (T) -> R) = AdminPage(
    content = items.safeMap(map),
    page = page,
    size = size,
    totalElements = totalElements,
    totalPages = totalPages,
    hasNext = hasNext
)

fun AdminGlobalUserSummaryDto.toDomain() = AdminGlobalUserSummary(
    userId = userId,
    fullName = fullName ?: displayName ?: "User #$userId",
    displayName = displayName,
    maskedEmail = maskedEmail,
    email = email,
    role = role ?: "ROLE_USER",
    accountCategory = accountCategory ?: "CLIENT",
    experienceLevel = experienceLevel,
    trainingExperience = trainingExperience,
    primaryGoals = primaryGoals,
    trainingInterests = trainingInterests,
    preferredFrequency = preferredFrequency,
    registeredAt = registeredAt,
    lastActivityAt = lastActivityAt,
    activityStatus = activityStatus ?: "INACTIVE",
    daysSinceLastWorkout = daysSinceLastWorkout,
    totalWorkouts = totalWorkouts,
    completedWorkouts = completedWorkouts,
    abandonedOrIncompleteWorkouts = abandonedOrIncompleteWorkouts,
    workoutCompletionRate = workoutCompletionRate,
    totalPersonalRecords = totalPersonalRecords,
    bestPrImprovementPercent = bestPrImprovementPercent,
    lastPrAchievedAt = lastPrAchievedAt,
    consistencyTrend = consistencyTrend,
    coachRelationshipStatus = coachRelationshipStatus,
    coachCount = coachCount,
    activeClientCount = activeClientCount,
    aiConversationsCount = aiConversationsCount,
    chatMessagesSentCount = chatMessagesSentCount
)

fun AdminGlobalUserStatisticsDto.toDomain() = AdminGlobalUserStatistics(
    timeRange = timeRange?.toDomain(),
    totalRegisteredUsers = totalRegisteredUsers,
    totalRegularUsers = totalRegularUsers,
    totalAdmins = totalAdmins,
    totalCoaches = totalCoaches,
    verifiedCoaches = verifiedCoaches,
    totalClients = totalClients,
    newRegistrationsInPeriod = newRegistrationsInPeriod,
    activeUsersToday = activeUsersToday,
    activeUsers7Days = activeUsers7Days,
    activeUsers30Days = activeUsers30Days,
    activeUsersInRange = activeUsersInRange,
    inactiveUsers14PlusDays = inactiveUsers14PlusDays,
    atRiskUsers7To14Days = atRiskUsers7To14Days,
    usersWithActiveCoach = usersWithActiveCoach,
    usersWithPendingCoachInvite = usersWithPendingCoachInvite,
    usersWithoutCoach = usersWithoutCoach,
    totalWorkoutsInRange = totalWorkoutsInRange,
    completedWorkoutsInRange = completedWorkoutsInRange,
    incompleteOrAbandonedWorkoutsInRange = incompleteOrAbandonedWorkoutsInRange,
    overallWorkoutCompletionRate = overallWorkoutCompletionRate,
    totalPersonalRecordsAllTime = totalPersonalRecordsAllTime,
    newPersonalRecordsInRange = newPersonalRecordsInRange,
    usersWithStalePrs30PlusDays = usersWithStalePrs30PlusDays,
    experienceLevelDistribution = experienceLevelDistribution.safeMap { it.toDomain() },
    activityStatusDistribution = activityStatusDistribution.safeMap { it.toDomain() },
    topFitnessGoals = topFitnessGoals.safeMap { it.toDomain() },
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminUserDetailDossierDto.toDomain() = AdminUserDetailDossier(
    timeRange = timeRange?.toDomain(),
    userId = userId,
    fullName = fullName ?: displayName ?: "User #$userId",
    displayName = displayName,
    maskedEmail = maskedEmail,
    email = email,
    role = role ?: "ROLE_USER",
    accountCategory = accountCategory ?: "CLIENT",
    gender = gender,
    bio = bio,
    experienceLevel = experienceLevel,
    trainingExperience = trainingExperience,
    primaryGoals = primaryGoals,
    trainingInterests = trainingInterests,
    preferredFrequency = preferredFrequency,
    coachingLanguage = coachingLanguage,
    heightCm = heightCm,
    latestWeightKg = latestWeightKg,
    latestBodyFatPercentage = latestBodyFatPercentage,
    latestMeasurementAt = latestMeasurementAt,
    inferredAvailableEquipment = inferredAvailableEquipment.safeStrings(),
    registeredAt = registeredAt,
    coachProfile = coachProfile?.toDomain(),
    workoutSummary = workoutSummary?.toDomain(),
    personalRecordsSummary = personalRecordsSummary?.toDomain(),
    progressSummary = progressSummary?.toDomain(),
    activitySummary = activitySummary?.toDomain(),
    coachRelationships = coachRelationships.safeMap { it.toDomain() },
    missingDataFields = missingDataFields.safeStrings()
)

fun AdminCoachProfileSummaryDto.toDomain() = AdminCoachProfileSummary(
    displayName = displayName,
    specialties = specialties,
    yearsExperience = yearsExperience,
    languages = languages,
    isPublic = isPublic,
    isAcceptingClients = isAcceptingClients,
    isVerified = isVerified,
    activeClientsCount = activeClientsCount,
    pendingInvitationsCount = pendingInvitationsCount
)

fun AdminCoachRelationshipItemDto.toDomain() = AdminCoachRelationshipItem(
    relationshipId = relationshipId,
    counterpartRole = counterpartRole.orEmpty(),
    counterpartUserId = counterpartUserId,
    counterpartName = counterpartName,
    status = status.orEmpty(),
    requestedByRole = requestedByRole,
    createdAt = createdAt
)

fun AdminUserWorkoutHistoryDto.toDomain() = AdminUserWorkoutHistory(
    totalSessions = totalSessions,
    completedSessions = completedSessions,
    inProgressSessions = inProgressSessions,
    scheduledSessions = scheduledSessions,
    cancelledSessions = cancelledSessions,
    completionRate = completionRate,
    totalTrainingMinutes = totalTrainingMinutes,
    averageDurationMinutes = averageDurationMinutes,
    averageSessionsPerWeek = averageSessionsPerWeek,
    consistencyTrend = consistencyTrend,
    completedExercisesCount = completedExercisesCount,
    pendingOrIncompleteExercisesCount = pendingOrIncompleteExercisesCount,
    assignedPlanNames = assignedPlans.safeMapNotNull { it.planName?.let { n -> "$n (${it.status})" } },
    personalPlanNames = personalPlans.safeMap { "${it.name}${if (it.aiGenerated) " [AI]" else ""}" },
    recentSessionLabels = recentSessions.safeMap {
        "${it.workoutDate ?: ""} • ${it.title ?: "Session #${it.sessionId}"} [${it.status}] (${it.completedExercises}/${it.totalExercises} ex)"
    },
    abandonedWorkoutLabels = abandonedOrIncompleteWorkouts.safeMap {
        "${it.workoutDate ?: ""} • ${it.title ?: "Session #${it.sessionId}"} [${it.status}]"
    },
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminUserPersonalRecordsDto.toDomain() = AdminUserPersonalRecords(
    totalRecords = totalRecords,
    recordsInRange = recordsInRange,
    averageImprovementPercent = averageImprovementPercent,
    maxImprovementPercent = maxImprovementPercent,
    lastPrAchievedAt = lastPrAchievedAt,
    daysSinceLastPr = daysSinceLastPr,
    sharedPrCount = sharedPrCount,
    coachFeedbackCount = coachFeedbackCount,
    recordSummaries = records.safeMap {
        val imp = it.improvementPercentage?.let { p -> " (+${String.format(java.util.Locale.US, "%.1f%%", p)})" } ?: ""
        "${it.exerciseName ?: "Exercise"} [${it.recordType ?: "PR"}]: ${it.recordValue ?: "-"} ${it.unit ?: ""}$imp"
    },
    feedbackSummaries = sharingAndFeedbackHistory.safeMapNotNull {
        it.coachFeedback?.let { fb -> "${it.coachName ?: "Coach"} on ${it.exerciseName ?: "PR"}: \"$fb\"" }
    },
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminUserProgressDto.toDomain() = AdminUserProgress(
    overallCompletionRate = overallCompletionRate,
    currentPeriodWorkouts = currentPeriodWorkouts,
    previousPeriodWorkouts = previousPeriodWorkouts,
    workoutVolumeDeltaPercent = workoutVolumeDeltaPercent,
    consistencyTrend = consistencyTrend,
    topExercises = exercisePerformance.safeFilterNotNull().take(6).map {
        "${it.exerciseName}: ${it.completedCount}/${it.attempts} (${String.format(java.util.Locale.US, "%.0f%%", it.completionRate)})"
    },
    strengthProgressionSummaries = strengthProgression.safeFilterNotNull().take(6).map {
        val imp = it.bestImprovementPercent?.let { p -> " best +${String.format(java.util.Locale.US, "%.1f%%", p)}" } ?: ""
        "${it.exerciseName} [${it.recordType ?: ""}]: ${it.latestValue ?: "-"} ${it.unit ?: ""}$imp"
    },
    bodyMetricSummaries = bodyMetricTrends.safeFilterNotNull().take(5).map {
        "Weight ${it.weightKg ?: "-"}kg, BF ${it.bodyFatPercentage ?: "-"}% (${it.measuredAt?.take(10) ?: ""})"
    },
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminUserActivityDto.toDomain() = AdminUserActivity(
    presenceStatus = presenceStatus,
    lastSeenAt = lastSeenAt,
    lastWorkoutAt = lastWorkoutAt,
    lastChatMessageAt = lastChatMessageAt,
    lastAiInteractionAt = lastAiInteractionAt,
    chatConversationsCount = chatConversationsCount,
    chatMessagesSentInRange = chatMessagesSentInRange,
    aiConversationsCount = aiConversationsCount,
    aiMessagesInRange = aiMessagesInRange,
    workoutPlannerRunsInRange = workoutPlannerRunsInRange,
    liveAnalysisSessionsInRange = liveAnalysisSessionsInRange,
    videoAnalysesInRange = videoAnalysesInRange,
    prRecordsLoggedInRange = prRecordsLoggedInRange,
    topAiIntents = topAiIntents.safeMap { it.toDomain() },
    privacyNotice = privacyNotice,
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminCoachClientStatisticsDto.toDomain() = AdminCoachClientStatistics(
    timeRange = timeRange?.toDomain(),
    totalCoaches = totalCoaches,
    verifiedCoaches = verifiedCoaches,
    totalRelationships = totalRelationships,
    activeRelationships = activeRelationships,
    pendingInvitations = pendingInvitations,
    clientsWithActiveCoach = clientsWithActiveCoach,
    totalAssignedPlans = totalAssignedPlans,
    activeAssignedPlans = activeAssignedPlans,
    totalSharedPrs = totalSharedPrs,
    feedbackResponseRate = feedbackResponseRate,
    topCoachNames = topCoaches.safeMap {
        "${it.coachName ?: "Coach #${it.coachUserId}"} (${it.activeClients} active, ${it.activeAssignedPlans} plans)"
    },
    unassignedCoachCandidates = unassignedCoachCandidates.safeMap { it.toDomain() },
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminPlatformEngagementDto.toDomain() = AdminPlatformEngagement(
    timeRange = timeRange?.toDomain(),
    dauCount = dauCount,
    wauCount = wauCount,
    mauCount = mauCount,
    stickinessDauToMauPercent = stickinessDauToMauPercent,
    experienceComparisons = experienceComparisons.safeMap { it.toDomain() },
    topSkillImprovers = topSkillImprovers.safeMap { it.toDomain() },
    decliningConsistencyUsers = decliningConsistencyUsers.safeMap { it.toDomain() },
    stalePrUsers = stalePrUsers.safeMap { it.toDomain() },
    totalChatMessagesInRange = chatAndAiUsageSummary?.totalChatMessagesInRange ?: 0L,
    totalAiMessagesInRange = chatAndAiUsageSummary?.totalAiMessagesInRange ?: 0L,
    workoutPlannerRunsInRange = chatAndAiUsageSummary?.workoutPlannerRunsInRange ?: 0L,
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminExperienceComparisonItemDto.toDomain() = AdminExperienceComparison(
    experienceLevel = experienceLevel.orEmpty(),
    userCount = userCount,
    activeUserCount = activeUserCount,
    activeRatePercent = activeRatePercent,
    avgWorkoutsPerUser = avgWorkoutsPerUser,
    avgCompletionRate = avgCompletionRate,
    prCount = prCount,
    avgAiInteractionsPerUser = avgAiInteractionsPerUser
)

fun AdminSkillImproverItemDto.toDomain() = AdminSkillImprover(
    userId = userId,
    fullName = fullName ?: "User #$userId",
    experienceLevel = experienceLevel,
    exerciseName = exerciseName ?: "Exercise",
    recordType = recordType,
    latestRecordValue = latestRecordValue,
    unit = unit,
    improvementPercent = improvementPercent
)

fun AdminUserSegmentsDto.toDomain() = AdminUserSegments(
    timeRange = timeRange?.toDomain(),
    segmentSummary = segmentSummary,
    matchedCount = matchedCount,
    returnedCount = returnedCount,
    page = page,
    size = size,
    totalPages = totalPages,
    users = users.safeMap { it.toDomain() },
    experienceBreakdown = experienceBreakdown.safeMap { it.toDomain() },
    activityBreakdown = activityBreakdown.safeMap { it.toDomain() },
    goalBreakdown = goalBreakdown.safeMap { it.toDomain() },
    coachStatusBreakdown = coachStatusBreakdown.safeMap { it.toDomain() },
    missingDataNotes = missingDataNotes.safeStrings()
)

fun AdminPlatformOverviewDto.toDomain() = AdminPlatformOverview(
    range = range ?: "LAST_30_DAYS",
    startDate = startDate,
    endDate = endDate,
    totalRegisteredUsers = totalRegisteredUsers,
    activeUsersInPeriod = activeUsersInPeriod,
    newRegistrationsInPeriod = newRegistrationsInPeriod,
    totalCoaches = totalCoaches,
    totalClients = totalClients,
    totalAdmins = totalAdmins,
    activeCoachClientRelationships = activeCoachClientRelationships,
    pendingCoachClientRelationships = pendingCoachClientRelationships,
    totalWorkoutPlans = totalWorkoutPlans,
    activeWorkoutPlans = activeWorkoutPlans,
    aiGeneratedWorkoutPlans = aiGeneratedWorkoutPlans,
    totalCompletedWorkoutsAllTime = totalCompletedWorkoutsAllTime,
    completedWorkoutsInPeriod = completedWorkoutsInPeriod,
    scheduledOrInProgressWorkoutsInPeriod = scheduledOrInProgressWorkoutsInPeriod,
    totalRecordedPrsAllTime = totalRecordedPrsAllTime,
    recordedPrsInPeriod = recordedPrsInPeriod,
    totalExercises = totalExercises,
    activeExercises = activeExercises,
    activeUserRatePercent = engagementMetrics?.activeUserRatePercent ?: 0.0,
    workoutCompletionRatePercent = engagementMetrics?.workoutCompletionRatePercent ?: 0.0,
    avgWorkoutsPerActiveUser = engagementMetrics?.avgWorkoutsPerActiveUser ?: 0.0,
    usersWithActivePlanCount = engagementMetrics?.usersWithActivePlanCount ?: 0L,
    workoutGrowthPercent = activityTrends?.workoutGrowthPercent ?: 0.0,
    userGrowthPercent = activityTrends?.userGrowthPercent ?: 0.0
)

fun AdminTrainingAnalyticsDto.toDomain() = AdminTrainingAnalytics(
    range = range ?: "LAST_30_DAYS",
    startDate = startDate,
    endDate = endDate,
    mostPerformedExercises = mostPerformedExercises.safeMap { it.toDomain() },
    highestCompletionRateExercises = highestCompletionRateExercises.safeMap { it.toDomain() },
    skillFocusBreakdown = skillFocusBreakdown.safeMap { it.toDomain() },
    commonTrainingGoals = commonTrainingGoals.safeMap { it.toDomain() },
    inactiveUsersSummary = inactiveUsersSummary?.toDomain(),
    planAdherenceSummary = planAdherenceSummary?.toDomain(),
    topEngagedPrograms = topEngagedPrograms.safeMap { it.toDomain() },
    exerciseLibraryByCategory = exerciseLibraryByCategory.safeMapValues(),
    exerciseLibraryByDifficulty = exerciseLibraryByDifficulty.safeMapValues()
)

fun AdminExerciseUsageStatDto.toDomain() = AdminExerciseUsageStat(
    exerciseId = exerciseId,
    exerciseName = exerciseName.orEmpty(),
    category = category.orEmpty(),
    difficulty = difficulty.orEmpty(),
    sessionPerformances = sessionPerformances,
    completedPerformances = completedPerformances,
    planAssignmentsCount = planAssignmentsCount,
    prCount = prCount,
    completionRatePercent = completionRatePercent
)

fun AdminSkillFocusStatDto.toDomain() = AdminSkillFocusStat(
    skillName = skillName.orEmpty(),
    existingExerciseCount = existingExerciseCount,
    planReferencesCount = planReferencesCount,
    sessionPerformancesCount = sessionPerformancesCount,
    prCount = prCount,
    interestedUsersCount = interestedUsersCount,
    missingProgressions = missingProgressions.safeStrings(),
    trainingType = trainingType?.takeIf { it.isNotBlank() } ?: "CALISTHENICS",
    category = category.orEmpty()
)

fun AdminGoalStatDto.toDomain() = AdminGoalStat(
    goal = goal.orEmpty(),
    userCount = userCount,
    percentage = percentage
)

fun AdminInactiveUsersSummaryDto.toDomain() = AdminInactiveUsersSummary(
    totalUsersEvaluated = totalUsersEvaluated,
    inactiveOver14DaysCount = inactiveOver14DaysCount,
    inactiveOver30DaysCount = inactiveOver30DaysCount,
    neverCompletedWorkoutCount = neverCompletedWorkoutCount,
    inactiveRatePercent = inactiveRatePercent
)

fun AdminPlanAdherenceSummaryDto.toDomain() = AdminPlanAdherenceSummary(
    usersWithActivePersonalPlan = usersWithActivePersonalPlan,
    activeCoachAssignmentsCount = activeCoachAssignmentsCount,
    completedAssignedSessions = completedAssignedSessions,
    totalAssignedSessions = totalAssignedSessions,
    adherenceRatePercent = adherenceRatePercent
)

fun AdminProgramEngagementStatDto.toDomain() = AdminProgramEngagementStat(
    planId = planId,
    planName = planName.orEmpty(),
    splitType = splitType.orEmpty(),
    ownerName = ownerName.orEmpty(),
    aiGenerated = aiGenerated,
    completedSessionsCount = completedSessionsCount,
    totalSessionsCount = totalSessionsCount,
    completionRatePercent = completionRatePercent
)

fun AdminAiRecommendationDto.toDomain() = AdminAiRecommendation(
    id = id,
    type = type,
    status = status,
    priority = priority ?: "MEDIUM",
    title = title.orEmpty(),
    summary = summary,
    rationale = rationale,
    exerciseDetails = exerciseDetails?.toDomain(),
    programDetails = programDetails?.toDomain(),
    operationalDetails = operationalDetails?.toDomain(),
    conversationId = conversationId,
    createdResourceId = createdResourceId,
    createdResourceType = createdResourceType,
    reviewNotes = reviewNotes,
    reviewedAt = reviewedAt,
    createdAt = createdAt
)

fun ExerciseRecommendationPayloadDto.toDomain() = ExerciseRecommendationDetails(
    name = name.orEmpty(),
    code = code,
    category = category ?: "SKILL",
    difficulty = difficulty ?: "INTERMEDIATE",
    targetSkill = targetSkill,
    progressionLevel = progressionLevel,
    prerequisites = prerequisites,
    targetMuscles = targetMuscles,
    equipment = equipment,
    description = description,
    instructions = instructions,
    whyAdd = whyAdd
)

fun WorkoutProgramRecommendationPayloadDto.toDomain() = WorkoutProgramRecommendationDetails(
    programName = programName.orEmpty(),
    targetAudience = targetAudience,
    trainingLevel = trainingLevel,
    weeklyFrequency = weeklyFrequency,
    durationWeeks = durationWeeks,
    splitType = splitType,
    progressionCriteria = progressionCriteria,
    requiredEquipment = requiredEquipment,
    safetyConsiderations = safetyConsiderations,
    rationale = rationale,
    days = days.safeMap { it.toDomain() }
)

fun ProgramDayPayloadDto.toDomain() = AdminProgramDay(
    dayOfWeek = dayOfWeek.orEmpty(),
    title = title.orEmpty(),
    restDay = restDay,
    exercises = exercises.safeMap { it.toDomain() }
)

fun ProgramExercisePayloadDto.toDomain() = AdminProgramExercise(
    exerciseId = exerciseId,
    exerciseName = exerciseName.orEmpty(),
    sets = sets,
    reps = reps,
    holdSeconds = holdSeconds,
    restSeconds = restSeconds,
    notes = notes
)

fun OperationalRecommendationPayloadDto.toDomain() = OperationalRecommendationDetails(
    identifiedIssue = identifiedIssue.orEmpty(),
    supportingData = supportingData,
    suggestedAction = suggestedAction,
    expectedBenefit = expectedBenefit,
    affectedArea = affectedArea
)

fun BulkExerciseGenerationJobDto.toDomain() = BulkExerciseGenerationJob(
    id = id,
    jobUid = jobUid.orEmpty(),
    conversationId = conversationId,
    prompt = prompt.orEmpty(),
    trainingTypeFilter = trainingTypeFilter,
    categoriesFilter = categoriesFilter,
    requestedQuantity = requestedQuantity,
    batchSize = batchSize,
    generatedCount = generatedCount,
    duplicateCount = duplicateCount,
    savedCount = savedCount,
    failedCount = failedCount,
    processedBatches = processedBatches,
    totalBatchesEstimated = totalBatchesEstimated,
    progressPercent = progressPercent,
    status = status ?: "PENDING",
    errorMessage = errorMessage,
    summaryPosted = summaryPosted,
    canResume = canResume,
    statusMessage = statusMessage.orEmpty(),
    skippedDuplicateSamples = skippedDuplicateSamples.safeStrings(),
    createdAt = createdAt,
    startedAt = startedAt,
    completedAt = completedAt,
    updatedAt = updatedAt
)

fun BulkExerciseGenerationItemDto.toDomain() = BulkExerciseGenerationItem(
    id = id,
    sequenceNumber = sequenceNumber,
    exerciseId = exerciseId,
    exerciseName = exerciseName.orEmpty(),
    exerciseCode = exerciseCode,
    trainingType = trainingType,
    category = category,
    difficulty = difficulty,
    outcome = outcome.orEmpty(),
    reason = reason,
    batchNumber = batchNumber,
    createdAt = createdAt
)

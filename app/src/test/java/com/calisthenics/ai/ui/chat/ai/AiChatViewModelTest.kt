package com.calisthenics.ai.ui.chat.ai

import androidx.lifecycle.SavedStateHandle
import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiConversationDetail
import com.calisthenics.ai.domain.model.AiConversationSummary
import com.calisthenics.ai.domain.model.AiExerciseRecommendation
import com.calisthenics.ai.domain.model.AiMessage
import com.calisthenics.ai.domain.model.ClientProfile
import com.calisthenics.ai.domain.model.ExercisePrescriptionValues
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreview
import com.calisthenics.ai.domain.model.WorkoutPlanChangePreviewActionResult
import com.calisthenics.ai.domain.model.WorkoutPlanOperationType
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewDayDiff
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewItem
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import com.calisthenics.ai.domain.repository.AiChatRepository
import com.calisthenics.ai.domain.repository.ProfileRepository
import com.calisthenics.ai.domain.repository.WorkoutPlanRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeAiChatRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeAiChatRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        conversationId: Long? = null,
        profileRepository: ProfileRepository? = null,
        workoutPlanRepository: WorkoutPlanRepository? = null
    ): AiChatViewModel {
        val map = mutableMapOf<String, Any>()
        if (conversationId != null) {
            map["conversationId"] = conversationId
        }
        val savedStateHandle = SavedStateHandle(map)
        return AiChatViewModel(
            aiChatRepository = fakeRepository,
            profileRepository = profileRepository,
            workoutPlanRepository = workoutPlanRepository,
            savedStateHandle = savedStateHandle
        )
    }

    private fun samplePreview(
        previewId: String = "prev-1",
        status: WorkoutPlanPreviewStatus = WorkoutPlanPreviewStatus.PENDING,
        revision: Int = 1,
        sets: Int = 4,
        supersedesPreviewId: String? = null
    ): WorkoutPlanChangePreview {
        return WorkoutPlanChangePreview(
            previewId = previewId,
            conversationId = 10L,
            workoutPlanId = 50L,
            workoutPlanName = "Push Pull Skills",
            status = status,
            revision = revision,
            explanation = "Move Front Lever Raises from Monday to Tuesday and update to $sets sets × 10 reps · Rest 90s.",
            supersedesPreviewId = supersedesPreviewId,
            affectedDays = listOf(
                WorkoutPlanPreviewDayDiff(
                    dayId = 101L,
                    dayOfWeek = "MONDAY",
                    dayTitle = "Monday — PUSH",
                    changes = listOf(
                        WorkoutPlanPreviewItem(
                            badge = "REMOVE",
                            operationType = WorkoutPlanOperationType.MOVE_EXERCISE,
                            exerciseId = 5L,
                            exerciseName = "Front Lever Raises",
                            previousSummary = "3 sets × 10 reps · Rest 90s",
                            previousValues = ExercisePrescriptionValues(sets = 3, reps = 10, restSeconds = 90),
                            detailText = "Moved to Tuesday"
                        )
                    )
                ),
                WorkoutPlanPreviewDayDiff(
                    dayId = 102L,
                    dayOfWeek = "TUESDAY",
                    dayTitle = "Tuesday — PULL",
                    changes = listOf(
                        WorkoutPlanPreviewItem(
                            badge = "ADD",
                            operationType = WorkoutPlanOperationType.MOVE_EXERCISE,
                            exerciseId = 5L,
                            exerciseName = "Front Lever Raises",
                            previousSummary = "3 sets × 10 reps · Rest 90s",
                            proposedSummary = "$sets sets × 10 reps · Rest 90s",
                            previousValues = ExercisePrescriptionValues(sets = 3, reps = 10, restSeconds = 90),
                            proposedValues = ExercisePrescriptionValues(sets = sets, reps = 10, restSeconds = 90),
                            detailText = "Moved from Monday"
                        )
                    )
                )
            )
        )
    }

    @Test
    fun loadConversationWithIdPopulatesMessages() = runTest {
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Planche Training",
            messages = listOf(
                AiMessage(1L, 10L, "user", "How to planche?", null, null, null, null),
                AiMessage(2L, 10L, "assistant", "Start with planche leans.", "GENERAL_CHAT", null, null, null)
            ),
            createdAt = "2026-11-12T00:00:00Z",
            updatedAt = "2026-11-12T00:00:00Z"
        )

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(10L, state.currentConversationId)
        assertEquals("Planche Training", state.conversationTitle)
        assertEquals(2, state.messages.size)
        assertEquals("user", state.messages[0].role)
        assertEquals("assistant", state.messages[1].role)
    }

    @Test
    fun sendMessageOptimisticallyAppendsThenReceivesAssistantReplyWithCard() = runTest {
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "PR Tracking",
            messages = emptyList(),
            createdAt = null,
            updatedAt = null
        )

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        fakeRepository.nextSendMessageResult = Result.success(
            AiMessage(
                id = 102L,
                conversationId = 10L,
                role = "assistant",
                content = "Recorded your PR!",
                intent = "PR_RECORD",
                metadata = null,
                actionCard = AiActionCard.PrRecorded(
                    prId = 55L,
                    exerciseName = "Pull-up",
                    recordType = "MAX_REPS",
                    value = 20.0,
                    unit = "reps",
                    formattedValue = "20 reps",
                    previousValue = 18.0,
                    improvementPercentage = 11.1
                ),
                createdAt = null
            )
        )

        vm.sendMessage("I just did 20 pull-ups")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isSending)
        assertEquals(2, state.messages.size)
        assertEquals("user", state.messages[0].role)
        assertEquals("I just did 20 pull-ups", state.messages[0].content)
        assertEquals("assistant", state.messages[1].role)
        assertEquals("Recorded your PR!", state.messages[1].content)
        assertNotNull(state.messages[1].actionCard)
        assertTrue(state.messages[1].actionCard is AiActionCard.PrRecorded)
    }

    @Test
    fun sendMessageFailureShowsError() = runTest {
        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        fakeRepository.nextSendMessageResult = Result.failure(Exception("Network unreachable"))

        vm.sendMessage("Hello?")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isSending)
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("Network unreachable"))
    }

    @Test
    fun startNewConversationResetsCurrentMessages() = runTest {
        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.startNewConversation()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(999L, state.currentConversationId)
        assertEquals("New Conversation", state.conversationTitle)
        assertTrue(state.messages.isEmpty())
    }

    @Test
    fun deleteConversationRemovesFromList() = runTest {
        fakeRepository.conversations.add(
            AiConversationSummary(
                id = 10L,
                title = "Old Routine",
                lastMessagePreview = "Goodbye",
                lastMessageRole = "assistant",
                lastInteractionAt = null,
                createdAt = null,
                messageCount = 2
            )
        )

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.deleteConversation(10L)
        advanceUntilIdle()

        assertTrue(fakeRepository.deletedConversationIds.contains(10L))
    }

    @Test
    fun sendMessageWithProfileUpdateSuccessRefreshesProfile() = runTest {
        var profileRefreshed = false
        val mockProfileRepo = object : ProfileRepository {
            override suspend fun getMyClientProfile(): Result<ClientProfile> {
                profileRefreshed = true
                return Result.success(
                    ClientProfile(
                        id = 1L,
                        fullName = "Athlete",
                        weightKg = 76.0
                    )
                )
            }
            override suspend fun getMyCoachProfile() = Result.failure<com.calisthenics.ai.domain.model.CoachProfile>(NotImplementedError())
            override suspend fun updateMyCoachProfile(request: com.calisthenics.ai.data.remote.dto.CoachProfileRequestDto) = Result.failure<com.calisthenics.ai.domain.model.CoachProfile>(NotImplementedError())
            override suspend fun getPublicCoachProfile(id: Long) = Result.failure<com.calisthenics.ai.domain.model.CoachProfile>(NotImplementedError())
            override suspend fun updateMyClientProfile(request: com.calisthenics.ai.data.remote.dto.ClientProfileRequestDto) = Result.failure<ClientProfile>(NotImplementedError())
            override suspend fun getClientProfile(id: Long) = Result.failure<ClientProfile>(NotImplementedError())
            override suspend fun getClientOverview(id: Long) = Result.failure<com.calisthenics.ai.domain.model.ClientTrainingOverview>(NotImplementedError())
            override suspend fun getMyClientOverview() = Result.failure<com.calisthenics.ai.domain.model.ClientTrainingOverview>(NotImplementedError())
            override suspend fun uploadAvatar(file: java.io.File) = Result.failure<String>(NotImplementedError())
            override suspend fun getProfileMedia(userId: Long, profileType: com.calisthenics.ai.domain.model.ProfileType) = Result.failure<List<com.calisthenics.ai.domain.model.ProfileMediaItem>>(NotImplementedError())
            override suspend fun uploadProfileMedia(profileType: com.calisthenics.ai.domain.model.ProfileType, file: java.io.File, thumbnail: java.io.File?, mimeType: String) = Result.failure<com.calisthenics.ai.domain.model.ProfileMediaItem>(NotImplementedError())
            override suspend fun deleteProfileMedia(id: Long) = Result.failure<Unit>(NotImplementedError())
            override suspend fun reorderProfileMedia(profileType: com.calisthenics.ai.domain.model.ProfileType, mediaIds: List<Long>) = Result.failure<List<com.calisthenics.ai.domain.model.ProfileMediaItem>>(NotImplementedError())
            override suspend fun setProfileMediaCover(id: Long) = Result.failure<List<com.calisthenics.ai.domain.model.ProfileMediaItem>>(NotImplementedError())
        }

        val vm = createViewModel(conversationId = 10L, profileRepository = mockProfileRepo)
        advanceUntilIdle()

        fakeRepository.nextSendMessageResult = Result.success(
            AiMessage(
                id = 200L,
                conversationId = 10L,
                role = "assistant",
                content = "Cân nặng đã cập nhật thành 76 kg.",
                intent = "PROFILE_UPDATE",
                metadata = null,
                actionCard = AiActionCard.ProfileUpdate(
                    success = true,
                    updatedFields = mapOf("weightKg" to "76.0"),
                    weightKg = 76.0
                ),
                createdAt = null
            )
        )

        vm.sendMessage("Cập nhật cân nặng của tôi thành 76kg.")
        advanceUntilIdle()

        assertTrue(profileRefreshed)
        val state = vm.uiState.value
        assertEquals(2, state.messages.size)
        assertTrue(state.messages[1].actionCard is AiActionCard.ProfileUpdate)
    }

    @Test
    fun sendMessageWithWorkoutPlanUpdatedRefreshesWorkoutPlansCache() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        fakeRepository.nextSendMessageResult = Result.success(
            AiMessage(
                id = 201L,
                conversationId = 10L,
                role = "assistant",
                content = "Added Front Lever Raises to Tuesday.",
                intent = "WORKOUT_PLAN_UPDATE",
                metadata = null,
                actionCard = AiActionCard.WorkoutPlanUpdated(
                    toolName = "add_exercise_to_workout",
                    dayOfWeek = "TUESDAY",
                    mutated = true,
                    addedExercises = listOf("Front Lever Raises")
                ),
                createdAt = null
            )
        )

        vm.sendMessage("Confirm.")
        advanceUntilIdle()

        coVerify(exactly = 1) { mockPlanRepo.refreshWorkoutPlansCache() }
    }

    @Test
    fun sendMessageWithNonMutatingWorkoutReplyDoesNotRefreshCache() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        fakeRepository.nextSendMessageResult = Result.success(
            AiMessage(
                id = 202L,
                conversationId = 10L,
                role = "assistant",
                content = "Tuck Planche was not found on Tuesday.",
                intent = "WORKOUT_PLAN_UPDATE",
                metadata = null,
                actionCard = AiActionCard.WorkoutPlanUpdated(
                    toolName = "remove_exercise_from_workout",
                    dayOfWeek = "TUESDAY",
                    mutated = false
                ),
                createdAt = null
            )
        )

        vm.sendMessage("Remove Tuck Planche from Tuesday")
        advanceUntilIdle()

        coVerify(exactly = 0) { mockPlanRepo.refreshWorkoutPlansCache() }
    }

    @Test
    fun previewGenerationDoesNotRefreshCacheUntilExplicitConfirmation() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        val preview = samplePreview(previewId = "prev-a")
        fakeRepository.nextSendMessageResult = Result.success(
            AiMessage(
                id = 301L,
                conversationId = 10L,
                role = "assistant",
                content = "### Workout Plan Preview",
                intent = "WORKOUT_PLAN_PREVIEW",
                metadata = null,
                actionCard = AiActionCard.WorkoutPlanChangePreviewCard(preview),
                createdAt = null
            )
        )

        vm.sendMessage("Move Front Lever Raises to Tuesday and make it 4 sets.")
        advanceUntilIdle()

        // Preview generated -> zero cache refresh / DB mutation!
        coVerify(exactly = 0) { mockPlanRepo.refreshWorkoutPlansCache() }
        val cardBeforeConfirm = vm.uiState.value.messages.last().actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        assertEquals(WorkoutPlanPreviewStatus.PENDING, cardBeforeConfirm.preview.status)

        // Confirm via button -> updates card to CONFIRMED, appends summary, refreshes workout plan cache
        fakeRepository.nextConfirmResult = Result.success(
            WorkoutPlanChangePreviewActionResult(
                success = true,
                mutated = true,
                verified = true,
                stale = false,
                code = "CONFIRMED",
                message = "Workout Plan Updated & Verified!",
                preview = preview.copy(status = WorkoutPlanPreviewStatus.CONFIRMED),
                assistantMessage = AiMessage(
                    id = 302L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "✅ Workout Plan Updated & Verified!",
                    intent = "WORKOUT_PLAN_UPDATE",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanUpdated(mutated = true, previewId = "prev-a", verified = true),
                    createdAt = null
                )
            )
        )

        vm.confirmWorkoutPreview("prev-a")
        advanceUntilIdle()

        coVerify(exactly = 1) { mockPlanRepo.refreshWorkoutPlansCache() }
        assertEquals(1, fakeRepository.confirmCalls.size)
        val state = vm.uiState.value
        assertNull(state.resolvingPreviewId)
        val updatedCard = state.messages.first { it.id == 301L }.actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        assertEquals(WorkoutPlanPreviewStatus.CONFIRMED, updatedCard.preview.status)
        assertTrue(state.messages.any { it.id == 302L && it.content.contains("Verified") })
    }

    @Test
    fun confirmWorkoutPreviewPreventsDuplicateSubmissionsWhileInFlight() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val preview = samplePreview(previewId = "prev-dup")
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Preview",
            messages = listOf(
                AiMessage(
                    id = 401L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "### Workout Plan Preview",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(preview),
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )

        val deferred = CompletableDeferred<Result<WorkoutPlanChangePreviewActionResult>>()
        fakeRepository.deferredConfirmResult = deferred

        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        vm.confirmWorkoutPreview("prev-dup")
        testDispatcher.scheduler.runCurrent()
        assertEquals("prev-dup", vm.uiState.value.resolvingPreviewId)

        // Second rapid tap while first is in flight MUST be ignored!
        vm.confirmWorkoutPreview("prev-dup")
        testDispatcher.scheduler.runCurrent()
        assertEquals(1, fakeRepository.confirmCalls.size)

        deferred.complete(
            Result.success(
                WorkoutPlanChangePreviewActionResult(
                    success = true,
                    mutated = true,
                    verified = true,
                    stale = false,
                    code = "CONFIRMED",
                    preview = preview.copy(status = WorkoutPlanPreviewStatus.CONFIRMED)
                )
            )
        )
        advanceUntilIdle()

        assertNull(vm.uiState.value.resolvingPreviewId)
        assertEquals(1, fakeRepository.confirmCalls.size)
    }

    @Test
    fun cancelWorkoutPreviewDiscardsProposalAndPreservesHistoryWithoutMutatingPlan() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val preview = samplePreview(previewId = "prev-cancel")
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Preview",
            messages = listOf(
                AiMessage(500L, 10L, "user", "Move Front Lever Raises to Tuesday.", null, null, null, null),
                AiMessage(
                    id = 501L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "### Workout Plan Preview",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(preview),
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )

        fakeRepository.nextCancelResult = Result.success(
            WorkoutPlanChangePreviewActionResult(
                success = true,
                mutated = false,
                verified = false,
                stale = false,
                code = "CANCELLED",
                message = "Cancelled the proposed workout plan changes.",
                preview = preview.copy(status = WorkoutPlanPreviewStatus.CANCELLED),
                assistantMessage = AiMessage(
                    id = 502L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Cancelled the proposed workout plan changes. Your workout plan remains unchanged.",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanPreviewCancelled("prev-cancel", WorkoutPlanPreviewStatus.CANCELLED, "CANCELLED"),
                    createdAt = null
                )
            )
        )

        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        vm.cancelWorkoutPreview("prev-cancel")
        advanceUntilIdle()

        coVerify(exactly = 0) { mockPlanRepo.refreshWorkoutPlansCache() }
        val state = vm.uiState.value
        assertEquals(3, state.messages.size) // original user + preview + cancellation notice intact
        val card = state.messages[1].actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        assertEquals(WorkoutPlanPreviewStatus.CANCELLED, card.preview.status)
    }

    @Test
    fun revisedPreviewFollowUpSupersedesEarlierPreviewWithoutMutatingPlan() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val rev1 = samplePreview(previewId = "prev-r1", revision = 1, sets = 3)
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Preview",
            messages = listOf(
                AiMessage(
                    id = 601L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "### Workout Plan Preview",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(rev1),
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )

        val rev2 = samplePreview(previewId = "prev-r2", revision = 2, sets = 5, supersedesPreviewId = "prev-r1")
        fakeRepository.nextSendMessageResult = Result.success(
            AiMessage(
                id = 603L,
                conversationId = 10L,
                role = "assistant",
                content = "### Workout Plan Preview (Rev 2)",
                intent = "WORKOUT_PLAN_PREVIEW",
                metadata = null,
                actionCard = AiActionCard.WorkoutPlanChangePreviewCard(rev2),
                createdAt = null
            )
        )

        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        vm.sendMessage("Make it 5 sets instead.")
        advanceUntilIdle()

        coVerify(exactly = 0) { mockPlanRepo.refreshWorkoutPlansCache() }
        val state = vm.uiState.value
        val oldCard = state.messages.first { it.id == 601L }.actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        val newCard = state.messages.first { it.id == 603L }.actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        assertEquals(WorkoutPlanPreviewStatus.CANCELLED, oldCard.preview.status)
        assertEquals(WorkoutPlanPreviewStatus.PENDING, newCard.preview.status)
        assertEquals(2, newCard.preview.revision)
    }

    @Test
    fun stalePreviewRejectionRefreshesPlanCacheAndShowsFreshPreview() = runTest {
        val mockPlanRepo: WorkoutPlanRepository = mockk(relaxed = true)
        val stalePreview = samplePreview(previewId = "prev-stale")
        val freshPreview = samplePreview(previewId = "prev-fresh", revision = 2)
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Preview",
            messages = listOf(
                AiMessage(
                    id = 701L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "### Workout Plan Preview",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(stalePreview),
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )

        fakeRepository.nextConfirmResult = Result.success(
            WorkoutPlanChangePreviewActionResult(
                success = false,
                mutated = false,
                verified = false,
                stale = true,
                code = "STALE_PREVIEW",
                message = "Preview Outdated — refreshed below.",
                preview = stalePreview.copy(status = WorkoutPlanPreviewStatus.FAILED, stale = true),
                refreshedPreview = freshPreview,
                assistantMessage = AiMessage(
                    id = 702L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "⚠️ Preview Outdated\n\n### Workout Plan Preview (Rev 2)",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(freshPreview),
                    createdAt = null
                )
            )
        )

        val vm = createViewModel(conversationId = 10L, workoutPlanRepository = mockPlanRepo)
        advanceUntilIdle()

        vm.confirmWorkoutPreview("prev-stale")
        advanceUntilIdle()

        coVerify(exactly = 1) { mockPlanRepo.refreshWorkoutPlansCache() }
        val state = vm.uiState.value
        val oldCard = state.messages.first { it.id == 701L }.actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        assertEquals(WorkoutPlanPreviewStatus.FAILED, oldCard.preview.status)
        assertTrue(oldCard.preview.stale)
        val freshCard = state.messages.last().actionCard as AiActionCard.WorkoutPlanChangePreviewCard
        assertEquals("prev-fresh", freshCard.preview.previewId)
        assertEquals(WorkoutPlanPreviewStatus.PENDING, freshCard.preview.status)
    }

    @Test
    fun selectingRecommendationsPromptsForWeekdayWhenMissingAndCreatesPreviewOnceSelected() = runTest {
        val recsCard = AiActionCard.ExerciseRecommendations(
            focusLabel = "Lower Body & Legs",
            suggestedDayOfWeek = null,
            recommendations = listOf(
                com.calisthenics.ai.domain.model.AiExerciseRecommendation(exerciseId = 42L, name = "Bulgarian Split Squat"),
                com.calisthenics.ai.domain.model.AiExerciseRecommendation(exerciseId = 43L, name = "Romanian Deadlift")
            )
        )
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Leg Recs",
            messages = listOf(
                AiMessage(
                    id = 500L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Recommended exercises:",
                    intent = "EXERCISE_RECOMMENDATION",
                    metadata = null,
                    actionCard = recsCard,
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )
        fakeRepository.conversations.add(
            AiConversationSummary(10L, "Leg Recs", "Recommended", "assistant", null, null, 1)
        )

        val previewMsg = AiMessage(
            id = 501L,
            conversationId = 10L,
            role = "assistant",
            content = "### Workout Plan Preview",
            intent = "WORKOUT_PLAN_PREVIEW",
            metadata = null,
            actionCard = AiActionCard.WorkoutPlanChangePreviewCard(samplePreview(previewId = "prev-rec-1")),
            createdAt = null
        )
        fakeRepository.nextRecommendationPreviewResult = Result.success(previewMsg)

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.toggleRecommendationSelection(500L, 42L)
        vm.toggleRecommendationSelection(500L, 43L)
        assertEquals(setOf(42L, 43L), vm.uiState.value.selectedRecommendationIdsByMessage[500L])

        // Attempting preview without weekday fails gracefully and asks user to choose a weekday
        vm.createPreviewFromRecommendations(500L, recsCard)
        advanceUntilIdle()
        assertEquals(0, fakeRepository.recommendationPreviewCalls.size)
        assertNotNull(vm.uiState.value.error)

        // Choose Wednesday -> triggers preview call cleanly
        vm.selectRecommendationWeekday(500L, "WEDNESDAY")
        vm.createPreviewFromRecommendations(500L, recsCard)
        advanceUntilIdle()

        assertEquals(1, fakeRepository.recommendationPreviewCalls.size)
        val (convId, exIds, dow) = fakeRepository.recommendationPreviewCalls[0]
        assertEquals(10L, convId)
        assertEquals(listOf(42L, 43L), exIds)
        assertEquals("WEDNESDAY", dow)
        assertNull(vm.uiState.value.error)
        assertNull(vm.uiState.value.submittingRecommendationMessageId)
        assertTrue(vm.uiState.value.messages.last().actionCard is AiActionCard.WorkoutPlanChangePreviewCard)
    }

    @Test
    fun `requestMuscleRecommendations sets loading state suppresses duplicate clicks and preserves history`() = runTest {
        val auditCard = AiActionCard.WorkoutConsultation(
            focusArea = "Routine Balance Audit",
            balanceScore = 54,
            undertrainedMuscles = listOf("Hamstrings", "Glutes"),
            suggestedActionPrompt = "Recommend exercises for Hamstrings and Glutes"
        )
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Routine Audit",
            messages = listOf(
                AiMessage(
                    id = 100L,
                    conversationId = 10L,
                    role = "user",
                    content = "📊 Is my current workout routine balanced?",
                    intent = "GENERAL_CHAT",
                    metadata = null,
                    createdAt = null
                ),
                AiMessage(
                    id = 500L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Your routine is unbalanced.",
                    intent = "WORKOUT_CONSULTATION",
                    metadata = null,
                    actionCard = auditCard,
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )
        fakeRepository.conversations.add(
            AiConversationSummary(10L, "Routine Audit", "Unbalanced", "assistant", null, null, 2)
        )

        val deferredReply = CompletableDeferred<Result<AiMessage>>()
        fakeRepository.deferredSendMessageResult = deferredReply

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.requestMuscleRecommendations(muscleGroup = "Hamstrings", sourceMessageId = 500L)
        runCurrent()

        assertTrue(vm.uiState.value.isSending)
        assertEquals(500L, vm.uiState.value.activeRecommendationMessageId)
        assertEquals("muscle:hamstrings", vm.uiState.value.activeRecommendationKey)
        assertEquals(3, vm.uiState.value.messages.size)
        assertEquals(1, fakeRepository.sentMessages.size)
        assertEquals(
            "Recommend exercise for Hamstrings for my current routine",
            fakeRepository.sentMessages[0].second
        )

        // Duplicate clicks and concurrent prompts must be ignored while request is in flight
        vm.requestMuscleRecommendations(muscleGroup = "Hamstrings", sourceMessageId = 500L)
        vm.requestMuscleRecommendations(muscleGroup = "Glutes", sourceMessageId = 500L)
        vm.sendMessage("Follow up while busy")
        runCurrent()

        assertEquals(1, fakeRepository.sentMessages.size)
        assertEquals(3, vm.uiState.value.messages.size)

        deferredReply.complete(
            Result.success(
                AiMessage(
                    id = 501L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Targeted Hamstrings exercises added for your routine.",
                    intent = "EXERCISE_RECOMMENDATION",
                    metadata = null,
                    actionCard = AiActionCard.ExerciseRecommendations(
                        focusLabel = "Hamstrings",
                        informationalOnly = false
                    ),
                    createdAt = null
                )
            )
        )
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSending)
        assertNull(vm.uiState.value.activeRecommendationMessageId)
        assertNull(vm.uiState.value.activeRecommendationKey)
        assertNull(vm.uiState.value.error)
        assertEquals(4, vm.uiState.value.messages.size)
        assertEquals(100L, vm.uiState.value.messages[0].id)
        assertEquals(500L, vm.uiState.value.messages[1].id)
        assertEquals(
            "Recommend exercise for Hamstrings for my current routine",
            vm.uiState.value.messages[2].content
        )
        assertEquals(501L, vm.uiState.value.messages[3].id)
        assertEquals(4, vm.uiState.value.messages.map { it.id }.distinct().size)
    }

    @Test
    fun `requestMuscleRecommendations supports sequential clicks for different muscles keeping full history`() = runTest {
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Routine Audit",
            messages = listOf(
                AiMessage(
                    id = 100L,
                    conversationId = 10L,
                    role = "user",
                    content = "📊 Is my current workout routine balanced?",
                    intent = "GENERAL_CHAT",
                    metadata = null,
                    createdAt = null
                ),
                AiMessage(
                    id = 500L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Your routine is unbalanced.",
                    intent = "WORKOUT_CONSULTATION",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutConsultation(
                        undertrainedMuscles = listOf("Hamstrings", "Rear Deltoids")
                    ),
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )
        fakeRepository.nextSendMessageResults.addAll(
            listOf(
                Result.success(
                    AiMessage(
                        id = 502L,
                        conversationId = 10L,
                        role = "assistant",
                        content = "Hamstrings recommendations",
                        intent = "EXERCISE_RECOMMENDATION",
                        metadata = null,
                        createdAt = null
                    )
                ),
                Result.success(
                    AiMessage(
                        id = 504L,
                        conversationId = 10L,
                        role = "assistant",
                        content = "Rear Deltoids recommendations",
                        intent = "EXERCISE_RECOMMENDATION",
                        metadata = null,
                        createdAt = null
                    )
                )
            )
        )

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.requestMuscleRecommendations("Hamstrings", sourceMessageId = 500L)
        advanceUntilIdle()

        vm.requestMuscleRecommendations("Rear Deltoids", sourceMessageId = 500L)
        advanceUntilIdle()

        assertEquals(
            listOf(
                "Recommend exercise for Hamstrings for my current routine",
                "Recommend exercise for Rear Deltoids for my current routine"
            ),
            fakeRepository.sentMessages.map { it.second }
        )
        assertEquals(6, vm.uiState.value.messages.size)
        assertEquals(6, vm.uiState.value.messages.map { it.id }.distinct().size)
        assertEquals(502L, vm.uiState.value.messages[3].id)
        assertEquals(504L, vm.uiState.value.messages[5].id)
    }

    @Test
    fun `requestMuscleRecommendations failure rolls back unsent bubble clears loading and allows retry`() = runTest {
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Routine Audit",
            messages = listOf(
                AiMessage(
                    id = 100L,
                    conversationId = 10L,
                    role = "user",
                    content = "📊 Is my current workout routine balanced?",
                    intent = "GENERAL_CHAT",
                    metadata = null,
                    createdAt = null
                ),
                AiMessage(
                    id = 500L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Your routine is unbalanced.",
                    intent = "WORKOUT_CONSULTATION",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutConsultation(
                        undertrainedMuscles = listOf("Glutes")
                    ),
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )
        fakeRepository.nextSendMessageResults.addAll(
            listOf(
                Result.failure(IllegalStateException("Network timeout")),
                Result.success(
                    AiMessage(
                        id = 600L,
                        conversationId = 10L,
                        role = "assistant",
                        content = "Glutes recommendations",
                        intent = "EXERCISE_RECOMMENDATION",
                        metadata = null,
                        createdAt = null
                    )
                )
            )
        )

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.requestMuscleRecommendations("Glutes", sourceMessageId = 500L)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSending)
        assertNull(vm.uiState.value.activeRecommendationMessageId)
        assertNull(vm.uiState.value.activeRecommendationKey)
        assertEquals("Network timeout", vm.uiState.value.error)
        assertEquals(2, vm.uiState.value.messages.size)

        vm.requestMuscleRecommendations("Glutes", sourceMessageId = 500L)
        advanceUntilIdle()

        assertNull(vm.uiState.value.error)
        assertEquals(4, vm.uiState.value.messages.size)
        assertEquals(2, fakeRepository.sentMessages.size)
        assertEquals(600L, vm.uiState.value.messages.last().id)
    }

    @Test
    fun `sendMessage is ignored while recommendation preview submission is in flight`() = runTest {
        val recsCard = AiActionCard.ExerciseRecommendations(
            focusLabel = "Hamstrings",
            suggestedDayOfWeek = "WEDNESDAY",
            recommendations = listOf(
                AiExerciseRecommendation(exerciseId = 42L, name = "Nordic Hamstring Curl")
            )
        )
        fakeRepository.conversationDetails[10L] = AiConversationDetail(
            id = 10L,
            title = "Recs",
            messages = listOf(
                AiMessage(
                    id = 500L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "Pick exercises",
                    intent = "EXERCISE_RECOMMENDATION",
                    metadata = null,
                    actionCard = recsCard,
                    createdAt = null
                )
            ),
            createdAt = null,
            updatedAt = null
        )
        val deferredPreview = CompletableDeferred<Result<AiMessage>>()
        fakeRepository.deferredRecommendationPreviewResult = deferredPreview

        val vm = createViewModel(conversationId = 10L)
        advanceUntilIdle()

        vm.toggleRecommendationSelection(500L, 42L)
        vm.selectRecommendationWeekday(500L, "WEDNESDAY")
        vm.createPreviewFromRecommendations(500L, recsCard)
        runCurrent()

        assertEquals(500L, vm.uiState.value.submittingRecommendationMessageId)
        vm.sendMessage("Should be blocked while previewing")
        runCurrent()
        assertTrue(fakeRepository.sentMessages.isEmpty())

        deferredPreview.complete(
            Result.success(
                AiMessage(
                    id = 501L,
                    conversationId = 10L,
                    role = "assistant",
                    content = "### Preview",
                    intent = "WORKOUT_PLAN_PREVIEW",
                    metadata = null,
                    actionCard = AiActionCard.WorkoutPlanChangePreviewCard(samplePreview(previewId = "prev-rec-2")),
                    createdAt = null
                )
            )
        )
        advanceUntilIdle()

        assertNull(vm.uiState.value.submittingRecommendationMessageId)
    }
}

private class FakeAiChatRepository : AiChatRepository {
    val conversations = mutableListOf<AiConversationSummary>()
    val conversationDetails = mutableMapOf<Long, AiConversationDetail>()
    val deletedConversationIds = mutableListOf<Long>()
    val sentMessages = mutableListOf<Triple<Long, String, String?>>()
    val confirmCalls = mutableListOf<Pair<Long, String>>()
    val cancelCalls = mutableListOf<Pair<Long, String>>()
    val recommendationPreviewCalls = mutableListOf<Triple<Long, List<Long>, String>>()
    var nextSendMessageResult: Result<AiMessage>? = null
    val nextSendMessageResults = mutableListOf<Result<AiMessage>>()
    var deferredSendMessageResult: CompletableDeferred<Result<AiMessage>>? = null
    var nextConfirmResult: Result<WorkoutPlanChangePreviewActionResult>? = null
    var deferredConfirmResult: CompletableDeferred<Result<WorkoutPlanChangePreviewActionResult>>? = null
    var nextCancelResult: Result<WorkoutPlanChangePreviewActionResult>? = null
    var nextRecommendationPreviewResult: Result<AiMessage>? = null
    var deferredRecommendationPreviewResult: CompletableDeferred<Result<AiMessage>>? = null

    override suspend fun getConversations(): Result<List<AiConversationSummary>> {
        return Result.success(conversations)
    }

    override suspend fun getLatestConversationSummary(): Result<AiConversationSummary?> {
        return Result.success(conversations.firstOrNull())
    }

    override suspend fun createConversation(title: String?): Result<AiConversationSummary> {
        val summary = AiConversationSummary(
            id = 999L,
            title = title ?: "New Conversation",
            lastMessagePreview = "No messages yet",
            lastMessageRole = null,
            lastInteractionAt = null,
            createdAt = null,
            messageCount = 0
        )
        conversations.add(summary)
        return Result.success(summary)
    }

    override suspend fun getConversation(id: Long): Result<AiConversationDetail> {
        val detail = conversationDetails[id] ?: AiConversationDetail(
            id = id,
            title = "Conversation #$id",
            messages = emptyList(),
            createdAt = null,
            updatedAt = null
        )
        return Result.success(detail)
    }

    override suspend fun deleteConversation(id: Long): Result<Unit> {
        deletedConversationIds.add(id)
        conversations.removeAll { it.id == id }
        conversationDetails.remove(id)
        return Result.success(Unit)
    }

    override suspend fun sendMessage(
        conversationId: Long,
        message: String,
        timezone: String?
    ): Result<AiMessage> {
        sentMessages.add(Triple(conversationId, message, timezone))
        deferredSendMessageResult?.let { return it.await() }
        if (nextSendMessageResults.isNotEmpty()) {
            return nextSendMessageResults.removeAt(0)
        }
        return nextSendMessageResult ?: Result.success(
            AiMessage(
                id = 1000L,
                conversationId = conversationId,
                role = "assistant",
                content = "Default assistant response",
                intent = "GENERAL_CHAT",
                metadata = null,
                createdAt = null
            )
        )
    }

    override suspend fun sendQuickMessage(message: String, timezone: String?): Result<AiMessage> {
        return sendMessage(10L, message, timezone)
    }

    override suspend fun confirmWorkoutPlanPreview(
        conversationId: Long,
        previewId: String
    ): Result<WorkoutPlanChangePreviewActionResult> {
        confirmCalls.add(conversationId to previewId)
        deferredConfirmResult?.let { return it.await() }
        return nextConfirmResult ?: Result.failure(IllegalStateException("No confirm stub set"))
    }

    override suspend fun cancelWorkoutPlanPreview(
        conversationId: Long,
        previewId: String
    ): Result<WorkoutPlanChangePreviewActionResult> {
        cancelCalls.add(conversationId to previewId)
        return nextCancelResult ?: Result.failure(IllegalStateException("No cancel stub set"))
    }

    override suspend fun createRecommendationsPreview(
        conversationId: Long,
        exerciseIds: List<Long>,
        dayOfWeek: String
    ): Result<AiMessage> {
        recommendationPreviewCalls.add(Triple(conversationId, exerciseIds, dayOfWeek))
        deferredRecommendationPreviewResult?.let { return it.await() }
        return nextRecommendationPreviewResult ?: Result.failure(IllegalStateException("No rec preview stub set"))
    }
}

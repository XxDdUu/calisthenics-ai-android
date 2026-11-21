package com.calisthenics.ai.ui.components.aichat

import com.calisthenics.ai.domain.model.ExercisePrescriptionValues
import com.calisthenics.ai.domain.model.WorkoutPlanOperationType
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewItem
import com.calisthenics.ai.domain.model.WorkoutPlanPreviewStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutPlanPreviewFormatterTest {

    @Test
    fun formatsRepsAndHoldPrescriptionsWithRestTime() {
        val dynamicEx = ExercisePrescriptionValues(sets = 4, reps = 10, restSeconds = 90)
        assertEquals("4 sets × 10 reps · Rest 90s", WorkoutPlanPreviewFormatter.formatPrescription(dynamicEx))

        val staticHold = ExercisePrescriptionValues(sets = 4, durationSeconds = 20, restSeconds = 120)
        assertEquals("4 sets × 20s hold · Rest 120s", WorkoutPlanPreviewFormatter.formatPrescription(staticHold))

        val reorder = ExercisePrescriptionValues(orderedExerciseNames = listOf("Pistol Squat", "Front Lever"))
        assertEquals("Pistol Squat → Front Lever", WorkoutPlanPreviewFormatter.formatPrescription(reorder))
    }

    @Test
    fun resolvesStatusLabelsIncludingSupersededAndOutdated() {
        assertEquals("Pending Confirmation", WorkoutPlanPreviewFormatter.statusLabel(WorkoutPlanPreviewStatus.PENDING, null, false))
        assertEquals("Confirmed", WorkoutPlanPreviewFormatter.statusLabel(WorkoutPlanPreviewStatus.CONFIRMED, null, false))
        assertEquals("Cancelled", WorkoutPlanPreviewFormatter.statusLabel(WorkoutPlanPreviewStatus.CANCELLED, null, false))
        assertEquals("Superseded", WorkoutPlanPreviewFormatter.statusLabel(WorkoutPlanPreviewStatus.CANCELLED, "Superseded by revised preview", false))
        assertEquals("Expired", WorkoutPlanPreviewFormatter.statusLabel(WorkoutPlanPreviewStatus.EXPIRED, null, false))
        assertEquals("Outdated", WorkoutPlanPreviewFormatter.statusLabel(WorkoutPlanPreviewStatus.FAILED, "STALE_PREVIEW", true))
    }

    @Test
    fun normalizesOperationBadgesForAllOperationTypes() {
        val addItem = WorkoutPlanPreviewItem("", WorkoutPlanOperationType.ADD_EXERCISE, 1L, "Push-Up")
        val removeItem = WorkoutPlanPreviewItem("", WorkoutPlanOperationType.REMOVE_EXERCISE, 1L, "Push-Up")
        val updateItem = WorkoutPlanPreviewItem("", WorkoutPlanOperationType.UPDATE_EXERCISE, 1L, "Push-Up")
        val reorderItem = WorkoutPlanPreviewItem("", WorkoutPlanOperationType.REORDER_EXERCISES, 1L, "Order")

        assertEquals("ADD", WorkoutPlanPreviewFormatter.normalizedBadge(addItem))
        assertEquals("REMOVE", WorkoutPlanPreviewFormatter.normalizedBadge(removeItem))
        assertEquals("UPDATE", WorkoutPlanPreviewFormatter.normalizedBadge(updateItem))
        assertEquals("MOVE", WorkoutPlanPreviewFormatter.normalizedBadge(reorderItem))
    }
}

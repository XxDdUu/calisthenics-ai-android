package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.domain.model.AiActionCard
import com.calisthenics.ai.domain.model.AiConsultationFinding
import com.calisthenics.ai.domain.model.AiExerciseRecommendation
import com.calisthenics.ai.domain.model.AiMuscleGapInsight
import com.calisthenics.ai.domain.model.AiPlanDayOption
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

internal fun parseExerciseRecommendationsActionCard(rawMetadata: String): AiActionCard.ExerciseRecommendations? {
    val root = runCatching { JsonParser.parseString(rawMetadata) }.getOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
        ?: return null
    return parseExerciseRecommendationsActionCard(root)
}

internal fun parseExerciseRecommendationsActionCard(root: JsonObject): AiActionCard.ExerciseRecommendations {
    val undertrained = root.optArray("undertrainedMuscles").mapNotNull { el ->
        val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val displayName = obj.optString("displayName") ?: return@mapNotNull null
        AiMuscleGapInsight(
            muscleId = obj.optString("muscleId") ?: displayName.lowercase(),
            displayName = displayName,
            weeklySets = obj.optDouble("weeklySets"),
            daySets = obj.optDouble("daySets"),
            reason = obj.optString("reason")
        )
    }
    val planDays = root.optArray("availablePlanDays").mapNotNull { el ->
        val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val dow = obj.optString("dayOfWeek") ?: return@mapNotNull null
        AiPlanDayOption(
            dayOfWeek = dow,
            dayTitle = obj.optString("dayTitle") ?: dow,
            sessionType = obj.optString("sessionType"),
            restDay = obj.optBoolean("restDay") ?: false,
            exerciseCount = obj.optInt("exerciseCount") ?: 0
        )
    }
    val recommendations = root.optArray("recommendations").mapNotNull { el ->
        val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val exerciseId = obj.optLong("exerciseId")?.takeIf { it > 0L } ?: return@mapNotNull null
        val name = obj.optString("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        AiExerciseRecommendation(
            exerciseId = exerciseId,
            name = name,
            code = obj.optString("code"),
            category = obj.optString("category"),
            difficulty = obj.optString("difficulty"),
            primaryMuscleIds = obj.optStringList("primaryMuscleIds"),
            secondaryMuscleIds = obj.optStringList("secondaryMuscleIds"),
            primaryMuscleNames = obj.optStringList("primaryMuscleNames"),
            secondaryMuscleNames = obj.optStringList("secondaryMuscleNames"),
            recommendedSets = obj.optInt("recommendedSets"),
            recommendedReps = obj.optInt("recommendedReps"),
            recommendedDurationSeconds = obj.optInt("recommendedDurationSeconds"),
            recommendedRestSeconds = obj.optInt("recommendedRestSeconds"),
            prescriptionSummary = obj.optString("prescriptionSummary"),
            equipment = obj.optString("equipment"),
            imageUrl = obj.optString("imageUrl"),
            rationale = obj.optString("rationale"),
            fillsUndertrainedMuscles = obj.optStringList("fillsUndertrainedMuscles"),
            alreadyInTargetDay = obj.optBoolean("alreadyInTargetDay") ?: false,
            alreadyInPlanDays = obj.optStringList("alreadyInPlanDays"),
            volumeWarning = obj.optString("volumeWarning")
        )
    }

    return AiActionCard.ExerciseRecommendations(
        focusLabel = root.optString("focusLabel"),
        informationalOnly = root.optBoolean("informationalOnly") ?: false,
        suggestedDayOfWeek = root.optString("suggestedDayOfWeek"),
        suggestedDayLabel = root.optString("suggestedDayLabel"),
        targetDayExerciseCount = root.optInt("targetDayExerciseCount"),
        targetDayTotalSets = root.optInt("targetDayTotalSets"),
        undertrainedMuscles = undertrained,
        availablePlanDays = planDays,
        planWarnings = root.optStringList("planWarnings"),
        recommendations = recommendations
    )
}

internal fun parseWorkoutConsultationActionCard(rawMetadata: String): AiActionCard.WorkoutConsultation? {
    val root = runCatching { JsonParser.parseString(rawMetadata) }.getOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
        ?: return null
    return parseWorkoutConsultationActionCard(root)
}

internal fun parseWorkoutConsultationActionCard(root: JsonObject): AiActionCard.WorkoutConsultation {
    val findings = root.optArray("findings").mapNotNull { el ->
        val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val title = obj.optString("title") ?: return@mapNotNull null
        AiConsultationFinding(
            severity = obj.optString("severity") ?: "INFO",
            title = title,
            detail = obj.optString("detail") ?: ""
        )
    }
    return AiActionCard.WorkoutConsultation(
        focusArea = root.optString("focusArea"),
        focusDayOfWeek = root.optString("focusDayOfWeek"),
        balanceScore = root.optInt("balanceScore"),
        findings = findings,
        undertrainedMuscles = root.optStringList("undertrainedMuscles"),
        overloadedMuscles = root.optStringList("overloadedMuscles"),
        suggestedActionPrompt = root.optString("suggestedActionPrompt")
    )
}

private fun JsonObject.optArray(key: String): List<JsonElement> {
    val el = get(key) ?: return emptyList()
    if (!el.isJsonArray) return emptyList()
    return el.asJsonArray.mapNotNull { it?.takeUnless { item -> item.isJsonNull } }
}

private fun JsonObject.optStringList(key: String): List<String> =
    optArray(key).mapNotNull { el ->
        if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
            el.asString.trim().takeIf { it.isNotEmpty() }
        } else {
            null
        }
    }

private fun JsonObject.optString(key: String): String? {
    val el = get(key) ?: return null
    if (el.isJsonNull || !el.isJsonPrimitive) return null
    return el.asString.trim().takeIf { it.isNotEmpty() }
}

private fun JsonObject.optInt(key: String): Int? =
    runCatching {
        val el = get(key) ?: return null
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        el.asInt
    }.getOrNull()

private fun JsonObject.optLong(key: String): Long? =
    runCatching {
        val el = get(key) ?: return null
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        el.asLong
    }.getOrNull()

private fun JsonObject.optDouble(key: String): Double? =
    runCatching {
        val el = get(key) ?: return null
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        el.asDouble
    }.getOrNull()

private fun JsonObject.optBoolean(key: String): Boolean? =
    runCatching {
        val el = get(key) ?: return null
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        el.asBoolean
    }.getOrNull()

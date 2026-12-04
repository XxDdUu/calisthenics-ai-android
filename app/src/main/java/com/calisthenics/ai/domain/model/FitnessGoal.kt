package com.calisthenics.ai.domain.model

enum class FitnessGoal(
    val apiValue: String,
    val displayTitle: String,
    val promptDirective: String
) {
    BUILD_MUSCLE_STRENGTH(
        apiValue = "BUILD_MUSCLE_STRENGTH",
        displayTitle = "Build muscle & strength",
        promptDirective = "Prioritize compound strength and hypertrophy exercises (push, pull, legs, core) with progressive overload and balanced volume."
    ),
    LEARN_CALISTHENICS_SKILLS(
        apiValue = "LEARN_CALISTHENICS_SKILLS",
        displayTitle = "Learn calisthenics skills",
        promptDirective = "Include calisthenics skill progressions strictly appropriate to the athlete's current experience level placed at the start of sessions when fresh."
    ),
    DEVELOP_GLUTES_LOWER_BODY(
        apiValue = "DEVELOP_GLUTES_LOWER_BODY",
        displayTitle = "Develop glutes & lower body",
        promptDirective = "Focus on lower-body and glute development (squat variations, unilateral leg movements, posterior chain, and core stability) without assuming advanced upper-body calisthenics skills."
    ),
    IMPROVE_FLEXIBILITY(
        apiValue = "IMPROVE_FLEXIBILITY",
        displayTitle = "Improve flexibility & mobility",
        promptDirective = "Emphasize mobility, flexibility, joint control, and active range-of-motion exercises integrated throughout the weekly schedule."
    ),
    LOSE_FAT_CONDITIONING(
        apiValue = "LOSE_FAT_CONDITIONING",
        displayTitle = "Lose fat & improve conditioning",
        promptDirective = "Prioritize high-output compound movements, conditioning, work capacity, and sustainable training density with appropriate rest intervals."
    ),
    IMPROVE_GENERAL_FITNESS(
        apiValue = "IMPROVE_GENERAL_FITNESS",
        displayTitle = "Improve general fitness",
        promptDirective = "Provide a balanced, sustainable full-body routine covering upper body, lower body, core stability, and overall physical conditioning."
    );

    companion object {
        private val ExplicitDaysPerWeekRegex = Regex("""(?<!\d)([1-7])(?!\d)""")
        private val StrayDayCountRegex = Regex(
            """\b(\d{1,2})\s*[-\s]?(days?)\b(?!\s*(?:streak|rest|ago|after|later|week|weeks))""",
            RegexOption.IGNORE_CASE
        )

        private fun sanitizePromptContextText(raw: String): String {
            return StrayDayCountRegex.replace(raw.trim()) { match ->
                "${match.groupValues[1]}d"
            }
        }

        fun fromApi(value: String?): FitnessGoal? {
            val normalized = value
                ?.trim()
                ?.removeSurrounding("\"")
                ?.removeSurrounding("'")
                ?.trim()
                ?.uppercase()
                ?: return null
            return when (normalized) {
                "BUILD_MUSCLE_STRENGTH",
                "BUILD MUSCLE & STRENGTH",
                "BUILD MUSCLE AND STRENGTH" -> BUILD_MUSCLE_STRENGTH

                "LEARN_CALISTHENICS_SKILLS",
                "LEARN CALISTHENICS SKILLS" -> LEARN_CALISTHENICS_SKILLS

                "DEVELOP_GLUTES_LOWER_BODY",
                "DEVELOP GLUTES & LOWER BODY",
                "DEVELOP GLUTES AND LOWER BODY" -> DEVELOP_GLUTES_LOWER_BODY

                "IMPROVE_FLEXIBILITY",
                "IMPROVE_FLEXIBILITY_MOBILITY",
                "IMPROVE FLEXIBILITY & MOBILITY",
                "IMPROVE FLEXIBILITY AND MOBILITY" -> IMPROVE_FLEXIBILITY

                "LOSE_FAT_CONDITIONING",
                "LOSE_FAT_IMPROVE_CONDITIONING",
                "LOSE FAT & IMPROVE CONDITIONING",
                "LOSE FAT AND IMPROVE CONDITIONING" -> LOSE_FAT_CONDITIONING

                "IMPROVE_GENERAL_FITNESS",
                "IMPROVE GENERAL FITNESS" -> IMPROVE_GENERAL_FITNESS

                else -> null
            }
        }

        fun parseGoals(raw: String?): List<FitnessGoal> {
            if (raw.isNullOrBlank()) return emptyList()
            val cleaned = raw
                .replace("[", " ")
                .replace("]", " ")
                .replace("{", " ")
                .replace("}", " ")
            val tokens = cleaned.split(",", ";", "|", "\n")
            val parsed = tokens.mapNotNull { fromApi(it) }.distinct()
            if (parsed.isNotEmpty()) return parsed

            return entries.filter { goal ->
                raw.contains(goal.apiValue, ignoreCase = true) ||
                    raw.contains(goal.displayTitle, ignoreCase = true)
            }
        }

        fun formatForProfile(goals: Collection<FitnessGoal>): String {
            return goals.distinct().joinToString(", ") { it.displayTitle }
        }

        fun toApiValues(goals: Collection<FitnessGoal>): List<String> {
            return goals.distinct().map { it.apiValue }
        }

        fun toStructuredContextJson(
            goals: Collection<FitnessGoal>,
            trainingStyle: TrainingStyle? = null
        ): String {
            val apiValues = toApiValues(goals)
            val items = apiValues.joinToString(",\n    ") { "\"$it\"" }
            val styleEntry = if (trainingStyle != null) {
                ",\n  \"trainingStyle\": \"${trainingStyle.apiValue}\""
            } else {
                ""
            }
            return "{\n  \"fitnessGoals\": [\n    $items\n  ]$styleEntry\n}"
        }

        fun recommendedSplit(goals: Collection<FitnessGoal>): String {
            val distinct = goals.toSet()
            return when {
                distinct.size == 1 && BUILD_MUSCLE_STRENGTH in distinct -> "UPPER_LOWER"
                distinct.size == 1 && IMPROVE_GENERAL_FITNESS in distinct -> "FULL_BODY"
                distinct.size == 1 && LOSE_FAT_CONDITIONING in distinct -> "FULL_BODY"
                else -> "CUSTOM"
            }
        }

        fun buildWorkoutGenerationPrompt(
            goals: Collection<FitnessGoal>,
            trainingStyle: TrainingStyle? = null,
            experienceLevel: String? = null,
            preferredFrequency: String? = null,
            equipmentAndInterests: String? = null,
            trainingExperience: String? = null,
            durationWeeks: Int = 4
        ): String {
            val orderedGoals = goals.distinct().ifEmpty { listOf(IMPROVE_GENERAL_FITNESS) }
            val normalizedLevel = experienceLevel?.trim()?.takeIf { it.isNotBlank() }?.uppercase() ?: "INTERMEDIATE"
            val explicitDaysPerWeek = preferredFrequency
                ?.let { ExplicitDaysPerWeekRegex.findAll(it).lastOrNull()?.groupValues?.getOrNull(1)?.toIntOrNull() }
                ?.takeIf { it in 1..7 }

            val sb = StringBuilder()
            sb.append("Generate a personalized ")
            if (explicitDaysPerWeek != null) {
                sb.append("$explicitDaysPerWeek-day/week ")
            }
            sb.append("workout program for $durationWeeks weeks tailored to the following structured preferences:\n")
            sb.append(toStructuredContextJson(orderedGoals, trainingStyle)).append("\n\n")

            sb.append("Selected Goals Summary: ")
            sb.append(orderedGoals.joinToString("; ") { it.displayTitle })
            sb.append(".\n")
            if (trainingStyle != null) {
                sb.append("Selected Training Style: ")
                    .append(trainingStyle.displayTitle)
                    .append(" (")
                    .append(trainingStyle.apiValue)
                    .append(").\n")
            }

            sb.append("Athlete Context:\n")
            sb.append("- Experience/Skill Level: ").append(normalizedLevel).append("\n")
            val cleanedEquipment = TrainingStyle.stripStyleTag(equipmentAndInterests)
                ?.let(::sanitizePromptContextText)
            val equipmentDescription = cleanedEquipment
                ?: when (trainingStyle) {
                    TrainingStyle.GYM -> "Standard gym equipment (barbells, dumbbells, cables, weight machines) from the exercise library"
                    TrainingStyle.HYBRID -> "Both bodyweight/calisthenics bars/rings and gym resistance equipment from the exercise library"
                    TrainingStyle.CALISTHENICS, null -> "Use only equipment already implied by the user's profile and available exercise library"
                }
            sb.append("- Available Equipment & Interests: ").append(equipmentDescription.take(160)).append("\n")
            if (trainingStyle == null) {
                sb.append("- Training Style Preference: Not specified; infer a suitable approach strictly from athlete profile, experience level, goals, and available equipment.\n")
            }
            if (!trainingExperience.isNullOrBlank()) {
                sb.append("- Training Background: ")
                    .append(sanitizePromptContextText(trainingExperience).take(160))
                    .append("\n")
            }
            if (explicitDaysPerWeek != null) {
                sb.append("- Training Frequency: ").append(explicitDaysPerWeek).append(" training days per week\n")
            } else {
                sb.append("- Schedule: Balanced weekly training schedule with dedicated recovery/rest\n")
            }

            sb.append("\nProgramming Directives:\n")
            if (trainingStyle != null) {
                sb.append("- Training Style (").append(trainingStyle.displayTitle).append("): ")
                    .append(trainingStyle.promptDirective).append("\n")
            }
            orderedGoals.forEach { goal ->
                sb.append("- ").append(goal.displayTitle).append(": ").append(goal.promptDirective).append("\n")
            }
            if (LEARN_CALISTHENICS_SKILLS !in orderedGoals) {
                sb.append("- Do NOT assume the user wants advanced calisthenics isometric skills; focus on exercises directly serving their selected goals.\n")
            }
            if (orderedGoals.size > 1) {
                sb.append("- Synthesize all selected goals into a single cohesive, balanced weekly program rather than combining unrelated workouts arbitrarily.\n")
            }
            sb.append("- Respect available equipment and experience level, applying progressive overload and recovery spacing from the exercise library.")

            val fullPrompt = sb.toString().trim()
            return if (fullPrompt.length <= 1950) fullPrompt else fullPrompt.take(1950)
        }
    }
}

package com.calisthenics.ai.domain.model

enum class TrainingStyle(
    val apiValue: String,
    val displayTitle: String,
    val description: String,
    val promptDirective: String
) {
    CALISTHENICS(
        apiValue = "CALISTHENICS",
        displayTitle = "Calisthenics",
        description = "Bodyweight exercises, strength skills, pull-ups, push-ups, planche, front lever, etc.",
        promptDirective = "Prioritize bodyweight exercises, pull-ups, push-ups, dips, rows, and calisthenics strength or skill progressions suited to the user's experience level and available equipment."
    ),
    GYM(
        apiValue = "GYM",
        displayTitle = "Gym",
        description = "Weight machines, dumbbells, barbells, resistance training and hypertrophy.",
        promptDirective = "Prioritize gym equipment, barbells, dumbbells, cable and weight machines, resistance training, and structured hypertrophy progressions from the exercise library."
    ),
    HYBRID(
        apiValue = "HYBRID",
        displayTitle = "Hybrid",
        description = "A combination of calisthenics and gym training.",
        promptDirective = "Intelligently combine bodyweight calisthenics movements and skill progressions with barbell, dumbbell, and machine resistance exercises into a cohesive weekly schedule."
    );

    companion object {
        private val ProfileStyleRegex = Regex(
            """(?:^|[|,;\n]\s*)Training\s+style:\s*(Calisthenics|Gym|Hybrid)(?:\s*(?:$|[|,;\n]))""",
            RegexOption.IGNORE_CASE
        )
        private val StripStyleSegmentRegex = Regex(
            """\s*[|,;\n]*\s*Training\s+style:\s*(?:Calisthenics|Gym|Hybrid)\s*""",
            RegexOption.IGNORE_CASE
        )

        fun fromApi(value: String?): TrainingStyle? {
            val normalized = value
                ?.trim()
                ?.removeSurrounding("\"")
                ?.removeSurrounding("'")
                ?.trim()
                ?.uppercase()
                ?.replace('-', '_')
                ?.replace(' ', '_')
                ?: return null
            return when (normalized) {
                "CALISTHENICS", "BODYWEIGHT" -> CALISTHENICS
                "GYM", "WEIGHTS", "RESISTANCE" -> GYM
                "HYBRID" -> HYBRID
                else -> null
            }
        }

        fun extractFromProfileText(text: String?): TrainingStyle? {
            if (text.isNullOrBlank()) return null
            val matched = ProfileStyleRegex.find(text)?.groupValues?.getOrNull(1) ?: return null
            return fromApi(matched)
        }

        fun stripStyleTag(text: String?): String? {
            if (text.isNullOrBlank()) return null
            val cleaned = StripStyleSegmentRegex.replace(text, ", ")
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(", ")
            return cleaned.takeIf { it.isNotBlank() }
        }

        fun mergeIntoTrainingInterests(
            existingInterests: String?,
            trainingStyle: TrainingStyle?
        ): String? {
            if (trainingStyle == null) {
                return existingInterests?.trim()?.takeIf { it.isNotBlank() }
            }
            val base = stripStyleTag(existingInterests)
            val tag = "Training style: ${trainingStyle.displayTitle}"
            val merged = if (base.isNullOrBlank()) tag else "$base, $tag"
            return if (merged.length <= 500) merged else tag
        }
    }
}

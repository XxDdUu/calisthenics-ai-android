package com.calisthenics.ai.domain.model

import java.util.Locale

enum class BodyView(val displayName: String) {
    FRONT("Front"),
    BACK("Back")
}

enum class MuscleRegion(val displayName: String) {
    UPPER_BODY("Upper Body"),
    CORE("Core"),
    LOWER_BODY("Lower Body")
}

enum class MuscleRole(val displayName: String) {
    PRIMARY("Primary"),
    SECONDARY("Secondary")
}

enum class MuscleTrainingStatus(val displayName: String) {
    UNDERTRAINED("Undertrained"),
    LOW("Low"),
    OPTIMAL("Optimal"),
    HIGH("High"),
    OVERLOADED("Overloaded")
}

/**
 * Canonical 22-muscle anatomical taxonomy shared across backend analytics,
 * SVG vector templates, and interactive Compose visualizers.
 */
enum class CanonicalMuscleId(
    val id: String,
    val displayName: String,
    val region: MuscleRegion,
    val primaryView: BodyView,
    val views: Set<BodyView>
) {
    CHEST("chest", "Chest", MuscleRegion.UPPER_BODY, BodyView.FRONT, setOf(BodyView.FRONT)),
    FRONT_DELTOIDS("front_deltoids", "Front Deltoids", MuscleRegion.UPPER_BODY, BodyView.FRONT, setOf(BodyView.FRONT)),
    LATERAL_DELTOIDS("lateral_deltoids", "Lateral Deltoids", MuscleRegion.UPPER_BODY, BodyView.FRONT, setOf(BodyView.FRONT, BodyView.BACK)),
    REAR_DELTOIDS("rear_deltoids", "Rear Deltoids", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    BICEPS("biceps", "Biceps", MuscleRegion.UPPER_BODY, BodyView.FRONT, setOf(BodyView.FRONT)),
    TRICEPS("triceps", "Triceps", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    FOREARMS("forearms", "Forearms", MuscleRegion.UPPER_BODY, BodyView.FRONT, setOf(BodyView.FRONT, BodyView.BACK)),
    UPPER_TRAPEZIUS("upper_trapezius", "Upper Trapezius", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.FRONT, BodyView.BACK)),
    MIDDLE_TRAPEZIUS("middle_trapezius", "Middle Trapezius", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    LOWER_TRAPEZIUS("lower_trapezius", "Lower Trapezius", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    LATISSIMUS_DORSI("latissimus_dorsi", "Latissimus Dorsi", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.FRONT, BodyView.BACK)),
    TERES_MAJOR("teres_major", "Teres Major", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    RHOMBOIDS("rhomboids", "Rhomboids", MuscleRegion.UPPER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    ERECTOR_SPINAE("erector_spinae", "Erector Spinae", MuscleRegion.CORE, BodyView.BACK, setOf(BodyView.BACK)),
    RECTUS_ABDOMINIS("rectus_abdominis", "Rectus Abdominis", MuscleRegion.CORE, BodyView.FRONT, setOf(BodyView.FRONT)),
    OBLIQUES("obliques", "Obliques", MuscleRegion.CORE, BodyView.FRONT, setOf(BodyView.FRONT)),
    TRANSVERSE_ABDOMINIS("transverse_abdominis", "Transverse Abdominis", MuscleRegion.CORE, BodyView.FRONT, setOf(BodyView.FRONT)),
    GLUTES("glutes", "Glutes", MuscleRegion.LOWER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    QUADRICEPS("quadriceps", "Quadriceps", MuscleRegion.LOWER_BODY, BodyView.FRONT, setOf(BodyView.FRONT)),
    HAMSTRINGS("hamstrings", "Hamstrings", MuscleRegion.LOWER_BODY, BodyView.BACK, setOf(BodyView.BACK)),
    ADDUCTORS("adductors", "Hip Adductors", MuscleRegion.LOWER_BODY, BodyView.FRONT, setOf(BodyView.FRONT)),
    CALVES("calves", "Calves", MuscleRegion.LOWER_BODY, BodyView.BACK, setOf(BodyView.FRONT, BodyView.BACK));

    val svgElementIds: List<String>
        get() = listOf("${id}_left", "${id}_right")

    companion object {
        private val idLookup: Map<String, CanonicalMuscleId> = buildMap {
            CanonicalMuscleId.entries.forEach { muscle ->
                put(muscle.id, muscle)
                put(muscle.name.lowercase(Locale.US), muscle)
            }
        }

        private val knownExerciseProfiles: Map<String, ExerciseMuscleProfile> = mapOf(
            "PUSH_UP" to ExerciseMuscleProfile.normalize(
                primary = listOf(CHEST),
                secondary = listOf(FRONT_DELTOIDS, TRICEPS, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS)
            ),
            "DIPS" to ExerciseMuscleProfile.normalize(
                primary = listOf(TRICEPS, CHEST),
                secondary = listOf(FRONT_DELTOIDS, RECTUS_ABDOMINIS)
            ),
            "PIKE_PUSH_UP" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, TRICEPS),
                secondary = listOf(LATERAL_DELTOIDS, UPPER_TRAPEZIUS, CHEST, RECTUS_ABDOMINIS)
            ),
            "PULL_UP" to ExerciseMuscleProfile.normalize(
                primary = listOf(LATISSIMUS_DORSI, RHOMBOIDS),
                secondary = listOf(
                    BICEPS,
                    TERES_MAJOR,
                    REAR_DELTOIDS,
                    MIDDLE_TRAPEZIUS,
                    LOWER_TRAPEZIUS,
                    FOREARMS,
                    RECTUS_ABDOMINIS
                )
            ),
            "MUSCLE_UP" to ExerciseMuscleProfile.normalize(
                primary = listOf(LATISSIMUS_DORSI, TRICEPS, CHEST),
                secondary = listOf(
                    BICEPS,
                    FRONT_DELTOIDS,
                    REAR_DELTOIDS,
                    RHOMBOIDS,
                    FOREARMS,
                    RECTUS_ABDOMINIS
                )
            ),
            "SQUAT" to ExerciseMuscleProfile.normalize(
                primary = listOf(QUADRICEPS, GLUTES),
                secondary = listOf(HAMSTRINGS, ADDUCTORS, CALVES, ERECTOR_SPINAE, RECTUS_ABDOMINIS)
            ),
            "L_SIT" to ExerciseMuscleProfile.normalize(
                primary = listOf(RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS),
                secondary = listOf(OBLIQUES, QUADRICEPS, TRICEPS, LATISSIMUS_DORSI, FOREARMS)
            ),
            "HANDSTAND" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, LATERAL_DELTOIDS, UPPER_TRAPEZIUS),
                secondary = listOf(TRICEPS, FOREARMS, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS, ERECTOR_SPINAE)
            ),
            "TUCK_PLANCHE" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, LATERAL_DELTOIDS),
                secondary = listOf(CHEST, TRICEPS, FOREARMS, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS)
            ),
            "ADV_TUCK_PLANCHE" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, LATERAL_DELTOIDS, ERECTOR_SPINAE),
                secondary = listOf(CHEST, TRICEPS, FOREARMS, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS)
            ),
            "STRADDLE_PLANCHE" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, LATERAL_DELTOIDS, ERECTOR_SPINAE),
                secondary = listOf(CHEST, TRICEPS, FOREARMS, GLUTES, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS)
            ),
            "FULL_PLANCHE" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, LATERAL_DELTOIDS, ERECTOR_SPINAE),
                secondary = listOf(CHEST, TRICEPS, FOREARMS, GLUTES, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS)
            ),
            "PLANCHE" to ExerciseMuscleProfile.normalize(
                primary = listOf(FRONT_DELTOIDS, LATERAL_DELTOIDS, ERECTOR_SPINAE),
                secondary = listOf(CHEST, TRICEPS, FOREARMS, GLUTES, RECTUS_ABDOMINIS, TRANSVERSE_ABDOMINIS)
            ),
            "FRONT_LEVER" to ExerciseMuscleProfile.normalize(
                primary = listOf(LATISSIMUS_DORSI, TERES_MAJOR, REAR_DELTOIDS),
                secondary = listOf(
                    RHOMBOIDS,
                    MIDDLE_TRAPEZIUS,
                    LOWER_TRAPEZIUS,
                    FOREARMS,
                    RECTUS_ABDOMINIS,
                    TRANSVERSE_ABDOMINIS
                )
            ),
            "FRONT_LEVER_RAISES" to ExerciseMuscleProfile.normalize(
                primary = listOf(LATISSIMUS_DORSI, TERES_MAJOR, REAR_DELTOIDS),
                secondary = listOf(
                    RHOMBOIDS,
                    LOWER_TRAPEZIUS,
                    FOREARMS,
                    RECTUS_ABDOMINIS,
                    TRANSVERSE_ABDOMINIS
                )
            )
        )

        fun fromId(raw: String?): CanonicalMuscleId? {
            val normalized = raw
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.lowercase(Locale.US)
                ?.replace('-', '_')
                ?.replace(' ', '_')
                ?: return null
            return idLookup[normalized]
        }

        fun fromSvgElementId(raw: String?): CanonicalMuscleId? {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val lower = trimmed.lowercase(Locale.US)
            val stripped = when {
                lower.endsWith("_left") -> lower.removeSuffix("_left")
                lower.endsWith("_right") -> lower.removeSuffix("_right")
                else -> lower
            }
            return fromId(stripped)
        }

        fun forView(view: BodyView): List<CanonicalMuscleId> = entries.filter { view in it.views }

        /**
         * Resolves canonical primary & secondary muscles from exercise code or legacy free-text fields.
         * Never throws on blank, malformed, or unmapped inputs.
         */
        fun resolveFromLegacyText(
            targetMuscles: String?,
            secondaryMuscles: String? = null,
            exerciseCode: String? = null,
            category: ExerciseCategory? = null
        ): ExerciseMuscleProfile {
            val normalizedCode = exerciseCode
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.uppercase(Locale.US)
                ?.replace('-', '_')
                ?.replace(' ', '_')

            if (normalizedCode != null) {
                knownExerciseProfiles[normalizedCode]?.let { return it }
            }

            val hasExplicitSecondary = !secondaryMuscles.isNullOrBlank()
            val primaryResolved = mutableListOf<CanonicalMuscleId>()
            val secondaryResolved = mutableListOf<CanonicalMuscleId>()

            val targetTokens = splitMuscleTokens(targetMuscles)
            if (hasExplicitSecondary) {
                targetTokens.forEach { token ->
                    primaryResolved += resolveAliasToken(token, category)
                }
                splitMuscleTokens(secondaryMuscles).forEach { token ->
                    secondaryResolved += resolveAliasToken(token, category)
                }
            } else {
                // When only a single comma/semicolon-separated string exists (legacy Exercise.targetMuscles),
                // treat the first recognized muscle group token as primary and subsequent tokens as secondary.
                var foundPrimaryToken = false
                targetTokens.forEach { token ->
                    val resolved = resolveAliasToken(token, category)
                    if (resolved.isNotEmpty()) {
                        if (!foundPrimaryToken) {
                            primaryResolved += resolved
                            foundPrimaryToken = true
                        } else {
                            secondaryResolved += resolved
                        }
                    }
                }
            }

            return ExerciseMuscleProfile.normalize(
                primary = primaryResolved,
                secondary = secondaryResolved
            )
        }

        private fun splitMuscleTokens(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(',', ';', '|', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }

        private fun resolveAliasToken(
            token: String,
            category: ExerciseCategory?
        ): List<CanonicalMuscleId> {
            fromId(token)?.let { return listOf(it) }

            val lower = token.lowercase(Locale.US)
                .replace('-', ' ')
                .replace('_', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()

            if (lower.isEmpty()) return emptyList()

            val matched = linkedSetOf<CanonicalMuscleId>()

            // 1. Deltoids / Shoulders (specific heads before generic shoulder match)
            var matchedShoulderHead = false
            if (lower.contains("front delt") || lower.contains("anterior delt") || lower.contains("anterior/")) {
                matched += FRONT_DELTOIDS
                matchedShoulderHead = true
            }
            if (lower.contains("lateral delt") || lower.contains("side delt") ||
                lower.contains("medial delt") || lower.contains("/medial") || lower.contains("medial/")
            ) {
                matched += LATERAL_DELTOIDS
                matchedShoulderHead = true
            }
            if (lower.contains("rear delt") || lower.contains("posterior delt") || lower.contains("posterior shoulder")) {
                matched += REAR_DELTOIDS
                matchedShoulderHead = true
            }
            if (!matchedShoulderHead && (lower.contains("shoulder") || lower.contains("deltoid") || lower.contains("delt"))) {
                when (category) {
                    ExerciseCategory.PULL -> {
                        matched += REAR_DELTOIDS
                        matched += LATERAL_DELTOIDS
                    }
                    else -> {
                        matched += FRONT_DELTOIDS
                        matched += LATERAL_DELTOIDS
                    }
                }
            }

            // 2. Chest / Pectorals
            if (lower.contains("chest") || lower.contains("pectoral") || Regex("\\bpecs?\\b").containsMatchIn(lower)) {
                matched += CHEST
            }

            // 3. Arms & Forearms / Grip
            if (lower.contains("bicep") || lower.contains("brachialis")) {
                matched += BICEPS
            }
            if (lower.contains("tricep") || lower.contains("anconeus")) {
                matched += TRICEPS
            }
            if (lower.contains("forearm") || lower.contains("grip") || lower.contains("brachioradialis") || lower.contains("wrist")) {
                matched += FOREARMS
            }

            // 4. Trapezius & Back
            var matchedTrapRegion = false
            if (lower.contains("upper trap") || lower.contains("upper/middle trap") || lower.contains("levator scapulae")) {
                matched += UPPER_TRAPEZIUS
                matchedTrapRegion = true
            }
            if (lower.contains("middle trap") || lower.contains("mid trap") ||
                lower.contains("middle/lower trap") || lower.contains("upper/middle trap")
            ) {
                matched += MIDDLE_TRAPEZIUS
                matchedTrapRegion = true
            }
            if (lower.contains("lower trap") || lower.contains("middle/lower trap")) {
                matched += LOWER_TRAPEZIUS
                matchedTrapRegion = true
            }
            if (!matchedTrapRegion && (lower.contains("trapezius") || Regex("\\btraps?\\b").containsMatchIn(lower))) {
                matched += UPPER_TRAPEZIUS
                if (category == ExerciseCategory.PULL) {
                    matched += MIDDLE_TRAPEZIUS
                }
            }

            if (lower.contains("latissimus") || Regex("\\blats?\\b").containsMatchIn(lower)) {
                matched += LATISSIMUS_DORSI
            }
            if (lower.contains("teres major")) {
                matched += TERES_MAJOR
            }
            if (lower.contains("rhomboid")) {
                matched += RHOMBOIDS
            }
            if (lower.contains("erector") || lower.contains("lower back") ||
                lower.contains("spinal") || lower.contains("quadratus lumborum") || lower.contains("multifidus")
            ) {
                matched += ERECTOR_SPINAE
            }
            if (lower.contains("mid back") || lower.contains("middle back") || lower.contains("upper back")) {
                matched += RHOMBOIDS
                matched += MIDDLE_TRAPEZIUS
            }
            if (matched.isEmpty() && Regex("\\bback\\b").containsMatchIn(lower)) {
                matched += LATISSIMUS_DORSI
                matched += RHOMBOIDS
                matched += ERECTOR_SPINAE
            }

            // 5. Core / Abdominals
            if (lower.contains("transverse abdominis") || lower.contains("deep core") || lower.contains("pelvic floor")) {
                matched += TRANSVERSE_ABDOMINIS
            }
            if (lower.contains("oblique") || lower.contains("serratus")) {
                matched += OBLIQUES
            }
            if (lower.contains("rectus abdominis") || lower.contains("abdominal") ||
                lower.contains("lower abs") || Regex("\\babs\\b").containsMatchIn(lower)
            ) {
                matched += RECTUS_ABDOMINIS
            }
            if (!matched.contains(TRANSVERSE_ABDOMINIS) && !matched.contains(RECTUS_ABDOMINIS) &&
                Regex("\\bcore\\b").containsMatchIn(lower)
            ) {
                matched += RECTUS_ABDOMINIS
                matched += TRANSVERSE_ABDOMINIS
            }

            // 6. Lower Body
            if (lower.contains("glute") || lower.contains("piriformis")) {
                matched += GLUTES
            }
            if (lower.contains("quadricep") || Regex("\\bquads?\\b").containsMatchIn(lower) ||
                lower.contains("rectus femoris") || lower.contains("vmo") || lower.contains("knee extensor")
            ) {
                matched += QUADRICEPS
            }
            if (lower.contains("hamstring")) {
                matched += HAMSTRINGS
            }
            if (lower.contains("posterior chain")) {
                matched += HAMSTRINGS
                matched += GLUTES
            }
            if (lower.contains("adductor") || lower.contains("gracilis") || lower.contains("inner thigh")) {
                matched += ADDUCTORS
            }
            if (lower.contains("calves") || lower.contains("calf") ||
                lower.contains("gastrocnemius") || lower.contains("soleus") || lower.contains("tibialis")
            ) {
                matched += CALVES
            }

            // 7. Broad region aliases disambiguated by exercise category
            if (matched.isEmpty() && lower.contains("upper body") && category != null) {
                when (category) {
                    ExerciseCategory.PUSH -> {
                        matched += CHEST
                        matched += FRONT_DELTOIDS
                        matched += TRICEPS
                    }
                    ExerciseCategory.PULL -> {
                        matched += LATISSIMUS_DORSI
                        matched += RHOMBOIDS
                        matched += BICEPS
                    }
                    else -> Unit
                }
            }

            return matched.toList()
        }
    }
}

data class ExerciseMuscleTarget(
    val muscle: CanonicalMuscleId,
    val role: MuscleRole
)

data class ExerciseMuscleProfile(
    val primaryMuscles: List<CanonicalMuscleId> = emptyList(),
    val secondaryMuscles: List<CanonicalMuscleId> = emptyList()
) {
    val allMuscles: List<CanonicalMuscleId>
        get() = (primaryMuscles + secondaryMuscles).distinct()

    val isEmpty: Boolean
        get() = primaryMuscles.isEmpty() && secondaryMuscles.isEmpty()

    val targets: List<ExerciseMuscleTarget>
        get() = primaryMuscles.map { ExerciseMuscleTarget(it, MuscleRole.PRIMARY) } +
            secondaryMuscles.map { ExerciseMuscleTarget(it, MuscleRole.SECONDARY) }

    fun roleFor(muscle: CanonicalMuscleId): MuscleRole? = when {
        muscle in primaryMuscles -> MuscleRole.PRIMARY
        muscle in secondaryMuscles -> MuscleRole.SECONDARY
        else -> null
    }

    companion object {
        val EMPTY = ExerciseMuscleProfile()

        /**
         * Ensures primary and secondary lists are deduplicated and strictly disjoint (PRIMARY wins).
         */
        fun normalize(
            primary: Collection<CanonicalMuscleId>,
            secondary: Collection<CanonicalMuscleId> = emptyList()
        ): ExerciseMuscleProfile {
            val primaryDistinct = primary.distinct()
            val primarySet = primaryDistinct.toSet()
            val secondaryDistinct = secondary.filter { it !in primarySet }.distinct()
            return ExerciseMuscleProfile(
                primaryMuscles = primaryDistinct,
                secondaryMuscles = secondaryDistinct
            )
        }
    }
}

data class MuscleVolumeMetric(
    val muscle: CanonicalMuscleId,
    val primarySets: Int = 0,
    val secondarySets: Int = 0,
    val effectiveSets: Double = 0.0,
    val primaryReps: Int = 0,
    val secondaryReps: Int = 0,
    val primaryHoldSeconds: Int = 0,
    val secondaryHoldSeconds: Int = 0,
    val primaryVolumeKg: Double = 0.0,
    val secondaryVolumeKg: Double = 0.0,
    val distributionPercentage: Double = 0.0,
    val activationIntensity: Float = 0f,
    val trainingStatus: MuscleTrainingStatus = MuscleTrainingStatus.UNDERTRAINED
)

fun Exercise.toMuscleProfile(): ExerciseMuscleProfile = muscleProfile
